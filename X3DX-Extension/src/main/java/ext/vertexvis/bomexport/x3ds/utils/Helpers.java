package ext.vertexvis.bomexport.x3ds.utils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.logging.log4j.Logger;

import com.vertexvis.plm.client.model.Matrix4d;

import ext.vertexvis.bomexport.Services.Services;
import ext.vertexvis.bomexport.action.VertexConfig;
import ext.vertexvis.bomexport.action.VertexConfig.CreateSceneFor;
import ext.vertexvis.common.util.MiniFormatter;
import ext.vertexvis.common.util.StringUtils;
import ext.vertexvis.common.util.TokenProcessor;
import ext.vertexvis.ebom.BomNode;
import ext.vertexvis.ebom.InstancePosition.Position;
import ext.vertexvis.ebom.Item;


public class Helpers {

	private final Item topLine;
	private final Logger logger;
	private final VertexConfig config;
    private final TokenProcessor tokenProcessor;
    private final MiniFormatter  miniFormatter ;
	

	private static final com.vertexvis.plm.client.model.Matrix4d IdentityMatrix= 
			(new com.vertexvis.plm.client.model.Matrix4d())
			.r0(Arrays.asList(1D, 0D, 0D, 1D))
			.r1(Arrays.asList(0D, 1D, 0D, 1D))
			.r2(Arrays.asList(0D, 0D, 1D, 1D))
			.r3(Arrays.asList(0D, 0D, 0D, 1D));
	
	public Helpers(final Item topLine, final Logger logger, final VertexConfig config) {
		this.topLine= topLine;
		this.logger= logger;
		this.config= config;
		this.tokenProcessor= getTokenProcessor(logger);
		this.miniFormatter = new MiniFormatter();
	}
	
    public String getProductSuppliedId(Item bomline) {
        var defaultId = bomline.getTitle();
        logger.debug("Helpers.getProductSuppliedId.defaultId"+defaultId);
    	//var defaultId="1234";
        var suppliedIdFormat = config.getStructureGeneration().getSuppliedIdProductFormat();
        logger.debug("getSuppliedIdProductFormat()"+suppliedIdFormat);
        if (suppliedIdFormat == null || suppliedIdFormat.isBlank()) {
            return defaultId;
        }

		var suppliedId = tokenProcessor.getFormatedString(suppliedIdFormat, bomline);
        if (suppliedId == null || suppliedId.isBlank() || suppliedId.equals(suppliedIdFormat)) {
            logger.warn("Failed to generate SuppliedId for Product using format: " + suppliedIdFormat + ", bomline: " + bomline.toString());
            return defaultId;
        }
        return suppliedId;
    }

    public String getProductRevisionSuppliedId(Item bomline) {
       // var defaultId = PersistenceHelper.getObjectIdentifier(bomline).toString();
    	var defaultId=bomline.getId();
        var suppliedIdFormat = config.getStructureGeneration().getSuppliedIdProductRevisionFormat();
        if (suppliedIdFormat == null || suppliedIdFormat.isBlank()) {
            return defaultId;
        }
        Map<String, String> vars = getFormatMap(bomline);        
		var suppliedId = miniFormatter.format(suppliedIdFormat, vars);
        //var suppliedId = tokenProcessor.getFormatedString(suppliedIdFormat, bomline);
        if (suppliedId == null || suppliedId.isBlank() || suppliedId.equals(suppliedIdFormat)) {
            logger.warn("Failed to generate SuppliedId for Product revision using format: " + suppliedIdFormat + ", bomline: " + bomline.toString());
            return defaultId;
        }
        return suppliedId;
    }

    public String getItemDisplayName(Item bomline)  {
        var itemDisplayNameFormat = config.getStructureGeneration().getProductDisplayNameFormat();
        Map<String, String> vars = getFormatMap(bomline);        
		var itemDisplayName = miniFormatter.format(itemDisplayNameFormat, vars);
        //var itemDisplayName = tokenProcessor.getFormatedString(itemDisplayNameFormat, bomline);
        if (itemDisplayName != null && !itemDisplayName.isEmpty() && !itemDisplayName.equals(itemDisplayNameFormat)) {
            return itemDisplayName;
        }
        return bomline.getTitle();
    }

    public String getItemRevisionDisplayName(Item bomline) {
        var itemRevisionDisplayNameFormat = config.getStructureGeneration().getProductRevisionDisplayNameFormat();
        Map<String, String> vars = getFormatMap(bomline);        
		var itemRevisionDisplayName = miniFormatter.format(itemRevisionDisplayNameFormat, vars);
        //var itemRevisionDisplayName = tokenProcessor.getFormatedString(itemRevisionDisplayNameFormat, bomline);
        logger.debug("itemRevisionDisplayName------------->"+itemRevisionDisplayName);
        if (itemRevisionDisplayName != null && !itemRevisionDisplayName.isEmpty() && !itemRevisionDisplayName.equals(itemRevisionDisplayNameFormat)) {
            return itemRevisionDisplayName;
        }
        return bomline.getRevision();
    }
    
    public boolean getCreateScene(Item bomline, boolean isAssembly) {
        var isTopLine = bomline == topLine;
        var createSceneFor = config.getStructureGeneration().getCreateSceneFor();
        var vertexWorkspaceURN = config.getStructureGeneration().getVertexWorkspaceURN();
        var isWorkspaceConfigured = !vertexWorkspaceURN.isBlank();

        logger.info("Bom Line For Crateing Seane -------------->"+bomline);
        logger.info("Top Line For Crateing Seane -------------->"+topLine);
        // Create the bomline type so we can use it for selection below.
        var bomlineType = isAssembly ? CreateSceneFor.Assembly : CreateSceneFor.Product;
        logger.info("Bom Line Type For Crateing Seane -------------->"+bomlineType);
        logger.info("Bom Line Type createSceneFor.isEnabled(bomlineType) -------------->"+createSceneFor.isEnabled(bomlineType));
        logger.info("Bom Line Type createSceneFor.isTopLine -------------->"+(isTopLine));
        logger.info("Bom Line Type createSceneFor.isEnabled(CreateSceneFor.Top) -------------->"+((createSceneFor.isEnabled(CreateSceneFor.Top))));
        logger.info("Bom Line Type createSceneFor.isWorkspaceConfigured -------------->"+(isWorkspaceConfigured));
        //true || false || false
        // Figure out if we are generating the scene.
        return (isTopLine && (createSceneFor.isEnabled(CreateSceneFor.Top)
                || createSceneFor.isEnabled(bomlineType)
        		|| isWorkspaceConfigured));
    }	
    
    
    /**
     * Deletes a directory and all of its contents (files and subdirectories) safely.
     * This method walks the file tree starting from the given path, deletes all files, 
     * and then deletes the directories in reverse order.
     * 
     * @param path The root path to the directory to be deleted. If the path does not exist, 
     *             the method does nothing.
     * @throws IOException If an I/O error occurs while deleting files or directories.
     */
    public static void deleteDirectory(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            return;  // Nothing to do
        }

        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);  // Delete file
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (exc != null) {
                    throw exc;  // Rethrow problem if visiting directory failed
                }
                Files.delete(dir);  // Delete directory after files inside
                return FileVisitResult.CONTINUE;
            }
        });
    }
 

    
    public String getPartSuppliedId(Item bomline)  {
        var defaultId = bomline.getId();
        logger.debug("Helper.getPartSuppliedId ->defaultId :::"+defaultId);
        var suppliedIdFormat = config.getStructureGeneration().getSuppliedIdProductFormat();
        logger.debug("Helper.config.getStructureGeneration().getSuppliedIdProductFormat()->suppliedIdFormat:::"+suppliedIdFormat);
        
        if (suppliedIdFormat == null || suppliedIdFormat.isBlank()) {
            return defaultId;
        }
        
        Map<String, String> vars = getFormatMap(bomline);
        
		var suppliedId = miniFormatter.format(suppliedIdFormat, vars);
		logger.debug("Helper.config.getFormatedString()->suppliedId:::"+suppliedId);
        if (suppliedId == null || suppliedId.isBlank() || suppliedId.equals(suppliedIdFormat)) {
            logger.warn("Failed to generate SuppliedId for part using format: " + suppliedIdFormat + ", bomline: " + bomline.toString());
            return defaultId;
        }
        return suppliedId;
    }
    
    public Map<String, String> getFormatMap(Item bomline){
    	return Map.of("name", bomline.getName(),
                "title", bomline.getTitle(),
                "revision", bomline.getRevision(),
                "number", bomline.getName()
        );
    }
    public static TokenProcessor getTokenProcessor(Logger logger) {
    	return new TokenProcessor(new StringUtils.ITokenValue<Item>() {
	        @Override
	        public String getTokenValue(Item part, String token) {
	            try {
	                var attr = part.getName();
	                return attr != null ? attr.toString() : "";
	            } catch (Exception tce) {
	                logger.warn("Failed get property: " + token + ", part: " + part.toString(), tce);
	                return null;
	            }
	        }
    	});
    }
    
    public static Path getVertexTempDir(VertexConfig config) throws Exception {
    	// Create a random UUID to use as directory
    	final var randomName= UUID.randomUUID().toString();
    	
    	var tempDir= Path.of(config.getClientControl().getOutput_Dirpath());;
    	var vertexTemp= tempDir.resolve(Path.of("vertex", randomName));
    	
    	// Make sure the path doesn't exist, yeah should never happen... 
    	if (vertexTemp.toFile().exists()) {
    		throw new Exception("Failed to create temp directory, already exist: " + vertexTemp);
    	}
    	// Create the directories.
    	// 1️⃣  Create every missing parent directory in one call.
//      Does nothing (and throws nothing) if they already exist.
		 try {
		     Files.createDirectories(vertexTemp);      // Java 7+
		 } catch (IOException e) {
		     throw new UncheckedIOException(
		         "Unable to create temp directory " + vertexTemp, e);
		 }
    	
    	return vertexTemp;
    }
    
    /**
     * Build a Vertex‑API 4×4 matrix from the 12‑value row‑major array returned by
     * ENOVIA’s position service.
     *
     * The array order is:
     *   [ a11, a12, a13,   a21, a22, a23,   a31, a32, a33,   u1, u2, u3 ]
     *
     * @param pos          12‑element double[] from “dseng:position”
     * @param metersInput  true if ENOVIA is configured to return metres
     *                     (rare – default is millimetres).  When true,
     *                     translations are scaled ×1000 so that Vertex gets mm.
     * @return             com.vertexvis.plm.client.model.Matrix4d
     * @throws InterruptedException 
     * @throws IOException 
     */
    public final com.vertexvis.plm.client.model.Matrix4d buildEnoviaTransform(BomNode patrentBomNode,
            BomNode occurrence) throws IOException, InterruptedException
    {
    	Matrix4d mx4D = IdentityMatrix;   
    	var parentID = patrentBomNode.getData().getId();
    	List<BomNode> occurrencesOf = patrentBomNode.getOccurrencesOf(occurrence);
    	var instanceNode = occurrencesOf.size() >0 ? occurrencesOf.get(0) : null;
    	var instanceID = instanceNode != null ? instanceNode.getData().getId() : "";
    	
    	if(instanceID.isBlank() || instanceID.isEmpty()) 
    		return mx4D;
    	
    	 	
		try {
			Services service = new Services();
			Position position = service.getTransformationsAsArray(config, parentID, instanceID);
			mx4D = getTransform(position);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
          
    	/*if (position == null || position.getLength() != 12) {
			/*
			 * --------------------------------------------------------------- 1. Build a
			 * java.vecmath Matrix4d
			 * -------------------------------------------------------------
			 *
			javax.vecmath.Matrix4d m = new javax.vecmath.Matrix4d();
			m.setIdentity();

			// rotation / scale
			m.setElement(0, 0, position.get("a11"));
			m.setElement(0, 1, position.get("a12"));
			m.setElement(0, 2, position.get("a13"));
			m.setElement(1, 0, position.get("a21"));
			m.setElement(1, 1, position.get("a22"));
			m.setElement(1, 2, position.get("a23"));
			m.setElement(2, 0, position.get("a31"));
			m.setElement(2, 1, position.get("a32"));
			m.setElement(2, 2, position.get("a33"));

			// translation
			Vector3d t = new Vector3d(position.get("u1"), position.get("u2"), position.get("u3"));
			t.scale(1000.0); // but keep the switch for rare metre configs
			m.setTranslation(t);

			/*
			 * --------------------------------------------------------------- 2. Copy into
			 * Vertex matrix (row major order)
			 * -------------------------------------------------------------
			 *
			com.vertexvis.plm.client.model.Matrix4d out = new com.vertexvis.plm.client.model.Matrix4d();
			for (int col = 0; col < 4; col++) {
				out.addR0Item(m.getElement(0, col));
				out.addR1Item(m.getElement(1, col));
				out.addR2Item(m.getElement(2, col));
				out.addR3Item(m.getElement(3, col)); // = [0 0 0 1]
			}
			return out;
		}*/
	
		return mx4D; 
        
    }
    
    /**
     * Variant for Position JSON (a11..a33, u1..u3) from ENOVIA REST.
     */
    public static Matrix4d getTransform(Position pos) {
        if (pos == null || pos.getLength() !=  12) {
            return IdentityMatrix;
        }

        double[] m = {
            pos.get("a11"), pos.get("a12"), pos.get("a13"), pos.get("u1"),   // row 0
            pos.get("a21"), pos.get("a22"), pos.get("a23"), pos.get("u2"),   // row 1
            pos.get("a31"), pos.get("a32"), pos.get("a33"), pos.get("u3"),   // row 2
            0.0, 0.0, 0.0, 1.0                                       // row 3
        };

        //convertMetersToMillimetres(m);
        return toVertexMatrix(m);
    }
    
    /** Multiplies X, Y, Z translation (m03, m13, m23) by 1000 to convert m ➜ mm. */
    private static void convertMetersToMillimetres(double[] m) {
        m[3]  *= 1000d;   // X
        m[7]  *= 1000d;   // Y
        m[11] *= 1000d;   // Z
    }
    
    /** Copies the 4×4 row-major matrix into a Vertex SDK Matrix4d. */
    private static Matrix4d toVertexMatrix(double[] m) {
        var out = new Matrix4d();

        out.addR0Item(m[0]).addR0Item(m[1]).addR0Item(m[2]).addR0Item(m[3]);
        out.addR1Item(m[4]).addR1Item(m[5]).addR1Item(m[6]).addR1Item(m[7]);
        out.addR2Item(m[8]).addR2Item(m[9]).addR2Item(m[10]).addR2Item(m[11]);
        out.addR3Item(m[12]).addR3Item(m[13]).addR3Item(m[14]).addR3Item(m[15]);

        return out;
    }
}
