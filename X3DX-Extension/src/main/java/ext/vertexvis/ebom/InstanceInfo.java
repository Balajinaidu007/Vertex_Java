package ext.vertexvis.ebom;


import java.util.Map;

public class InstanceInfo<T> {
    private final T item;
    private final String revisionId;
    private final Map<String, Object> transform;

    public InstanceInfo(T item, String revisionId, Map<String, Object> transform) {
        this.item = item;
        this.revisionId = revisionId;
        this.transform = transform;
    }

    public T getItem() {
        return item;
    }

    public String getRevisionId() {
        return revisionId;
    }

    public Map<String, Object> getTransform() {
        return transform;
    }

    @Override
    public String toString() {
        return "InstanceInfo{" +
                "item=" + item +
                ", revisionId='" + revisionId + '\'' +
                ", transform=" + transform +
                '}';
    }
}

