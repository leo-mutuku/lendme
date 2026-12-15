// LendMe integration authored by Wilson Mutua.
package group.lendme.user;

import group.lendme.auth.dto.UserSummary;
import group.lendme.common.exception.BusinessRuleException;
import group.lendme.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository users;

    @Transactional(readOnly = true)
    @Override
    public UserSummary me(UUID userId, AccountType mode) {
        return UserSummary.from(find(userId), mode);
    }

    @Transactional
    @Override
    public UserSummary addAccountType(UUID userId, AccountType mode, AccountType type) {
        User user = find(userId);
        user.addAccountType(type);
        return UserSummary.from(user, mode);
    }

    @Transactional
    @Override
    public UserSummary removeAccountType(UUID userId, AccountType mode, AccountType type) {
        if (type == mode) {
            throw new BusinessRuleException("ACCOUNT_TYPE_IN_USE",
                    "You are using LendMe as a " + type.name().toLowerCase() + ". Switch mode before turning it off.");
        }
        User user = find(userId);
        user.removeAccountType(type);
        return UserSummary.from(user, mode);
    }

    private User find(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }
}
