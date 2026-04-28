package ext.vertexvis.bomexport.Services;

import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import ext.vertexvis.common.util.DurationTimer;
import ext.vertexvis.common.util.StringUtils;

public class ProcessStats
{
	DurationTimer timer= DurationTimer.Get();

	// The mode that is enabled for this run.
	EnumSet<ExportMode> exportMode= EnumSet.noneOf(ExportMode.class);
	
	// Total number of assemblies found.
    AtomicInteger assemblyNodeCount= new AtomicInteger();
    // Total number of Product / leaf found.
    AtomicInteger ProductNodeCount= new AtomicInteger();
    AtomicInteger bomlineCount= new AtomicInteger();
    AtomicInteger remoteBomlineCount= new AtomicInteger();
    AtomicInteger missingBomlineCount= new AtomicInteger();
    AtomicInteger missingGeometryCount= new AtomicInteger();
    AtomicInteger geometryFileCount= new AtomicInteger();
    AtomicLong geometryTotalSize= new AtomicLong();
    AtomicInteger jobCreationCount= new AtomicInteger();
    AtomicInteger jobFailureCount= new AtomicInteger();

    
    
    /**
     * Creates a ProcessStats object with the specified ExportMode.
     * 
     * This class holds counts of different quantities like bomlines and jobs processed. 
     *  
     * @param exportMode The mode that is enabled for this run.
     */
    public ProcessStats(EnumSet<ExportMode> exportMode) {
    	this.exportMode= exportMode;
    }
    
    /**
     * @return  The mode that is enabled for this run.
     */
    public final EnumSet<ExportMode> getExportMode() {
    	return exportMode;
    }
    
    /**
     * @return the assemblyNodeCount
     */
    public int getAssemblyNodeCount()
    {
        return assemblyNodeCount.get();
    }

    /**
     * Increments the assemblyNodeCount by one
     */
    public int incAssemblyNodeCount()
    {

        return assemblyNodeCount.incrementAndGet();
    }

    /**
     * @return the ProductNodeCount
     */
    public int getProductNodeCount()
    {
        return ProductNodeCount.get();
    }

    /**
     * Increments the ProductNodeCount by one
     */
    public int incProductNodeCount()
    {
        return ProductNodeCount.incrementAndGet();
    }

    /**
     * @return the bomlineCount
     */
    public int getBomlineCount()
    {
        return bomlineCount.get();
    }

    /**
     * Increments the bomlineCount by one
     */
    public int incBomlineCount()
    {
        return bomlineCount.incrementAndGet();
    }

    /**
     * Increments the bomlineCount specified by count
     * 
     * @param count the increment count.
     */
    public int incBomlineCount(int count)
    {
        return bomlineCount.addAndGet(count);
    }

    /**
     * @return the missingBomlineCount
     */
    public int getRemoteBomlineCount()
    {
        return remoteBomlineCount.get();
    }

    /**
     * Increments the missingBomlineCount by one
     */
    public int incRemoteBomlineCount()
    {
        return remoteBomlineCount.incrementAndGet();
    }

    /**
     * @return the missingBomlineCount
     */
    public int getMissingBomlineCount()
    {
        return missingBomlineCount.get();
    }

    /**
     * Increments the missingBomlineCount by one
     */
    public int incMissingBomlineCount()
    {
        return missingBomlineCount.incrementAndGet();
    }

    /**
     * @return the geometryFileCount
     */
    public int getGeometryFileCount()
    {
        return geometryFileCount.get();
    }

    /**
     * Increments the geometryFileCount by one
     */
    public int incGeometryFileCount()
    {
        return geometryFileCount.incrementAndGet();
    }

    /**
     * @return the missingGeometryCount
     */
    public int getMissingGeometryCount()
    {
        return missingGeometryCount.get();
    }

    /**
     * Increments the missingGeometryCount by one
     */
    public int incMissingGeometryCount()
    {
        return missingGeometryCount.incrementAndGet();
    }

    /**
     * @return the geometryTotalSize
     */
    public long getGeometryTotalSize()
    {
        return geometryTotalSize.get();
    }

    /**
     * @param fileSize adds the specified size to the geometryTotalSize
     */
    public long addGeometrySize(long fileSize)
    {
        return geometryTotalSize.addAndGet(fileSize);
    }

    /**
     * @return the jobCreationCount
     */
    public int getJobCreationCount()
    {
        return jobCreationCount.get();
    }

    /**
     * Increments the jobCreationCount by one
     */
    public int incJobCreated()
    {
        return jobCreationCount.incrementAndGet();
    }

    /**
     * @return the jobFailureCount
     */
    public int getJobFailureCount()
    {
        return jobFailureCount.get();
    }

    /**
     * Increments the jobFailureCount by one
     */
    public int incJobFailureCount()
    {
        return jobFailureCount.incrementAndGet();
    }

    public String getFormatedMessage(int warningCount, int exceptionCount)
    {
    	System.out.println("Inside the getFormatedMessage ::: ------->");
        var duration= timer.getDuration();

        var durationString= StringUtils.GetDurationString(duration);
        var fileSizeString= StringUtils.GetFileSizeString(getGeometryTotalSize());

        var buffer= new StringBuffer();

        if (!exportMode.equals(EnumSet.of(ExportMode.NORMAL))) {
        	var exportString= exportMode.stream()
        	    .map(ExportMode::toString)
        	    .collect(Collectors.joining(", "));
        	buffer.append("Export mode: ").append(exportString).append("\n");
        }
      //  System.out.println("buffer ::: --------->"+buffer);
        
        buffer.append("Bomline count: ").append(getBomlineCount()).append("\nAssembly count: ")
                .append(getAssemblyNodeCount()).append("\nProduct count: ").append(getProductNodeCount())
                .append("\nGeometry count: ").append(getGeometryFileCount()).append("\nJobs created: ")
                .append(getJobCreationCount());
     //   System.out.println(" getMissingBomlineCount() ::: -------->"+ getMissingBomlineCount());
        // A little special formating when we have missing data.
        appendCount(buffer, "Missing bomlines: ", getMissingBomlineCount());
        appendCount(buffer, "Missing geometry: ", getMissingGeometryCount());
        appendCount(buffer, "Remote bomlines found: ", getRemoteBomlineCount());
        appendCount(buffer, "Job failures: ", getJobFailureCount());
        appendCount(buffer, "Warnings logged: ", warningCount);
        appendCount(buffer, "Exceptions: ", exceptionCount);

        buffer.append("\n\nTotal geometry: ").append(fileSizeString).append("\nTotal time: ").append(durationString);

        System.out.println("Total buffer :::"+buffer.toString());
        return buffer.toString();
    }
    
    private void appendCount(StringBuffer buffer, String label, int count)
    {
        // If we have a count,
        if (count > 0) {
            // let's do some special formating
            buffer.append("\n*** ").append(label).append(count);
        }
        // Do we want to output something when zero count?
    }
    @Override
    public String toString() {
        // Creating a StringBuilder for efficient string concatenation
        StringBuilder sb = new StringBuilder();

        sb.append("ProcessStats:\n")
          .append("  Timer: ").append(timer).append("\n")
          .append("  Export Mode: ").append(exportMode).append("\n")
          .append("  Assembly Node Count: ").append(assemblyNodeCount.get()).append("\n")
          .append("  Product Node Count: ").append(ProductNodeCount.get()).append("\n")
          .append("  BOM Line Count: ").append(bomlineCount.get()).append("\n")
          .append("  Remote BOM Line Count: ").append(remoteBomlineCount.get()).append("\n")
          .append("  Missing BOM Line Count: ").append(missingBomlineCount.get()).append("\n")
          .append("  Missing Geometry Count: ").append(missingGeometryCount.get()).append("\n")
          .append("  Geometry File Count: ").append(geometryFileCount.get()).append("\n")
          .append("  Geometry Total Size: ").append(geometryTotalSize.get()).append(" bytes\n")
          .append("  Job Creation Count: ").append(jobCreationCount.get()).append("\n")
          .append("  Job Failure Count: ").append(jobFailureCount.get()).append("\n");

        return sb.toString();
    }

}