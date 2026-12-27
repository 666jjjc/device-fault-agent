package com.dms.faultagent.retrieval;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 面向设备编号、型号和中文故障描述的轻量分词：英文数字整词 + 汉字单字与二字组。
 */
public final class TextTokenizer {

    private static final Pattern LATIN = Pattern.compile("[A-Za-z0-9][A-Za-z0-9\\-_.]*");
    private static final Pattern HAN = Pattern.compile("[\\u4e00-\\u9fff]+");

    private TextTokenizer() {
    }

    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return tokens;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        Matcher latin = LATIN.matcher(normalized);
        while (latin.find()) {
            tokens.add(latin.group());
        }
        Matcher han = HAN.matcher(text);
        while (han.find()) {
            String span = han.group();
            for (int i = 0; i < span.length(); i++) {
                tokens.add(span.substring(i, i + 1));
                if (i + 1 < span.length()) {
                    tokens.add(span.substring(i, i + 2));
                }
            }
        }
        return tokens;
    }
}
