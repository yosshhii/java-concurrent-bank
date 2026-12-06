/**
 * Хранит номер счёта и остаток в копейках.
 */
final class Account {
    final int id;
    private long balance;

    Account(int id, long initialBalance) {
        if (initialBalance < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть отрицательным");
        }
        this.id = id;
        balance = initialBalance;
    }

    long getBalance() {
        return balance;
    }

    void deposit(long amount) {
        balance = Math.addExact(balance, amount);
    }

    boolean withdraw(long amount) {
        if (balance < amount) {
            return false;
        }
        balance -= amount;
        return true;
    }
}
