package ext.vertexvis.common.util;

import java.util.Objects;

/**
 * Implements a "pair" class
 * 
 * @param <L> The left object type
 * @param <R> The right object type
 * @unpublished
 */
public class Pair<L, R>
{
    /** Holds onto the left side of the pair */
    private L left;

    /** Holds onto the right side of the pair */
    private R right;

    /**
     * Ctor
     * 
     * @param left  the left object
     * @param right the right object
     * @unpublished
     */
    public Pair(L left, R right) {
        this.left = left;
        this.right = right;
    }

    /**
     * Gets the value of the left object
     * 
     * @return left object
     * @unpublished
     */
    public L getLeft()
    {
        return left;
    }

    /**
     * Gets the value of the right object
     * 
     * @return right object
     * @unpublished
     */
    public R getRight()
    {
        return right;
    }

    /**
     * Updates the left value with a new value
     * 
     * @param newValue new value for left
     * @unpublished
     */
    public void left(L newValue)
    {
        left = newValue;
    }

    /**
     * Updates the right value with a new value
     * 
     * @param newValue new value for right
     * @unpublished
     */
    public void right(R newValue)
    {
        right = newValue;
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(left, right);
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
        Pair<L, R> other = ((Pair<L, R>) obj);
        return Objects.equals(left, other.left) && Objects.equals(right, other.right);
    }

    @Override
    public String toString()
    {
        return "Pair [left=" + left + ", right=" + right + "]";
    }
}
