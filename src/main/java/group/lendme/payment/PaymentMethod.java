package group.lendme.payment;

import java.util.Locale;
import java.util.regex.Pattern;

public enum PaymentMethod {
    MPESA("M-Pesa", "^[A-Z0-9]{10}$", "An M-Pesa receipt is 10 letters or digits, e.g. SLK4H7X2PQ"),
    BANK_TRANSFER("Bank transfer", "^[A-Z0-9-]{4,30}$", "A bank reference is 4 to 30 letters, digits or dashes"),
    CASH("Cash", "^[A-Z0-9 /-]{1,30}$", "A cash receipt number is up to 30 letters, digits, spaces, / or -");

    private final String label;
    private final Pattern format;
    private final String formatHint;

    PaymentMethod(String label, String pattern, String formatHint) {
        this.label = label;
        this.format = Pattern.compile(pattern);
        this.formatHint = formatHint;
    }

    String label() {
        return label;
    }

    String normalize(String reference) {
        String cleaned = reference == null ? "" : reference.trim().toUpperCase(Locale.ROOT);
        if (!format.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(formatHint);
        }
        return cleaned;
    }
}
