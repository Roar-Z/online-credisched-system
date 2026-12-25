<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("active", "stats");
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>导出中心 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui425" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="admin-shell">
<%@ include file="_sidebar.jsp" %>
<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">工作台 <span>/</span> <b>导出中心</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>
    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">导出中心</h1>
                <p class="page-desc">统一收口各类教务数据导出，文件均为 UTF-8 BOM 编码的 CSV，可直接用 Excel 打开且中文不乱码；每次导出都会写入操作日志</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">当前数据规模</span>
                <span class="meta-value">${portal.courses} 门课程 · ${portal.selections} 人次选课</span>
            </div>
        </div>

        <div class="export-grid">
            <div class="export-card">
                <h3>全校选课汇总</h3>
                <p>导出全部学生的全部选课记录：学号、姓名、课程编号、课程名称、授课教师、学分、上课时间、地点。</p>
                <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/teacher/exportAll">导出 CSV</a>
            </div>
            <div class="export-card">
                <h3>课程清单</h3>
                <p>导出全部课程的编号、名称、教师、开课专业、学分、时间、地点、名额与选课率，适合教务归档与汇报。</p>
                <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/teacher/exportData?type=courses">导出 CSV</a>
            </div>
            <div class="export-card">
                <h3>账号清单</h3>
                <p>导出教师、学生全部账号：账号、姓名、角色、所属组织，可用于核对账号台账与组织归属。</p>
                <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/teacher/exportData?type=accounts">导出 CSV</a>
            </div>
            <div class="export-card">
                <h3>学分预警名单</h3>
                <p>导出已修学分低于预警线（当前 ${minCredits} 分）的学生名单，含学号、姓名、已修学分与已选门数。</p>
                <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/teacher/exportData?type=warnings">导出 CSV</a>
            </div>
        </div>

        <p class="dash-foot">说明：导出文件包含账号、选课等个人信息，仅管理员可操作，请妥善保管；每次导出都按当时最新数据生成。</p>
    </div>
</div>
</div>
</body>
</html>
