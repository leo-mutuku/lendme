// LendMe integration authored by Wilson Mutua.
package group.lendme.user;

import org.springframework.data.jpa.domain.Specification;

/** Filters for the admin member list. Null arguments mean "don't filter". */
final class UserSpecifications {

    private UserSpecifications() {}

    /** Same rules as User#memberStatus, written as a database query. */
    static Specification<User> hasStatus(MemberStatus status) {
        if (status == null) return null;
        return (root, q, cb) -> switch (status) {
            case DISABLED -> cb.isFalse(root.get("enabled"));
            case EMAIL_NOT_VERIFIED -> cb.and(cb.isTrue(root.get("enabled")), cb.isFalse(root.get("emailVerified")));
            case KYC_PENDING -> cb.and(cb.isTrue(root.get("enabled")), cb.isTrue(root.get("emailVerified")),
                    cb.isFalse(root.get("kycVerified")));
            case VERIFIED -> cb.and(cb.isTrue(root.get("enabled")), cb.isTrue(root.get("emailVerified")),
                    cb.isTrue(root.get("kycVerified")));
        };
    }

    /** Part of the name, email, phone number or ID number, ignoring case. */
    static Specification<User> matches(String text) {
        if (text == null || text.isBlank()) return null;
        String pattern = "%" + text.trim().toLowerCase() + "%";
        return (root, q, cb) -> cb.or(
                cb.like(cb.lower(root.get("firstName")), pattern),
                cb.like(cb.lower(root.get("lastName")), pattern),
                cb.like(cb.lower(root.get("email").as(String.class)), pattern),
                cb.like(root.get("phoneNumber").as(String.class), pattern),
                cb.like(root.get("idNumber").as(String.class), pattern));
    }
}
