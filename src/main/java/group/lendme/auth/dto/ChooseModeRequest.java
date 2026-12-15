package group.lendme.auth.dto;

import group.lendme.user.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body for POST /auth/mode: act as a borrower or a lender.
 * The current refresh token is exchanged, so the old session can't keep the old mode.
 */
public record ChooseModeRequest(
        @NotNull AccountType mode,
        @NotBlank @Size(max = 100) String refreshToken
) {}
