<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("active", "view");
    String msg = (String) session.getAttribute("msg");
    String msgType = (String) session.getAttribute("msgType");
    boolean ok = "1".equals(request.getParameter("ok"));
    if (msg != null) {
        session.removeAttribute("msg");
        session.removeAttribute("msgType");
    }
    pageContext.setAttribute("flash", msg);
    pageContext.setAttribute("flashType", msgType);
    pageContext.setAttribute("justOk", ok);
    // 按当前日期推算学年学期，与教师端页面保持一致，避免写死
    java.util.Calendar _cal = java.util.Calendar.getInstance();
    int _year = _cal.get(java.util.Calendar.YEAR);
    int _month = _cal.get(java.util.Calendar.MONTH) + 1;
    String _term = _month >= 9
            ? (_year + "-" + (_year + 1) + " 学年 · 第一学期")
            : ((_year - 1) + "-" + _year + " 学年 · 第二学期");
    pageContext.setAttribute("term", _term);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>我的选课 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui422" type="image/x-icon"/>
    <%-- 版本号更新，确保浏览器取到新样式 --%>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>

<%@ include file="_topbar.jsp" %>

<div class="container">

    <div class="page-head">
        <div>
            <h1 class="page-title">我的选课</h1>
            <p class="page-desc">你的本学期课表与选课结果，可在此查看安排或调整课程</p>
        </div>
        <div class="page-meta page-meta-row">
            <div>
                <span class="meta-label">当前学期</span>
                <span class="meta-value"><c:out value="${term}"/></span>
            </div>
            <div>
                <span class="meta-label">选课概览</span>
                <span class="meta-value"><b class="num" id="myCount">${courses.size()}</b> 门 &nbsp;·&nbsp; <b class="num" id="myCredits">${totalCredits}</b> 学分</span>
            </div>
        </div>
    </div>

    <div id="flashBox" class="alert ${flashType eq 'ok' || justOk ? 'alert-ok' : 'alert-err'}" ${empty flash && !justOk ? 'hidden' : ''}><c:out value="${flash}"/></div>

    <!-- 退选确认框：页面内居中，替代浏览器原生 confirm -->
    <div id="confirmMask" class="confirm-mask" hidden>
        <div class="confirm-box" role="dialog" aria-modal="true">
            <h3 class="confirm-title">退选课程</h3>
            <p class="confirm-text">
                <svg class="confirm-icon" viewBox="0 0 20 20" aria-hidden="true">
                    <circle cx="10" cy="10" r="8.2" fill="none" stroke="#E6A23C" stroke-width="1.5"/>
                    <path d="M10 5.6v4.8" stroke="#E6A23C" stroke-width="1.5" stroke-linecap="round"/>
                    <circle cx="10" cy="13.2" r="0.9" fill="#E6A23C"/>
                </svg>
                <span id="confirmText"></span>
            </p>
            <div class="confirm-actions">
                <button type="button" class="btn btn-ghost" id="confirmCancel">取消</button>
                <button type="button" class="btn btn-danger" id="confirmOk">确认退选</button>
            </div>
        </div>
    </div>

    <c:choose>
        <c:when test="${not empty courses}">
            <!-- 选课概览：紧凑信息条 -->
            <div class="overview with-credit">
                <div class="overview-item">
                    <div class="overview-label">上限门数</div>
                    <div class="overview-value num"><span id="ovCount">${courses.size()}</span><small>/ ${maxCourses} 门</small></div>
                </div>
                <div class="overview-item">
                    <div class="overview-label">已获学分</div>
                    <div class="overview-value num"><span id="ovCredits">${totalCredits}</span><small>分</small></div>
                </div>
                <div class="overview-item">
                    <div class="overview-label">每周课次</div>
                    <div class="overview-value num"><span id="ovPeriods">${weekPeriods}</span><small>节</small></div>
                </div>
                <div class="overview-item">
                    <div class="overview-label">授课教师</div>
                    <div class="overview-value num"><span id="ovTeachers">${teacherCount}</span><small>位</small></div>
                </div>
            </div>

            <!-- 本学期学分进度条：上限与预警线均来自 Constants，不在页面写死 -->
            <div class="credit-bar ${totalCredits lt minCredits ? 'is-warn' : (totalCredits ge maxCredits ? 'is-full' : 'is-ok')}" id="creditBar" data-max="${maxCredits}" data-min="${minCredits}">
                <div class="cb-head">
                    <span class="cb-label">本学期修读学分</span>
                    <span class="cb-value"><b class="num" id="cbNow">${totalCredits}</b> / ${maxCredits} 学分</span>
                </div>
                <div class="cb-track"><div class="cb-fill" id="cbFill" style="width:${creditPercent}%"></div></div>
                <div class="cb-note" id="cbNote">
                    <c:choose>
                        <c:when test="${totalCredits lt minCredits}">距培养要求最低 ${minCredits} 学分还差 ${minCredits - totalCredits} 分，建议继续选课</c:when>
                        <c:when test="${totalCredits ge maxCredits}">已达本学期修读上限，无法继续选课</c:when>
                        <c:otherwise>已达到培养要求，还可修读 ${maxCredits - totalCredits} 学分</c:otherwise>
                    </c:choose>
                </div>
            </div>

            <!-- 选课预览：5 时段 × 5 工作日课表 -->
            <div class="card" style="margin-bottom:22px;">
                <div class="print-title"><c:out value="${sessionScope.loginUser.realname}"/> · 本学期课表<span class="sub"><c:out value="${term}"/></span></div>
                <div class="card-head">
                    <h2 class="card-title">选课预览</h2>
                    <div class="head-right">
                        <span class="schedule-note">按上课时间自动排布，共 <b class="num" id="schedCount">${courses.size()}</b> 门课程</span>
                        <button type="button" class="btn btn-ghost btn-mini print-hide" id="btnPrint">打印课表</button>
                    </div>
                </div>
                <div class="schedule-wrap">
                    <table class="schedule" id="scheduleTable">
                        <thead>
                        <tr>
                            <th class="slot-head">时间</th>
                            <th>周一</th>
                            <th>周二</th>
                            <th>周三</th>
                            <th>周四</th>
                            <th>周五</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="row" items="${grid}" varStatus="rs">
                            <tr>
                                <th class="slot-head">
                                    <div class="slot-time">
                                        <span class="idx">第 ${rs.index + 1} 节</span>
                                        <span class="rng">${periods[rs.index]}</span>
                                    </div>
                                </th>
                                <c:forEach var="cell" items="${row}">
                                    <td class="slot">
                                        <c:forEach var="item" items="${cell}">
                                            <div class="slot-course tone-${item.course.colorIndex}" data-cid="<c:out value='${item.course.courseId}'/>">
                                                <span class="course-name"><c:out value="${item.course.courseName}"/></span>
                                                <span class="course-meta"><c:out value="${item.locationText}"/> · <c:out value="${item.course.teacher}"/></span>
                                            </div>
                                        </c:forEach>
                                    </td>
                                </c:forEach>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- 已选课程：与选课页同款表格 -->
            <div class="card print-hide">
                <div class="card-head">
                    <h2 class="card-title">已选课程</h2>
                    <a href="${pageContext.request.contextPath}/student/choose" class="btn btn-ghost btn-mini">继续选课</a>
                </div>
                <div class="table-wrap">
                    <table class="data" id="courseTable">
                        <thead>
                        <tr>
                            <th style="width:96px;">课程编号</th>
                            <th>课程名称</th>
                            <th style="width:96px;">授课教师</th>
                            <th style="width:60px;">学分</th>
                            <th style="width:168px;">上课时间</th>
                            <th style="width:104px;">地点</th>
                            <th style="width:100px;">名额</th>
                            <th style="width:96px;" class="col-act">操作</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="c" items="${courses}">
                            <tr data-id="<c:out value='${c.courseId}'/>" data-teacher="<c:out value='${c.teacher}'/>" data-periods="${c.weekPeriods}"
                                data-key="<c:out value='${c.courseId} ${c.courseName} ${c.teacher}'/>">
                                <td class="num"><c:out value="${c.courseId}"/></td>
                                <td>
                                    <span class="course-name"><c:out value="${c.courseName}"/></span>
                                </td>
                                <td><c:out value="${c.teacher}"/></td>
                                <td class="num"><c:out value="${c.point}"/></td>
                                <td>
                                    <div class="time-list">
                                        <c:forEach var="sc" items="${c.schedules}">
                                            <span><c:out value="${sc.text}"/></span>
                                        </c:forEach>
                                    </div>
                                </td>
                                <td>
                                    <div class="time-list">
                                        <c:forEach var="sc" items="${c.schedules}">
                                            <span><c:out value="${sc.location}"/></span>
                                        </c:forEach>
                                    </div>
                                </td>
                                <td>
                                    <span class="seat-txt num ${c.full ? 'full' : (c.tight ? 'tight' : '')}">${c.selectedCount}/${c.limited}</span>
                                </td>
                                <td class="col-act">
                                    <form action="${pageContext.request.contextPath}/student/drop" method="post"
                                          class="js-ajax" data-act="drop" data-name="<c:out value='${c.courseName}'/>">
                                        <input type="hidden" name="courseId" value="<c:out value='${c.courseId}'/>">
                                        <input type="hidden" name="from" value="view">
                                        <c:choose>
                                            <c:when test="${not empty selectBlockReason}">
                                                <button type="button" class="btn btn-danger btn-mini" disabled title="<c:out value='${selectBlockReason}'/>">退选</button>
                                            </c:when>
                                            <c:otherwise>
                                                <button type="submit" class="btn btn-danger btn-mini">退选</button>
                                            </c:otherwise>
                                        </c:choose>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                    <div class="empty" id="noCourses" hidden>
                        <div class="empty-mark">—</div>
                        <p>已退选全部课程，可前往选课页重新选择</p>
                        <a href="${pageContext.request.contextPath}/student/choose" class="btn btn-primary">去选课</a>
                    </div>
                </div>
            </div>
        </c:when>
        <c:otherwise>
            <div class="card">
                <div class="empty">
                    <div class="empty-mark">—</div>
                    <p>你还没有选择任何课程，去选课页看看感兴趣的课程吧</p>
                    <a href="${pageContext.request.contextPath}/student/choose" class="btn btn-primary">去选课</a>
                </div>
            </div>
        </c:otherwise>
    </c:choose>

</div>

<script>
(function () {
    var ctx = '${pageContext.request.contextPath}';
    var flashBox = document.getElementById('flashBox');
    var confirmMask = document.getElementById('confirmMask');
    var confirmText = document.getElementById('confirmText');
    var confirmOk = document.getElementById('confirmOk');
    var confirmCancel = document.getElementById('confirmCancel');
    var table = document.getElementById('courseTable');

    function setText(id, val) {
        var el = document.getElementById(id);
        if (el) { el.textContent = val; }
    }

    // 进度条三态配色：未达最低=橙，达标(含修满)=绿。用内联样式直接上色，不受 CSS 缓存影响
    var CREDIT = {
        warn:  { fill: '#E67700', track: '#FBEAD3', text: '#E67700' },
        ok:    { fill: '#4CAF50', track: '#EAF5EB', text: '#2E7D32' }
    };
    function paintCredit(bar, level) {
        var theme = level === 'warn' ? CREDIT.warn : CREDIT.ok;
        var fill = document.getElementById('cbFill');
        var nowEl = document.getElementById('cbNow');
        var noteEl = document.getElementById('cbNote');
        if (fill) {
            fill.style.backgroundColor = theme.fill;
            fill.parentNode.style.backgroundColor = theme.track;
        }
        if (nowEl) { nowEl.style.color = theme.text; }
        if (noteEl) { noteEl.style.color = theme.text; }
    }
    // 页面载入即按当前学分上色，确保首屏颜色正确且不依赖缓存
    (function initCreditColor() {
        var bar = document.getElementById('creditBar');
        if (!bar) { return; }
        var now = parseInt(document.getElementById('cbNow').textContent, 10) || 0;
        var min = parseInt(bar.getAttribute('data-min'), 10) || 8;
        paintCredit(bar, now < min ? 'warn' : 'ok');
    })();

    // 退选后同步刷新学分进度条：百分比、文案、预警态都按剩余学分重算
    function updateCreditBar(now) {
        var bar = document.getElementById('creditBar');
        if (!bar) { return; }
        var max = parseInt(bar.getAttribute('data-max'), 10) || 20;
        var min = parseInt(bar.getAttribute('data-min'), 10) || 8;
        setText('cbNow', now);
        var fill = document.getElementById('cbFill');
        if (fill) {
            var pct = Math.max(0, Math.min(100, Math.round(now * 100 / max)));
            fill.style.width = pct + '%';
        }
        var note;
        if (now < min) {
            note = '距培养要求最低 ' + min + ' 学分还差 ' + (min - now) + ' 分，建议继续选课';
        } else if (now >= max) {
            note = '已达本学期修读上限，无法继续选课';
        } else {
            note = '已达到培养要求，还可修读 ' + (max - now) + ' 学分';
        }
        setText('cbNote', note);
        // 内联上色，实时联动，不受 CSS 缓存影响
        var level = now < min ? 'warn' : 'ok';
        paintCredit(bar, level);
        bar.classList.toggle('is-warn', now < min);
        bar.classList.toggle('is-ok', now >= min && now < max);
        bar.classList.toggle('is-full', now >= max);
    }

    // 顶部 toast：出现后 3 秒淡出，浮层不占布局，不推动内容
    var toastTimer;
    function showFlash(msg, ok) {
        if (!flashBox) { return; }
        clearTimeout(toastTimer);
        flashBox.textContent = msg;
        flashBox.className = 'alert ' + (ok ? 'alert-ok' : 'alert-err');
        flashBox.hidden = false;
        toastTimer = setTimeout(function () {
            flashBox.classList.add('toast-out');
            setTimeout(function () {
                flashBox.hidden = true;
                flashBox.classList.remove('toast-out');
            }, 250);
        }, 3000);
    }
    if (flashBox && !flashBox.hidden) {
        showFlash(flashBox.textContent, flashBox.classList.contains('alert-ok'));
    }

    // 页面内确认框，返回 Promise，替代原生 confirm
    function askConfirm(text) {
        return new Promise(function (resolve) {
            confirmText.textContent = text;
            confirmMask.hidden = false;
            function done(result) {
                confirmMask.hidden = true;
                confirmOk.onclick = null;
                confirmCancel.onclick = null;
                resolve(result);
            }
            confirmOk.onclick = function () { done(true); };
            confirmCancel.onclick = function () { done(false); };
        });
    }

    // 退选成功后：移除表格行与课表课程格，并按剩余行重算概览数字
    function applyDrop(cid, data) {
        if (table) {
            var rows = table.tBodies[0].rows;
            for (var i = rows.length - 1; i >= 0; i--) {
                if (rows[i].getAttribute('data-id') === cid) {
                    table.tBodies[0].deleteRow(i);
                }
            }
        }
        var slots = document.querySelectorAll('.slot-course[data-cid="' + cid + '"]');
        for (var j = 0; j < slots.length; j++) { slots[j].parentNode.removeChild(slots[j]); }

        setText('myCount', data.myCount);
        setText('myCredits', data.myCredits);
        setText('ovCount', data.myCount);
        setText('ovCredits', data.myCredits);
        setText('schedCount', data.myCount);
        updateCreditBar(data.myCredits);

        if (table) {
            var left = table.tBodies[0].rows;
            var periods = 0;
            for (var pIdx = 0; pIdx < left.length; pIdx++) {
                periods += parseInt(left[pIdx].getAttribute('data-periods'), 10) || 0;
            }
            setText('ovPeriods', periods);
            var teachers = {};
            for (var k = 0; k < left.length; k++) {
                var t = left[k].getAttribute('data-teacher');
                if (t) { teachers[t] = 1; }
            }
            setText('ovTeachers', Object.keys(teachers).length);

            var noCourses = document.getElementById('noCourses');
            if (noCourses) { noCourses.hidden = left.length > 0; }
        }
    }

    // 用 URL 编码提交，避免 multipart 导致参数取不到
    function submitForm(form, btn) {
        if (btn) { btn.disabled = true; }
        var cid = form.querySelector('input[name="courseId"]').value;
        var params = new URLSearchParams();
        var fields = form.querySelectorAll('input[name]');
        for (var i = 0; i < fields.length; i++) {
            params.append(fields[i].name, fields[i].value);
        }
        fetch(form.action, {
            method: 'POST',
            body: params.toString(),
            headers: {
                'X-Requested-With': 'XMLHttpRequest',
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8'
            }
        }).then(function (r) { return r.json(); })
          .then(function (data) {
              if (!data || typeof data.code === 'undefined') {
                  showFlash('操作失败，请稍后重试', false);
                  return;
              }
              if (data.code === 401) {
                  showFlash(data.msg || '登录已失效，请重新登录', false);
                  setTimeout(function () { window.location.href = ctx + '/login.jsp'; }, 1200);
                  return;
              }
              if (data.code === 200 && data.data) {
                  applyDrop(cid, data.data);
              }
              showFlash(data.msg || (data.code === 200 ? '操作成功' : '操作失败，请稍后重试'), data.code === 200);
          }).catch(function () {
              showFlash('网络异常，请稍后重试', false);
          }).then(function () {
              if (btn && btn.parentNode) { btn.disabled = false; }
          });
    }

    // 打印课表：调用浏览器原生打印，打印版式由 app.css 的 @media print 控制
    var printBtn = document.getElementById('btnPrint');
    if (printBtn) {
        printBtn.addEventListener('click', function () { window.print(); });
    }

    document.addEventListener('submit', function (e) {
        var form = e.target;
        if (!form.classList || !form.classList.contains('js-ajax')) { return; }
        e.preventDefault();
        var btn = form.querySelector('button');
        askConfirm('退选后需重新选课，确定退选《' + (form.getAttribute('data-name') || '该课程') + '》吗？').then(function (yes) {
            if (yes) { submitForm(form, btn); }
        });
    });
})();
</script>

</body>
</html>
