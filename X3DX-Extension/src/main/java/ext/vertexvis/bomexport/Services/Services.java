package ext.vertexvis.bomexport.Services;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.simple.parser.JSONParser;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import ext.vertexvis.bomexport.action.VertexConfig;
import ext.vertexvis.bomexport.properties.Properties;
import ext.vertexvis.derivedout.DerivedOutputRuleResponse;
import ext.vertexvis.derivedout.DerivedOutputsResponse;
import ext.vertexvis.download.DownloadTicketResponse;
import ext.vertexvis.ebom.BomStructure;
import ext.vertexvis.ebom.InstancePosition;
import ext.vertexvis.ebom.InstancePosition.Position;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;

@Component
public class Services {

	/* ------------------------------------------------------------------ */
	/* Shared configuration */
	/* ------------------------------------------------------------------ */

	private static final Logger LOGGER = LogManager.getLogger(Services.class.getName());

	private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30))
			.followRedirects(HttpClient.Redirect.NORMAL).build();

	private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule())
			.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

	private static final String HDR_METHOD = "METHOD";
	private static final String HDR_CSRF_TOKEN = "ENO_CSRF_TOKEN";
	private static final String HDR_SECURITY_CTX = "SecurityContext";
	
	public Services() {
		
	}

	/* ------------------------------------------------------------------ */
	/* Public API */
	/* ------------------------------------------------------------------ */

	/**
	 * Fetches CSRF token and cookie required by all 3DEXPERIENCE calls.
	 *
	 * @return String[0] – token, String[1] – cookie header value
	 */
	

	
	
	public static String[] getCSRFToken(VertexConfig config) throws IOException {
		config.incgetTotalAPicount();
		LOGGER.info("Api Count ::::"+config.getTotalAPicount());
		String url = config.getX3DSConnection().getSpaceURL() + Properties.csrfEndPoint;
		//LOGGER.debug("Space URL", config.getX3DSConnection().getSpaceURL());
		LOGGER.debug("GET CSRF: {}", url);

		
		HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
		con.setRequestMethod("GET");
		con.setRequestProperty(HttpHeaders.AUTHORIZATION, buildBasicAuth(config));
		con.setRequestProperty(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON);

		int status = con.getResponseCode();
		String body = readBody(con, status != HttpURLConnection.HTTP_OK);
		String token = new JSONObject(body).getJSONObject("csrf").optString("value");
		String cookie = con.getHeaderFields().getOrDefault("set-cookie", List.of()).stream()
				.filter(c -> c.contains("JSESSIONID") || c.contains("SERVERID")).collect(Collectors.joining("; "));

		LOGGER.info("CSRF token + cookie retrieved");
		return new String[] { token, cookie };
	}


	/**
	 * Calls the expand service and returns a fully built BomStructure tree.
	 */
	public BomStructure getAllChildsByUsingID(String id, VertexConfig cfg)
			throws Exception {
		JSONObject body = getInputBodyForgetAllChildsByUsingIDPostMethod();
		String path = String.format(Properties.expandProducts_url, id);

		HttpResponse<String> rsp = callRestAPI(cfg, path, postHeaders(cfg), body.toString());
		if (rsp.statusCode() != 200) {
			LOGGER.error("expandProducts failed – HTTP {}", rsp.statusCode());
			return null;
		}
		LOGGER.debug("rsp.body():::"+rsp.body());
		BomStructure bom = MAPPER.readValue(rsp.body(), BomStructure.class);
		bom.buildTree();
		return bom;
	}

	/**
	 * Returns derived output metadata for the given 3DShape ID.
	 */
	public DerivedOutputsResponse getDerivedoutputData(String id, VertexConfig cfg)
			throws IOException, InterruptedException {
		String path = String.format(Properties.endpointforDerivedOutput, id);
		LOGGER.info("getDerivedoutputData  path :::"+path);

		JSONObject body = getInputBodyForGettingDerivedOutput(id);
		LOGGER.info("getDerivedoutputData  body :::"+body);
		
		HttpResponse<String> rsp = callRestAPI(cfg, path, postHeaders(cfg), body.toString());
		LOGGER.info("Response Code :::"+rsp);
		LOGGER.info("Response From Derived output ::: "+rsp.statusCode() +":::::"+rsp.body());

		if (rsp.statusCode() != 200) {
			LOGGER.error("DerivedOutputs failed – HTTP {}", rsp.statusCode());
			return null;
		}
		ObjectMapper mapper = new ObjectMapper();
		DerivedOutputsResponse response = mapper.readValue(rsp.body(), DerivedOutputsResponse.class);
		 LOGGER.info("DerivedOutputRuleResponse response ::: :::::"+response);
		 
		//return MAPPER.readValue(rsp.body(), DerivedOutputsResponse.class);
		 return response;
	}

	/**
	 * Downloads the derived‑output binary to {@code filePath}.
	 */
	public void writeContentStream(String doId, String shapeId, Path filePath, VertexConfig cfg)
			throws IOException, InterruptedException {

		String path = String.format(Properties.endpointforDerivedOutputDownload, doId, shapeId);

		HttpResponse<String> ticketRsp = callRestAPI(cfg, path, postHeaders(cfg),
				getInputBodyForGettingDerivedOutputDownload().toString());

		if (ticketRsp.statusCode() != 200) {
			throw new IOException("Ticket request failed – HTTP " + ticketRsp.statusCode());
		}

		DownloadTicketResponse dto = MAPPER.readValue(ticketRsp.body(), DownloadTicketResponse.class);
		catPartDownloader(dto.getData().getDataelements().getTicketURL(), dto.getData().getDataelements().getTicket(),
				filePath, cfg);
	}

	/**
	 * Performs the actual binary download via FCS.
	 */
	public void catPartDownloader(String downloadUrl, String ticket, Path targetFile, VertexConfig cfg)
			throws IOException, InterruptedException {

		String[] auth = getCSRFToken(cfg);
		String form = buildFormBody(ticket);

		HttpRequest req = HttpRequest.newBuilder().uri(URI.create(downloadUrl)).timeout(Duration.ofMinutes(2))
				.header(HDR_SECURITY_CTX, cfg.getX3DSConnection().getSecurity_context().trim())
				.header(HDR_CSRF_TOKEN, auth[0]).header("Cookie", auth[1])
				.header("Content-Type", "application/x-www-form-urlencoded").header("Accept", "*/*")
				.POST(HttpRequest.BodyPublishers.ofString(form)).build();

		HttpResponse<InputStream> rsp = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofInputStream());
		if (rsp.statusCode() != 200)
			throw new IOException("FCS returned HTTP " + rsp.statusCode());

		try (InputStream in = rsp.body();
				OutputStream out = Files.newOutputStream(targetFile, StandardOpenOption.CREATE,
						StandardOpenOption.TRUNCATE_EXISTING)) {
			in.transferTo(out);
		}
		LOGGER.info("Downloaded binary to {}", targetFile.toAbsolutePath());
	}

	/* ------------------------------------------------------------------ */
	/* Helper functions */
	/* ------------------------------------------------------------------ */

	public static JSONObject getInputBodyForgetAllChildsByUsingIDPostMethod() {
		return new JSONObject().put("expandDepth", 1000).put("withPath", true)
				.put("type_filter_bo", new JSONArray().put("VPMReference").put("VPMRepReference"))
				.put("type_filter_rel", new JSONArray().put("VPMInstance").put("VPMRepInstance"));
	}

	private static JSONObject getInputBodyForGettingDerivedOutput(String id) {
		JSONObject ref = new JSONObject().put("source", "3DSpace").put("type", "3DShape").put("id", id)
				.put("relativePath", "resources/v1/modeler/ds3sh/ds3sh:3DShape/" + id);
		return new JSONObject().put("referencedObject", new JSONArray().put(ref));
	}

	private static JSONObject getInputBodyForGettingDerivedOutputDownload() {
		return new JSONObject().put("dummy", ":");
	}

	private static String buildFormBody(String ticket) {
		return "__fcs__jobTicket=" + URLEncoder.encode(ticket, StandardCharsets.UTF_8) + "&__fcs__attachment=true";
	}

	private static String buildBasicAuth(VertexConfig cfg) {
		String creds = cfg.getX3DSConnection().getAgentId() + ':' + cfg.getX3DSConnection().getAgentPassword();
		return "Basic " + Base64.getEncoder().encodeToString(creds.getBytes(StandardCharsets.UTF_8));
	}

	private static Map<String, String> postHeaders(VertexConfig cfg) throws IOException {
		Map<String, String> h = new HashMap<>();
		h.put(HDR_METHOD, "POST");
		h.put("Content-Type", "application/json");
		h.put(HDR_SECURITY_CTX, cfg.getX3DSConnection().getSecurity_context().trim());
		h.put("Accept", "*/*");
		return h;
	}

	private HttpResponse<String> callRestAPI(VertexConfig cfg, String servicePath, Map<String, String> hdrs,
			String body) throws IOException, InterruptedException {
		String[] auth = getCSRFToken(cfg);
		 hdrs.put(HDR_CSRF_TOKEN, auth[0]);
		 hdrs.put("Cookie", auth[1]);
		String base = cfg.getX3DSConnection().getSpaceURL();
		String url = (base.endsWith("/") ? base : base + '/') + servicePath;

		HttpRequest.Builder b = HttpRequest.newBuilder().uri(URI.create(url.trim())).timeout(Duration.ofMinutes(2));
		String method = hdrs.getOrDefault(HDR_METHOD, "GET");
		hdrs.forEach((k, v) -> {
			if (!HDR_METHOD.equalsIgnoreCase(k))
				b.header(k, v);
		});

		HttpRequest.BodyPublisher pub = ("POST".equalsIgnoreCase(method) && body != null && !body.isBlank())
				? HttpRequest.BodyPublishers.ofString(body)
				: HttpRequest.BodyPublishers.noBody();

		LOGGER.debug("{} {}", method, url);
		return HTTP_CLIENT.send(b.method(method, pub).build(), HttpResponse.BodyHandlers.ofString());
	}

	private static String readBody(HttpURLConnection con, boolean errorStream) throws IOException {
		try (InputStream is = errorStream ? con.getErrorStream() : con.getInputStream();
				BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
			return br.lines().collect(Collectors.joining("\n"));
		}
	}

	/*
	 * ------------------------------ Legacy helper kept for compatibility
	 * ------------------------------
	 */
	protected static JSONObject getJsonFromResponse(HttpURLConnection conn, boolean isError) throws Exception {
		try (InputStream is = isError ? conn.getErrorStream() : conn.getInputStream();
				BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
			String text = br.lines().collect(Collectors.joining("\n"));
			JSONParser parser = new JSONParser();
			return (JSONObject) parser.parse(text);
		} catch (Exception e) {
			LOGGER.error("JSON parse error", e);
			throw e;
		}
	}

	/**
	 * Returns a List<double[]> – one 4 × 3 rowmajor transform for each member.
	 * Order in the list matches the order of the “member” array.
	 *
	 * a11 … a33 = rotation / scale, u1 … u3 = translation
	 *
	 * @throws IOException              network or JSON parsing error
	 * @throws InterruptedException     interrupted while waiting on HTTP
	 */
	/**
	 * Returns the 4 × 3 (row major) transform matrix for every member returned by
	 * the “get positions” endpoint.  Order in the list matches the order of the
	 * “member” array in the response.
	 */
	public Position getTransformationsAsArray(VertexConfig cfg,
	                                                String parentId,
	                                                String instanceId)
	        throws IOException, InterruptedException {

	    // --------------------------------------------------------------------
	    // 1. Build headers for a GET call (no METHOD header → defaults to GET)
	    // --------------------------------------------------------------------

	    Map<String, String> hdrs = new HashMap<>();
	    hdrs.put("Accept", MediaType.APPLICATION_JSON);              // ask for JSON
	    hdrs.put(HDR_SECURITY_CTX, cfg.getX3DSConnection()
	                                  .getSecurity_context().trim());
	   

	    // --------------------------------------------------------------------
	    // 2. Call the service
	    // --------------------------------------------------------------------
	    String path = String.format(Properties.endPointforgettingPositions,
	                                parentId, instanceId);

	    HttpResponse<String> rsp = callRestAPI(cfg, path, hdrs, null); 
	    LOGGER.debug(rsp.statusCode());
	    LOGGER.debug("---------------------------------------");
	    LOGGER.debug(rsp.body());
	    LOGGER.debug("---------------------------------------");

	    if (rsp.statusCode() != 200) {
	        LOGGER.error("getTransformations failed – HTTP {}", rsp.statusCode());
	        throw new IOException("HTTP " + rsp.statusCode() + rsp.body() + path);
	    }

	    // --------------------------------------------------------------------
	    // 3. Parse the JSON into matrices
	    // --------------------------------------------------------------------
	   

	    ObjectMapper mapper = new ObjectMapper()
	            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

	    InstancePosition response =
	            mapper.readValue(rsp.body(), InstancePosition.class);

	    Position position = response.getMember().get(0).getDsengPosition(); 

	    LOGGER.debug("return pos ------------>"+position);
	    return position;
	}
	
	public DerivedOutputRuleResponse  genateDerivedOutputsRules(String id, VertexConfig cfg)
			throws IOException, InterruptedException {
		String path = String.format(Properties.getDerivedOutputRulesData);
		Map<String, String> hdrs = new HashMap<>();
	    hdrs.put("Accept", MediaType.APPLICATION_JSON);              // ask for JSON
	    hdrs.put(HDR_SECURITY_CTX, cfg.getX3DSConnection()
	                                  .getSecurity_context().trim());
	   

		HttpResponse<String> rsp = callRestAPI(cfg, path,hdrs, null);
		LOGGER.info("Response From Derived output ::: "+rsp.statusCode() +":::::"+rsp.body());

		if (rsp.statusCode() != 200) {
			LOGGER.error("DerivedOutputs failed – HTTP {}", rsp.statusCode());
			return null;
		}
		 ObjectMapper mapper = new ObjectMapper();
		 DerivedOutputRuleResponse response = mapper.readValue(rsp.body(), DerivedOutputRuleResponse.class);
		 LOGGER.info("DerivedOutputRuleResponse response ::: :::::"+response);
		 
		return response;
	}

	public String createDerivedOutput(String objID,String ruleID,VertexConfig cfg) throws IOException, InterruptedException {
		//String[] auth = getCSRFToken(cfg);
		String path = String.format(Properties.createDerivedOutputRulesData);
		HttpResponse<String> ticketRsp = callRestAPI(cfg, path, postHeaders(cfg),
				getInputBodyForcreatingDerivedOutputs(ruleID,objID).toString());
		DerivedOutputsResponse derivedOutputsResponse = null;
		if (ticketRsp.statusCode() != 200) {
			System.out.println("Derived Output is Not Created"+ticketRsp.body());
		} else {
			//ObjectMapper mapper = new ObjectMapper();
			//derivedOutputsResponse =mapper.readValue(ticketRsp.body(), DerivedOutputsResponse.class);
			
			System.out.println("Derived Output is Created"+ticketRsp.statusCode() +"--------------"+ticketRsp.body());
			
			return ticketRsp.body();	
		}
		return null;
	}
	private static JSONObject getInputBodyForcreatingDerivedOutputs(String ruleID, String id) {
	    JSONObject root = new JSONObject();

	    JSONObject referencedObject = new JSONObject();
	    referencedObject.put("source", "3DSpace");
	    referencedObject.put("type", "3DShape");
	    referencedObject.put("id", id);
	    referencedObject.put("relativePath", "resources/v1/modeler/ds3sh/ds3sh:3DShape/" + id);

	    JSONObject conversionRequest = new JSONObject();
	    conversionRequest.put("ruleID", ruleID);
	    conversionRequest.put("referencedObject", referencedObject);

	    JSONArray conversionRequests = new JSONArray();
	    conversionRequests.put(conversionRequest);

	    root.put("conversionRequests", conversionRequests);
	    

	    return root;
	}

}
