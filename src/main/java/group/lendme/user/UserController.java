package group.lendme.user;

import group.lendme.auth.AuthService;
import group.lendme.auth.TokenService;
import group.lendme.auth.dto.AuthResponse;
import group.lendme.auth.dto.ChangePasswordRequest;
import group.lendme.auth.dto.UserSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Endpoints for the logged-in user's own account. Served at /api/v1/users (see WebConfig). */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "The logged-in user's account")
public class UserController {

    private final AuthService authService;
    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "My account", description = "Includes my account types and the mode of this session.")
    public UserSummary me(@AuthenticationPrincipal Jwt jwt) {
        return userService.me(userId(jwt), mode(jwt));
    }

    @PostMapping("/me/account-types/{type}")
    @Operation(summary = "Turn on borrowing or lending", description = "LENDER needs a KYC-verified account.")
    public UserSummary addAccountType(@AuthenticationPrincipal Jwt jwt, @PathVariable AccountType type) {
        return userService.addAccountType(userId(jwt), mode(jwt), type);
    }

    @DeleteMapping("/me/account-types/{type}")
    @Operation(summary = "Turn off borrowing or lending",
            description = "Not allowed for the mode you are using now, or for your last account type.")
    public UserSummary removeAccountType(@AuthenticationPrincipal Jwt jwt, @PathVariable AccountType type) {
        return userService.removeAccountType(userId(jwt), mode(jwt), type);
    }

    @PutMapping("/me/password")
    @Operation(summary = "Change my password",
            description = "Needs the current password. Signs out all other devices and returns new tokens for this one.")
    public AuthResponse changePassword(@AuthenticationPrincipal Jwt jwt,
                                       @Valid @RequestBody ChangePasswordRequest request) {
        return authService.changePassword(userId(jwt), mode(jwt), request);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private static AccountType mode(Jwt jwt) {
        return AccountType.fromMode(jwt.getClaimAsString(TokenService.MODE_CLAIM));
    }
}
