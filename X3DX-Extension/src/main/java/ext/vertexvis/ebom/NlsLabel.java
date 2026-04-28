
package ext.vertexvis.ebom;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class NlsLabel {
    private String id;
    private String type;
    private String modified;
    private String created;
    private String revision;
    private String state;
    private String owner;

    // getters & setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getModified() { return modified; }
    public void setModified(String modified) { this.modified = modified; }

    public String getCreated() { return created; }
    public void setCreated(String created) { this.created = created; }

    public String getRevision() { return revision; }
    public void setRevision(String revision) { this.revision = revision; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
}
