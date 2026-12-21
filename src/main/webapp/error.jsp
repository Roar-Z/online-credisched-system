<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%
    String code = request.getParameter("code");
    Object statusAttr = request.getAttribute("javax.servlet.error.status_code");
    int status = statusAttr instanceof Integer ? (Integer) statusAttr : 0;
    String statusText, title, desc, hint;
    if (status == 400 || "400".equals(code)) {
        statusText = "400";
        title = "请求有误";
        desc = "你提交的请求参数不正确，请返回检查后重试。";
        hint = "若从收藏夹或旧链接进入，请重新从菜单发起操作。";
    } else if ("role".equals(code) || status == 403 || "403".equals(code)) {
        statusText = "403";
        title = "无权访问";
        desc = "你的账号角色无权访问该页面，请返回首页。";
        hint = "如确有需要，请联系教务处管理员开通相应权限。";
    } else if (status == 500 || "500".equals(code)) {
        statusText = "500";
        title = "系统繁忙";
        desc = "服务暂时不可用，请稍后重试。";
        hint = "如果问题持续出现，请稍后再试或联系教务处处理。";
    } else if (status == 404 || "404".equals(code)) {
        statusText = "404";
        title = "页面不存在";
        desc = "你访问的页面不存在或已被移除，请检查链接是否正确。";
        hint = "可返回首页继续使用系统功能。";
    } else {
        statusText = "提示";
        title = "页面不可用";
        desc = "你访问的页面不存在或已失效。";
        hint = "可返回首页继续使用系统功能。";
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>提示 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui422" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="container">
    <div class="error-box">
        <p class="error-code"><%= statusText %></p>
        <h1><%= title %></h1>
        <p><%= desc %></p>
        <p style="color:#7A8699;font-size:13px;margin-bottom:18px;"><%= hint %></p>
        <a href="${pageContext.request.contextPath}/index.jsp" class="btn btn-primary">返回首页</a>
    </div>
</div>
</body>
</html>
