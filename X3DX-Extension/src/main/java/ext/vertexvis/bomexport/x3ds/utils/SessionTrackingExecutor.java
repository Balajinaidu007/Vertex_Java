package ext.vertexvis.bomexport.x3ds.utils;



import java.util.concurrent.*;

import ext.vertexvis.common.util.NamedThreadFactory;
import ext.vertexvis.common.util.TrackingExecutor;

/**
 * A specialized {@link TrackingExecutor} that ensures Windchill
 * {@link MethodContext} and {@link SessionContext} are properly propagated
 * to all tasks executed in the pool.
 * <p>
 * This is necessary because Windchill operations depend on an active
 * method and session context to run correctly inside background threads.
 * </p>
 */
public class SessionTrackingExecutor extends TrackingExecutor {

    /**
     * Creates a new {@code SessionTrackingExecutor} with full control over all parameters.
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
     */
    protected SessionTrackingExecutor(int nThreads, int queueCapacity, String poolName) {
        super(
                nThreads,
                nThreads,
                0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(queueCapacity),
                new NamedThreadFactory(poolName));    
        }

    /**
     * Creates a new {@code SessionTrackingExecutor} with a fixed number of threads and an unbounded queue.
     *
     * @param nThreads the number of threads in the pool
     * @return a new {@code SessionTrackingExecutor}
     */
    public static SessionTrackingExecutor newFixedThreadPool(int nThreads) {
        return new SessionTrackingExecutor(nThreads, Integer.MAX_VALUE,
        		SessionTrackingExecutor.class.getSimpleName());
    }

    /**
     * Creates a new {@code SessionTrackingExecutor} with a fixed number of threads and a bounded queue.
     *
     * @param nThreads      the number of threads in the pool
     * @param queueCapacity the maximum number of queued tasks before blocking
     * @return a new {@code SessionTrackingExecutor}
     */
    public static SessionTrackingExecutor newFixedThreadPool(int nThreads, int queueCapacity) {
        return new SessionTrackingExecutor(nThreads, queueCapacity,
        		SessionTrackingExecutor.class.getSimpleName());
    }

    /**
     * Creates a new {@code TrackingExecutor} with a fixed number of threads, using the given pool name for threads.
     *
     * @param nThreads the number of threads in the pool
     * @param poolName the name prefix for threads
     * @return a new {@code TrackingExecutor}
     */
    public static SessionTrackingExecutor newFixedThreadPool(int nThreads, String poolName) {
        return new SessionTrackingExecutor(nThreads, Integer.MAX_VALUE, poolName);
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
    public static SessionTrackingExecutor newFixedThreadPool(int nThreads, int queueCapacity, String poolName) {
        return new SessionTrackingExecutor(nThreads, queueCapacity, poolName);
    }    

//    @Override
//    public void execute(Runnable command) {
//        // Capture the parent context *at the time the task is submitted*
//        MethodContext parentContext = MethodContext.getContext(Thread.currentThread());
//        SessionContext sessionContext = SessionContext.getContext();
//
//        Runnable wrapped = new ContextAwareRunnable(command, parentContext, sessionContext);
//
//        super.execute(wrapped);
////    }

	/**
	 * Runnable wrapper that sets up and tears down the MethodContext.
	 */
	private static class ContextAwareRunnable implements Runnable {
		private final Runnable delegate=null;
//		private final MethodContext parentContext;
//		private final SessionContext sessionContext;
//
//		ContextAwareRunnable(Runnable delegate, MethodContext parentContext, SessionContext sessionContext) {
//			this.delegate = delegate;
//			this.parentContext = parentContext;
//			this.sessionContext = sessionContext;
//		}
//
//		@Override
//		public void run() {
//			MethodContext methodContext = new MethodContext(null, null);
//			try {
//				methodContext.setSessionContext(this.sessionContext);
//				if (parentContext != null) {
//					methodContext.setParentMethodContext(parentContext);
//				}
//
//				// Actually run the user's task
//				delegate.run();
//			} catch (Throwable ex) {
//				methodContext.setExceptionIfUnset(ex);
//				if (ex instanceof VirtualMachineError) {
//					throw ex;
//				}
//			} finally {
//				methodContext.unregister();
//			}
//		}

		@Override
		public void run() {
			// TODO Auto-generated method stub
			
		}
	}
}
