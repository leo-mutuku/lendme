// LendMe integration authored by Wilson Mutua.
package group.lendme.auth;

import group.lendme.auth.dto.*;
import group.lendme.auth.otp.OtpPurpose;
import group.lendme.auth.otp.OtpService;
import group.lendme.auth.token.RefreshTokenService;
import group.lendme.notification.EmailService;
import group.lendme.common.exception.BadRequestException;
import group.lendme.common.exception.BusinessRuleException;
import group.lendme.common.exception.ConflictException;
import group.lendme.common.exception.ForbiddenException;
import group.lendme.common.exception.UnauthorizedException;
import group.lendme.config.SecurityProperties;
import group.lendme.user.AccountType;
import group.lendme.user.Email;
import group.lendme.user.NationalId;
import group.lendme.user.PhoneNumber;
import group.lendme.user.User;
import group.lendme.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String INVALID_OTP = "The code is invalid or has expired";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final TokenService tokenService;
    private final RefreshTokenService refreshTokenService;
    private final EmailService emailService;
    private final SecurityProperties props;

    /** Hash of a random password, compared against when the user doesn't exist so timing doesn't reveal it. */
    private String dummyHash;

    // ---------- register ----------

    @Transactional
    @Override
    public MessageResponse register(RegisterRequest req) {
        PhoneNumber phone = new PhoneNumber(req.phoneNumber());
        Email email = new Email(req.email());
        NationalId idNumber = new NationalId(req.idNumber());

        if (users.existsByPhoneNumber(phone)) {
            throw new ConflictException("Phone number is already registered");
        }
        if (users.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }
        if (users.existsByIdNumber(idNumber)) {
            throw new ConflictException("ID number is already registered");
        }

        User user = users.save(new User(req.firstName(), req.lastName(), idNumber, req.accountType(),
                phone, email, passwordEncoder.encode(req.password())));
        otpService.issue(user, OtpPurpose.EMAIL_VERIFICATION);

        return new MessageResponse("Account created. We sent a 6-digit code to " + email + " to verify your email.");
    }

    @Transactional
    @Override
    public AuthResponse verifyEmail(VerifyEmailRequest req) {
        User user = findByEmail(req.email())
                .orElseThrow(() -> new BadRequestException(INVALID_OTP));
        if (user.isEmailVerified()) {
            throw new BusinessRuleException("EMAIL_ALREADY_VERIFIED", "This email is already verified. Please log in.");
        }
        if (!otpService.verify(user, OtpPurpose.EMAIL_VERIFICATION, req.otp())) {
            throw new BadRequestException(INVALID_OTP);
        }

        user.markEmailVerified();
        user.recordSuccessfulLogin(Instant.now());
        return toAuthResponse(user, user.defaultMode().orElse(null));
    }

    @Transactional
    @Override
    public MessageResponse resendVerification(EmailRequest req) {
        findByEmail(req.email())
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> otpService.issue(user, OtpPurpose.EMAIL_VERIFICATION)); // cooldown: silently skip
        // same answer whether or not the email exists, so it can't be used to discover accounts
        return new MessageResponse("If that email belongs to an unverified account, a new code has been sent. "
                + "Codes can be requested once every " + otpService.resendCooldown().toSeconds() + " seconds.");
    }

    // ---------- login ----------

    // Failed-attempt counters must be saved even though we throw, so don't roll back on auth errors.
    @Transactional(noRollbackFor = {UnauthorizedException.class, ForbiddenException.class})
    @Override
    public LoginChallengeResponse login(LoginRequest req) {
        Instant now = Instant.now();
        Optional<User> found = findByIdentifier(req.identifier());

        if (found.isEmpty()) {
            passwordEncoder.matches(req.password(), dummyHash());
            throw invalidCredentials();
        }
        User user = found.get();

        if (user.isLocked(now)) {
            throw new ForbiddenException("ACCOUNT_LOCKED",
                    "Too many failed attempts. Try again later or reset your password.");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            SecurityProperties.Login cfg = props.login();
            boolean locked = user.recordFailedLogin(cfg.maxFailedAttempts(), cfg.lockDuration(), now);
            if (locked) {
                log.warn("User {} locked after too many failed logins", user.getId());
            }
            throw invalidCredentials();
        }
        ensureAllowed(user, now);

        if (props.otp().isExempt(user.getEmail())) {          // demo accounts only (OTP_EXEMPT_EMAILS)
            log.info("User {} logged in without a code (exempt demo account)", user.getId());
            user.recordSuccessfulLogin(now);
            return LoginChallengeResponse.signedIn(toAuthResponse(user, user.defaultMode().orElse(null)));
        }
        boolean sent = otpService.issue(user, OtpPurpose.LOGIN) == OtpService.IssueResult.SENT;
        return LoginChallengeResponse.sentTo(user.getEmail().masked(), sent);
    }

    @Transactional
    @Override
    public AuthResponse verifyLogin(VerifyLoginRequest req) {
        Instant now = Instant.now();
        User user = findByIdentifier(req.identifier())
                .orElseThrow(() -> new BadRequestException(INVALID_OTP));
        ensureAllowed(user, now);

        if (!otpService.verify(user, OtpPurpose.LOGIN, req.otp())) {
            throw new BadRequestException(INVALID_OTP);
        }
        user.recordSuccessfulLogin(now);
        return toAuthResponse(user, user.defaultMode().orElse(null));
    }

    // ---------- mode (borrower / lender) ----------

    @Transactional(noRollbackFor = {UnauthorizedException.class, ForbiddenException.class})
    @Override
    public AuthResponse chooseMode(UUID userId, ChooseModeRequest req) {
        RefreshTokenService.Session session = refreshTokenService.consume(req.refreshToken());
        if (!session.userId().equals(userId)) {
            throw new UnauthorizedException("INVALID_REFRESH_TOKEN", "Please log in again.");
        }
        User user = users.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("INVALID_TOKEN", "Please log in again."));
        ensureAllowed(user, Instant.now());

        if (!user.has(req.mode())) {
            throw new BusinessRuleException("ACCOUNT_TYPE_NOT_ENABLED",
                    "Turn on " + req.mode().name().toLowerCase() + " in your settings first.");
        }
        return toAuthResponse(user, req.mode());
    }

    /** Turns the user's own verdict ({@link User#accountAccess}) into the matching API error. */
    private static void ensureAllowed(User user, Instant now) {
        switch (user.accountAccess(now)) {
            case ALLOWED -> { }
            case DISABLED -> throw new ForbiddenException("ACCOUNT_DISABLED", "This account has been disabled.");
            case LOCKED -> throw new ForbiddenException("ACCOUNT_LOCKED",
                    "Too many failed attempts. Try again later or reset your password.");
            case EMAIL_NOT_VERIFIED -> throw new ForbiddenException("EMAIL_NOT_VERIFIED",
                    "Please verify your email first. Use /api/v1/auth/resend-verification to get a new code.");
        }
    }

    // ---------- forgot / reset password ----------

    @Transactional
    @Override
    public MessageResponse forgotPassword(EmailRequest req) {
        findByEmail(req.email())
                .filter(User::isEnabled)
                .ifPresent(user -> {
                    if (otpService.issue(user, OtpPurpose.PASSWORD_RESET) == OtpService.IssueResult.COOLDOWN) {
                        log.info("Password reset code for user {} not re-sent: cooldown", user.getId());
                    }
                });
        // never reveal whether the email is registered
        return new MessageResponse("If that email is registered, we sent a 6-digit code to reset your password.");
    }

    @Transactional
    @Override
    public MessageResponse resetPassword(ResetPasswordRequest req) {
        User user = findByEmail(req.email())
                .filter(User::isEnabled)
                .orElseThrow(() -> new BadRequestException(INVALID_OTP));

        if (!otpService.verify(user, OtpPurpose.PASSWORD_RESET, req.otp())) {
            throw new BadRequestException(INVALID_OTP);
        }

        user.changePassword(passwordEncoder.encode(req.newPassword()));
        user.unlock();
        user.markEmailVerified(); // receiving the code proves they own the email
        refreshTokenService.revokeAll(user.getId()); // log out every device
        return new MessageResponse("Your password has been reset. You can now log in.");
    }

    // ---------- change password (logged in) ----------

    @Transactional(noRollbackFor = {BusinessRuleException.class, ForbiddenException.class})
    @Override
    public AuthResponse changePassword(UUID userId, AccountType mode, ChangePasswordRequest req) {
        Instant now = Instant.now();
        User user = users.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("INVALID_TOKEN", "Please log in again."));

        ensureAllowed(user, now);
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            SecurityProperties.Login cfg = props.login();
            if (user.recordFailedLogin(cfg.maxFailedAttempts(), cfg.lockDuration(), now)) {
                log.warn("User {} locked after wrong current passwords on change-password", user.getId());
            }
            throw new BusinessRuleException("INVALID_CURRENT_PASSWORD", "Current password is incorrect");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("SAME_PASSWORD", "New password must be different from the current one");
        }

        user.changePassword(passwordEncoder.encode(req.newPassword()));
        user.recordSuccessfulLogin(now); // clears failed attempts
        refreshTokenService.revokeAll(user.getId());
        if (user.getEmail() != null) {
            emailService.sendPasswordChanged(user.getEmail().value(), user.getFirstName());
        }
        return toAuthResponse(user, mode);
    }

    // ---------- refresh / logout ----------

    @Transactional(noRollbackFor = {UnauthorizedException.class, ForbiddenException.class})
    @Override
    public AuthResponse refresh(RefreshTokenRequest req) {
        RefreshTokenService.Session session = refreshTokenService.consume(req.refreshToken());
        User user = users.findById(session.userId())
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Please log in again."));

        ensureAllowed(user, Instant.now());
        // keep the session's mode, unless that account type was turned off meanwhile
        AccountType mode = session.mode() != null && user.has(session.mode())
                ? session.mode()
                : user.defaultMode().orElse(null);
        return toAuthResponse(user, mode);
    }

    @Transactional
    @Override
    public void logout(RefreshTokenRequest req) {
        refreshTokenService.revoke(req.refreshToken());
    }

    // ---------- helpers ----------

    private Optional<User> findByEmail(String raw) {
        try {
            return users.findByEmail(new Email(raw));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** "+..." is treated as a phone number, anything else as an email. */
    private Optional<User> findByIdentifier(String identifier) {
        String value = identifier.trim();
        try {
            return value.startsWith("+")
                    ? users.findByPhoneNumber(new PhoneNumber(value))
                    : users.findByEmail(new Email(value));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private AuthResponse toAuthResponse(User user, AccountType mode) {
        TokenService.AccessToken access = tokenService.issueAccessToken(user, mode);
        RefreshTokenService.IssuedRefreshToken refresh = refreshTokenService.issue(user.getId(), mode);
        return AuthResponse.bearer(access.value(), access.expiresAt(),
                refresh.value(), refresh.expiresAt(), UserSummary.from(user, mode));
    }

    private static UnauthorizedException invalidCredentials() {
        return new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email/phone or password");
    }

    private String dummyHash() {
        if (dummyHash == null) {
            dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
        }
        return dummyHash;
    }
}
