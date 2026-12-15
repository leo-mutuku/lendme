package group.lendme.user;

/**
 * Where a member stands, as the admin sees it. Worked out from the user's flags
 * (see User#memberStatus), in the order a member moves through them.
 */
public enum MemberStatus {
    /** Registered but hasn't confirmed the email code yet. */
    EMAIL_NOT_VERIFIED,
    /** Email confirmed; waiting for an admin to verify their identity (KYC). */
    KYC_PENDING,
    /** Identity verified: may lend. */
    VERIFIED,
    /** Switched off by an admin. */
    DISABLED
}
