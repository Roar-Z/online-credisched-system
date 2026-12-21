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
 * 退选课程（增强功能）
 * <p>
 * AJAX 请求返回统一 JSON {"code":...,"msg":"提示文案","data":{最新数字与全部课程状态}}；
 * 普通表单提交按来源页跳回原页面并带 Session 提示。
 */
@WebServlet(urlPatterns = "/student/drop", name = "DropCourseServlet")
public class DropCourseServlet extends HttpServlet {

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
        // 从"可选课程"列表发起退选时回到列表页，从"我的选课"发起则回到选课结果页
        String from = request.getParameter("from");

        boolean ok;
        String detail;
        String msg;
        int code;
        if (courseId.isEmpty()) {
            ok = false;
            msg = "退选失败：课程编号不能为空";
            code = ApiUtil.BAD_REQUEST;
        } else if (courseId.length() > 20) {
            ok = false;
            msg = "退选失败：该课程不存在或已下架";
            code = ApiUtil.NOT_FOUND;
        } else {
            ok = electiveDao.dropCourse(username, courseId);
            detail = electiveDao.getLastError();
            if (ok) {
                msg = "已退选该课程，课程表已同步更新";
                code = ApiUtil.SUCCESS;
            } else if (detail != null && !detail.trim().isEmpty()) {
                // 选课通道关闭 / 未选该课程等业务原因
                msg = "退选失败：" + detail.trim();
                code = ApiUtil.BAD_REQUEST;
            } else {
                msg = "退选失败，系统繁忙，请稍后重试";
                code = ApiUtil.SERVER_ERROR;
            }
        }

        if (AjaxUtil.isAjax(request)) {
            String data = "{" + AjaxUtil.courseStateJson(username) + "}";
            ApiUtil.write(response, code, msg, data);
            return;
        }

        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, ok ? "ok" : "err");
        if ("choose".equals(from)) {
            response.sendRedirect(request.getContextPath() + "/student/choose");
        } else {
            response.sendRedirect(request.getContextPath() + "/student/view");
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
