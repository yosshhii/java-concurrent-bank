import java.math.BigDecimal;
import java.util.concurrent.ExecutionException;

/**
 * Запускает переводы между счетами банка.
 */
public final class Main {
    private Main() {
    }

    /**
     * Сравнивает сумму остатков до и после переводов.
     *
     * @param args число переводов и число потоков
     * @throws InterruptedException при прерывании ожидания
     * @throws ExecutionException при ошибке в рабочем потоке
     */
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        int count = args.length > 0 ? Integer.parseInt(args[0]) : 10_000;
        int threads = args.length > 1 ? Integer.parseInt(args[1]) : 8;
        Bank bank = new Bank();
        int[] ids = new int[20];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = bank.openAccount(100_000);
        }

        long before = bank.getTotalBalance();
        System.out.println("Счетов: " + ids.length + ", потоков: " + threads);
        System.out.println("До переводов: " + BigDecimal.valueOf(before, 2) + " руб.");
        int success = TransferTask.runTransfers(bank, ids, count, threads);
        long after = bank.getTotalBalance();
        System.out.println("Выполнено переводов: " + success + " из " + count);
        System.out.println("Недостаточно средств: " + (count - success));
        System.out.println("После переводов: " + BigDecimal.valueOf(after, 2) + " руб.");
        if (before != after) {
            throw new IllegalStateException("Общая сумма изменилась");
        }
    }
}
