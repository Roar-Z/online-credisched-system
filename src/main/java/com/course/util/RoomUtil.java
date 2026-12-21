package com.course.util;

/**
 * 教室名称规范化工具。
 * <p>
 * 教室过去由教师自由录入，同一间教室可能被写成 "教三-401"、"教三401"、"教三 401"、
 * "教三－401"（全角连接符）等多种形式。若按原字符串精确匹配，这些写法会被当成不同教室，
 * 导致教室占用冲突漏判。本工具把教室名折算成统一的比较键，忽略空白、连接符、全半角与大小写差异，
 * 只在"比较是否同一间教室"时使用，不改变数据库里保存和页面显示的原始写法。
 */
public final class RoomUtil {

    private RoomUtil() {
    }

    /**
     * 生成教室名的规范化比较键。
     * 处理规则：全角 ASCII 转半角、全角空格转普通空格、丢弃所有空白与常见连接符/分隔符、字母转小写。
     * 例如 "教三-401"、"教三401"、"教三 401"、"教三－401" 均得到 "教三401"。
     */
    public static String normalize(String location) {
        if (location == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < location.length(); i++) {
            char c = location.charAt(i);
            if (c >= 0xFF01 && c <= 0xFF5E) {
                c = (char) (c - 0xFEE0); // 全角 ASCII → 半角
            }
            if (c == 0x3000) {
                c = ' '; // 全角空格
            }
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n'
                    || c == '-' || c == '_' || c == '—' || c == '–' || c == '－'
                    || c == '/' || c == '／' || c == '.' || c == '。' || c == '#') {
                continue; // 忽略空白与分隔符
            }
            sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }

    /** 两个教室名是否指向同一间教室 */
    public static boolean sameRoom(String a, String b) {
        String ka = normalize(a);
        String kb = normalize(b);
        return !ka.isEmpty() && ka.equals(kb);
    }
}
