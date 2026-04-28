package ext.vertexvis.common.util;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StringUtils
{

    public static interface ITokenValue<T>
    {
        public String getTokenValue(T srcObject, String token);
    }

    public static <T> String ReplaceTokens(T srcObject, String patternString, String formatString,
            ITokenValue<T> tokenValueCB)
    {
        StringBuffer stringBuffer = new StringBuffer();
        // "\\$\\{(.+?)\\}"

        // If we have a pattern and format string (and the callback),
        if (patternString != null && formatString != null && tokenValueCB != null) {
            // create a pattern and match on the string.
            Pattern pattern = Pattern.compile(patternString);
            Matcher matcher = pattern.matcher(formatString);

            // While we have a match,
            while (matcher.find() && matcher.group(1) != null && !matcher.group(1).isBlank()) {
                // replace the matched with the value from the callback.
                var tokenValue = tokenValueCB.getTokenValue(srcObject, matcher.group(1));
                // If we have a token string with backslashes, we need to escape them.
                // var doubleBackslashed= tokenValue != null ? tokenValue.replaceAll("\\\\",
                // "\\\\\\\\") : "";
                // matcher.appendReplacement(stringBuffer, doubleBackslashed);
                var quotedValue = tokenValue != null ? Matcher.quoteReplacement(tokenValue) : "";
                matcher.appendReplacement(stringBuffer, quotedValue);
            }

            // Put any remainder to the buffer.
            matcher.appendTail(stringBuffer);
        }

        // Return the built string.
        return stringBuffer.toString();
    }

    public static String GetFileSizeString(double fileSize)
    {
        final String[] sizePrefix = { "bytes", "KB", "MB", "GB", "TB" };
        final double sizeLimit = 1500;

        // While the size is greater then sizeLimit.
        int prefixSelection = 0;
        for (; prefixSelection < sizePrefix.length - 1 && fileSize > sizeLimit; prefixSelection++) {
            fileSize /= 1024;
        }

        // Return the size with the proper prefix.
        return prefixSelection == 0 ? String.format("%.0f %s", fileSize, sizePrefix[prefixSelection])
                : String.format("%.1f%s", fileSize, sizePrefix[prefixSelection]);
    }

    public static String GetDurationString(Duration duration)
    {
        var elements = new ArrayList<String>();

        // Do we have days or hours in the duration?
        if (duration.toDaysPart() != 0) {
            elements.add(String.format("%dd", duration.toDaysPart()));
        }
        // If we have some output or hours
        if (!elements.isEmpty() || duration.toHoursPart() != 0) {
            elements.add(String.format("%dh", duration.toHoursPart()));
        }
        // If we have some output or minutes
        if (!elements.isEmpty() || duration.toMinutesPart() != 0) {
            elements.add(String.format("%dm", duration.toMinutesPart()));
        }
        // If we are less than 2 elements...
        if (elements.size() < 2) {
            elements.add(String.format("%ds", duration.toSecondsPart()));
        }
        // If we are less than 2 elements...
        var mills = duration.toNanosPart() / 1000000;
        if (elements.size() < 2) {
            elements.add(String.format("%dms", mills));
        }
        // If we are less than 2 elements...
        var micros = duration.toNanosPart() / 1000 - mills * 1000;
        if (elements.size() < 2) {
            elements.add(String.format("%dus", micros));
        }

        // Build the resulting output
        return String.join(" ", elements);
    }

    // This test for equality even of null objects.
    public static boolean isEqual(String left, String right)
    {
        return left == right || (left != null && left.equals(right));
    }
    
    public static String getStackTraceAsString(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);

        // Print the stack to the writer.
        throwable.printStackTrace(pw);
        // We should now have the formated stack
        return sw.toString();
    }    
}
