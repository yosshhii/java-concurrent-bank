import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Хранит историю операций и отказов из-за нехватки средств.
 */
final class TransactionLog {
    private final List<Transaction> entries = new ArrayList<>();

    synchronized void add(Transaction.Type type, Integer fromId, Integer toId,
                          long amount, boolean success) {
        entries.add(new Transaction(Instant.now(), type, fromId, toId, amount, success));
    }

    synchronized List<Transaction> snapshot() {
        return List.copyOf(entries);
    }
}
