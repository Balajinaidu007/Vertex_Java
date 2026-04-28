package ext.vertexvis.bomexport.x3ds.utils;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A minimal Windchill-free replacement for
 * ext.vertexvis.bomexport.wc.utils.SimpleFormResult.
 *
 * You can adapt the enumerations or message structure to fit your own app.
 */
public class SimpleFormResult extends FormResult {

    /* ────────────────────────────────
       Constructors
       ──────────────────────────────── */

    public SimpleFormResult(ProcessingStatus processingStatus) {
        super(processingStatus);
    }

    public SimpleFormResult(ProcessingStatus processingStatus,
                            FeedbackMessage feedback) {
        super(processingStatus);
        super.addFeedbackMessage(feedback);
    }

    /**
     * Convenience helper that builds a {@link FeedbackMessage} for you,
     * using the JVM’s default locale.
     */
    public SimpleFormResult addFeedbackMessage(FeedbackType type,
                                               String message) {
        super.addFeedbackMessage(new FeedbackMessage(type,
                                                     Locale.getDefault(),
                                                     message,
                                                     null));
        return this;
    }

    /* ────────────────────────────────
       Serialization ID (optional)
       ──────────────────────────────── */

    @Serial
    private static final long serialVersionUID = 7436002449549720353L;
}

/* =========================================================================
   SUPPORTING CLASSES — Windchill-free stand-ins
   ========================================================================= */

/** Application-specific overall result of form processing. */
enum ProcessingStatus { OK, FAILED, PARTIAL_SUCCESS }

/** Severity of a feedback message (mirrors Windchill’s FeedbackType). */
enum FeedbackType { INFO, WARN, ERROR }

/**
 * Immutable feedback message object.
 * Expand fields as needed (e.g., a message key for i18n, parameters, etc.).
 */
record FeedbackMessage(
        FeedbackType type,
        Locale locale,
        String text,
        Object[] params) implements Serializable {}

/**
 * Windchill’s FormResult stores a status plus zero-or-more feedback messages.
 * This stripped-down version does just that.
 */
class FormResult implements Serializable {

    private final ProcessingStatus status;
    private final List<FeedbackMessage> feedbackMessages = new ArrayList<>();

    protected FormResult(ProcessingStatus status) {
        this.status = status;
    }

    public ProcessingStatus getStatus()            { return status; }
    public List<FeedbackMessage> getMessages()     { return feedbackMessages; }

    protected void addFeedbackMessage(FeedbackMessage msg) {
        feedbackMessages.add(msg);
    }

    @Serial
    private static final long serialVersionUID = 1L;
}
