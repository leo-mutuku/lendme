// LendMe integration authored by Wilson Mutua.
package group.lendme.member;

import group.lendme.member.dto.BorrowerMember;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Served at /api/v1/lender/members. Needs lender mode (SecurityConfig). */
@RestController
@RequiredArgsConstructor
@Tag(name = "Lender: members", description = "Members who borrowed from me or sent me a request")
public class LenderMemberController {

    private final LenderMemberService lenderMemberService;

    @GetMapping("/lender/members")
    @Operation(summary = "My members", description = "Everyone who borrowed from me or sent a request to my offers.")
    public List<BorrowerMember> mine(@AuthenticationPrincipal Jwt jwt) {
        return lenderMemberService.membersOf(UUID.fromString(jwt.getSubject()));
    }
}
