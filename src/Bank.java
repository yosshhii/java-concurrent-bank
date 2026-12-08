import java.util.ArrayList;
import java.util.List;

/**
 * Управляет счетами банка. Все суммы указаны в копейках.
 */
public final class Bank {
    private final List<Account> accounts = new ArrayList<>();

    /**
     * Открывает счёт с заданным остатком.
     *
     * @param initialBalance начальный баланс
     * @return номер нового счёта
     * @throws IllegalArgumentException если начальный баланс отрицательный
     */
    public int openAccount(long initialBalance) {
        Account account = new Account(accounts.size() + 1, initialBalance);
        accounts.add(account);
        return account.id;
    }

    /**
     * Возвращает остаток на счёте.
     *
     * @param id номер счёта
     * @return текущий баланс
     */
    public long getBalance(int id) {
        return account(id).getBalance();
    }

    /**
     * Подсчитывает общую сумму на счетах банка.
     *
     * @return сумма остатков
     */
    public long getTotalBalance() {
        long total = 0;
        for (Account account : accounts) {
            total = Math.addExact(total, account.getBalance());
        }
        return total;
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
        account(id).deposit(amount);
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
        return account(id).withdraw(amount);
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
        if (from.getBalance() < amount) {
            return false;
        }

        // При переполнении баланса получателя деньги остаются у отправителя.
        to.deposit(amount);
        from.withdraw(amount);
        return true;
    }

    private static void checkAmount(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма должна быть положительной");
        }
    }

    private Account account(int id) {
        if (id < 1 || id > accounts.size()) {
            throw new IllegalArgumentException("Неизвестный счёт №" + id);
        }
        return accounts.get(id - 1);
    }
}
