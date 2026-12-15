package group.lendme.transaction;

import group.lendme.transaction.dto.TransactionResponse;
import group.lendme.user.AccountType;

import java.util.List;
import java.util.UUID;

/**
 * Money movements (disbursements and repayments), newest first.
 * Controllers depend on this interface; TransactionServiceImpl is the implementation.
 */
public interface TransactionService {

    /** The session's movements: as BORROWER on loans I took, as LENDER on loans I gave. */
    List<TransactionResponse> mine(UUID userId, AccountType mode);

    /** Every movement on the platform (admin). */
    List<TransactionResponse> all();
}
