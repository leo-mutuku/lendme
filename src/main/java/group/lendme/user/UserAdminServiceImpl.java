package group.lendme.user;

import group.lendme.common.dto.PageResponse;
import group.lendme.user.dto.MemberResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserAdminServiceImpl implements UserAdminService {

    private final UserRepository users;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MemberResponse> list(MemberStatus status, String search, Pageable pageable) {
        Specification<User> filter = Specification.unrestricted();
        if (status != null) {
            filter = filter.and((root, query, builder) -> switch (status) {
                case DISABLED -> builder.isFalse(root.get("enabled"));
                case EMAIL_NOT_VERIFIED -> builder.and(builder.isTrue(root.get("enabled")),
                        builder.isFalse(root.get("emailVerified")));
                case KYC_PENDING -> builder.and(builder.isTrue(root.get("enabled")),
                        builder.isTrue(root.get("emailVerified")), builder.isFalse(root.get("kycVerified")));
                case VERIFIED -> builder.and(builder.isTrue(root.get("enabled")),
                        builder.isTrue(root.get("emailVerified")), builder.isTrue(root.get("kycVerified")));
            });
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            filter = filter.and((root, query, builder) -> builder.or(
                    builder.like(builder.lower(root.get("firstName")), pattern),
                    builder.like(builder.lower(root.get("lastName")), pattern),
                    builder.like(builder.lower(root.get("email").as(String.class)), pattern),
                    builder.like(root.get("phoneNumber").as(String.class), pattern),
                    builder.like(root.get("idNumber"), pattern)));
        }
        return PageResponse.of(users.findAll(filter, pageable), MemberResponse::from);
    }
}
