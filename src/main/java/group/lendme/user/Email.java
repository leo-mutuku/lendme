package group.lendme.user;
import java.util.Locale;
import java.util.regex.Pattern;

/** An email address, always stored lower-case. */
public record Email(String value) {

    private static final Pattern SIMPLE = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public Email {
        if (value == null || !SIMPLE.matcher(value.trim()).matches()) {
            throw new IllegalArgumentException("Invalid email address");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * The address with most of the name hidden, e.g. le****@gmail.com,
     * safe to show to someone who has only typed a phone number.
     */
    public String masked() {
        int at = value.indexOf('@');
        String name = value.substring(0, at);
        String visible = name.substring(0, Math.min(2, name.length()));
        return visible + "****" + value.substring(at);
    }

    @Override
    public String toString() { return value; }
}
