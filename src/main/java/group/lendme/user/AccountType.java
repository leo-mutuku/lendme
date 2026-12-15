package group.lendme.user;

public enum AccountType {
    BORROWER,
    LENDER;

    public static AccountType fromMode(String claim) {
        return claim == null ? null : valueOf(claim);
    }
}
