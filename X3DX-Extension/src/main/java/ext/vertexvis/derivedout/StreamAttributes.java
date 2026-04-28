package ext.vertexvis.derivedout;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class StreamAttributes {

    private String streamId;

    @JsonProperty("ColorSynchronization")
    private String colorSynchronization;

    private String streamquality;
    private String level;

    @JsonProperty("Scenario")
    private String scenario;

    public String getStreamId() { return streamId; }
    public void setStreamId(String streamId) { this.streamId = streamId; }

    public String getColorSynchronization() { return colorSynchronization; }
    public void setColorSynchronization(String colorSynchronization) { this.colorSynchronization = colorSynchronization; }

    public String getStreamquality() { return streamquality; }
    public void setStreamquality(String streamquality) { this.streamquality = streamquality; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }
}
