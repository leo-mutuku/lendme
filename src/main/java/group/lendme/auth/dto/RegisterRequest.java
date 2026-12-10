package group.lendme.auth.dto;

import group.lendme.user.AccountType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 75) String firstName,
        @NotBlank @Size(max = 75) String lastName,
        @NotBlank @Pattern(regexp = "^\\d{7,8}$", message = "must be a valid Kenyan ID number") String idNumber,
        @NotNull AccountType accountType,
        @NotBlank @Size(max = 13) String phoneNumber,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters")
        @Pattern(regexp = "^(?=.*\\d)(?=.*[^A-Za-z0-9]).*$", message = "must include a number and a symbol")
        String password
) {}
