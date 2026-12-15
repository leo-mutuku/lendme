package group.lendme.user;

import group.lendme.common.entity.BaseEntity;
import group.lendme.common.exception.BusinessRuleException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * A person on LendMe. accountTypes says what they may do: borrow, lend, or both.
 * On each Loan they still take the borrower or lender position.
 *
 * Inheritance:   extends BaseEntity (id, createdAt, updatedAt, version).
 * Encapsulation: no setters; state changes only through business methods.
 */
@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA needs it; nobody else should use it
public class User extends BaseEntity {

    @Column(name = "first_name", nullable = false, length = 75)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 75)
    private String lastName;

    /** E.164 format, e.g. +254712345678 */
    @Column(name = "phone_number", nullable = false, unique = true, length = 13)
    private PhoneNumber phoneNumber;

    /** Kenyan national ID. Required for new users; NULL only for users created before V12. */
    @Column(name = "id_number", unique = true, length = NationalId.MAX_LENGTH)
    private NationalId idNumber;

    /** Borrower, lender or both. Never empty. Stored in the user_account_types table. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_account_types", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private Set<AccountType> accountTypes = new HashSet<>();

    /** Optional. Stored lower-case. */
    @Column(name = "email", unique = true)
    private Email email;


    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    /** Platform permissions (USER, ADMIN). Stored in the user_roles table. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Set<Role> roles = new HashSet<>();

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "kyc_verified", nullable = false)
    private boolean kycVerified;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    public User(String firstName, String lastName, NationalId idNumber, AccountType accountType,
                PhoneNumber phoneNumber, Email email, String passwordHash) {
        this.firstName = requireText(firstName, "firstName");
        this.lastName = requireText(lastName, "lastName");
        this.idNumber = Objects.requireNonNull(idNumber, "idNumber is required");
        this.accountTypes.add(Objects.requireNonNull(accountType, "accountType is required"));
        this.phoneNumber = Objects.requireNonNull(phoneNumber, "phoneNumber is required");
        this.email = email;                       // optional
        this.passwordHash = requireText(passwordHash, "passwordHash");
        this.roles.add(Role.USER);
        this.enabled = true;
        this.failedLoginAttempts = 0;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    // ---------- roles ----------

    /** Read-only view so nobody can modify roles directly. */
    public Set<Role> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    public void grantRole(Role role) {
        roles.add(role);
    }

    public void revokeRole(Role role) {
        if (role == Role.USER) {
            throw new IllegalStateException("The USER role cannot be removed; disable the account instead");
        }
        roles.remove(role);
    }

    // ---------- account types (borrower / lender) ----------

    /** Read-only view; use addAccountType / removeAccountType to change it. */
    public Set<AccountType> getAccountTypes() {
        return Collections.unmodifiableSet(accountTypes);
    }

    public boolean has(AccountType type) {
        return accountTypes.contains(type);
    }

    /**
     * Turns on borrowing or lending. Lending money needs a KYC-verified identity,
     * so LENDER can only be added after KYC.
     */
    public void addAccountType(AccountType type) {
        Objects.requireNonNull(type, "type is required");
        if (type == AccountType.LENDER && !kycVerified) {
            throw new BusinessRuleException("KYC_REQUIRED", "Verify your identity (KYC) before you start lending.");
        }
        accountTypes.add(type);
    }

    /** Turns off borrowing or lending. At least one must stay on. */
    public void removeAccountType(AccountType type) {
        if (accountTypes.contains(type) && accountTypes.size() == 1) {
            throw new BusinessRuleException("LAST_ACCOUNT_TYPE", "You need to keep at least one of borrower or lender.");
        }
        accountTypes.remove(type);
    }

    /**
     * The mode a new login session starts in: the user's only account type.
     * Empty when they have both, because then they must choose (see AuthService#chooseMode).
     */
    public Optional<AccountType> defaultMode() {
        return accountTypes.size() == 1 ? Optional.of(accountTypes.iterator().next()) : Optional.empty();
    }

    // ---------- login state ----------

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** May this user sign in now? Checked in the order a user should fix the problems. */
    public AccountAccess accountAccess(Instant now) {
        if (!enabled) return AccountAccess.DISABLED;
        if (isLocked(now)) return AccountAccess.LOCKED;
        if (!emailVerified) return AccountAccess.EMAIL_NOT_VERIFIED;
        return AccountAccess.ALLOWED;
    }

    /** @return true if this failed attempt caused the account to be locked */
    public boolean recordFailedLogin(int maxAttempts, Duration lockDuration, Instant now) {
        failedLoginAttempts++;
        if (failedLoginAttempts >= maxAttempts) {
            lockedUntil = now.plus(lockDuration);
            failedLoginAttempts = 0;
            return true;
        }
        return false;
    }

    public void recordSuccessfulLogin(Instant now) {
        failedLoginAttempts = 0;
        lockedUntil = null;
        lastLoginAt = now;
    }

    // ---------- account management ----------

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public void changeName(String firstName, String lastName) {
        this.firstName = requireText(firstName, "firstName");
        this.lastName = requireText(lastName, "lastName");
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = requireText(newPasswordHash, "passwordHash");
    }

    /** The user proved they own the email address (OTP confirmed). */
    public void markEmailVerified() {
        this.emailVerified = true;
    }

    public void disable() {
        this.enabled = false;
    }

    public void enable() {
        this.enabled = true;
    }

    public void unlock() {
        this.lockedUntil = null;
        this.failedLoginAttempts = 0;
    }

    // ---------- capabilities (not roles) ----------

    public void markKycVerified() {
        this.kycVerified = true;
    }

    /**
     * An admin confirms the member's identity (KYC), which lets them lend.
     * Only a member who is waiting for it can be verified: enabled, email confirmed, not yet verified.
     */
    public void verifyIdentity() {
        MemberStatus status = memberStatus();
        if (status != MemberStatus.KYC_PENDING) {
            throw new BusinessRuleException("NOT_AWAITING_KYC",
                    "Only members waiting for verification can be verified (this one is " + status + ").");
        }
        markKycVerified();
    }

    /** Where this member stands; UserSpecifications#hasStatus filters with the same rules. */
    public MemberStatus memberStatus() {
        if (!enabled) return MemberStatus.DISABLED;
        if (!emailVerified) return MemberStatus.EMAIL_NOT_VERIFIED;
        if (!kycVerified) return MemberStatus.KYC_PENDING;
        return MemberStatus.VERIFIED;
    }

    /** Any active, verified user may lend. Borrowing and lending are not roles. */
    public boolean canLend() {
        return enabled && kycVerified;
    }

    public boolean canBorrow() {
        return enabled;
    }
}
