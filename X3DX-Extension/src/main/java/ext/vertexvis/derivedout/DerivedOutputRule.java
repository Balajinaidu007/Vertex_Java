package ext.vertexvis.derivedout;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

public class DerivedOutputRule {
    private String converter;
    private String targetToDisplay;
    private String inputStreamId;
    private String source;
    private String target;
    private String sourceToDisplay;
    private String sourceType;
    private String ruleType;
    private String outputStreamId;
    private String state;
    private String ruleId;
    private String category;
    private String activation;
    private boolean forceMode;
    private String subType;
    @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
    private List<Parameter> parameters;

    public String getConverter() { return converter; }
    public void setConverter(String converter) { this.converter = converter; }

    public String getTargetToDisplay() { return targetToDisplay; }
    public void setTargetToDisplay(String targetToDisplay) { this.targetToDisplay = targetToDisplay; }

    public String getInputStreamId() { return inputStreamId; }
    public void setInputStreamId(String inputStreamId) { this.inputStreamId = inputStreamId; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target; }

    public String getSourceToDisplay() { return sourceToDisplay; }
    public void setSourceToDisplay(String sourceToDisplay) { this.sourceToDisplay = sourceToDisplay; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getOutputStreamId() { return outputStreamId; }
    public void setOutputStreamId(String outputStreamId) { this.outputStreamId = outputStreamId; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getRuleId() { return ruleId; }
    public void setRuleId(String ruleId) { this.ruleId = ruleId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getActivation() { return activation; }
    public void setActivation(String activation) { this.activation = activation; }

    public boolean isForceMode() { return forceMode; }
    public void setForceMode(boolean forceMode) { this.forceMode = forceMode; }

    public String getSubType() { return subType; }
    public void setSubType(String subType) { this.subType = subType; }

    public List<Parameter> getParameters() { return parameters; }
    public void setParameters(List<Parameter> parameters) { this.parameters = parameters; }
}
