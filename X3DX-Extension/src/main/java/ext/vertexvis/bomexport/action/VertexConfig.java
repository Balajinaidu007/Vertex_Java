package ext.vertexvis.bomexport.action;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.annotations.SerializedName;

import ext.vertexvis.common.util.StringUtils;
import ext.vertexvis.common.util.TokenProcessor;
import ext.vertexvis.plm.kernel.client.utils.DryRunServiceConfig;

/**
 * Configuration class for Vertex integration, encapsulating settings for connection,
 * structure generation, client control, process control, and limits.
 *
 * @author Vertex3d
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class VertexConfig implements Cloneable {
	private static final Logger logger = LogManager.getLogger(VertexConfig.class.getName());

	/** Configuration for connecting to the 3DX msgbus Service. */
    private X3DSConnection X3DSConnection = new X3DSConnection();
	/** Configuration for Vertex connection settings. */
    private VertexConnection vertexConnection = new VertexConnection();
    /** Configuration for client control settings. */
    private ClientControl clientControl = new ClientControl();
    /** Configuration for process control settings. */
    private ProcessControl processControl = new ProcessControl();
    /** Configuration for structure generation settings. */
    private StructureGeneration structureGeneration = new StructureGeneration();
    /** Congigyration for the for DryRunService **/
    private DryRunServiceConfig dryRunServiceConfig = new DryRunServiceConfig();
    

    Integer totalAPIcount = 0; 
    
    
    public int getTotalAPicount() {
    	return totalAPIcount;
    }
    public int incgetTotalAPicount()
    {
        return totalAPIcount++;
    }

    
	
	   /**
     * Enum defining options for creating scenes in Vertex.
     */
    public static enum CreateSceneFor {
        None, All, Top, Assembly, Product;

        /**
         * Checks if the specified value is enabled under the current selection.
         *
         * @param enumValue The {@link CreateSceneFor} value to check.
         * @return True if this value matches or is covered by 'All', false otherwise.
         */
        public boolean isEnabled(CreateSceneFor enumValue) {
            return this == enumValue || this == All;
        }

        /**
         * Converts an integer ordinal to a {@link CreateSceneFor} value.
         *
         * @param enumOrdinal The integer ordinal to convert.
         * @return The corresponding {@link CreateSceneFor} value.
         * @throws IllegalStateException If the ordinal is invalid.
         */
        public static CreateSceneFor fromInt(int enumOrdinal) {
            switch (enumOrdinal) {
                case 0:
                    return None;
                case 1:
                    return All;
                case 2:
                    return Top;
                case 3:
                    return Assembly;
                case 4:
                    return Product;
                default:
                    throw new IllegalStateException();
            }
        }
    }

   
    /**
     * Default constructor for {@link VertexConfig}.
     */
    public VertexConfig() {
    }
    public ProcessControl getProcessControl() {
        return processControl;
    }
    
    /**
     * Gets the Vertex connection configuration.
     *
     * @return The {@link VertexConnection} instance.
     */
    public VertexConnection getVertexConnection() {
        return vertexConnection;
    }
    
    /**
     * Gets the client control configuration.
     *
     * @return The {@link ClientControl} instance.
     */
    public ClientControl getClientControl() {
        return clientControl;
    }
    
    /**
     * Gets the Msgbus Connection.
     *
     * @return The {@link X3DSConnection} instance.
     */
    public X3DSConnection getX3DSConnection() {
        return X3DSConnection;
    }
    
    /**
     * Gets the structure generation configuration.
     *
     * @return The {@link StructureGeneration} instance.
     */
    public StructureGeneration getStructureGeneration() {
        return structureGeneration;
    }
    
	
	/**
     * Configuration for connecting to the 3DX msgbus Service.
     */
    public static class X3DSConnection {
    	 /** jmsurl URL for the 3DX msgbus Service. */
       
        private String agent_id = "";
        /** Authorization ID Password for the 3DX msgbus Service. */
        private String agent_credentials = "";
        /** 3DSpace URL for the 3DX msgbus Service. */
        private String x3DSspace_url = "";
        
        private String x3DPass_url = "";
        
        
        /** client Id for the 3DX msgbus Service. */
        private String clientId = "";
        /** Topic Name for the 3DX msgbus Service. */
        private String tenantid = "";
        
        private String security_context ="";
               
        
        
      
        /**
         * Gets the ID for the 3DX msgbus Service.
         *
         * @return The URL.
         */
        public String getAgentId() {
            return agent_id;
        }

        public String getSecurity_context() {
			return security_context;
		}

		public void setSecurity_context(String security_context) {
			this.security_context = security_context;
		}

		/**
         * Sets the ID for the 3DX msgbus Service.
         *
         * @param hostname The agent_id to set.
         * @return This {@link X3DSConnection} instance for chaining.
         */
        public X3DSConnection setsecurity_context(String ssecurity_context) {
            this.security_context = ssecurity_context;
            return this;
        }

        public X3DSConnection setAgentId(String sAgentId) {
            this.agent_id = sAgentId;
            return this;
        }
        
        
        /**
         * Gets the ID Password for the 3DX msgbus Service.
         *
         * @return The URL.
         */
        public String getAgentPassword() {
            return agent_credentials;
        }

        /**
         * Sets the ID for Password the 3DX msgbus Service.
         *
         * @param hostname The agent_id to set.
         * @return This {@link X3DSConnection} instance for chaining.
         */
        public X3DSConnection setAgentPassword(String sAgentPassword) {
            this.agent_credentials = sAgentPassword;
            return this;
        }
        
        /**
         * Gets the 3DSpace URL for the 3DX msgbus Service.
         *
         * @return The URL.
         */
        public String getPassURL() {
            return x3DPass_url;
        }

        /**
         * Sets the 3DSpace URL for the 3DX msgbus Service.
         *
         * @param hostname The agent_id to set.
         * @return This {@link ProxyAddress} instance for chaining.
         */
        public X3DSConnection setPassURL(String sPassURL) {
            this.x3DPass_url = sPassURL;
            return this;
        }
        
        /**
         * Gets the 3DSpace URL for the 3DX msgbus Service.
         *
         * @return The URL.
         */
        public String getSpaceURL() {
            return x3DSspace_url;
        }

        /**
         * Sets the 3DSpace URL for the 3DX msgbus Service.
         *
         * @param hostname The agent_id to set.
         * @return This {@link ProxyAddress} instance for chaining.
         */
        public X3DSConnection setSpaceURL(String sSpaceURL) {
            this.x3DSspace_url = sSpaceURL;
            return this;
        }

		public String getClientID() {			
			return clientId;
		}
		
		public X3DSConnection setClientID(String sClientId) {
            this.clientId = sClientId;
            return this;
        }

		public String getTopicName() {
			return tenantid;
		}
        
		public X3DSConnection setTopicName(String stenantid) {
            this.tenantid = stenantid;
            return this;
        }
    }

	/**
     * Configuration for connecting to the Vertex PLM Integration Service.
     */
    public static class VertexConnection {
        /** URL to the PLM Integration Service. */
        private String vertexPLMIntegrationServiceURL = "";
        /** Proxy address for the connection. */
        private ProxyAddress proxyAddress = new ProxyAddress();
        /** Authorization key for the PLM Integration Service. */
        private String authorizationKey = "";
        /** Socket timeout in seconds for reading/writing data. */
        private int socketReadWriteTimeoutInSeconds = 60;

        /**
         * Validates the connection configuration.
         *
         * @return True if URL and authorization key are non-empty, false otherwise.
         */
        public boolean isValid() {
            return vertexPLMIntegrationServiceURL != null && !vertexPLMIntegrationServiceURL.isEmpty() && authorizationKey != null
                    && !authorizationKey.isEmpty();
        }

        /**
         * Gets the Vertex PLM Integration Service URL.
         *
         * @return The URL.
         */
        public String getVertexPlmIntegrationServiceUrl() {
            return vertexPLMIntegrationServiceURL;
        }

        /**
         * Sets the Vertex PLM Integration Service URL.
         *
         * @param vertexPlmIntegrationServiceUrl The URL to set.
         * @return This {@link VertexConnection} instance for chaining.
         */
        public VertexConnection setVertexPlmIntegrationServiceUrl(String vertexPlmIntegrationServiceUrl) {
            this.vertexPLMIntegrationServiceURL = vertexPlmIntegrationServiceUrl;
            return this;
        }

        /**
         * Gets the proxy address.
         *
         * @return The {@link ProxyAddress}.
         */
        public ProxyAddress getProxyAddress() {
            return proxyAddress;
        }

        /**
         * Sets the proxy address.
         *
         * @param proxyAddress The {@link ProxyAddress} to set.
         * @return This {@link VertexConnection} instance for chaining.
         */
        public VertexConnection setProxyAddress(ProxyAddress proxyAddress) {
            this.proxyAddress = proxyAddress;
            return this;
        }

        /**
         * Gets the authorization key.
         *
         * @return The authorization key.
         */
        public String getAuthorizationKey() {
            return authorizationKey;
        }

        /**
         * Sets the authorization key.
         *
         * @param authorizationKey The authorization key to set.
         * @return This {@link VertexConnection} instance for chaining.
         */
        public VertexConnection setAuthorizationKey(String authorizationKey) {
            this.authorizationKey = authorizationKey;
            return this;
        }

        /**
         * Gets the socket read/write timeout in seconds.
         *
         * @return The timeout value.
         */
        public int getSocketReadWriteTimeoutInSeconds() {
        	logger.debug("getSocketReadWriteTimeoutInSeconds ==================>"+socketReadWriteTimeoutInSeconds);
            return socketReadWriteTimeoutInSeconds;
        }

        /**
         * Sets the socket read/write timeout in seconds.
         *
         * @param socketReadWriteTimeoutInSeconds The timeout value to set.
         * @return This {@link VertexConnection} instance for chaining.
         */
        public VertexConnection setSocketReadWriteTimeoutInSeconds(int socketReadWriteTimeoutInSeconds) {
        	logger.debug("setSocketReadWriteTimeoutInSeconds ==================>"+socketReadWriteTimeoutInSeconds);
            this.socketReadWriteTimeoutInSeconds = socketReadWriteTimeoutInSeconds;
            return this;
        }

        /**
         * Ensures all parameters have default values if not initialized.
         */
        public void ensureDefaultValues() {
        }
    }

    /**
     * Represents proxy address configuration for Vertex connection..
     */
    public static class ProxyAddress {
        /** Hostname of the proxy server. */
        private String hostname;
        /** username of the proxy server. */
        private String username;
        /** Password of the proxy server. */
        private String password;
        /** Port number of the proxy server. */
        private int port;

        /**
         * Validates the proxy address configuration.
         *
         * @return True if the hostname and port is positive, false otherwise.
         */
        public boolean isValid() {
            return hostname != null && !hostname.isEmpty() && port > 0;
        }

        /**
         * Gets the proxy hostname.
         *
         * @return The hostname.
         */
        public String getHostname() {
            return hostname;
        }
        /**
         * Gets the proxy password.
         *
         * @return The password.
         */
        public String getPassword() {
            return password;
        }
        
        /**
         * Gets the proxy Username.
         *
         * @return The Username.
         */
        public String getUsername() {
            return username;
        }
        
        /**
         * Sets the proxy username.
         *
         * @param hostname The username to set.
         * @return This {@link ProxyAddress} instance for chaining.
         */
        public ProxyAddress setUsername(String username) {
            this.username = username;
            return this;
        }

        /**
         * Sets the proxy hostname.
         *
         * @param hostname The hostname to set.
         * @return This {@link ProxyAddress} instance for chaining.
         */
        public ProxyAddress setHostname(String hostname) {
            this.hostname = hostname;
            return this;
        }
        
        /**
         * Sets the proxy password.
         *
         * @param password The password to set.
         * @return This {@link ProxyAddress} instance for chaining.
         */
        public ProxyAddress setPassword(String password) {
            this.password = password;
            return this;
        }
        /**
         * Gets the proxy port.
         *
         * @return The port number.
         */
        public int getPort() {
            return port;
        }

        /**
         * Sets the proxy port.
         *
         * @param port The port number to set.
         * @return This {@link ProxyAddress} instance for chaining.
         */
        public ProxyAddress setPort(int port) {
            this.port = port;
            return this;
        }
    }

    /**
     * Configuration for client-side control settings.
     */
   
    public static class ClientControl {
        /** Location of the log file with substitution support. */
        private String logFileLocation = "";
        /** Log level (ERROR, WARN, INFO, DEBUG). */
        @JsonIgnore
        private String logLevel = Level.INFO.toString();
        /** Whether to log environment variables on startup. */
        private boolean logEnvironmentOnStartup = true;
        /** Whether to log configuration on startup. */
        private boolean logConfigurationOnStartup = true;
        /** Whether to log stack traces on exceptions. */
        private boolean logStackTrace = true;
        /** Whether to show a process result dialog. */
        private boolean showProcessResult = true;
        
        private String output_Dirpath ="";
   
         

        public String getOutput_Dirpath() {
			return output_Dirpath;
		}

		public void setOutput_Dirpath(String output_Dirpath) {
			this.output_Dirpath = output_Dirpath;
		}

		
		/**
         * Gets the log file location.
         *
         * @return The log file location.
         */
        public String getLogfileLocation() {
            return logFileLocation;
        }

        /**
         * Sets the log file location.
         *
         * @param logFileLocation The location to set.
         * @return This {@link ClientControl} instance for chaining.
         */
        public ClientControl setLogfileLocation(String logFileLocation) {
            this.logFileLocation = logFileLocation;
            return this;
        }
        
        
        public ClientControl Output_DirpathLocation(String ssetOutput_Dirpath) {
            this.output_Dirpath = ssetOutput_Dirpath;
            return this;
        }

        
        
        

        /**
         * Gets the log level.
         *
         * @return The {@link Level} value, defaulting to ALL if invalid.
         */
        public Level getLogLevel() {
            try {
                return Level.parse(logLevel.toUpperCase());
            } catch (Exception e) {
                logger.debug("Invalid log level: " + logLevel + ", exception: " + e.getMessage());
                return Level.ALL;
            }
        }

        /**
         * Sets the log level.
         *
         * @param logLevel The {@link Level} value to set.
         * @return This {@link ClientControl} instance for chaining.
         */
        public ClientControl setLogLevel(Level logLevel) {
            this.logLevel = logLevel.toString();
            return this;
        }

        /**
         * Gets whether to log stack traces.
         *
         * @return True if enabled, false otherwise.
         */
        public boolean getLogStackTrace() {
            return logStackTrace;
        }

        /**
         * Sets whether to log stack traces.
         *
         * @param logStackTrace True to enable, false to disable.
         * @return This {@link ClientControl} instance for chaining.
         */
        public ClientControl setLogStackTrace(boolean logStackTrace) {
            this.logStackTrace = logStackTrace;
            return this;
        }

        /**
         * Gets whether to log environment on startup.
         *
         * @return True if enabled, false otherwise.
         */
        public boolean getLogEnvironmentOnStartup() {
            return logEnvironmentOnStartup;
        }

        /**
         * Sets whether to log environment on startup.
         *
         * @param logEnvironmentOnStartup True to enable, false to disable.
         * @return This {@link ClientControl} instance for chaining.
         */
        public ClientControl setLogEnvironmentOnStartup(boolean logEnvironmentOnStartup) {
            this.logEnvironmentOnStartup = logEnvironmentOnStartup;
            return this;
        }

        /**
         * Gets whether to log configuration on startup.
         *
         * @return True if enabled, false otherwise.
         */
        public boolean getLogConfigurationOnStartup() {
            return logConfigurationOnStartup;
        }

        /**
         * Sets whether to log configuration on startup.
         *
         * @param logConfigurationOnStartup True to enable, false to disable.
         * @return This {@link ClientControl} instance for chaining.
         */
        public ClientControl setLogConfigurationOnStartup(boolean logConfigurationOnStartup) {
            this.logConfigurationOnStartup = logConfigurationOnStartup;
            return this;
        }

        /**
         * Gets whether to show the process result.
         *
         * @return True if enabled, false otherwise.
         */
        public boolean getShowProcessResult() {
            return showProcessResult;
        }

        /**
         * Sets whether to show the process result.
         *
         * @param showProcessResult True to enable, false to disable.
         * @return This {@link ClientControl} instance for chaining.
         */
        public ClientControl setShowProcessResult(boolean showProcessResult) {
            this.showProcessResult = showProcessResult;
            return this;
        }
    }

    
    /**
     * Adapter for serializing and deserializing {@link Pattern} objects in JSON.
     */
    class PatternAdapter implements JsonSerializer<Pattern>, JsonDeserializer<Pattern> {
        @Override
        public JsonElement serialize(Pattern src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.pattern());
        }

        @Override
        public Pattern deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            return Pattern.compile(json.getAsString());
        }
    }
    
    /**
     * Creates a Gson parser with a custom {@link PatternAdapter}.
     *
     * @return A configured {@link Gson} instance.
     */
    private static Gson GetGsonParser() {
        return new GsonBuilder().registerTypeAdapter(Pattern.class, 
                new VertexConfig().new PatternAdapter()).create();
    }

    /**
     * Creates a {@link VertexConfig} instance from a JSON reader.
     *
     * @param reader The {@link Reader} containing JSON data.
     * @return A new {@link VertexConfig} instance.
     * @throws IOException If the JSON data is invalid.
     */
    public static VertexConfig fromJson(Reader reader) throws IOException {
        return GetGsonParser().fromJson(reader, VertexConfig.class);
    }
    /**
     * Configuration for process control settings.
     */
    public static class ProcessControl {
        /** Whether to use a dry run service instead of sending data. */
        private boolean useDryRunService = false;
        /** Used to delay each service request to simulate latency. */
        private int serviceDelayMs = 0;
        /** Whether to allow job failures without stopping processing. */
        private boolean allowJobFailure = false;
        /** Number of retry attempts for failed jobs. */
        private int jobRetryAttempts = 1;
        /**
         * Controls whether a failure to download a file from storage should be treated
         * as missing geometry instead of a hard failure.
         */
        private boolean allowDownloadFailure= false;
        
        /**
         * Gets whether to use a dry run service.
         *
         * @return True if enabled, false otherwise.
         */
        public boolean getUseDryRunService() {
            return useDryRunService;
        }

        /**
         * Sets whether to use a dry run service.
         *
         * @param useDryRunService True to enable, false to disable.
         * @return This {@link ProcessControl} instance for chaining.
         */
        public ProcessControl setUseDryRunService(boolean useDryRunService) {
            this.useDryRunService = useDryRunService;
            return this;
        }

        /**
         * Returns the service delay in milliseconds.
         * <p>
         * This value represents how long the exporter should artificially delay each service request
         * to simulate network or processing latency. A value of {@code 0} means no delay.
         *
         * @return the delay in milliseconds
         */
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
         * @return This {@link ProcessControl} instance for chaining.
         */
        public ProcessControl setServiceDelayMs(int serviceDelayMs) {
            this.serviceDelayMs = serviceDelayMs;
            return this;
        }
        
        /**
         * Gets whether to allow job failures.
         *
         * @return True if enabled, false otherwise.
         */
        public boolean getAllowJobFailure() {
            return allowJobFailure;
        }

        /**
         * Sets whether to allow job failures.
         *
         * @param allowJobFailure True to enable, false to disable.
         * @return This {@link ProcessControl} instance for chaining.
         */
        public ProcessControl setAllowJobFailure(boolean allowJobFailure) {
            this.allowJobFailure = allowJobFailure;
            return this;
        }

        /**
         * Gets the number of job retry attempts.
         *
         * @return The number of attempts.
         */
        public int getJobRetryAttempts() {
            return jobRetryAttempts;
        }

        /**
         * Sets the number of job retry attempts.
         *
         * @param jobRetryAttempts The number of attempts to set.
         * @return This {@link ProcessControl} instance for chaining.
         */
        public ProcessControl setJobRetryAttempts(int jobRetryAttempts) {
            this.jobRetryAttempts = jobRetryAttempts;
            return this;
        }

        /**
         * Returns whether download failures are allowed and treated as missing geometry.
         *
         * @return {@code true} if download failures are allowed; {@code false} if they are treated as errors
         */
        public boolean getAllowDownloadFailure() {
            return allowDownloadFailure;
        }

        /**
         * Sets whether download failures should be allowed and treated as missing geometry.
         *
         * @param allowDownloadFailure {@code true} to allow download failures; {@code false} to treat as errors
         * @return this {@code ProcessControl} instance for method chaining
         */
        public ProcessControl setAllowDownloadFailure(boolean allowDownloadFailure) {
            this.allowDownloadFailure = allowDownloadFailure;
            return this;
        }
    }   
    /**
     * Gets the limits configuration.
     *
     * @return The {@link Limits} instance.
     */
    @SerializedName(value = "dryRunService")
    public DryRunServiceConfig getDryRunServiceConfig() {
        return dryRunServiceConfig;
    }
    
    
    /**
     * Configuration for generating structure in Vertex.
     */
    public static class StructureGeneration {
    	
    	
        /** Scene creation behavior. */
        private CreateSceneFor createSceneFor = CreateSceneFor.Top;
        /** Vertex workspace URN for connection. */
        private String vertexWorkspaceURN = "";
        /** Whether to create placeholders for Products with missing geometry. */
        private boolean createEmptyProductPlaceholder = true;
        /** Whether to create placeholders for remote objects. */
        private boolean createRemoteObjectPlaceholder = true;
        /** Format for supplied Product ID. */
        private String suppliedIdProductFormat = "";
        /** Format for supplied Product revision ID. */
        private String suppliedIdProductRevisionFormat = "";
        /** Format for Product display name. */
        private String productDisplayNameFormat = "";
        /** Format for Product revision display name. */
        private String productRevisionDisplayNameFormat = "";
        /** List of property keys for metadata. */
        private List<String> propertyKeys = new ArrayList<>();
        /** Relations with file extensions for translation. */
        private LinkedHashMap<String, List<String>> relationsWithExtensions = new LinkedHashMap<>();
        /** Enables the use of the iteration id to push changed item revisions. */
        protected boolean useRevisionIteration= false; 
        /** Whether to retrieve LatestReleased objects. */
        private boolean forceLatestReleased = true;
        /**specify the nativeFormate for Derived Output */
        private String nativeFormat ;
        /**Specify the rule Convertor */
        private String ruleConvertor ="";
        /**Specify the ruleSourceType  */
        private String ruleSourceType ="";
    
        

		/**
         * Gets the scene creation behavior.
         *
         * @return The {@link CreateSceneFor} value, defaulting to Top if null.
         */
        public CreateSceneFor getCreateSceneFor() {
            return createSceneFor != null ? createSceneFor : CreateSceneFor.Top;
        }

        /**
         * Sets the scene creation behavior.
         *
         * @param createSceneFor The {@link CreateSceneFor} value to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setCreateSceneFor(CreateSceneFor createSceneFor) {
            this.createSceneFor = createSceneFor;
            return this;
        }

        /**
         * Gets the Vertex workspace URN.
         *
         * @return The workspace URN.
         */
        public String getVertexWorkspaceURN() {
            return vertexWorkspaceURN;
        }

        /**
         * Sets the Vertex workspace URN.
         *
         * @param vertexWorkspaceURN The workspace URN to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setVertexWorkspaceURN(String vertexWorkspaceURN) {
            this.vertexWorkspaceURN = vertexWorkspaceURN;
            return this;
        }

        /**
         * Gets whether to create empty Product placeholders.
         *
         * @return True if enabled, false otherwise.
         */
        public boolean getCreateEmptyProductPlaceholder() {
            return createEmptyProductPlaceholder;
        }

        /**
         * Sets whether to create empty Product placeholders.
         *
         * @param createEmptyProductPlaceholder True to enable, false to disable.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setCreateEmptyProductPlaceholder(boolean createEmptyProductPlaceholder) {
            this.createEmptyProductPlaceholder = createEmptyProductPlaceholder;
            return this;
        }

        /**
         * Gets whether to create remote object placeholders.
         *
         * @return True if enabled, false otherwise.
         */
        public boolean getCreateRemoteObjectPlaceholder() {
            return createRemoteObjectPlaceholder;
        }

        /**
         * Sets whether to create remote object placeholders.
         *
         * @param createRemoteObjectPlaceholder True to enable, false to disable.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setCreateRemoteObjectPlaceholder(boolean createRemoteObjectPlaceholder) {
            this.createRemoteObjectPlaceholder = createRemoteObjectPlaceholder;
            return this;
        }

        /**
         * Gets the supplied Product ID format.
         *
         * @return The format string.
         */
        public String getSuppliedIdProductFormat() {
            return suppliedIdProductFormat;
        }

        /**
         * Sets the supplied Product ID format.
         *
         * @param suppliedIdProductFormat The format string to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setSuppliedIdProductFormat(String suppliedIdProductFormat) {
            this.suppliedIdProductFormat = suppliedIdProductFormat;
            return this;
        }

        /**
         * Gets the supplied Product revision ID format.
         *
         * @return The format string.
         */
        public String getSuppliedIdProductRevisionFormat() {
            return suppliedIdProductRevisionFormat;
        }

        /**
         * Sets the supplied Product revision ID format.
         *
         * @param suppliedIdProductRevisionFormat The format string to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setSuppliedIdProductRevisionFormat(String suppliedIdProductRevisionFormat) {
            this.suppliedIdProductRevisionFormat = suppliedIdProductRevisionFormat;
            return this;
        }

        /**
         * Gets the Product display name format.
         *
         * @return The format string.
         */
        public String getProductDisplayNameFormat() {
            return productDisplayNameFormat;
        }

        /**
         * Sets the Product display name format.
         *
         * @param ProductDisplayNameFormat The format string to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setProductDisplayNameFormat(String productDisplayNameFormat) {
            this.productDisplayNameFormat = productDisplayNameFormat;
            return this;
        }

        /**
         * Gets the Product revision display name format.
         *
         * @return The format string.
         */
        public String getProductRevisionDisplayNameFormat() {
            return productRevisionDisplayNameFormat;
        }

        /**
         * Sets the Product revision display name format.
         *
         * @param ProductRevisionDisplayNameFormat The format string to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setProductRevisionDisplayNameFormat(String ProductRevisionDisplayNameFormat) {
            this.productRevisionDisplayNameFormat = ProductRevisionDisplayNameFormat;
            return this;
        }

        /**
         * Gets the list of property keys.
         *
         * @return The list of property keys, or an empty list if null.
         */
        public List<String> getPropertyKeys() {
            return propertyKeys != null ? propertyKeys : new ArrayList<String>();
        }

        /**
         * Sets the property keys from a set.
         *
         * @param propertyKeys The set of property keys to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setPropertyKeys(Set<String> propertyKeys) {
            this.propertyKeys = propertyKeys.stream().collect(Collectors.toList());
            return this;
        }

        /**
         * Gets all property keys, including those from format strings.
         *
         * @return An array of unique property keys.
         */
        public String[] getAllPropertyKeys() {
            var propertyKeySet = new HashSet<String>();
            var collectTokens = new StringUtils.ITokenValue<String>() {
                @Override
                public String getTokenValue(String object, String token) {
                    propertyKeySet.add(token);
                    return object;
                }
            };

            propertyKeySet.addAll(getPropertyKeys());
            StringUtils.ReplaceTokens(null, TokenProcessor.BOMLINE_REPLACE_PATTERN, suppliedIdProductFormat, collectTokens);
            StringUtils.ReplaceTokens(null, TokenProcessor.BOMLINE_REPLACE_PATTERN, suppliedIdProductRevisionFormat, collectTokens);
            StringUtils.ReplaceTokens(null, TokenProcessor.BOMLINE_REPLACE_PATTERN, productDisplayNameFormat, collectTokens);
            StringUtils.ReplaceTokens(null, TokenProcessor.BOMLINE_REPLACE_PATTERN, productRevisionDisplayNameFormat, collectTokens);

            return propertyKeySet.toArray(new String[0]);
        }

        /**
         * Gets the relations with extensions for translation.
         *
         * @return The map of relations to extensions, or an empty map if null.
         */
        public LinkedHashMap<String, List<String>> getRelationsWithExtensions() {
            return relationsWithExtensions != null ? relationsWithExtensions : new LinkedHashMap<>();
        }

        /**
         * Sets the relations with extensions for translation.
         *
         * @param relationsWithExtensions The map to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setRelationsWithExtensions(LinkedHashMap<String, List<String>> relationsWithExtensions) {
            this.relationsWithExtensions = relationsWithExtensions;
            return this;
        }
        
        /**
         * Returns whether structure generation uses the iteration ID to track changed item revisions.
         *
         * @return {@code true} if the iteration ID is used to distinguish revisions; {@code false} otherwise.
         */
        public boolean getUseRevisionIteration() {
            return useRevisionIteration;
        }
        
        /**
         * Sets whether structure generation should use the iteration ID to differentiate revisions of changed items.
         *
         * @param useRevisionIteration {@code true} to use the iteration ID for tracking revisions; {@code false} to ignore iteration.
         * @return the updated {@link StructureGeneration} instance for chaining.
         */
        public StructureGeneration setUseRevisionIteration(boolean useRevisionIteration) {
            this.useRevisionIteration = useRevisionIteration;
            return this;
        }

        /**
         * Gets the Force Latest Released
         * 
		 * @return the forceLatestReleased
		 */
		public boolean getForceLatestReleased() {
			return forceLatestReleased;
		}
		
        /**
         * Gets the RuleConvertor
         * 
		 * @return the RuleConvertor
		 */
		public String getRuleConvertor() {
			return ruleConvertor;
		}
		
		
		/**
         * Gets the ruleSourceType
         * 
		 * @return the ruleSourceType
		 */
		public String getRuleSourceType() {
			return ruleSourceType;
		}
		
		
		 /**
         * Gets the NativeFormat
         * 
		 * @return the NativeFormat
		 */
		public String getNativeFormat() {
			return nativeFormat;
		}
		
		

	
		
		 /**
         * Sets the Force Latest Released.
         *
         * @param forceLatestReleased The {@link ForceLatestReleased} value to set.
         * @return This {@link StructureGeneration} instance for chaining.
         */
		public StructureGeneration setForceLatestReleased(boolean forceLatestReleased) {
			this.forceLatestReleased = forceLatestReleased;
			return this;
		}
		
		 /**
         * Sets the nativeFormat.
         *
         * @param nativeFormat The {@link nativeFormat} value to set.
         * @return This {@link StructureGeneration} instance for chaining
         **/
		public StructureGeneration setRuleConvertor(String  ruleConvertor) {
			this.ruleConvertor = ruleConvertor;
			return this;
		}
		 /**
         * Sets the nativeFormat.
         *
         * @param nativeFormat The {@link nativeFormat} value to set.
         * @return This {@link StructureGeneration} instance for chaining
         **/
		public StructureGeneration setRuleSourceType(String  ruleSourceType) {
			this.ruleSourceType = ruleSourceType;
			return this;
		}
		
		
		
		public StructureGeneration setNativeFormat(String  nativeFormat) {
			this.nativeFormat = nativeFormat;
			return this;
		}
		
		
		
		
    }
    /**
     * Configuration for operational limits.
     */
    public static class Limits {
        /** Maximum number of concurrent uploads. */
        private int maxConcurrentUploads = 10;
        /** Maximum number of concurrent downloads. */
        private int maxConcurrentDownloads = 4;
        /** Maximum job timeout in seconds. */
        private int maxJobTimeoutInSeconds = 600;

        /**
         * Gets the maximum number of concurrent uploads.
         *
         * @return The maximum uploads.
         */
        public int getMaxConcurrentUploads() {
            return maxConcurrentUploads;
        }

        /**
         * Sets the maximum number of concurrent uploads.
         *
         * @param maxConcurrentUploads The maximum uploads to set.
         * @return This {@link Limits} instance for chaining.
         */
        public Limits setMaxConcurrentUploads(int maxConcurrentUploads) {
            this.maxConcurrentUploads = maxConcurrentUploads;
            return this;
        }
        
        

        /**
         * Gets the maximum number of concurrent downloads.
         *
         * @return The maximum downloads.
         */
        public int getMaxConcurrentDownloads() {
            return maxConcurrentDownloads;
        }

        /**
         * Sets the maximum number of concurrent downloads.
         *
         * @param maxConcurrentDownloads The maximum downloads to set.
         * @return This {@link Limits} instance for chaining.
         */
        public Limits setMaxConcurrentDownloads(int maxConcurrentDownloads) {
            this.maxConcurrentDownloads = maxConcurrentDownloads;
            return this;
        }
        
        

        /**
         * Gets the maximum job timeout in seconds.
         *
         * @return The timeout value.
         */
        public int getMaxJobTimeoutInSeconds() {
            return maxJobTimeoutInSeconds;
        }

        /**
         * Sets the maximum job timeout in seconds.
         *
         * @param maxJobTimeoutInSeconds The timeout value to set.
         * @return This {@link Limits} instance for chaining.
         */
        public Limits setMaxJobTimeoutInSeconds(int maxJobTimeoutInSeconds) {
            this.maxJobTimeoutInSeconds = maxJobTimeoutInSeconds;
            return this;
        }
    }
    /** Configuration for operational limits. */
    private Limits limits = new Limits();
    public Limits getLimits() {
        return limits;
    }
}
