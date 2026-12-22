<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("active", "choose");
    String msg = (String) session.getAttribute("msg");
    String msgType = (String) session.getAttribute("msgType");
    if (msg != null) {
        session.removeAttribute("msg");
        session.removeAttribute("msgType");
    }
    pageContext.setAttribute("flash", msg);
    pageContext.setAttribute("flashType", msgType);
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
    <title>可选课程 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui422" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>

<%@ include file="_topbar.jsp" %>

<div class="container">

    <div class="page-head">
        <div>
            <h1 class="page-title">可选课程</h1>
            <p class="page-desc">本学期全部开放课程（建议修读 ${minCredits}–${maxCredits} 学分、最多 ${maxCourses} 门），已选课程会标注状态，可在此直接退选</p>
        </div>
        <div class="page-meta page-meta-row">
            <div>
                <span class="meta-label">当前学期</span>
                <span class="meta-value"><c:out value="${term}"/></span>
            </div>
            <div>
                <span class="meta-label">已选课程</span>
                <span class="meta-value"><b class="num" id="myCount">${myCount}</b> 门 &nbsp;·&nbsp; <b class="num" id="myCredits">${myCredits}</b> 学分</span>
            </div>
        </div>
    </div>

    <div id="flashBox" class="alert ${flashType eq 'ok' ? 'alert-ok' : 'alert-err'}" ${empty flash ? 'hidden' : ''}><c:out value="${flash}"/></div>
    <c:if test="${not empty selectBlockReason}">
        <div class="alert alert-err"><c:out value="${selectBlockReason}"/></div>
    </c:if>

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

    <!-- 服务端查询表单：下拉切换、搜索框清空即自动提交，输入其他内容回车或点查询提交；条件与分页走 URL 参数 -->
    <form class="toolbar" id="filterForm" method="get" action="${pageContext.request.contextPath}/student/choose">
        <div class="toolbar-search">
            <svg class="search-prefix" viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg>
            <input type="search" name="kw" id="kw" class="form-control" placeholder="搜索课程、教师或编号" value="<c:out value='${kw}'/>" autocomplete="off">
        </div>
        <label class="toolbar-select">
            <span>上课时间</span>
            <select name="week" id="weekSel">
                <option value="" ${empty week ? 'selected' : ''}>全部</option>
                <option value="1" ${week eq '1' ? 'selected' : ''}>周一</option>
                <option value="2" ${week eq '2' ? 'selected' : ''}>周二</option>
                <option value="3" ${week eq '3' ? 'selected' : ''}>周三</option>
                <option value="4" ${week eq '4' ? 'selected' : ''}>周四</option>
                <option value="5" ${week eq '5' ? 'selected' : ''}>周五</option>
            </select>
        </label>
        <label class="toolbar-select">
            <span>选课状态</span>
            <select name="state" id="stateSel">
                <option value="" ${empty state ? 'selected' : ''}>全部</option>
                <option value="chosen" ${state eq 'chosen' ? 'selected' : ''}>已选</option>
                <option value="open" ${state eq 'open' ? 'selected' : ''}>未选</option>
            </select>
        </label>
        <div class="toolbar-btns">
            <button type="submit" class="btn btn-primary btn-mini">查询</button>
            <button type="button" class="btn btn-ghost btn-mini" id="resetFilter">重置</button>
        </div>
    </form>

    <div id="courseListArea">
    <div class="card">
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
                    <tr data-id="<c:out value='${c.courseId}'/>" data-name="<c:out value='${c.courseName}'/>"
                        data-week="${c.weekdays}"
                        data-chosen="${c.chosen ? '1' : '0'}"
                        class="${c.chosen ? 'row-chosen' : ''}"
                        data-key="<c:out value='${c.courseId} ${c.courseName} ${c.teacher}'/>">
                        <td class="num"><c:out value="${c.courseId}"/></td>
                        <td>
                            <span class="course-name"><c:out value="${c.courseName}"/></span>
                            <c:if test="${c.chosen}"><span class="tag-chosen">已选</span></c:if>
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
                            <c:choose>
                                <c:when test="${c.chosen}">
                                    <form action="${pageContext.request.contextPath}/student/drop" method="post"
                                          class="js-ajax" data-act="drop" data-name="<c:out value='${c.courseName}'/>">
                                        <input type="hidden" name="courseId" value="<c:out value='${c.courseId}'/>">
                                        <input type="hidden" name="from" value="choose">
                                        <c:choose>
                                            <c:when test="${not empty selectBlockReason}">
                                                <button type="button" class="btn btn-danger btn-mini" disabled title="<c:out value='${selectBlockReason}'/>">退选</button>
                                            </c:when>
                                            <c:otherwise>
                                                <button type="submit" class="btn btn-danger btn-mini">退选</button>
                                            </c:otherwise>
                                        </c:choose>
                                    </form>
                                </c:when>
                                <c:when test="${c.full}">
                                    <button type="button" class="btn btn-primary btn-mini" disabled title="该课程名额已满">选课</button>
                                </c:when>
                                <c:when test="${c.conflict}">
                                    <span class='badge badge-mute' title='与 <c:out value="${c.conflictWith}"/> 上课时间冲突'>时间冲突</span>
                                </c:when>
                                <c:otherwise>
                                    <form action="${pageContext.request.contextPath}/student/select" method="post"
                                          class="js-ajax" data-act="select">
                                        <input type="hidden" name="courseId" value="<c:out value='${c.courseId}'/>">
                                        <button type="submit" class="btn btn-primary btn-mini">选课</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>

            <c:if test="${empty courses}">
                <div class="empty">
                    <div class="empty-mark">—</div>
                    <p>没有符合筛选条件的课程</p>
                    <a href="${pageContext.request.contextPath}/student/choose" class="btn btn-ghost">清除筛选条件</a>
                </div>
            </c:if>
        </div>
    </div>

    <!-- 服务端分页导航：链接带全部筛选参数，翻页后条件不丢 -->
    <c:url var="pageBase" value="/student/choose">
        <c:param name="kw" value="${kw}"/>
        <c:param name="week" value="${week}"/>
        <c:param name="state" value="${state}"/>
    </c:url>
    <div class="pager">
        <span class="pg-total">共 ${total} 条</span>
        <c:if test="${totalPages gt 0}">
            <div class="pg-nav" role="navigation" aria-label="分页">
                <c:choose>
                    <c:when test="${page gt 1}">
                        <a class="pg-arrow" href="${pageBase}&page=${page - 1}" aria-label="上一页" title="上一页">‹</a>
                    </c:when>
                    <c:otherwise>
                        <span class="pg-arrow disabled" aria-disabled="true" title="上一页">‹</span>
                    </c:otherwise>
                </c:choose>

                <c:set var="tp" value="${totalPages}"/>
                <%-- 主流分页：页数少时全显示；页数多时首尾常驻、展开当前页附近、中间用省略号折叠 --%>
                <c:choose>
                    <c:when test="${tp le 7}">
                        <c:set var="winStart" value="2"/>
                        <c:set var="winEnd" value="${tp - 1}"/>
                    </c:when>
                    <c:when test="${page le 4}">
                        <c:set var="winStart" value="2"/>
                        <c:set var="winEnd" value="5"/>
                    </c:when>
                    <c:when test="${page ge tp - 3}">
                        <c:set var="winStart" value="${tp - 4}"/>
                        <c:set var="winEnd" value="${tp - 1}"/>
                    </c:when>
                    <c:otherwise>
                        <c:set var="winStart" value="${page - 1}"/>
                        <c:set var="winEnd" value="${page + 1}"/>
                    </c:otherwise>
                </c:choose>
                <c:choose>
                    <c:when test="${page eq 1}">
                        <span class="pg-num active" aria-current="page">1</span>
                    </c:when>
                    <c:otherwise>
                        <a class="pg-num" href="${pageBase}&page=1" aria-label="第 1 页">1</a>
                    </c:otherwise>
                </c:choose>
                <c:if test="${winStart gt 2}">
                    <span class="pg-num" aria-hidden="true">…</span>
                </c:if>
                <c:forEach var="i" begin="${winStart}" end="${winEnd}">
                    <c:choose>
                        <c:when test="${i eq page}">
                            <span class="pg-num active" aria-current="page">${i}</span>
                        </c:when>
                        <c:otherwise>
                            <a class="pg-num" href="${pageBase}&page=${i}" aria-label="第 ${i} 页">${i}</a>
                        </c:otherwise>
                    </c:choose>
                </c:forEach>
                <c:if test="${winEnd lt tp - 1}">
                    <span class="pg-num" aria-hidden="true">…</span>
                </c:if>
                <c:if test="${tp gt 1}">
                    <c:choose>
                        <c:when test="${page eq tp}">
                            <span class="pg-num active" aria-current="page">${tp}</span>
                        </c:when>
                        <c:otherwise>
                            <a class="pg-num" href="${pageBase}&page=${tp}" aria-label="第 ${tp} 页">${tp}</a>
                        </c:otherwise>
                    </c:choose>
                </c:if>

                <c:choose>
                    <c:when test="${page lt totalPages}">
                        <a class="pg-arrow" href="${pageBase}&page=${page + 1}" aria-label="下一页" title="下一页">›</a>
                    </c:when>
                    <c:otherwise>
                        <span class="pg-arrow disabled" aria-disabled="true" title="下一页">›</span>
                    </c:otherwise>
                </c:choose>
            </div>
        </c:if>
        <span class="pg-size">${pageSize}条/页</span>
    </div>
    </div>

</div>

<script>
(function () {
    var ctx = '${pageContext.request.contextPath}';
    var flashBox = document.getElementById('flashBox');
    var confirmMask = document.getElementById('confirmMask');
    var confirmText = document.getElementById('confirmText');
    var confirmOk = document.getElementById('confirmOk');
    var confirmCancel = document.getElementById('confirmCancel');

    function rows() {
        var t = document.getElementById('courseTable');
        return t && t.tBodies[0] ? Array.prototype.slice.call(t.tBodies[0].rows) : [];
    }

    // 筛选与分页全部由服务端完成；这里只替换课程列表区域，不整页跳转。
    // 地址栏同步更新，按当前地址刷新仍能还原条件；替换前后保持滚动位置，输入框焦点不丢。
    var courseListArea = document.getElementById('courseListArea');
    var filterForm = document.getElementById('filterForm');
    var weekSel = document.getElementById('weekSel');
    var stateSel = document.getElementById('stateSel');
    var kw = document.getElementById('kw');
    var composing = false;
    var listSeq = 0;

    function filterParams() {
        var p = new URLSearchParams();
        if (kw && kw.value.trim() !== '') { p.set('kw', kw.value.trim()); }
        if (weekSel && weekSel.value) { p.set('week', weekSel.value); }
        if (stateSel && stateSel.value) { p.set('state', stateSel.value); }
        return p;
    }

    function syncFormFromUrl(u) {
        if (kw) { kw.value = u.searchParams.get('kw') || ''; }
        if (weekSel) { weekSel.value = u.searchParams.get('week') || ''; }
        if (stateSel) { stateSel.value = u.searchParams.get('state') || ''; }
    }

    function loadList(url, fromLink) {
        if (!courseListArea || !filterForm) { return; }
        var target = url
            ? new URL(url, window.location.href)
            : new URL(ctx + '/student/choose', window.location.href);
        if (!url) {
            target.search = filterParams().toString();
        }
        var cleanBase = target.pathname + target.search;
        var fetchUrl = new URL(cleanBase, window.location.href);
        fetchUrl.searchParams.set('partial', '1');

        var seq = ++listSeq;
        fetch(fetchUrl.toString(), {
            headers: { 'X-Requested-With': 'XMLHttpRequest' },
            cache: 'no-store'
        }).then(function (r) {
            if (!r.ok) { throw new Error('http ' + r.status); }
            return r.text();
        }).then(function (html) {
            if (seq !== listSeq) { return; }
            var scrollY = window.pageYOffset || document.documentElement.scrollTop || 0;
            courseListArea.innerHTML = html;
            window.scrollTo(0, scrollY);

            var root = courseListArea.firstElementChild;
            if (!root) { return; }
            var cleanKw = root.getAttribute('data-kw') || '';
            var q = new URLSearchParams();
            if (cleanKw) { q.set('kw', cleanKw); }
            if (weekSel && weekSel.value) { q.set('week', weekSel.value); }
            if (stateSel && stateSel.value) { q.set('state', stateSel.value); }
            if (fromLink) {
                var page = target.searchParams.get('page');
                if (page && page !== '1') { q.set('page', page); }
            }
            history.replaceState(null, '', ctx + '/student/choose' + (q.toString() ? '?' + q.toString() : ''));
            if (kw && !composing && kw.value.trim() !== cleanKw) { kw.value = cleanKw; }
        }).catch(function () {
            if (seq === listSeq) { showFlash('刷新列表失败，请稍后重试', false); }
        });
    }

    function submitFilter() { loadList(null, false); }

    if (filterForm) {
        filterForm.addEventListener('submit', function (e) {
            e.preventDefault();
            if (composing) { return; }
            submitFilter();
        });
    }
    ['weekSel', 'stateSel'].forEach(function (id) {
        var sel = document.getElementById(id);
        if (sel) { sel.addEventListener('change', submitFilter); }
    });
    if (kw) {
        kw.addEventListener('compositionstart', function () { composing = true; });
        kw.addEventListener('compositionend', function () {
            composing = false;
            if (kw.value.trim() === '') { submitFilter(); }
        });
        kw.addEventListener('input', function () {
            if (composing) { return; }
            if (kw.value.trim() === '') { submitFilter(); }  // 仅清空时自动刷新
        });
    }

    // 分页、空状态里的清除筛选链接也走局部刷新，保留视口位置。
    document.addEventListener('click', function (e) {
        var link = e.target.closest ? e.target.closest('#courseListArea a[href]') : null;
        if (!link) { return; }
        e.preventDefault();
        var u = new URL(link.href, window.location.href);
        if (u.pathname !== ctx + '/student/choose') {
            window.location.href = u.href;
            return;
        }
        syncFormFromUrl(u);
        loadList(u.href, true);
    });

    var resetBtn = document.getElementById('resetFilter');
    if (resetBtn) {
        resetBtn.addEventListener('click', function () {
            if (kw) { kw.value = ''; }
            if (weekSel) { weekSel.value = ''; }
            if (stateSel) { stateSel.value = ''; }
            submitFilter();
        });
    }

    // HTML 属性转义：课程名来自教师录入，可能含引号，避免破坏 title 属性
    function esc(v) {
        return String(v == null ? '' : v)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    // 操作列：按服务端返回的最新状态重建按钮/徽标
    function actionHtml(cid, name, s) {
        if (s.chosen) {
            return '<form action="' + ctx + '/student/drop" method="post" class="js-ajax" data-act="drop" data-name="' + esc(name) + '">' +
                   '<input type="hidden" name="courseId" value="' + cid + '">' +
                   '<input type="hidden" name="from" value="choose">' +
                   '<button type="submit" class="btn btn-danger btn-mini">退选</button></form>';
        }
        if (s.full) { return '<button type="button" class="btn btn-primary btn-mini" disabled title="该课程名额已满">选课</button>'; }
        if (s.conflict) { return '<span class="badge badge-mute" title="与 ' + esc(s.conflictWith || '') + ' 上课时间冲突">时间冲突</span>'; }
        return '<form action="' + ctx + '/student/select" method="post" class="js-ajax" data-act="select">' +
               '<input type="hidden" name="courseId" value="' + cid + '">' +
               '<button type="submit" class="btn btn-primary btn-mini">选课</button></form>';
    }

    // 局部更新：数字 + 全部课程行的状态，整页不刷新
    function applyState(data) {
        document.getElementById('myCount').textContent = data.myCount;
        document.getElementById('myCredits').textContent = data.myCredits;

        var map = {};
        data.rows.forEach(function (s) { map[s.id] = s; });

        rows().forEach(function (tr) {
            var s = map[tr.getAttribute('data-id')];
            if (!s) { return; }

            var chosen = !!s.chosen;
            tr.setAttribute('data-chosen', chosen ? '1' : '0');
            tr.className = chosen ? 'row-chosen' : '';

            var nameTd = tr.cells[1];
            var tag = nameTd.querySelector('.tag-chosen');
            if (chosen && !tag) {
                tag = document.createElement('span');
                tag.className = 'tag-chosen';
                tag.textContent = '已选';
                nameTd.appendChild(tag);
            } else if (!chosen && tag) {
                nameTd.removeChild(tag);
            }

            var seatTxt = tr.querySelector('.seat-txt');
            seatTxt.textContent = s.sel + '/' + s.limit;
            seatTxt.className = 'seat-txt num' + (s.full ? ' full' : (s.tight ? ' tight' : ''));

            tr.cells[7].innerHTML = actionHtml(tr.getAttribute('data-id'),
                                               tr.getAttribute('data-name'), s);
        });
    }

    var toastTimer, toastHideTimer;
    function showFlash(msg, ok) {
        if (!flashBox) { return; }
        clearTimeout(toastTimer);
        clearTimeout(toastHideTimer);
        flashBox.textContent = msg;
        flashBox.className = 'alert ' + (ok ? 'alert-ok' : 'alert-err');
        flashBox.hidden = false;
        // 连续触发时强制重播滑入动画：先移除 class，触发回流，再加回
        flashBox.classList.remove('toast-in');
        void flashBox.offsetWidth;
        flashBox.classList.add('toast-in');
        // 3 秒后淡出，浮层不占布局，出现与消失都不会让页面上下跳
        toastTimer = setTimeout(function () {
            flashBox.classList.remove('toast-in');
            flashBox.classList.add('toast-out');
            toastHideTimer = setTimeout(function () {
                flashBox.hidden = true;
                flashBox.classList.remove('toast-out');
            }, 250);
        }, 3000);
    }
    // 服务端降级跳转带来的提示同样自动收起
    if (flashBox && !flashBox.hidden) { showFlash(flashBox.textContent, flashBox.classList.contains('alert-ok')); }

    // 页面内确认框：返回 Promise，替代原生 confirm
    // （原生 confirm 固定在浏览器窗口顶部，会遮挡页面内容且样式不可控）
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

    // 执行 AJAX 提交
    function submitForm(form, btn) {
        if (btn) { btn.disabled = true; }
        // 用 URL 编码提交，与普通表单一致；Servlet 默认不解析 multipart，
        // 若用 FormData 发 multipart，request.getParameter 取不到 courseId。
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
              if (data.data && data.data.rows) { applyState(data.data); }
              showFlash(data.msg || (data.code === 200 ? '操作成功' : '操作失败，请稍后重试'), data.code === 200);
          }).catch(function () {
              showFlash('网络异常，请稍后重试', false);
          }).then(function () {
              if (btn && btn.parentNode) { btn.disabled = false; }
          });
    }

    // 事件委托：局部更新后新生成的按钮依然可用
    document.addEventListener('submit', function (e) {
        var form = e.target;
        if (!form.classList || !form.classList.contains('js-ajax')) { return; }
        e.preventDefault();

        var btn = form.querySelector('button');
        if (form.getAttribute('data-act') === 'drop') {
            var name = form.getAttribute('data-name') || '该课程';
            askConfirm('退选后需重新选课，确定退选《' + name + '》吗？').then(function (yes) {
                if (yes) { submitForm(form, btn); }
            });
            return;
        }
        submitForm(form, btn);
    });
})();
</script>

</body>
</html>
