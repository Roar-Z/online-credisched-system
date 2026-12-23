package com.course.util;

/** 全局常量（公共模块） */
public final class Constants {

    private Constants() {
    }

    /** 学生角色编码 */
    public static final String ROLE_STUDENT = "0";
    /** 教师角色编码 */
    public static final String ROLE_TEACHER = "1";
    /** 管理员角色编码：与教师端共用课程管理后台，按权限校验区分可操作范围 */
    public static final String ROLE_ADMIN = "2";

    /** 是否属于后台工作人员（教师或管理员），两者共用 /teacher/* 页面 */
    public static boolean isStaff(String role) {
        return ROLE_TEACHER.equals(role) || ROLE_ADMIN.equals(role);
    }

    /**
     * 搜索关键词清洗：全角转半角、压缩空白、去掉首尾常见标点。
     * 用户在中文输入法下常误带“·、’、，”等符号，例如“设计·”，
     * 清洗后再做 LIKE 查询，避免因为尾随标点导致搜不到。
     */
    public static String cleanKeyword(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\u3000') {
                ch = ' ';
            } else if (ch >= '\uFF01' && ch <= '\uFF5E') {
                ch = (char) (ch - 0xFEE0);
            }
            sb.append(ch);
        }
        s = sb.toString().replaceAll("\\s+", " ").trim();

        String punct = "\"'`‘’“”·,，.。、;；:：!！?？()（）[]【】{}<>《》/\\\\|~`@#$%^&*+=_-—";
        int start = 0;
        int end = s.length();
        while (start < end && punct.indexOf(s.charAt(start)) >= 0) {
            start++;
        }
        while (end > start && punct.indexOf(s.charAt(end - 1)) >= 0) {
            end--;
        }
        s = s.substring(start, end).trim();
        return s.length() > 50 ? s.substring(0, 50) : s;
    }

    /**
     * 课程编号规范化：全角转半角、去掉字母数字以外的符号、统一转大写。
     * 例如 "cs-0007"、"CS0007·"、"ｃｓ０００７" 都归一为 "CS0007"。
     * 这样大小写、特殊符号都不影响格式校验与查重（cs0007 与 CS0007 视为同一门课）。
     */
    public static String normalizeCourseId(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (ch >= '\uFF01' && ch <= '\uFF5E') {
                ch = (char) (ch - 0xFEE0); // 全角转半角
            }
            if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9')) {
                sb.append(Character.toUpperCase(ch));
            }
        }
        return sb.toString();
    }

    /** Session 中保存当前登录用户的键 */
    public static final String SESSION_USER = "loginUser";

    /** Session 中保存本次登录时间的键（用于个人信息展示最近一次登录） */
    public static final String LAST_LOGIN_TIME = "lastLoginTime";

    /** Session 中保存图形验证码文本的键（学生端、教师端共用） */
    public static final String CAPTCHA_CODE = "captchaCode";

    /** 培养要求最低学分：8 分。2 门 4 分难课（或 3 门课）即可修满，低于此值触发学分预警 */
    public static final int MIN_CREDITS = 8;

    /** 每学期修读学分上限：11 分。与下限构成 8–11 区间；5 门真实可选的最低门槛正好 11 分 */
    public static final int MAX_CREDITS = 11;

    /** 每学期选课门数上限：5 门 */
    public static final int MAX_COURSES_PER_TERM = 5;

    /** 选课列表服务端分页大小：每页条数，避免前端一次性加载全部课程 */
    public static final int COURSE_PAGE_SIZE = 8;

    /** Session 登录保护：连续密码失败次数、锁定截止时间戳、验证码错误次数 */
    public static final String LOGIN_FAIL_COUNT = "loginFailCount";
    public static final String LOGIN_LOCK_UNTIL = "loginLockUntil";
    public static final String CAPTCHA_FAIL_COUNT = "captchaFailCount";
    public static final int MAX_LOGIN_FAILS = 5;
    public static final int LOGIN_LOCK_MINUTES = 10;

    /** 操作日志类型：教师/管理员敏感操作 */
    public static final String LOG_ADD_COURSE = "ADD_COURSE";
    public static final String LOG_UPDATE_COURSE = "UPDATE_COURSE";
    public static final String LOG_UPDATE_LIMIT = "UPDATE_LIMIT";
    public static final String LOG_DELETE_COURSE = "DELETE_COURSE";
    /** 导出选课名单：含学生个人信息，属敏感操作，需审计 */
    public static final String LOG_EXPORT_ROSTER = "EXPORT_ROSTER";
    /** 管理员专属操作：维护账号（新增 / 编辑 / 重置密码）、导出全校选课汇总 */
    public static final String LOG_ADD_ACCOUNT = "ADD_ACCOUNT";
    public static final String LOG_UPDATE_ACCOUNT = "UPDATE_ACCOUNT";
    public static final String LOG_RESET_PASSWORD = "RESET_PASSWORD";
    /** 管理员移除学生账号（同步清理选课、班级归属与通知记录） */
    public static final String LOG_DELETE_ACCOUNT = "DELETE_ACCOUNT";
    public static final String LOG_EXPORT_ALL = "EXPORT_ALL";
    /** 管理员专属操作：发布 / 编辑 / 删除通知公告 */
    public static final String LOG_ADD_NOTICE = "ADD_NOTICE";
    public static final String LOG_UPDATE_NOTICE = "UPDATE_NOTICE";
    public static final String LOG_DELETE_NOTICE = "DELETE_NOTICE";
    /** 通知公告撤回 / 重新发布（管理员可撤回任意已发布公告，教师可撤回本人发送的班级通知） */
    public static final String LOG_RECALL_NOTICE = "RECALL_NOTICE";
    public static final String LOG_RESTORE_NOTICE = "RESTORE_NOTICE";
    /** 企业级后台扩展操作：系统设置、组织架构、通知模板、批量导入/重置、数据导出、改密 */
    public static final String LOG_UPDATE_SETTING = "UPDATE_SETTING";
    public static final String LOG_ADD_ORG = "ADD_ORG";
    public static final String LOG_UPDATE_ORG = "UPDATE_ORG";
    public static final String LOG_DELETE_ORG = "DELETE_ORG";
    public static final String LOG_ADD_TEMPLATE = "ADD_TEMPLATE";
    public static final String LOG_UPDATE_TEMPLATE = "UPDATE_TEMPLATE";
    public static final String LOG_DELETE_TEMPLATE = "DELETE_TEMPLATE";
    public static final String LOG_IMPORT_ACCOUNT = "IMPORT_ACCOUNT";
    public static final String LOG_BATCH_RESET = "BATCH_RESET";
    public static final String LOG_EXPORT_DATA = "EXPORT_DATA";
    public static final String LOG_CHANGE_PASSWORD = "CHANGE_PASSWORD";
    /** 教师向本人授课班级全体学生发送通知 */
    public static final String LOG_SEND_NOTICE = "SEND_NOTICE";

    /** request / session 中传递提示信息的键 */
    public static final String MSG = "msg";

    /** 提示信息类型：ok 表示成功，err 表示失败 */
    public static final String MSG_TYPE = "msgType";
}
