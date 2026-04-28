
package ext.vertexvis.ebom;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Tree wrapper around an Item.
 */
public class BomNode {

    private Item data;
    private BomNode parent;
    private final List<BomNode> children = new ArrayList<>();

    public BomNode() { } // default ctor for Jackson or reflection

    public BomNode(Item data) { this.data = data; }

    // --------------- helpers ----------------
    public void addChild(BomNode child) {
        child.parent = this;
        children.add(child);
    }

    // --------------- getters / setters ----------------
    public Item getData() { return data; }
    public void setData(Item data) { this.data = data; }

    public BomNode getParent() { return parent; }
    public void setParent(BomNode parent) { this.parent = parent; }

    public List<BomNode> getChildren() { return children; }

    // convenience dump for debugging
   /* @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BomNode bomNode = (BomNode) o;
        return data != null && data.getId() != null &&
               Objects.equals(data.getId(), bomNode.data != null ? bomNode.data.getId() : null);
    }

    @Override
    public int hashCode() {
        return data != null && data.getId() != null ? data.getId().hashCode() : 0;
    }*/
    
    /**
     * Windchill‑style helper: for the given child‑part node (a VPMReference
     * or 3DShape that sits directly beneath <code>this</code> node) return
     * every occurrence node (VPMInstance / VPMRepInstance) that realises it.
     *
     * If the 3DEXPERIENCE payload did *not* include an explicit instance
     * layer, the part itself is returned as a single implicit occurrence,
     * so the caller always gets at least one element – just like Windchill.
     *
     * @param childPart  the referenced‑part node under <code>this</code>
     * @return List of occurrence BomNodes (never null, never empty)
     */
    public java.util.List<BomNode> getOccurrencesOf(BomNode childPart) {

        java.util.List<BomNode> occurrences = new java.util.ArrayList<>();

        // Scan every direct child
        for (BomNode child : children) {

            /* ---------- explicit instance layer ---------- */
            if (child.data instanceof VPMInstance
                    || child.data instanceof VPMRepInstance) {

                BomNode refNode = child.children.isEmpty() ? null
                                                           : child.children.get(0);

                if (refNode != null && refNode.equals(childPart)) {
                    occurrences.add(child);      // the instance itself
                }
            }
            /* ---------- implicit single occurrence ---------- */
            else if (child.equals(childPart)) {
                occurrences.add(child);          // part = single occurrence
            }
        }
        return occurrences;
    }
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("BomNode{")
          .append("data=").append(data != null ? data.getName() : "<null>")
          .append(", parent=").append(parent != null ? parent.data.getName() : "<null>")
          .append(", childrenCount=").append(children.size())
          .append(", children=").append(children)
          .append("}");
        return sb.toString();
    }


}
