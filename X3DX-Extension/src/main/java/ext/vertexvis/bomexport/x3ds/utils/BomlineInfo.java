
package ext.vertexvis.bomexport.x3ds.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.vertexvis.plm.client.model.Matrix4d;
import com.vertexvis.plm.client.model.MetadataValue;

import ext.vertexvis.common.util.Pair;

public class BomlineInfo<T>
{
    // Information to create a Product.
    public static class ItemInfo {
        private final String suppliedId;
        private final String displayName;
        private final boolean createScene; 
        private final String vertexWorkspaceURN;
        
        public ItemInfo(String suppliedId, String displayName,
                boolean createScene, String vertexWorkspaceURN) {
            this.suppliedId= suppliedId;
            this.displayName= displayName;
            this.createScene= createScene;
            this.vertexWorkspaceURN= vertexWorkspaceURN;
            
        }

        public final String getSuppliedId() {
            return suppliedId;
        }

        public final String getDisplayName() {
            return displayName;
        }

        public boolean isCreateScene() {
            return createScene;
        }

        public String getVertexWorkspaceURN() {
            return vertexWorkspaceURN;
        }

        @Override
        public int hashCode()
        {
            return Objects.hash(createScene, displayName, suppliedId, vertexWorkspaceURN);
        }

        @Override
        public boolean equals(Object obj)
        {
            if (this == obj)
                return true;
            if (obj == null)
                return false;
            if (getClass() != obj.getClass())
                return false;
            ItemInfo other = (ItemInfo) obj;
            return createScene == other.createScene && Objects.equals(displayName, other.displayName)
                    && Objects.equals(suppliedId, other.suppliedId)
                    && Objects.equals(vertexWorkspaceURN, other.vertexWorkspaceURN);
        }

        @Override
        public String toString() {
        	return displayName;
        }
    }
    
    public static abstract class AssemblyInstance<T> {
        
        public abstract T getAttachedObject();
        public abstract UUID getProductRevisionUUID();
        public abstract Matrix4d getMatrix();

        @Override
        public abstract int hashCode();
    }
    
    // Information to create a ProductRevision.
    public static class RevisionInfo<T> {
        private final String suppliedId;
        private final String iterationId;
        private final String displayName;
        private final Map<String, MetadataValue> metadata;
        private final List<? extends AssemblyInstance<T>> childInstances;
        private final String translationFileUID;
        
        public RevisionInfo(final String suppliedId, final String displayName, 
                final Map<String, MetadataValue> metadata, 
                final List<? extends AssemblyInstance<T>> childInstances, 
                final String translationFileUID,
                boolean useIterationHash) 
        
        {
            this.suppliedId= suppliedId;
            this.displayName= displayName;
            this.metadata = metadata;
            this.childInstances = childInstances;
            this.translationFileUID = translationFileUID;
            this.iterationId= useIterationHash ? createIterationHash(false) : "";
        }

        private String createIterationHash(boolean longHash)
        {
            // Don't include the iterationId...
            var objectList= Arrays.asList(displayName, metadata, 
                    childInstances, translationFileUID);

            if (longHash) {
                // Return a hash of the object in the array in hex.
                var reversed= new ArrayList<>(objectList);
                Collections.reverse(reversed);
                
                long hashValue= ((long)Objects.hash(objectList) << 32) | Objects.hash(objectList);
                
                // Create a string using the 64 bit hash value.
                return String.format("%X016", hashValue);
            }
            // Create a string using the 32 bit hash value.
            return String.format("%X08", Objects.hash(objectList));
        }

        public final Pair<String, String> getSuppliedId() {
            return new Pair<>(suppliedId, iterationId);
        }

        public final String getDisplayName() {
            return displayName;
        }

        public final Map<String, MetadataValue> getMetadata() {
            return metadata;
        }

        public final List<? extends AssemblyInstance<T>> getChildInstances() {
            return childInstances;
        }

        public final String getTranslationFileUID() {
            return translationFileUID;
        }

        @Override
        public int hashCode()
        {
            return Objects.hash(childInstances, displayName, iterationId,
                    metadata, suppliedId, translationFileUID);
        }

        @Override
        public boolean equals(Object obj)
        {
            if (this == obj)
                return true;
            if (obj == null)
                return false;
            if (getClass() != obj.getClass())
                return false;
            @SuppressWarnings("unchecked")
            RevisionInfo<T> other = (RevisionInfo<T>) obj;
            return Objects.equals(childInstances, other.childInstances)
                    && Objects.equals(displayName, other.displayName) && Objects.equals(iterationId, other.iterationId)
                    && Objects.equals(metadata, other.metadata) && Objects.equals(suppliedId, other.suppliedId)
                    && Objects.equals(translationFileUID, other.translationFileUID);
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("RevisionInfo {\n");
            sb.append("  suppliedId: ").append(suppliedId).append("\n");
            sb.append("  iterationId: ").append(iterationId).append("\n");
            sb.append("  displayName: ").append(displayName).append("\n");
            sb.append("  translationFileUID: ").append(translationFileUID).append("\n");

            sb.append("  metadata: {\n");
            if (metadata != null && !metadata.isEmpty()) {
                for (Map.Entry<String, MetadataValue> entry : metadata.entrySet()) {
                    sb.append("    ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
                }
            } else {
                sb.append("    <empty>\n");
            }
            sb.append("  }\n");

            sb.append("  childInstances: ").append(childInstances != null ? childInstances.size() : 0).append(" items\n");
            if (childInstances != null) {
                for (AssemblyInstance<T> instance : childInstances) {
                    sb.append("    - ").append(instance).append("\n");
                }
            }

            sb.append("}");
            return sb.toString();
        }

    }

    // The attached bomline object.
	private final T attachedObject;
    // Product and Revision information;
    private final ItemInfo ItemInfo;
    private final RevisionInfo<T> revisionInfo;
   
    public BomlineInfo(final T attachedObject, final ItemInfo ItemInfo, final RevisionInfo<T> revisionInfo) 
    {
        this.attachedObject= attachedObject; 
        this.ItemInfo= ItemInfo;
        this.revisionInfo = revisionInfo;
    }

    public final T getAttachedObject() { 
    	return attachedObject;
    }
    
    public final ItemInfo getItemInfo() {
        return ItemInfo;
    }

    public final RevisionInfo<T> getRevisionInfo() {
        return revisionInfo;
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(attachedObject, ItemInfo, revisionInfo);
    }

    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        @SuppressWarnings("unchecked")
        BomlineInfo<T> other = (BomlineInfo<T>) obj;
        return Objects.equals(attachedObject, other.attachedObject) && 
        		Objects.equals(ItemInfo, other.ItemInfo) && 
				Objects.equals(revisionInfo, other.revisionInfo);
    }
    
    @Override
    public String toString() {
    	return ItemInfo + "/" + revisionInfo; 
    }
    public static class DefaultAssemblyInstance<T> extends AssemblyInstance<T> {
        private final T attachedObject;
        private final UUID productRevisionUUID;
        private final Matrix4d matrix;

        public DefaultAssemblyInstance(T attachedObject, Matrix4d matrix, UUID productRevisionUUID) {
            this.attachedObject = attachedObject;
            this.matrix = matrix;
            this.productRevisionUUID = productRevisionUUID;
        }

        @Override
        public T getAttachedObject() {
            return attachedObject;
        }

        @Override
        public UUID getProductRevisionUUID() {
            return productRevisionUUID;
        }

        @Override
        public Matrix4d getMatrix() {
            return matrix;
        }

        @Override
        public int hashCode() {
            return Objects.hash(attachedObject, productRevisionUUID, matrix);
        }

        @Override
        public String toString() {
            return "DefaultAssemblyInstance{" +
                    "attachedObject=" + attachedObject +
                    ", productRevisionUUID=" + productRevisionUUID +
                    ", matrix=" + matrix +
                    '}';
        }
    }

}