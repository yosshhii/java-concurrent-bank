import java.time.Instant;

/**
 * Описывает одну операцию банка.
 *
 * @param time время записи
 * @param type вид операции
 * @param fromId счёт списания или null
 * @param toId счёт зачисления или null
 * @param amount сумма в копейках
 * @param success признак успешного выполнения
 */
public record Transaction(Instant time, Type type, Integer fromId, Integer toId,
                          long amount, boolean success) {
    /**
     * Виды банковских операций.
     */
    public enum Type {
        /** Открытие счёта. */
        OPEN,
        /** Пополнение. */
        DEPOSIT,
        /** Снятие. */
        WITHDRAW,
        /** Перевод. */
        TRANSFER
    }
}
