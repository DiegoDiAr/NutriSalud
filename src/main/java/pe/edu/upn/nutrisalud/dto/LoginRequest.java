package pe.edu.upn.nutrisalud.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 120, message = "El usuario admite hasta 120 caracteres") String username,
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(max = 72, message = "La contraseña admite hasta 72 caracteres") String password) {
    @Override
    public String toString() {
        return "LoginRequest[credenciales ocultas]";
    }
}
