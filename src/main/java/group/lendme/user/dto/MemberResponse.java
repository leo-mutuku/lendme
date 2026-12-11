package group.lendme.user.dto;

import group.lendme.user.AccountType;
import group.lendme.user.MemberStatus;
import group.lendme.user.User;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MemberResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String idNumber,
        List<AccountType> accountTypes,
        List<String> roles,
        MemberStatus status,
        Instant joinedAt,
        Instant lastLoginAt
) {
    public static MemberResponse from(User user) {
        return new MemberResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail() == null ? null : user.getEmail().value(),
                user.getPhoneNumber().value(),
                user.getIdNumber(),
                List.of(user.getAccountType()),
                user.getRoles().stream().map(Enum::name).sorted().toList(),
                user.memberStatus(),
                user.getCreatedAt(),
                user.getLastLoginAt());
    }
}
