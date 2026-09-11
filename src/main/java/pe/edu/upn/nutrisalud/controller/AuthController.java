package pe.edu.upn.nutrisalud.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upn.nutrisalud.dto.JSend;
import pe.edu.upn.nutrisalud.dto.LoginRequest;
import pe.edu.upn.nutrisalud.dto.LoginResponse;
import pe.edu.upn.nutrisalud.dto.UsuarioResponse;
import pe.edu.upn.nutrisalud.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/login")
    public ResponseEntity<JSend<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(JSend.success(authService.login(request)));
    }

    @GetMapping("/me")
    public ResponseEntity<JSend<UsuarioResponse>> me(Authentication authentication) {
        return ResponseEntity.ok(JSend.success(authService.me(authentication)));
    }
}
