package ext.vertexvis.derivedout;

import java.util.List;

public class DerivedOutputRuleResponse {
    private int totalItems;
    private List<DerivedOutputRuleWrapper> member;

    public int getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public List<DerivedOutputRuleWrapper> getMember() {
        return member;
    }

    public void setMember(List<DerivedOutputRuleWrapper> member) {
        this.member = member;
    }
}

