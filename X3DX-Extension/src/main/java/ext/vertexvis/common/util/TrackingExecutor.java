package ext.vertexvis.common.util;

import java.util.Set;
import java.util.Collections;
import java.util.HashSet;
import java.util.concurrent.*;

/**
 * A {@link ThreadPoolExecutor} that tracks running tasks and uses a blocking
 * {@link RejectedExecutionHandler} when the queue is full.
 * <p>
 * This executor provides methods to query the number of currently running and queued tasks.
 * It is useful for monitoring and controlling task execution in concurrent applications.
 * </p>
 */
public class TrackingExecutor extends ThreadPoolExecutor {

    /**
     * A thread-safe set of currently running tasks.
     */
    private final Set<Runnable> runningTasks = Collections.synchronizedSet(new HashSet<>());

    /**
     * Creates a new {@code TrackingExecutor} with full control over all parameters.
     * <p>
     * This constructor is intended for subclasses that want to customize thread counts,
     * queue behavior, thread factory, or rejection policy.
     * </p>
     *
     * @param corePoolSize    the number of core threads
     * @param maximumPoolSize the maximum allowed number of threads
     * @param keepAliveTime   the time to keep extra threads alive when idle
     * @param unit            the time unit for the keepAliveTime argument
     * @param queue           the queue to use for holding tasks before execution
     * @param threadFactory   the factory to use when creating new threads
     */
    protected TrackingExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            BlockingQueue<Runnable> queue,
            ThreadFactory threadFactory
    ) {
        super(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                queue,
                threadFactory,
                new BlockingPolicy()
        );
    }
    
    /**
     * Creates a {@code TrackingExecutor} with a fixed number of threads and an unbounded queue.
     *
     * @param nThreads the number of threads in the pool
     * @return a new instance of {@code TrackingExecutor}
     */
    public static TrackingExecutor newFixedThreadPool(int nThreads) {
        return new TrackingExecutor(nThreads, nThreads,
                0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(Integer.MAX_VALUE),
                new NamedThreadFactory(TrackingExecutor.class.getSimpleName()));
    }

    /**
     * Creates a {@code TrackingExecutor} with a fixed number of threads and a bounded queue.
     *
     * @param nThreads      the number of threads in the pool
     * @param queueCapacity the maximum number of queued tasks
     * @return a new instance of {@code TrackingExecutor}
     */
    public static TrackingExecutor newFixedThreadPool(int nThreads, int queueCapacity) {
	    return new TrackingExecutor(nThreads, nThreads,
	            0L, TimeUnit.MILLISECONDS,
	            new LinkedBlockingQueue<>(queueCapacity),
	            new NamedThreadFactory(TrackingExecutor.class.getSimpleName()));
	}
    
    /**
     * Creates a new {@code TrackingExecutor} with a fixed number of threads, using the given pool name for threads.
     *
     * @param nThreads the number of threads in the pool
     * @param poolName the name prefix for threads
     * @return a new {@code TrackingExecutor}
     */
    public static TrackingExecutor newFixedThreadPool(int nThreads, String poolName) {
        return new TrackingExecutor(
                nThreads,
                nThreads,
                0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(Integer.MAX_VALUE),
                new NamedThreadFactory(poolName)
        );
    }

    /**
     * Creates a new {@code TrackingExecutor} with a fixed number of threads and a bounded queue,
     * using the given pool name for threads.
     *
     * @param nThreads      the number of threads in the pool
     * @param queueCapacity the maximum number of tasks allowed in the queue
     * @param poolName      the name prefix for threads
     * @return a new {@code TrackingExecutor}
     */
    public static TrackingExecutor newFixedThreadPool(int nThreads, int queueCapacity, String poolName) {
        return new TrackingExecutor(
                nThreads,
                nThreads,
                0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(queueCapacity),
                new NamedThreadFactory(poolName)
        );
    }
    
    /**
     * Invoked before a task is executed. Adds the task to the set of running tasks.
     *
     * @param t the thread that will run the task
     * @param r the task that will be executed
     */
    @Override
    protected void beforeExecute(Thread t, Runnable r) {
        super.beforeExecute(t, r);
        runningTasks.add(r);
    }

    /**
     * Invoked after a task has completed. Removes the task from the set of running tasks.
     *
     * @param r the runnable that was executed
     * @param t the throwable that was thrown during execution, if any
     */
    @Override
    protected void afterExecute(Runnable r, Throwable t) {
        super.afterExecute(r, t);
        runningTasks.remove(r);
    }

    /**
     * Returns the number of currently running tasks.
     *
     * @return the number of active tasks
     */
    public int getRunningTaskCount() {
        return runningTasks.size();
    }

    /**
     * Returns the number of tasks currently queued for execution.
     *
     * @return the number of queued tasks
     */
    public int getQueuedTaskCount() {
        return getQueue().size();
    }

    /**
     * A custom {@link RejectedExecutionHandler} that blocks the submitting thread
     * when the task queue is full, waiting for space to become available.
     */
    protected static class BlockingPolicy implements RejectedExecutionHandler {

        /**
         * Called when a task cannot be executed because the queue is full.
         * This implementation blocks until space becomes available.
         *
         * @param r        the runnable task requested to be executed
         * @param executor the executor attempting to execute this task
         * @throws RejectedExecutionException if interrupted while waiting
         */
        @Override
        public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
            try {
                // Block until space is available
                executor.getQueue().put(r);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RejectedExecutionException("Interrupted while waiting to enqueue", e);
            }
        }
    }
}
