import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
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
     * @throws IOException при ошибке записи журнала
     * @throws InterruptedException при прерывании ожидания
     * @throws ExecutionException при ошибке в рабочем потоке
     */
    public static void main(String[] args) throws InterruptedException, ExecutionException, IOException {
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
        Path file = Path.of("out", "transactions.csv");
        saveLog(bank.getTransactions(), file);
        System.out.println("Журнал: " + file.toAbsolutePath());
    }

    private static void saveLog(List<Transaction> entries, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            writer.write("Время UTC;Операция;Откуда;Куда;Сумма в копейках;Результат");
            writer.newLine();
            for (Transaction entry : entries) {
                String operation = switch (entry.type()) {
                    case OPEN -> "Открытие";
                    case DEPOSIT -> "Пополнение";
                    case WITHDRAW -> "Снятие";
                    case TRANSFER -> "Перевод";
                };
                writer.write(String.join(";", entry.time().toString(), operation,
                        Objects.toString(entry.fromId(), ""), Objects.toString(entry.toId(), ""),
                        Long.toString(entry.amount()), entry.success() ? "Выполнено" : "Недостаточно средств"));
                writer.newLine();
            }
        }
    }
}
