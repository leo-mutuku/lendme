// LendMe integration authored by Wilson Mutua.
package group.lendme.user;

import group.lendme.auth.dto.UserSummary;

import java.util.UUID;

/**
 * The logged-in user's own account settings.
 * Controllers depend on this interface; UserServiceImpl is the implementation.
 */
public interface UserService {

    /** @param mode the current session's mode (from the access token), echoed back in the summary */
    UserSummary me(UUID userId, AccountType mode);

    /** Turn on borrowing or lending. LENDER needs KYC (see User#addAccountType). */
    UserSummary addAccountType(UUID userId, AccountType mode, AccountType type);

    /** Turn off borrowing or lending. Refused for the mode this session is using, and for the last type. */
    UserSummary removeAccountType(UUID userId, AccountType mode, AccountType type);
}
