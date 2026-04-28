package ext.vertexvis.derivedout;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DerivedOutputs {

    private String id;
    private ReferencedObject referencedObject;
    private List<DerivedOutputFile> derivedOutputfiles;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public ReferencedObject getReferencedObject() { return referencedObject; }
    public void setReferencedObject(ReferencedObject referencedObject) { this.referencedObject = referencedObject; }

    public List<DerivedOutputFile> getDerivedOutputfiles() { return derivedOutputfiles; }
    public void setDerivedOutputfiles(List<DerivedOutputFile> derivedOutputfiles) { this.derivedOutputfiles = derivedOutputfiles; }

    public List<DerivedOutputFile> getDownloadableFiles() {
        if (derivedOutputfiles == null) return Collections.emptyList();
        return derivedOutputfiles.stream()
                                 .filter(Objects::nonNull)
                                 .filter(DerivedOutputFile::isDownloadable)
                                 .collect(Collectors.toUnmodifiableList());
    }
	@Override
	public String toString() {
		return "DerivedOutputs [id=" + id + ", referencedObject=" + referencedObject + ", derivedOutputfiles="
				+ derivedOutputfiles + "]";
	}
}