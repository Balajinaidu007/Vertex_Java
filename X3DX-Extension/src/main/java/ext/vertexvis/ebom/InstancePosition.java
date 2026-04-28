package ext.vertexvis.ebom;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Root object representing the response from the 3DEXPERIENCE ENOVIA service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InstancePosition {

    // ────────────────────────────── fields ──────────────────────────────

    private int totalItems;
    private List<Member> member;
    private NlsLabel nlsLabel;

    // ─────────────────────────── constructors ───────────────────────────

    public InstancePosition() {}

    // ──────────────────────────── accessors ─────────────────────────────

    public int getTotalItems() { return totalItems; }
    public void setTotalItems(int totalItems) { this.totalItems = totalItems; }

    public List<Member> getMember() { return member; }
    public void setMember(List<Member> member) { this.member = member; }

    public NlsLabel getNlsLabel() { return nlsLabel; }
    public void setNlsLabel(NlsLabel nlsLabel) { this.nlsLabel = nlsLabel; }

    // ====================================================================
    //                              NESTED TYPES
    // ====================================================================

    /**
     * A single element of the “member” array.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Member {

        private String id;
        private String type;
        private String modified;
        private String created;
        private String name;
        private String description;
        private ReferencedObject referencedObject;
        private String reservedby;

        @JsonProperty("dseng:position")
        private Position dsengPosition;

        private String hasConfiguredInstance;

        @JsonProperty("SupportedTypes")
        private List<String> supportedTypes;

        private String cestamp;

        public Member() {}

        // getters & setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getModified() { return modified; }
        public void setModified(String modified) { this.modified = modified; }

        public String getCreated() { return created; }
        public void setCreated(String created) { this.created = created; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public ReferencedObject getReferencedObject() { return referencedObject; }
        public void setReferencedObject(ReferencedObject referencedObject) { this.referencedObject = referencedObject; }

        public String getReservedby() { return reservedby; }
        public void setReservedby(String reservedby) { this.reservedby = reservedby; }

        public Position getDsengPosition() { return dsengPosition; }
        public void setDsengPosition(Position dsengPosition) { this.dsengPosition = dsengPosition; }

        public String getHasConfiguredInstance() { return hasConfiguredInstance; }
        public void setHasConfiguredInstance(String hasConfiguredInstance) { this.hasConfiguredInstance = hasConfiguredInstance; }

        public List<String> getSupportedTypes() { return supportedTypes; }
        public void setSupportedTypes(List<String> supportedTypes) { this.supportedTypes = supportedTypes; }

        public String getCestamp() { return cestamp; }
        public void setCestamp(String cestamp) { this.cestamp = cestamp; }
    }

    // ────────────────────────────────────────────────────────────────────

    /**
     * Reference information for the engineering item.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ReferencedObject {

        private String source;
        private String type;
        private String identifier;
        private String relativePath;
        private String id;

        public ReferencedObject() {}

        // getters & setters
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getIdentifier() { return identifier; }
        public void setIdentifier(String identifier) { this.identifier = identifier; }

        public String getRelativePath() { return relativePath; }
        public void setRelativePath(String relativePath) { this.relativePath = relativePath; }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
    }

    // ────────────────────────────────────────────────────────────────────

    /**
     * Orientation/translation data under the key "dseng:position".
     * Works with any number of entries (a11–a33, u1–u3 … or future keys).
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Position {

        // stores every (name → value) pair that comes in
        private final Map<String, Double> values = new LinkedHashMap<>();

        public Position() {}

        /** Jackson calls this for every JSON property not otherwise mapped. */
        @JsonAnySetter
        public void add(String name, Object v) {
            if (v instanceof Number) {
                values.put(name, ((Number) v).doubleValue());
            }
        }

        /** Optional: lets Jackson write the same map back out again. */
        @JsonAnyGetter
        public Map<String, Double> any() {
            return values;
        }

        /** How many position entries are currently stored? */
        public int getLength() {
            return values.size();
        }

        /** Convenience accessor, e.g. position.get("a11"). */
        public Double get(String key) {
            return values.get(key);
        }

        /** Full map for iteration, if needed. */
        public Map<String, Double> getValues() {
            return values;
        }
    }

    // ────────────────────────────────────────────────────────────────────

    /**
     * National‑language strings that accompany the response.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NlsLabel {

        private String id;
        private String type;
        private String modified;
        private String created;
        private String reservedby;

        public NlsLabel() {}

        // getters & setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getModified() { return modified; }
        public void setModified(String modified) { this.modified = modified; }

        public String getCreated() { return created; }
        public void setCreated(String created) { this.created = created; }

        public String getReservedby() { return reservedby; }
        public void setReservedby(String reservedby) { this.reservedby = reservedby; }
    }
}
