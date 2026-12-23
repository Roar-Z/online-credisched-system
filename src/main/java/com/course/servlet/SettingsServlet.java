package com.course.servlet;

import com.course.dao.SettingDao;
import com.course.entity.SystemSetting;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;

/**
 * 系统设置（管理员专属）：选课开关、学期起止、学分上下限、每学期选课门数
 * 配置存放在新增的 system_setting 表，不改动任何原有表；保存后写入操作日志。
 */
@WebServlet(urlPatterns = "/teacher/settings", name = "SettingsServlet")
public class SettingsServlet extends HttpServlet {

    private final SettingDao settingDao = new SettingDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }
        request.setAttribute("active", "settings");
        request.setAttribute("setting", settingDao.get());
        request.getRequestDispatcher("/settings.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        // 「恢复默认值」：把系统设置还原到内置默认配置，并写入操作日志（POST，避免 GET 触发写操作）
        if ("reset".equalsIgnoreCase(trim(request.getParameter("action")))) {
            SystemSetting defaults = SettingDao.defaults();
            if (settingDao.update(defaults, me.getUsername())) {
                LogUtil.record(me, Constants.LOG_UPDATE_SETTING, "SYSTEM",
                        "恢复系统设置默认值：学期 " + defaults.getTermStart() + " 至 " + defaults.getTermEnd()
                                + "，学分 " + defaults.getMinCredits() + "-" + defaults.getMaxCredits()
                                + "，最多 " + defaults.getMaxCourses() + " 门", request);
                back(request, response, "已恢复系统默认设置", "ok");
            } else {
                back(request, response, "恢复默认值失败，数据库异常请重试", "err");
            }
            return;
        }

        SystemSetting old = settingDao.get();
        SystemSetting s = new SystemSetting();
        s.setElectiveOpen("1".equals(trim(request.getParameter("electiveOpen"))));
        s.setTermStart(trim(request.getParameter("termStart")));
        s.setTermEnd(trim(request.getParameter("termEnd")));

        int minCredits, maxCredits, maxCourses;
        try {
            minCredits = Integer.parseInt(trim(request.getParameter("minCredits")));
            maxCredits = Integer.parseInt(trim(request.getParameter("maxCredits")));
            maxCourses = Integer.parseInt(trim(request.getParameter("maxCourses")));
        } catch (NumberFormatException e) {
            back(request, response, "学分与门数上限必须为数字", "err");
            return;
        }
        s.setMinCredits(minCredits);
        s.setMaxCredits(maxCredits);
        s.setMaxCourses(maxCourses);

        if (minCredits < 0 || maxCredits <= 0 || maxCredits > 40 || maxCourses <= 0 || maxCourses > 12) {
            back(request, response, "参数超出合理范围：最高学分 1-40，最多门数 1-12", "err");
            return;
        }
        if (minCredits > maxCredits) {
            back(request, response, "最低修读学分不能大于学分上限", "err");
            return;
        }
        try {
            LocalDate start = LocalDate.parse(s.getTermStart());
            LocalDate end = LocalDate.parse(s.getTermEnd());
            if (!start.isBefore(end)) {
                back(request, response, "选课截止时间必须晚于选课开始时间", "err");
                return;
            }
        } catch (Exception e) {
            back(request, response, "选课起止时间格式应为 YYYY-MM-DD", "err");
            return;
        }

        if (settingDao.update(s, me.getUsername())) {
            String detail = "选课" + (s.isElectiveOpen() ? "开放" : "关闭")
                    + "，学期 " + s.getTermStart() + " 至 " + s.getTermEnd()
                    + "，学分 " + s.getMinCredits() + "-" + s.getMaxCredits()
                    + "，最多 " + s.getMaxCourses() + " 门";
            if (old != null) {
                // 仅记录变更后的最终配置，便于审计回溯
            }
            LogUtil.record(me, Constants.LOG_UPDATE_SETTING, "SYSTEM", "修改系统设置：" + detail, request);
            back(request, response, "系统设置已保存：" + detail, "ok");
        } else {
            back(request, response, "保存失败，数据库异常请重试", "err");
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/settings");
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
