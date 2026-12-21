package com.course.util;

/**
 * 企业级密码策略（前后端唯一规则来源，需与前端 JS 的 checkPasswordStrength 保持一致）。
 *
 * 规则：
 *   1. 长度 8-20 位；
 *   2. 至少包含大写字母、小写字母、数字、特殊字符中的任意 3 类；
 *   3. 不能包含空格；
 *   4. 在设置/重置场景中，不能与登录账号相同（由调用方传入账号校验）。
 *
 * 特殊字符：!@#$%^&*()-_=+[]{};:'",.<>/?\\|`~ 等常见 ASCII 标点。
 */
public final class PasswordPolicy {

    public static final int MIN_LEN = 8;
    public static final int MAX_LEN = 20;

    /** 系统统一初始密码（符合上述规则：大写+小写+数字） */
    public static final String INIT_PASSWORD = "Gk123456";

    private PasswordPolicy() {}

    /**
     * 校验密码强度。
     *
     * @param pwd      待校验密码
     * @param username 登录账号，可传 null；非 null 时额外校验密码不能等于账号
     * @return 通过返回 null，否则返回中文错误提示
     */
    public static String validate(String pwd, String username) {
        if (pwd == null || pwd.isEmpty()) {
            return "请输入密码";
        }
        if (pwd.length() < MIN_LEN || pwd.length() > MAX_LEN) {
            return "密码长度需为 " + MIN_LEN + "-" + MAX_LEN + " 位";
        }
        if (pwd.matches(".*\\s+.*")) {
            return "密码不能包含空格";
        }
        int kinds = 0;
        if (pwd.matches(".*[A-Z].*")) { kinds++; }
        if (pwd.matches(".*[a-z].*")) { kinds++; }
        if (pwd.matches(".*[0-9].*")) { kinds++; }
        if (pwd.matches(".*[^A-Za-z0-9].*")) { kinds++; }
        if (kinds < 3) {
            return "密码需包含大写字母、小写字母、数字、特殊字符中的至少 3 类";
        }
        if (username != null && !username.trim().isEmpty()
                && pwd.equalsIgnoreCase(username.trim())) {
            return "密码不能与登录账号相同";
        }
        return null;
    }

    /** 供前端展示的规则说明文案 */
    public static String ruleText() {
        return MIN_LEN + "-" + MAX_LEN + " 位，且包含大写字母、小写字母、数字、特殊字符中的至少 3 类";
    }
}
