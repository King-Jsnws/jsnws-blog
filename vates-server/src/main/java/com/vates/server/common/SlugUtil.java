package com.vates.server.common;

import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;

import java.util.Locale;

/**
 * 文章 slug 生成：统一为小写英文短路径，只含 a-z、0-9 与连字符。
 * 手填 slug 原样规范化；留空时把中文标题转成无声调拼音，英文与数字原样保留。
 */
public final class SlugUtil {

    /** 与 article.slug 字段长度保持一致 */
    private static final int MAX_LENGTH = 180;

    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = new HanyuPinyinOutputFormat();

    static {
        PINYIN_FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        PINYIN_FORMAT.setVCharType(HanyuPinyinVCharType.WITH_V);
    }

    private SlugUtil() {
    }

    /** 按标题生成 slug：中文转拼音，英文数字保留，其他字符作为分隔 */
    public static String fromTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            return "post";
        }
        StringBuilder sb = new StringBuilder(title.length() * 2);
        for (int i = 0; i < title.length(); i++) {
            char c = title.charAt(i);
            if (c < 128) {
                if (Character.isLetterOrDigit(c)) {
                    sb.append(Character.toLowerCase(c));
                } else {
                    sb.append('-');
                }
                continue;
            }
            if (Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN) {
                try {
                    String[] pinyin = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (pinyin != null && pinyin.length > 0 && pinyin[0] != null && !pinyin[0].isEmpty()) {
                        // 每个汉字单独成段，避免整句中文粘成一个超长单词
                        sb.append(pinyin[0]).append('-');
                    } else {
                        sb.append('-');
                    }
                } catch (BadHanyuPinyinOutputFormatCombination e) {
                    sb.append('-');
                }
            } else {
                sb.append('-');
            }
        }
        String slug = collapse(sb.toString());
        return ensureNonNumeric(truncate(slug.isEmpty() ? "post" : slug));
    }

    /**
     * 规范化后台手填 slug；包含非法字符时返回 null，由调用方提示。
     * 允许大小写、空格与连续连字符，最终统一成小写短路径。
     */
    public static String fromManual(String raw) {
        if (raw == null) {
            return null;
        }
        String slug = raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "-");
        slug = slug.replaceAll("-{2,}", "-").replaceAll("^-+|-+$", "");
        if (slug.isEmpty() || !slug.matches("[a-z0-9-]+")) {
            return null;
        }
        return ensureNonNumeric(truncate(slug));
    }

    private static String collapse(String value) {
        String slug = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        return slug.replaceAll("-{2,}", "-").replaceAll("^-+|-+$", "");
    }

    /** 纯数字 slug 会与旧的 /article/{id} 数字地址冲突，统一加 p- 前缀 */
    private static String ensureNonNumeric(String slug) {
        return slug.matches("\\d+") ? "p-" + slug : slug;
    }

    private static String truncate(String slug) {
        if (slug.length() <= MAX_LENGTH) {
            return slug;
        }
        String cut = slug.substring(0, MAX_LENGTH);
        int lastHyphen = cut.lastIndexOf('-');
        if (lastHyphen > MAX_LENGTH / 2) {
            cut = cut.substring(0, lastHyphen);
        }
        return cut.replaceAll("-+$", "");
    }
}
