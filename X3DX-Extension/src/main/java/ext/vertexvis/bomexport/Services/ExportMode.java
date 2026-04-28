package ext.vertexvis.bomexport.Services;

/**
 * Represents the different modes of operation for an export process.
 * <p>
 * This enum defines various export modes, each representing a distinct
 * operation or configuration for how the export is performed. The modes
 * help control the behavior of the export process, including whether it's
 * a dry run, delayed, or a combination of both.
 * </p>
 * <p>
 * The available modes include:
 * <ul>
 *     <li>{@link #NORMAL}: The standard export operation.</li>
 *     <li>{@link #DRY_RUN}: A simulation of the export process without making any actual changes.</li>
 *     <li>{@link #DELAYED}: The export operation that is delayed before execution.</li>
 * </ul>
 * </p>
 */
public enum ExportMode {
    NORMAL("Normal"),
    DRY_RUN("Dry Run"),
    DELAYED("Delayed");

    private final String displayName;

    ExportMode(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}