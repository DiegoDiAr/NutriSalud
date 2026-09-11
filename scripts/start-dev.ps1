# Ejecución local con contraseñas elegidas por el usuario; no guarda secretos en archivos.
$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path -Parent $PSScriptRoot
$taskNames = @('JWT_SECRET', 'SPRING_PROFILES_ACTIVE', 'NUTRISALUD_BOOTSTRAP_USERS',
    'NUTRISALUD_SALUD_PASSWORD', 'NUTRISALUD_CIUDADANO_PASSWORD')
$taskPrevious = @{}
foreach ($taskName in $taskNames) {
    $taskPrevious[$taskName] = [Environment]::GetEnvironmentVariable($taskName, 'Process')
}
try {
    if (-not $env:JWT_SECRET) {
        $taskBytes = New-Object byte[] 32
        $taskRng = [Security.Cryptography.RandomNumberGenerator]::Create()
        try { $taskRng.GetBytes($taskBytes) } finally { $taskRng.Dispose() }
        $env:JWT_SECRET = [Convert]::ToBase64String($taskBytes)
    }
    $env:SPRING_PROFILES_ACTIVE = 'dev'
    $env:NUTRISALUD_BOOTSTRAP_USERS = 'true'
    foreach ($taskRole in @('SALUD', 'CIUDADANO')) {
        $taskVariable = 'NUTRISALUD_' + $taskRole + '_PASSWORD'
        if (-not [Environment]::GetEnvironmentVariable($taskVariable, 'Process')) {
            $taskSecure = Read-Host "Contraseña para $taskRole (mínimo 12 caracteres; las cuentas existentes conservan su contraseña)" -AsSecureString
            try {
                [Environment]::SetEnvironmentVariable($taskVariable,
                    [Net.NetworkCredential]::new('', $taskSecure).Password, 'Process')
            } finally { $taskSecure.Dispose() }
        }
    }
    Push-Location $taskRoot
    try {
        & .\mvnw.cmd spring-boot:run
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo iniciar NutriSalud. Revise el diagnóstico anterior.' }
    } finally { Pop-Location }
} finally {
    foreach ($taskName in $taskNames) {
        [Environment]::SetEnvironmentVariable($taskName, $taskPrevious[$taskName], 'Process')
    }
}
