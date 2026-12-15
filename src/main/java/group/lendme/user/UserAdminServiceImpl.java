package group.lendme.user;

import group.lendme.common.dto.PageResponse;
import group.lendme.common.exception.ResourceNotFoundException;
import group.lendme.notification.EmailService;
import group.lendme.user.dto.MemberResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class UserAdminServiceImpl implements UserAdminService {

    private final UserRepository users;
    private final EmailService emailService;

    @Transactional(readOnly = true)
    @Override
    public PageResponse<MemberResponse> list(MemberStatus status, String search, Pageable pageable) {
        // null means "no filter" and Specification.allOf doesn't accept nulls
        Specification<User> filter = Specification.allOf(Stream.of(
                        UserSpecifications.hasStatus(status),
                        UserSpecifications.matches(search))
                .filter(Objects::nonNull)
                .toList());
        return PageResponse.of(users.findAll(filter, pageable), MemberResponse::from);
    }

    @Transactional(readOnly = true)
    @Override
    public Map<MemberStatus, Long> countByStatus() {
        Map<MemberStatus, Long> counts = new EnumMap<>(MemberStatus.class);
        Arrays.stream(MemberStatus.values())
                .forEach(status -> counts.put(status, users.count(UserSpecifications.hasStatus(status))));
        return counts;
    }

    @Transactional
    @Override
    public MemberResponse verifyKyc(UUID userId) {
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.verifyIdentity();   // the user checks it is waiting for KYC
        emailService.sendKycVerified(user.getEmail().value(), user.getFirstName());
        return MemberResponse.from(user);
    }
}
