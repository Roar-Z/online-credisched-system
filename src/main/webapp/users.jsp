<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    request.setAttribute("active", "users");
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
    <title>账号管理 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui426" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="admin-shell">
<%@ include file="_sidebar.jsp" %>
<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">系统管理 <span>/</span> <b>账号管理</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>

    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">账号管理</h1>
                <p class="page-desc">统一维护教师与学生账号，支持按角色、组织、关键字筛选与排序分页；可新增、编辑账号信息、重置密码、批量重置、移除学生 / 教师与 CSV 批量导入，操作全程写入日志</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">账号总数</span>
                <span class="meta-value"><b class="num">${totalUsers}</b> 个</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}"><c:out value="${flash}"/></div>
        </c:if>

        <div class="stats">
            <div class="stat"><div class="stat-label">账号总数</div><div class="stat-value">${totalUsers}<small>个</small></div></div>
            <div class="stat"><div class="stat-label">教师账号</div><div class="stat-value">${teacherUsers}<small>个</small></div></div>
            <div class="stat"><div class="stat-label">学生账号</div><div class="stat-value">${studentUsers}<small>个</small></div></div>
            <div class="stat"><div class="stat-label">当前筛选结果</div><div class="stat-value">${totalFiltered}<small>个</small></div></div>
        </div>

        <div class="card">
            <div class="card-head">
                <h2 class="card-title">账号列表</h2>
                <div style="display:flex;gap:10px;">
                    <button type="button" class="btn btn-ghost btn-mini" id="openImport">批量导入</button>
                    <button type="button" class="btn btn-primary btn-mini" id="openAdd">
                        ${roleFilter eq '1' ? '+ 新增教师账号' : (roleFilter eq '0' ? '+ 新增学生账号' : '+ 新增账号')}
                    </button>
                </div>
            </div>

            <div class="card-pad" style="padding-bottom:0;">
                <form class="toolbar" method="get" action="${pageContext.request.contextPath}/teacher/users">
                    <input type="hidden" name="sort" value="${sort}">
                    <input type="hidden" name="dir" value="${dir}">
                    <div class="toolbar-search">
                        <svg class="search-prefix" viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg>
                        <input type="search" name="kw" id="kw" class="form-control" placeholder="搜索账号或姓名"
                               value="<c:out value='${kw}'/>" autocomplete="off">
                    </div>
                    <label class="toolbar-select">
                        <span>角色</span>
                        <select name="role" onchange="this.form.submit()">
                            <option value="" ${empty roleFilter ? 'selected' : ''}>全部</option>
                            <option value="1" ${roleFilter eq '1' ? 'selected' : ''}>教师</option>
                            <option value="0" ${roleFilter eq '0' ? 'selected' : ''}>学生</option>
                        </select>
                    </label>
                    <label class="toolbar-select">
                        <span>组织</span>
                        <select name="org" onchange="this.form.submit()">
                            <option value="">全部组织</option>
                            <c:forEach var="o" items="${orgs}">
                                <c:choose>
                                    <c:when test="${o.type eq '3'}"><c:set var="prefix" value="　　　"/></c:when>
                                    <c:when test="${o.type eq '2'}"><c:set var="prefix" value="　　"/></c:when>
                                    <c:otherwise><c:set var="prefix" value=""/></c:otherwise>
                                </c:choose>
                                <option value="${o.id}" ${orgFilter eq o.id ? 'selected' : ''}>${prefix}<c:out value="${o.name}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                    <div class="toolbar-btns">
                        <button type="submit" class="btn btn-primary btn-mini">查询</button>
                        <a class="btn btn-ghost btn-mini" href="${pageContext.request.contextPath}/teacher/users">重置</a>
                    </div>
                    <span class="toolbar-count">筛选结果 <b>${totalFiltered}</b> 个账号</span>
                </form>
            </div>

            <form id="batchForm" method="post" action="${pageContext.request.contextPath}/teacher/users/batchReset">
                <div class="batch-bar">
                    <label class="form-check">
                        <input type="checkbox" id="checkAll">
                        <span>全选本页</span>
                    </label>
                    <span class="muted">已选 <b id="checkedNum">0</b> 项</span>
                    <button type="button" class="btn btn-ghost btn-mini" id="batchResetBtn">批量重置密码</button>
                    <span class="muted">重置后统一为初始密码 Gk123456</span>
                </div>

                <div class="table-wrap">
                    <table class="data">
                        <thead>
                        <tr>
                            <th class="col-check"></th>
                            <th>
                                <c:url var="sortUsername" value="/teacher/users">
                                    <c:param name="kw" value="${kw}"/><c:param name="role" value="${roleFilter}"/>
                                    <c:param name="org" value="${orgFilter}"/><c:param name="sort" value="username"/>
                                    <c:param name="dir" value="${sort eq 'username' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                                </c:url>
                                <a class="th-sort ${sort eq 'username' ? 'active' : ''}" href="${sortUsername}">账号 <span class="th-arrow">${sort eq 'username' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                            </th>
                            <th>
                                <c:url var="sortRealname" value="/teacher/users">
                                    <c:param name="kw" value="${kw}"/><c:param name="role" value="${roleFilter}"/>
                                    <c:param name="org" value="${orgFilter}"/><c:param name="sort" value="realname"/>
                                    <c:param name="dir" value="${sort eq 'realname' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                                </c:url>
                                <a class="th-sort ${sort eq 'realname' ? 'active' : ''}" href="${sortRealname}">姓名 <span class="th-arrow">${sort eq 'realname' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                            </th>
                            <th>
                                <c:url var="sortRole" value="/teacher/users">
                                    <c:param name="kw" value="${kw}"/><c:param name="role" value="${roleFilter}"/>
                                    <c:param name="org" value="${orgFilter}"/><c:param name="sort" value="role"/>
                                    <c:param name="dir" value="${sort eq 'role' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                                </c:url>
                                <a class="th-sort ${sort eq 'role' ? 'active' : ''}" href="${sortRole}">角色 <span class="th-arrow">${sort eq 'role' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                            </th>
                            <th>
                                <c:url var="sortOrg" value="/teacher/users">
                                    <c:param name="kw" value="${kw}"/><c:param name="role" value="${roleFilter}"/>
                                    <c:param name="org" value="${orgFilter}"/><c:param name="sort" value="org"/>
                                    <c:param name="dir" value="${sort eq 'org' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                                </c:url>
                                <a class="th-sort ${sort eq 'org' ? 'active' : ''}" href="${sortOrg}">所属组织 <span class="th-arrow">${sort eq 'org' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                            </th>
                            <th style="width:28%;">操作</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="item" items="${users}">
                            <tr>
                                <td class="col-check">
                                    <c:if test="${item.role ne '2'}">
                                        <input type="checkbox" class="row-check" name="usernames" value="<c:out value='${item.username}'/>">
                                    </c:if>
                                </td>
                                <td class="num"><c:out value="${item.username}"/></td>
                                <td><c:out value="${item.realname}"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${item.role eq '2'}"><span class="badge badge-admin">管理员</span></c:when>
                                        <c:when test="${item.role eq '1'}"><span class="badge badge-ok">教师</span></c:when>
                                        <c:otherwise><span class="badge badge-mute">学生</span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="org-cell" data-role="${item.role}" data-orgs="${fn:escapeXml(item.orgIdsCsv)}" data-taught="${fn:escapeXml(empty teacherTaughtClasses[item.username] ? '' : teacherTaughtClasses[item.username])}">
                                    <c:choose>
                                        <c:when test="${empty item.orgName}"><span class="muted">未分配</span></c:when>
                                        <c:otherwise><span class="org-cell-text"><c:out value="${item.orgName}"/></c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="col-act">
                                    <div class="ops-cell">
                                        <c:choose>
                                            <c:when test="${item.role eq '2'}">
                                                <button type="button" class="row-op" disabled title="管理员账号不支持在此编辑">编辑</button>
                                                <button type="button" class="row-op" disabled title="管理员账号不支持在此重置密码">重置密码</button>
                                            </c:when>
                                            <c:otherwise>
                                                <button type="button" class="row-op btn-edit"
                                                        data-username="${fn:escapeXml(item.username)}"
                                                        data-realname="${fn:escapeXml(item.realname)}"
                                                        data-role="${item.role}"
                                                        data-org="${item.orgId}"
                                                        data-orgs="${fn:escapeXml(item.orgIdsCsv)}">编辑</button>
                                                <button type="button" class="row-op btn-reset"
                                                        data-username="${fn:escapeXml(item.username)}"
                                                        data-realname="${fn:escapeXml(item.realname)}">重置密码</button>
                                                <button type="button" class="row-op is-danger btn-delete-stu"
                                                        data-username="${fn:escapeXml(item.username)}"
                                                        data-realname="${fn:escapeXml(item.realname)}"
                                                        data-role="${item.role}">移除</button>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty users}">
                            <tr><td colspan="6" class="muted center">当前筛选条件下暂无匹配账号</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </form>

            <div class="card-pad" style="padding-top:0;">
                <c:url var="pageBase" value="/teacher/users">
                    <c:param name="kw" value="${kw}"/><c:param name="role" value="${roleFilter}"/>
                    <c:param name="org" value="${orgFilter}"/><c:param name="sort" value="${sort}"/>
                    <c:param name="dir" value="${dir}"/>
                </c:url>
                <div class="pager">
                    <span class="pg-total">共 ${totalFiltered} 条</span>
                    <div class="pg-nav" role="navigation" aria-label="分页">
                        <c:choose>
                            <c:when test="${page gt 1}">
                                <a class="pg-arrow" href="${pageBase}&page=${page - 1}" aria-label="上一页" title="上一页">‹</a>
                            </c:when>
                            <c:otherwise>
                                <span class="pg-arrow disabled" aria-disabled="true">‹</span>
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
                                <span class="pg-arrow disabled" aria-disabled="true">›</span>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    <span class="pg-size">${pageSize}条/页</span>
                </div>
            </div>
        </div>

        <p class="dash-foot">说明：新增账号和重置密码后的初始密码均为 Gk123456；学生账号只能归属一个班级；教师的院系、专业与所带班级可在「关联图」中查看，详细归属在编辑弹窗中修改；教师姓名变更会同步到课程和选课记录。移除学生会同时删除其选课记录、班级归属和通知记录，且无法恢复，教师与管理员账号不能移除。批量导入请使用 UTF-8 编码的 CSV，列顺序为：账号, 姓名, 角色, 组织（组织可填 ID、完整路径或唯一名称，含逗号的字段用双引号包裹）。</p>
    </div>
</div>
</div>

<!-- 新增账号弹窗 -->
<div id="addMask" class="confirm-mask" hidden>
    <form class="confirm-box" id="addForm" method="post" action="${pageContext.request.contextPath}/teacher/users/add" autocomplete="off">
        <h3 class="confirm-title" id="addTitle">新增账号</h3>
        <div class="form-tabs" style="margin-top:12px;margin-bottom:12px;">
            <div class="role-opt">
                <input type="radio" id="newRoleTeacher" name="role" value="1">
                <label for="newRoleTeacher">教师</label>
            </div>
            <div class="role-opt">
                <input type="radio" id="newRoleStudent" name="role" value="0">
                <label for="newRoleStudent">学生</label>
            </div>
        </div>
        <p class="confirm-text" id="addDesc"></p>
        <input type="text" id="newUsername" name="username" class="form-control" maxlength="20"
               placeholder="工号（4-20 位字母或数字）" style="margin-bottom:12px;" required>
        <input type="text" id="newRealname" name="realname" class="form-control" maxlength="20"
               placeholder="教师姓名" style="margin-bottom:12px;" required>
        <div class="org-field" id="newOrgField">
            <div class="org-multi" id="newOrgMulti" hidden></div>
            <select name="orgId" id="newOrg" class="form-control org-single" style="margin-bottom:20px;"></select>
        </div>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="addCancel">取消</button>
            <button type="submit" class="btn btn-primary">确认创建</button>
        </div>
    </form>
</div>

<!-- 重置密码弹窗 -->
<div id="resetMask" class="confirm-mask" hidden>
    <div class="confirm-box">
        <h3 class="confirm-title">重置密码</h3>
        <p class="confirm-text" id="resetText"></p>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="resetCancel">取消</button>
            <button type="button" class="btn btn-primary" id="resetOk">确认重置</button>
        </div>
    </div>
</div>
<form id="resetForm" method="post" action="${pageContext.request.contextPath}/teacher/users/reset" style="display:none;">
    <input type="hidden" name="username" id="resetUsername">
</form>

<!-- 移除学生 / 教师确认弹窗 -->
<div id="delStuMask" class="confirm-mask" hidden>
    <div class="confirm-box">
        <h3 class="confirm-title" id="delStuTitle">移除账号</h3>
        <p class="confirm-text" id="delStuText"></p>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="delStuCancel">取消</button>
            <button type="button" class="btn btn-danger" id="delStuOk">确认移除</button>
        </div>
    </div>
</div>
<form id="delStuForm" method="post" action="${pageContext.request.contextPath}/teacher/users/delete" style="display:none;">
    <input type="hidden" name="username" id="delStuUsername">
</form>

<!-- 批量重置确认弹窗 -->
<div id="batchMask" class="confirm-mask" hidden>
    <div class="confirm-box">
        <h3 class="confirm-title">批量重置密码</h3>
        <p class="confirm-text" id="batchText"></p>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="batchCancel">取消</button>
            <button type="button" class="btn btn-danger" id="batchOk">确认重置</button>
        </div>
    </div>
</div>

<!-- 编辑账号弹窗 -->
<div id="editMask" class="confirm-mask" hidden>
    <form class="confirm-box" id="editForm" method="post" action="${pageContext.request.contextPath}/teacher/users/edit" autocomplete="off">
        <h3 class="confirm-title" id="editTitle">编辑账号</h3>
        <p class="confirm-text" id="editDesc" style="margin-top:4px;margin-bottom:14px;"></p>
        <input type="hidden" name="oldUsername" id="editOldUsername">
        <input type="text" id="editUsername" name="username" class="form-control" maxlength="20"
               placeholder="账号" style="margin-bottom:12px;" required>
        <input type="text" id="editRealname" name="realname" class="form-control" maxlength="20"
               placeholder="姓名" style="margin-bottom:12px;" required>
        <div class="org-field" id="editOrgField">
            <div class="org-multi" id="editOrgMulti" hidden></div>
            <select name="orgId" id="editOrg" class="form-control org-single" style="margin-bottom:20px;"></select>
        </div>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="editCancel">取消</button>
            <button type="submit" class="btn btn-primary">保存修改</button>
        </div>
    </form>
</div>

<!-- 批量导入弹窗 -->
<div id="importMask" class="confirm-mask" hidden>
    <form class="confirm-box" id="importForm" method="post"
          action="${pageContext.request.contextPath}/teacher/users/import" enctype="multipart/form-data">
        <h3 class="confirm-title">批量导入账号</h3>
        <p class="confirm-text" style="text-align:left;line-height:1.8;">
            上传 UTF-8 编码的 CSV 文件，列顺序为：<b>账号,姓名,角色,所属组织</b><br>
            角色可填「教师 / 学生」或「1 / 0」；组织可填组织 ID、完整路径（如 计算机学院/软件工程/软件 2301 班）或唯一组织名称；字段含逗号时用双引号包裹。<br>
            首行表头会自动跳过，单次最多 500 行；初始密码统一为 Gk123456。
        </p>
        <input type="file" name="file" id="importFile" accept=".csv,text/csv" class="form-control" style="margin-bottom:18px;" required>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="importCancel">取消</button>
            <button type="submit" class="btn btn-primary">开始导入</button>
        </div>
    </form>
</div>

<!-- 教师组织关联图弹窗：仅展示该教师归属组织与所带班级，其他无关节点不显示 -->
<div id="graphMask" class="confirm-mask graph-mask" hidden>
    <div class="graph-box" role="dialog" aria-modal="true" aria-labelledby="graphTitle">
        <div class="graph-head">
            <div class="graph-head-main">
                <span class="graph-ico" aria-hidden="true">
                    <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="8" y="2.5" width="4" height="3.4" rx="1"/><rect x="2.5" y="14" width="4" height="3.4" rx="1"/><rect x="13.5" y="14" width="4" height="3.4" rx="1"/><path d="M10 5.9v3.4M4.5 14v-2.3h11V14"/></svg>
                </span>
                <div>
                    <h3 class="confirm-title" id="graphTitle">组织关联图</h3>
                    <p class="graph-sub" id="graphSub"></p>
                </div>
            </div>
            <button type="button" class="graph-close" id="graphClose" aria-label="关闭">&times;</button>
        </div>
        <div class="graph-legend">
            <span><i class="lg-dot lg-mine"></i>归属组织</span>
            <span><i class="lg-dot lg-taught"></i>所带班级</span>
            <span><i class="lg-dot lg-path"></i>关联路径</span>
        </div>
        <div class="graph-scroll" id="graphScroll">
            <div class="graph-tree" id="graphTree"></div>
        </div>
        <div class="graph-foot" id="graphFoot"></div>
    </div>
</div>

<script id="orgOptionsData" type="application/json">${orgOptionsJson}</script>
<script>
(function () {
    var addMask = document.getElementById('addMask');
    var resetMask = document.getElementById('resetMask');
    var editMask = document.getElementById('editMask');
    var batchMask = document.getElementById('batchMask');
    var importMask = document.getElementById('importMask');
    var graphMask = document.getElementById('graphMask');
    function close(mask) { mask.hidden = true; }

    // ---------- 组织选择：学生单选班级；教师多选（院系/专业/班级，可带多个班级） ----------
    var ORGS = [];
    (function () {
        var el = document.getElementById('orgOptionsData');
        if (el) { try { ORGS = JSON.parse(el.textContent) || []; } catch (e) { ORGS = []; } }
    })();
    function orgNameById(id) {
        for (var i = 0; i < ORGS.length; i++) { if (String(ORGS[i].id) === String(id)) { return ORGS[i].name; } }
        return '';
    }
    function orgLabel(o) {
        if (o.type === '2') {
            var pn = orgNameById(o.parentId);
            return (pn ? pn + ' / ' : '') + o.name;
        }
        if (o.type === '3') {
            var pn2 = orgNameById(o.parentId);
            return (pn2 ? pn2 + ' / ' : '') + o.name;
        }
        return o.name;
    }
    function parseCsv(csv) {
        if (!csv) { return []; }
        return String(csv).split(',').map(function (s) { return s.trim(); }).filter(Boolean);
    }
    function orgById(id) {
        for (var i = 0; i < ORGS.length; i++) { if (String(ORGS[i].id) === String(id)) { return ORGS[i]; } }
        return null;
    }
    // 由任意组织向上追溯到所属院系（type=1），用于"教师统一显示院系"
    function collegeOf(id) {
        var cur = orgById(id), guard = 0;
        while (cur && guard++ < 12) {
            if (cur.type === '1') { return cur; }
            if (!cur.parentId) { return null; }
            cur = orgById(cur.parentId);
        }
        return null;
    }

    // 账号列表：教师统一显示院系，并附"关联图"入口
    function decorateOrgCells() {
        var cells = document.querySelectorAll('.org-cell');
        for (var i = 0; i < cells.length; i++) {
            (function (td) {
                var role = td.getAttribute('data-role');
                var orgs = parseCsv(td.getAttribute('data-orgs'));
                var taught = parseCsv(td.getAttribute('data-taught'));
                if (role !== '1') { return; } // 学生/管理员保持原展示
                var colleges = [], seen = {};
                for (var j = 0; j < orgs.length; j++) {
                    var c = collegeOf(orgs[j]);
                    if (c && !seen[c.id]) { seen[c.id] = 1; colleges.push(c); }
                }
                td.innerHTML = '';
                var label = document.createElement('span');
                label.className = 'org-cell-college';
                label.textContent = colleges.length
                    ? colleges.map(function (o) { return o.name; }).join('、')
                    : '未分配院系';
                td.appendChild(label);
                var link = document.createElement('button');
                link.type = 'button';
                link.className = 'org-graph-link';
                link.setAttribute('title', '查看该教师的组织关联架构图');
                link.innerHTML = '<svg viewBox="0 0 16 16" aria-hidden="true"><rect x="6" y="1.5" width="4" height="3.4" rx="1"/><rect x="1" y="11" width="4" height="3.4" rx="1"/><rect x="11" y="11" width="4" height="3.4" rx="1"/><path d="M8 4.9v3.1M3 11V8h10v3"/></svg>关联图';
                link.addEventListener('click', function () { openGraph(orgs, taught, td.parentNode); });
                td.appendChild(link);
            })(cells[i]);
        }
    }

    // ---------- 教师组织关联图：仅渲染归属组织、所带班级及其上级路径，无关节点不显示 ----------
    function childrenOf(pid) {
        return ORGS.filter(function (o) { return String(o.parentId) === String(pid); });
    }
    function nodeEl(o, assignedMap, taughtMap, includedMap) {
        var id = String(o.id);
        var isTaught = !!taughtMap[id], isAssigned = !!assignedMap[id];
        var item = document.createElement('div');
        item.className = 'gt-node ' + (isTaught ? 'is-taught' : (isAssigned ? 'is-mine' : 'is-path'));

        var main = document.createElement('div');
        main.className = 'gt-node-main';
        var dot = document.createElement('span'); dot.className = 'gt-dot';
        var name = document.createElement('span'); name.className = 'gt-name'; name.textContent = o.name;
        var type = document.createElement('span'); type.className = 'gt-type';
        type.textContent = o.type === '1' ? '院系' : (o.type === '2' ? '专业' : '班级');
        main.appendChild(dot); main.appendChild(name); main.appendChild(type);
        if (isTaught || isAssigned) {
            var tag = document.createElement('span');
            tag.className = 'gt-tag ' + (isTaught ? 'gt-tag-taught' : 'gt-tag-mine');
            tag.textContent = isTaught ? '所带班级' : '归属组织';
            main.appendChild(tag);
        }
        item.appendChild(main);

        var kids = childrenOf(o.id).filter(function (k) { return !!includedMap[String(k.id)]; });
        if (kids.length) {
            var childWrap = document.createElement('div');
            childWrap.className = 'gt-children';
            kids.forEach(function (k) { childWrap.appendChild(nodeEl(k, assignedMap, taughtMap, includedMap)); });
            item.appendChild(childWrap);
        }
        return item;
    }
    function openGraph(assignedOrgs, taughtOrgs, row) {
        var assignedMap = {}, taughtMap = {}, includedMap = {};
        function addWithPath(id) {
            var cur = orgById(id), guard = 0;
            while (cur && guard++ < 12) {
                includedMap[String(cur.id)] = 1;
                if (!cur.parentId) { break; }
                cur = orgById(cur.parentId);
            }
        }
        assignedOrgs.forEach(function (id) {
            var k = String(id);
            if (orgById(k)) { assignedMap[k] = 1; addWithPath(k); }
        });
        taughtOrgs.forEach(function (id) {
            var k = String(id);
            if (orgById(k)) { taughtMap[k] = 1; addWithPath(k); }
        });

        var name = '';
        if (row && row.cells[2]) { name = row.cells[2].textContent.trim(); }
        var counts = { '1': 0, '2': 0, '3': 0 };
        ORGS.forEach(function (o) { if (includedMap[String(o.id)]) { counts[o.type] = (counts[o.type] || 0) + 1; } });

        document.getElementById('graphTitle').textContent = '组织关联' + (name ? ' · ' + name : '');
        document.getElementById('graphSub').textContent = (assignedOrgs.length || taughtOrgs.length)
            ? '仅展示该教师归属的院系、专业与所带班级，其他无关节点不显示。'
            : '该教师暂未归属组织，也没有所带班级。';

        var tree = document.getElementById('graphTree');
        tree.innerHTML = '';
        var roots = ORGS.filter(function (o) {
            var id = String(o.id);
            if (!includedMap[id]) { return false; }
            return !o.parentId || !includedMap[String(o.parentId)];
        });
        if (!roots.length) {
            var empty = document.createElement('div');
            empty.className = 'graph-empty';
            empty.textContent = '该教师暂未关联组织';
            tree.appendChild(empty);
        } else {
            roots.forEach(function (o) { tree.appendChild(nodeEl(o, assignedMap, taughtMap, includedMap)); });
        }

        var parts = [];
        if (counts['1']) { parts.push(counts['1'] + ' 个院系'); }
        if (counts['2']) { parts.push(counts['2'] + ' 个专业'); }
        if (counts['3']) { parts.push(counts['3'] + ' 个班级'); }
        document.getElementById('graphFoot').textContent = parts.length ? '共 ' + parts.join(' · ') : '';
        graphMask.hidden = false;
    }
    document.getElementById('graphClose').addEventListener('click', function () { close(graphMask); });

    // 学生：原生单选班级
    function fillSingleSelect(sel, currentId) {
        if (!sel) { return; }
        sel.innerHTML = '';
        var ph = document.createElement('option');
        ph.value = ''; ph.textContent = '请选择班级'; ph.disabled = true; ph.selected = true;
        sel.appendChild(ph);
        for (var i = 0; i < ORGS.length; i++) {
            if (ORGS[i].type !== '3') { continue; }
            var opt = document.createElement('option');
            opt.value = ORGS[i].id; opt.textContent = orgLabel(ORGS[i]);
            sel.appendChild(opt);
        }
        sel.value = currentId ? String(currentId) : '';
    }

    function orgTypeById(id) {
        for (var i = 0; i < ORGS.length; i++) { if (String(ORGS[i].id) === String(id)) { return ORGS[i].type; } }
        return '';
    }
    // 教师组织归属：两种模式
    //   class   = 带班级授课：显示院系/专业/班级三组，可多选（一个老师带多个班级）
    //   college = 仅归属院系（不带班级）：只显示院系，单选（人事挂靠院系、不承担具体班级）
    var orgMultiSeq = 0;
    function createOrgMulti(container, inputName) {
        container.innerHTML = '';
        container.className = 'org-multi';
        var seq = ++orgMultiSeq;
        var mode = 'class';
        var trigger = document.createElement('button');
        trigger.type = 'button'; trigger.className = 'org-multi-trigger';
        var hiddenWrap = document.createElement('div');
        hiddenWrap.className = 'org-multi-hidden';
        var panel = document.createElement('div');
        panel.className = 'org-multi-panel'; panel.hidden = true;

        // 模式切换：带班级 / 仅院系
        var modeBar = document.createElement('div'); modeBar.className = 'org-multi-mode';
        var modeRadios = {};
        [{ v: 'class', t: '带班级授课' }, { v: 'college', t: '仅归属院系（不带班级）' }].forEach(function (m) {
            var lab = document.createElement('label'); lab.className = 'org-multi-mode-opt';
            var r = document.createElement('input'); r.type = 'radio'; r.name = 'orgMode_' + seq;
            r.value = m.v; r.className = 'org-multi-mode-rb'; modeRadios[m.v] = r;
            r.addEventListener('change', function () { if (r.checked) { switchMode(m.v); } });
            var sp = document.createElement('span'); sp.textContent = m.t;
            lab.appendChild(r); lab.appendChild(sp); modeBar.appendChild(lab);
        });
        panel.appendChild(modeBar);

        var groups = [ { t: '1', name: '院系' }, { t: '2', name: '专业' }, { t: '3', name: '班级' } ];
        var boxes = {};
        var sections = [];
        groups.forEach(function (g) {
            var list = ORGS.filter(function (o) { return o.type === g.t; });
            if (!list.length) { return; }
            var sec = document.createElement('div'); sec.className = 'org-multi-group';
            sec.setAttribute('data-type', g.t);
            var hd = document.createElement('div'); hd.className = 'org-multi-group-hd'; hd.textContent = g.name;
            sec.appendChild(hd);
            list.forEach(function (o) {
                var lab = document.createElement('label'); lab.className = 'org-multi-opt';
                var cb = document.createElement('input'); cb.type = 'checkbox'; cb.value = o.id;
                cb.className = 'org-multi-cb';
                boxes[String(o.id)] = cb;
                var sp = document.createElement('span'); sp.textContent = orgLabel(o);
                cb.addEventListener('change', function () {
                    // 仅院系模式：院系单选，勾选一个自动取消其它院系
                    if (mode === 'college' && cb.checked) {
                        Object.keys(boxes).forEach(function (k) {
                            if (k !== String(o.id) && orgTypeById(k) === '1') { boxes[k].checked = false; }
                        });
                    }
                    sync();
                });
                lab.appendChild(cb); lab.appendChild(sp); sec.appendChild(lab);
            });
            sections.push(sec);
            panel.appendChild(sec);
        });
        var hint = document.createElement('div'); hint.className = 'org-multi-hint';
        panel.appendChild(hint);
        container.appendChild(trigger); container.appendChild(hiddenWrap); container.appendChild(panel);

        function selected() {
            return Object.keys(boxes).filter(function (k) { return boxes[k].checked; });
        }
        function sync() {
            var sel = selected();
            var label;
            if (mode === 'college') {
                label = sel.length ? ('院系：' + orgNameById(sel[0])) : '选择院系（不带班级）';
            } else {
                label = sel.length ? ('已选 ' + sel.length + ' 项：' + sel.map(function (id) { return orgNameById(id); }).slice(0, 2).join('、') + (sel.length > 2 ? ' 等' : '')) : '选择归属组织（可多选）';
            }
            trigger.textContent = label;
            trigger.classList.toggle('has-value', sel.length > 0);
            hint.textContent = mode === 'college'
                ? '仅人事挂靠一个院系，不选班级则不算带班教师'
                : '可多选，一个教师可带多个班级；若不带班级请切换为「仅归属院系」';
            hiddenWrap.innerHTML = '';
            sel.forEach(function (id) {
                var h = document.createElement('input');
                h.type = 'hidden'; h.name = inputName; h.value = id;
                hiddenWrap.appendChild(h);
            });
        }
        function switchMode(m) {
            mode = m;
            modeRadios[m].checked = true;
            // 切换模式时清空已选，避免带了班级又切到仅院系导致数据混乱
            Object.keys(boxes).forEach(function (k) { boxes[k].checked = false; });
            sections.forEach(function (sec) {
                sec.hidden = (m === 'college' && sec.getAttribute('data-type') !== '1');
            });
            sync();
        }
        trigger.addEventListener('click', function (e) {
            e.stopPropagation();
            panel.hidden = !panel.hidden;
        });
        document.addEventListener('click', function (e) {
            if (!container.contains(e.target)) { panel.hidden = true; }
        });
        return {
            set: function (csv) {
                var ids = parseCsv(csv);
                // 根据已有组织推断模式：含专业/班级 → 带班级；否则按院系数量决定
                var hasNonCollege = ids.some(function (id) { return orgTypeById(id) !== '1'; });
                var collegeIds = ids.filter(function (id) { return orgTypeById(id) === '1'; });
                var inferred = hasNonCollege || collegeIds.length > 1 ? 'class' : 'college';
                modeRadios[inferred].checked = true;
                mode = inferred;
                sections.forEach(function (sec) {
                    sec.hidden = (mode === 'college' && sec.getAttribute('data-type') !== '1');
                });
                Object.keys(boxes).forEach(function (k) { boxes[k].checked = false; });
                if (mode === 'college') {
                    if (collegeIds.length && boxes[collegeIds[0]]) { boxes[collegeIds[0]].checked = true; }
                } else {
                    ids.forEach(function (id) { if (boxes[id]) { boxes[id].checked = true; } });
                }
                sync();
            },
            clear: function () {
                Object.keys(boxes).forEach(function (k) { boxes[k].checked = false; });
                switchMode('class');
            }
        };
    }
    var newOrgMulti = createOrgMulti(document.getElementById('newOrgMulti'), 'orgId');
    var editOrgMulti = createOrgMulti(document.getElementById('editOrgMulti'), 'orgId');

    var addTitle = document.getElementById('addTitle');
    var addDesc = document.getElementById('addDesc');
    var newUsername = document.getElementById('newUsername');
    var newRealname = document.getElementById('newRealname');
    var newOrg = document.getElementById('newOrg');
    var roleTeacher = document.getElementById('newRoleTeacher');
    var roleStudent = document.getElementById('newRoleStudent');

    function syncAddRole(presetOrg) {
        var isTeacher = roleTeacher.checked;
        addTitle.textContent = isTeacher ? '新增教师账号' : '新增学生账号';
        addDesc.textContent = isTeacher
            ? '创建后教师可登录后台管理本人承担的课程；带班级可多选，不带班级选「仅归属院系」即可。初始密码统一为 Gk123456。'
            : '创建后学生可登录学生端选课，初始密码统一为 Gk123456。';
        newUsername.placeholder = isTeacher ? '工号（4-20 位字母或数字）' : '学号（4-20 位字母或数字）';
        newRealname.placeholder = isTeacher ? '教师姓名' : '学生姓名';
        var multi = document.getElementById('newOrgMulti');
        multi.hidden = !isTeacher;
        newOrg.hidden = isTeacher;
        newOrg.disabled = isTeacher;
        if (isTeacher) { newOrgMulti.clear(); }
        else { newOrg.disabled = false; fillSingleSelect(newOrg, presetOrg || ''); }
    }
    roleTeacher.addEventListener('change', function () { syncAddRole(''); });
    roleStudent.addEventListener('change', function () { syncAddRole(''); });

    document.getElementById('openAdd').addEventListener('click', function () {
        document.getElementById('addForm').reset();
        var filter = '${roleFilter}';
        roleStudent.checked = (filter === '0');
        roleTeacher.checked = (filter !== '0');
        var orgFilter = '${orgFilter}';
        syncAddRole(orgFilter);
        addMask.hidden = false;
        newUsername.focus();
    });
    document.getElementById('addCancel').addEventListener('click', function () { close(addMask); });

    var addForm = document.getElementById('addForm');
    addForm.addEventListener('submit', function (e) {
        var uname = newUsername.value.trim();
        var rname = newRealname.value.trim();
        if (!/^[A-Za-z0-9]{4,20}$/.test(uname)) { e.preventDefault(); newUsername.focus(); return; }
        if (!rname) { e.preventDefault(); newRealname.focus(); return; }
        if (roleStudent.checked && !newOrg.value) {
            e.preventDefault();
            alert('请为学生选择所在班级');
            newOrg.focus();
        }
    });

    var resetBtns = document.querySelectorAll('.btn-reset');
    for (var i = 0; i < resetBtns.length; i++) {
        resetBtns[i].addEventListener('click', function () {
            var username = this.getAttribute('data-username');
            var realname = this.getAttribute('data-realname');
            document.getElementById('resetText').textContent = '确认将账号 ' + username + '（' + realname + '）的密码重置为初始密码 Gk123456？重置后请提醒本人尽快修改。';
            document.getElementById('resetUsername').value = username;
            resetMask.hidden = false;
        });
    }
    document.getElementById('resetCancel').addEventListener('click', function () { close(resetMask); });
    document.getElementById('resetOk').addEventListener('click', function () {
        document.getElementById('resetForm').submit();
    });

    var delStuBtns = document.querySelectorAll('.btn-delete-stu');
    for (var m = 0; m < delStuBtns.length; m++) {
        delStuBtns[m].addEventListener('click', function () {
            var username = this.getAttribute('data-username');
            var realname = this.getAttribute('data-realname');
            var role = this.getAttribute('data-role');
            var isTeacher = role === '1';
            document.getElementById('delStuTitle').textContent = isTeacher ? '移除教师' : '移除学生';
            document.getElementById('delStuText').textContent = isTeacher
                ? '确认移除教师 ' + realname + '（' + username + '）？将清除其组织归属与通知记录，其发布的公告作为历史保留；若名下仍有课程将无法移除。操作不可恢复。'
                : '确认移除学生 ' + realname + '（' + username + '）？将同时清除该生的选课记录、班级归属与通知记录，且不可恢复。';
            document.getElementById('delStuUsername').value = username;
            delStuMask.hidden = false;
        });
    }
    document.getElementById('delStuCancel').addEventListener('click', function () { close(delStuMask); });
    document.getElementById('delStuOk').addEventListener('click', function () {
        document.getElementById('delStuForm').submit();
    });

    /* 勾选与批量重置 */
    var checkAll = document.getElementById('checkAll');
    var rowChecks = document.querySelectorAll('.row-check');
    var checkedNum = document.getElementById('checkedNum');
    function syncChecked() {
        var n = 0;
        for (var j = 0; j < rowChecks.length; j++) { if (rowChecks[j].checked) n++; }
        checkedNum.textContent = n;
        if (checkAll) {
            checkAll.checked = rowChecks.length > 0 && n === rowChecks.length;
        }
    }
    if (checkAll) {
        checkAll.addEventListener('change', function () {
            for (var j = 0; j < rowChecks.length; j++) { rowChecks[j].checked = checkAll.checked; }
            syncChecked();
        });
    }
    for (var r = 0; r < rowChecks.length; r++) {
        rowChecks[r].addEventListener('change', syncChecked);
    }
    document.getElementById('batchResetBtn').addEventListener('click', function () {
        var n = parseInt(checkedNum.textContent, 10) || 0;
        if (n === 0) { alert('请先勾选要重置密码的账号'); return; }
        document.getElementById('batchText').textContent = '确认将已勾选的 ' + n + ' 个账号密码统一重置为 Gk123456？重置后请提醒本人及时修改。';
        batchMask.hidden = false;
    });
    document.getElementById('batchCancel').addEventListener('click', function () { close(batchMask); });
    document.getElementById('batchOk').addEventListener('click', function () {
        document.getElementById('batchForm').submit();
    });

    /* 编辑账号 */
    var editForm = document.getElementById('editForm');
    var editTitle = document.getElementById('editTitle');
    var editDesc = document.getElementById('editDesc');
    var editOldUsername = document.getElementById('editOldUsername');
    var editUsername = document.getElementById('editUsername');
    var editRealname = document.getElementById('editRealname');
    var editOrg = document.getElementById('editOrg');
    var editRole = '0';

    var editBtns = document.querySelectorAll('.btn-edit');
    for (var k = 0; k < editBtns.length; k++) {
        editBtns[k].addEventListener('click', function () {
            var username = this.getAttribute('data-username');
            var realname = this.getAttribute('data-realname');
            var isTeacher = this.getAttribute('data-role') === '1';
            var orgId = this.getAttribute('data-org');
            var orgsCsv = this.getAttribute('data-orgs') || '';
            editRole = isTeacher ? '1' : '0';
            editTitle.textContent = isTeacher ? '编辑教师账号' : '编辑学生账号';
            editDesc.textContent = isTeacher
                ? '修改教师账号信息；姓名变更会同步更新课程表中该教师的课程。密码不支持在此修改，请使用「重置密码」重置为初始密码 Gk123456。'
                : '修改学生账号信息；学号变更会同步更新该生的选课记录。密码不支持在此修改，请使用「重置密码」重置为初始密码 Gk123456。';
            editUsername.placeholder = isTeacher ? '工号（4-20 位字母或数字）' : '学号（4-20 位字母或数字）';
            editRealname.placeholder = isTeacher ? '教师姓名' : '学生姓名';
            editOldUsername.value = username;
            editUsername.value = username;
            editRealname.value = realname;
            var editMulti = document.getElementById('editOrgMulti');
            editMulti.hidden = !isTeacher;
            editOrg.hidden = isTeacher;
            editOrg.disabled = isTeacher;
            if (isTeacher) { editOrgMulti.set(orgsCsv || ((orgId && orgId !== '0') ? orgId : '')); }
            else { editOrg.disabled = false; fillSingleSelect(editOrg, (orgId && orgId !== '0') ? orgId : ''); }
            editMask.hidden = false;
            editUsername.focus();
            editUsername.select();
        });
    }
    document.getElementById('editCancel').addEventListener('click', function () { close(editMask); });
    editForm.addEventListener('submit', function (e) {
        var uname = editUsername.value.trim();
        var rname = editRealname.value.trim();
        if (!/^[A-Za-z0-9]{4,20}$/.test(uname)) { e.preventDefault(); editUsername.focus(); return; }
        if (!rname) { e.preventDefault(); editRealname.focus(); return; }
        if (editRole === '0' && !editOrg.value) {
            e.preventDefault();
            alert('请为学生选择所在班级');
            editOrg.focus();
        }
    });

    /* 批量导入 */
    document.getElementById('openImport').addEventListener('click', function () {
        document.getElementById('importForm').reset();
        importMask.hidden = false;
    });
    document.getElementById('importCancel').addEventListener('click', function () { close(importMask); });

    [addMask, resetMask, editMask, batchMask, importMask, graphMask, delStuMask].forEach(function (mask) {
        mask.addEventListener('click', function (e) { if (e.target === mask) { close(mask); } });
    });
    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') {
            close(addMask); close(resetMask); close(editMask); close(batchMask); close(importMask); close(graphMask); close(delStuMask);
        }
    });
    decorateOrgCells();
    syncChecked();
})();
</script>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
