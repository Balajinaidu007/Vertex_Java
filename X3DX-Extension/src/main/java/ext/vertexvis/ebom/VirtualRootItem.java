package ext.vertexvis.ebom;

public class VirtualRootItem extends Item {
    public VirtualRootItem(String name) {
        super.setId("root-id");
        super.setName(name);
        super.setType("VirtualRoot");
    }
}