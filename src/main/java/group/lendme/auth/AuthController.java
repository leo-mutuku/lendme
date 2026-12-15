package group.lendme.auth;

import group.lendme.auth.dto.*;
import group.lendme.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/auth") // served at /api/v1/auth (see WebConfig)
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register, verify email, log in, refresh, log out and reset password")
@SecurityRequirements() // these endpoints don't need a Bearer token, except /mode
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an account", description = "Emails a 6-digit code to verify the address.")
    public MessageResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Confirm the email with the OTP", description = "Returns an access token on success.")
    public AuthResponse verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        return authService.verifyEmail(request);
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Send a new email verification code")
    public MessageResponse resendVerification(@Valid @RequestBody EmailRequest request) {
        return authService.resendVerification(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Log in, step 1: email or phone number and password",
            description = "Emails a 6-digit login code. No tokens yet; send the code to /auth/login/verify.")
    public LoginChallengeResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/login/verify")
    @Operation(summary = "Log in, step 2: confirm the emailed code", description = "Returns the access and refresh tokens.")
    public AuthResponse verifyLogin(@Valid @RequestBody VerifyLoginRequest request) {
        return authService.verifyLogin(request);
    }

    @PostMapping("/mode")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
    @Operation(summary = "Act as a borrower or a lender",
            description = "After login (when the account is both) or to switch later. "
                    + "Send the current refresh token; returns new tokens for the chosen mode.")
    public AuthResponse chooseMode(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChooseModeRequest request) {
        return authService.chooseMode(UUID.fromString(jwt.getSubject()), request);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Get a new access token",
            description = "The refresh token can be used once; the response contains a new one.")
    public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Log out", description = "Revokes the refresh token. Discard the access token on the client.")
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Email a password reset code")
    public MessageResponse forgotPassword(@Valid @RequestBody EmailRequest request) {
        return authService.forgotPassword(request);
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Set a new password using the emailed code")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return authService.resetPassword(request);
    }
}
