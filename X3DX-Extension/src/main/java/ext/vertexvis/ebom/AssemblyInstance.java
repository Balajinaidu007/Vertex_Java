package ext.vertexvis.ebom;

import java.util.Map;

public class AssemblyInstance<T> extends InstanceInfo<T> {

    public AssemblyInstance(T item, String revisionId, Map<String, Object> transform) {
        super(item, revisionId, transform);
    }

    // You can add more assembly-specific methods or metadata here if needed

    @Override
    public String toString() {
        return "AssemblyInstance{" +
                "item=" + getItem() +
                ", revisionId='" + getRevisionId() + '\'' +
                ", transform=" + getTransform() +
                '}';
    }
}
