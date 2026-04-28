package ext.vertexvis.derivedout;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DerivedOutputsResponse {

    private int totalItems;
    private List<Member> member;
    @JsonProperty("id")
    private String id;

    public int getTotalItems() { return totalItems; }
    public void setTotalItems(int totalItems) { this.totalItems = totalItems; }
    
    @JsonProperty("id")
    public String getID() { return id; }

    @JsonProperty("id")
    public void setID(String sID) { this.id = sID; }

    public List<Member> getMember() {
        return member != null ? member : Collections.emptyList();
    }
    
    public void setMember(List<Member> member) { this.member = member; }

    public List<DerivedOutputFile> getAllDerivedOutputfiles() {
        if (member == null) return Collections.emptyList();
        return member.stream()
                     .map(Member::getDerivedOutputs)
                     .filter(Objects::nonNull)
                     .map(DerivedOutputs::getDerivedOutputfiles)
                     .filter(Objects::nonNull)
                     .flatMap(List::stream)
                     .collect(Collectors.toList());
    }
    @Override
    public String toString() {
        return "DerivedOutputsResponse{" +
                "totalItems=" + totalItems +
                ", id='" + id + '\'' +
                ", member=" + (member != null ? member : Collections.emptyList()) +
                '}';
    }
}