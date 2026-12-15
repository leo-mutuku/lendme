// LendMe integration authored by Wilson Mutua.
package group.lendme.transaction;

import group.lendme.auth.TokenService;
import group.lendme.transaction.dto.TransactionResponse;
import group.lendme.user.AccountType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Served at /api/v1 (see WebConfig). /admin/** needs the ADMIN role (SecurityConfig). */
@RestController
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Simulated money movements: disbursements and repayments")
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping("/transactions/mine")
    @Operation(summary = "My transactions",
            description = "In borrower mode: money received and repaid. In lender mode: money lent and paid back.")
    public List<TransactionResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return transactionService.mine(UUID.fromString(jwt.getSubject()),
                AccountType.fromMode(jwt.getClaimAsString(TokenService.MODE_CLAIM)));
    }

    @GetMapping("/admin/transactions")
    @Operation(summary = "All transactions (admin)")
    public List<TransactionResponse> all() {
        return transactionService.all();
    }
}
