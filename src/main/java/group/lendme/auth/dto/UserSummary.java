package group.lendme.auth.dto;

import group.lendme.user.AccountType;
import group.lendme.user.User;

import java.util.List;
import java.util.UUID;

public record UserSummary(
        UUID id,
        String firstName,
        String lastName,
        String email,
        AccountType accountType,
        List<String> roles         // permissions: ["USER"] or ["USER", "ADMIN"]
) {
    public static UserSummary from(User user) {
        return new UserSummary(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail() == null ? null : user.getEmail().value(),
                user.getAccountType(),
                user.getRoles().stream().map(Enum::name).sorted().toList()
        );
    }
}
