<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    // 取出登录后可能残留的提示并清理，避免刷新重复显示；
    // 非 AJAX 表单提交失败时 Servlet 会把提示放在 request 域并转发回本页，优先读取 request 域
    String msg = (String) request.getAttribute("msg");
    String msgType = (String) request.getAttribute("msgType");
    if (msg == null) { msg = (String) session.getAttribute("msg"); }
    if (msgType == null) { msgType = (String) session.getAttribute("msgType"); }
    if (session.getAttribute("msg") != null) {
        session.removeAttribute("msg");
        session.removeAttribute("msgType");
    }
    // 退出成功：Session 已失效，用一次性查询参数提示，地址栏随后由脚本清理
    if ("1".equals(request.getParameter("logout"))) {
        msg = "已安全退出登录";
        msgType = "ok";
    }
    pageContext.setAttribute("flash", msg);
    pageContext.setAttribute("flashOk", "ok".equals(msgType));

    String username = (String) request.getAttribute("username");
    String role = (String) request.getAttribute("role");
    // 学生是绝大多数用户，首次进入默认选中「学生」；登录失败回显时仍保留用户实际选择。
    if (role == null || role.trim().isEmpty()) { role = "0"; }
    // 当前学期由后端 LoginTermFilter 注入 request（TermUtil 按日期计算），页面只负责显示。
    // 兜底：容器未重新加载新 Filter 时，仍由后端 TermUtil 计算，绝不接受前端传参。
    if (request.getAttribute("term") == null) {
        request.setAttribute("term", com.course.util.TermUtil.currentTerm());
    }
    // 学分/门数范围同样由后端常量注入，页面不写死，前端无法篡改
    request.setAttribute("minCredits", com.course.util.Constants.MIN_CREDITS);
    request.setAttribute("maxCredits", com.course.util.Constants.MAX_CREDITS);
    request.setAttribute("maxCourses", com.course.util.Constants.MAX_COURSES_PER_TERM);
%>
<!DOCTYPE html>
<html lang="zh-CN" class="login-shell">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>登录 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui422" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261217ui478">
</head>
<body class="login-page">

    <!-- 登录结果提示：页面顶部居中 Toast -->
    <div class="login-toast ${flashOk ? 'is-ok' : ''}" id="loginNotice" role="alert" aria-live="assertive" <c:if test="${empty flash}">hidden</c:if>>
        <svg class="toast-icon" viewBox="0 0 20 20" aria-hidden="true">
            <circle cx="10" cy="10" r="8.2"/>
            <path class="toast-bang" d="M10 5.8v4.6"/>
            <circle class="dot toast-bang" cx="10" cy="13.1" r="0.9"/>
            <path class="toast-check" d="M6.4 10.2l2.4 2.4 4.8-4.9"/>
        </svg>
        <span class="toast-text"><c:out value="${flash}"/></span>
        <button type="button" class="toast-close" id="toastClose" aria-label="关闭提示">&times;</button>
    </div>

    <!-- 企业后台登录：整页只有一张卡，左栏品牌与信息，右栏登录表单 -->
    <main class="ent-main">
      <div class="ent-shell">
        <section class="ent-brief" aria-labelledby="entBriefTitle">
            <div class="ent-brief-top">
                <img class="ent-brief-logo" src="${pageContext.request.contextPath}/assets/img/logo-64.png?v=20261215ui422" alt=""/>
                <span class="ent-brief-name">在线选课系统</span>
                <span class="ent-brief-term"><c:out value="${term}"/></span>
            </div>

            <div class="ent-brief-body">
                <p class="ent-brief-eyebrow">教务服务</p>
                <h1 id="entBriefTitle">每一门课，<span class="h1-line">都值得<em>认真选择</em></span></h1>
                <p class="ent-lede">选课、退课与课表查询，全程在线办理。</p>
                <p class="ent-subline"><span>名额更新</span><span>冲突检测</span><span>学分监测</span></p>
            </div>
        </section>

        <section class="ent-auth" aria-label="账号登录">
            <div class="login-form-box">
                <div class="ent-card-head">
                    <div>
                        <h2>登录控制台</h2>
                        <p>请使用校园统一身份认证账号登录</p>
                    </div>
                </div>

                <div class="form-tabs" aria-label="登录身份">
                    <div class="role-opt">
                        <input type="radio" id="role-student" name="role" value="0"
                               <%= "0".equals(role) ? "checked" : "" %>>
                        <label for="role-student">学生登录</label>
                    </div>
                    <div class="role-opt">
                        <input type="radio" id="role-teacher" name="role" value="1"
                               <%= "1".equals(role) ? "checked" : "" %>>
                        <label for="role-teacher">教师登录</label>
                    </div>
                </div>
                <div class="field-error" id="role-error"></div>

                <form action="${pageContext.request.contextPath}/login" method="post" novalidate>
                    <div class="form-group">
                        <label class="field-label" for="username" id="usernameLabel">学号</label>
                        <div class="input-shell">
                            <svg class="input-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <circle cx="12" cy="8" r="3.5"/>
                                <path d="M5.5 19c.8-3.4 3.3-5.2 6.5-5.2s5.7 1.8 6.5 5.2"/>
                            </svg>
                            <input type="text" id="username" name="username" class="form-control"
                                   placeholder="请输入学号"
                                   value="<c:out value='<%= username == null ? "" : username %>'/>" autocomplete="username">
                        </div>
                        <div class="field-error" id="username-error"></div>
                    </div>

                    <div class="form-group">
                        <label class="field-label" for="password">密码</label>
                        <div class="input-shell">
                            <svg class="input-icon" viewBox="0 0 24 24" aria-hidden="true">
                                <rect x="5" y="10" width="14" height="9" rx="1.5"/>
                                <path d="M8 10V7.5a4 4 0 0 1 8 0V10"/>
                            </svg>
                            <input type="password" id="password" name="password" class="form-control"
                                   placeholder="请输入密码" autocomplete="current-password">
                            <button type="button" class="pwd-toggle" id="pwdToggle" aria-label="显示密码" title="显示密码">
                                <svg class="pwd-eye" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M2 12s3.6-6.5 10-6.5 10 6.5 10 6.5-3.6 6.5-10 6.5S2 12 2 12Z"/>
                                    <circle cx="12" cy="12" r="3"/>
                                </svg>
                                <svg class="pwd-eye-off" viewBox="0 0 24 24" aria-hidden="true">
                                    <path d="M2 12s3.6-6.5 10-6.5 10 6.5 10 6.5-3.6 6.5-10 6.5S2 12 2 12Z"/>
                                    <circle cx="12" cy="12" r="3"/>
                                    <path d="M3 3l18 18"/>
                                </svg>
                            </button>
                        </div>
                        <div class="field-error" id="password-error"></div>
                    </div>

                    <div class="form-group captcha-group">
                        <label class="field-label" for="captcha">验证码</label>
                        <div class="captcha-row">
                            <div class="input-shell captcha-input">
                                <svg class="input-icon" viewBox="0 0 24 24" aria-hidden="true">
                                    <rect x="4" y="5" width="16" height="14" rx="2"/>
                                    <path d="M8 10h8M8 14h5"/>
                                </svg>
                                <input type="text" id="captcha" name="captcha" class="form-control"
                                       placeholder="请输入四位数字" maxlength="4" inputmode="numeric"
                                       autocomplete="off">
                            </div>
                            <img id="captchaImg" class="captcha-img"
                                 src="${pageContext.request.contextPath}/captcha?t=<%= System.currentTimeMillis() %>"
                                 alt="点击刷新验证码" title="点击刷新验证码">
                        </div>
                        <div class="field-error" id="captcha-error"></div>
                    </div>

                    <div class="login-actions">
                        <button type="submit" class="btn btn-primary btn-block" id="loginBtn">
                            <span class="btn-label">登录</span>
                            <span class="btn-mask" aria-hidden="true"><span class="btn-spinner"></span></span>
                        </button>
                    </div>
                </form>

                <ul class="login-help">
                    <li>请使用本人学号或工号登录，勿借用他人账号</li>
                    <li>如遇登录问题，请联系教务处或课程教师</li>
                </ul>
            </div>
        </section>
      </div>
    </main>

    <footer class="ent-footer">
        <span>© 2026 教务处 · 在线选课系统 版权所有</span>
        <span>技术支持：信息中心</span>
    </footer>

<script>
    (function () {
        var form = document.querySelector('.login-form-box form');
        var username = document.getElementById('username');
        var password = document.getElementById('password');
        var captcha = document.getElementById('captcha');
        var pwdToggle = document.getElementById('pwdToggle');
        var roles = document.querySelectorAll('input[name="role"]');
        var notice = document.getElementById('loginNotice');
        var loginBtn = document.getElementById('loginBtn');
        var usernameLabel = document.getElementById('usernameLabel');

        // 学生填学号、教师填工号：标签、占位文案与校验提示都跟随身份切换
        function currentAccountName() {
            var checked = document.querySelector('input[name="role"]:checked');
            var v = checked ? checked.value : '0';
            return v === '1' ? '工号' : '学号';
        }
        function currentAccountHint() {
            var name = currentAccountName();
            return name === '工号' ? '请输入教师工号' : '请输入学号';
        }
        function syncAccountField() {
            var name = currentAccountName();
            var hint = currentAccountHint();
            username.placeholder = hint;
            username.setAttribute('aria-label', hint);
            if (usernameLabel) { usernameLabel.textContent = name; }
        }
        syncAccountField();

        function refreshCaptcha() {
            var img = document.getElementById('captchaImg');
            img.src = '${pageContext.request.contextPath}/captcha?t=' + Date.now();
            // 轻微淡入，让"已换新图"看得见（主流做法，不做夸张动画）
            img.classList.remove('is-refreshing');
            void img.offsetWidth;
            img.classList.add('is-refreshing');
        }
        var toastTimer = null;
        function showNotice(msg, ok) {
            var text = notice.querySelector('.toast-text');
            notice.classList.toggle('is-ok', !!ok);
            if (toastTimer) { clearTimeout(toastTimer); toastTimer = null; }
            if (!msg) {
                notice.classList.remove('is-visible');
                // 等退场动画结束再隐藏，避免闪烁
                toastTimer = setTimeout(function () { notice.hidden = true; }, 220);
                return;
            }
            if (text) { text.textContent = msg; }
            notice.hidden = false;
            void notice.offsetWidth; // 重置动画
            notice.classList.add('is-visible');
            // 主流 Toast 自动消失；鼠标悬停时暂停由 CSS animation-play-state 处理
            toastTimer = setTimeout(function () { hideNotice(); }, 5000);
        }
        function hideNotice() { showNotice(''); }
        var toastClose = document.getElementById('toastClose');
        if (toastClose) { toastClose.addEventListener('click', hideNotice); }
        // 页面加载时若服务端已带提示，走统一显示逻辑（含自动消失）
        if (notice && !notice.hidden) {
            var initialMsg = notice.querySelector('.toast-text');
            showNotice(initialMsg ? initialMsg.textContent : '', ${flashOk});
        }
        // 退出提示只看一次：清理地址栏参数，刷新登录页不再重复提示
        if (window.location.search.indexOf('logout=1') >= 0 && window.history.replaceState) {
            window.history.replaceState(null, '', window.location.pathname);
        }

        function setLoginLoading(loading) {
            loginBtn.disabled = loading;
            loginBtn.classList.toggle('is-loading', loading);
            loginBtn.setAttribute('aria-busy', loading ? 'true' : 'false');
            var label = loginBtn.querySelector('.btn-label');
            if (label) { label.textContent = loading ? '登录中…' : '登录'; }
        }

        // 转圈最短显示时间：登录请求可能只有几毫秒，保证 loading 看得见，避免闪烁
        var MIN_LOADING_MS = 600;
        var loginStartedAt = 0;
        function afterMinLoading(fn) {
            var rest = Math.max(0, MIN_LOADING_MS - (Date.now() - loginStartedAt));
            setTimeout(fn, rest);
        }

        // 点击验证码图片刷新；学生端与教师端共用这一个登录入口
        document.getElementById('captchaImg').addEventListener('click', refreshCaptcha);

        // 左侧 CTA：聚焦到用户名，作为「开始选课」的实际入口
        var introCta = document.getElementById('introCta');
        if (introCta) {
            introCta.addEventListener('click', function () { username.focus(); });
        }

        // 只允许输入四位数字，和 Servlet 生成规则保持一致
        captcha.addEventListener('input', function () {
            this.value = this.value.replace(/\D/g, '').slice(0, 4);
        });

        // 密码可见性切换：图标按钮，保持原生 input 行为，不影响提交与校验
        if (pwdToggle) {
            pwdToggle.addEventListener('click', function () {
                var show = password.type === 'password';
                password.type = show ? 'text' : 'password';
                pwdToggle.classList.toggle('is-visible', show);
                pwdToggle.setAttribute('aria-label', show ? '隐藏密码' : '显示密码');
                pwdToggle.setAttribute('title', show ? '隐藏密码' : '显示密码');
                password.focus();
            });
        }

        // 字段级校验：不弹浏览器气泡，直接在对应字段下方显示具体提示
        function setError(name, message) {
            var box = document.getElementById(name + '-error');
            var input = document.getElementById(name) || document.querySelector('input[name="' + name + '"]');
            if (box) {
                box.textContent = message || '';
                box.classList.toggle('show', !!message);
            }
            if (input) {
                input.classList.toggle('input-error', !!message);
            }
        }

        function check() {
            // 一次只提示第一个不合法的字段，避免多条红字同时出现
            ['username', 'password', 'role', 'captcha'].forEach(function (name) {
                setError(name, '');
            });

            var uname = username.value.trim();
            var pwd = password.value;
            var accountName = currentAccountName();
            var accountHint = currentAccountHint();
            var rules = [
                { name: 'username', ok: uname !== '', msg: accountHint },
                { name: 'username', ok: /^[A-Za-z0-9_]+$/.test(uname), msg: accountName + '只能输入字母、数字或下划线' },
                { name: 'username', ok: uname.length >= 4 && uname.length <= 20, msg: accountName + '长度为 4-20 位' },
                { name: 'password', ok: pwd !== '', msg: '请输入密码' },
                { name: 'password', ok: pwd.length <= 64, msg: '密码长度不能超过 64 位' },
                { name: 'role', ok: !!document.querySelector('input[name="role"]:checked'), msg: '请选择登录身份' },
                { name: 'captcha', ok: captcha.value.length === 4, msg: '请输入四位数字验证码' }
            ];

            for (var i = 0; i < rules.length; i++) {
                if (!rules[i].ok) {
                    setError(rules[i].name, rules[i].msg);
                    var target = document.getElementById(rules[i].name)
                              || document.querySelector('input[name="' + rules[i].name + '"]');
                    if (target) { target.focus(); }
                    return false;
                }
            }
            return true;
        }

        form.addEventListener('submit', function (e) {
            e.preventDefault();
            hideNotice();
            if (!check()) { return; }
            loginStartedAt = Date.now();
            setLoginLoading(true);

            var params = new URLSearchParams();
            params.append('username', username.value.trim());
            params.append('password', password.value);
            var role = document.querySelector('input[name="role"]:checked');
            params.append('role', role ? role.value : '');
            params.append('captcha', captcha.value.trim());

            console.time('login-request');
            fetch(form.action, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                    'X-Requested-With': 'XMLHttpRequest'
                },
                body: params.toString()
            }).then(function (r) {
                return r.json();
            }).then(function (data) {
                console.timeEnd('login-request');
                if (data && data.code === 200) {
                    // 成功保持转圈直到跳转，但仍等最短显示时间，避免一闪而过
                    afterMinLoading(function () { window.location.href = (data.data && data.data.redirect) || form.action; });
                    return;
                }
                var msg = (data && data.msg) ? data.msg : '登录失败，请稍后重试';
                var field = (data && data.data && data.data.field) ? data.data.field : '';
                // 验证码一次性：只要本次走到后端校验且失败，立即换图并清空，
                // 不等转圈结束——输错瞬间就能看到新验证码，避免"没刷新"的错觉
                captcha.value = '';
                refreshCaptcha();

                // 失败：立即恢复按钮，不等待转圈
                setLoginLoading(false);

                if (field === 'captcha') {
                    // 验证码错误就地显示在输入框下方，不占用顶部 Alert
                    hideNotice();
                    setError('captcha', msg);
                    captcha.focus();
                } else {
                    // 用户名/密码等整体错误仍走顶部 Alert
                    showNotice(msg);
                    setError('captcha', '');
                    if (field === 'password') {
                        // 用户名/密码类错误才清空密码
                        password.value = '';
                        password.focus();
                    } else {
                        var target = document.getElementById(field)
                                  || document.querySelector('input[name="' + field + '"]');
                        if (target) { target.focus(); }
                    }
                }
            }).catch(function () {
                console.timeEnd('login-request');
                captcha.value = '';
                refreshCaptcha();
                setLoginLoading(false);
                showNotice('登录请求失败，请稍后重试');
            });
        });

        // 用户开始修正时立即清除该字段的错误，避免提示残留
        username.addEventListener('input', function () { setError('username', ''); hideNotice(); });
        password.addEventListener('input', function () { setError('password', ''); hideNotice(); });
        captcha.addEventListener('input', function () { setError('captcha', ''); hideNotice(); });
        roles.forEach(function (r) {
            r.addEventListener('change', function () {
                setError('role', '');
                setError('username', '');
                hideNotice();
                syncAccountField();
            });
        });
    })();
</script>
</body>
</html>
