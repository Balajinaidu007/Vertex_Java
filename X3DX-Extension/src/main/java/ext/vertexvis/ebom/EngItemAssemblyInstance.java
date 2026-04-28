package ext.vertexvis.ebom;

import java.util.Objects;
import java.util.UUID;

import com.vertexvis.plm.client.model.Matrix4d;

import ext.vertexvis.bomexport.x3ds.utils.BomlineInfo.AssemblyInstance;


/**
 * A specialization of {@link AssemblyInstance} that captures the Windchill 
 * part and its associated transformation matrix. This class also associates 
 * the PartRevision UUID to uniquely identify the part revision.
 * <p>
 * <strong>Important:</strong> The {@code hashCode} method only considers the 
 * {@code partRevisionUUID} and {@code transform}. Any other fields, such as 
 * the attached {@link WTPart}, are intentionally excluded from the hash to 
 * ensure consistency based solely on the logical identity and position.
 */
public class EngItemAssemblyInstance extends AssemblyInstance<Item> {

    /** The associated Windchill part for this instance. */
    private final Item bomline;

    /** The UUID representing the unique PartRevision. */
    private final UUID partRevisionUUID;

    /** The transformation matrix for the occurrence in the assembly. */
    private final Matrix4d transform;    

    /**
     * Creates a new {@code WTPartAssemblyInstance}.
     *
     * @param bomline The attached {@link WTPart} object.
     * @param partRevisionUUID The UUID of the part revision.
     * @param transform The transformation matrix representing the occurrence's position.
     */
    public EngItemAssemblyInstance(Item bomline, UUID partRevisionUUID, Matrix4d transform) {
        this.bomline = bomline;
        this.partRevisionUUID = partRevisionUUID;
        this.transform = transform;
    }

    /**
     * Returns the attached {@link WTPart} object.
     *
     * @return the attached {@code WTPart}.
     */
    @Override
    public Item getAttachedObject() {
        return bomline;
    }

    /**
     * Returns the UUID of the part revision.
     *
     * @return the part revision UUID.
     */
    public UUID getPartRevisionUUID() {
        return partRevisionUUID;
    }

    /**
     * Returns the transformation matrix representing the occurrence's position.
     *
     * @return the transformation matrix.
     */
    @Override
    public Matrix4d getMatrix() {
        return transform;
    }

    /**
     * Compares this instance to another object for equality.
     * <p>
     * Two {@code WTPartAssemblyInstance} objects are considered equal if and only if
     * both their {@link #getPartRevisionUUID()} and {@link #getMatrix()} fields are equal.
     * <p>
     * The attached BOM line object ({@link #getAttachedObject()}) is intentionally ignored
     * when checking equality.
     *
     * @param obj the object to compare with.
     * @return {@code true} if the specified object is equal to this instance, {@code false} otherwise.
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        EngItemAssemblyInstance other = (EngItemAssemblyInstance) obj;
        return Objects.equals(partRevisionUUID, other.partRevisionUUID) &&
               Objects.equals(transform, other.transform);
    }

    /**
     * Returns a hash code value for the object.
     * <p>
     * Only the {@code partRevisionUUID} and {@code transform} are considered 
     * when computing the hash code. The attached {@code WTPart} is ignored.
     *
     * @return a hash code value for this instance.
     */
    @Override
    public int hashCode() {
        return Objects.hash(partRevisionUUID, transform);
    }

	@Override
	public UUID getProductRevisionUUID() {
		// TODO Auto-generated method stub
		return null;
	}
}
