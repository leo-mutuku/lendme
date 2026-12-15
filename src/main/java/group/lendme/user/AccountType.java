package group.lendme.user;

/**
 * What a user does on LendMe: borrow, lend, or both (turned on in settings).
 * The first one is chosen at registration.
 *
 * It is also the "mode" of a login session: a user with both types picks one
 * at login, and the access token then carries it (claim "mode", authority MODE_*).
 * Separate from Role, which holds platform permissions (USER, ADMIN).
 */
public enum AccountType {
    BORROWER,
    LENDER;

    /** Spring Security authority granted for this mode, e.g. MODE_LENDER. */
    public String authority() {
        return "MODE_" + name();
    }

    /** Reads the "mode" claim of an access token; null when no mode was chosen. */
    public static AccountType fromMode(String claim) {
        return claim == null ? null : valueOf(claim);
    }
}
