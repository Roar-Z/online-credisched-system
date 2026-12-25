package com.course.servlet;

import com.course.dao.ElectiveDao;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 教师端「学分预警」Servlet（教学管理闭环亮点）
 * <p>
 * 配合名额调整形成闭环：教师调整本人课程名额后，可查看选过本人课程的学生中，
 * 总学分未达培养要求（Constants.MIN_CREDITS）的名单，及时提醒学生补选。
 * 范围严格限定"选过本人课程的学生"，不暴露其他教师的学生数据；
 * 管理员视角则查看全部选课学生中的学分不足名单。
 */
@WebServlet(urlPatterns = "/teacher/credit", name = "CreditWarningServlet")
public class CreditWarningServlet extends HttpServlet {

    private final ElectiveDao electiveDao = new ElectiveDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        boolean admin = me != null && me.isAdmin();
        String teacher = me == null ? "" : me.getRealname();

        int minCredit = new com.course.dao.SettingDao().get().getMinCredits();
        List<Object[]> warnings = admin
                ? electiveDao.findAllCreditWarnings(minCredit)
                : electiveDao.findCreditWarnings(teacher, minCredit);
        int relatedStudents = admin
                ? electiveDao.countStudentsWithElective()
                : electiveDao.countStudentsOfTeacher(teacher);

        request.setAttribute("active", "credit");
        request.setAttribute("teacher", admin ? "全部课程" : teacher);
        request.setAttribute("minCredit", minCredit);
        request.setAttribute("warnings", warnings);
        request.setAttribute("relatedStudents", relatedStudents);

        request.getRequestDispatcher("/creditWarning.jsp").forward(request, response);
    }
}
