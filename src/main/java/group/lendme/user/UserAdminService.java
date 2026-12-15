package group.lendme.user;

import group.lendme.common.dto.PageResponse;
import group.lendme.user.dto.MemberResponse;
import org.springframework.data.domain.Pageable;

import java.util.Map;
import java.util.UUID;

/**
 * Admin work on members: list and filter them, and verify their identity (KYC).
 * UserAdminController depends on this interface; UserAdminServiceImpl is the implementation.
 */
public interface UserAdminService {

    /** @param status null for every status;  @param search part of name, email, phone or ID number */
    PageResponse<MemberResponse> list(MemberStatus status, String search, Pageable pageable);

    /** How many members are in each status, for the filter tabs. */
    Map<MemberStatus, Long> countByStatus();

    /** Verifies the member's identity (User#verifyIdentity), so they can lend, and emails them. */
    MemberResponse verifyKyc(UUID userId);
}
