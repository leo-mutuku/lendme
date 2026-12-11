package group.lendme.user;

import group.lendme.common.dto.PageResponse;
import group.lendme.user.dto.MemberResponse;
import org.springframework.data.domain.Pageable;

public interface UserAdminService {

    PageResponse<MemberResponse> list(MemberStatus status, String search, Pageable pageable);
}
