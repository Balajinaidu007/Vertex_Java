package ext.vertexvis.derivedout;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Mirrors the "referencedObject" JSON section.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReferencedObject {

    @Override
	public String toString() {
		return "ReferencedObject [source=" + source + ", type=" + type + ", id=" + id + ", relativePath=" + relativePath
				+ "]";
	}
	private String source;
    private String type;
    private String id;
    private String relativePath;

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRelativePath() { return relativePath; }
    public void setRelativePath(String relativePath) { this.relativePath = relativePath; }
}
