package ext.vertexvis.common.util;

import java.util.concurrent.ThreadFactory;

/**
 * A {@link ThreadFactory} that creates threads with a custom name prefix.
 * <p>
 * Each thread will be named using the given pool name and a unique counter, for example:
 * <pre>
 *   MyPool-thread-1
 *   MyPool-thread-2
 * </pre>
 * </p>
 */
public class NamedThreadFactory implements ThreadFactory {
    private final String poolName;
    private int threadCount = 0;

    /**
     * Creates a new {@code NamedThreadFactory}.
     *
     * @param poolName the name prefix for all threads created by this factory (cannot be {@code null}).
     */
    public NamedThreadFactory(String poolName) {
        if (poolName == null) {
            throw new IllegalArgumentException("poolName cannot be null");
        }
        this.poolName = poolName;
    }

    /**
     * Creates a new thread with a unique name based on the pool name.
     *
     * @param r the runnable to run inside the new thread
     * @return the created thread
     */
    @Override
    public synchronized Thread newThread(Runnable r) {
        Thread t = new Thread(r);
        t.setName(poolName + "-thread-" + (++threadCount));
        t.setDaemon(false); // Threads should not be daemon by default
        return t;
    }
}
