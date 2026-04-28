package ext.vertexvis.bomexport.Rest;

import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.RollingFileAppender;
import org.apache.logging.log4j.core.appender.rolling.DefaultRolloverStrategy;
import org.apache.logging.log4j.core.appender.rolling.SizeBasedTriggeringPolicy;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.json.simple.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vertexvis.plm.ApiException;

import ext.vertexvis.bomexport.Services.ExportToVertex;
import ext.vertexvis.bomexport.Services.Services;
import ext.vertexvis.bomexport.action.VertexConfig;
import ext.vertexvis.bomexport.x3ds.utils.Helpers;
import ext.vertexvis.common.util.CountingAppender;
import ext.vertexvis.common.util.TokenProcessor;
import ext.vertexvis.ebom.BomStructure;
import ext.vertexvis.ebom.Item;
import ext.vertexvis.ebom.VPMReference;



@RestController
@RequestMapping("/vertexvis/v1")
public class RestClassController {
	
	
	/**
	 * Logger instance for this class, used to log processing details and errors.
	 */
	private static final Logger logger = LogManager.getLogger(RestClassController.class.getName());
    //private static final Logger logger = LogManager.getLogger(RestClassController.class);

	/**
	 * Log message pattern for detailed logging (includes timestamp, level, thread,
	 * class, and message).
	 */
	private static final String LOG_PATTERN = "%d{yy-MM-dd HH:mm:ss}{UTC} %p %c{1} - %m%n";

	private TokenProcessor tokenProcessor = Helpers.getTokenProcessor(logger);

	@Autowired
	private Services services;

	@GetMapping("/hello")
	public String hello() {
		return "Hello, World!";
	}


	@GetMapping("/exportdata")
	public ResponseEntity<JSONObject> getData(@RequestParam(name = "id", required = true) String id) throws Exception {

		JSONObject  jSummay = new JSONObject();
		
		String sID = id.trim();
		String sTitle = "Test";

		// DE66315400007CF0685E17770000FDCA -- single
		// 62392EC63A1B30006852A4CB00003C63 -- Multiple
		// DE66315400007CF0685E97A00007A7B2 -- single
		// DE66315400007CF0685E1C3000053410 -- bicycle assembly

		// sID = "62392EC63A1B30006852A4CB00003C63";
		sTitle = "Testing";
		VPMReference item = new VPMReference();
		item.setId(sID);
		item.setName(sTitle);
		item.setRevision("A");
		item.setTitle(sTitle);
		item.setType("VPMReference");
		
		Path logPath = null; 
		try {
			var summaryLines = doOperation(item, logPath);			
			jSummay.put("Summary Lines", summaryLines);
			return ResponseEntity.ok(jSummay);
		} catch (Exception e) {
			var errMsg = "Error during Processing : " + e.getMessage() ;
			 errMsg = logPath != null ? "Error during Processing : " +  errMsg + "\nLog file: " + logPath : errMsg;
			jSummay.put("Summary Lines", errMsg);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(jSummay);
		}
	}

//	public static void main(String[] args) throws Exception {
		// DE66315400007CF0685E17770000FDCA -- single
		// 62392EC63A1B30006852A4CB00003C63 -- Multiple
		// DE66315400007CF0685E97A00007A7B2 -- single
		// 956F1ECC0000321C682EE4E40000FC77 -- Bolt&Nut Assembly
		// DE66315400007CF0685E1C3000053410 -- bicycle assembly
		// DE66315400003DF868665BCB0000FC54 --Newly Added
		// DE66315400001A5C686D214E0001CC26 -- Multiple new Tenate
		//E144063400002EF4687697D10008AD37 -- Big Assembly
		//E144063400002EF46876978C00079BA1  -- Issue One
		//DE66315400007EEC687E10F40000FFCA  -- Revise
		//String sID = "DE66315400001A5C686D214E0001CC26";
//		String sID = "62392EC63A1B30006852A4CB00003C63";
//		String sTitle = "Testing";
//		VPMReference item = new VPMReference();
//		item.setId(sID);
//		item.setName(sTitle);
//		item.setRevision("A");
//		item.setTitle(sTitle);
//		item.setType("VPMReference");
//
//		Path logPath = null; 
//		
//		RestClassController rest = new RestClassController();
//		var summaryLines = rest.doOperation(item, logPath);
//	}

	public String doOperation(Item item,Path logFilePath) throws Exception {
		logger.info("Entering doOperation with item: {},", item);

		/** Vertex configuration loaded from JSON. */
		VertexConfig config = loadConfig();
		Path vertexTempDir = Helpers.getVertexTempDir(config);

		// Our log counter.
		CountingAppender logCounter = CountingAppender.createAppender("ConsoleAppender", null, null);
		logCounter.start();
		logger.info("config------------->" + config);

		//logFilePath = configureLogContext(item, config); // sets ThreadContext variable

		logger.info("User initiated 'Send to Vertex' action.");
		
		logFilePath = configureLogging(item, config, logCounter);
		logger.info("logFilePath ::", logFilePath);

		Services ser = new Services();
		BomStructure bom = ser.getAllChildsByUsingID(item.getId(), config);

		var summaryLines = "";
		if(bom.getRoot() != null) {
			summaryLines = processVertexExport(bom.getRoot().getData(), config, vertexTempDir, bom, logCounter);
			summaryLines+="\n\n"+"Total 3DX Api Calls :"+config.getTotalAPicount()*2;
			
			summaryLines += "\n"+"Log file: " + logFilePath.toAbsolutePath().toString();

			logger.info("summaryLines :: {}", summaryLines);
		} else {
			logger.error ("summaryLines :: {}", item.getId()+ "Not Found");
		}
		

		return summaryLines;
	}

	public static VertexConfig loadConfig() throws IOException, URISyntaxException {

		// Get the install directory.
		Path path = Paths.get(
				Objects.requireNonNull(Thread.currentThread().getContextClassLoader().getResource("vertex_config.json"))
						.toURI());
		logger.info("Path :::" + path);
		// Config file relative to the home directory.
		var configPath = Path.of("ext", "vertexvis", "bomexport", "properties", "vertex_config.json");
		logger.info("configPath :::" + configPath);
		// Try to load the file for this path.
		try (var reader = new FileReader(path.toFile())) {

			return VertexConfig.fromJson(reader);
		} catch (IOException e) {
			throw new IOException("Failed to load config file: " + e.getMessage());
		}
	}



	public Path configureLogContext(Item item, VertexConfig config) throws Exception {
	    try {
	        // Determine base log directory
	        Path baseLogDir = Paths.get(System.getProperty("user.home"));
	        String catalinaBase = System.getProperty("catalina.base");
	        if (catalinaBase != null) {
	            baseLogDir = Paths.get(catalinaBase, "logs");
	        }

	        // Format log filename from config
	        String logfileFormat = config.getClientControl().getLogfileLocation();  // e.g., SendToVertex_${title}_$format_datetime(HH-mm-ss)
	        String formattedName = tokenProcessor.getFormatedString(logfileFormat, item);

	        // Set it to ThreadContext for log4j2 Routing Appender to pick up
	        ThreadContext.put("logFileName", formattedName);

	        // Construct the full path
	        Path logFilePath = baseLogDir.resolve(formattedName).toAbsolutePath().normalize();
	        logger.info("Logging will be routed to file: {}", logFilePath);

	        return logFilePath;

	    } catch (Exception e) {
	        logger.error("Failed to configure logging context for item '{}': {}", item.getTitle(), e.getMessage(), e);
	        throw new Exception("Failed to configure logging context. Exception: " + e.getMessage());
	    }
	}


		/**
		 * Configures dynamic logging for the Vertex export process by setting up a
		 * rolling file appender. The log file path is derived from the VertexConfig's
		 * clientControl.logFileLocation.
		 *
		 * @param partNumber The number of the {@link WTPart} being processed, used in
		 *                   the log filename.
		 * @param logCounter
		 * @return The full path to the configured log file.
		 * @throws WTException
		 */
	private Path configureLogging(Item item, VertexConfig config, CountingAppender logCounter) throws Exception {
		logger.info("User initiated 'Send to Vertex' action.");
	    try {
	        // Determine base log directory
	        var baseLogDir = Paths.get(System.getProperty("user.home"));
	        var catalinaBase = System.getProperty("catalina.base");
	        if (catalinaBase != null) {
	            baseLogDir = Paths.get(catalinaBase, "logs");
	        }

	        // Format log filename from config
	        var logfileFormat = config.getClientControl().getLogfileLocation();
	        logger.info("logfileFormat: {}", logfileFormat);
	        var formatedName = tokenProcessor.getFormatedString(logfileFormat, item);
	        logger.info("formatedName: {}", formatedName);

	        var logFilePath = baseLogDir.resolve(formatedName).toAbsolutePath().normalize();
	        logger.info("Logfile path: {}", logFilePath);

	        // Set up dynamic logging to file
	        LoggerContext context = (LoggerContext) LogManager.getContext(false);
	        Configuration loggerContextConfig = context.getConfiguration();

	        // Define base package logger (will include Services, ExportToVertex, etc.)
	        String baseLoggerName = "ext.vertexvis";
	        LoggerConfig loggerConfig = loggerContextConfig.getLoggerConfig(baseLoggerName);

	        // Ensure we are targeting the correct logger
	        if (!loggerConfig.getName().equals(baseLoggerName)) {
	            // Create a new LoggerConfig for ext.vertexvis
	            loggerConfig = new LoggerConfig(baseLoggerName, org.apache.logging.log4j.Level.DEBUG, true);
	            loggerContextConfig.addLogger(baseLoggerName, loggerConfig);
	        }

	        // Remove old appenders if any
	        for (var appender : loggerConfig.getAppenders().values()) {
	            loggerConfig.removeAppender(appender.getName());
	            appender.stop();
	        }

	        // Build new rolling file appender
	        RollingFileAppender appender = RollingFileAppender.newBuilder()
	            .setName("SendToVertexDynamic")
	            .withFileName(logFilePath.toString())
	            .withFilePattern(logFilePath + ".%d{yyyy-MM-dd}_%i")
	            .withPolicy(SizeBasedTriggeringPolicy.createPolicy("10MB"))
	            .withStrategy(DefaultRolloverStrategy.newBuilder().withMax("10").build())
	            .setLayout(PatternLayout.newBuilder().withPattern(LOG_PATTERN).build())
	            .setConfiguration(loggerContextConfig)
	            .build();

	        appender.start();
	        loggerConfig.addAppender(appender, null, null);

	        // Add the log counter if provided
	        if (logCounter != null) {
	            loggerConfig.addAppender(logCounter, null, null);
	        }

	        // Apply updates
	        context.updateLoggers();

	        logger.info("Logging successfully configured to: {}", logFilePath);
	        return logFilePath;

	    } catch (Exception e) {
	    	logger.error("Logging configuration failed for item '{}': {}", item.getTitle(), e.getMessage(), e);
	        throw new Exception("Logging configuration failed. Exception: " + e.getMessage());
	    }
	}


	/**
	 * Processes the export of a {@link WTPart} to Vertex using
	 * {@link ExportToVertexFP}. Handles the export operation and catches any
	 * exceptions, updating the form result accordingly.
	 *
	 * @param part       The {@link WTPart} to export to Vertex.
	 * @param config     The loaded {@link VertexConfig} used for export behavior.
	 * @param logCounter
	 * @return A list of summary lines from the export process, or null if an error
	 *         occurs.
	 * @throws Exception
	 * @throws ApiException            If the Vertex API encounters an error during
	 *                                 export.
	 * @throws WTException             Any Windchill exceptions thrown we pass up to
	 *                                 the caller.
	 * @throws IOException             In case of a stream issue like creating
	 *                                 files.
	 * @throws WTPropertyVetoException
	 */
	private String processVertexExport(Item item, VertexConfig config, Path sx3dsTempDir, BomStructure bom,
			CountingAppender logCounter) throws Exception {
		logger.info("Initiating Vertex export process for part: {}", item.getTitle());
		logger.info("Final WTPart: " + item.getName() + " | Revision : " + item.getRevision());

		try {
			var exportToVertex = new ExportToVertex(bom.getRoot().getData(), config, sx3dsTempDir, bom);
			
			logger.info("bom.getRoot().getData() ::::"+bom.getRoot().getData().getType());

			var processStats = exportToVertex.procesBomStructure(bom.getRoot());

			// Get some stats from the logger we hooked up.
			var warningAndErrors = logCounter.getErrorCount() + logCounter.getErrorCount();
			var exceptionCount = logCounter.getExceptionCount();

			var formatedMessage = processStats.getFormatedMessage(warningAndErrors, exceptionCount);
			return formatedMessage;
		} finally {
			try {
				// Helpers.deleteDirectory(sx3dsTempDir);
			} catch (Exception e) {
				// Let this be dumped to std out for now...
				e.printStackTrace();
			}
		}
	}
}
