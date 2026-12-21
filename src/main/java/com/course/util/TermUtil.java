package com.course.util;

import java.util.Calendar;

/**
 * 学期工具类（公共模块）
 * <p>
 * 按服务器当前日期推算当前学年学期，供后端统一注入到页面。
 * 规则与其它页面原有逻辑保持一致：
 * 9 月及以后为「本年-次年 学年 · 第一学期」，否则为「上年-本年 学年 · 第二学期」。
 * 学期属于业务数据，由服务端计算，不接受前端传参，避免被篡改。
 */
public final class TermUtil {

    private TermUtil() {
    }

    /** 返回当前学年学期，例如「2026-2027 学年 · 第一学期」 */
    public static String currentTerm() {
        Calendar cal = Calendar.getInstance();
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;
        return month >= 9
                ? (year + "-" + (year + 1) + " 学年 · 第一学期")
                : ((year - 1) + "-" + year + " 学年 · 第二学期");
    }
}
