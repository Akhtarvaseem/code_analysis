import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Task3 {

    public static class BankStatementBatchProcessor {

        // FIX: AtomicInteger makes increment operations thread-safe without changing
        // the existing executor/threading logic.
        private final AtomicInteger processedCount = new AtomicInteger(0);

        public void process(List<StatementRecord> records) {
            ExecutorService executor = Executors.newFixedThreadPool(10);

            for (StatementRecord record : records) {
                executor.submit(() -> {
                    processRecord(record);
                    // FIX: ++ is a read-modify-write operation and is not atomic.
                    // AtomicInteger guarantees that every concurrent increment is counted.
                    processedCount.incrementAndGet();
                });
            }

            executor.shutdown();

            try {
                executor.awaitTermination(5, TimeUnit.MINUTES);
            } catch (InterruptedException e) {
                // Preserve the thread interruption status.
                Thread.currentThread().interrupt();
            }
        }

        public int getProcessedCount() {
            return processedCount.get();
        }

        private void processRecord(StatementRecord record) {
            // Existing implementation.
        }
    }

 
}
