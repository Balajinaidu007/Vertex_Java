package ext.vertexvis.ebom;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@JsonIgnoreProperties(ignoreUnknown = true)
public class BomStructure {
    private static final Logger logger = LogManager.getLogger(BomStructure.class.getName());

    private List<Map<String, Object>> member;
    private int totalItems;
    private NlsLabel nlsLabel;

    @JsonIgnore
    private BomNode root;

    public void buildTree() {
        Map<String, Item> itemById = new HashMap<>();
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        for (Map<String, Object> map : member) {
            if (map.containsKey("Path")) continue;
            try {
                String type = (String) map.get("type");
                Class<? extends Item> clazz = switch (type) {
                    case "VPMReference" -> VPMReference.class;
                    case "VPMInstance" -> VPMInstance.class;
                    case "VPMRepInstance" -> VPMRepInstance.class;
                    case "3DShape" -> Shape3D.class;
                    case "ElectricalGeometry" -> ElectricalGeometry.class;
                    case "ElectricalBranchGeometry" -> ElectricalBranchGeometry.class;
                    case "Knowledgeware" -> Knowledgeware.class;
                    case "VPMRepReference" -> VPMRepReference.class;
                    default -> GenericItem.class;
                };
                Item item = mapper.convertValue(map, clazz);
                itemById.put(item.getId(), item);

                if (clazz == GenericItem.class) {
                    logger.info("Unhandled type detected: " + type + " – using GenericItem");
                }
            } catch (Exception e) {
                logger.warn("Failed to deserialize item: " + map, e);
            }
        }

        // Step 2: Construct the tree for each path
        for (Map<String, Object> map : member) {
            if (!map.containsKey("Path")) continue;

            List<String> ids = (List<String>) map.get("Path");
            if (ids == null || ids.isEmpty()) continue;

            BomNode parent = null;

            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                Item item = itemById.get(id);
                if (item == null) continue;

                BomNode nextNode = null;

                if (i == 0) {
                    if (root == null || !root.getData().getId().equals(id)) {
                        root = new BomNode(item);
                    }
                    parent = root;
                    continue;
                }

                List<BomNode> children = parent.getChildren();
                for (BomNode child : children) {
                    if (child.getData().getId().equals(id)) {
                        nextNode = child;
                        break;
                    }
                }

                if (nextNode == null) {
                    nextNode = new BomNode(item);
                    parent.addChild(nextNode);
                    nextNode.setParent(parent);
                }

                parent = nextNode;
            }
        }
    }

    public BomNode getRoot() {
        return root;
    }

    public void setMember(List<Map<String, Object>> member) {
        this.member = member;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public void setNlsLabel(NlsLabel nlsLabel) {
        this.nlsLabel = nlsLabel;
    }
}
