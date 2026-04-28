package ext.vertexvis.plm.kernel.client.utils;

import java.io.File;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.vertexvis.plm.client.model.AssemblyDefinition;
import com.vertexvis.plm.client.model.ConnectSceneOptions;
import com.vertexvis.plm.client.model.CreateVertexRevisionSuccessData;
import com.vertexvis.plm.client.model.JobCompletionData;
import com.vertexvis.plm.client.model.JobRegisteredPartRevisionJobId;
import com.vertexvis.plm.client.model.JobStatus;
import com.vertexvis.plm.client.model.MetadataValue;
import com.vertexvis.plm.client.model.PageVertexFileCollectionMetadata;
import com.vertexvis.plm.client.model.PageVertexFileMetadata;
import com.vertexvis.plm.client.model.RegisteredPart;
import com.vertexvis.plm.client.model.RegisteredPartRevision;
import com.vertexvis.plm.client.model.RegisteredPartSceneOptions;
import com.vertexvis.plm.client.model.VertexFileCollectionMetadata;
import com.vertexvis.plm.client.model.VertexFileMetadata;
import com.vertexvis.plm.kernel.client.IPlmIntegrationService;
import com.vertexvis.plm.kernel.client.async.RevisionJobInfo;

import ext.vertexvis.bomexport.Rest.RestClassController;
import ext.vertexvis.common.util.Pair;

/**
 * A dry-run implementation of {@link IPlmIntegrationService} that simulates interactions
 * with the Vertex PLM Integration Service without actual network calls. Useful for testing
 * and development purposes.
 *
 * @author Vertex3D
 */
public class PlmIntegrationDryRunService implements IPlmIntegrationService
{
    /** Logger instance for logging operations and delays. */
	private static final Logger logger = LogManager.getLogger(PlmIntegrationDryRunService.class.getName());

    /** Cache of registered Parts, keyed by PLM ID. */
    protected Map<String, RegisteredPart> registeredParts = new ConcurrentHashMap<>();

    /** Cache of registered Part revisions, keyed by Part UUID and revision/iteration pair. */
   protected Map<Pair<UUID, Pair<String, String>>, RegisteredPartRevision> registeredPartRevisions = new ConcurrentHashMap<>();

    /** Cache of created revision jobs, keyed by revision UUID. */
    protected Map<UUID, RevisionJobInfo> createdRevisionJobs = new ConcurrentHashMap<>();

    /** Sequence number generator for creating unique UUIDs. */
    protected AtomicLong uuidSequenceNumber = new AtomicLong();

    /** The configuration for this service */
    protected final DryRunServiceConfig config;

//    private final TrackingExecutor partExecutor;
//    private final TrackingExecutor assemblyExecutor;

    /**
     * Constructs a {@link PlmIntegrationDryRunService} with specified logger and delay.
     *
     * @param logger         The {@link Logger} instance for logging.
     * @param delayPerRequest The delay in milliseconds per simulated request.
     */
    public PlmIntegrationDryRunService(Logger logger, int delayPerRequest) {
    	this(logger, new DryRunServiceConfig().setServiceDelayMs(delayPerRequest));
    }

    /**
     * Constructs a {@link PlmIntegrationDryRunService} with specified logger and delay.
     *
     * @param logger         The {@link Logger} instance for logging.
     * @param delayPerRequest The delay in milliseconds per simulated request.
     */
    public PlmIntegrationDryRunService(Logger logger, DryRunServiceConfig config) {
    	// We need to create an instance of JSON so the statics will; be initialized.
    	new com.vertexvis.plm.JSON();

    	this.config = config;
//        this.partExecutor = TrackingExecutor.newFixedThreadPool(config.getConcurrentPartJobs());
//        this.assemblyExecutor = TrackingExecutor.newFixedThreadPool(config.getConcurrentAssemblyJobs());;
    }
    /**
     * Generates a recognizable UUID for dry-run purposes.
     *
     * @return A new {@link UUID} with a fixed prefix and incremental sequence.
     */
    public UUID createUUID()
    {
        // Create a UUID that we can recognize. This start wirh aabbccdd-eeff-abcd-xxx
        return new UUID(-6144092013047338035L, uuidSequenceNumber.incrementAndGet());
    }

    
    @Override
    public Optional<RegisteredPart> getRegisteredPart(String plmId)
    {
        // Delay the request.
        delayRequest("getRegisteredPart");
        return Optional.ofNullable(registeredParts.get(plmId));
    }

    @Override
    public RegisteredPart createRegisteredPart(String plmId, String displayName, String workspaceURN,
            boolean createScene)
    {
        // Delay the request.
        delayRequest("createRegisteredPart");

        var registeredPart = new RegisteredPart().createdAt(OffsetDateTime.now()).id(createUUID()).plmPartId(plmId)
                .plmDisplayName(displayName)
                .sceneOptions(new RegisteredPartSceneOptions().createSceneForRevisions(createScene));
        logger.info("registeredPart createRegisteredPart",registeredPart);

        if (workspaceURN != null && !workspaceURN.isBlank()) {
            var sceneOptions = new ConnectSceneOptions().workspaceUrn(workspaceURN);
            registeredPart.getSceneOptions().setConnect(sceneOptions);
            logger.info("sceneOptions from createRegisteredPart",sceneOptions);
        }

        synchronized (registeredParts) {
            registeredParts.put(plmId, registeredPart);
        }
        return registeredPart;
    }

    @Override
    public RegisteredPart getOrCreateRegisteredPart(String plmId, String itemDisplayName, boolean createScene,
            String vertexWorkspaceURN)
    {
        synchronized (registeredParts) {
            var registeredPart = registeredParts.get(plmId);
            if (registeredPart != null) {
                return registeredPart;
            }

            var optRegisteredPart = getRegisteredPart(plmId);
            if (optRegisteredPart.isPresent()) {
                registeredPart = optRegisteredPart.get();
            } else {
                registeredPart = createRegisteredPart(plmId, itemDisplayName, vertexWorkspaceURN, createScene);
            }

            registeredParts.put(plmId, registeredPart);
            return registeredPart;
        }
    }

    @Override
    public Optional<RegisteredPartRevision> getRegisteredPartRevision(UUID registeredPartId, String plmRevisionId, String plmIterationId)
    {
        // Delay the request.
        delayRequest("getRegisteredPartRevision");

        var partAndRevIdPair = new Pair<>(registeredPartId, new Pair<>(plmRevisionId, plmIterationId));

        synchronized (registeredPartRevisions) {
            return Optional.ofNullable(registeredPartRevisions.get(partAndRevIdPair));
        }
    }

    @Override
    public RegisteredPartRevision createRegisteredPartRevisionWithMetadata(UUID registeredPartId, String plmRevisionId,
            String plmIterationId, String displayName, Map<String, MetadataValue> metadata)
    {
        // Delay the request.
        delayRequest("createRegisteredPartRevisionWithMetadata");

        var partAndRevIdPair = new Pair<>(registeredPartId, new Pair<>(plmRevisionId, 
                plmIterationId != null ? plmIterationId : ""));

        var registeredPartRevision = new RegisteredPartRevision().createdAt(OffsetDateTime.now()).id(createUUID())
                .registeredPartId(registeredPartId).plmRevisionId(plmRevisionId)
                .plmDisplayName(displayName).plmIterationId(plmIterationId);

        synchronized (registeredPartRevisions) {

            registeredPartRevisions.put(partAndRevIdPair, registeredPartRevision);
        }
        return registeredPartRevision;
    }


    @Override
    public RegisteredPartRevision getOrCreateRegisteredPartRevision(UUID registeredPartId, String plmRevisionId,
            String plmIterationId, String displayName, Map<String, MetadataValue> metadata)
    {
        synchronized (registeredPartRevisions) {
            var PartAndRevIdPair = new Pair<>(registeredPartId, new Pair<>(plmRevisionId, 
                    plmIterationId != null ? plmIterationId : ""));
            var registeredPartRevision = registeredPartRevisions.get(PartAndRevIdPair);
            if (registeredPartRevision != null) {
                return registeredPartRevision;
            }

            var optRegisteredPartRevision = getRegisteredPartRevision(registeredPartId, plmRevisionId, plmIterationId);
            if (optRegisteredPartRevision.isPresent()) {
                registeredPartRevision = optRegisteredPartRevision.get();
            } else {

                registeredPartRevision = createRegisteredPartRevisionWithMetadata(registeredPartId, plmRevisionId,
                        plmIterationId, displayName, metadata);
            }

            registeredPartRevisions.put(PartAndRevIdPair, registeredPartRevision);

            return registeredPartRevision;
        }
    }

    @Override
    public Optional<JobRegisteredPartRevisionJobId> getJobsForRegisteredPartRevision(UUID registeredPartRevisionId)
    {
        // Delay the request.
        delayRequest("getJobsForRegisteredPartRevision");

        synchronized (createdRevisionJobs) {
            var revisionJobInfo = createdRevisionJobs.get(registeredPartRevisionId);
            if (revisionJobInfo != null) {
                return Optional.ofNullable(revisionJobInfo.getJobId());
            }
        }

        return Optional.empty();
    }

    @Override
    public RevisionJobInfo createRegisteredPartRevisionJob(UUID registeredPartRevisionId,
            AssemblyDefinition assemblyDefinition)
    {
        // Delay the request.
        delayRequest("createRegisteredPartRevisionJob(assembly)");
        
        var completionData = new CreateVertexRevisionSuccessData().vertexPartId("").vertexPartRevisionId("");
        var registeredPartRevisionJobId = new JobRegisteredPartRevisionJobId().createdAt(OffsetDateTime.now())
                .id(createUUID()).completionData(new JobCompletionData(completionData)).status(JobStatus.SUCCESS);
        
        Map<String, Object> additionalProperties = registeredPartRevisionJobId.getAdditionalProperties();
        System.out.println("Aditional Properties ---------"+additionalProperties);

        var revisionJobInfo = new RevisionJobInfo(registeredPartRevisionId, registeredPartRevisionJobId);

        synchronized (createdRevisionJobs) {
            createdRevisionJobs.put(registeredPartRevisionId, revisionJobInfo);
        }

        return revisionJobInfo;
    }

    
    public RevisionJobInfo createRegisteredPartRevisionJob(UUID registeredPartRevisionId, File file, String filename)
    {
        // Delay the request.
        delayRequest("createRegisteredPartRevisionJob(part)");

        var completionData = new CreateVertexRevisionSuccessData().vertexPartId("").vertexPartRevisionId("");
        var registeredPartRevisionJobId = new JobRegisteredPartRevisionJobId().createdAt(OffsetDateTime.now())
                .id(createUUID()).completionData(new JobCompletionData(completionData)).status(JobStatus.SUCCESS);

        var revisionJobInfo = new RevisionJobInfo(registeredPartRevisionId, registeredPartRevisionJobId);

        synchronized (createdRevisionJobs) {
            createdRevisionJobs.put(registeredPartRevisionId, revisionJobInfo);
        }

        return revisionJobInfo;
    }

    @Override
    public List<RevisionJobInfo> waitForJobsToComplete(List<RevisionJobInfo> revisionJobInfos, Duration duration)
    {
        // Delay the request.
        delayRequest("waitForJobsToComplete", revisionJobInfos.size());

        return revisionJobInfos;
    }

    @Override
    public CompletableFuture<RevisionJobInfo> createRegisteredPartRevisionJobAsync(UUID arg0, AssemblyDefinition arg1)
    {
        // TODO Auto-generated method stub
        return null;
    }

    
    public CompletableFuture<RevisionJobInfo> createRegisteredPartRevisionJobAsync(UUID arg0, File arg1, String arg2)
    {
        // TODO Auto-generated method stub
        return null;
    }

    @Override
    public List<CompletableFuture<RevisionJobInfo>> waitForJobsToCompleteAsync(
            List<CompletableFuture<RevisionJobInfo>> arg0, Duration arg1)
    {
        // TODO Auto-generated method stub
        return null;
    }

    @Override
    public void shutdown()
    {
        // Nothing to do yet...
    }
    
    private void delayRequest(String methodName) {
        try {
        	var delayPerRequest= config.getServiceDelayMs();
            logger.debug("Delaying the " + methodName + " with: " + delayPerRequest + "ms");
            Thread.sleep(delayPerRequest);
        } catch (InterruptedException e) {
            logger.warn("Failed delaying request", e);
        }
    }

    private void delayRequest(String methodName, int size)
    {
        try {
        	var delayPerRequest= config.getServiceDelayMs();
            logger.debug("Delaying the " + methodName + "(size: " + size +") with: " + 
                    (delayPerRequest * size )+ "ms");
            Thread.sleep(delayPerRequest * size);
        } catch (InterruptedException e) {
            logger.warn("Failed delaying request", e);
        }
    }

	@Override
	public CompletableFuture<RevisionJobInfo> createRegisteredPartRevisionJobAsync(UUID arg0) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CompletableFuture<RevisionJobInfo> createRegisteredPartRevisionJobAsync(UUID arg0, UUID arg1, boolean arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CompletableFuture<RevisionJobInfo> createRegisteredPartRevisionJobAsync(UUID arg0, File arg1, String arg2,
			boolean arg3) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CompletableFuture<RevisionJobInfo> createRegisteredPartRevisionJobAsync(UUID arg0, AssemblyDefinition arg1,
			UUID arg2, boolean arg3) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CompletableFuture<RevisionJobInfo> createRegisteredPartRevisionJobAsync(UUID arg0, AssemblyDefinition arg1,
			File arg2, String arg3, boolean arg4) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public VertexFileCollectionMetadata addFileCollectionFiles(UUID arg0, List<UUID> arg1) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public VertexFileMetadata createFile(String arg0, String arg1, String arg2, Integer arg3,
			Map<String, String> arg4) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public VertexFileCollectionMetadata createFileCollection(String arg0, String arg1, Integer arg2,
			Map<String, String> arg3) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RevisionJobInfo createRegisteredPartRevisionJob(UUID arg0) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RevisionJobInfo createRegisteredPartRevisionJob(UUID arg0, UUID arg1, boolean arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RevisionJobInfo createRegisteredPartRevisionJob(UUID arg0, File arg1, String arg2, boolean arg3) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RevisionJobInfo createRegisteredPartRevisionJob(UUID arg0, AssemblyDefinition arg1, UUID arg2,
			boolean arg3) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RevisionJobInfo createRegisteredPartRevisionJob(UUID arg0, AssemblyDefinition arg1, File arg2, String arg3,
			boolean arg4) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void deleteFileCollection(UUID arg0) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public VertexFileMetadata getFile(UUID arg0) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public VertexFileCollectionMetadata getFileCollection(UUID arg0) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PageVertexFileMetadata getFileCollectionFiles(UUID arg0, String arg1, Integer arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PageVertexFileCollectionMetadata getFileCollections(List<String> arg0, String arg1, Integer arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PageVertexFileMetadata getFiles(List<String> arg0, String arg1, Integer arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void removeFileCollectionFiles(UUID arg0, List<UUID> arg1) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public VertexFileMetadata updateFile(UUID arg0, Integer arg1, Map<String, String> arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public VertexFileCollectionMetadata updateFileCollection(UUID arg0, Integer arg1, Map<String, String> arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void uploadFile(UUID arg0, File arg1) {
		// TODO Auto-generated method stub
		
	}



}
