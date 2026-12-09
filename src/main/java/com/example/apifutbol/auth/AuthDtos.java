package com.example.apifutbol.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(String email, String password) {}

    public record RegisterRequest(String nombre, String email, String telefono, String dni,
                                  String password,
                                  @JsonProperty("password_confirmation") String passwordConfirmation,
                                  String rol, String posicionPrincipal, String piernaHabil, String apodo,
                                  String nombreComercial, String ruc, String direccion,
                                  String codigoCodar, String categoriaCodar, BigDecimal tarifaPorPartido,
                                  String distrito, String googleMapsUrl, Integer cantidadCanchas,
                                  Boolean futbol11Habilitado, BigDecimal precioDiurno, BigDecimal precioNocturno,
                                  BigDecimal precioDiurnoF11, BigDecimal precioNocturnoF11,
                                  String nombreCanchaVip, BigDecimal precioCanchaVip,
                                  Boolean tieneEstacionamiento, Boolean tieneDuchas, Boolean tieneKiosco) {}

    public record VerifyCodeRequest(String email, String code) {}

    public record ForgotPasswordRequest(String email) {}

    public record RecoveryCodeRequest(String email, String code) {}

    public record RecoveryToken(@JsonProperty("reset_token") String resetToken) {}

    public record ResetPasswordRequest(@JsonProperty("reset_token") String resetToken, String password,
                                       @JsonProperty("password_confirmation") String passwordConfirmation) {}

    public record UpdateProfileRequest(String nombre, String telefono, String posicionPrincipal) {}

    public record RefreshRequest(@JsonProperty("refresh_token") String refreshToken) {}

    public record PendingVerification(String email, String purpose) {}

    public record UserData(Long id, String nombre, String email, String telefono, String foto,
                           String rol, List<String> roles) {}

    public record AuthData(@JsonProperty("access_token") String accessToken,
                           @JsonProperty("token_type") String tokenType,
                           @JsonProperty("expires_in") long expiresIn,
                           @JsonProperty("refresh_token") String refreshToken,
                           @JsonProperty("refresh_expires_in") long refreshExpiresIn,
                           UserData user) {}

    public record ApiResponse<T>(boolean success, String message, T data) {}
}
