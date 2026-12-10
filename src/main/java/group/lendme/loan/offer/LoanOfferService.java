package group.lendme.loan.offer;

import group.lendme.common.dto.PageResponse;
import group.lendme.loan.offer.dto.OfferRequest;
import group.lendme.loan.offer.dto.OfferResponse;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Lenders publish loan offers; borrowers browse them.
 */
public interface LoanOfferService {

    OfferResponse create(UUID lenderId, OfferRequest req);

    /** Open offers any logged-in user can apply to, optionally filtered. */
    PageResponse<OfferResponse> browse(BigDecimal amount, Integer termMonths, BigDecimal maxRate,
                                       Pageable pageable);

    PageResponse<OfferResponse> mine(UUID lenderId, Pageable pageable);

    /** Anyone can see an OPEN offer; other statuses only the owner. */
    OfferResponse get(UUID offerId, UUID userId);

    OfferResponse update(UUID offerId, UUID userId, OfferRequest req);

    OfferResponse pause(UUID offerId, UUID userId);

    OfferResponse resume(UUID offerId, UUID userId);

    OfferResponse close(UUID offerId, UUID userId);
}
