package group.lendme.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyLoginRequest(
        @Schema(description = "The same email or phone number used in /auth/login")
        @NotBlank String identifier,
        @NotBlank @Pattern(regexp = "\\d{6}", message = "must be a 6-digit code") String otp
) {}
