<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("active", "security");
    String msg = (String) session.getAttribute("msg");
    String msgType = (String) session.getAttribute("msgType");
    if (msg != null) { session.removeAttribute("msg"); }
    if (msgType != null) { session.removeAttribute("msgType"); }
    pageContext.setAttribute("flash", msg);
    pageContext.setAttribute("flashOk", !"err".equals(msgType));
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>修改密码 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui425" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="admin-shell">
<%@ include file="_sidebar.jsp" %>
<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">个人中心 <span>/</span> <b>修改密码</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>
    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">修改密码</h1>
                <p class="page-desc">修改当前登录账号的密码，修改成功后立即生效；改密操作会写入操作日志</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">账号角色</span>
                <span class="meta-value">${me.roleName}</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}"><c:out value="${flash}"/></div>
        </c:if>

        <div class="card">
            <div class="card-head">
                <h2 class="card-title">账号信息</h2>
                <span class="card-note">账号、姓名与所属组织由管理员在「账号管理」维护</span>
            </div>
            <div class="card-pad">
                <div class="course-form-grid">
                    <div class="form-group">
                        <label for="username">登录账号</label>
                        <input type="text" id="username" class="form-control" readonly
                               value="<c:out value='${me.username}'/>">
                    </div>
                    <div class="form-group">
                        <label for="realname">姓名</label>
                        <input type="text" id="realname" class="form-control" readonly
                               value="<c:out value='${me.realname}'/>">
                    </div>
                    <div class="form-group">
                        <label for="roleName">角色</label>
                        <input type="text" id="roleName" class="form-control" readonly
                               value="${me.roleName}">
                    </div>
                    <div class="form-group">
                        <label for="orgName">所属组织</label>
                        <input type="text" id="orgName" class="form-control" readonly
                               value="<c:out value='${empty me.orgName ? \"—\" : me.orgName}'/>">
                    </div>
                </div>
            </div>
        </div>

        <div class="card" style="margin-top:22px;">
            <div class="card-head">
                <h2 class="card-title">修改登录密码</h2>
                <span class="card-note">新密码 8-20 位，须含大写字母、小写字母、数字、特殊字符中的至少 3 类，且不能与当前密码相同</span>
            </div>
            <div class="card-pad">
                <form method="post" action="${pageContext.request.contextPath}/teacher/security" autocomplete="off" id="pwdForm">
                    <div class="course-form-grid">
                        <div class="form-group">
                            <label for="oldPassword">当前密码</label>
                            <div class="pwd-field">
                                <input type="password" id="oldPassword" name="oldPassword" class="form-control"
                                       placeholder="请输入当前登录密码" maxlength="20" required data-lpignore="true" data-1p-ignore="true">
                                <button type="button" class="pwd-eye" data-eye="oldPassword" aria-label="显示当前密码" aria-pressed="false">
                                    <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                                    <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                                </button>
                            </div>
                        </div>
                        <div class="form-group">
                            <label for="newPassword">新密码</label>
                            <div class="pwd-field">
                                <input type="password" id="newPassword" name="newPassword" class="form-control"
                                       placeholder="8-20 位高强度密码" maxlength="20" required data-lpignore="true" data-1p-ignore="true">
                                <button type="button" class="pwd-eye" data-eye="newPassword" aria-label="显示新密码" aria-pressed="false">
                                    <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                                    <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                                </button>
                            </div>
                            <div class="field-note">至少 3 类字符：大写字母、小写字母、数字、特殊字符（如 @#$）</div>
                        </div>
                        <div class="form-group">
                            <label for="confirmPassword">确认新密码</label>
                            <div class="pwd-field">
                                <input type="password" id="confirmPassword" name="confirmPassword" class="form-control"
                                       placeholder="再次输入新密码" maxlength="20" required data-lpignore="true" data-1p-ignore="true">
                                <button type="button" class="pwd-eye" data-eye="confirmPassword" aria-label="显示确认密码" aria-pressed="false">
                                    <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                                    <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                                </button>
                            </div>
                            <p id="pwdMatch" class="pwd-match" role="status" hidden></p>
                        </div>
                    </div>
                    <div class="security-note">
                        <span class="security-note-label">安全提示</span>
                        <span class="security-note-text">修改后当前会话保持登录，下次登录使用新密码</span>
                    </div>
                    <div class="form-actions" style="margin-top:18px; display:flex; gap:10px;">
                        <button type="submit" class="btn btn-primary">保存新密码</button>
                        <a class="btn btn-ghost" href="${pageContext.request.contextPath}/teacher/security">清空重填</a>
                    </div>
                </form>
            </div>
        </div>

        <p class="dash-foot">说明：指导教师登录后如需修改自己账号的登录密码，在此页操作；其余教师与账号信息由管理员在「账号管理」中维护。</p>
    </div>
</div>
</div>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
<script>
(function () {
    var form = document.getElementById('pwdForm');
    if (!form) { return; }
    var oldPwd = document.getElementById('oldPassword');
    var newPwd = document.getElementById('newPassword');
    var confirmPwd = document.getElementById('confirmPassword');

    // 三个密码框的眼睛按钮
    Array.prototype.forEach.call(form.querySelectorAll('.pwd-eye'), function (btn) {
        btn.addEventListener('click', function () {
            var input = document.getElementById(btn.getAttribute('data-eye'));
            if (!input) { return; }
            var show = input.type === 'password';
            input.type = show ? 'text' : 'password';
            btn.setAttribute('aria-pressed', show ? 'true' : 'false');
            btn.setAttribute('aria-label', show ? '隐藏密码' : '显示密码');
            btn.querySelector('.eye-open').hidden = show;
            btn.querySelector('.eye-off').hidden = !show;
            input.focus();
        });
    });

    // 新密码与确认密码实时比对
    var matchBox = document.getElementById('pwdMatch');
    function checkMatch() {
        if (!matchBox) { return; }
        var value = confirmPwd.value.trim();
        if (!value) {
            matchBox.hidden = true;
            matchBox.textContent = '';
            confirmPwd.removeAttribute('aria-invalid');
            return;
        }
        var same = value === newPwd.value.trim();
        matchBox.textContent = same ? '两次输入的新密码一致' : '两次输入的新密码不一致';
        matchBox.className = 'pwd-match ' + (same ? 'ok' : 'bad');
        matchBox.hidden = false;
        if (same) { confirmPwd.removeAttribute('aria-invalid'); }
        else { confirmPwd.setAttribute('aria-invalid', 'true'); }
    }
    newPwd.addEventListener('input', checkMatch);
    confirmPwd.addEventListener('input', checkMatch);

    // 与后端 PasswordPolicy 保持一致的强度规则
    function policyError(pwd) {
        if (!pwd) { return '请输入新密码'; }
        if (pwd.length < 8 || pwd.length > 20) { return '密码长度需为 8-20 位'; }
        if (/\s/.test(pwd)) { return '密码不能包含空格'; }
        var kinds = 0;
        if (/[A-Z]/.test(pwd)) { kinds++; }
        if (/[a-z]/.test(pwd)) { kinds++; }
        if (/[0-9]/.test(pwd)) { kinds++; }
        if (/[^A-Za-z0-9]/.test(pwd)) { kinds++; }
        if (kinds < 3) { return '密码需包含大写字母、小写字母、数字、特殊字符中的至少 3 类'; }
        return null;
    }
    function fail(msg) {
        if (window.Toast && Toast.error) { Toast.error(msg); } else { alert(msg); }
    }
    form.addEventListener('submit', function (e) {
        if (!oldPwd.value) { e.preventDefault(); fail('请输入当前密码'); return; }
        var err = policyError(newPwd.value);
        if (err) { e.preventDefault(); fail('新密码不符合安全要求：' + err); newPwd.focus(); return; }
        if (newPwd.value === oldPwd.value) { e.preventDefault(); fail('新密码不能与当前密码相同'); return; }
        if (newPwd.value !== confirmPwd.value) { e.preventDefault(); fail('两次输入的新密码不一致'); return; }
    });
})();
</script>
</body>
</html>
