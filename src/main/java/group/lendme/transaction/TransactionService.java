package group.lendme.transaction;

import group.lendme.transaction.dto.TransactionResponse;

import java.util.List;

public interface TransactionService {

    List<TransactionResponse> all();
}
