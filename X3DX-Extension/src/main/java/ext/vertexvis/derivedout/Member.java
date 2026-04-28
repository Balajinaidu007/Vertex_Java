package ext.vertexvis.derivedout;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Collections;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Member {

    private DerivedOutputs derivedOutputs;

    public DerivedOutputs getDerivedOutputs() {
        return derivedOutputs;
    }

    public void setDerivedOutputs(DerivedOutputs derivedOutputs) {
        this.derivedOutputs = derivedOutputs;
    }

    public List<DerivedOutputFile> getDownloadableFiles() {
        return derivedOutputs != null ? derivedOutputs.getDownloadableFiles() : Collections.emptyList();
    }

	@Override
	public String toString() {
		return "Member [derivedOutputs=" + derivedOutputs + "]";
	}
}