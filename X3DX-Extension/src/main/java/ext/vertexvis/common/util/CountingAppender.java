package ext.vertexvis.common.util;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.config.plugins.PluginAttribute;
import org.apache.logging.log4j.core.config.plugins.PluginFactory;
import org.apache.logging.log4j.core.config.plugins.PluginElement;
import org.apache.logging.log4j.core.Filter;

import java.io.Serializable;

@Plugin(name = "CountingAppender", category = "Core", elementType = Appender.ELEMENT_TYPE)
public class CountingAppender extends AbstractAppender {

    private int warningCount = 0;
    private int errorCount = 0;
    private int exceptionCount = 0;

    protected CountingAppender(String name, Filter filter, Layout<? extends Serializable> layout, boolean ignoreExceptions, Property[] properties) {
        super(name, filter, layout, ignoreExceptions, properties);
    }

    @PluginFactory
    public static CountingAppender createAppender(
            @PluginAttribute("name") String name,
            @PluginElement("Filter") Filter filter,
            @PluginElement("Layout") Layout<? extends Serializable> layout) {
        return new CountingAppender(name, filter, layout, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
        Level level = event.getLevel();
        if (level == Level.WARN) {
            warningCount++;
        } else if (level == Level.ERROR || level == Level.FATAL) {
            errorCount++;
        }

        if (event.getThrown() != null) {
            exceptionCount++;
        }
    }

    public int getWarningCount() {
        return warningCount;
    }

    public int getErrorCount() {
        return errorCount;
    }

    public int getExceptionCount() {
        return exceptionCount;
    }

    public void reset() {
        warningCount = 0;
        errorCount = 0;
        exceptionCount = 0;
    }
}
