package ext.vertexvis.common.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ext.vertexvis.common.util.StringUtils.ITokenValue;
//import wt.Product.WTProduct;
//import wt.util.WTException;
import ext.vertexvis.ebom.Item;

public class TokenProcessor
{
	private static final Logger logger = LogManager.getLogger(TokenProcessor.class.getName());


    public static final String ENV_REPLACE_PATTERN = "\\#\\{(.+?)\\}";
    public static final String BOMLINE_REPLACE_PATTERN = "\\$\\{(.+?)\\}";
    public static final String DATE_REPLACE_PATTERN = "\\%\\{(.+?)\\}";
    //public static final String FUNCTION_REPLACE_PATTERN = "\\$([a-z_]+?)(\\()";
    public static final String FUNCTION_REPLACE_PATTERN = "\\$([a-zA-Z_][a-zA-Z_0-9]*?)\\(";

    protected ITokenValue<Item> bomlineValueCB;

    public TokenProcessor(ITokenValue<Item> bomlineValueCB) {
        this.bomlineValueCB = bomlineValueCB;
    }

    public String getFormatedString(String formatString, Item bomline) 
    {
    	logger.info("formatString------------->"+formatString);
        var functionFormated = getFormatedFunctionString(formatString, bomline);
        logger.info("functionFormated------------->"+functionFormated);
        var envFormated = getFormatedEnvString(functionFormated);
        logger.info("envFormated------------->"+envFormated);
        var timeFormated = getFormatedDateString(LocalDateTime.now(), envFormated);
        logger.info("timeFormated------------->"+timeFormated);
        return getFormatedBomlineString(bomline, timeFormated);
    }

    private static int getEndIndex(String paramString, int startIndex)
    {
        // loop until we haven't run out of a string and we haven't found the matching
        // character.
        for (int stack = 0, i = startIndex; i >= 0 && i < paramString.length(); i++) {
            var charAt = paramString.charAt(i);
            stack += charAt == '(' ? 1 : charAt == ')' ? -1 : 0;
            if (stack == 0) {
                return i + 1;
            }
        }
        // No match found...
        return -1;
    }

    private static String applyFunction(String functionName, String paramData)
    {
        try {
            switch (functionName) {
            case "to_upper":
                return paramData.toUpperCase();
            case "to_lower":
                return paramData.toLowerCase();
            case "url_encode":
                return URLEncoder.encode(paramData, StandardCharsets.UTF_8.toString());
            case "get_env":
                return System.getenv().getOrDefault(paramData, "");
            case "format_datetime":
                return LocalDateTime.now().format(DateTimeFormatter.ofPattern(paramData));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

   /* private String getFormatedFunctionString(String formatString, Item bomline)
    {
        StringBuffer stringBuffer = new StringBuffer();

        Pattern pattern = Pattern.compile(FUNCTION_REPLACE_PATTERN);
        Matcher matcher = pattern.matcher(formatString);
        logger.debug("getFormatedFunctionString ::"+formatString);
        int start = 0;
        while (matcher.find(start)) {
        	logger.debug("inside While ::");
        	logger.debug("start ::"+start);
        	logger.debug("matcher.start() ::"+matcher.start());
        	logger.debug("substring ::"+formatString.substring(start, matcher.start()));
            // Add the data up to the function.
            stringBuffer.append(formatString.substring(start, matcher.start()));

            // We should at least start here next.
            start = matcher.start();

            int startIndex = matcher.start(2);
            logger.debug("startIndex ::"+startIndex);
            int endIndex = getEndIndex(formatString, startIndex);
            if (startIndex + 1 < endIndex) {
                var functionName = matcher.group(1);
                var paramData = formatString.substring(startIndex + 1, endIndex - 1);
                // Call out top level format function to process any embedded data.
                var formattedParamData = getFormatedString(paramData, bomline);

                var functionData = applyFunction(functionName, formattedParamData);
                if (functionData != null) {
                    stringBuffer.append(functionData);
                } else {
                    // Bad function name?, just copy all the data
                    stringBuffer.append(formatString.substring(start, endIndex));
                }
                start = endIndex;
            } else {
                break;
            }
        }

        stringBuffer.append(formatString.substring(start)); 
       
        // Add the remainder to the buffer and return the result.
        logger.debug("stringBuffer ::"+stringBuffer);
        return stringBuffer.toString();
    }*/
    private String getFormatedFunctionString(String formatString, Item bomline) {
        StringBuilder sb = new StringBuilder();
        Pattern pattern = Pattern.compile(FUNCTION_REPLACE_PATTERN);
        Matcher matcher = pattern.matcher(formatString);

        int start = 0;
        while (matcher.find(start)) {
            sb.append(formatString, start, matcher.start());

            int openParenIndex = matcher.end() - 1;  // index of '('
            int closeParenIndex = getEndIndex(formatString, openParenIndex);

            if (closeParenIndex < 0) {
                // No matching closing parenthesis, copy the rest and exit
                sb.append(formatString.substring(matcher.start()));
                return sb.toString();
            }

            String functionName = matcher.group(1); // only one group now
            String paramData = formatString.substring(openParenIndex + 1, closeParenIndex - 1);

            String formattedParamData = getFormatedString(paramData, bomline);
            String result = applyFunction(functionName, formattedParamData);

            sb.append(result != null ? result : formatString.substring(matcher.start(), closeParenIndex));
            start = closeParenIndex;
        }

        // Add any remaining text after last match
        sb.append(formatString.substring(start));
        return sb.toString();
    }


    private String getFormatedEnvString(String formatString)
    {
        // We use this to return the formated environment value for the given token.
        var tokensValueCB = new StringUtils.ITokenValue<Map<String, String>>() {
            @Override
            public String getTokenValue(Map<String, String> env, String token)
            {
                return env.getOrDefault(token, "");
            }
        };

        // Use the ReplaceTokens to process any date patterns in the string.
        return StringUtils.ReplaceTokens(System.getenv(), ENV_REPLACE_PATTERN, formatString, tokensValueCB);
    }

    private String getFormatedBomlineString(Item bomline, String formatString) 
    {
        if (bomline != null && bomlineValueCB != null) {
            // Use the ReplaceTokens to process any bomline patterns in the string.
        	
//        	logger.debug("TockenProcessor.formatString"+formatString);
//        	logger.debug("TockenProcessor.bomlineValueCB"+bomlineValueCB);
//        	logger.debug("TockenProcessor.getFormatedBomlineString.return"+StringUtils.ReplaceTokens(bomline, BOMLINE_REPLACE_PATTERN, formatString, bomlineValueCB));
        	
            return StringUtils.ReplaceTokens(bomline, BOMLINE_REPLACE_PATTERN, formatString, bomlineValueCB);
        }
        return formatString;
    }

    private String getFormatedDateString(LocalDateTime timeNow, String formatString)
    {
        // We use this to return the formated time value for the given token.
        var tokensValueCB = new StringUtils.ITokenValue<LocalDateTime>() {
            @Override
            public String getTokenValue(LocalDateTime timeNow, String token)
            {
                var formatter = DateTimeFormatter.ofPattern(token);
                return timeNow.format(formatter);
            }
        };

        // Use the ReplaceTokens to process any date patterns in the string.
        return StringUtils.ReplaceTokens(timeNow, DATE_REPLACE_PATTERN, formatString, tokensValueCB);
    }

}
