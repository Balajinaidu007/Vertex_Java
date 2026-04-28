package ext.vertexvis.plm.kernel.client.utils;

import com.google.gson.annotations.SerializedName;

public class DryRunServiceConfig
{
    /** Used to delay each service request to simulate latency. */
    private int serviceDelayMs = 0;

    int concurrentProductJobs= 10;
    int concurrentAssemblyJobs= 10;
    

    /**
     * Returns the service delay in milliseconds.
     * <p>
     * This value represents how long the exporter should artificially delay each service request
     * to simulate network or processing latency. A value of {@code 0} means no delay.
     *
     * @return the delay in milliseconds
     */
    @SerializedName(value = "serviceDelayMs")
    public int getServiceDelayMs() {
        return serviceDelayMs;
    }

    /**
     * Sets the service delay in milliseconds.
     * <p>
     * Use this to introduce an artificial delay for each service request, useful for testing
     * timeouts, retries, or simulating slower environments.
     * 
     * @param serviceDelayMs the delay in milliseconds; must be {@code 0} or a positive integer
     * @return This {@link DryRunServiceConfig} instance for chaining.
     */
    @SerializedName(value = "serviceDelayMs")
    public DryRunServiceConfig setServiceDelayMs(int serviceDelayMs) {
        this.serviceDelayMs = serviceDelayMs;
        return this;
    }
    
    @SerializedName(value = "concurrentProductJobs")
    public DryRunServiceConfig setConcurrentProductJobs(int concurrentProductJobs)
    {
        this.concurrentProductJobs = concurrentProductJobs;
        return this;
    }
    
    @SerializedName(value = "concurrentAssemblyJobs")
    public int getConcurrentAssemblyJobs()
    {
        return concurrentAssemblyJobs;
    }

    @SerializedName(value = "concurrentAssemblyJobs")
    public DryRunServiceConfig setConcurrentAssemblyJobs(int concurrentAssemblyJobs)
    {
        this.concurrentAssemblyJobs = concurrentAssemblyJobs;
        return this;
    }


}
