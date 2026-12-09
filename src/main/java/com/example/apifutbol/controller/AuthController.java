package com.example.apifutbol.controller;

import com.example.apifutbol.auth.AuthDtos;
import com.example.apifutbol.auth.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.PendingVerification>> register(
            @RequestBody AuthDtos.RegisterRequest request) {
        return ResponseEntity.status(202).body(new AuthDtos.ApiResponse<>(true,
                "Te enviamos un código para verificar tu correo.", authService.register(request)));
    }

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.PendingVerification>> registerWithVenuePhoto(
            @RequestPart("request") AuthDtos.RegisterRequest request,
            @RequestPart(value = "fotoCancha", required = false) MultipartFile fotoCancha) {
        return ResponseEntity.status(202).body(new AuthDtos.ApiResponse<>(true,
                "Te enviamos un código para verificar tu correo.", authService.register(request, fotoCancha)));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.AuthData>> login(@RequestBody AuthDtos.LoginRequest request) {
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true, "Inicio de sesión correcto.", authService.login(request)));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.AuthData>> verifyEmail(
            @RequestBody AuthDtos.VerifyCodeRequest request) {
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true, "Correo verificado.", authService.verificarCorreo(request)));
    }

    @PostMapping("/verify-login")
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.AuthData>> verifyLogin(
            @RequestBody AuthDtos.VerifyCodeRequest request) {
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true, "Inicio de sesión correcto.", authService.verificarCorreo(request)));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<AuthDtos.ApiResponse<Void>> forgotPassword(
            @RequestBody AuthDtos.ForgotPasswordRequest request) {
        authService.solicitarRecuperacion(request);
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true,
                "Si el correo está registrado y verificado, recibirás un código para recuperar tu contraseña.", null));
    }

    @PostMapping("/verify-password-code")
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.RecoveryToken>> verifyPasswordCode(
            @RequestBody AuthDtos.RecoveryCodeRequest request) {
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true,
                "Código verificado. Ya puedes elegir una contraseña nueva.",
                authService.verificarCodigoRecuperacion(request)));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<AuthDtos.ApiResponse<Void>> resetPassword(
            @RequestBody AuthDtos.ResetPasswordRequest request) {
        authService.restablecerPassword(request);
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true,
                "Contraseña actualizada. Inicia sesión con tu nueva contraseña.", null));
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.UserData>> updateMe(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AuthDtos.UpdateProfileRequest request) {
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true, "Perfil actualizado.",
                authService.updateCurrentUser(Long.valueOf(jwt.getSubject()), request)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.AuthData>> refresh(
            @RequestBody AuthDtos.RefreshRequest request) {
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true, "Sesión renovada.",
                authService.renovar(request == null ? null : request.refreshToken())));
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AuthDtos.ApiResponse<Void>> logout(@AuthenticationPrincipal Jwt jwt,
                                                              @RequestBody AuthDtos.RefreshRequest request) {
        authService.cerrarSesion(Long.valueOf(jwt.getSubject()), request == null ? null : request.refreshToken());
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true, "Sesión cerrada.", null));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AuthDtos.ApiResponse<AuthDtos.UserData>> me(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true, "Sesión válida.",
                authService.currentUser(Long.valueOf(jwt.getSubject()))));
    }
}
