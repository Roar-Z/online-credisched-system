<%-- 被 include 的片段：不声明 page 指令（主页面已声明，重复会导致翻译错误） --%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    com.course.entity.User _u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("_u", _u);
    String _active = (String) request.getAttribute("active");
    if (_active == null) _active = "";
    pageContext.setAttribute("_active", _active);
    String _initial = "用";
    if (_u != null && _u.getRealname() != null && !_u.getRealname().trim().isEmpty()) {
        _initial = _u.getRealname().trim().substring(0, 1);
    }
    pageContext.setAttribute("_initial", _initial);
%>
<header class="topbar">
    <div class="topbar-inner">
        <a class="brand" href="${pageContext.request.contextPath}/index.jsp">
            <img class="brand-mark" src="${pageContext.request.contextPath}/assets/img/logo-64.png?v=20261215ui422" alt=""/>
            <span class="brand-name">在线选课系统</span>
            <span class="brand-sub">教务服务 · 选课平台</span>
        </a>

        <nav class="nav">
            <c:choose>
                <c:when test="${_u.role eq '1' or _u.role eq '2'}">
                    <a href="${pageContext.request.contextPath}/teacher/courses"
                       class="${_active eq 'courses' ? 'active' : ''}">课程管理</a>
                    <a href="${pageContext.request.contextPath}/teacher/add"
                       class="${_active eq 'add' ? 'active' : ''}">添加课程</a>
                </c:when>
                <c:otherwise>
                    <a href="${pageContext.request.contextPath}/student/choose"
                       class="${_active eq 'choose' ? 'active' : ''}">可选课程</a>
                    <a href="${pageContext.request.contextPath}/student/view"
                       class="${_active eq 'view' ? 'active' : ''}">我的选课</a>
                    <%-- 学生端统一消息入口：公告、班级通知与系统变更消息都在消息中心查看，避免两个入口重复 --%>
                    <a href="${pageContext.request.contextPath}/messages"
                       class="${_active eq 'messages' or _active eq 'notices' ? 'active' : ''}">消息中心</a>
                </c:otherwise>
            </c:choose>
        </nav>

        <div class="topbar-user">
            <jsp:include page="_bell.jsp"/>
            <div class="user-menu" id="userMenu">
                <button type="button" class="user-name-btn" id="userMenuTrigger"
                        aria-haspopup="true" aria-expanded="false" title="账号菜单">
                    <c:out value="${_u.realname}"/>
                    <svg class="user-caret" viewBox="0 0 16 16" aria-hidden="true"><path d="M4 6l4 4 4-4" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>
                </button>
                <div class="user-drop" id="userDrop" hidden>
                    <div class="user-drop-card">
                        <span class="user-drop-avatar" aria-hidden="true"><c:out value="${_initial}"/></span>
                        <span class="user-drop-meta">
                            <strong><c:out value="${_u.realname}"/></strong>
                            <span><c:choose><c:when test="${_u.role eq '0'}">学号：</c:when><c:otherwise>工号：</c:otherwise></c:choose><span class="num-tabular"><c:out value="${_u.username}"/></span></span>
                        </span>
                    </div>
                    <div class="user-drop-sep"></div>
                    <div class="user-drop-menu">
                        <button type="button" class="user-drop-item" id="openProfileBtn">
                            <svg viewBox="0 0 16 16" aria-hidden="true"><circle cx="8" cy="5.4" r="2.4"/><path d="M3.2 13.3a4.8 4.8 0 0 1 9.6 0"/></svg>
                            <span>个人信息</span>
                        </button>
                        <button type="button" class="user-drop-item" id="openPwdBtn">
                            <svg viewBox="0 0 16 16" aria-hidden="true"><rect x="3.3" y="7" width="9.4" height="6.6" rx="1.3"/><path d="M5.5 7V5.3a2.5 2.5 0 0 1 5 0V7"/></svg>
                            <span>修改密码</span>
                        </button>
                    </div>
                </div>
            </div>
            <span class="role-tag"><c:out value="${_u.roleName}"/></span>
            <a class="logout" href="${pageContext.request.contextPath}/logout">退出</a>
        </div>
    </div>
</header>

<!-- 弹窗通用结构：标题栏 / 内容 / 底部按钮 -->
<div id="profileMask" class="pwd-mask" hidden>
    <div class="pwd-box profile-box" role="dialog" aria-modal="true" aria-labelledby="profileTitle">
        <div class="modal-head">
            <h3 class="pwd-title" id="profileTitle">个人信息</h3>
            <button type="button" class="modal-close" data-close="profileMask" aria-label="关闭">
                <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M4 4l8 8M12 4l-8 8"/></svg>
            </button>
        </div>
        <div class="modal-body">
            <div class="profile-card">
                <span class="profile-avatar" aria-hidden="true"><c:out value="${_initial}"/></span>
                <span class="profile-card-meta">
                    <strong><c:out value="${_u.realname}"/></strong>
                    <span><c:out value="${_u.roleName}"/> · <span class="num-tabular"><c:out value="${_u.username}"/></span></span>
                </span>
                <span class="profile-role-badge"><c:out value="${_u.roleName}"/></span>
            </div>

            <c:choose>
                <c:when test="${_u.role eq '1' or _u.role eq '2'}">
                    <p class="profile-sec-title">教学概览</p>
                    <div class="profile-stats">
                        <div class="profile-stat"><span class="ps-num num-tabular" id="statCourses">—</span><span class="ps-label">${_u.admin ? '课程总数' : '主讲课程'}</span></div>
                        <div class="profile-stat"><span class="ps-num num-tabular" id="statCredits">—</span><span class="ps-label">开课学分</span></div>
                        <div class="profile-stat"><span class="ps-num num-tabular" id="statThird">—</span><span class="ps-label">${_u.admin ? '选课学生' : '授课学生'}</span></div>
                        <div class="profile-stat"><span class="ps-num num-tabular" id="statFourth">—</span><span class="ps-label">选课人次</span></div>
                    </div>
                </c:when>
                <c:otherwise>
                    <p class="profile-sec-title">学业概览</p>
                    <div class="profile-stats">
                        <div class="profile-stat"><span class="ps-num num-tabular" id="statCourses">—</span><span class="ps-label">已选课程</span></div>
                        <div class="profile-stat"><span class="ps-num num-tabular" id="statCredits">—</span><span class="ps-label">已修学分</span></div>
                        <div class="profile-stat"><span class="ps-num num-tabular" id="statThird">—</span><span class="ps-label">授课教师</span></div>
                        <div class="profile-stat"><span class="ps-num num-tabular" id="statFourth">—</span><span class="ps-label">周课时</span></div>
                    </div>
                    <div class="profile-progress">
                        <div class="pp-head"><span>学分进度</span><span class="num-tabular" id="creditText">—</span></div>
                        <div class="pp-track"><span class="pp-fill" id="creditBar"></span></div>
                        <p class="pp-note" id="creditNote">—</p>
                    </div>
                </c:otherwise>
            </c:choose>

            <p class="profile-sec-title">账号安全</p>
            <dl class="profile-info profile-sec-info">
                <div><dt>账号状态</dt><dd><span class="sec-dot"></span>正常</dd></div>
                <div><dt>最近登录</dt><dd class="num-tabular" id="lastLoginText">—</dd></div>
            </dl>
        </div>
        <div class="modal-foot">
            <button type="button" class="btn btn-ghost" id="profileToPwd">修改密码</button>
            <button type="button" class="btn btn-primary" id="profileClose">关闭</button>
        </div>
    </div>
</div>

<div id="pwdMask" class="pwd-mask" hidden>
    <div class="pwd-box" role="dialog" aria-modal="true" aria-labelledby="pwdTitle">
        <div class="modal-head">
            <h3 class="pwd-title" id="pwdTitle">修改密码</h3>
            <button type="button" class="modal-close" data-close="pwdMask" aria-label="关闭">
                <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M4 4l8 8M12 4l-8 8"/></svg>
            </button>
        </div>
        <div class="modal-body">
            <p class="pwd-desc">修改后请使用新密码重新登录</p>
            <form id="pwdForm" class="pwd-form" autocomplete="off">
                <label for="pwdOld">当前密码</label>
                <div class="pwd-field">
                    <input type="password" id="pwdOld" name="oldPassword" class="form-control" autocomplete="current-password" data-lpignore="true" data-1p-ignore="true">
                    <button type="button" class="pwd-eye" data-eye="pwdOld" aria-label="显示当前密码" aria-pressed="false">
                        <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                        <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                    </button>
                </div>
                <label for="pwdNew">新密码<span class="pwd-hint num-tabular">8–20 位，至少 3 类字符</span></label>
                <div class="pwd-field">
                    <input type="password" id="pwdNew" name="newPassword" class="form-control" autocomplete="new-password" data-lpignore="true" data-1p-ignore="true">
                    <button type="button" class="pwd-eye" data-eye="pwdNew" aria-label="显示新密码" aria-pressed="false">
                        <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                        <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                    </button>
                </div>
                <label for="pwdConfirm">确认新密码</label>
                <div class="pwd-field">
                    <input type="password" id="pwdConfirm" name="confirmPassword" class="form-control" autocomplete="new-password" data-lpignore="true" data-1p-ignore="true">
                    <button type="button" class="pwd-eye" data-eye="pwdConfirm" aria-label="显示确认密码" aria-pressed="false">
                        <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                        <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                    </button>
                </div>
                <p id="pwdMatch" class="pwd-match" role="status" hidden></p>
                <p id="pwdError" class="pwd-error" role="alert" hidden></p>
            </form>
        </div>
        <div class="modal-foot">
            <button type="button" class="btn btn-ghost" id="pwdCancel">取消</button>
            <button type="submit" form="pwdForm" class="btn btn-primary" id="pwdSubmit">确认修改</button>
        </div>
    </div>
</div>

<script>
(function () {
    var ctx = '${pageContext.request.contextPath}';
    var menu = document.getElementById('userMenu');
    var trigger = document.getElementById('userMenuTrigger');
    var drop = document.getElementById('userDrop');

    function showDrop(show) {
        drop.hidden = !show;
        trigger.setAttribute('aria-expanded', show ? 'true' : 'false');
    }
    function toast(msg, ok) {
        var box = document.getElementById('flashBox');
        if (!box) { return; }
        box.textContent = msg;
        box.className = 'alert ' + (ok ? 'alert-ok' : 'alert-err');
        box.hidden = false;
        setTimeout(function () { box.hidden = true; }, 3500);
    }
    function resetPwdUi(mask) {
        Array.prototype.forEach.call(mask.querySelectorAll('.pwd-eye'), function (btn) {
            var input = document.getElementById(btn.getAttribute('data-eye'));
            if (!input) { return; }
            input.type = 'password';
            input.removeAttribute('aria-invalid');
            btn.setAttribute('aria-pressed', 'false');
            btn.setAttribute('aria-label', '显示密码');
            btn.querySelector('.eye-open').hidden = false;
            btn.querySelector('.eye-off').hidden = true;
        });
        var match = document.getElementById('pwdMatch');
        if (match) { match.hidden = true; match.textContent = ''; }
        var err = document.getElementById('pwdError');
        if (err) { err.hidden = true; err.textContent = ''; }
    }
    function close(mask) {
        mask.hidden = true;
        var f = mask.querySelector('form');
        if (f) { f.reset(); }
        resetPwdUi(mask);
    }

    var allMasks = ['profileMask', 'pwdMask'].map(function (id) {
        var mask = document.getElementById(id);
        mask.addEventListener('click', function (e) {
            if (e.target === mask) { close(mask); }
        });
        var x = mask.querySelector('.modal-close');
        if (x) {
            x.addEventListener('click', function () { close(mask); });
        }
        return mask;
    });
    function closeAll() { allMasks.forEach(function (m) { close(m); }); }

    // 密码框眼睛：点击在明文/密文之间切换，关闭弹窗后恢复密文
    Array.prototype.forEach.call(document.querySelectorAll('.pwd-eye'), function (btn) {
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

    // 新密码与确认密码实时比对，输入时就能看到是否一致
    var newPwdInput = document.getElementById('pwdNew');
    var confirmPwdInput = document.getElementById('pwdConfirm');
    var matchBox = document.getElementById('pwdMatch');
    function checkPwdMatch() {
        if (!newPwdInput || !confirmPwdInput || !matchBox) { return; }
        var confirmValue = confirmPwdInput.value.trim();
        if (!confirmValue) {
            matchBox.hidden = true;
            matchBox.textContent = '';
            confirmPwdInput.removeAttribute('aria-invalid');
            return;
        }
        var same = confirmValue === newPwdInput.value.trim();
        matchBox.textContent = same ? '两次输入的新密码一致' : '两次输入的新密码不一致';
        matchBox.className = 'pwd-match ' + (same ? 'ok' : 'bad');
        matchBox.hidden = false;
        if (same) { confirmPwdInput.removeAttribute('aria-invalid'); }
        else { confirmPwdInput.setAttribute('aria-invalid', 'true'); }
    }
    if (newPwdInput) { newPwdInput.addEventListener('input', checkPwdMatch); }
    if (confirmPwdInput) { confirmPwdInput.addEventListener('input', checkPwdMatch); }

    trigger.addEventListener('click', function (e) {
        e.stopPropagation();
        showDrop(drop.hidden);
    });
    document.addEventListener('click', function (e) {
        if (menu && !menu.contains(e.target)) { showDrop(false); }
    });
    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') { closeAll(); showDrop(false); }
    });

    function setText(id, val) {
        var el = document.getElementById(id);
        if (el) { el.textContent = val; }
    }
    function loadProfileStats() {
        fetch(ctx + '/profileStats', {
            method: 'GET', credentials: 'same-origin',
            headers: { 'X-Requested-With': 'XMLHttpRequest' }
        }).then(function (r) { return r.json(); }).then(function (d) {
            if (!d || d.code !== 200 || !d.data) { return; }
            var p = d.data;
            setText('statCourses', p.courseCount);
            setText('statCredits', p.credits);
            setText('lastLoginText', p.lastLogin || '—');
            if (p.role === 'teacher' || p.role === 'admin') {
                setText('statThird', p.studentCount);
                setText('statFourth', p.selections);
            } else {
                setText('statThird', p.teacherCount);
                setText('statFourth', p.periods);
                var credits = p.credits, max = p.maxCredits, min = p.minCredits;
                setText('creditText', credits + ' / ' + max + ' 分');
                var bar = document.getElementById('creditBar');
                var note = document.getElementById('creditNote');
                var level, msg;
                if (credits >= max) { level = 'pp-full'; msg = '已达到本学期修读上限'; }
                else if (credits >= min) { level = 'pp-ok'; msg = '已满足最低学分要求'; }
                else { level = 'pp-low'; msg = '距最低要求还差 ' + (min - credits) + ' 分'; }
                if (bar) {
                    bar.style.width = Math.min(100, Math.round(credits * 100 / max)) + '%';
                    bar.className = 'pp-fill ' + level;
                }
                if (note) {
                    note.textContent = msg;
                    note.className = 'pp-note' + (level === 'pp-full' ? ' pp-ok' : level === 'pp-low' ? ' pp-low' : ' pp-ok');
                }
            }
        }).catch(function () { /* 统计接口失败时保留占位，不影响弹窗 */ });
    }
    document.getElementById('openProfileBtn').addEventListener('click', function () {
        showDrop(false); closeAll(); document.getElementById('profileMask').hidden = false;
        loadProfileStats();
    });
    document.getElementById('openPwdBtn').addEventListener('click', function () {
        showDrop(false); closeAll();
        document.getElementById('pwdMask').hidden = false;
        document.getElementById('pwdError').hidden = true;
        document.getElementById('pwdOld').focus();
    });
    document.getElementById('profileClose').addEventListener('click', function () {
        close(document.getElementById('profileMask'));
    });
    document.getElementById('profileToPwd').addEventListener('click', function () {
        close(document.getElementById('profileMask'));
        document.getElementById('pwdMask').hidden = false;
        document.getElementById('pwdError').hidden = true;
        document.getElementById('pwdOld').focus();
    });
    document.getElementById('pwdCancel').addEventListener('click', function () {
        close(document.getElementById('pwdMask'));
    });

    ['pwdOld', 'pwdNew', 'pwdConfirm'].forEach(function (id) {
        document.getElementById(id).addEventListener('input', function () {
            document.getElementById('pwdError').hidden = true;
        });
    });

    function postPassword(url, body, errId, submitBtn, successMsg) {
        var errBox = document.getElementById(errId);
        function fail(msg) { errBox.textContent = msg; errBox.hidden = false; }
        submitBtn.disabled = true;
        var oldText = submitBtn.textContent;
        submitBtn.textContent = '提交中…';
        fetch(ctx + url, {
            method: 'POST',
            credentials: 'same-origin',
            headers: {
                'X-Requested-With': 'XMLHttpRequest',
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
            },
            body: new URLSearchParams(body)
        }).then(function (r) { return r.json(); }).then(function (data) {
            if (data && data.code === 200) {
                closeAll();
                toast(data.msg || successMsg, true);
            } else if (data && data.code === 401) {
                fail(data.msg || '登录已失效，请重新登录');
                setTimeout(function () { window.location.href = ctx + '/login.jsp'; }, 1200);
            } else {
                fail((data && data.msg) || '操作失败，请稍后重试');
            }
        }).catch(function () {
            fail('网络异常，请稍后重试');
        }).finally(function () {
            submitBtn.disabled = false;
            submitBtn.textContent = oldText;
        });
    }

    document.getElementById('pwdForm').addEventListener('submit', function (e) {
        e.preventDefault();
        var oldPwd = document.getElementById('pwdOld').value.trim();
        var newPwd = document.getElementById('pwdNew').value.trim();
        var confirmPwd = document.getElementById('pwdConfirm').value.trim();
        var errBox = document.getElementById('pwdError');
        function fail(msg) { errBox.textContent = msg; errBox.hidden = false; }
        // 与后端 PasswordPolicy 保持一致的强度规则
        function policyError(pwd) {
            if (!pwd) { return '请输入新密码'; }
            if (pwd.length < 8 || pwd.length > 20) { return '新密码长度需为 8-20 位'; }
            if (/\s/.test(pwd)) { return '新密码不能包含空格'; }
            var kinds = 0;
            if (/[A-Z]/.test(pwd)) { kinds++; }
            if (/[a-z]/.test(pwd)) { kinds++; }
            if (/[0-9]/.test(pwd)) { kinds++; }
            if (/[^A-Za-z0-9]/.test(pwd)) { kinds++; }
            if (kinds < 3) { return '新密码需包含大写字母、小写字母、数字、特殊字符中的至少 3 类'; }
            return null;
        }
        if (!oldPwd) { fail('请输入当前密码'); return; }
        var perr = policyError(newPwd);
        if (perr) { fail(perr); return; }
        if (newPwd !== confirmPwd) { fail('两次输入的新密码不一致'); return; }
        if (newPwd === oldPwd) { fail('新密码不能与当前密码相同'); return; }
        postPassword('/student/password', {
            oldPassword: oldPwd, newPassword: newPwd, confirmPassword: confirmPwd
        }, 'pwdError', document.getElementById('pwdSubmit'), '密码修改成功');
    });
})();
</script>
