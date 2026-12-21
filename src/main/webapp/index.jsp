<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    String ctx = request.getContextPath();
    if (u == null) {
        response.sendRedirect(ctx + "/login.jsp");
    } else if (u.isAdmin()) {
        response.sendRedirect(ctx + "/teacher/stats");
    } else if (com.course.util.Constants.isStaff(u.getRole())) {
        response.sendRedirect(ctx + "/teacher/courses");
    } else {
        response.sendRedirect(ctx + "/student/choose");
    }
%>
