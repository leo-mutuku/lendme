package group.lendme.transaction.dto;

import group.lendme.payment.PaymentReceipt;
import group.lendme.transaction.Transaction;
import group.lendme.transaction.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * @param direction IN or OUT from the logged-in user's side; null in the admin list
 */
public record TransactionResponse(
        UUID id,
        TransactionType type,
        LocalDate date,
        BigDecimal amount,
        UUID loanId,
        String from,
        String to,
        PaymentReceipt receipt,     // null for payments recorded before receipts existed
        Direction direction
) {
    public enum Direction { IN, OUT }

    /** For a member: says whether the money came in to them or went out. */
    public static TransactionResponse forUser(Transaction t, UUID userId) {
        return of(t, t.isIncomingFor(userId) ? Direction.IN : Direction.OUT);
    }

    /** For an admin: both sides, no direction. */
    public static TransactionResponse forAdmin(Transaction t) {
        return of(t, null);
    }

    private static TransactionResponse of(Transaction t, Direction direction) {
        return new TransactionResponse(t.id(), t.type(), t.date(), t.amount(), t.loan().getId(),
                t.from().getFullName(), t.to().getFullName(), t.receipt(), direction);
    }
}
