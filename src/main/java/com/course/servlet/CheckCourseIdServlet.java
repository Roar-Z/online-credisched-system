package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 添加课程页课程编号实时校验：格式 + 数据库重复。
 * 仅教师/管理员可访问，返回统一 {"code","msg","data"} 响应。
 */
@WebServlet(urlPatterns = "/teacher/checkCourseId", name = "CheckCourseIdServlet")
public class CheckCourseIdServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
            return;
        }
        if (!Constants.isStaff(me.getRole())) {
            ApiUtil.write(response, ApiUtil.FORBIDDEN, "当前账号无权使用该校验接口", null);
            return;
        }

        // 去掉特殊符号、全角转半角、统一大写后再校验与查重，
        // 使 cs-0007 / CS0007· / 全角输入都等同 CS0007（不区分大小写）。
        String courseId = Constants.normalizeCourseId(request.getParameter("courseId"));

        // 与指导书示例一致：2 位字母 + 4 位数字，例如 CS0007
        if (!courseId.matches("[A-Z]{2}\\d{4}")) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST,
                    "课程编号需为 2 位字母 + 4 位数字（不区分大小写），例如 CS0007",
                    "{\"available\":false}");
            return;
        }

        boolean exists = courseDao.findById(courseId) != null;
        ApiUtil.write(response, ApiUtil.SUCCESS,
                exists ? "课程编号已存在（不区分大小写），请更换" : "课程编号可用",
                "{\"available\":" + (!exists) + "}");
    }
}
