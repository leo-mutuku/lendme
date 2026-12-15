package group.lendme.payment;

import java.util.regex.Pattern;

/**
 * How money was paid outside LendMe (payments are simulated: members pay each other
 * directly and record the receipt here).
 *
 * Polymorphism: each method knows what its own receipt looks like, so there is
 * no if/else on the method anywhere else.
 */
public enum PaymentMethod {

    /** The confirmation SMS code, e.g. SLK4H7X2PQ. */
    MPESA("M-Pesa", "^[A-Z0-9]{10}$", "An M-Pesa receipt is 10 letters or digits, e.g. SLK4H7X2PQ"),

    /** The bank's transaction reference. */
    BANK_TRANSFER("Bank transfer", "^[A-Z0-9-]{4,30}$", "A bank reference is 4 to 30 letters, digits or dashes"),

    /** The number on a hand-written receipt. */
    CASH("Cash", "^[A-Z0-9 /-]{1,30}$", "A cash receipt number is up to 30 letters, digits, spaces, / or -");

    private final String label;
    private final Pattern format;
    private final String formatHint;

    PaymentMethod(String label, String format, String formatHint) {
        this.label = label;
        this.format = Pattern.compile(format);
        this.formatHint = formatHint;
    }

    /** Shown to people, e.g. in emails: "M-Pesa". */
    public String label() {
        return label;
    }

    /**
     * Cleans a typed receipt (trims, upper-cases) and checks it has this method's format.
     *
     * @throws IllegalArgumentException with a message saying what the receipt should look like
     */
    public String normalize(String reference) {
        String cleaned = reference == null ? "" : reference.trim().toUpperCase();
        if (!format.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(formatHint);
        }
        return cleaned;
    }
}
