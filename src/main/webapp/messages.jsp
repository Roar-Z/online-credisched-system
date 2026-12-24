<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    request.setAttribute("active", "messages");
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
    pageContext.setAttribute("isStaff", u != null && com.course.util.Constants.isStaff(u.getRole()));
    pageContext.setAttribute("isAdmin", u != null && u.isAdmin());
    pageContext.setAttribute("isTeacher", u != null && "1".equals(u.getRole()));
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${isTeacher ? '通知公告' : '消息中心'} · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui425" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>

<c:choose>
    <c:when test="${isStaff}">
        <div class="admin-shell">
        <jsp:include page="_sidebar.jsp"/>
        <div class="admin-main">
            <div class="admin-topbar">
                <div class="crumb">工作台 <span>/</span> <b>${isTeacher ? '通知公告' : '消息中心'}</b></div>
                <div class="admin-top-right">
                    <jsp:include page="_bell.jsp"/>
                    <jsp:include page="_admin_user.jsp"/>
                </div>
            </div>
    </c:when>
    <c:otherwise>
        <jsp:include page="_topbar.jsp"/>
    </c:otherwise>
</c:choose>

<div class="container">
    <div class="page-head">
        <div>
            <h1 class="page-title">${isTeacher ? '通知公告' : '消息中心'}</h1>
            <p class="page-desc">
                <c:choose>
                    <c:when test="${isAdmin}">查看已发布的教务通知与可见范围；已撤回公告保留记录并标注「已撤回」，可到通知公告页重新发布或删除</c:when>
                    <c:when test="${isTeacher}">查收教务通知并管理本人发布的班级通知，收到的通知可删除（仅对本人隐藏）；过期通知置灰展示且不计未读；本人发送的班级通知可撤回（撤回后学生端不再展示，可重新发布）</c:when>
                    <c:otherwise>教务公告、班级通知与系统变更消息统一在此查看，未读消息会在此处提醒；过期通知置灰展示且不计未读</c:otherwise>
                </c:choose>
            </p>
        </div>
        <div class="page-meta page-meta-row">
            <c:choose>
                <c:when test="${isAdmin}">
                    <div>
                        <span class="meta-label">公告数量</span>
                        <span class="meta-value"><b class="num">${notices.size()}</b> 条</span>
                    </div>
                </c:when>
                <c:otherwise>
                    <div>
                        <span class="meta-label">未读通知</span>
                        <span class="meta-value"><b class="num" data-notice-unread>${unreadCount}</b> 条</span>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <c:if test="${not empty flash}">
        <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}"><c:out value="${flash}"/></div>
    </c:if>

    <c:choose>
        <%-- ==================== 管理员：全部已发布公告 ==================== --%>
        <c:when test="${isAdmin}">
            <div class="card">
                <div class="card-head">
                    <h2 class="card-title">通知公告</h2>
                </div>
                <c:choose>
                    <c:when test="${empty notices}">
                        <div class="notice-empty">暂无已发布的通知公告</div>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="n" items="${notices}">
                            <article class="notice-item${n.recalled ? ' is-recalled' : ''}${not n.recalled and n.expired ? ' is-expired' : ''}">
                                <div class="notice-head">
                                    <div class="notice-head-main">
                                        <h3 class="notice-title">
                                            <c:if test="${n.pinned}"><span class="tag-pin">置顶</span></c:if>
                                            <c:if test="${n.recalled}"><span class="tag-recalled">已撤回</span></c:if>
                                            <c:if test="${not n.recalled and n.expired}"><span class="tag-expired">已过期</span></c:if>
                                            <span class="tag-aud"><c:out value="${n.audienceLabel}"/></span>
                                            <c:out value="${n.title}"/>
                                        </h3>
                                        <div class="notice-meta">
                                            <c:out value="${n.publisher}"/> · 发布于 ${n.createTime}
                                            <c:if test="${not n.recalled and not empty n.expireAt}"> · 有效期至 ${n.expireAt}</c:if>
                                            <c:if test="${n.recalled}"> · 已撤回于 ${n.recalledAt}（接收端不再展示）</c:if>
                                        </div>
                                    </div>
                                    <div class="notice-ops">
                                        <a class="row-op" href="${pageContext.request.contextPath}/notices">管理公告</a>
                                    </div>
                                </div>
                                <p class="notice-content is-clamp"><c:out value="${n.content}"/></p>
                                <button type="button" class="notice-more" hidden>展开全文</button>
                            </article>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </div>
        </c:when>

        <%-- ==================== 非管理员：收到的通知 + （教师）我发布的 ==================== --%>
        <c:otherwise>
            <!-- 收到的通知 -->
            <div class="card" data-notice-section="received" data-empty-text="暂无收到的通知">
                <div class="card-head">
                    <h2 class="card-title">收到的通知<span class="card-count">${receivedNotices.size()} 条</span></h2>
                    <div class="notice-toolbar">
                        <c:if test="${not empty receivedNotices}">
                            <label class="notice-pick-all" id="receivedPickAllLabel" hidden><input type="checkbox" id="receivedPickAll">全选</label>
                            <button type="button" class="btn btn-ghost btn-mini" id="receivedDeletePicked" disabled>删除所选</button>
                            <c:if test="${hasReadReceived}">
                                <button type="button" class="btn btn-ghost btn-mini" id="deleteAllRead">删除已读</button>
                            </c:if>
                        </c:if>
                        <c:if test="${unreadCount gt 0}">
                            <form method="post" action="${pageContext.request.contextPath}/notices/read" style="display:inline;">
                                <input type="hidden" name="all" value="1">
                                <input type="hidden" name="back" value="messages">
                                <button type="submit" class="btn btn-ghost btn-mini">全部标为已读</button>
                            </form>
                        </c:if>
                    </div>
                </div>
                <c:choose>
                    <c:when test="${empty receivedNotices}">
                        <div class="notice-empty">暂无收到的通知</div>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="n" items="${receivedNotices}">
                            <article class="notice-item${n.expired ? ' is-expired' : ''}" data-notice-id="${n.id}">
                                <div class="notice-head">
                                    <label class="notice-pick" title="选择此通知"><input type="checkbox" class="notice-pick-box received-pick-box" value="${n.id}"></label>
                                    <div class="notice-head-main">
                                        <h3 class="notice-title">
                                            <c:if test="${not n.expired and not n.read}"><span class="dot-flag" title="未读"></span></c:if>
                                            <c:if test="${n.pinned}"><span class="tag-pin">置顶</span></c:if>
                                            <c:if test="${n.expired}"><span class="tag-expired">已过期</span></c:if>
                                            <c:if test="${not n.expired and not n.read}"><span class="tag-unread">未读</span></c:if>
                                            <c:if test="${not n.expired and n.read}"><span class="tag-read">已读</span></c:if>
                                            <span class="tag-aud"><c:out value="${n.audienceLabel}"/></span>
                                            <c:out value="${n.title}"/>
                                        </h3>
                                        <div class="notice-meta">
                                            <c:out value="${n.publisher}"/> · 发布于 ${n.createTime}
                                            <c:if test="${not empty n.expireAt}"> · 有效期至 ${n.expireAt}</c:if>
                                            <c:if test="${n.expired}"> · 已过期（不计未读，可查看详情）</c:if>
                                        </div>
                                    </div>
                                    <div class="notice-ops">
                                        <c:if test="${not n.read and not n.expired}">
                                            <a class="row-op" href="${pageContext.request.contextPath}/notices/read?id=${n.id}&back=messages">标为已读</a>
                                        </c:if>
                                        <button type="button" class="row-op is-danger btn-received-del"
                                                data-id="${n.id}"
                                                data-title="${fn:escapeXml(n.title)}">删除</button>
                                    </div>
                                </div>
                                <p class="notice-content is-clamp"><c:out value="${n.content}"/></p>
                                <button type="button" class="notice-more" hidden>展开全文</button>
                            </article>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </div>

            <!-- 我发布的（仅教师） -->
            <c:if test="${isTeacher}">
                <div class="card notice-section-gap" data-notice-section="own" data-empty-text="暂未发布班级通知，点击右上角「发通知」向本人授课班级发送">
                    <div class="card-head">
                        <h2 class="card-title">我发布的<span class="card-count">${ownNotices.size()} 条</span></h2>
                        <div class="notice-toolbar">
                            <label class="notice-pick-all" id="ownPickAllLabel" hidden><input type="checkbox" id="ownPickAll">全选</label>
                            <button type="button" class="btn btn-ghost btn-mini" id="ownDeletePicked" disabled>删除所选</button>
                            <button type="button" class="btn btn-primary btn-mini" id="openSendNotice">发通知</button>
                        </div>
                    </div>
                    <c:choose>
                        <c:when test="${empty ownNotices}">
                            <div class="notice-empty">暂未发布班级通知，点击右上角「发通知」向本人授课班级发送</div>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="n" items="${ownNotices}">
                                <article class="notice-item${n.recalled ? ' is-recalled' : ''}${not n.recalled and n.expired ? ' is-expired' : ''}" data-notice-id="${n.id}">
                                    <div class="notice-head">
                                        <label class="notice-pick" title="选择此通知"><input type="checkbox" class="notice-pick-box own-pick-box" value="${n.id}"></label>
                                        <div class="notice-head-main">
                                            <h3 class="notice-title">
                                                <c:if test="${n.pinned}"><span class="tag-pin">置顶</span></c:if>
                                                <c:if test="${n.recalled}"><span class="tag-recalled">已撤回</span></c:if>
                                                <c:if test="${not n.recalled and n.expired}"><span class="tag-expired">已过期</span></c:if>
                                                <span class="tag-own">我发布</span>
                                                <c:out value="${n.title}"/>
                                            </h3>
                                            <div class="notice-meta">
                                                面向 <c:out value="${n.audienceLabel}"/>全体学生 · <c:out value="${n.publisher}"/> · 发布于 ${n.createTime}
                                                <c:choose>
                                                    <c:when test="${n.recalled}"> · 已撤回于 ${n.recalledAt}（学生端不再展示）</c:when>
                                                    <c:when test="${empty n.expireAt}"> · 长期有效</c:when>
                                                    <c:otherwise> · 有效期至 ${n.expireAt}</c:otherwise>
                                                </c:choose>
                                            </div>
                                        </div>
                                        <div class="notice-ops">
                                            <c:choose>
                                                <c:when test="${n.recalled}">
                                                    <button type="button" class="row-op btn-notice-restore"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}">重新发布</button>
                                                    <button type="button" class="row-op is-danger btn-notice-del"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}">删除</button>
                                                </c:when>
                                                <c:otherwise>
                                                    <button type="button" class="row-op btn-notice-edit"
                                                            data-id="${n.id}"
                                                            data-org="${n.targetOrgId}"
                                                            data-title="${fn:escapeXml(n.title)}"
                                                            data-content="${fn:escapeXml(n.content)}"
                                                            data-expire="${fn:escapeXml(n.expireInput)}">编辑</button>
                                                    <button type="button" class="row-op btn-notice-recall"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}">撤回</button>
                                                    <button type="button" class="row-op is-danger btn-notice-del"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}">删除</button>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                    </div>
                                    <p class="notice-content is-clamp"><c:out value="${n.content}"/></p>
                                    <button type="button" class="notice-more" hidden>展开全文</button>
                                </article>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </div>
            </c:if>
        </c:otherwise>
    </c:choose>

    <p class="dash-foot">
        <c:choose>
            <c:when test="${isAdmin}">说明：已过期公告仍会保留并置灰标注「已过期」，可查看详情；已撤回公告在本页保留并标注「已撤回」，不再向学生和教师展示，可到「通知公告」重新发布或删除。</c:when>
            <c:when test="${isTeacher}">说明：这里显示面向全体师生或仅教师的公告，以及您发给班级的通知；过期通知会置灰标注「已过期」，不计未读但可查看详情。「我发布的」中：撤回＝学生端立即不再显示，但记录保留、可随时「重新发布」，适合发错后更正；删除＝从系统永久移除、不可恢复也无法重新发布，适合不再需要的通知。删除收到的通知只对您当前账号生效，不影响其他人。</c:when>
            <c:otherwise>说明：这里统一显示教务公告、班级通知和系统变更消息，标题前的来源标签可区分类型；已过期通知会置灰标注「已过期」，不计未读但仍可查看详情；删除通知只对您当前账号生效，不影响其他人。</c:otherwise>
        </c:choose>
    </p>
</div>

<c:if test="${not isAdmin}">
    <!-- 删除确认弹窗（我发布的 / 收到的通知共用；单条、批量、删除已读） -->
    <div id="delNoticeMask" class="confirm-mask" hidden>
        <div class="confirm-box">
            <h3 class="confirm-title">删除通知</h3>
            <p class="confirm-text" id="delNoticeText"></p>
            <div class="confirm-actions">
                <button type="button" class="btn btn-ghost" id="delNoticeCancel">取消</button>
                <button type="button" class="btn btn-danger" id="delNoticeOk">确认删除</button>
            </div>
        </div>
    </div>
    <!-- 删除收到的通知（仅对本人隐藏） -->
    <form id="receivedDeleteForm" method="post" action="${pageContext.request.contextPath}/notices/delete" style="display:none;">
        <input type="hidden" name="mode" id="receivedDeleteMode" value="">
        <input type="hidden" name="ids" id="receivedDeleteIds" value="">
    </form>
    <!-- 撤回 / 重新发布确认弹窗（教师本人发送的班级通知） -->
    <div id="recallNoticeMask" class="confirm-mask" hidden>
        <div class="confirm-box">
            <h3 class="confirm-title" id="recallNoticeTitle">撤回通知</h3>
            <p class="confirm-text" id="recallNoticeText"></p>
            <div class="confirm-actions">
                <button type="button" class="btn btn-ghost" id="recallNoticeCancel">取消</button>
                <button type="button" class="btn btn-primary" id="recallNoticeOk">确认撤回</button>
            </div>
        </div>
    </div>
    <c:if test="${isTeacher}">
        <!-- 撤回 / 重新发布本人发布的班级通知 -->
        <form id="recallNoticeForm" method="post" action="${pageContext.request.contextPath}/teacher/notice/recall" style="display:none;">
            <input type="hidden" name="id" id="recallNoticeId">
            <input type="hidden" name="action" id="recallNoticeAction" value="recall">
        </form>
    </c:if>
    <c:if test="${isTeacher}">
        <!-- 删除本人发布的班级通知（彻底删除） -->
        <form id="delNoticeForm" method="post" action="${pageContext.request.contextPath}/teacher/notice/delete" style="display:none;">
            <input type="hidden" name="ids" id="delNoticeIds">
        </form>
    </c:if>

    <script>
        // 编辑弹窗（#editNoticeMask）位于本脚本之后的教师分支中，统一等 DOM 就绪后再绑定事件
        (function () {
            function init() {
            var receivedForm = document.getElementById('receivedDeleteForm');
            var receivedMode = document.getElementById('receivedDeleteMode');
            var receivedIds = document.getElementById('receivedDeleteIds');
            var ownForm = document.getElementById('delNoticeForm');
            var ownIds = document.getElementById('delNoticeIds');

            // 勾选 / 全选 / 删除所选（按卡片范围独立）
            function setupScope(boxSel, allId, labelId, btnId) {
                var boxes = document.querySelectorAll(boxSel);
                var all = document.getElementById(allId);
                var label = document.getElementById(labelId);
                var btn = document.getElementById(btnId);
                function checked() {
                    var arr = [];
                    for (var i = 0; i < boxes.length; i++) {
                        if (boxes[i].checked) { arr.push(boxes[i]); }
                    }
                    return arr;
                }
                function sync() {
                    var n = checked().length;
                    if (btn) {
                        btn.disabled = n === 0;
                        btn.textContent = n ? '删除所选（' + n + '）' : '删除所选';
                    }
                    if (all) { all.checked = n > 0 && n === boxes.length; }
                }
                if (boxes.length && label) { label.hidden = false; }
                if (all) {
                    all.addEventListener('change', function () {
                        for (var i = 0; i < boxes.length; i++) { boxes[i].checked = all.checked; }
                        sync();
                    });
                }
                for (var j = 0; j < boxes.length; j++) {
                    boxes[j].addEventListener('change', sync);
                }
                return { getChecked: checked };
            }
            var receivedScope = setupScope('.received-pick-box', 'receivedPickAll', 'receivedPickAllLabel', 'receivedDeletePicked');
            var ownScope = setupScope('.own-pick-box', 'ownPickAll', 'ownPickAllLabel', 'ownDeletePicked');

            // 删除确认
            var delMask = document.getElementById('delNoticeMask');
            var delText = document.getElementById('delNoticeText');
            var delOk = document.getElementById('delNoticeOk');
            var delCancel = document.getElementById('delNoticeCancel');
            var deleteTargetForm = null;
            function askDelete(form, idsInput, ids, text) {
                deleteTargetForm = form;
                if (idsInput) { idsInput.value = ids.join(','); }
                delText.textContent = text;
                delMask.hidden = false;
            }
            function valuesOf(boxes) {
                var ids = [];
                for (var k = 0; k < boxes.length; k++) { ids.push(boxes[k].value); }
                return ids;
            }

            // 收到的通知：单条删除
            var receivedDelBtns = document.querySelectorAll('.btn-received-del');
            for (var r = 0; r < receivedDelBtns.length; r++) {
                receivedDelBtns[r].addEventListener('click', function () {
                    receivedMode.value = '';
                    askDelete(receivedForm, receivedIds, [this.getAttribute('data-id')],
                        '确认删除通知《' + this.getAttribute('data-title') + '》？删除后仅从你的消息中心移除，不影响其他账号查看，且不可恢复。');
                });
            }
            // 收到的通知：删除所选
            var receivedPickedBtn = document.getElementById('receivedDeletePicked');
            if (receivedPickedBtn) {
                receivedPickedBtn.addEventListener('click', function () {
                    var boxes = receivedScope.getChecked();
                    if (!boxes.length) { return; }
                    receivedMode.value = '';
                    askDelete(receivedForm, receivedIds, valuesOf(boxes),
                        '确认删除所选 ' + boxes.length + ' 条通知？删除后仅从你的消息中心移除，不影响其他账号查看，且不可恢复。');
                });
            }
            // 收到的通知：删除全部已读
            var deleteAllReadBtn = document.getElementById('deleteAllRead');
            if (deleteAllReadBtn) {
                deleteAllReadBtn.addEventListener('click', function () {
                    receivedMode.value = 'read';
                    askDelete(receivedForm, receivedIds, [],
                        '确认删除全部已读通知（' + ${readReceivedCount} + ' 条）？删除后仅从你的消息中心移除，不影响其他账号查看，且不可恢复。');
                });
            }

            // 我发布的：单条删除 / 删除所选
            if (ownForm) {
                var ownDelBtns = document.querySelectorAll('.btn-notice-del');
                for (var d = 0; d < ownDelBtns.length; d++) {
                    ownDelBtns[d].addEventListener('click', function () {
                        askDelete(ownForm, ownIds, [this.getAttribute('data-id')],
                            '确认彻底删除通知《' + this.getAttribute('data-title') + '》？将从系统永久移除，不可恢复、也无法重新发布。若只想让学生暂时看不到、以后还能恢复，请改用「撤回」。');
                    });
                }
                var ownPickedBtn = document.getElementById('ownDeletePicked');
                if (ownPickedBtn) {
                    ownPickedBtn.addEventListener('click', function () {
                        var boxes = ownScope.getChecked();
                        if (!boxes.length) { return; }
                        askDelete(ownForm, ownIds, valuesOf(boxes),
                            '确认彻底删除所选 ' + boxes.length + ' 条通知？将从系统永久移除，不可恢复、也无法重新发布。若只想让学生暂时看不到、以后还能恢复，请改用「撤回」。');
                    });
                }
            }

            // 撤回 / 重新发布本人发送的班级通知（仅教师）
            var recallMask = document.getElementById('recallNoticeMask');
            var recallForm = document.getElementById('recallNoticeForm');
            if (recallMask && recallForm) {
                var recallId = document.getElementById('recallNoticeId');
                var recallAction = document.getElementById('recallNoticeAction');
                var recallTitle = document.getElementById('recallNoticeTitle');
                var recallText = document.getElementById('recallNoticeText');
                var recallOk = document.getElementById('recallNoticeOk');
                var recallBtns = document.querySelectorAll('.btn-notice-recall');
                for (var q = 0; q < recallBtns.length; q++) {
                    recallBtns[q].addEventListener('click', function () {
                        recallId.value = this.getAttribute('data-id');
                        recallAction.value = 'recall';
                        recallTitle.textContent = '撤回通知';
                        recallText.textContent = '确认撤回《' + this.getAttribute('data-title')
                            + '》？撤回后面向该班全体学生不再展示、不再计入未读与红点；你可在此重新发布或删除。';
                        recallOk.textContent = '确认撤回';
                        recallMask.hidden = false;
                    });
                }
                var restoreBtns = document.querySelectorAll('.btn-notice-restore');
                for (var t = 0; t < restoreBtns.length; t++) {
                    restoreBtns[t].addEventListener('click', function () {
                        recallId.value = this.getAttribute('data-id');
                        recallAction.value = 'restore';
                        recallTitle.textContent = '重新发布通知';
                        recallText.textContent = '确认重新发布《' + this.getAttribute('data-title')
                            + '》？重新发布后面向该班全体学生重新展示并按未读提醒（已读记录将清空）。';
                        recallOk.textContent = '确认重新发布';
                        recallMask.hidden = false;
                    });
                }
                document.getElementById('recallNoticeCancel').addEventListener('click', function () { recallMask.hidden = true; });
                recallMask.addEventListener('click', function (e) { if (e.target === recallMask) { recallMask.hidden = true; } });
                recallOk.addEventListener('click', function () { recallForm.submit(); });
            }

            if (delCancel) { delCancel.addEventListener('click', function () { delMask.hidden = true; }); }
            delMask.addEventListener('click', function (e) { if (e.target === delMask) { delMask.hidden = true; } });
            delOk.addEventListener('click', function () { if (deleteTargetForm) { deleteTargetForm.submit(); } });

            // 编辑本人发送的班级通知（仅教师）
            var editMask = document.getElementById('editNoticeMask');
            if (editMask) {
                var editForm = document.getElementById('editNoticeForm');
                var editId = document.getElementById('editNoticeId');
                var editClass = document.getElementById('editClass');
                var editTitle = document.getElementById('editTitle');
                var editContent = document.getElementById('editContent');
                var editCount = document.getElementById('editCount');
                var editExpire = document.getElementById('editExpire');
                var editExpireClear = document.getElementById('editExpireClear');
                var editCancel = document.getElementById('editCancel');
                function syncEditCount() { editCount.textContent = editContent.value.length + ' / 1000'; }
                editContent.addEventListener('input', syncEditCount);
                var editBtns = document.querySelectorAll('.btn-notice-edit');
                for (var i = 0; i < editBtns.length; i++) {
                    editBtns[i].addEventListener('click', function () {
                        editId.value = this.getAttribute('data-id');
                        editClass.value = this.getAttribute('data-org') || '';
                        editTitle.value = this.getAttribute('data-title') || '';
                        editContent.value = this.getAttribute('data-content') || '';
                        editExpire.value = this.getAttribute('data-expire') || '';
                        syncEditCount();
                        editMask.hidden = false;
                        editTitle.focus();
                    });
                }
                if (editExpireClear) { editExpireClear.addEventListener('click', function () { editExpire.value = ''; }); }
                if (editCancel) { editCancel.addEventListener('click', function () { editMask.hidden = true; }); }
                editMask.addEventListener('click', function (e) { if (e.target === editMask) { editMask.hidden = true; } });
                editForm.addEventListener('submit', function (e) {
                    if (!editClass.value) { e.preventDefault(); alert('请选择接收班级'); return; }
                    if (!editTitle.value.trim()) { e.preventDefault(); editTitle.focus(); return; }
                    if (!editContent.value.trim()) { e.preventDefault(); editContent.focus(); }
                });
            }

            document.addEventListener('keydown', function (e) {
                if (e.key === 'Escape') {
                    delMask.hidden = true;
                    if (recallMask) { recallMask.hidden = true; }
                    if (editMask) { editMask.hidden = true; }
                }
            });
            }
            if (document.readyState === 'loading') {
                document.addEventListener('DOMContentLoaded', init);
            } else {
                init();
            }
        })();
    </script>
</c:if>

<c:if test="${isTeacher}">
    <!-- 编辑本人发送的班级通知弹窗 -->
    <div id="editNoticeMask" class="confirm-mask" hidden>
        <form class="confirm-box notice-box" id="editNoticeForm" method="post"
              action="${pageContext.request.contextPath}/teacher/notice/update" autocomplete="off">
            <h3 class="confirm-title">编辑班级通知</h3>
            <input type="hidden" name="id" id="editNoticeId">
            <label class="notice-field-label" for="editClass">接收班级</label>
            <select id="editClass" name="orgId" class="form-control" style="margin-bottom:14px;" required>
                <option value="">请选择班级</option>
                <c:forEach var="c" items="${classes}">
                    <option value="${c.id}"><c:out value="${c.name}"/>（${c.userCount} 人）</option>
                </c:forEach>
            </select>
            <label class="notice-field-label" for="editTitle">通知标题</label>
            <input type="text" id="editTitle" name="title" class="form-control" maxlength="60"
                   placeholder="请输入通知标题（60 字以内）" style="margin-bottom:14px;" required>
            <label class="notice-field-label" for="editContent">通知内容 <span class="notice-count" id="editCount">0 / 1000</span></label>
            <textarea id="editContent" name="content" class="form-control notice-textarea" maxlength="1000"
                      placeholder="请输入通知内容" required></textarea>
            <label class="notice-field-label" for="editExpire" style="margin-top:14px;">过期时间（可选）</label>
            <div class="notice-expire-row">
                <input type="datetime-local" id="editExpire" name="expireAt" class="form-control">
                <button type="button" class="btn btn-ghost btn-mini" id="editExpireClear">长期有效</button>
            </div>
            <p class="field-note" style="margin:8px 0 0;">修改后学生端将看到更新后的标题与内容，已读记录保持不变；留空表示长期有效，到期后学生端不再展示。</p>
            <div class="confirm-actions">
                <button type="button" class="btn btn-ghost" id="editCancel">取消</button>
                <button type="submit" class="btn btn-primary">保存修改</button>
            </div>
        </form>
    </div>

    <!-- 教师发送班级通知弹窗 -->
    <div id="sendNoticeMask" class="confirm-mask" hidden>
        <c:choose>
            <c:when test="${empty classes}">
                <div class="confirm-box">
                    <h3 class="confirm-title">发送班级通知</h3>
                    <p class="confirm-text">您当前暂无授课班级（以已选您课程的学生所属班级为准），暂时无法发送班级通知。</p>
                    <div class="confirm-actions">
                        <button type="button" class="btn btn-primary" id="sendEmptyClose">知道了</button>
                    </div>
                </div>
            </c:when>
            <c:otherwise>
                <form class="confirm-box notice-box" id="sendNoticeForm" method="post"
                      action="${pageContext.request.contextPath}/teacher/notice/send" autocomplete="off">
                    <h3 class="confirm-title">发送班级通知</h3>
                    <label class="notice-field-label" for="sendClass">接收班级</label>
                    <select id="sendClass" name="orgId" class="form-control" style="margin-bottom:14px;" required>
                        <option value="">请选择班级</option>
                        <c:forEach var="c" items="${classes}">
                            <option value="${c.id}"><c:out value="${c.name}"/>（${c.userCount} 人）</option>
                        </c:forEach>
                    </select>
                    <label class="notice-field-label" for="sendTitle">通知标题</label>
                    <input type="text" id="sendTitle" name="title" class="form-control" maxlength="60"
                           placeholder="请输入通知标题（60 字以内）" style="margin-bottom:14px;" required>
                    <label class="notice-field-label" for="sendContent">通知内容 <span class="notice-count" id="sendCount">0 / 1000</span></label>
                    <textarea id="sendContent" name="content" class="form-control notice-textarea" maxlength="1000"
                              placeholder="请输入通知内容" required></textarea>
                    <label class="notice-field-label" for="sendExpire" style="margin-top:14px;">过期时间（可选）</label>
                    <div class="notice-expire-row">
                        <input type="datetime-local" id="sendExpire" name="expireAt" class="form-control">
                        <button type="button" class="btn btn-ghost btn-mini" id="sendExpireClear">长期有效</button>
                    </div>
                    <p class="field-note" style="margin:8px 0 0;">通知将以您的姓名发布，所选班级全体学生均可在消息中心与顶部通知面板查看；留空表示长期有效，到期后学生端不再展示。</p>
                    <div class="confirm-actions">
                        <button type="button" class="btn btn-ghost" id="sendCancel">取消</button>
                        <button type="submit" class="btn btn-primary">发送通知</button>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </div>

    <script>
        (function () {
            var mask = document.getElementById('sendNoticeMask');
            var trigger = document.getElementById('openSendNotice');
            var form = document.getElementById('sendNoticeForm');
            var cancel = document.getElementById('sendCancel');
            var emptyClose = document.getElementById('sendEmptyClose');
            function open() { mask.hidden = false; }
            function close() { mask.hidden = true; }
            if (trigger) { trigger.addEventListener('click', open); }
            if (cancel) { cancel.addEventListener('click', close); }
            if (emptyClose) { emptyClose.addEventListener('click', close); }
            mask.addEventListener('click', function (e) { if (e.target === mask) { close(); } });
            document.addEventListener('keydown', function (e) { if (e.key === 'Escape') { close(); } });
            if (form) {
                var contentInput = document.getElementById('sendContent');
                var countEl = document.getElementById('sendCount');
                contentInput.addEventListener('input', function () {
                    countEl.textContent = contentInput.value.length + ' / 1000';
                });
                var sendExpire = document.getElementById('sendExpire');
                var sendExpireClear = document.getElementById('sendExpireClear');
                if (sendExpireClear) { sendExpireClear.addEventListener('click', function () { sendExpire.value = ''; }); }
                form.addEventListener('submit', function (e) {
                    if (!document.getElementById('sendClass').value) {
                        e.preventDefault();
                        alert('请选择接收班级');
                        return;
                    }
                    if (!document.getElementById('sendTitle').value.trim()) {
                        e.preventDefault();
                        document.getElementById('sendTitle').focus();
                        return;
                    }
                    if (!contentInput.value.trim()) {
                        e.preventDefault();
                        contentInput.focus();
                    }
                });
            }
            <c:if test="${openSend}">open();</c:if>
        })();
    </script>
</c:if>

<!-- 长内容折叠：默认 3 行，超出时显示「展开全文 / 收起」 -->
<script>
(function () {
    var bodies = document.querySelectorAll('.notice-content.is-clamp');
    for (var i = 0; i < bodies.length; i++) {
        (function (body) {
            var btn = body.nextElementSibling;
            if (!btn || !btn.classList.contains('notice-more')) { return; }
            if (body.scrollHeight - body.clientHeight > 2) {
                btn.hidden = false;
                btn.setAttribute('aria-expanded', 'false');
                btn.addEventListener('click', function () {
                    var open = body.classList.toggle('is-open');
                    btn.textContent = open ? '收起' : '展开全文';
                    btn.setAttribute('aria-expanded', open ? 'true' : 'false');
                });
            }
        })(bodies[i]);
    }
})();
</script>

<c:if test="${isStaff}">
        </div>
        </div>
</c:if>

<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
