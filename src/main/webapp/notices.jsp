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
    pageContext.setAttribute("isStaff", u != null && com.course.util.Constants.isStaff(u.getRole()));
    pageContext.setAttribute("isAdmin", u != null && u.isAdmin());
    pageContext.setAttribute("isTeacher", u != null && "1".equals(u.getRole()));
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>通知公告 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui426" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>

<c:choose>
    <c:when test="${isStaff}">
        <div class="admin-shell">
        <jsp:include page="_sidebar.jsp"/>
        <div class="admin-main">
            <div class="admin-topbar">
                <c:choose>
                    <c:when test="${isAdmin}">
                        <div class="crumb">教务管理 <span>/</span> <b>通知公告</b></div>
                    </c:when>
                    <c:otherwise>
                        <div class="crumb">工作台 <span>/</span> <b>通知公告</b></div>
                    </c:otherwise>
                </c:choose>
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
                <h1 class="page-title">通知公告</h1>
                <p class="page-desc">
                    <c:choose>
                        <c:when test="${isAdmin}">发布与维护教务通知，可按「全体师生 / 仅学生 / 仅教师」设置可见范围，支持草稿、置顶、撤回、重新发布与模板套用；发布 / 编辑 / 撤回 / 删除全程写入操作日志</c:when>
                        <c:when test="${isTeacher}">查看教务通知与本人发给班级的通知，置顶公告优先，其余按发布时间由新到旧排列；本人发送的班级通知可直接撤回或重新发布（撤回后学生端不再展示并标注「已撤回」）</c:when>
                        <c:otherwise>教务通知与选课安排，置顶公告优先，其余按发布时间由新到旧排列</c:otherwise>
                    </c:choose>
                </p>
            </div>
            <div class="page-meta page-meta-row">
                <div>
                    <span class="meta-label">公告数量</span>
                    <span class="meta-value"><b class="num" data-notice-total>${notices.size()}</b> 条</span>
                </div>
                <c:if test="${not isAdmin}">
                    <div>
                        <span class="meta-label">未读公告</span>
                        <span class="meta-value"><b class="num" data-notice-unread>${unreadCount}</b> 条</span>
                    </div>
                </c:if>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}"><c:out value="${flash}"/></div>
        </c:if>

        <c:if test="${isAdmin}">
            <form class="toolbar" method="get" action="${pageContext.request.contextPath}/notices">
                <label class="toolbar-select">
                    <span>公告状态</span>
                    <select name="status" onchange="this.form.submit()">
                        <option value="" ${empty statusFilter ? 'selected' : ''}>全部</option>
                        <option value="1" ${statusFilter eq '1' ? 'selected' : ''}>已发布</option>
                        <option value="0" ${statusFilter eq '0' ? 'selected' : ''}>草稿</option>
                        <option value="2" ${statusFilter eq '2' ? 'selected' : ''}>已过期</option>
                        <option value="3" ${statusFilter eq '3' ? 'selected' : ''}>已撤回</option>
                    </select>
                </label>
                <a class="btn btn-ghost btn-mini" href="${pageContext.request.contextPath}/teacher/templates">管理通知模板</a>
                <span class="toolbar-count">当前条件下共 <b>${notices.size()}</b> 条公告</span>
            </form>
        </c:if>

        <div class="card" data-empty-text="暂无通知公告">
            <div class="card-head">
                <h2 class="card-title">公告列表</h2>
                <div style="display:flex;gap:10px;align-items:center;">
                    <c:if test="${not isAdmin and unreadCount gt 0}">
                        <form method="post" action="${pageContext.request.contextPath}/notices/read" style="display:inline;">
                            <input type="hidden" name="all" value="1">
                            <button type="submit" class="btn btn-ghost btn-mini">全部标为已读</button>
                        </form>
                    </c:if>
                    <c:if test="${isTeacher}">
                        <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/messages?send=1">发通知</a>
                    </c:if>
                    <c:if test="${isAdmin}">
                        <button type="button" class="btn btn-primary btn-mini" id="openNotice">+ 发布公告</button>
                    </c:if>
                </div>
            </div>
            <c:choose>
                <c:when test="${empty notices}">
                    <div class="notice-empty">暂无通知公告${isAdmin ? '，点击右上角「发布公告」添加第一条' : ''}</div>
                </c:when>
                <c:otherwise>
                    <c:forEach var="n" items="${notices}">
                        <article class="notice-item${n.recalled ? ' is-recalled' : ''}${not n.recalled and n.expired ? ' is-expired' : ''}" data-notice-id="${n.id}">
                            <div class="notice-head">
                                <div>
                                    <h3 class="notice-title">
                                        <c:if test="${n.pinned}"><span class="tag-pin">置顶</span></c:if>
                                        <c:if test="${n.recalled}"><span class="tag-recalled">已撤回</span></c:if>
                                        <c:if test="${not n.recalled and n.expired}"><span class="tag-expired">已过期</span></c:if>
                                        <c:if test="${isAdmin and n.status eq '0'}"><span class="tag-draft">草稿</span></c:if>
                                        <c:if test="${isAdmin}"><span class="tag-aud"><c:out value="${n.audienceLabel}"/></span></c:if>
                                        <c:if test="${isTeacher and n.publisherUsername eq me.username}"><span class="tag-own">我发布</span></c:if>
                                        <c:if test="${not isAdmin and not n.read and not n.expired and not n.recalled}"><span class="tag-unread">未读</span></c:if>
                                        <c:out value="${n.title}"/>
                                    </h3>
                                    <div class="notice-meta">
                                        <c:out value="${n.publisher}"/> · 发布于 ${n.createTime}
                                        <c:if test="${n.updateTime ne n.createTime}"> · 更新于 ${n.updateTime}</c:if>
                                        <c:if test="${not n.recalled and not empty n.expireAt}"> · 有效期至 ${n.expireAt}</c:if>
                                        <c:if test="${isTeacher and n.publisherUsername eq me.username}">
                                            · 面向 <c:out value="${n.audienceLabel}"/>全体学生 · <c:choose><c:when test="${n.recalled}">已撤回</c:when><c:when test="${n.expired}">已过期</c:when><c:otherwise>已发送</c:otherwise></c:choose>
                                        </c:if>
                                        <c:if test="${n.recalled}">
                                            · 已撤回于 ${n.recalledAt}（<c:choose><c:when test="${isAdmin}">学生 / 教师端</c:when><c:otherwise>学生端</c:otherwise></c:choose>不再展示）
                                        </c:if>
                                        <c:if test="${not isAdmin and not n.recalled and n.expired}">
                                            · 已过期（不计未读，可查看详情）
                                        </c:if>
                                        <c:if test="${not isAdmin and not n.expired and not n.recalled and not (isTeacher and n.publisherUsername eq me.username)}">
                                            · <c:out value="${n.read ? '已读' : '未读'}"/>
                                        </c:if>
                                    </div>
                                </div>
                                <c:choose>
                                    <c:when test="${isAdmin}">
                                        <div class="notice-ops">
                                            <c:choose>
                                                <c:when test="${n.status eq '0'}">
                                                    <button type="button" class="row-op btn-notice-edit"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}"
                                                            data-content="${fn:escapeXml(n.content)}"
                                                            data-status="${n.status}"
                                                            data-pinned="${n.pinned ? '1' : '0'}"
                                                            data-audience="${fn:escapeXml(n.audience)}"
                                                            data-target="${n.targetOrgId}"
                                                            data-expire="${fn:escapeXml(n.expireInput)}">编辑</button>
                                                    <button type="button" class="row-op is-danger btn-notice-del"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}">删除</button>
                                                </c:when>
                                                <c:when test="${n.recalled}">
                                                    <button type="button" class="row-op btn-notice-restore"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}"
                                                            data-audience="${fn:escapeXml(n.audience)}"
                                                            data-target="${n.targetOrgId}"
                                                            data-target-name="${fn:escapeXml(n.targetOrgName == null ? '' : n.targetOrgName)}">重新发布</button>
                                                    <button type="button" class="row-op is-danger btn-notice-del"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}">删除</button>
                                                </c:when>
                                                <c:otherwise>
                                                    <button type="button" class="row-op btn-notice-edit"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}"
                                                            data-content="${fn:escapeXml(n.content)}"
                                                            data-status="${n.status}"
                                                            data-pinned="${n.pinned ? '1' : '0'}"
                                                            data-audience="${fn:escapeXml(n.audience)}"
                                                            data-target="${n.targetOrgId}"
                                                            data-expire="${fn:escapeXml(n.expireInput)}">编辑</button>
                                                    <button type="button" class="row-op btn-notice-recall"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}"
                                                            data-audience="${fn:escapeXml(n.audience)}"
                                                            data-target="${n.targetOrgId}"
                                                            data-target-name="${fn:escapeXml(n.targetOrgName == null ? '' : n.targetOrgName)}">撤回</button>
                                                    <button type="button" class="row-op is-danger btn-notice-del"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}">删除</button>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                    </c:when>
                                    <c:otherwise>
                                        <div class="notice-ops">
                                            <c:choose>
                                                <c:when test="${n.recalled}">
                                                    <c:if test="${isTeacher and n.publisherUsername eq me.username}">
                                                        <button type="button" class="row-op btn-own-restore"
                                                                data-id="${n.id}"
                                                                data-title="${fn:escapeXml(n.title)}"
                                                                data-target-name="${fn:escapeXml(n.targetOrgName == null ? '' : n.targetOrgName)}">重新发布</button>
                                                    </c:if>
                                                    <span class="muted">已撤回</span>
                                                </c:when>
                                                <c:when test="${isTeacher and n.publisherUsername eq me.username}">
                                                    <button type="button" class="row-op btn-own-recall"
                                                            data-id="${n.id}"
                                                            data-title="${fn:escapeXml(n.title)}"
                                                            data-target-name="${fn:escapeXml(n.targetOrgName == null ? '' : n.targetOrgName)}">撤回</button>
                                                    <span class="muted">${n.expired ? '已过期' : '已发送'}</span>
                                                </c:when>
                                                <c:when test="${n.expired}">
                                                    <span class="muted">已过期</span>
                                                </c:when>
                                                <c:when test="${not n.read}">
                                                    <a class="row-op" href="${pageContext.request.contextPath}/notices/read?id=${n.id}">标为已读</a>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="muted">已读</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                            <p class="notice-body"><c:out value="${n.content}"/></p>
                        </article>
                    </c:forEach>
                </c:otherwise>
            </c:choose>
        </div>

        <p class="dash-foot">
        <c:choose>
            <c:when test="${isAdmin}">说明：已过期公告仍会保留并置灰标注「已过期」，不再计入未读；撤回后学生和教师端不再展示，发布端保留并标注「已撤回」，可重新发布或删除；管理端不显示已读情况；删除后不可恢复。</c:when>
            <c:when test="${isTeacher}">说明：这里显示面向全体师生或仅教师的公告，以及您发给班级的通知；班级通知到期后会置灰标注「已过期」，不计未读但仍可查看详情；您可撤回自己发送的通知，撤回后学生端不再展示，重新发布会重新按未读提醒学生。</c:when>
            <c:otherwise>说明：这里显示面向全体师生、仅学生和您所在班级的通知；已过期通知会置灰标注「已过期」，不计未读但仍可查看详情；未读/已读状态按当前账号单独记录。</c:otherwise>
        </c:choose>
    </p>
    </div>

    <c:if test="${isAdmin}">
        <!-- 发布 / 编辑公告弹窗 -->
        <div id="noticeMask" class="confirm-mask" hidden>
            <form class="confirm-box notice-box" id="noticeForm" method="post"
                  action="${pageContext.request.contextPath}/teacher/notices/save" autocomplete="off">
                <h3 class="confirm-title" id="noticeModalTitle">发布公告</h3>
                <input type="hidden" name="id" id="noticeId">
                <input type="hidden" name="targetOrgId" id="noticeTargetOrg" value="">
                <label class="notice-field-label" for="noticeTemplate">套用模板（可选）</label>
                <select id="noticeTemplate" class="form-control" style="margin-bottom:14px;">
                    <option value="">不使用模板</option>
                    <c:forEach var="t" items="${templates}">
                        <option value="${t.id}"
                                data-title="${fn:escapeXml(t.title)}"
                                data-content="${fn:escapeXml(t.content)}">
                            <c:out value="${t.name}"/>
                        </option>
                    </c:forEach>
                </select>
                <label class="notice-field-label" for="noticeAudience">可见范围</label>
                <select id="noticeAudience" name="audience" class="form-control" style="margin-bottom:14px;">
                    <option value="all">全体师生（学生与教师）</option>
                    <option value="student">仅学生</option>
                    <option value="teacher">仅教师</option>
                </select>
                <label class="notice-field-label" for="noticeTitle">公告标题</label>
                <input type="text" id="noticeTitle" name="title" class="form-control" maxlength="60"
                       placeholder="请输入公告标题（60 字以内）" style="margin-bottom:14px;" required>
                <label class="notice-field-label" for="noticeContent">公告正文 <span class="notice-count" id="noticeCount">0 / 1000</span></label>
                <textarea id="noticeContent" name="content" class="form-control notice-textarea" maxlength="1000"
                          placeholder="请输入公告正文" required></textarea>
                <label class="notice-field-label" for="noticeExpire" style="margin-top:14px;">过期时间（可选）</label>
                <div class="notice-expire-row">
                    <input type="datetime-local" id="noticeExpire" name="expireAt" class="form-control">
                    <button type="button" class="btn btn-ghost btn-mini" id="noticeExpireClear">长期有效</button>
                </div>
                <p class="field-note" style="margin:6px 0 0;">留空表示长期有效；到期后学生与教师端不再展示，可随时编辑延长过期时间。</p>
                <div class="field-row" style="margin-top:14px;gap:16px;">
                    <label class="form-check">
                        <input type="checkbox" id="noticePinned" name="pinned" value="1">
                        <span>置顶显示</span>
                    </label>
                    <label class="form-check">
                        <input type="checkbox" id="noticeDraft" value="1">
                        <span>保存为草稿（不对外展示）</span>
                    </label>
                </div>
                <input type="hidden" id="noticeStatus" name="status" value="1">
                <div class="confirm-actions">
                    <button type="button" class="btn btn-ghost" id="noticeCancel">取消</button>
                    <button type="submit" class="btn btn-primary" id="noticeSubmit">确认发布</button>
                </div>
            </form>
        </div>

        <!-- 删除公告确认弹窗 -->
        <div id="noticeDelMask" class="confirm-mask" hidden>
            <div class="confirm-box">
                <h3 class="confirm-title">删除公告</h3>
                <p class="confirm-text" id="noticeDelText"></p>
                <div class="confirm-actions">
                    <button type="button" class="btn btn-ghost" id="noticeDelCancel">取消</button>
                    <button type="button" class="btn btn-danger" id="noticeDelOk">确认删除</button>
                </div>
            </div>
        </div>
        <form id="noticeDelForm" method="post" action="${pageContext.request.contextPath}/teacher/notices/delete" style="display:none;">
            <input type="hidden" name="id" id="noticeDelId">
        </form>

        <!-- 撤回 / 重新发布确认弹窗 -->
        <div id="noticeRecallMask" class="confirm-mask" hidden>
            <div class="confirm-box">
                <h3 class="confirm-title" id="noticeRecallTitle">撤回公告</h3>
                <p class="confirm-text" id="noticeRecallText"></p>
                <div class="confirm-actions">
                    <button type="button" class="btn btn-ghost" id="noticeRecallCancel">取消</button>
                    <button type="button" class="btn btn-primary" id="noticeRecallOk">确认撤回</button>
                </div>
            </div>
        </div>
        <form id="noticeRecallForm" method="post" action="${pageContext.request.contextPath}/teacher/notices/recall" style="display:none;">
            <input type="hidden" name="id" id="noticeRecallId">
            <input type="hidden" name="action" id="noticeRecallAction" value="recall">
            <input type="hidden" name="status" value="${statusFilter}">
        </form>

        <script>
            (function () {
                var mask = document.getElementById('noticeMask');
                var form = document.getElementById('noticeForm');
                var modalTitle = document.getElementById('noticeModalTitle');
                var idInput = document.getElementById('noticeId');
                var titleInput = document.getElementById('noticeTitle');
                var contentInput = document.getElementById('noticeContent');
                var countEl = document.getElementById('noticeCount');
                var submitBtn = document.getElementById('noticeSubmit');
                var pinnedBox = document.getElementById('noticePinned');
                var draftBox = document.getElementById('noticeDraft');
                var audienceSelect = document.getElementById('noticeAudience');
                var targetInput = document.getElementById('noticeTargetOrg');
                var expireInput = document.getElementById('noticeExpire');
                var expireClear = document.getElementById('noticeExpireClear');
                var tplSelect = document.getElementById('noticeTemplate');
                var delMask = document.getElementById('noticeDelMask');
                var delText = document.getElementById('noticeDelText');
                var delId = document.getElementById('noticeDelId');

                function syncCount() { countEl.textContent = contentInput.value.length + ' / 1000'; }
                contentInput.addEventListener('input', syncCount);

                function syncSubmitLabel() {
                    if (draftBox.checked) {
                        submitBtn.textContent = '保存草稿';
                    } else {
                        submitBtn.textContent = idInput.value ? '保存修改' : '确认发布';
                    }
                }
                draftBox.addEventListener('change', syncSubmitLabel);
                form.addEventListener('submit', function (e) {
                    document.getElementById('noticeStatus').value = draftBox.checked ? '0' : '1';
                    if (!titleInput.value.trim()) { e.preventDefault(); titleInput.focus(); return; }
                    if (!contentInput.value.trim()) { e.preventDefault(); contentInput.focus(); }
                });
                tplSelect.addEventListener('change', function () {
                    var opt = this.options[this.selectedIndex];
                    if (!opt.value) return;
                    titleInput.value = opt.getAttribute('data-title') || '';
                    contentInput.value = opt.getAttribute('data-content') || '';
                    syncCount();
                });

                document.getElementById('openNotice').addEventListener('click', function () {
                    form.reset();
                    idInput.value = '';
                    targetInput.value = '';
                    audienceSelect.value = 'all';
                    modalTitle.textContent = '发布公告';
                    submitBtn.textContent = '确认发布';
                    syncCount();
                    mask.hidden = false;
                    titleInput.focus();
                });
                document.getElementById('noticeCancel').addEventListener('click', function () { mask.hidden = true; });
                expireClear.addEventListener('click', function () { expireInput.value = ''; });

                var editBtns = document.querySelectorAll('.btn-notice-edit');
                for (var i = 0; i < editBtns.length; i++) {
                    editBtns[i].addEventListener('click', function () {
                        idInput.value = this.getAttribute('data-id');
                        titleInput.value = this.getAttribute('data-title');
                        contentInput.value = this.getAttribute('data-content');
                        pinnedBox.checked = this.getAttribute('data-pinned') === '1';
                        draftBox.checked = this.getAttribute('data-status') === '0';
                        audienceSelect.value = this.getAttribute('data-audience') || 'all';
                        targetInput.value = this.getAttribute('data-target') || '';
                        expireInput.value = this.getAttribute('data-expire') || '';
                        modalTitle.textContent = '编辑公告';
                        syncCount();
                        syncSubmitLabel();
                        mask.hidden = false;
                        titleInput.focus();
                    });
                }

                var delBtns = document.querySelectorAll('.btn-notice-del');
                for (var k = 0; k < delBtns.length; k++) {
                    delBtns[k].addEventListener('click', function () {
                        delId.value = this.getAttribute('data-id');
                        delText.textContent = '确认删除公告《' + this.getAttribute('data-title') + '》？删除后教师与学生将无法再查看，且不可恢复。';
                        delMask.hidden = false;
                    });
                }
                document.getElementById('noticeDelCancel').addEventListener('click', function () { delMask.hidden = true; });
                document.getElementById('noticeDelOk').addEventListener('click', function () {
                    document.getElementById('noticeDelForm').submit();
                });

                // 撤回 / 重新发布
                var recallMask = document.getElementById('noticeRecallMask');
                var recallTitle = document.getElementById('noticeRecallTitle');
                var recallText = document.getElementById('noticeRecallText');
                var recallOk = document.getElementById('noticeRecallOk');
                var recallId = document.getElementById('noticeRecallId');
                var recallAction = document.getElementById('noticeRecallAction');
                function scopeLabel(btn) {
                    var target = btn.getAttribute('data-target') || '';
                    if (target) {
                        var name = btn.getAttribute('data-target-name') || '';
                        return (name ? name : '指定班级') + '全体学生';
                    }
                    var aud = btn.getAttribute('data-audience') || 'all';
                    if (aud === 'student') { return '全体学生'; }
                    if (aud === 'teacher') { return '全体教师'; }
                    return '全体师生';
                }
                var recallBtns = document.querySelectorAll('.btn-notice-recall');
                for (var r = 0; r < recallBtns.length; r++) {
                    recallBtns[r].addEventListener('click', function () {
                        recallId.value = this.getAttribute('data-id');
                        recallAction.value = 'recall';
                        recallTitle.textContent = '撤回公告';
                        recallText.textContent = '确认撤回《' + this.getAttribute('data-title') + '》？撤回后面向' + scopeLabel(this)
                            + '不再展示、不再计入未读与红点；发布端保留记录并可重新发布。';
                        recallOk.textContent = '确认撤回';
                        recallMask.hidden = false;
                    });
                }
                var restoreBtns = document.querySelectorAll('.btn-notice-restore');
                for (var s = 0; s < restoreBtns.length; s++) {
                    restoreBtns[s].addEventListener('click', function () {
                        recallId.value = this.getAttribute('data-id');
                        recallAction.value = 'restore';
                        recallTitle.textContent = '重新发布公告';
                        recallText.textContent = '确认重新发布《' + this.getAttribute('data-title') + '》？重新发布后面向' + scopeLabel(this)
                            + '重新展示并按未读提醒（已读记录将清空）。';
                        recallOk.textContent = '确认重新发布';
                        recallMask.hidden = false;
                    });
                }
                document.getElementById('noticeRecallCancel').addEventListener('click', function () { recallMask.hidden = true; });
                recallOk.addEventListener('click', function () {
                    document.getElementById('noticeRecallForm').submit();
                });

                [mask, delMask, recallMask].forEach(function (m) {
                    m.addEventListener('click', function (e) { if (e.target === m) { m.hidden = true; } });
                });
                document.addEventListener('keydown', function (e) {
                    if (e.key === 'Escape') { mask.hidden = true; delMask.hidden = true; recallMask.hidden = true; }
                });
            })();
        </script>
    </c:if>

    <c:if test="${isTeacher}">
        <!-- 教师本人发布的班级通知：撤回 / 重新发布确认弹窗 -->
        <div id="ownRecallMask" class="confirm-mask" hidden>
            <div class="confirm-box">
                <h3 class="confirm-title" id="ownRecallTitle">撤回通知</h3>
                <p class="confirm-text" id="ownRecallText"></p>
                <div class="confirm-actions">
                    <button type="button" class="btn btn-ghost" id="ownRecallCancel">取消</button>
                    <button type="button" class="btn btn-primary" id="ownRecallOk">确认撤回</button>
                </div>
            </div>
        </div>
        <form id="ownRecallForm" method="post" action="${pageContext.request.contextPath}/teacher/notice/recall" style="display:none;">
            <input type="hidden" name="id" id="ownRecallId">
            <input type="hidden" name="action" id="ownRecallAction" value="recall">
        </form>
        <script>
            (function () {
                var ownMask = document.getElementById('ownRecallMask');
                var ownTitle = document.getElementById('ownRecallTitle');
                var ownText = document.getElementById('ownRecallText');
                var ownOk = document.getElementById('ownRecallOk');
                var ownId = document.getElementById('ownRecallId');
                var ownAction = document.getElementById('ownRecallAction');
                var ownForm = document.getElementById('ownRecallForm');

                function clsName(btn) {
                    var n = btn.getAttribute('data-target-name') || '';
                    return n ? '「' + n + '」' : '本班';
                }
                var recallBtns = document.querySelectorAll('.btn-own-recall');
                for (var i = 0; i < recallBtns.length; i++) {
                    recallBtns[i].addEventListener('click', function () {
                        ownId.value = this.getAttribute('data-id');
                        ownAction.value = 'recall';
                        ownTitle.textContent = '撤回通知';
                        ownText.textContent = '确认撤回《' + this.getAttribute('data-title') + '》？撤回后面向'
                            + clsName(this) + '全体学生不再展示、不再计入未读与红点；本人保留记录并可重新发布。';
                        ownOk.textContent = '确认撤回';
                        ownMask.hidden = false;
                    });
                }
                var restoreBtns = document.querySelectorAll('.btn-own-restore');
                for (var j = 0; j < restoreBtns.length; j++) {
                    restoreBtns[j].addEventListener('click', function () {
                        ownId.value = this.getAttribute('data-id');
                        ownAction.value = 'restore';
                        ownTitle.textContent = '重新发布通知';
                        ownText.textContent = '确认重新发布《' + this.getAttribute('data-title') + '》？重新发布后面向'
                            + clsName(this) + '全体学生重新展示并按未读提醒（已读记录将清空）。';
                        ownOk.textContent = '确认重新发布';
                        ownMask.hidden = false;
                    });
                }
                document.getElementById('ownRecallCancel').addEventListener('click', function () { ownMask.hidden = true; });
                ownMask.addEventListener('click', function (e) { if (e.target === ownMask) ownMask.hidden = true; });
                document.addEventListener('keydown', function (e) { if (e.key === 'Escape') ownMask.hidden = true; });
                ownOk.addEventListener('click', function () { ownForm.submit(); });
            })();
        </script>
    </c:if>

<c:if test="${isStaff}">
        </div>
        </div>
</c:if>

<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
