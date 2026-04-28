package ext.vertexvis.bomexport.Services;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import com.vertexvis.plm.ApiClient;
import com.vertexvis.plm.ApiException;
import com.vertexvis.plm.client.model.AssemblyDefinition;
import com.vertexvis.plm.client.model.JobRegisteredPartRevisionJobId;
import com.vertexvis.plm.client.model.JobStatus;
import com.vertexvis.plm.client.model.MetadataStringValue;
import com.vertexvis.plm.client.model.MetadataValue;
import com.vertexvis.plm.client.model.PartInstance;
import com.vertexvis.plm.client.model.RegisteredPart;
import com.vertexvis.plm.client.model.RegisteredPartRevision;
import com.vertexvis.plm.client.model.RegisteredPartRevisionIdRef;
import com.vertexvis.plm.client.model.RevisionRef;
import com.vertexvis.plm.kernel.client.IPlmIntegrationService;
import com.vertexvis.plm.kernel.client.async.RevisionJobInfo;
import com.vertexvis.plm.kernel.client.async.impl.PlmIntegrationImplService;

import ext.vertexvis.bomexport.action.VertexConfig;
import ext.vertexvis.bomexport.action.VertexConfig.ProxyAddress;
import ext.vertexvis.bomexport.x3ds.utils.BomlineInfo;
import ext.vertexvis.bomexport.x3ds.utils.BomlineInfo.AssemblyInstance;
import ext.vertexvis.bomexport.x3ds.utils.BomlineInfo.ItemInfo;
import ext.vertexvis.bomexport.x3ds.utils.BomlineInfo.RevisionInfo;
import ext.vertexvis.bomexport.x3ds.utils.Helpers;
import ext.vertexvis.bomexport.x3ds.utils.SessionTrackingExecutor;
import ext.vertexvis.common.util.DurationTimer;
import ext.vertexvis.common.util.Pair;
import ext.vertexvis.common.util.StringUtils;
import ext.vertexvis.common.util.TrackingExecutor;
import ext.vertexvis.derivedout.DerivedOutputFile;
import ext.vertexvis.derivedout.DerivedOutputRule;
import ext.vertexvis.derivedout.DerivedOutputRuleResponse;
import ext.vertexvis.derivedout.DerivedOutputRuleWrapper;
import ext.vertexvis.derivedout.DerivedOutputUtils;
import ext.vertexvis.derivedout.DerivedOutputsResponse;
import ext.vertexvis.ebom.BomNode;
import ext.vertexvis.ebom.BomStructure;
import ext.vertexvis.ebom.EngItemAssemblyInstance;
import ext.vertexvis.ebom.Item;
import ext.vertexvis.plm.kernel.client.utils.PlmIntegrationDryRunService;
import okhttp3.Authenticator;
import okhttp3.Credentials;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import okhttp3.Route;

public class ExportToVertex {
	private static final Logger logger = LogManager.getLogger(ExportToVertex.class.getName());

	private final IPlmIntegrationService plmService;

	// Mapping of created Part and Revisions.
	private Map<String, RegisteredPart> registeredParts = new ConcurrentHashMap<>();
	private Map<Pair<UUID, Pair<String, String>>, RegisteredPartRevision> registeredPartRevisions = new ConcurrentHashMap<>();

	// We use these executor for the different tasks.
	private final SessionTrackingExecutor downloadExecutor;
	private final TrackingExecutor partExecutor;

	// Information about the part needed to create the Vertex data.
	private Map<Item, BomlineInfo<Item>> bomlineInfoMap = new ConcurrentHashMap<>();
	// This will hold a map between the parts and the created jobs.
	private Map<Item, CompletableFuture<RevisionJobInfo>> partFutures = new ConcurrentHashMap<>();

	// We use this to allow us to find the children in any discovered bomline.
	private Map<BomNode, Map<BomNode, List<BomNode>>> occurrenceGraph = new ConcurrentHashMap<>();

	// This will hold a map of translation info to the part/bomline
	private Map<BomNode, Optional<DerivedOutputsResponse>> translationInfo = new ConcurrentHashMap<>();
	// This goes hand in hand with translationInfo that maps the downloads to the
	// ApplicationData.
	private Map<DerivedOutputsResponse, CompletableFuture<File>> downloadInfo = new ConcurrentHashMap<>();

	Services services = new Services();

	private Map<Item, UUID> mpPartRevisionUUID = new ConcurrentHashMap<>();

	// These are specific base class variables.
	private final VertexConfig config;
	private final Helpers helpers;
	private final ProcessStats processStats;
	private final Path x3dsTempDir;
	private final BomStructure bom;

	public ExportToVertex(Item item, VertexConfig config, Path sx3dsTempDir, BomStructure bom) throws IOException {
		this.config = config;
		this.helpers = new Helpers(item, logger, config);
		this.bom = bom;

		// Figure out the export mode...
		var ps = config.getProcessControl();
		EnumSet<ExportMode> exportMode = EnumSet.of(ps.getUseDryRunService() ? ExportMode.DRY_RUN : ExportMode.NORMAL);
		if (exportMode.contains(ExportMode.DRY_RUN) && config.getDryRunServiceConfig().getServiceDelayMs() > 0) {
			exportMode.add(ExportMode.DELAYED);
		}

		this.processStats = new ProcessStats(exportMode);
		this.x3dsTempDir = sx3dsTempDir;

		// Startup the service we are exporting to. this.plmService =
		this.plmService = initializePlmService();

		// Create the download executor.
		var limits = config.getLimits();
		this.downloadExecutor = SessionTrackingExecutor.newFixedThreadPool(limits.getMaxConcurrentDownloads());

		// var limits = config.getLimits();

		// If we add a "Future Dependency Manager", we should also have an assembly
		// executor.
		this.partExecutor = TrackingExecutor.newFixedThreadPool(limits.getMaxConcurrentUploads());
	}

	public IPlmIntegrationService initializePlmService() throws IOException {
		// Check to see if DryRun is turned on
		// this.config = RestClassController.loadConfig();
		if (config.getProcessControl().getUseDryRunService()) {
			return new PlmIntegrationDryRunService(logger, config.getDryRunServiceConfig());
		}

		VertexConfig.VertexConnection conn = config.getVertexConnection();
		String vertexUrl = conn.getVertexPlmIntegrationServiceUrl();
		String apiKey = conn.getAuthorizationKey();
		int socketTimeoutInSeconds = conn.getSocketReadWriteTimeoutInSeconds();
		VertexConfig.ProxyAddress proxy = conn.getProxyAddress();

		// logger.info("Creating ApiClient using URL: " + vertexUrl);
		logger.debug("Creating ApiClient using URL: " + vertexUrl);
		logger.debug("ApiKey : " + apiKey);
		// logger.info("Setting socket timeout in seconds to: " +
		// socketTimeoutInSeconds);
		logger.debug("Setting socket timeout in seconds to: " + socketTimeoutInSeconds);

		OkHttpClient.Builder builder = setupProxy(new OkHttpClient.Builder(), conn.getProxyAddress());

		var httpClient = builder.build();
		ApiClient apiClient = new ApiClient(httpClient).setBasePath(vertexUrl).addDefaultHeader("x-api-key", apiKey)
				.setConnectTimeout(30 * 1000).setWriteTimeout(socketTimeoutInSeconds * 1000)
				.setReadTimeout(socketTimeoutInSeconds * 1000);

		return new PlmIntegrationImplService(apiClient);
	}

	private RegisteredPart getOrCreateRegisteredPart(BomlineInfo<Item> bomlineInfo) {
		// Get the part info from the bomline info object.
		var partInfo = bomlineInfo.getItemInfo();
		logger.debug("getOrCreateRegisteredPart::::");
		logger.debug("getOrCreateRegisteredPart.partInfo" + partInfo.getSuppliedId() + "-----disname"
				+ partInfo.getDisplayName());

		// See if we can find the Registered Part already.
		var registeredPart = getExistingRegisteredPart(bomlineInfo);
		logger.debug("registeredPart -------------->" + registeredPart);
		logger.debug("getOrCreateRegisteredPart:::registeredPart:" + registeredPart);
		if (registeredPart == null) {
			// Nope, we need to create a new one...
			try {
				logger.debug("partInfo.getSuppliedId() ------>" + partInfo.getSuppliedId());
				logger.debug("partInfo.getDisplayName() ----->" + partInfo.getDisplayName());
				logger.debug("partInfo.getVertexWorkspaceURN() = {}", partInfo.getVertexWorkspaceURN());				logger.debug("partInfo.isCreateScene()" + partInfo.isCreateScene());
				registeredPart = plmService.createRegisteredPart(partInfo.getSuppliedId(), partInfo.getDisplayName(),
						partInfo.getVertexWorkspaceURN(), partInfo.isCreateScene());
				logger.debug("if condition in the registeredPart ------------>" + registeredPart);
			} catch (CompletionException ioe) {
				// See if this is a ApiException
				if (ioe.getCause() instanceof ApiException) {
					// Check if we have a 409 where the resource already exist.
					var ae = (ApiException) ioe.getCause();
					if (ae.getCode() == 409) {
						logger.warn("Parallel part creation detected for suppliedId: " + partInfo.getSuppliedId());
						// We should have this part already (409). We might have a parallel job doing
						// the same.
						var optRegisteredPart = plmService.getRegisteredPart(partInfo.getSuppliedId());
						if (optRegisteredPart.isPresent()) {
							registeredPart = optRegisteredPart.get();
						}
					}
				}
				if (registeredPart == null) {
					throw ioe;
				}
			}

			logger.info(
					"Created registered part for: " + bomlineInfo + ", registered part: " + registeredPart.toJson());
			// Add this to the map for caching.
			registeredParts.put(partInfo.getSuppliedId(), registeredPart);
		}
		// Return old or new...
		return registeredPart;
	}

	private RegisteredPart getExistingRegisteredPart(BomlineInfo<Item> bomlineInfo) {
		// Get the part info from the bomline info object.
		var partInfo = bomlineInfo.getItemInfo();

		// See if we can find this based on the supplied Id.
		var registeredPart = registeredParts.get(partInfo.getSuppliedId());
		if (registeredPart != null) {
			return registeredPart;
		}

		var optRegisteredPart = plmService.getRegisteredPart(partInfo.getSuppliedId());
		if (optRegisteredPart.isPresent()) {
			registeredPart = optRegisteredPart.get();
			logger.info("Found existing registered part for: " + bomlineInfo + ", registered part: "
					+ registeredPart.toJson());

			// Since we can configure how we generate the SuppliedId, do some validation.
			if (!StringUtils.isEqual(partInfo.getDisplayName(), registeredPart.getPlmDisplayName())) {
				logger.warn("Found existing registered part with different display names: "
						+ registeredPart.getPlmDisplayName() + " != " + partInfo.getDisplayName());
			}
			// Add this to the map for caching.
			registeredParts.put(partInfo.getSuppliedId(), registeredPart);
		}
		// Return the result, might be null.
		return registeredPart;
	}

	private PartInstance createPartInstanceData(UUID partRevisionUUID, com.vertexvis.plm.client.model.Matrix4d matrix) {
		var revisionRef = new RevisionRef(
				new RegisteredPartRevisionIdRef().type("registered-part-revision-id-ref").id(partRevisionUUID));

		return new PartInstance().reference(revisionRef).transform(matrix);
	}

	private OkHttpClient.Builder setupProxy(OkHttpClient.Builder builder, ProxyAddress proxyAddress) {

		// See if we have a proxy configured
		if (proxyAddress != null && proxyAddress.isValid()) {
			var proxyInetAddress = new InetSocketAddress(proxyAddress.getHostname(), proxyAddress.getPort());

			// logger.info("Using the proxy information: " + proxyInetAddress);
			builder.proxy(new Proxy(Proxy.Type.HTTP, proxyInetAddress));

			// If we have a proxy username, add support for authentication.
			if (proxyAddress.getUsername() != null && !proxyAddress.getUsername().isBlank()) {
				var password = proxyAddress.getPassword() != null ? proxyAddress.getPassword() : "";

				var authenticator = new Authenticator() {
					public okhttp3.Request authenticate(Route route, Response response) throws IOException {
						// Prevent retry loop
						if (response.request().header("Proxy-Authorization") != null) {
							// We already tried to authenticate and failed, give up
							logger.debug("Proxy authentication failed...");
							return null;
						}

						logger.debug("Doing proxy authentication...");
						String credential = Credentials.basic(proxyAddress.getUsername(), password);
						return response.request().newBuilder().header("Proxy-Authorization", credential).build();
					}
				};
				builder.proxyAuthenticator(authenticator);
			}
		}

		return builder;
	}

	public ProcessStats procesBomStructure(BomNode bomNode) throws Exception {

		logger.info("Starting Vertex export for: " + bomNode);
		logger.debug("procesBomStructure bomline::" + bomNode);
		print(bomNode, 0);
		// var topLevelFuture = processChildObject(bomNode);
		CompletableFuture<RevisionJobInfo> topLevelFuture = processChildObject(bomNode);
		logger.debug("Check -----topLevelFuture-------->" + topLevelFuture);
		// Add a last comline count for the top bomline.

		// Wait for all tasks to finish
		CompletableFuture<Void> allDone = CompletableFuture
				.allOf(partFutures.values().toArray(new CompletableFuture[0]));
		allDone.get(); // Wait for completion
		// Shutdown the executor
		partExecutor.shutdown(); // if it's ExecutorService
		if (!partExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
			logger.warn("Executor did not terminate in time, forcing shutdown.");
			partExecutor.shutdownNow();
		}

		processStats.incBomlineCount();

		// bomNode.toString();

		return processStats;
	}

	/** Recursively prints the tree with indentations. */
	public static void print(BomNode node, int level) {
		if (node == null)
			return;

		String titleOrName = (node.getData().getTitle() != null && !node.getData().getTitle().isEmpty())
				? node.getData().getTitle()
				: node.getData().getName();
		System.out.println(String.format("%s%s (%s)", "  ".repeat(level), titleOrName, node.getData().getType()));
		logger.debug("{}{} ({})", "  ".repeat(level), titleOrName, node.getData().getType());

		for (BomNode child : node.getChildren()) {
			print(child, level + 1);
		}
	}

	private CompletableFuture<RevisionJobInfo> processChildObject(BomNode bomline) throws Exception {
		// Get only actual child items (not relationship/design wrappers)
		var childOccurrences = getChildOccurrences(bomline);

		occurrenceGraph.put(bomline, childOccurrences);

		logger.debug("Processing: {} -> {} child items", bomline.getData().getName(), childOccurrences.size());
		var bomlineCount = countChildOccurrences(childOccurrences);
		processStats.incBomlineCount(bomlineCount);
		logger.info("Expanded bomline: {}, child count: {}", bomline.getData().getName(), bomlineCount);

		if (!childOccurrences.isEmpty()) {
			// Recurse into children first
			for (var child : childOccurrences.keySet()) {
				processChildObject(child);
			}

			// Process current node as an assembly
			return processAssembly(bomline, childOccurrences);
		} else {
			// Process current node as a single part
			return processPart(bomline);
		}
	}

	private Map<BomNode, List<BomNode>> getChildOccurrences(BomNode parentNode) {
		Map<BomNode, List<BomNode>> partOccurrences = new LinkedHashMap<>();

		for (BomNode childNode : parentNode.getChildren()) {
			Item childData = childNode.getData();
			String childType = childData.getType();

			logger.debug("Analyzing child node: {} ({})", childData.getName(), childType);
//			if ("Knowledgeware".equals(childType)) {
//				logger.info("childType is Knowledgeware ::: ------------>" + childType);
//				continue;
//
//			}

			boolean isRelationshipOrDesign = childType != null && (childType.toLowerCase().contains("instance")
					|| "3DShape".equalsIgnoreCase(childType) || "Knowledgeware".equalsIgnoreCase(childType));

			if (isRelationshipOrDesign) {
				// Dive deeper into children of relationships and designs
				partOccurrences.putAll(getChildOccurrences(childNode));
			} else {
				// This is a valid child item
				List<BomNode> occurrences = new ArrayList<>(parentNode.getOccurrencesOf(childNode));
				partOccurrences.put(childNode, occurrences);

				// Also get children of this item recursively
				partOccurrences.putAll(getChildOccurrences(childNode));
			}
		}

		return partOccurrences;
	}

	// Main for the Assembly
	private CompletableFuture<RevisionJobInfo> processAssembly(BomNode BomNode,
			Map<BomNode, List<BomNode>> childOccurrences) throws Exception {
		var bomlineInfo = ensureBomlineInfo(BomNode, childOccurrences);
		// Let's do some special counting of parts having more that one occurrence.
		var extraCount = childOccurrences.entrySet().stream().filter(v -> v.getValue().size() > 1)
				.mapToInt(f -> countOccurrencesGraph(f.getKey()) * (f.getValue().size() - 1)).sum();
		processStats.incBomlineCount(extraCount);

		// A Future DependencyManager should be implemented to ensure we don't have
		// thread starvation.
		// Start the creation of the part if we have not seen it.
		return partFutures.computeIfAbsent(BomNode.getData(),
				bl -> CompletableFuture.supplyAsync(() -> assemblyBomlineReady(BomNode, bomlineInfo), partExecutor));
	}

	private RevisionJobInfo assemblyBomlineReady(BomNode BomNode, BomlineInfo<Item> bomlineInfo) {
		try {
			Item bomline = BomNode.getData();

			// Get or create the part and part revision
			logger.debug("bomline----------->" + bomline);
			logger.debug("bomlineInfo----------->" + bomlineInfo);
			var registeredPartRevision = getOrCreateRegisteredPartRevision(bomlineInfo);
			var partRevisionUUID = registeredPartRevision.getId();
			logger.debug("partRevisionUUID:::" + partRevisionUUID);
			mpPartRevisionUUID.put(bomline, partRevisionUUID);
			var existingJob = plmService.getJobsForRegisteredPartRevision(partRevisionUUID);
			logger.debug("existingJob.isEmpty()::::" + existingJob.isEmpty());
			// if (existingJob.isEmpty() ||
			// existingJob.get().getStatus().compareTo(JobStatus.FAILED) == 0) {
			if (existingJob.isEmpty()) {
				// If we don't have an existing job,
				if (existingJob.isEmpty()) {
					// log a message saying that we are creating a new one.
					logger.info("Creating RegisteredPartRevisionJob for assembly: " + bomlineInfo + ", revisionId: "
							+ partRevisionUUID);
				} else {
					// Otherwise log a warning message that we have found a old failed job.
					logger.warn("Rescheduling a previous failed job for assembly: " + bomlineInfo + ", revisionId: "
							+ partRevisionUUID);
				}
				logger.debug("createAsssemblyDefinition::::");
				logger.debug("createAsssemblyDefinition:::bomline:" + bomline);
				logger.debug("createAsssemblyDefinition::bomlineInfo::" + bomlineInfo);
				logger.debug(
						"createAsssemblyDefinition::bomlineInfo.getRevisionInfo()::" + bomlineInfo.getRevisionInfo());
				logger.debug("createAsssemblyDefinition::bomlineInfo.getRevisionInfo().getChildInstances::"
						+ bomlineInfo.getRevisionInfo().getChildInstances());

				List<? extends AssemblyInstance<Item>> instances = bomlineInfo.getRevisionInfo().getChildInstances();
				RevisionInfo<Item> revisionInfo = bomlineInfo.getRevisionInfo();
				revisionInfo.getChildInstances();
				logger.info("revisionInfo ------>" + revisionInfo);
				logger.info("revisionInfo.getChildInstances();--------------->" + revisionInfo.getChildInstances());
				logger.info("assembly instances  ------------>" + instances);
				// bomLine -> Item{type='VPMReference', id='DE66315400001A5C686D214E0001CC26',
				// name='prd-R1132103529756-00000003',
				// cestamp='ABF3F733BF261000686D231100007404', created=2025-07-08T13:54:25Z,
				// modified=2025-07-08T13:54:25Z, owner='vertex3d', title='Physical
				// Product00000003', revision='A', organization='Company Name', state='IN_WORK',
				// collabspace='Common Space'}
				// Create a assembly definition from the children.
				var assemblyDefinition = createAsssemblyDefinition(BomNode, instances);
				logger.info("assemblyDefinition  ------------>" + assemblyDefinition);
				// Supplier function to use
				Supplier<RevisionJobInfo> func = () -> plmService.createRegisteredPartRevisionJob(partRevisionUUID,
						assemblyDefinition);
				logger.info("RevisionJobInfo.func ------------->" + func);

				// We are creating a new assaembly so increment and call the supplier...
				processStats.incAssemblyNodeCount();
				logger.info("processStats.incAssemblyNodeCount() ----------->" + processStats.getAssemblyNodeCount());
				return createPartRevisionJob(partRevisionUUID, func);
			} else {
				logger.info("Found existing RegisteredPartRevisionJob for part: " + partRevisionUUID);
				return new RevisionJobInfo(partRevisionUUID, existingJob.get());
			}
		} catch (ApiException ex) {
			ex.printStackTrace();
			throw new RuntimeException(ex);
		}
	}

	private AssemblyDefinition createAsssemblyDefinition(BomNode BomNode,
			List<? extends AssemblyInstance<Item>> instances) {
		// Get the Revision Jobs from the futures.

		logger.debug("createAsssemblyDefinition ::" + BomNode);
		logger.debug("createAsssemblyDefinition ::" + instances.size());
		logger.debug("createAsssemblyDefinition ::" + instances);
		var revisionJobs = instances.stream()
				.map(c -> new Pair<>(partFutures.get(c.getAttachedObject()).join(), c.getAttachedObject()))
				.collect(Collectors.toList());

		// Wait for the Revision jobs to complete.
		var completedRevisions = waitForJobsToComplete(revisionJobs);

		logger.info("completedRevisions ------------>" + completedRevisions);

		// This will hold the PartInstance objects for all the successful jobs.
		var assemblyDefinition = new AssemblyDefinition();

		boolean isAssemblyDefinitionFound = false;
		for (var childInfo : instances) {
			// If this is a successful revision.
			var childProductRevisionUUID = childInfo.getProductRevisionUUID();
			logger.info("childInfo.getProductRevisionUUID() ---------------->" + childProductRevisionUUID);
			logger.info("mpPartRevisionUUID---------------->" + mpPartRevisionUUID);
			if (childProductRevisionUUID == null) {
				var childItem = childInfo.getAttachedObject();
				logger.info("childItem ------------>" + childItem);
				logger.info("Children Type ----------->" + childItem.getType());

				var bomNodechildren = BomNode.getChildren();
				for (BomNode childBomNode : bomNodechildren) {
					Item childBomNodeItem = childBomNode.getData();
					logger.info("childBomNodeItem --------------->" + childBomNodeItem);
					if ("VPMInstance".equalsIgnoreCase(childBomNodeItem.getType())) {
						logger.info("VPMInstance --------------->");
						var bomNodeInstanceChildren = childBomNode.getChildren();
						logger.info("bomNodeInstanceChildren --------------->" + bomNodeInstanceChildren);
						BomNode childBomNodeInstance = bomNodeInstanceChildren.size() > 0
								? bomNodeInstanceChildren.get(0)
								: null;
						logger.info("childBomNodeInstance --------------->" + childBomNodeInstance);
						if (childBomNodeInstance != null) {
							childBomNodeItem = childBomNodeInstance.getData();
						}
					}
					logger.info("childBomNodeItem --------------->" + childBomNodeItem);
					logger.info("childBomNodeItem.getId() --------------->" + childBomNodeItem.getId());
					logger.info("childBomNodeItem.getType) --------------->" + childBomNodeItem.getType());

					if (childItem != null && childItem.getId().equalsIgnoreCase(childBomNodeItem.getId())) {
						childProductRevisionUUID = mpPartRevisionUUID.get(childItem);
						logger.info("mpPartRevisionUUID-----------childProductRevisionUUID----->"
								+ childProductRevisionUUID);
						break;
					}

				}

			}
			if (completedRevisions.contains(childProductRevisionUUID)) {
				// Add a new partInstance data for the succeeded job.
				var partInstance = createPartInstanceData(childProductRevisionUUID, childInfo.getMatrix());

				if (partInstance != null) {
					assemblyDefinition.addInstancesItem(partInstance);
					isAssemblyDefinitionFound = true;
				}
			} else {
				logger.warn("Unable to find completedRevisions for: " + childInfo.getProductRevisionUUID());
				// return assemblyDefinition;
//				return null;
			}
		}
		logger.info("Created assembly definition, PartInstance count: " + assemblyDefinition + ", bomline: " + BomNode);
		logger.debug("isAssemblyDefinitionFound: " + isAssemblyDefinitionFound);
		logger.debug("Assembly definition: " + assemblyDefinition.toJson());

		if (!isAssemblyDefinitionFound) {
			return null;
		}

		return assemblyDefinition;
	}

	private Set<UUID> waitForJobsToComplete(List<Pair<RevisionJobInfo, Item>> revisionJobs) {
		// The timer when we started waiting on the job.
		var timer = DurationTimer.Get();

		var successfulPartRevisionJobUUIDs = new HashSet<UUID>();

		// Get the RevisionJobs from the list of pairs.
		var revisionJobList = revisionJobs.stream().filter(rj -> {
			// If we have a successful job already, just add it to the output.
			if (rj.getLeft().getJobId().getStatus().compareTo(JobStatus.SUCCESS) == 0) {
				successfulPartRevisionJobUUIDs.add(rj.getLeft().getRevisionId());
				return false;
			}
			return true;
		})
				// Collect only unique/distinct jobs.
				.map(Pair::getLeft).distinct().collect(Collectors.toList());

		// Wait for all the revision jobs to complete.
		var completedRevisionJobs = plmService.waitForJobsToComplete(revisionJobList);

		// Loop over all the jobs we have and see which ones are successful.
		for (var completedRevisionJob : completedRevisionJobs) {
			if (completedRevisionJob != null) {
				var revisionId = completedRevisionJob.getRevisionId();
				var jobId = completedRevisionJob.getJobId();
				// Check the status and take appropriate action.
				if (jobId.getStatus().compareTo(JobStatus.SUCCESS) == 0) {
					logger.info("Job succeeded on: " + revisionId + ", job info: " + jobId.toJson());
					successfulPartRevisionJobUUIDs.add(completedRevisionJob.getRevisionId());
				} else {
					// Increment the job failure and create a message.
					processStats.incJobFailureCount();
					var message = "Job failed on: " + revisionId + ", job info: " + jobId.toJson();
					// If we allow failures, log the exception
					if (config.getProcessControl().getAllowJobFailure()) {
						logger.warn(message);
					} else {
						throw new RuntimeException(message);
					}
				}
			}
		}

		logger.info("Finished waiting on jobs: " + revisionJobs.size() + ", time: "
				+ StringUtils.GetDurationString(timer.getDuration()));

		return successfulPartRevisionJobUUIDs;
	}

	private RevisionJobInfo createPartRevisionJob(UUID partRevisionUUID, Supplier<RevisionJobInfo> supplier) {
		logger.debug("Attempting to create part revision job for UUID: {}", partRevisionUUID);

		RevisionJobInfo createdJob = null;

		try {
			logger.debug("Invoking supplier to create revision job...");
			createdJob = supplier.get();
			logger.info("Successfully created job for revision UUID {}: {}", partRevisionUUID, createdJob);
		} catch (CompletionException ioe) {
			Throwable cause = ioe.getCause();
			if (cause instanceof ApiException ae && ae.getCode() == 409) {
				// A 409 Conflict means the job already exists (parallel creation likely).
				logger.warn("409 Conflict - Parallel job creation detected for part revision UUID: {}",
						partRevisionUUID);

				// Try to fetch the already existing job
				var optExistingPartRevisionJob = plmService.getJobsForRegisteredPartRevision(partRevisionUUID);
				if (optExistingPartRevisionJob.isPresent()) {
					var jobId = optExistingPartRevisionJob.get();
					createdJob = new RevisionJobInfo(partRevisionUUID, jobId);
					logger.info("Recovered existing job for part revision UUID {}: {}", partRevisionUUID, createdJob);
				} else {
					logger.error("409 Conflict received but no existing job found for revision UUID: {}",
							partRevisionUUID);
				}
			} else {
				logger.error("Unhandled exception during job creation for revision UUID {}: {}", partRevisionUUID,
						cause.getMessage());
				throw ioe; // Rethrow if not a handled 409
			}
		}

		if (createdJob != null) {
			processStats.incJobCreated();
			logger.debug("Job creation (or recovery) complete. UUID: {}, Job: {}", partRevisionUUID, createdJob);
		} else {
			logger.error("Job creation failed or job not found for revision UUID: {}", partRevisionUUID);
		}

		return createdJob;
	}

	private CompletableFuture<RevisionJobInfo> processPart(BomNode bomline) throws Exception {
		// Ensure we have the information build for this bomline.
		var bomlineInfo = ensureBomlineInfo(bomline, null);
		logger.debug("bomlineInfo:::::");

		// Make sure we get any download started for the bomline.
		// We want this to happen is a specific thread.

		var appData = getTranslationFile(bomline);
		logger.debug("processPart:::::" + appData);
		handleTranslationFile(appData,bomline);

		// A Future DependencyManager should be implemented to ensure we don't have
		// thread starvation.

		logger.debug("Check ------------->" + 651);
		// Start the creation of the part if we have not seen it.
		CompletableFuture<RevisionJobInfo> computeIfAbsent = partFutures.computeIfAbsent(bomline.getData(),
				bl -> CompletableFuture.supplyAsync(() -> partBomlineReady(bomline, bomlineInfo), partExecutor));

		logger.debug("Check ------------->" + 686);
		return computeIfAbsent;
	}

	private Optional<DerivedOutputsResponse> getTranslationFile(BomNode bomline) throws Exception {
		try {
			// If we haven't seen this, lookup the translation file.
			return translationInfo.computeIfAbsent(bomline, bl -> {
				try {
					logger.info("getTranslationFile :: Inside the Try :::" + bl);
					DerivedOutputsResponse appData = getTranslationAppData(bl, null);
					return Optional.ofNullable(appData == null ? new DerivedOutputsResponse() : appData);
				} catch (Exception e) {
					// Wrap this into a RuntimeExeption.
					throw new RuntimeException(e);
				}
			});

		} catch (RuntimeException re) {
			// We most likely have a wrapped WTException.
			if (re.getCause() instanceof Exception) {
				throw (Exception) re.getCause();
			}
			;
			throw re;
		}
	}

	private Optional<CompletableFuture<File>> handleTranslationFile(Optional<DerivedOutputsResponse> translationFile,BomNode bomline) {
		// If we have a translation file, see if we have the download started (in the
		// map or not)
		return translationFile
				.map(appData -> downloadInfo.computeIfAbsent(appData, ad -> CompletableFuture.supplyAsync(() -> {
					// Start a timer
					var timer = DurationTimer.Get();
					System.out.println("Appdata ::: --------->" + appData);
					List<String> ids = DerivedOutputUtils.getDerivedOutputObjectID(ad);
					System.out.println(" Id 's For Derived inputs ::: ---------->" + ids);
					String doObjectID = ids.size() > 0 ? ids.get(0) : "";
					List<DerivedOutputFile> files = DerivedOutputUtils.collectAllFiles(ad);
					System.out.println("Files ------------>" + files);
					if (files.isEmpty() && ids.size() > 0) {
						try {
							System.out.println("Rule Converor ::" + config.getStructureGeneration().getRuleConvertor());
							System.out.println(
									"Rule Native Formate ::" + config.getStructureGeneration().getNativeFormat());
							System.out.println(
									"Rule  Source Type ::" + config.getStructureGeneration().getRuleSourceType());
							System.out.println("Files are empty cration Derived Outputs");
							DerivedOutputRuleResponse response = services.genateDerivedOutputsRules(ids.get(0), config);
							System.out.println("DerivedOutputRuleResponse ::: --->" + response);
							
							String ruleId = getDerivedOutputRuleId(response);
							String derived_response = services.createDerivedOutput(ids.get(0), ruleId, config);
							System.out.println("Rule ID ::: -->" + ruleId);
							System.out.println("Derived Output Total Response ::: ---->" + derived_response);

								
								if (derived_response != null) {
									System.out.println("------------ Calling Again -----------");

									String status = jsonParseForGettingResponse(derived_response);
									System.out.println("----------------Status First :::"+status);
									int i=0;
									while (("Created".equalsIgnoreCase(status))) {
											DerivedOutputsResponse derivedoutputData = services.getDerivedoutputData(ids.get(0),config);
											files = DerivedOutputUtils.collectAllFiles(derivedoutputData);
											System.out.println("files in the loop :::"+files);
											if(!(files==null || files.isEmpty())){
											break;
											}

										Thread.sleep(10000);
										i++;
										if(i>10) {
											break;
										}
									}
									//handleTranslationFile(translationFile);
								}
						} catch (Exception e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
					}
					logger.debug("Total files = " + files.size());
					List<DerivedOutputFile> result = DerivedOutputUtils.onlyDownloadableCatParts(files,
							config.getStructureGeneration().getNativeFormat());
					logger.debug("result::::::::::::::" + result);
					DerivedOutputFile doFile = result.size() > 0 ? result.get(0) : null;
					logger.debug("doFile::::::::::::::" + doFile);
					if (doFile != null) {
						// Create a printable name for the download.
						var appDataInfo = new Pair<>(doFile.toString(), doFile.getFilename()).toString();
						// Let's start downloading the file.
						logger.info("Download started for: " + appDataInfo);
						logger.debug("appDataInfo::::::::::::::" + appDataInfo);

						logger.debug("x3dsTempDir::::::::::::::" + x3dsTempDir);
						logger.debug("doFile.getFilename()::::::::::::::" + doFile.getFilename());

						// Create the full path for the download.
						var filePath = x3dsTempDir.resolve(doFile.getFilename());
						logger.debug("filePath::::::::::::::" + filePath);
						try {
							logger.debug("inside try::::::::::::::");
							// Download the CATPart File in to filePath
							services.writeContentStream(doObjectID, doFile.getId(), filePath, config);

						} catch (Exception e) {
							e.printStackTrace();
							logger.warn("Failed to download file: " + filePath, e);
							return null;
						} finally {
							// Make sure we reset the context in the thread pool.
							// SessionContext.setContext(previousContext);
						}

						// Log some stats...
						var timeTaken = timer.getDuration();
						var timeElapsedSec = timeTaken.toNanos() / 1_000_000_000.0;
						var bytesPerSec = timeElapsedSec > 0.0 ? doFile.getFilesize() / timeElapsedSec : 0.0;

						var fileSizeString = StringUtils.GetFileSizeString(doFile.getFilesize());
						var bytesPerSecString = bytesPerSec > 0.0 ? StringUtils.GetFileSizeString(bytesPerSec) + "/s"
								: "N/A";
						var durationString = StringUtils.GetDurationString(timeTaken);

						logger.info(
								"Download complete for: " + appDataInfo + ", size: " + fileSizeString + ", duration: "
										+ durationString + ", speed: " + bytesPerSecString + ", path: " + filePath);

						return filePath.toFile();
					}
					return null;

				}, downloadExecutor)));
	}

	// This should normally be used by getTranslationFile and broken out to make
	// that method cleaner
	private DerivedOutputsResponse getTranslationAppData(BomNode bomline, DerivedOutputsResponse appData) {
		logger.debug("Inside getTranslationAppData " + bomline.toString());
		DerivedOutputsResponse LocalAppData = null;
		try {
			if (appData != null) {
				LocalAppData = appData;
			}
			logger.debug("DerivedOutputsResponse:::::" + bomline);
			for (BomNode child : bomline.getChildren()) {
				var item = child.getData();
				logger.debug("item:::::" + item);
				logger.debug("type :::" + item.getType());
				if ("3DShape".equalsIgnoreCase(item.getType())) {
					String getId = item.getId();
					logger.info("3DShape Id :::" + getId);

					LocalAppData = services.getDerivedoutputData(getId, config);
					break;

				} else {
					DerivedOutputsResponse tmpAppData = getTranslationAppData(child, appData);
					if (tmpAppData != null) {
						LocalAppData = tmpAppData;
					}
				}
			}
			logger.info("App Data After Fetching ::::: " + LocalAppData);
			return LocalAppData;

		} catch (Exception e) {
			logger.warn("Exception trying to find CAD document", e);
		}

		return null;
	}

	private BomlineInfo<Item> ensureBomlineInfo(BomNode bomNode, Map<BomNode, List<BomNode>> childOccurrences)
			throws Exception {
		try {
			Item item = bomNode.getData();

			// If we haven't seen this before, make a new one.
			return bomlineInfoMap.computeIfAbsent(item, bl -> {
				try {
					// logger.debug("ensureBomlineInfo bomline ::" + bomline);
					var hasOccurrences = childOccurrences != null && !childOccurrences.isEmpty();
					var suppliedPartId = helpers.getPartSuppliedId(item);
					logger.debug("ExportToVertex .suppliedPartId------->" + suppliedPartId);
					var partDisplayName = helpers.getItemDisplayName(item);
					var suppliedRevisionId = helpers.getProductRevisionSuppliedId(item);
					var revisionDisplayName = helpers.getItemRevisionDisplayName(item);

					// Should a scene be created?
					var createScene = helpers.getCreateScene(item, hasOccurrences);
					logger.debug("ExportToVertex .createScene----" + item.getName() + "--->" + createScene);
					var vertexWorkspaceURN = config.getStructureGeneration().getVertexWorkspaceURN();

//					logger.debug("ensureBomlineInfo suppliedPartId ::"+suppliedPartId);
//					logger.debug("ensureBomlineInfo partDisplayName ::"+partDisplayName);
					// Create the part information
					var partInfo = new ItemInfo(suppliedPartId, partDisplayName, createScene, vertexWorkspaceURN);

					// Collect the metadata for this part.
					var propertyKeys = config.getStructureGeneration().getPropertyKeys();
					// var metadata = new HashMap<String, MetadataValue>();
					var metadata = this.convertToVertexMetadata(getMetadata(item, propertyKeys));

					// If we have occurrences, build the instances.
					var childInstances = hasOccurrences ? buildAssemblyInstances(bomNode, childOccurrences) : null;

					// Find the translation file for this part.

					Optional<DerivedOutputsResponse> translationFile = hasOccurrences ? Optional.empty()
							: getTranslationFile(bomNode); // see helper below

					// ENOVIA objects are identified by physicalId
					String translationFileId = translationFile.map(DerivedOutputsResponse::getID).orElse(null);

					var useIterationId = config.getStructureGeneration().getUseRevisionIteration();

					// We can now build the revision information.
					var revisionInfo = new RevisionInfo<Item>(suppliedRevisionId, revisionDisplayName, metadata,
							childInstances, translationFileId, useIterationId);
					logger.debug("Export to Vertex :: ensureBomlineInfo  ::revisionInfo --------->");
					/*
					 * logger.debug(
					 * "Export to Vertex :: ensureBomlineInfo  ::new BomlineInfo<>(bl, partInfo, revisionInfo) --------->"
					 * + new BomlineInfo<>(bl, partInfo, revisionInfo));
					 */

					return new BomlineInfo<>(bl, partInfo, revisionInfo);
				} catch (Exception e) {
					// Wrap this into a RuntimeExeption.
					throw new RuntimeException(e);
				}
			});
		} catch (RuntimeException re) {
			// We most likely have a wrapped WTException.
			if (re.getCause() instanceof Exception) {
				throw (Exception) re.getCause();
			}
			;
			throw re;
		}
	}

	private Map<String, String> getMetadata(Item part, List<String> propertyKeys) {
		// No keys, no properties.
		if (propertyKeys == null || propertyKeys.isEmpty()) {
			return null;
		}

		Map<String, String> metaData = new HashMap<>();
		for (String key : propertyKeys) {
			ArrayList<String> arr;
			try {
				arr = getAllAttrValue(key, part);
				if (arr != null && arr.size() > 1 && !arr.get(1).isEmpty()) {
					metaData.put(arr.get(0), arr.get(1));
				}
			} catch (Exception e) {
				logger.warn("Failed to read property value", e);
			}
		}
		return metaData;
	}

	private ArrayList<String> getAllAttrValue(String key, Item part) {
		ArrayList<String> arr = new ArrayList<>();
		arr.add(key);
		try {
			Map<String, Object> info = part.getInfo();
			arr.add(info != null && info.get(key) != null
					? (info.get(key) instanceof Date ? ((Date) info.get(key)).toString() : info.get(key).toString())
					: "");
		} catch (Exception e) {
			logger.warn("Failed to load attribute {} for part {}: {}", key, part.getName(), e.getMessage());
			arr.add(key);
			arr.add("");
		}
		return arr;
	}

	private Map<String, MetadataValue> convertToVertexMetadata(Map<String, String> metadata) {
		// No metadata, no return data...
		if (metadata == null || metadata.isEmpty()) {
			return null;
		}

		Map<String, MetadataValue> vertexMetadata = new HashMap<>();
		for (var entry : metadata.entrySet()) {
			MetadataStringValue stringValue = new MetadataStringValue();
			stringValue.setValue(entry.getValue());
			stringValue.type("metadata-string-value");
			MetadataValue value = new MetadataValue(stringValue);
			vertexMetadata.put(entry.getKey(), value);
		}
		return vertexMetadata;
	}

	private List<AssemblyInstance<Item>> buildAssemblyInstances(BomNode parentBomNode,
			Map<BomNode, List<BomNode>> childOccurrences) throws Exception {

		// If we have no occurrence data, we have nothing to do...
		if (childOccurrences == null || childOccurrences.isEmpty()) {
			return null;
		}

		// See if we allow job failures
		boolean allowJobFailures = config.getProcessControl().getAllowJobFailure();

		// This will be the built instances
		List<AssemblyInstance<Item>> outputList = new ArrayList<>();

		for (Map.Entry<BomNode, List<BomNode>> partOccurrences : childOccurrences.entrySet()) {
			// The bomline that has one or many occurrences
			BomNode bomline = partOccurrences.getKey();
			Item item = bomline.getData(); // Assuming BomNode.getData() returns an Item

			logger.debug("Export to vertex :: buildAssemblyInstances :: bomline: " + bomline);
			logger.debug("Export to vertex :: buildAssemblyInstances :: item name: " + item.getName());

			// Get the future for this item
			CompletableFuture<RevisionJobInfo> partFuture = partFutures.get(item);
			logger.debug("Export to vertex :: buildAssemblyInstances :: partFuture " + partFuture);
			if (partFuture == null) {
				throw new Exception("Failed to find future for: " + item.getName());
			}

			// Process all the occurrences for the bomline
			for (BomNode occurrence : partOccurrences.getValue()) {
				try {
					// Make sure we have a successful future
					RevisionJobInfo jobInfo = partFuture.get();

					// Get the transform from the occurrence
					var transform = helpers.buildEnoviaTransform(parentBomNode, occurrence);

					// Build the assembly instance and add it to output list
					var instance = new EngItemAssemblyInstance(item, jobInfo.getRevisionId(), transform);
					outputList.add(instance);

				} catch (InterruptedException | ExecutionException e) {
					logger.warn("Failed to get successful future for: " + item.getName(), e);
					e.printStackTrace();
					if (!allowJobFailures) {
						throw new Exception(
								"Failed to get future for: " + item.getName() + ", exception: " + e.toString());
					}
				}
			}
		}

		return outputList;
	}

	private int countOccurrencesGraph(BomNode bomLine) {
		// See if we can find the mapped occurrences.
		var childOccurrences = occurrenceGraph.get(bomLine);
		if (childOccurrences == null) {
			return 0;
		}
		// Count up the child occurrences down the graph
		return countChildOccurrences(childOccurrences)
				+ childOccurrences.keySet().stream().mapToInt(v -> countOccurrencesGraph(v)).sum();
	}

	private int countChildOccurrences(Map<BomNode, List<BomNode>> childOccurrences) {
		// Count up all the occurrences for a specified map.
		return childOccurrences.values().stream().mapToInt(v -> v != null ? v.size() : 0).sum();
	}

//
	private RevisionJobInfo partBomlineReady(BomNode bomline, BomlineInfo<Item> bomlineInfo) {

		try {
			// Do we allow downloadFailure
			var allowDownloadFailure = config.getProcessControl().getAllowDownloadFailure();

			// Get or create the part and part revision
			var registeredPartRevision = getOrCreateRegisteredPartRevision(bomlineInfo);
			logger.info("Total Data --------->"+registeredPartRevision);
			var partRevisionUUID = registeredPartRevision.getId();
			logger.debug("partRevisionUUID:::" + partRevisionUUID);
			mpPartRevisionUUID.put(bomline.getData(), partRevisionUUID);
			var existingJob = plmService.getJobsForRegisteredPartRevision(partRevisionUUID);
			logger.debug("partBomlineReady existingJob      " + existingJob);
			
//		Optional<JobRegisteredPartRevisionJobId> jobsForRegisteredPartRevision = plmService.getJobsForRegisteredPartRevision(existingJob.get().getId());
//		logger.info("Getjon info ---------->"+);
		if (existingJob.isEmpty() || existingJob.get().getStatus().compareTo(JobStatus.FAILED) == 0) {
				

				// logger.debug("partBomlineReady existingJob.get().getStatus()
				// "+existingJob.get().getStatus());

				logger.debug("translation data if translationInfo      " + translationInfo);
				logger.debug("translation data if bomline      " + bomline);
				// Get the translation data if any.
				var appData = translationInfo.get(bomline);
				logger.debug("translation data if appData      " + appData);

				// If we don't have an ApplicationData object.
				if (appData == null) {
					processStats.incMissingGeometryCount();
					logger.warn("Missing geometry file on: " + bomlineInfo);

					// If we are not making placeholders,
					if (!config.getStructureGeneration().getCreateEmptyProductPlaceholder()) {
						// return null to indicate.
						return null;
					}
				}

				logger.debug("existingJob     " + existingJob);
				// If we don't have an existing job,
				/*
				 * if (existingJob == null) { // log a message saying that we are creating a new
				 * one. logger.info("Creating RegisteredPartRevisionJob for: " + bomlineInfo +
				 * ", revisionId: " + partRevisionUUID + ", geometry: " + appData.toString()); }
				 * else { // Otherwise log a warning message that we have found a old failed
				 * job. logger.warn("Rescheduling a previous failed job for: " + bomlineInfo +
				 * ", revisionId: " + partRevisionUUID + ", geometry: " + appData.toString()); }
				 */

				logger.debug("getGeometryFile    allowDownloadFailure " + allowDownloadFailure);
				// Get the file from the future.
				var geometryFile = getGeometryFile(appData, allowDownloadFailure);

				// Let's make the data for the supplier function.
				var file = geometryFile.orElse(null);
				logger.debug("file::::" + file);
				var filename = geometryFile.map(File::getName).orElse(null);
				logger.debug("filename::::" + filename);

				// Add the data size to the processStats.
				if (file != null) {
					processStats.incGeometryFileCount();
					processStats.addGeometrySize(file.length());
				}
				logger.debug("Check ---------->1");

				// Supplier function to use
				Supplier<RevisionJobInfo> func = () -> plmService.createRegisteredPartRevisionJob(partRevisionUUID,
						file, filename, allowDownloadFailure);
				logger.debug("Check ---------->2");

				// We are creating a new part so increment and call the supplier...
				processStats.incProductNodeCount();
				logger.debug("Check ---------->3");
				return createPartRevisionJob(partRevisionUUID, func);

			} else {
				logger.info("Found existing RegisteredPartRevisionJob for part: " + partRevisionUUID);
				return new RevisionJobInfo(partRevisionUUID, existingJob.get());
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			throw new RuntimeException(ex);
		}
	}

	private Optional<File> getGeometryFile(Optional<DerivedOutputsResponse> translationFile, boolean allowException) {
		// If we have a translation file, see if we have the download started (in the
		// map or not)
		return translationFile.map(appData -> {

			var downloadFuture = downloadInfo.getOrDefault(appData, CompletableFuture.completedFuture(null));
			logger.debug("downloadFuture :::" + downloadFuture);

			try {
				if (downloadFuture.join() != null) {
					// Get the original filename and the file object.
					var downloadedFile = downloadFuture.join();
					logger.info("Returning download information for: " + translationFile.get().toString() + ", path: "
							+ downloadedFile.getAbsolutePath() + ", size: "
							+ StringUtils.GetFileSizeString(downloadedFile.length()));
					// This is what we are returning...
					return downloadedFile;
				}
			} catch (Throwable e) {
				// Find the toplevel exception.
				var toplevelEx = e;
				while (toplevelEx.getCause() != null && toplevelEx.getCause() != toplevelEx) {
					toplevelEx = toplevelEx.getCause();
				}

				// If we don't allow exceptions, re-throw.
				if (!allowException) {
					// If the exception is not wrapped, log and wrap the exception.
					if (e.getCause() == null || e.getCause() == e.getCause()) {
						logger.warn("Failed to download file for: " + appData.toString() + ", Exception: "
								+ toplevelEx.getMessage());
						throw new RuntimeException(toplevelEx);
					}
					throw new RuntimeException(e.getCause());
				} else {
					processStats.incMissingGeometryCount();
					logger.warn("Failed to download file for: " + appData.toString() + ", Exception: "
							+ toplevelEx.getMessage());
				}
			}
			// Missing data so return null...
			return null;
		});
	}

	private RegisteredPartRevision getOrCreateRegisteredPartRevision(BomlineInfo<Item> bomlineInfo)
			throws ApiException {
		// No matter, we need to have a Registered Part so get/create that first.
		var registeredPart = getOrCreateRegisteredPart(bomlineInfo);
		logger.debug("registeredPart ------------->" + registeredPart);

		// Step 2: Extract revision info from BomlineInfo
		var revisionInfo = bomlineInfo.getRevisionInfo();
		var suppliedIdPair = revisionInfo.getSuppliedId(); // Pair<rev, iter>
		var suppliedIterationId = !suppliedIdPair.getRight().isBlank() ? suppliedIdPair.getRight() : null;

		// Step 3: Try to find an existing Registered Part Revision
		var registeredPartRevision = getExistingRegisteredPartRevision(bomlineInfo);
		if (registeredPartRevision != null) {
			logger.debug("Found existing registered part revision: {}", registeredPartRevision.getId());
			return registeredPartRevision;
		}

		// Step 4: Try to create it
		try {
			registeredPartRevision = plmService.createRegisteredPartRevisionWithMetadata(registeredPart.getId(),
					suppliedIdPair.getLeft(), // Revision ID
					suppliedIterationId, // Iteration ID (nullable)
					revisionInfo.getDisplayName(), // Display name
					revisionInfo.getMetadata() // Metadata
			);
			
			logger.info("Created new registered part revision: {}", registeredPartRevision.getId());
			Optional<RegisteredPart> datafromseane = plmService.getRegisteredPart(registeredPart.getId()+"") ;
			
			logger.info("Getting Seane Data ---------->"+datafromseane);
			
		} catch (CompletionException ioe) {
			if (ioe.getCause() instanceof ApiException ae && ae.getCode() == 409) {
				// Conflict - likely due to parallel creation
				logger.warn("409 Conflict - Registered part revision already exists for suppliedId: {}",
						suppliedIdPair);

				var optRevision = plmService.getRegisteredPartRevision(registeredPart.getId(), suppliedIdPair.getLeft(),
						suppliedIterationId);
				logger.info("optRevision---->"+optRevision);

				if (optRevision.isPresent()) {
					registeredPartRevision = optRevision.get();
					logger.info("Retrieved existing revision after 409: {}", registeredPartRevision.getId());
				} else {
					logger.error("409 received but no revision found for suppliedId: {}", suppliedIdPair);
				}
			}

			if (registeredPartRevision == null) {
				throw ioe; // Rethrow if we couldn't recover
			}
		}

		// Step 5: Cache the created or retrieved revision
		var mappingObject = new Pair<>(registeredPart.getId(), suppliedIdPair);
		registeredPartRevisions.put(mappingObject, registeredPartRevision);

		// Step 6: Final logs and return
		logger.debug("Metadata for part revision {}: {}", registeredPartRevision.getId(), revisionInfo.getMetadata());
		return registeredPartRevision;
	}

	private RegisteredPartRevision getExistingRegisteredPartRevision(BomlineInfo<Item> bomlineInfo)
			throws ApiException {
		// See if we can find the Registered Part.
		var registeredPart = getExistingRegisteredPart(bomlineInfo);
		if (registeredPart == null) {
			return null;
		}

		// Get the revision info from the bomline info object.
		var revisionInfo = bomlineInfo.getRevisionInfo();

		// Part is found, let's see if we can find the Revision.
		var suppliedIdPair = revisionInfo.getSuppliedId();
		var mappingObject = new Pair<>(registeredPart.getId(), suppliedIdPair);
		var suppliedIterationId = !suppliedIdPair.getRight().isBlank() ? suppliedIdPair.getRight() : null;
		var registeredPartRevision = registeredPartRevisions.get(mappingObject);
		if (registeredPartRevision != null) {
			return registeredPartRevision;
		}

		var optRegisteredPartRevision = plmService.getRegisteredPartRevision(registeredPart.getId(),
				suppliedIdPair.getLeft(), suppliedIterationId);
		logger.info("optRegisteredPartRevision----->"+optRegisteredPartRevision);
		// Do we have an existing Revision?
		if (optRegisteredPartRevision.isPresent()) {
			registeredPartRevision = optRegisteredPartRevision.get();
			logger.info("Found existing registered part revision for: " + bomlineInfo + ", registered part revision: "
					+ registeredPartRevision.toJson());
			
			
			
			// Since we can configure how we generate the SuppliedId, do some validation.
			if (!StringUtils.isEqual(revisionInfo.getDisplayName(), registeredPartRevision.getPlmDisplayName())) {
				logger.warn("Found existing registered part revision with different display names: "
						+ registeredPartRevision.getPlmDisplayName() + " != " + revisionInfo.getDisplayName());
			}
			// Add this to the map for caching.
			registeredPartRevisions.put(mappingObject, registeredPartRevision);
		}
		// Return the result, might be null.
		return registeredPartRevision;
	}

	public String jsonParseForGettingResponse(String data) throws ParseException {
	    JSONParser parser = new JSONParser();
	    JSONObject root = (JSONObject) parser.parse(data);

	    org.json.simple.JSONArray memberArray = (org.json.simple.JSONArray) root.get("member");
	    if (memberArray != null && !memberArray.isEmpty()) {
	        JSONObject firstMember = (JSONObject) memberArray.get(0);
	        Object statusObj = firstMember.get("status");
	        if (statusObj != null) {
	            String status = statusObj.toString();
	            System.out.println("status---------------->" + status);
	            return status;
	        }
	    }

	    return null; // or throw custom exception if preferred
	}

	public String getDerivedOutputRuleId(DerivedOutputRuleResponse response) {
	    return response.getMember().stream()
	        .map(DerivedOutputRuleWrapper::getDerivedOutputRule)
	        .filter(Objects::nonNull)
	        .filter(rule -> 
	        (config.getStructureGeneration().getRuleConvertor()).equalsIgnoreCase(rule.getConverter()) &&
	        (config.getStructureGeneration().getNativeFormat()).equalsIgnoreCase(rule.getTarget()) &&
	        (config.getStructureGeneration().getRuleSourceType()).equalsIgnoreCase(rule.getSourceType()) &&
	            "ondemand".equalsIgnoreCase(rule.getRuleType())
	        )
	        .map(DerivedOutputRule::getRuleId)
	        .findFirst()
	        .orElse(null); // or replace with .orElse("") if you prefer an empty string
	}
	

}
