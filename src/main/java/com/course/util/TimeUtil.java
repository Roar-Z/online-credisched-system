package com.course.util;

import com.course.entity.CourseSchedule;

import java.util.List;

/**
 * 上课时间工具类（公共模块）
 * <p>
 * 新模型：每次课存 星期(1~5) + 开始时间 HH:mm + 结束时间 HH:mm + 地点（course_schedule 表）。
 * 旧模型：time_1 / time_2 两位编码（十位周一~周五，个位五个时段），保留用于兼容旧数据与冗余列。
 * 本类提供新模型的时间校验、格式化、重叠判断，以及旧编码与新时间的互转。
 */
public final class TimeUtil {

    private static final String[] WEEK = {"", "一", "二", "三", "四", "五"};

    /** 五个标准时段（旧编码个位 1~5 对应的起止时间） */
    private static final String[][] PERIOD_STD = {
            {"08:05", "09:50"},
            {"10:15", "12:00"},
            {"13:35", "15:20"},
            {"15:45", "17:30"},
            {"18:30", "20:45"}
    };

    /** 旧编码节次对应的完整时间范围 */
    private static final String[] PERIOD = {
            "",
            "08:05-09:50",
            "10:15-12:00",
            "13:35-15:20",
            "15:45-17:30",
            "18:30-20:45"
    };

    /** 每次上课时长限制（分钟）：30 分钟 ~ 5 小时；作息范围 08:00 ~ 21:30 */
    public static final int MIN_DURATION_MINUTES = 30;
    public static final int MAX_DURATION_MINUTES = 300;
    public static final int DAY_START_MINUTES = 8 * 60;
    public static final int DAY_END_MINUTES = 21 * 60 + 30;
    /** 每门课每周最多上课次数（周一至周五、每天最多 2 次） */
    public static final int MAX_WEEKLY_SESSIONS = 10;

    private TimeUtil() {
    }

    /** 星期中文："周一"…"周五"；非法返回 "—" */
    public static String dayText(int day) {
        if (day < 1 || day > 5) {
            return "—";
        }
        return "周" + WEEK[day];
    }

    /** 将两位旧编码转为可读文字，例如 "23" → "周二 13:35-15:20" */
    public static String format(String code) {
        if (code == null || code.length() != 2) {
            return "—";
        }
        try {
            int day = Character.getNumericValue(code.charAt(0));
            int period = Character.getNumericValue(code.charAt(1));
            if (day < 1 || day > 5 || period < 1 || period > 5) {
                return "—";
            }
            return "周" + WEEK[day] + " " + PERIOD[period];
        } catch (Exception e) {
            return "—";
        }
    }

    /** 将两次旧编码时间拼成完整描述，例如 "周一 08:05-09:50  ·  周三 13:35-15:20"（兼容旧数据兜底） */
    public static String formatBoth(String time1, String time2) {
        return format(time1) + "  ·  " + format(time2);
    }

    /** 判断两个旧编码是否冲突（保留给旧调用，新代码请用 isOverlap / isConflict） */
    public static boolean isConflict(String a1, String a2, String b1, String b2) {
        if (a1 == null || a2 == null || b1 == null || b2 == null) {
            return false;
        }
        return a1.equals(b1) || a1.equals(b2) || a2.equals(b1) || a2.equals(b2);
    }

    // ================= 新模型（自定义起止时间） =================

    /** 校验 HH:mm 格式（两位小时:两位分钟） */
    public static boolean isValidClock(String t) {
        if (t == null || t.length() != 5 || t.charAt(2) != ':') {
            return false;
        }
        try {
            int h = Integer.parseInt(t.substring(0, 2));
            int m = Integer.parseInt(t.substring(3, 5));
            return h >= 0 && h <= 23 && m >= 0 && m <= 59;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** 把 "8:05" 这类输入规范成 "08:05"；非法返回 null */
    public static String normalizeClock(String t) {
        if (t == null) {
            return null;
        }
        String s = t.trim();
        if (s.length() == 4 && s.charAt(1) == ':') {
            s = "0" + s;
        }
        return isValidClock(s) ? s : null;
    }

    /** HH:mm 转当天分钟数；非法返回 -1 */
    public static int minuteOfDay(String t) {
        if (!isValidClock(t)) {
            return -1;
        }
        return Integer.parseInt(t.substring(0, 2)) * 60 + Integer.parseInt(t.substring(3, 5));
    }

    /**
     * 根据开始时间判断落在第几大节（1~5），供学生课表网格排布使用。
     * 划分边界取标准时段的开始时间：08:05 / 10:15 / 13:35 / 15:45 / 18:30。
     */
    public static int periodOfStart(String startTime) {
        int m = minuteOfDay(startTime);
        if (m < 0) {
            return 1;
        }
        if (m < minuteOfDay("10:15")) {
            return 1;
        }
        if (m < minuteOfDay("13:35")) {
            return 2;
        }
        if (m < minuteOfDay("15:45")) {
            return 3;
        }
        if (m < minuteOfDay("18:30")) {
            return 4;
        }
        return 5;
    }

    /** 旧编码兼容：按星期 + 开始时间生成两位旧编码（十位周几，个位最近的大节） */
    public static String legacyCode(int day, String startTime) {
        if (day < 1 || day > 5) {
            day = 1;
        }
        return String.valueOf(day) + periodOfStart(startTime);
    }

    /** 由旧编码还原一条安排（旧数据兜底 / 未迁移时使用） */
    public static CourseSchedule scheduleFromCode(String code, String location, int seq) {
        if (code == null || code.length() != 2) {
            return null;
        }
        try {
            int day = Character.getNumericValue(code.charAt(0));
            int period = Character.getNumericValue(code.charAt(1));
            if (day < 1 || day > 5 || period < 1 || period > 5) {
                return null;
            }
            return new CourseSchedule(seq, day, PERIOD_STD[period - 1][0], PERIOD_STD[period - 1][1], location);
        } catch (Exception e) {
            return null;
        }
    }

    /** 该次课折算的课时数（按 45 分钟 1 节四舍五入，至少 1 节），例如 08:05-09:50 → 2 节 */
    public static int periodCount(String startTime, String endTime) {
        int s = minuteOfDay(startTime);
        int e = minuteOfDay(endTime);
        if (s < 0 || e <= s) {
            return 1;
        }
        return Math.max(1, (int) Math.round((e - s) / 45.0));
    }

    /** 同一天且时间段有重叠（含首尾相接视为不冲突：一段结束时间等于另一段开始时间不算重叠） */
    public static boolean isOverlap(CourseSchedule a, CourseSchedule b) {
        if (a == null || b == null || a.getDayOfWeek() != b.getDayOfWeek()) {
            return false;
        }
        int as = minuteOfDay(a.getStartTime());
        int ae = minuteOfDay(a.getEndTime());
        int bs = minuteOfDay(b.getStartTime());
        int be = minuteOfDay(b.getEndTime());
        if (as < 0 || ae < 0 || bs < 0 || be < 0) {
            return false;
        }
        return as < be && bs < ae;
    }

    /** 两组安排是否存在任意一次时间重叠 */
    public static boolean isConflict(List<CourseSchedule> a, List<CourseSchedule> b) {
        if (a == null || b == null) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            for (int j = 0; j < b.size(); j++) {
                if (isOverlap(a.get(i), b.get(j))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 一整门课的时间描述，例如 "周一 08:05-09:50 / 周三 15:45-17:30" */
    public static String formatSchedules(List<CourseSchedule> list) {
        if (list == null || list.isEmpty()) {
            return "—";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(" / ");
            }
            sb.append(list.get(i).getText());
        }
        return sb.toString();
    }

    /** 判断旧编码对应的两位数字是否合法 */
    public static boolean isValidTimeCode(String code) {
        if (code == null || code.length() != 2) {
            return false;
        }
        int day = Character.getNumericValue(code.charAt(0));
        int period = Character.getNumericValue(code.charAt(1));
        return day >= 1 && day <= 5 && period >= 1 && period <= 5;
    }
}
