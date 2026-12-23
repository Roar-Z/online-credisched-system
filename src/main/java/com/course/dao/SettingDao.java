package com.course.dao;

import com.course.entity.SystemSetting;
import com.course.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * 系统设置数据访问层（system_setting 表，单行配置，不改动任何原有表）
 */
public class SettingDao {

    /** 系统默认值（供「恢复默认值」与首次初始化共用，保持单一来源） */
    public static SystemSetting defaults() {
        SystemSetting s = new SystemSetting();
        s.setElectiveOpen(true);
        s.setTermStart("2026-09-01");
        s.setTermEnd("2027-01-31");
        s.setMinCredits(8);
        s.setMaxCredits(11);
        s.setMaxCourses(5);
        return s;
    }

    /** 读取系统设置；若尚未初始化则返回默认值 */
    public SystemSetting get() {
        SystemSetting s = defaults();

        String sql =
            "SELECT elective_open, DATE_FORMAT(term_start, '%Y-%m-%d') AS term_start, " +
            "       DATE_FORMAT(term_end, '%Y-%m-%d') AS term_end, " +
            "       min_credits, max_credits, max_courses, updated_by, " +
            "       DATE_FORMAT(update_time, '%Y-%m-%d %H:%i') AS update_time " +
            "FROM system_setting WHERE id = 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                s.setElectiveOpen(rs.getInt("elective_open") == 1);
                s.setTermStart(rs.getString("term_start"));
                s.setTermEnd(rs.getString("term_end"));
                s.setMinCredits(rs.getInt("min_credits"));
                s.setMaxCredits(rs.getInt("max_credits"));
                s.setMaxCourses(rs.getInt("max_courses"));
                s.setUpdatedBy(rs.getString("updated_by"));
                s.setUpdateTime(rs.getString("update_time"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return s;
    }

    /** 保存系统设置（由管理员在服务端校验后调用） */
    public boolean update(SystemSetting s, String operator) {
        String sql =
            "INSERT INTO system_setting " +
            "  (id, elective_open, term_start, term_end, min_credits, max_credits, max_courses, updated_by) " +
            "VALUES (1, ?, ?, ?, ?, ?, ?, ?) " +
            "ON DUPLICATE KEY UPDATE elective_open = VALUES(elective_open), " +
            "  term_start = VALUES(term_start), term_end = VALUES(term_end), " +
            "  min_credits = VALUES(min_credits), max_credits = VALUES(max_credits), " +
            "  max_courses = VALUES(max_courses), updated_by = VALUES(updated_by)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, s.isElectiveOpen() ? 1 : 0);
            ps.setString(2, s.getTermStart());
            ps.setString(3, s.getTermEnd());
            ps.setInt(4, s.getMinCredits());
            ps.setInt(5, s.getMaxCredits());
            ps.setInt(6, s.getMaxCourses());
            ps.setString(7, operator == null ? "" : operator);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 按学期起始日期推算当前学年学期，供登录页等展示 */
    public String getTermName() {
        String start = get().getTermStart();
        try {
            LocalDate d = LocalDate.parse(start);
            int y = d.getYear();
            int m = d.getMonthValue();
            return m >= 8
                    ? (y + "-" + (y + 1) + " 学年 · 第一学期")
                    : ((y - 1) + "-" + y + " 学年 · 第二学期");
        } catch (Exception e) {
            return com.course.util.TermUtil.currentTerm();
        }
    }

    /**
     * 选课是否被允许：返回 null 表示允许，否则返回拦截原因。
     * 同时校验管理员开关与学期起止日期。
     */
    public String getSelectBlockReason() {
        SystemSetting s = get();
        if (!s.isElectiveOpen()) {
            return "选课通道已关闭，如有疑问请联系教务管理员";
        }
        try {
            LocalDate today = LocalDate.now();
            LocalDate start = LocalDate.parse(s.getTermStart());
            LocalDate end = LocalDate.parse(s.getTermEnd());
            if (today.isBefore(start) || today.isAfter(end)) {
                return "当前不在选课开放时间内（" + s.getTermStart() + " 至 " + s.getTermEnd() + "）";
            }
        } catch (Exception ignored) {
            // 日期配置异常时不拦截，避免影响正常选课
        }
        return null;
    }
}
