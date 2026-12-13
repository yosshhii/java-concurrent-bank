import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Выполняет часть случайных переводов в одном потоке.
 */
final class TransferTask implements Callable<Integer> {
    private final Bank bank;
    private final int[] ids;
    private final int count;

    private TransferTask(Bank bank, int[] ids, int count) {
        this.bank = bank;
        this.ids = ids;
        this.count = count;
    }

    /**
     * Распределяет переводы между потоками с учётом остатка от деления.
     */
    static int runTransfers(Bank bank, int[] ids, int count, int threads)
            throws InterruptedException, ExecutionException {
        if (ids.length < 2 || count <= 0 || threads <= 0) {
            throw new IllegalArgumentException("Нужны хотя бы два счёта, один перевод и один поток");
        }
        int workers = Math.min(count, threads);
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < workers; i++) {
                int size = count / workers + (i < count % workers ? 1 : 0);
                results.add(pool.submit(new TransferTask(bank, ids, size)));
            }
            int success = 0;
            for (Future<Integer> result : results) {
                success += result.get();
            }
            return success;
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Выбирает разные счета и переводит от одной копейки до ста рублей.
     *
     * @return число выполненных переводов
     */
    @Override
    public Integer call() throws InterruptedException {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int success = 0;
        for (int i = 0; i < count; i++) {
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            int from = random.nextInt(ids.length);
            int to = random.nextInt(ids.length - 1);
            // Пропускаем индекс отправителя.
            if (to >= from) {
                to++;
            }
            if (bank.transfer(ids[from], ids[to], random.nextLong(1, 10_001))) {
                success++;
            }
        }
        return success;
    }
}
