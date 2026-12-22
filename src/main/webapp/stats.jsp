<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("active", "stats");
    // 登录成功提示：Session 闪存读取一次后清除，刷新不重复显示
    String msg = (String) session.getAttribute("msg");
    String msgType = (String) session.getAttribute("msgType");
    if (msg != null) {
        session.removeAttribute("msg");
        session.removeAttribute("msgType");
    }
    pageContext.setAttribute("flash", msg);
    pageContext.setAttribute("flashType", msgType);
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${isAdmin ? '数据总览' : '教学概览'} · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui426" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
    <style>
        /* 教学概览四格：数字加大一档、卡片留白收紧，让数据更聚焦 */
        .admin-main .stat { padding: 16px 18px 18px; }
        .admin-main .stat-value { font-size: 36px; }
    </style>
</head>
<body>

<div class="admin-shell">

<%@ include file="_sidebar.jsp" %>

<div class="admin-main">
    <div class="admin-topbar">
        <c:choose>
            <c:when test="${isAdmin}">
                <div class="crumb">工作台 <span>/</span> <b>数据总览</b></div>
            </c:when>
            <c:otherwise>
                <div class="crumb">教务管理 <span>/</span> 工作台 <span>/</span> <b>教学概览</b></div>
            </c:otherwise>
        </c:choose>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>

    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">${isAdmin ? '数据总览' : '教学概览'}</h1>
                <p class="page-desc">${isAdmin ? '全局掌握课程、账号、选课与教师工作量；可按开课院系筛选下方统计报表，页面下方支持明细导出' : '仅统计您本人承担的课程与选课情况，数据实时来自 course 与 elective 表'}</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">统计范围</span>
                <span class="meta-value">${isAdmin ? '全局数据' : '本人承担课程'}</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashType eq 'err' ? 'alert-err' : 'alert-ok'}"><c:out value="${flash}"/></div>
        </c:if>

        <!-- 概览四格：管理员全局统计（不随下方筛选变化）/ 教师个人维度 -->
        <div class="stats">
            <c:choose>
                <c:when test="${isAdmin}">
                    <div class="stat"><div class="stat-label">课程总数</div><div class="stat-value">${overviewCourses}<small>门</small></div></div>
                    <div class="stat"><div class="stat-label">选课记录总数</div><div class="stat-value">${overviewSelections}<small>条</small></div></div>
                    <div class="stat"><div class="stat-label">参与选课学生</div><div class="stat-value">${overviewStudents}<small>人</small></div></div>
                    <div class="stat"><div class="stat-label">预警学分线</div><div class="stat-value">${minCredits}<small>分</small></div></div>
                </c:when>
                <c:otherwise>
                    <div class="stat"><div class="stat-label">承担课程</div><div class="stat-value">${courseCount}<small>门</small></div></div>
                    <div class="stat"><div class="stat-label">选课记录总数</div><div class="stat-value">${selections}<small>条</small></div></div>
                    <div class="stat"><div class="stat-label">承担学分</div><div class="stat-value">${totalPoints}<small>学分</small></div></div>
                    <div class="stat"><div class="stat-label">周课时</div><div class="stat-value">${weeklyPeriods}<small>节/周</small></div></div>
                </c:otherwise>
            </c:choose>
        </div>

        <c:if test="${isAdmin}">
            <form class="toolbar" id="statsForm" method="get" action="${pageContext.request.contextPath}/teacher/stats">
                <label class="toolbar-select">
                    <span>开课院系</span>
                    <select name="org" id="statsOrg">
                        <option value="">全部院系</option>
                        <c:forEach var="o" items="${orgs}">
                            <option value="${o.id}" ${orgFilter eq o.id.toString() ? 'selected' : ''}><c:out value="${o.name}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <div class="toolbar-btns">
                    <a class="btn btn-ghost btn-mini" id="statsReset" href="${pageContext.request.contextPath}/teacher/stats">重置</a>
                    <a class="btn btn-ghost btn-mini" href="#exports">导出数据</a>
                </div>
            </form>
            <div class="report-status${filtered ? ' is-filtered' : ''}" id="statsResult">
                <span class="report-status-dot"></span>
                <span>数据已按当前条件统计：<b><c:out value="${filterSummary}"/></b></span>
                <span class="report-status-time">统计时间 ${generatedAt}</span>
                <c:if test="${filtered}"><span class="tag tag-own">筛选中</span></c:if>
            </div>
        </c:if>

        <div class="dash-grid">
            <!-- 课程学分结构：各学分档课程门数，竖向柱（课程固有属性，与右图选课结果不同源） -->
            <div class="card">
                <div class="card-head">
                    <h2 class="card-title">${isAdmin ? '课程学分结构' : '承担学分结构'}</h2>
                    <span class="card-note">共 ${totalPoints} 学分 · ${courseCount} 门课程</span>
                </div>
                <div class="card-pad">
                    <div id="statusChart" class="chart-box"></div>
                </div>
            </div>

            <!-- 课程选课率：每门课已选占名额比例横向条，满员用浅绿（教师视角=正面结果） -->
            <div class="card">
                <div class="card-head">
                    <h2 class="card-title">课程选课率</h2>
                    <span class="card-note" id="useRateNote">共 ${courseCount} 门</span>
                </div>
                <div class="card-pad">
                    <div id="courseChart" class="chart-box"></div>
                </div>
            </div>
        </div>

        <c:if test="${isAdmin}">
            <!-- 近 7 日选课趋势 -->
            <div class="card" style="margin-top:22px;">
                <div class="card-head">
                    <h2 class="card-title">近 7 日选课趋势</h2>
                    <span class="card-note">数据来自选课时间记录，每日新增选课记录条数</span>
                </div>
                <div class="card-pad">
                    <c:choose>
                        <c:when test="${empty trend}">
                            <div class="empty"><p>暂无选课时间数据</p></div>
                        </c:when>
                        <c:otherwise>
                            <div class="trend-chart">
                                <c:forEach var="t" items="${trend}">
                                    <div class="trend-col">
                                        <span class="trend-val">${t[1]}</span>
                                        <div class="trend-bar" style="height: ${t[1] * 100 / trendMax}%;"></div>
                                    </div>
                                </c:forEach>
                            </div>
                            <div class="trend-label">
                                <c:forEach var="t" items="${trend}">
                                    <span>${t[0]}</span>
                                </c:forEach>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

            <!-- 按院系统计 -->
            <div class="card" style="margin-top:22px;">
                <div class="card-head">
                    <h2 class="card-title">按院系统计</h2>
                    <span class="card-note">课程按所属专业归并到院系 · 选课记录数按条计（同一学生选多门计多条）· 选课学生数按学生去重计</span>
                </div>
                <div class="table-wrap">
                    <table class="data">
                        <thead>
                        <tr>
                            <th style="width:32%;">院系</th>
                            <th style="width:18%;">课程数</th>
                            <th style="width:26%;">选课记录数（条）</th>
                            <th style="width:24%;">选课学生数（去重）</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="r" items="${orgReport}">
                            <tr>
                                <td><c:out value="${r[0]}"/></td>
                                <td class="num">${r[1]} 门</td>
                                <td class="num">${r[2]} 条</td>
                                <td class="num">${r[3]} 人</td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty orgReport}">
                            <tr><td colspan="4" class="muted center">当前条件下暂无数据</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- 按课程统计 -->
            <div class="card" style="margin-top:22px;">
                <div class="card-head">
                    <h2 class="card-title">按课程统计</h2>
                    <span class="card-note">共 ${reportCourses.size()} 门 · 按选课人数降序</span>
                </div>
                <div class="table-wrap">
                    <table class="data">
                        <thead>
                        <tr>
                            <th style="width:11%;">课程编号</th>
                            <th style="width:20%;">课程名称</th>
                            <th style="width:10%;">授课教师</th>
                            <th style="width:14%;">开课专业</th>
                            <th style="width:7%;">学分</th>
                            <th style="width:13%;">已选 / 名额</th>
                            <th style="width:11%;">选课率</th>
                            <th style="width:14%;">状态</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="c" items="${reportCourses}">
                            <tr>
                                <td class="num"><c:out value="${c.courseId}"/></td>
                                <td><span class="course-name"><c:out value="${c.courseName}"/></span></td>
                                <td><c:out value="${c.teacher}"/></td>
                                <td><c:out value="${empty c.orgName ? '未分配' : c.orgName}"/></td>
                                <td class="num">${c.point}</td>
                                <td class="num">${c.selectedCount} / ${c.limited}</td>
                                <td class="num">${c.selectRateText}%</td>
                                <td>
                                    <c:choose>
                                        <c:when test="${c.full}"><span class="state state-full">已满</span></c:when>
                                        <c:when test="${c.tight}"><span class="state" style="color:var(--warn)">紧张</span></c:when>
                                        <c:otherwise><span class="state state-ok">正常</span></c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty reportCourses}">
                            <tr><td colspan="8" class="muted center">当前筛选条件下暂无课程</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>

            <!-- 教师工作量 -->
            <div class="card" style="margin-top:22px;">
                <div class="card-head">
                    <h2 class="card-title">教师工作量</h2>
                    <span class="card-note">按选课人数排序 · 共 ${workload.size()} 位教师 · 教师账号 ${teacherCount} 个 · 学生账号 ${studentCount} 个</span>
                </div>
                <div class="table-wrap">
                    <table class="data">
                        <thead>
                        <tr>
                            <th style="width:40%;">授课教师</th>
                            <th style="width:30%;">承担课程</th>
                            <th style="width:30%;">选课人数</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="w" items="${workload}">
                            <tr>
                                <td><c:out value="${w[0]}"/></td>
                                <td class="num">${w[1]} 门</td>
                                <td class="num">${w[2]} 人</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                    <c:if test="${empty workload}">
                        <div class="empty">
                            <div class="empty-mark">—</div>
                            <p>暂无教师承担课程</p>
                        </div>
                    </c:if>
                </div>
            </div>

            <!-- 数据导出 -->
            <div class="card" id="exports" style="margin-top:22px;">
                <div class="card-head">
                    <h2 class="card-title">数据导出</h2>
                    <span class="card-note">UTF-8 BOM 编码 CSV，可直接用 Excel 打开且中文不乱码；每次导出都会写入操作日志</span>
                </div>
                <div class="card-pad">
                    <div class="export-grid">
                        <div class="export-card">
                            <h3>全校选课汇总</h3>
                            <p>导出全部学生的全部选课记录：学号、姓名、课程编号、课程名称、授课教师、学分、上课时间、地点。</p>
                            <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/teacher/exportAll">导出 CSV</a>
                        </div>
                        <div class="export-card">
                            <h3>课程清单</h3>
                            <p>导出全部课程的编号、名称、教师、开课专业、学分、时间、地点、名额与选课率，适合教务归档与汇报。</p>
                            <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/teacher/exportData?type=courses">导出 CSV</a>
                        </div>
                        <div class="export-card">
                            <h3>账号清单</h3>
                            <p>导出教师、学生全部账号：账号、姓名、角色、所属组织，可用于核对账号台账与组织归属。</p>
                            <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/teacher/exportData?type=accounts">导出 CSV</a>
                        </div>
                        <div class="export-card">
                            <h3>学分预警名单</h3>
                            <p>导出已修学分低于预警线（当前 ${minCredits} 分）的学生名单，含学号、姓名、所属院系、班级、授课教师、已修学分与已选门数。</p>
                            <a class="btn btn-primary btn-mini" href="${pageContext.request.contextPath}/teacher/exportData?type=warnings">导出 CSV</a>
                        </div>
                    </div>
                </div>
            </div>
        </c:if>

        <c:choose>
            <c:when test="${isAdmin}">
                <p class="dash-foot">说明：顶部四格为全校整体数据，不随筛选变化；两张图表、按院系/课程统计和近 7 日趋势会随「开课院系」筛选联动（包含该院系下属专业）；「选课记录数」按选课条数统计，「选课学生数」按人数去重统计；导出为当前最新全量数据。</p>
            </c:when>
            <c:otherwise>
                <p class="dash-foot">说明：仅统计您所授课程的选课情况，学生选课或退课后自动更新；课程管理请前往「课程管理 → 课程列表」。</p>
            </c:otherwise>
        </c:choose>
    </div>
</div>
</div>

<script src="${pageContext.request.contextPath}/assets/js/echarts.min.js?v=20261209ui28"></script>
<script id="statsData" type="application/json">${statsDataJson}</script>
<script>
(function () {
    // 配色与主题 CSS 变量保持一致：全站统一主题蓝，满员红仅作状态强调
    var C = {
        accent: '#1A5490',
        accentLight: '#2E6CA8',   // 主题蓝浅阶，用于柱体渐变顶色
        accentPale: '#B9CEE2',    // 招生中：主题蓝极浅阶，表示还有名额
        success: '#2F6B4F',       // 满员绿：从教师视角，满员=课程受欢迎，是正面结果
        successLight: '#3E8663',
        successPale: '#5AAE82',   // 满员绿：主流成功绿，柔和不刺眼（对齐 Ant Design / Element Plus 语义色）
        line: '#D8DEE4',
        track: '#F2F5F8',         // 剩余名额轨道：更淡，退到背景
        ink2: '#5B6672',
        ink3: '#8C959F'
    };
    var font = '-apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei", Arial, sans-serif';
    var ctxPath = '${pageContext.request.contextPath}';
    var chart1 = null, chart2 = null;

    function showEmpty(el, text) {
        el.style.height = '120px';
        el.style.display = 'flex';
        el.style.alignItems = 'center';
        el.style.justifyContent = 'center';
        el.style.fontSize = '12.5px';
        el.style.color = C.ink3;
        el.textContent = text;
    }

    var tip = {
        backgroundColor: '#fff',
        borderColor: C.line,
        borderWidth: 1,
        padding: [8, 10],
        textStyle: { color: C.ink2, fontSize: 12 }
    };

    function disposeCharts() {
        if (chart1) { try { chart1.dispose(); } catch (e) { } chart1 = null; }
        if (chart2) { try { chart2.dispose(); } catch (e) { } chart2 = null; }
    }

    // 根据 #statsData 中的 JSON 渲染两张图（首屏与局部刷新后共用）
    function renderCharts() {
        disposeCharts();
        var data = { admin: false, emptyText: '暂无课程', courses: [], credits: [] };
        var dataEl = document.getElementById('statsData');
        if (dataEl) {
            try { data = JSON.parse(dataEl.textContent); } catch (e) { }
        }
        var courses = data.courses || [];
        var credits = data.credits || [];

        // 课程数据：两图共用
        var courseNames = [], rates = [], selected = [], limited = [], fullFlags = [];
        courses.forEach(function (c) {
            courseNames.push(c.name);
            selected.push(c.selected);
            limited.push(c.limited);
            rates.push(c.limited === 0 ? 0 : c.selected * 100 / c.limited);
            fullFlags.push(!!c.full);
        });

        // 左图数据：学分结构（课程固有属性）
        var creditNames = [], creditVals = [];
        credits.forEach(function (r) {
            creditNames.push(r.name);
            creditVals.push(r.value);
        });

        // ---------- 学分结构：竖向柱状图，各学分档课程数 ----------
        var statusEl = document.getElementById('statusChart');
        if (statusEl) {
            if (creditNames.length === 0) {
                showEmpty(statusEl, data.emptyText);
            } else {
                statusEl.style.height = '300px';
                chart1 = echarts.init(statusEl);
                var creditGrad = new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: C.accentLight },
                    { offset: 1, color: C.accent }
                ]);
                chart1.setOption({
                    textStyle: { fontFamily: font },
                    grid: { left: 8, right: 12, top: 28, bottom: 4, containLabel: true },
                    tooltip: Object.assign({
                        trigger: 'axis',
                        axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(26,84,144,.05)' } },
                        formatter: function (ps) {
                            return ps[0].name + '<br/>共 ' + ps[0].value + ' 门课程';
                        }
                    }, tip),
                    xAxis: {
                        type: 'category', data: creditNames,
                        axisLine: { lineStyle: { color: C.line } }, axisTick: { show: false },
                        axisLabel: { color: C.ink2, fontSize: 12, interval: 0 }
                    },
                    yAxis: {
                        type: 'value', minInterval: 1,
                        axisLine: { show: false }, axisTick: { show: false },
                        axisLabel: { color: C.ink3, fontSize: 11, formatter: '{value} 门' },
                        splitLine: { lineStyle: { color: C.track, type: 'dashed' } }
                    },
                    series: [{
                        name: '课程门数', type: 'bar', data: creditVals, barMaxWidth: 46,
                        itemStyle: { color: creditGrad, borderRadius: [3, 3, 0, 0] },
                        label: {
                            show: true, position: 'top', color: C.ink2, fontSize: 11,
                            formatter: '{c} 门'
                        }
                    }]
                });
            }
        }

        // ---------- 课程选课率：横向条，0~100%，满员浅绿（教师视角=正面结果） ----------
        var courseEl = document.getElementById('courseChart');
        if (courseEl) {
            if (courseNames.length === 0) {
                showEmpty(courseEl, data.emptyText);
            } else {
                courseEl.style.height = Math.max(300, courseNames.length * 40 + 70) + 'px';
                chart2 = echarts.init(courseEl);
                // 名额使用率副标题：前端现算，避免后端再加字段
                var totalSeats = limited.reduce(function (a, b) { return a + b; }, 0);
                var totalSel = selected.reduce(function (a, b) { return a + b; }, 0);
                var noteEl = document.getElementById('useRateNote');
                if (noteEl) {
                    noteEl.textContent =
                        '名额使用率 ' + (totalSeats == 0 ? 0 : Math.round(totalSel * 100 / totalSeats)) + '% · 共 ' + courseNames.length + ' 门';
                }
                var blueGrad = new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                    { offset: 0, color: C.accent },
                    { offset: 1, color: C.accentLight }
                ]);
                var rateData = rates.map(function (v, i) {
                    return {
                        value: Math.round(v),
                        itemStyle: {
                            color: fullFlags[i] ? C.successPale : blueGrad,
                            borderRadius: [0, 3, 3, 0]
                        }
                    };
                });
                chart2.setOption({
                    textStyle: { fontFamily: font },
                    grid: { left: 8, right: 52, top: 12, bottom: 8, containLabel: true },
                    tooltip: Object.assign({
                        trigger: 'axis',
                        axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(26,84,144,.05)' } },
                        formatter: function (ps) {
                            var i = ps[0].dataIndex;
                            return courseNames[i] + '<br/>已选 ' + selected[i] + ' / 名额 ' + limited[i]
                                + '（' + Math.round(rates[i]) + '%）';
                        }
                    }, tip),
                    xAxis: {
                        type: 'value', min: 0, max: 100, interval: 25,
                        axisLine: { show: false }, axisTick: { show: false },
                        axisLabel: { color: C.ink3, fontSize: 11, formatter: '{value}%' },
                        splitLine: { lineStyle: { color: C.track, type: 'dashed' } }
                    },
                    yAxis: {
                        type: 'category', data: courseNames, inverse: true,
                        axisLine: { show: false }, axisTick: { show: false },
                        axisLabel: { color: C.ink2, fontSize: 11.5, width: 112, overflow: 'truncate' }
                    },
                    series: [{
                        name: '选课率', type: 'bar', barWidth: 16, data: rateData,
                        label: {
                            show: true, position: 'right', color: C.ink2, fontSize: 11,
                            formatter: function (p) { return p.value + '%'; }
                        }
                    }]
                });
            }
        }
    }

    // 首屏渲染：等 ECharts 脚本和容器尺寸就绪后再画，避免首次进入空白、刷新后才出现。
    var bootTries = 0;
    function bootCharts() {
        var box = document.getElementById('statusChart');
        if (!window.echarts) {
            if (bootTries++ < 40) { setTimeout(bootCharts, 50); return; }
            showEmpty(document.getElementById('statusChart'), '图表组件加载失败，请刷新页面');
            showEmpty(document.getElementById('courseChart'), '图表组件加载失败，请刷新页面');
            return;
        }
        if (!box || box.clientWidth === 0) {
            if (bootTries++ < 40) { setTimeout(bootCharts, 50); return; }
        }
        renderCharts();
        var raf = window.requestAnimationFrame || function (fn) { setTimeout(fn, 0); };
        raf(function () {
            if (chart1 && !chart1.isDisposed()) { chart1.resize(); }
            if (chart2 && !chart2.isDisposed()) { chart2.resize(); }
        });
    }
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', bootCharts);
    } else {
        bootCharts();
    }

    window.addEventListener('resize', function () {
        if (chart1 && !chart1.isDisposed()) { chart1.resize(); }
        if (chart2 && !chart2.isDisposed()) { chart2.resize(); }
    });

    // ---------- 筛选：局部刷新内容区，不整页跳转、不重排滚动位置，切换时不再闪屏 ----------
    function loadStats(url) {
        var root = document.documentElement;
        root.classList.add('report-loading');
        fetch(url, {
            credentials: 'same-origin',
            cache: 'no-store',
            headers: { 'X-Requested-With': 'XMLHttpRequest' }
        }).then(function (res) {
            if (!res.ok) { throw new Error('HTTP ' + res.status); }
            return res.text();
        }).then(function (html) {
            var doc = new DOMParser().parseFromString(html, 'text/html');
            var nextBox = doc.querySelector('.container');
            var nextData = doc.getElementById('statsData');
            if (!nextBox || !nextData) { throw new Error('fragment missing'); }
            var y = window.pageYOffset || root.scrollTop || 0;
            disposeCharts();
            var curBox = document.querySelector('.container');
            var curData = document.getElementById('statsData');
            if (curBox) { curBox.replaceWith(document.importNode(nextBox, true)); }
            if (curData) { curData.textContent = nextData.textContent; }
            if (window.history && history.replaceState) { history.replaceState(null, '', url); }
            renderCharts();
            bindFilter();
            window.scrollTo(0, y);
            root.classList.remove('report-loading');
        }).catch(function () {
            root.classList.remove('report-loading');
            window.location.href = url; // 局部刷新失败时退回整页跳转
        });
    }

    function bindFilter() {
        var form = document.getElementById('statsForm');
        if (!form) { return; }
        var orgSel = document.getElementById('statsOrg');
        if (orgSel) {
            orgSel.addEventListener('change', function () {
                var org = orgSel.value;
                loadStats(ctxPath + '/teacher/stats' + (org ? '?org=' + encodeURIComponent(org) : ''));
            });
        }
        var resetBtn = document.getElementById('statsReset');
        if (resetBtn) {
            resetBtn.addEventListener('click', function (e) {
                e.preventDefault();
                loadStats(ctxPath + '/teacher/stats');
            });
        }
    }

    bindFilter();
})();
</script>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
