package com.coffee.util;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

public class CharacterSafeUtil {

    private static final Pattern EMOJI_PATTERN = Pattern.compile(
            "[\\x{1F300}-\\x{1F5FF}" +
            "\\x{1F600}-\\x{1F64F}" +
            "\\x{1F680}-\\x{1F6FF}" +
            "\\x{1F700}-\\x{1F77F}" +
            "\\x{1F780}-\\x{1F7FF}" +
            "\\x{1F800}-\\x{1F8FF}" +
            "\\x{1F900}-\\x{1F9FF}" +
            "\\x{1FA00}-\\x{1FA6F}" +
            "\\x{1FA70}-\\x{1FAFF}" +
            "\\x{2600}-\\x{26FF}" +
            "\\x{2700}-\\x{27BF}" +
            "\\x{2300}-\\x{23FF}" +
            "\\x{2B50}\\x{2B55}" +
            "\\x{2934}\\x{2935}" +
            "\\x{25AA}-\\x{25AB}" +
            "\\x{25B6}\\x{25C0}" +
            "\\x{25FB}-\\x{25FE}" +
            "\\x{00A9}\\x{00AE}" +
            "\\x{2122}\\x{2139}" +
            "\\x{3030}\\x{303D}" +
            "\\x{200D}" +
            "\\x{FE0F}" +
            "\\x{20E3}" +
            "\\x{1F004}\\x{1F0CF}" +
            "\\x{1F170}-\\x{1F251}" +
            "\\x{1F000}-\\x{1F02F}]",
            Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE
    );

    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile(
            "[\\x{0000}-\\x{001F}" +
            "\\x{007F}-\\x{009F}" +
            "\\x{2028}\\x{2029}" +
            "\\x{FFF0}-\\x{FFFF}" +
            "\\x{FEFF}" +
            "\\x{061C}" +
            "\\x{200E}\\x{200F}" +
            "\\x{202A}-\\x{202E}" +
            "\\x{2060}-\\x{206F}]",
            Pattern.UNICODE_CASE
    );

    private static final Pattern CONTROL_CHAR_PATTERN = Pattern.compile(
            "[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]"
    );

    private CharacterSafeUtil() {
    }

    public static String sanitizeForPrinter(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        String result = input;

        result = EMOJI_PATTERN.matcher(result).replaceAll("[?]");

        result = SPECIAL_CHAR_PATTERN.matcher(result).replaceAll("");

        result = CONTROL_CHAR_PATTERN.matcher(result).replaceAll("");

        result = result.replaceAll("\r\n", "\n")
                .replaceAll("\r", "\n")
                .replaceAll("\t", "    ");

        return result;
    }

    public static String sanitizeForStorage(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        String result = input;

        result = CONTROL_CHAR_PATTERN.matcher(result).replaceAll("");

        result = SPECIAL_CHAR_PATTERN.matcher(result).replaceAll("");

        return result;
    }

    public static String safeConvert(String input, Charset targetCharset) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        try {
            byte[] bytes = input.getBytes(targetCharset);
            String converted = new String(bytes, targetCharset);

            if (!input.equals(converted)) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < input.length(); i++) {
                    char c = input.charAt(i);
                    String s = String.valueOf(c);
                    byte[] b = s.getBytes(targetCharset);
                    String roundTrip = new String(b, targetCharset);
                    if (s.equals(roundTrip)) {
                        sb.append(c);
                    } else {
                        sb.append('?');
                    }
                }
                return sb.toString();
            }

            return input;
        } catch (Exception e) {
            return replaceNonAscii(input);
        }
    }

    public static String safeConvertForLabelPrinter(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        String sanitized = sanitizeForPrinter(input);

        return safeConvert(sanitized, Charset.forName("GBK"));
    }

    private static String replaceNonAscii(String input) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c < 128 && c >= 32) {
                sb.append(c);
            } else if (c == '\n') {
                sb.append(c);
            } else if (c > 127) {
                sb.append(c);
            } else {
                sb.append('?');
            }
        }
        return sb.toString();
    }

    public static String truncate(String input, int maxLength) {
        if (input == null || input.length() <= maxLength) {
            return input;
        }
        return input.substring(0, maxLength);
    }

    public static String safeRemark(String remark, int maxLength) {
        if (remark == null || remark.isEmpty()) {
            return remark;
        }

        String result = sanitizeForStorage(remark);
        result = truncate(result, maxLength);
        return result;
    }

    public static boolean containsEmoji(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }
        return EMOJI_PATTERN.matcher(input).find();
    }
}
