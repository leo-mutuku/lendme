package group.lendme.auth.dto;

import group.lendme.user.AccountType;
import group.lendme.user.User;

import java.util.List;
import java.util.UUID;

/**
 * The logged-in user, as the frontend needs it.
 *
 * @param accountTypes what the user may do: ["BORROWER"], ["LENDER"] or both
 * @param mode         what this session acts as; null until a user with both types picks one
 * @param roles        platform permissions: ["USER"] or ["ADMIN", "USER"]
 */
public record UserSummary(
        UUID id,
        String firstName,
        String lastName,
        String email,
        List<AccountType> accountTypes,
        AccountType mode,
        boolean kycVerified,
        List<String> roles
) {
    public static UserSummary from(User user, AccountType mode) {
        return new UserSummary(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail() == null ? null : user.getEmail().value(),
                user.getAccountTypes().stream().sorted().toList(),
                mode,
                user.isKycVerified(),
                user.getRoles().stream().map(Enum::name).sorted().toList()
        );
    }
}
