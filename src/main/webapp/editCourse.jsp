<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    request.setAttribute("active", "courses");
    String msg = (String) session.getAttribute("msg");
    if (msg != null) { session.removeAttribute("msg"); }
    pageContext.setAttribute("flash", msg);
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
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
    <title>编辑课程 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui425" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>

<div class="admin-shell">

<%@ include file="_sidebar.jsp" %>

<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">教务管理 <span>/</span> 课程管理 <span>/</span> <b>编辑课程</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>

<div class="container">
    <div class="page-head">
        <div>
            <h1 class="page-title">编辑课程</h1>
            <p class="page-desc">${me.admin ? '可修改全部课程信息：课程编号、名称、授课教师、学分、上课时间、地点与限选人数' : '修改本人承担课程的课程信息，保存前自动校验排课与教室占用冲突'}</p>
        </div>
        <div class="page-meta">
            <span class="meta-label">当前学期</span>
            <span class="meta-value"><c:out value="${term}"/></span>
        </div>
    </div>

    <c:if test="${not empty flash}">
        <div class="alert alert-err"><c:out value="${flash}"/></div>
    </c:if>

    <div class="course-layout">
        <div class="card card-pad add-course-card">
            <form action="${pageContext.request.contextPath}/teacher/edit" method="post" id="editForm">
                <input type="hidden" name="oldCourseId" value="<c:out value='${course.courseId}'/>">
                <div class="course-form-grid">
                    <div class="form-group">
                        <label for="courseId">课程编号</label>
                        <input type="text" id="courseId" name="courseId" class="form-control"
                               value="<c:out value='${course.courseId}'/>" placeholder="例如 CS0007（6 位）" maxlength="6" required>
                    </div>

                    <div class="form-group">
                        <label for="courseName">课程名称</label>
                        <input type="text" id="courseName" name="courseName" class="form-control"
                               value="<c:out value='${course.courseName}'/>" placeholder="请输入课程名称" required>
                    </div>

                    <div class="form-group">
                        <label for="teacher">授课教师</label>
                        <c:choose>
                            <c:when test="${me.admin}">
                                <select id="teacher" name="teacher" class="form-control" required>
                                    <option value="">请选择授课教师</option>
                                    <c:forEach var="t" items="${teachers}">
                                        <option value="<c:out value='${t}'/>" ${t eq course.teacher ? 'selected' : ''}><c:out value="${t}"/></option>
                                    </c:forEach>
                                </select>
                            </c:when>
                            <c:otherwise>
                                <input type="text" id="teacher" name="teacher" class="form-control"
                                       value="<c:out value='${me.realname}'/>" readonly>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <div class="form-group">
                        <label for="orgId">开课专业 <button type="button" class="link-add" id="openCreateMajor">＋ 新建专业</button></label>
                        <select id="orgId" name="orgId" class="form-control">
                            <c:set var="curOrgName" value=""/>
                            <c:forEach var="o" items="${orgs}">
                                <c:if test="${courseOrgId eq o.id}">
                                    <c:set var="curOrgName" value="${o.name}"/>
                                </c:if>
                            </c:forEach>
                            <option value="">保持原专业<c:if test="${not empty curOrgName}">（<c:out value="${curOrgName}"/>）</c:if></option>
                            <c:forEach var="o" items="${orgs}">
                                <c:if test="${courseOrgId ne o.id}">
                                    <option value="${o.id}">
                                        <c:out value="${o.name}"/><c:if test="${not empty o.parentName}">（<c:out value="${o.parentName}"/>）</c:if>
                                    </option>
                                </c:if>
                            </c:forEach>
                        </select>
                        <div class="field-note">默认保持当前专业不变，改选其他专业会调整课程归属（专业归属院系），统计与筛选按院系归并；如需新专业可点「＋ 新建专业」即时创建</div>
                        <div id="majorOkTip" class="form-tip" aria-live="polite"></div>
                    </div>

                    <div class="form-group">
                        <label for="point">学分</label>
                        <input type="number" id="point" name="point" class="form-control"
                               value="${course.point}" placeholder="请输入学分" min="1" max="10" required>
                    </div>

                    <div class="form-group grid-span-2">
                        <label>上课安排 <span class="sched-label-sub">每周 1～10 次，每次可单独设置时间与教室</span></label>
                        <div class="sched-editor" id="schedEditor" data-ctx="${pageContext.request.contextPath}" data-exclude="<c:out value='${course.courseId}'/>">
                            <div class="sched-head"><span>次数</span><span>星期</span><span>开始时间</span><span>结束时间</span><span>上课地点</span><span></span></div>
                            <div class="sched-rows">
                                <c:forEach var="sc" items="${schedules}" varStatus="st">
                                    <div class="sched-row">
                                        <span class="sched-seq">第 ${st.index + 1} 次</span>
                                        <select name="day" class="form-control sched-day" aria-label="星期">
                                            <option value="1" ${sc.dayOfWeek eq 1 ? 'selected' : ''}>星期一</option>
                                            <option value="2" ${sc.dayOfWeek eq 2 ? 'selected' : ''}>星期二</option>
                                            <option value="3" ${sc.dayOfWeek eq 3 ? 'selected' : ''}>星期三</option>
                                            <option value="4" ${sc.dayOfWeek eq 4 ? 'selected' : ''}>星期四</option>
                                            <option value="5" ${sc.dayOfWeek eq 5 ? 'selected' : ''}>星期五</option>
                                        </select>
                                        <input type="time" name="start" class="form-control sched-time" step="60" value="${sc.startTime}" aria-label="开始时间" required>
                                        <input type="time" name="end" class="form-control sched-time" step="60" value="${sc.endTime}" aria-label="结束时间" required>
                                        <input type="text" name="place" class="form-control sched-place" list="roomOptions" maxlength="50" value="${fn:escapeXml(sc.location)}" placeholder="如 教三-401" aria-label="上课地点" required>
                                        <button type="button" class="sched-del" title="删除这次课" aria-label="删除这次课">×</button>
                                    </div>
                                </c:forEach>
                            </div>
                            <div class="sched-foot">
                                <button type="button" class="btn btn-ghost btn-mini" data-sched-add>＋ 添加一次课</button>
                                <span class="sched-max">每周最多 10 次（周一至周五，每天最多 2 次）</span>
                            </div>
                        </div>
                        <datalist id="roomOptions">
                            <c:forEach var="room" items="${rooms}"><option value="${fn:escapeXml(room)}"></option></c:forEach>
                        </datalist>
                        <div class="sched-rule">作息范围 08:00～21:30，单次 30 分钟～5 小时；同一天多次课时间不能重叠；不同次可在不同教室，如第一次 教三-401、第二次 实验楼-205。上课地点可从下拉建议选择，也可直接输入。</div>
                        <div id="scheduleTip" class="form-tip" aria-live="polite">修改授课教师和上课安排后，自动检查教师排课与教室占用冲突（已排除本课程自身）</div>
                    </div>
                    <div class="form-group">
                        <label for="limited">限选人数</label>
                        <input type="number" id="limited" name="limited" class="form-control"
                               value="${course.limited}" placeholder="请输入限选人数" min="1" required>
                    </div>
                </div><!-- /.course-form-grid -->

                <div class="form-actions">
                    <button type="submit" class="btn btn-primary">保存修改</button>
                    <a href="${pageContext.request.contextPath}/teacher/courses" class="btn btn-ghost">取消</a>
                </div>
            </form>
        </div>

        <aside class="card card-pad course-side">
            <div class="side-block">
                <h2 class="side-title">修改规则</h2>
                <ul class="rule-list">
                    <li>
                        <span class="rule-index">01</span>
                        <div>
                            <b>教师时间不冲突</b>
                            <p>同一教师不能在同一天同一时间段安排两门课（本课程除外）。</p>
                        </div>
                    </li>
                    <li>
                        <span class="rule-index">02</span>
                        <div>
                            <b>教室占用不冲突</b>
                            <p>同一教室同一时间只安排一门课（本课程除外）。</p>
                        </div>
                    </li>
                    <li>
                        <span class="rule-index">03</span>
                        <div>
                            <b>编号变更保数据</b>
                            <p>修改课程编号时，已选该课的学生记录会同步到新编号，不会丢失。</p>
                        </div>
                    </li>
                </ul>
            </div>
            <div class="side-block">
                <h2 class="side-title">保存后</h2>
                <p class="side-note">修改即时生效并记入操作日志；名额、教师等变更学生端选课列表会同步更新。</p>
            </div>
        </aside>
    </div>

    <!-- 新建专业弹窗：自定义专业名称 + 选择上级院系 -->
    <div class="pwd-mask" id="majorMask" hidden>
        <div class="pwd-box">
            <div class="modal-head">
                <h3 class="pwd-title">新建专业</h3>
                <button type="button" class="modal-close" id="majorClose" aria-label="关闭">
                    <svg viewBox="0 0 16 16"><path d="M4 4l8 8M12 4l-8 8"/></svg>
                </button>
            </div>
            <div class="modal-body">
                <p class="pwd-desc">自定义专业名称并选择其归属的院系，创建后会自动设为本次开课专业。</p>
                <form class="pwd-form" id="majorForm">
                    <label for="majorName">专业名称</label>
                    <input type="text" id="majorName" class="form-control" maxlength="40"
                           placeholder="请输入专业名称" autocomplete="off">
                    <label for="majorCollege">上级院系</label>
                    <select id="majorCollege" class="form-control">
                        <option value="">请选择所属院系</option>
                        <c:forEach var="cl" items="${colleges}">
                            <option value="${cl.id}"><c:out value="${cl.name}"/></option>
                        </c:forEach>
                    </select>
                    <div id="majorErr" class="field-error" aria-live="polite"></div>
                </form>
            </div>
            <div class="modal-foot">
                <button type="button" class="btn btn-ghost" id="majorCancel">取消</button>
                <button type="button" class="btn btn-primary" id="majorSave">创建并选用</button>
            </div>
        </div>
    </div>
</div>
</div>
</div>

<script>
    (function () {
        // ===== 新建专业：弹窗 + AJAX 创建，成功后追加并选中 =====
        var majorMask = document.getElementById('majorMask');
        var majorForm = document.getElementById('majorForm');
        var majorName = document.getElementById('majorName');
        var majorCollege = document.getElementById('majorCollege');
        var majorErr = document.getElementById('majorErr');
        var orgSelect = document.getElementById('orgId');
        var majorSave = document.getElementById('majorSave');

        function openMajor() {
            majorName.value = '';
            majorCollege.value = '';
            majorErr.textContent = '';
            majorMask.hidden = false;
            majorName.focus();
        }
        function closeMajor() { majorMask.hidden = true; }
        function showMajorErr(text) { majorErr.textContent = text; }

        document.getElementById('openCreateMajor').addEventListener('click', openMajor);
        document.getElementById('majorClose').addEventListener('click', closeMajor);
        document.getElementById('majorCancel').addEventListener('click', closeMajor);
        majorMask.addEventListener('click', function (e) { if (e.target === majorMask) closeMajor(); });
        document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && !majorMask.hidden) closeMajor(); });

        majorSave.addEventListener('click', function () {
            var name = majorName.value.trim();
            var collegeId = majorCollege.value;
            if (!name) { showMajorErr('请输入专业名称'); return; }
            if (!collegeId) { showMajorErr('请选择所属院系'); return; }
            showMajorErr('');
            majorSave.disabled = true;
            majorSave.textContent = '创建中…';

            var body = 'action=createMajor&majorName=' + encodeURIComponent(name)
                     + '&collegeId=' + encodeURIComponent(collegeId);
            fetch('${pageContext.request.contextPath}/teacher/add', {
                method: 'POST',
                headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                          'X-Requested-With': 'XMLHttpRequest'},
                body: body
            }).then(function (resp) { return resp.json(); }).then(function (data) {
                if (data && data.code === 200) {
                    var d = data.data || {};
                    var opt = document.createElement('option');
                    opt.value = d.id;
                    opt.textContent = d.name + '（' + d.collegeName + '）';
                    opt.selected = true;
                    orgSelect.appendChild(opt);
                    closeMajor();
                    var okTip = document.getElementById('majorOkTip');
                    okTip.textContent = '✓ 专业「' + d.name + '」已创建并选用';
                    okTip.className = 'form-tip ok';
                } else if (data && data.code === 401) {
                    showMajorErr(data.msg || '登录已失效，请重新登录');
                    setTimeout(function () { window.location.href = '${pageContext.request.contextPath}/login.jsp'; }, 1200);
                } else {
                    showMajorErr((data && data.msg) || '创建失败，请重试');
                }
            }).catch(function () {
                showMajorErr('网络异常，请稍后重试');
            }).then(function () {
                majorSave.disabled = false;
                majorSave.textContent = '创建并选用';
            });
        });
    })();
</script>
<script src="${pageContext.request.contextPath}/assets/js/schedule-editor.js?v=20261216ui478"></script>

</body>
</html>
