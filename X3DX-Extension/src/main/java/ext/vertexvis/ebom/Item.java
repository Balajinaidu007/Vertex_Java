
package ext.vertexvis.ebom;

import com.fasterxml.jackson.annotation.*;

import java.lang.reflect.Field;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Abstract superclass for every entity that can appear in the 3DEXPERIENCE member list.
 * Now includes extra metadata fields: owner, title, revision, organization, state, collabspace.
 */
@JsonTypeInfo(
        use      = JsonTypeInfo.Id.NAME,
        include  = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible  = true
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = VPMInstance.class,     name = "VPMInstance"),
        @JsonSubTypes.Type(value = VPMRepInstance.class,  name = "VPMRepInstance"),
        @JsonSubTypes.Type(value = VPMReference.class,    name = "VPMReference"),
        @JsonSubTypes.Type(value = Shape3D.class,         name = "3DShape")
})
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class Item {

    // common attributes
    private String type;
    private String id;
    private String name;
    private String cestamp;
    private OffsetDateTime created;
    private OffsetDateTime modified;

    // new metadata fields
    private String owner;
    private String title;
    private String revision;
    private String organization;
    private String state;
    private String collabspace;

    // ------------- getters / setters -------------
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCestamp() { return cestamp; }
    public void setCestamp(String cestamp) { this.cestamp = cestamp; }

    public OffsetDateTime getCreated() { return created; }
    public void setCreated(OffsetDateTime created) { this.created = created; }

    public OffsetDateTime getModified() { return modified; }
    public void setModified(OffsetDateTime modified) { this.modified = modified; }

    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getRevision() { return revision; }
    public void setRevision(String revision) { this.revision = revision; }

    public String getOrganization() { return organization; }
    public void setOrganization(String organization) { this.organization = organization; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getCollabspace() { return collabspace; }
    public void setCollabspace(String collabspace) { this.collabspace = collabspace; }
    @Override
    public String toString() {
        return "Item{" +
                "type='" + type + '\'' +
                ", id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", cestamp='" + cestamp + '\'' +
                ", created=" + created +
                ", modified=" + modified +
                ", owner='" + owner + '\'' +
                ", title='" + title + '\'' +
                ", revision='" + revision + '\'' +
                ", organization='" + organization + '\'' +
                ", state='" + state + '\'' +
                ", collabspace='" + collabspace + '\'' +
                '}';
    }
    
    /** 
     * Return a Map containing every declared instance field  
     * from this class **and all super‑classes** (except `Object`).
     */
    public Map<String, Object> getInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        Class<?> clazz = this.getClass();

        while (clazz != null && clazz != Object.class) {
            for (Field f : clazz.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    continue;                           // ignore static fields
                }
                try {
                    f.setAccessible(true);
                    info.put(f.getName(), f.get(this)); // may be null
                } catch (IllegalAccessException e) {
                    // unlikely once setAccessible(true) succeeded
                    throw new RuntimeException(
                        "Cannot access field " + f.getName(), e);
                }
            }
            clazz = clazz.getSuperclass();
        }
        return info;
    }
}
