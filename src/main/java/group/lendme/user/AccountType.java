package group.lendme.user;

/**
 * What a user signed up to do on LendMe. Chosen at registration.
 * Separate from Role, which holds platform permissions (USER, ADMIN).
 */
public enum AccountType {
    BORROWER,
    LENDER
}
