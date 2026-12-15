// LendMe integration authored by Wilson Mutua.
package group.lendme.user;

import java.util.regex.Pattern;

/**
 * A Kenyan national ID number: 7 or 8 digits. It cannot exist in an invalid state.
 *
 * Value object: equal when the digits are equal, immutable, and validated once in the
 * constructor so the rest of the code never re-checks it (same pattern as Email and PhoneNumber).
 */
public record NationalId(String value) {

    /** Matches the id_number column (VARCHAR(8)). */
    public static final int MAX_LENGTH = 8;

    private static final Pattern KENYAN_ID = Pattern.compile("^\\d{7,8}$");

    public NationalId {
        if (value == null || !KENYAN_ID.matcher(value.trim()).matches()) {
            throw new IllegalArgumentException("ID number must be a valid Kenyan ID number (7 or 8 digits)");
        }
        value = value.trim();
    }

    @Override
    public String toString() { return value; }
}
