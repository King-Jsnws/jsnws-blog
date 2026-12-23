package com.vates.server.chat;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 生成默认头像：姓名首字 + 渐变底色，输出 SVG data URI，避免依赖外部图片服务。
 */
@Component
public class ChatAvatarUtil {

    private static final String[][] PALETTES = {
            {"#6366f1", "#a855f7"},
            {"#f472b6", "#db2777"},
            {"#22c55e", "#0d9488"},
            {"#f59e0b", "#ea580c"},
            {"#0ea5e9", "#2563eb"},
            {"#8b5cf6", "#6d28d9"}
    };

    public String generate(String name) {
        String label = initials(name);
        int index = Math.abs((name == null ? "" : name).hashCode()) % PALETTES.length;
        String from = PALETTES[index][0];
        String to = PALETTES[index][1];
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"96\" height=\"96\" viewBox=\"0 0 96 96\">"
                + "<defs><linearGradient id=\"g\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
                + "<stop offset=\"0\" stop-color=\"" + from + "\"/><stop offset=\"1\" stop-color=\"" + to + "\"/>"
                + "</linearGradient></defs>"
                + "<rect width=\"96\" height=\"96\" rx=\"28\" fill=\"url(#g)\"/>"
                + "<text x=\"48\" y=\"50\" text-anchor=\"middle\" dominant-baseline=\"middle\" "
                + "font-family=\"-apple-system,BlinkMacSystemFont,'PingFang SC','Microsoft YaHei',sans-serif\" "
                + "font-size=\"" + (label.length() > 1 ? 30 : 34) + "\" font-weight=\"600\" "
                + "fill=\"rgba(255,255,255,0.96)\">" + escape(label) + "</text></svg>";
        return "data:image/svg+xml;base64," + Base64.getEncoder()
                .encodeToString(svg.getBytes(StandardCharsets.UTF_8));
    }

    private String initials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "V";
        }
        String value = name.trim();
        int count = Character.codePointCount(value, 0, value.length());
        if (count == 1) {
            return value;
        }
        return value.substring(0, value.offsetByCodePoints(0, 2));
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
