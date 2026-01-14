import java.util.concurrent.locks.ReentrantLock;

public class Highway {

    private int highwayDistance = 0;
    private boolean useSync = false;
    private final ReentrantLock lock = new ReentrantLock();

    public void setUseSync(boolean useSync) {
        this.useSync = useSync;
    }

    public void incrementDistance() {
        if (useSync) {
            // ✅ Correct, synchronized version
            lock.lock();
            try {
                highwayDistance++;
            } finally {
                lock.unlock();
            }
        } else {
            // ⚠️ INTENTIONALLY RACY VERSION
            // Break the atomic ++ into read + delay + write
            int temp = highwayDistance;              // read

            try {
                Thread.sleep(2);                     // small delay to increase overlap
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            highwayDistance = temp + 1;              // write
        }
    }

    public int getHighwayDistance() {
        if (useSync) {
            lock.lock();
            try {
                return highwayDistance;
            } finally {
                lock.unlock();
            }
        } else {
            return highwayDistance;
        }
    }

    public boolean isUsingSync() {
        return useSync;
    }
}
