package group.lendme.transaction.dto;

import group.lendme.payment.PaymentReceipt;
import group.lendme.transaction.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        TransactionType type,
        LocalDate date,
        BigDecimal amount,
        UUID loanId,
        String from,
        String to,
        PaymentReceipt receipt,
        Direction direction
) {
    public enum Direction { IN, OUT }
}
