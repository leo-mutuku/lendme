package group.lendme.loan;

import group.lendme.loan.dto.LoanResponse;
import group.lendme.loan.dto.RepaymentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/loans")
@RequiredArgsConstructor
@Tag(name = "Loans", description = "Approved loans: view and repay")
public class LoanController {

    private final LoanService loanService;

    @GetMapping("/mine")
    @Operation(summary = "My loans", description = "Loans where I am the borrower or the lender.")
    public List<LoanResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return loanService.mine(userId(jwt));
    }

    @GetMapping("/{loanId}")
    @Operation(summary = "One loan with its repayments")
    public LoanResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID loanId) {
        return loanService.get(loanId, userId(jwt));
    }

    @PostMapping("/{loanId}/repayments")
    @Operation(summary = "Repay part or all of the balance (borrower only)",
            description = "Refused if the loan is completed or defaulted, or if the amount is more than the balance.")
    public LoanResponse repay(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID loanId,
                              @Valid @RequestBody RepaymentRequest request) {
        return loanService.repay(loanId, userId(jwt), request);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
