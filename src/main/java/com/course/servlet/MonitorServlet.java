package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.entity.Course;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 教师端「选课监控」Servlet（创新亮点）
 * <p>
 * 选课期间的预警看板：全局视角盯两类需要干预的课程——
 * 1. 快满课程：剩余名额不多于 3 个、尚未满员且已选过半（复用 Course.isTight 口径）；
 * 2. 零人选课程：开课但无人选，可能需要调整宣传或名额。
 * 每类都是"预警清单 + 处理入口"（调整名额、导出名单），不是单纯的统计展示。
 * 数据全部来自 course / elective，不引入任何第三方库。
 */
@WebServlet(urlPatterns = "/teacher/monitor", name = "MonitorServlet")
public class MonitorServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<Course> all = courseDao.findAllWithCount();

        List<Course> tight = new ArrayList<>();   // 快满预警
        List<Course> empty = new ArrayList<>();   // 零人选预警
        int totalSeats = 0;
        int totalSelected = 0;
        int fullCount = 0;

        for (Course c : all) {
            totalSeats += c.getLimited();
            totalSelected += c.getSelectedCount();
            if (c.isFull()) {
                fullCount++;
            }
            if (c.isTight()) {
                tight.add(c);
            }
            if (c.getSelectedCount() == 0) {
                empty.add(c);
            }
        }

        // 快满：剩余越少越靠前；零人选：按课程编号
        Collections.sort(tight, new Comparator<Course>() {
            @Override
            public int compare(Course a, Course b) {
                int cmp = Integer.compare(a.getRemain(), b.getRemain());
                return cmp != 0 ? cmp : a.getCourseId().compareTo(b.getCourseId());
            }
        });
        Collections.sort(empty, new Comparator<Course>() {
            @Override
            public int compare(Course a, Course b) {
                return a.getCourseId().compareTo(b.getCourseId());
            }
        });

        request.setAttribute("tight", tight);
        request.setAttribute("emptyList", empty);
        request.setAttribute("totalCourses", all.size());
        request.setAttribute("totalSeats", totalSeats);
        request.setAttribute("totalSelected", totalSelected);
        request.setAttribute("fullCount", fullCount);
        request.setAttribute("useRate", totalSeats == 0 ? "0.00" : String.format("%.2f", totalSelected * 100.0 / totalSeats));
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        request.setAttribute("myName", me == null ? "" : me.getRealname());

        request.getRequestDispatcher("/monitor.jsp").forward(request, response);
    }
}
