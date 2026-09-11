package pe.edu.upn.nutrisalud.dto;

public record LoginResponse(String token, String type, long expiresIn, String role) {}
