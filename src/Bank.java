import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Управляет счетами банка. Все суммы указаны в копейках.
 */
public final class Bank {
    private final Map<Integer, Account> accounts = new ConcurrentHashMap<>();
    private final TransactionLog log = new TransactionLog();

    /**
     * Возвращает записи в порядке выполнения операций.
     *
     * @return неизменяемая копия журнала
     */
    public List<Transaction> getTransactions() {
        return log.snapshot();
    }

    /**
     * Открывает счёт с заданным остатком.
     *
     * @param initialBalance начальный баланс
     * @return номер нового счёта
     * @throws IllegalArgumentException если начальный баланс отрицательный
     */
    public synchronized int openAccount(long initialBalance) {
        Account account = new Account(accounts.size() + 1, initialBalance);
        account.lock.lock();
        try {
            accounts.put(account.id, account);
            log.add(Transaction.Type.OPEN, null, account.id, initialBalance, true);
        } finally {
            account.lock.unlock();
        }
        return account.id;
    }

    /**
     * Возвращает остаток на счёте.
     *
     * @param id номер счёта
     * @return текущий баланс
     */
    public long getBalance(int id) {
        Account account = account(id);
        account.lock.lock();
        try {
            return account.getBalance();
        } finally {
            account.lock.unlock();
        }
    }

    /**
     * Подсчитывает общую сумму на счетах банка.
     *
     * @return сумма остатков
     */
    public synchronized long getTotalBalance() {
        // Пока открытие счетов приостановлено, их номера идут от 1 до size().
        int count = accounts.size();
        for (int id = 1; id <= count; id++) {
            accounts.get(id).lock.lock();
        }
        try {
            long total = 0;
            for (Account account : accounts.values()) {
                total = Math.addExact(total, account.getBalance());
            }
            return total;
        } finally {
            for (int id = count; id >= 1; id--) {
                accounts.get(id).lock.unlock();
            }
        }
    }

    /**
     * Пополняет счёт.
     *
     * @param id номер счёта
     * @param amount сумма пополнения
     * @throws ArithmeticException если новый баланс не помещается в long
     */
    public void deposit(int id, long amount) {
        checkAmount(amount);
        Account account = account(id);
        account.lock.lock();
        try {
            account.deposit(amount);
            log.add(Transaction.Type.DEPOSIT, null, id, amount, true);
        } finally {
            account.lock.unlock();
        }
    }

    /**
     * Снимает деньги при достаточном остатке.
     *
     * @param id номер счёта
     * @param amount сумма снятия
     * @return удалось ли снять деньги
     */
    public boolean withdraw(int id, long amount) {
        checkAmount(amount);
        Account account = account(id);
        account.lock.lock();
        try {
            boolean success = account.withdraw(amount);
            log.add(Transaction.Type.WITHDRAW, id, null, amount, success);
            return success;
        } finally {
            account.lock.unlock();
        }
    }

    /**
     * Переводит деньги между разными счетами.
     *
     * @param fromId номер счёта отправителя
     * @param toId номер счёта получателя
     * @param amount сумма перевода
     * @return удалось ли выполнить перевод
     */
    public boolean transfer(int fromId, int toId, long amount) {
        checkAmount(amount);
        if (fromId == toId) {
            throw new IllegalArgumentException("Для перевода нужны разные счета");
        }
        Account from = account(fromId);
        Account to = account(toId);
        // Встречные переводы захватывают блокировки в одном порядке.
        Account first = fromId < toId ? from : to;
        Account second = fromId < toId ? to : from;
        first.lock.lock();
        second.lock.lock();
        try {
            if (from.getBalance() < amount) {
                log.add(Transaction.Type.TRANSFER, fromId, toId, amount, false);
                return false;
            }

            // При переполнении баланса получателя деньги остаются у отправителя.
            to.deposit(amount);
            from.withdraw(amount);
            log.add(Transaction.Type.TRANSFER, fromId, toId, amount, true);
            return true;
        } finally {
            second.lock.unlock();
            first.lock.unlock();
        }
    }

    private static void checkAmount(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма должна быть положительной");
        }
    }

    private Account account(int id) {
        Account result = accounts.get(id);
        if (result == null) {
            throw new IllegalArgumentException("Неизвестный счёт №" + id);
        }
        return result;
    }
}
