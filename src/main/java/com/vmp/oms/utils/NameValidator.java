package com.vmp.oms.utils;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NameValidator {

    // Regex to match only Chinese characters (common CJK Unified Ideographs range)
    private static final String CHINESE_REGEX = "^[\\u4E00-\\u9FFF]+$";
    private static final Pattern CHINESE_PATTERN = Pattern.compile(CHINESE_REGEX);

    // Forbidden keywords
    private static final String[] FORBIDDEN_KEYWORDS = {"先生", "小姐", "女士"};

    /**
     * Validates a Chinese name string according to specific rules.
     *
     * Rules:
     * 1. Must contain only Chinese characters.
     * 2. Must not contain "先生", "小姐", or "女士".
     * 3. Length must be greater than 1.
     *
     * @param name The name string to validate.
     * @return True if the name is valid, false otherwise.
     */
    public static boolean isValidChineseName(String name) {
        // 1. Basic null or empty check
        if (name == null || name.trim().isEmpty()) {
            return false;
        }

        // Trim leading/trailing whitespace
        name = name.trim();

        // 2. Check name length (must be greater than 1)
        if (name.length() <= 1) {
            return false;
        }

        // 3. Check if it contains only Chinese characters
        Matcher matcher = CHINESE_PATTERN.matcher(name);
        if (!matcher.matches()) {
            return false;
        }

        // 4. Check for forbidden keywords
        for (String keyword : FORBIDDEN_KEYWORDS) {
            if (name.contains(keyword)) {
                return false;
            }
        }

        // If all checks pass
        return true;
    }
}
