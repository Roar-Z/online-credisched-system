<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    request.setAttribute("active", "notices");
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>通知模板 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui426" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="admin-shell">
<%@ include file="_sidebar.jsp" %>
<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">教务管理 <span>/</span> <a href="${pageContext.request.contextPath}/notices">通知公告</a> <span>/</span> <b>通知模板</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>
    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">通知模板</h1>
                <p class="page-desc">沉淀常用教务公告模板，发布公告时可直接套用并二次修改，减少重复录入</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">模板数量</span>
                <span class="meta-value"><b class="num">${templates.size()}</b> 个</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}"><c:out value="${flash}"/></div>
        </c:if>

        <div class="card">
            <div class="card-head">
                <h2 class="card-title">模板列表</h2>
                <div class="card-actions">
                    <a class="btn btn-ghost btn-mini" href="${pageContext.request.contextPath}/notices">← 返回通知公告</a>
                    <button type="button" class="btn btn-primary btn-mini" id="openTplAdd">+ 新增模板</button>
                </div>
            </div>
            <div class="table-wrap">
                <table class="data">
                    <thead>
                    <tr>
                        <th style="width:16%;">模板名称</th>
                        <th style="width:22%;">默认标题</th>
                        <th style="width:38%;">默认正文</th>
                        <th style="width:12%;">更新时间</th>
                        <th style="width:12%;">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="t" items="${templates}">
                        <tr>
                            <td><span class="course-name"><c:out value="${t.name}"/></span></td>
                            <td><c:out value="${t.title}"/></td>
                            <td><span class="muted"><c:out value="${fn:length(t.content) > 48 ? fn:substring(t.content, 0, 48).concat('…') : t.content}"/></span></td>
                            <td class="num"><c:out value="${t.updateTime}"/></td>
                            <td class="col-act">
                                <div class="ops-cell">
                                    <button type="button" class="row-op btn-tpl-edit"
                                            data-id="${t.id}" data-name="${fn:escapeXml(t.name)}"
                                            data-title="${fn:escapeXml(t.title)}" data-content="${fn:escapeXml(t.content)}">编辑</button>
                                    <button type="button" class="row-op is-danger btn-tpl-del"
                                            data-id="${t.id}" data-name="${fn:escapeXml(t.name)}">删除</button>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty templates}">
                        <tr><td colspan="5" class="muted center">暂无模板，点击右上角新增</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>
        <p class="dash-foot">说明：这里维护的公告模板会出现在发布公告页面的「套用模板」下拉中，修改后即时生效。</p>
    </div>
</div>
</div>

<div id="tplMask" class="confirm-mask" hidden>
    <form class="confirm-box notice-box" method="post" action="${pageContext.request.contextPath}/teacher/templates" autocomplete="off">
        <input type="hidden" name="id" id="tplId">
        <h3 class="confirm-title" id="tplModalTitle">新增模板</h3>
        <label class="notice-field-label" for="tplName">模板名称</label>
        <input type="text" id="tplName" name="name" class="form-control" maxlength="40"
               placeholder="例如 选课开放通知" style="margin-bottom:12px;" required>
        <label class="notice-field-label" for="tplTitle">默认标题</label>
        <input type="text" id="tplTitle" name="title" class="form-control" maxlength="60"
               placeholder="公告默认标题" style="margin-bottom:12px;" required>
        <label class="notice-field-label" for="tplContent">默认正文</label>
        <textarea id="tplContent" name="content" class="form-control notice-textarea" maxlength="1000"
                  placeholder="公告默认正文" required></textarea>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="tplCancel">取消</button>
            <button type="submit" class="btn btn-primary">保存模板</button>
        </div>
    </form>
</div>

<div id="tplDelMask" class="confirm-mask" hidden>
    <form class="confirm-box" method="post" action="${pageContext.request.contextPath}/teacher/templates">
        <input type="hidden" name="action" value="delete">
        <input type="hidden" name="id" id="tplDelId">
        <h3 class="confirm-title">删除模板</h3>
        <p class="confirm-text" id="tplDelText"></p>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="tplDelCancel">取消</button>
            <button type="submit" class="btn btn-danger">确认删除</button>
        </div>
    </form>
</div>

<script>
(function () {
    var mask = document.getElementById('tplMask');
    var form = mask.querySelector('form');
    var modalTitle = document.getElementById('tplModalTitle');
    var idInput = document.getElementById('tplId');
    document.getElementById('openTplAdd').addEventListener('click', function () {
        form.reset(); idInput.value = ''; modalTitle.textContent = '新增模板';
        mask.hidden = false; document.getElementById('tplName').focus();
    });
    document.getElementById('tplCancel').addEventListener('click', function () { mask.hidden = true; });
    var editBtns = document.querySelectorAll('.btn-tpl-edit');
    for (var i = 0; i < editBtns.length; i++) {
        editBtns[i].addEventListener('click', function () {
            idInput.value = this.getAttribute('data-id');
            document.getElementById('tplName').value = this.getAttribute('data-name');
            document.getElementById('tplTitle').value = this.getAttribute('data-title');
            document.getElementById('tplContent').value = this.getAttribute('data-content');
            modalTitle.textContent = '编辑模板';
            mask.hidden = false;
        });
    }
    var delMask = document.getElementById('tplDelMask');
    var delBtns = document.querySelectorAll('.btn-tpl-del');
    for (var k = 0; k < delBtns.length; k++) {
        delBtns[k].addEventListener('click', function () {
            document.getElementById('tplDelId').value = this.getAttribute('data-id');
            document.getElementById('tplDelText').textContent = '确认删除模板「' + this.getAttribute('data-name') + '」？已发布公告不受影响。';
            delMask.hidden = false;
        });
    }
    document.getElementById('tplDelCancel').addEventListener('click', function () { delMask.hidden = true; });
    [mask, delMask].forEach(function (m) {
        m.addEventListener('click', function (e) { if (e.target === m) { m.hidden = true; } });
    });
})();
</script>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
