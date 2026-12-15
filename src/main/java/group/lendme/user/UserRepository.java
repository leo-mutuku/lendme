package group.lendme.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByPhoneNumber(PhoneNumber phoneNumber);

    Optional<User> findByEmail(Email email);

    boolean existsByPhoneNumber(PhoneNumber phoneNumber);

    boolean existsByEmail(Email email);

    boolean existsByIdNumber(NationalId idNumber);

    /** Members who joined in a period (reports). */
    List<User> findByCreatedAtBetween(Instant from, Instant to);

    @Query("select count(u) from User u join u.accountTypes t where t = :type")
    long countByAccountType(@Param("type") AccountType type);
}
