package ext.vertexvis.common.util;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Evaluates tiny templates that can contain:
 *
 *   • ${var}                       – simple substitution
 *   • $to_upper(<text>)            – upper-cases <text>
 *
 * <text> itself may contain more ${var} placeholders or literals
 * such as "/" or "-".
 *
 * Example:
 *   format("$to_upper(${name}/${title})-${revision}",
 *          Map.of("name","abc","title","part","revision","A"))
 *   -> "ABC/PART-A"
 */
public final class MiniFormatter {

    /* 1) ${var} placeholders */
    private static final Pattern VAR = Pattern.compile("\\$\\{([A-Za-z0-9_]+)}");

    /* 2) $to_upper( … ) function – note the non-greedy .*? so we handle nested vars */
    private static final Pattern TO_UPPER = Pattern.compile("\\$to_upper\\((.+?)\\)");

    public MiniFormatter() {}               // util class

    public static String format(String template, Map<String, ?> vars) {
        Objects.requireNonNull(template, "template must not be null");

        // ── Step 1: substitute ${var} everywhere ────────────────────────────────
        String substituted = substituteVars(template, vars);

        // ── Step 2: evaluate all $to_upper(…) occurrences ───────────────────────
        return replace(TO_UPPER, substituted, m ->
                m.group(1)                      // inner text
                 .toUpperCase()
        );
    }

    /* ---------------------------------------------------------------------- */

    /** Replace ${var} with map values (throws if a variable is missing). */
    private static String substituteVars(String input, Map<String, ?> vars) {
        return replace(VAR, input, m -> {
            String key = m.group(1);
            Object val = vars.get(key);
            if (val == null) {
                throw new IllegalArgumentException("No value supplied for variable '" + key + "'");
            }
            return val.toString();
        });
    }

    /** Generic regex replace that lets a lambda compute the replacement. */
    private static String replace(Pattern p,
                                  String in,
                                  java.util.function.Function<Matcher, String> mapper) {

        Matcher m = p.matcher(in);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(out,
                    Matcher.quoteReplacement(mapper.apply(m)));
        }
        m.appendTail(out);
        return out.toString();
    }
}
