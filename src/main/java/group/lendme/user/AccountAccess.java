// LendMe integration authored by Wilson Mutua.
package group.lendme.user;

/**
 * Whether a user may sign in right now, and if not, why.
 * Decided by {@link User#accountAccess(java.time.Instant)} so the rules live with the data;
 * the web layer only translates a refusal into an HTTP error.
 */
public enum AccountAccess {
    ALLOWED,
    DISABLED,
    LOCKED,
    EMAIL_NOT_VERIFIED;

    public boolean isAllowed() {
        return this == ALLOWED;
    }
}
