// LendMe integration authored by Wilson Mutua.
package group.lendme.user;

import group.lendme.common.dto.PageResponse;
import group.lendme.user.dto.MemberResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Served at /api/v1/admin/members. /admin/** needs the ADMIN role (SecurityConfig). */
@RestController
@RequestMapping("/admin/members")
@RequiredArgsConstructor
@Tag(name = "Admin: members", description = "List members and verify their identity (KYC)")
public class UserAdminController {

    private final UserAdminService userAdminService;

    @GetMapping
    @Operation(summary = "Members, newest first", description = "Filter by status and search name, email, phone or ID number.")
    public PageResponse<MemberResponse> list(@RequestParam(required = false) MemberStatus status,
                                             @RequestParam(required = false) String search,
                                             @RequestParam(defaultValue = "0") @Min(0) int page,
                                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return userAdminService.list(status, search, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/counts")
    @Operation(summary = "Number of members in each status")
    public Map<MemberStatus, Long> counts() {
        return userAdminService.countByStatus();
    }

    @PostMapping("/{userId}/verify")
    @Operation(summary = "Verify a member's identity (KYC)", description = "Lets them lend. Emails the member.")
    public MemberResponse verify(@PathVariable UUID userId) {
        return userAdminService.verifyKyc(userId);
    }
}
