<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ page import="com.course.entity.User" %>
<%--
  管理端顶栏账号组件（教师端与管理端共用片段）：
  - 管理员：与教师端一致的可高亮姓名（悬停变主题色 + 浅底矩形），不做下拉；
    退出登录、修改密码入口在左侧栏底部与「系统管理」分组中（保持不变）。
  - 教师：账号下拉菜单（修改密码、退出登录）+ 修改密码弹窗。
    个人信息为本页顶栏账号下拉中的独立页面入口（/teacher/profile），不再在此复用学生端弹窗组件；左栏不再单设「个人中心」分组。
--%>
<%
    User __au = (User) session.getAttribute("loginUser");
    if (__au != null) {
        pageContext.setAttribute("__au", __au);
        pageContext.setAttribute("__isAdmin", __au.isAdmin());
        String __initial = "用";
        if (__au.getRealname() != null && !__au.getRealname().trim().isEmpty()) {
            __initial = __au.getRealname().trim().substring(0, 1);
        }
        pageContext.setAttribute("__initial", __initial);
    }
%>
<c:choose>
    <c:when test="${__isAdmin}">
        <%-- 管理员：保持原样，纯文本高亮姓名，无下拉 --%>
        <span class="admin-user-name" title="<c:out value='${__au.realname}'/>"><c:out value="${__au.realname}"/></span>
    </c:when>
    <c:otherwise>
        <%-- 教师：账号下拉菜单（个人信息 → 独立页面 /teacher/profile；修改密码弹窗、退出登录） --%>
        <div class="user-menu" id="staffUserMenu">
            <button type="button" class="user-name-btn" id="staffUserTrigger"
                    aria-haspopup="true" aria-expanded="false" title="账号菜单">
                <c:out value="${__au.realname}"/>
                <svg class="user-caret" viewBox="0 0 16 16" aria-hidden="true"><path d="M4 6l4 4 4-4" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>
            </button>
            <div class="user-drop" id="staffUserDrop" hidden>
                <div class="user-drop-card">
                    <span class="user-drop-avatar" aria-hidden="true"><c:out value="${__initial}"/></span>
                    <span class="user-drop-meta">
                        <strong><c:out value="${__au.realname}"/></strong>
                        <span><c:out value="${__au.roleName}"/> · <span class="num-tabular"><c:out value="${__au.username}"/></span></span>
                    </span>
                </div>
                <div class="user-drop-sep"></div>
                <div class="user-drop-menu">
                    <a class="user-drop-item" href="${pageContext.request.contextPath}/teacher/profile">
                        <svg viewBox="0 0 16 16" aria-hidden="true"><circle cx="8" cy="5.4" r="2.4"/><path d="M3.2 13.3a4.8 4.8 0 0 1 9.6 0"/></svg>
                        <span>个人信息</span>
                    </a>
                    <button type="button" class="user-drop-item" id="staffOpenPwdBtn">
                        <svg viewBox="0 0 16 16" aria-hidden="true"><rect x="3.3" y="7" width="9.4" height="6.6" rx="1.3"/><path d="M5.5 7V5.3a2.5 2.5 0 0 1 5 0V7"/></svg>
                        <span>修改密码</span>
                    </button>
                    <div class="user-drop-sep"></div>
                    <a class="user-drop-item" href="${pageContext.request.contextPath}/logout">
                        <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M6.2 3.2H3.4v9.6h2.8"/><path d="M9.2 5.4 11.8 8l-2.6 2.6"/><path d="M11.8 8H6"/></svg>
                        <span>退出登录</span>
                    </a>
                </div>
            </div>
        </div>

        <!-- 个人信息走上方下拉的独立页面入口；此处仅保留修改密码弹窗（独立 ID 避免与 security.jsp 冲突） -->
        <div id="staffPwdMask" class="pwd-mask" hidden>
            <div class="pwd-box" role="dialog" aria-modal="true" aria-labelledby="staffPwdTitle">
                <div class="modal-head">
                    <h3 class="pwd-title" id="staffPwdTitle">修改密码</h3>
                    <button type="button" class="modal-close" id="staffPwdX" aria-label="关闭">
                        <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M4 4l8 8M12 4l-8 8"/></svg>
                    </button>
                </div>
                <div class="modal-body">
                    <p class="pwd-desc">修改后请使用新密码重新登录</p>
                    <form id="staffPwdForm" class="pwd-form" autocomplete="off">
                        <label for="staffPwdOld">当前密码</label>
                        <div class="pwd-field">
                            <input type="password" id="staffPwdOld" name="oldPassword" class="form-control" autocomplete="current-password" data-lpignore="true" data-1p-ignore="true">
                            <button type="button" class="pwd-eye" data-eye="staffPwdOld" aria-label="显示当前密码" aria-pressed="false">
                                <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                                <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                            </button>
                        </div>
                        <label for="staffPwdNew">新密码<span class="pwd-hint num-tabular">8–20 位，至少 3 类字符</span></label>
                        <div class="pwd-field">
                            <input type="password" id="staffPwdNew" name="newPassword" class="form-control" autocomplete="new-password" data-lpignore="true" data-1p-ignore="true">
                            <button type="button" class="pwd-eye" data-eye="staffPwdNew" aria-label="显示新密码" aria-pressed="false">
                                <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                                <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                            </button>
                        </div>
                        <label for="staffPwdConfirm">确认新密码</label>
                        <div class="pwd-field">
                            <input type="password" id="staffPwdConfirm" name="confirmPassword" class="form-control" autocomplete="new-password" data-lpignore="true" data-1p-ignore="true">
                            <button type="button" class="pwd-eye" data-eye="staffPwdConfirm" aria-label="显示确认密码" aria-pressed="false">
                                <svg class="eye-open" viewBox="0 0 24 24" aria-hidden="true"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6z"/><circle cx="12" cy="12" r="2.6"/></svg>
                                <svg class="eye-off" viewBox="0 0 24 24" aria-hidden="true" hidden><path d="M3 3l18 18"/><path d="M10.6 6.2A10.9 10.9 0 0 1 12 6c6.5 0 10 6 10 6a17 17 0 0 1-3.2 3.8M6.2 8.2A16.8 16.8 0 0 0 2 12s3.5 6 10 6c1.6 0 3-.4 4.2-1"/></svg>
                            </button>
                        </div>
                        <p id="staffPwdMatch" class="pwd-match" role="status" hidden></p>
                        <p id="staffPwdError" class="pwd-error" role="alert" hidden></p>
                    </form>
                </div>
                <div class="modal-foot">
                    <button type="button" class="btn btn-ghost" id="staffPwdCancel">取消</button>
                    <button type="submit" form="staffPwdForm" class="btn btn-primary" id="staffPwdSubmit">确认修改</button>
                </div>
            </div>
        </div>

        <script>
        (function () {
            var ctx = '${pageContext.request.contextPath}';
            var menu = document.getElementById('staffUserMenu');
            var trigger = document.getElementById('staffUserTrigger');
            var drop = document.getElementById('staffUserDrop');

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
            var allMasks = ['staffPwdMask'].map(function (id) {
                var mask = document.getElementById(id);
                mask.addEventListener('click', function (e) { if (e.target === mask) { close(mask); } });
                return mask;
            });
            function close(mask) {
                mask.hidden = true;
                var f = mask.querySelector('form');
                if (f) { f.reset(); }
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
                var match = document.getElementById('staffPwdMatch');
                if (match) { match.hidden = true; match.textContent = ''; }
                var err = document.getElementById('staffPwdError');
                if (err) { err.hidden = true; err.textContent = ''; }
            }
            function closeAll() { allMasks.forEach(function (m) { close(m); }); }

            trigger.addEventListener('click', function (e) {
                e.stopPropagation();
                showDrop(drop.hidden);
            });
            // 捕获阶段处理：即使其他组件（如铃铛按钮）stopPropagation，点击其外部也能收起账号卡片
            document.addEventListener('click', function (e) {
                if (menu && !menu.contains(e.target)) { showDrop(false); }
            }, true);
            document.addEventListener('keydown', function (e) {
                if (e.key === 'Escape') { closeAll(); showDrop(false); }
            });
            // 浏览器后退/前进从缓存恢复页面时，强制收起卡片，避免停留在展开状态
            window.addEventListener('pageshow', function () { showDrop(false); });
            window.addEventListener('pagehide', function () { showDrop(false); });

            document.getElementById('staffOpenPwdBtn').addEventListener('click', function () {
                showDrop(false); closeAll();
                document.getElementById('staffPwdMask').hidden = false;
                document.getElementById('staffPwdError').hidden = true;
                document.getElementById('staffPwdOld').focus();
            });
            document.getElementById('staffPwdX').addEventListener('click', function () {
                close(document.getElementById('staffPwdMask'));
            });
            document.getElementById('staffPwdCancel').addEventListener('click', function () {
                close(document.getElementById('staffPwdMask'));
            });
            // 密码框眼睛：点击切换明文/密文，关闭弹窗时恢复密文
            var staffPwdMask = document.getElementById('staffPwdMask');
            Array.prototype.forEach.call(staffPwdMask.querySelectorAll('.pwd-eye'), function (btn) {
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
            var staffNew = document.getElementById('staffPwdNew');
            var staffConfirm = document.getElementById('staffPwdConfirm');
            var staffMatch = document.getElementById('staffPwdMatch');
            function checkStaffMatch() {
                if (!staffNew || !staffConfirm || !staffMatch) { return; }
                var value = staffConfirm.value.trim();
                if (!value) {
                    staffMatch.hidden = true;
                    staffMatch.textContent = '';
                    staffConfirm.removeAttribute('aria-invalid');
                    return;
                }
                var same = value === staffNew.value.trim();
                staffMatch.textContent = same ? '两次输入的新密码一致' : '两次输入的新密码不一致';
                staffMatch.className = 'pwd-match ' + (same ? 'ok' : 'bad');
                staffMatch.hidden = false;
                if (same) { staffConfirm.removeAttribute('aria-invalid'); }
                else { staffConfirm.setAttribute('aria-invalid', 'true'); }
            }
            ['staffPwdOld', 'staffPwdNew', 'staffPwdConfirm'].forEach(function (id) {
                document.getElementById(id).addEventListener('input', function () {
                    document.getElementById('staffPwdError').hidden = true;
                    checkStaffMatch();
                });
            });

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
            document.getElementById('staffPwdForm').addEventListener('submit', function (e) {
                e.preventDefault();
                var oldPwd = document.getElementById('staffPwdOld').value.trim();
                var newPwd = document.getElementById('staffPwdNew').value.trim();
                var confirmPwd = document.getElementById('staffPwdConfirm').value.trim();
                var errBox = document.getElementById('staffPwdError');
                function fail(msg) { errBox.textContent = msg; errBox.hidden = false; }
                if (!oldPwd) { fail('请输入当前密码'); return; }
                var perr = policyError(newPwd);
                if (perr) { fail(perr); return; }
                if (newPwd !== confirmPwd) { fail('两次输入的新密码不一致'); return; }
                if (newPwd === oldPwd) { fail('新密码不能与当前密码相同'); return; }
                var btn = document.getElementById('staffPwdSubmit');
                btn.disabled = true;
                var oldText = btn.textContent;
                btn.textContent = '提交中…';
                fetch(ctx + '/teacher/security', {
                    method: 'POST', credentials: 'same-origin',
                    headers: {
                        'X-Requested-With': 'XMLHttpRequest',
                        'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
                    },
                    body: new URLSearchParams({
                        oldPassword: oldPwd, newPassword: newPwd, confirmPassword: confirmPwd
                    })
                }).then(function (r) { return r.json(); }).then(function (d) {
                    if (d && d.code === 200) {
                        closeAll();
                        toast(d.msg || '密码修改成功', true);
                    } else if (d && d.code === 401) {
                        fail(d.msg || '登录已失效，请重新登录');
                        setTimeout(function () { window.location.href = ctx + '/login.jsp'; }, 1200);
                    } else {
                        fail((d && d.msg) || '操作失败，请稍后重试');
                    }
                }).catch(function () {
                    fail('网络异常，请稍后重试');
                }).finally(function () {
                    btn.disabled = false; btn.textContent = oldText;
                });
            });
        })();
        </script>
    </c:otherwise>
</c:choose>
