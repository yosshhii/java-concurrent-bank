import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/**
 * Проверяет операции банка и согласованность журнала.
 */
public final class BankTest {
    private BankTest() {
    }

    /**
     * Запускает последовательные и многопоточные проверки.
     *
     * @param args аргументы командной строки
     * @throws Exception при ошибке в рабочем потоке или превышении времени ожидания
     */
    public static void main(String[] args) throws Exception {
        checksOperations();
        rejectsInvalidAmountsAndAccounts();
        preservesBalancesOnOverflow();
        runsOppositeTransfers();
        checksConcurrentWithdrawals();
        restoresBalancesFromLog();
        System.out.println("Все проверки банка пройдены.");
    }

    private static void checksOperations() {
        Bank bank = new Bank();
        int a = bank.openAccount(500);
        int b = bank.openAccount(0);
        List<Transaction> initial = bank.getTransactions();
        bank.deposit(a, 200);
        check(bank.withdraw(a, 300), "Снятие");
        check(!bank.withdraw(a, 401), "Превышение остатка");
        check(bank.transfer(a, b, 400), "Перевод всего остатка");
        check(!bank.transfer(a, b, 1), "Перевод с пустого счёта");
        check(bank.getBalance(a) == 0 && bank.getBalance(b) == 400, "Итоговые остатки");
        check(initial.size() == 2, "Изменился старый снимок журнала");
        List<Transaction> log = bank.getTransactions();
        check(log.size() == 7 && !log.get(4).success() && !log.get(6).success(), "Учёт отказов");
        check(log.get(2).type() == Transaction.Type.DEPOSIT && log.get(2).toId() == a, "Пополнение");
        check(log.get(3).type() == Transaction.Type.WITHDRAW && log.get(3).fromId() == a, "Снятие");
    }

    private static void rejectsInvalidAmountsAndAccounts() {
        Bank bank = new Bank();
        int id = bank.openAccount(100);
        expectInvalid(() -> bank.openAccount(-1));
        expectInvalid(() -> bank.deposit(id, 0));
        expectInvalid(() -> bank.withdraw(id, -1));
        expectInvalid(() -> bank.transfer(id, id, 1));
        expectInvalid(() -> bank.transfer(id, 25, 1));
        expectInvalid(() -> bank.transfer(id, 25, -5));
        expectInvalid(() -> bank.getBalance(0));
        check(bank.getTotalBalance() == 100 && bank.getTransactions().size() == 1, "Ошибка проверки данных");
    }

    private static void preservesBalancesOnOverflow() {
        Bank bank = new Bank();
        int a = bank.openAccount(1);
        int b = bank.openAccount(Long.MAX_VALUE);
        try {
            bank.transfer(a, b, 1);
            throw new AssertionError("Переполнение не обнаружено");
        } catch (ArithmeticException expected) {
            check(bank.getBalance(a) == 1 && bank.getBalance(b) == Long.MAX_VALUE, "Потеря денег");
        }
    }

    private static void runsOppositeTransfers() throws Exception {
        Bank bank = new Bank();
        int a = bank.openAccount(10_000);
        int b = bank.openAccount(10_000);
        runTogether(() -> transferMany(bank, a, b), () -> transferMany(bank, b, a), () -> {
            for (int i = 0; i < 1_000; i++) {
                check(bank.getTotalBalance() == 20_000, "Неверная сумма во время перевода");
            }
        });
        check(bank.getBalance(a) == 10_000 && bank.getBalance(b) == 10_000, "Встречные переводы");
    }

    private static void transferMany(Bank bank, int from, int to) {
        for (int i = 0; i < 10_000; i++) {
            check(bank.transfer(from, to, 1), "Неожиданный отказ");
        }
    }

    private static void checksConcurrentWithdrawals() throws Exception {
        Bank bank = new Bank();
        int id = bank.openAccount(1_000);
        Runnable withdraw = () -> {
            for (int i = 0; i < 500; i++) {
                bank.withdraw(id, 1);
            }
        };
        runTogether(withdraw, withdraw, withdraw, withdraw);
        long successes = bank.getTransactions().stream()
                .filter(t -> t.type() == Transaction.Type.WITHDRAW && t.success()).count();
        check(successes == 1_000 && bank.getBalance(id) == 0, "Одновременное снятие");
    }

    private static void restoresBalancesFromLog() throws Exception {
        Bank bank = new Bank();
        int[] ids = new int[30];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = bank.openAccount(50_000);
        }
        int count = 50_003;
        int success = TransferTask.runTransfers(bank, ids, count, 8);
        List<Transaction> log = bank.getTransactions();
        check(log.size() == count + ids.length, "Пропущены операции");
        long[] balances = new long[ids.length + 1];
        int completed = 0;
        for (Transaction entry : log) {
            if (entry.type() == Transaction.Type.OPEN) {
                balances[entry.toId()] = entry.amount();
                continue;
            }
            int from = entry.fromId();
            int to = entry.toId();
            check(from != to && entry.amount() > 0, "Неверные параметры перевода");
            check(entry.success() == (balances[from] >= entry.amount()), "Неверный результат перевода");
            if (entry.success()) {
                balances[from] -= entry.amount();
                balances[to] += entry.amount();
                completed++;
            }
        }
        for (int id : ids) {
            check(bank.getBalance(id) == balances[id] && balances[id] >= 0, "Остаток счёта №" + id);
        }
        check(completed == success && bank.getTotalBalance() == 1_500_000, "Итоги переводов");
    }

    private static void runTogether(Runnable... actions) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<FutureTask<Void>> tasks = new ArrayList<>();
        for (Runnable action : actions) {
            FutureTask<Void> task = new FutureTask<>(() -> {
                start.await();
                action.run();
                return null;
            });
            tasks.add(task);
            Thread thread = new Thread(task);
            thread.setDaemon(true);
            thread.start();
        }
        start.countDown();
        for (FutureTask<Void> task : tasks) {
            task.get(15, TimeUnit.SECONDS);
        }
    }

    private static void expectInvalid(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Ожидалась ошибка в аргументах");
        } catch (IllegalArgumentException expected) {
            // Банк отклонил некорректную операцию.
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
