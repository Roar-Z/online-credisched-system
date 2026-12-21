package com.course.servlet;

import com.course.dao.ElectiveDao;
import com.course.entity.User;
import com.course.util.AjaxUtil;
import com.course.util.ApiUtil;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 处理学生"选课"动作的 Servlet
 * <p>
 * AJAX 请求：返回统一 JSON {"code":200/4xx/5xx,"msg":"提示文案","data":{最新数字与全部课程状态}}，
 * 页面只做局部更新，不整页刷新、不闪烁。
 * 普通表单提交仍回到选课页并带 Session 提示，保证无 JS 时也能用。
 */
@WebServlet(urlPatterns = "/student/select", name = "SelectCourseServlet")
public class SelectCourseServlet extends HttpServlet {

    private final ElectiveDao electiveDao = new ElectiveDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (user == null) {
            ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
            return;
        }
        String username = user.getUsername();
        String courseId = trim(request.getParameter("courseId"));

        // 课程编号为空或明显超长时直接按「课程不存在」处理，避免无意义的数据库异常
        String result;
        if (courseId.isEmpty()) {
            result = "EMPTY_ID";
        } else if (courseId.length() > 20) {
            result = "NOT_FOUND";
        } else {
            result = electiveDao.selectCourse(username, courseId);
        }

        String msg;
        int code;
        boolean ok = "SUCCESS".equals(result);
        switch (result) {
            case "SUCCESS":
                code = ApiUtil.SUCCESS;
                msg = "选课成功，已加入你的课程表";
                break;
            case "FULL":
                code = ApiUtil.CONFLICT;
                msg = "选课失败：该课程选课人数已满";
                break;
            case "DUPLICATE":
                code = ApiUtil.CONFLICT;
                msg = "选课失败：你已经选择了该课程";
                break;
            case "CONFLICT":
                code = ApiUtil.CONFLICT;
                msg = "选课失败：该课程上课时间与已选课程冲突";
                break;
            case "CREDIT_LIMIT":
                code = ApiUtil.BAD_REQUEST;
                msg = "选课失败：学分不能超过 " + new com.course.dao.SettingDao().get().getMaxCredits() + " 分";
                break;
            case "COURSE_LIMIT":
                code = ApiUtil.BAD_REQUEST;
                msg = "选课失败：最多可选 " + new com.course.dao.SettingDao().get().getMaxCourses() + " 门";
                break;
            case "CLOSED":
                code = ApiUtil.BAD_REQUEST;
                msg = "选课失败：" + (electiveDao.getLastError() == null ? "当前不在选课开放时间内" : electiveDao.getLastError());
                break;
            case "EMPTY_ID":
                code = ApiUtil.BAD_REQUEST;
                msg = "选课失败：课程编号不能为空";
                break;
            case "NOT_FOUND":
                code = ApiUtil.NOT_FOUND;
                msg = "选课失败：该课程不存在或已下架";
                break;
            default:
                // 数据库等系统异常：内部原因只写服务端日志，向用户返回统一友好文案
                String detail = electiveDao.getLastError();
                if (detail != null && !detail.trim().isEmpty()) {
                    System.err.println("[SelectCourse] username=" + username + ", courseId=" + courseId
                            + ", error=" + detail);
                }
                code = ApiUtil.SERVER_ERROR;
                msg = "选课失败：系统繁忙，请稍后重试";
                break;
        }

        if (AjaxUtil.isAjax(request)) {
            String data = "{" + AjaxUtil.courseStateJson(username) + "}";
            ApiUtil.write(response, code, msg, data);
            return;
        }

        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, ok ? "ok" : "err");
        response.sendRedirect(request.getContextPath() + "/student/choose");
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
