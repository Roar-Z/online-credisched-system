<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    request.setAttribute("active", "org");
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>组织架构 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui433" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="admin-shell">
<%@ include file="_sidebar.jsp" %>
<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">系统管理 <span>/</span> <b>组织架构</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>
    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">组织架构</h1>
                <p class="page-desc">以架构图展示院系 / 专业 / 班级的上下级关系；可在节点上直接新增下级、编辑或删除，账号管理与课程管理均支持按组织筛选</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">组织数量</span>
                <span class="meta-value"><b class="num">${orgTotal}</b> 个</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}"><c:out value="${flash}"/></div>
        </c:if>

        <div class="card">
            <div class="card-head">
                <h2 class="card-title">组织架构图</h2>
                <div class="org-head-actions">
                    <button type="button" class="btn btn-ghost btn-mini" id="openOrgAddCollege">＋ 新增学院</button>
                    <button type="button" class="btn btn-primary btn-mini" id="openOrgAdd">＋ 新增组织</button>
                </div>
            </div>

            <div class="org-toolbar">
                <div class="org-tabs" id="orgTabs" role="tablist" aria-label="按类型筛选">
                    <button type="button" class="org-tab is-active" data-filter="all">全部 <b>${orgTotal}</b></button>
                    <button type="button" class="org-tab" data-filter="1">院系 <b>${orgCnt1}</b></button>
                    <button type="button" class="org-tab" data-filter="2">专业 <b>${orgCnt2}</b></button>
                    <button type="button" class="org-tab" data-filter="3">班级 <b>${orgCnt3}</b></button>
                </div>
                <div class="toolbar-search org-search">
                    <svg class="search-prefix" viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg>
                    <input type="search" id="orgSearch" class="form-control" placeholder="搜索组织名称" autocomplete="off">
                </div>
            </div>
            <p class="org-hint"><span class="org-hint-ico" aria-hidden="true">i</span>鼠标悬停任意卡片即可查看该组织的账号名单与课程清单；名单过长时仅显示前 8 项，其余以「另有 N 项未显示」收起</p>
            <div class="org-chart-wrap" id="orgChartWrap">
                <div class="org-chart-empty" id="orgEmpty" hidden>暂无组织，点击右上角“＋ 新增学院”开始搭建组织架构</div>
                <div class="org-chart-viewport" id="orgChartViewport">
                    <div class="org-chart-inner" id="orgChartInner"></div>
                </div>
            </div>
            <p class="org-chart-note">连线表示上下级关系：各院系自上而下排列，每个院系的下级在其右侧逐级展开。课程归属专业（专业归属院系）：专业卡片显示直接归属本专业的课程，院系卡片显示下属全部专业的课程汇总，班级只统计账号；账号与课程数均为「本级 + 全部下级」合计，括号内为本级直接挂接数量。</p>
        </div>

        <p class="dash-foot">说明：院系下设专业，班级不直接关联课程；课程归属到专业后，按院系筛选会同时包含该院系下属专业。仍有下级组织、关联账号或课程的节点不能删除。</p>
    </div>
</div>
</div>

<script type="application/json" id="orgData">${orgJson}</script>

<!-- 新增 / 编辑组织：右侧抽屉表单 -->
<div id="orgDrawerMask" class="drawer-mask" hidden>
    <aside class="org-drawer" role="dialog" aria-modal="true" aria-labelledby="orgDrawerTitle">
        <form id="orgForm" method="post" action="${pageContext.request.contextPath}/teacher/org" autocomplete="off" novalidate>
            <input type="hidden" name="action" id="orgFormAction" value="add">
            <input type="hidden" name="id" id="orgFormId" value="">
            <div class="drawer-head">
                <div>
                    <h3 id="orgDrawerTitle">新增组织</h3>
                    <p class="drawer-sub" id="orgDrawerSub">填写名称即可完成创建，保存后立即显示在架构图中</p>
                </div>
                <button type="button" class="drawer-close" id="orgDrawerClose" aria-label="关闭">×</button>
            </div>
            <div class="drawer-body">
                <div class="form-field">
                    <label class="form-label">组织类型<span class="req">*</span></label>
                    <div class="type-picker" role="radiogroup" aria-label="组织类型">
                        <label class="type-option">
                            <input type="radio" name="type" value="1" checked>
                            <span class="type-option-box"><b>院系</b><small>顶级组织，无上级</small></span>
                        </label>
                        <label class="type-option">
                            <input type="radio" name="type" value="2">
                            <span class="type-option-box"><b>专业</b><small>一般挂在院系下</small></span>
                        </label>
                        <label class="type-option">
                            <input type="radio" name="type" value="3">
                            <span class="type-option-box"><b>班级</b><small>一般挂在专业下</small></span>
                        </label>
                    </div>
                </div>

                <div class="form-field">
                    <label class="form-label" for="orgName">组织名称<span class="req">*</span></label>
                    <input type="text" id="orgName" name="name" class="form-control" maxlength="40"
                           placeholder="例如：网络工程、软件 2303 班">
                    <div class="field-error" id="orgNameErr"></div>
                </div>

                <div class="form-field" id="orgParentField">
                    <div class="form-label-row">
                        <label class="form-label" for="orgParent">上级组织</label>
                        <button type="button" class="link-btn" id="quickCreateBtn">＋ 新建院系</button>
                    </div>
                    <select id="orgParent" name="parentId" class="form-control">
                        <option value="">无（不设上级）</option>
                        <c:forEach var="o" items="${orgs}">
                            <option value="${o.id}" data-id="${o.id}" data-type="${o.type}"
                                    data-parent="${empty o.parentId ? '' : o.parentId}"
                                    data-name="${fn:escapeXml(o.name)}"><c:forEach begin="1" end="${o.depth}">&nbsp;&nbsp;</c:forEach><c:if test="${o.depth > 0}">└ </c:if><c:out value="${o.name}"/>（${o.typeName}）</option>
                        </c:forEach>
                    </select>
                    <div class="quick-org" id="quickParentBox" hidden>
                        <input type="text" id="quickParentName" class="form-control" maxlength="40" placeholder="新院系名称，如 信息工程学院" autocomplete="off">
                        <button type="button" class="btn btn-primary btn-mini" id="quickParentSave">创建并选中</button>
                        <button type="button" class="btn btn-ghost btn-mini" id="quickParentCancel">取消</button>
                    </div>
                    <p class="drawer-hint">可自由选择上级组织；列表中找不到合适的院系时，点“＋ 新建院系”直接创建并选中。</p>
                </div>
            </div>
            <div class="drawer-foot">
                <button type="button" class="btn btn-ghost" id="orgDrawerCancel">取消</button>
                <button type="submit" class="btn btn-primary" id="orgSubmitBtn">保存</button>
            </div>
        </form>
    </aside>
</div>

<!-- 删除确认弹窗 -->
<div id="orgDelMask" class="confirm-mask" hidden>
    <form class="confirm-box" method="post" action="${pageContext.request.contextPath}/teacher/org">
        <input type="hidden" name="action" value="delete">
        <input type="hidden" name="id" id="orgDelId">
        <h3 class="confirm-title">删除组织</h3>
        <p class="confirm-text" id="orgDelText"></p>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="orgDelCancel">取消</button>
            <button type="submit" class="btn btn-danger">确认删除</button>
        </div>
    </form>
</div>

<script>
(function () {
    var ctx = '${pageContext.request.contextPath}';
    var raw = [];
    try { raw = JSON.parse(document.getElementById('orgData').textContent || '[]'); } catch (err) { raw = []; }

    var inner = document.getElementById('orgChartInner');
    var viewport = document.getElementById('orgChartViewport');
    var wrap = document.getElementById('orgChartWrap');
    var emptyEl = document.getElementById('orgEmpty');
    var CARD_W = 244, CARD_H = 108, GAP_X = 46, GAP_Y = 18, BLOCK_GAP = 40, PAD = 28;

    // ---------- 构建树并计算布局（院系自上而下排列，下级向右逐级展开） ----------
    var byId = {};
    raw.forEach(function (n) { n.children = []; byId[n.id] = n; });
    var roots = [];
    raw.forEach(function (n) {
        if (n.parent !== null && byId[n.parent]) { byId[n.parent].children.push(n); }
        else { roots.push(n); }
    });

    // 每个子树记录宽高：下级在右侧自上而下排开
    function measure(n) {
        if (!n.children.length) { n._w = CARD_W; n._h = CARD_H; n._ch = 0; return; }
        var total = 0, childW = 0;
        n.children.forEach(function (c, i) {
            measure(c);
            total += c._h + (i ? GAP_Y : 0);
            if (c._w > childW) { childW = c._w; }
        });
        n._ch = total;
        n._h = Math.max(CARD_H, total);
        n._w = CARD_W + GAP_X + childW;
    }

    var cards = [];
    var blockW = 0;
    var blockH = 0;
    if (raw.length) {
        roots.forEach(function (r, i) {
            measure(r);
            if (r._w > blockW) { blockW = r._w; }
            blockH += r._h + (i ? BLOCK_GAP : 0);
        });
    } else {
        emptyEl.hidden = false;
    }

    function place(n, left, top) {
        n._x = left;
        n._y = top + (n._h - CARD_H) / 2;
        if (n.children.length) {
            var cur = top + (n._h - n._ch) / 2;
            var cx = left + CARD_W + GAP_X;
            n.children.forEach(function (c) {
                place(c, cx, cur);
                cur += c._h + GAP_Y;
            });
        }
    }
    // 各顶层组织（院系）自上而下依次排列，每个院系的下级在其右侧逐级展开
    var topCursor = 0;
    roots.forEach(function (r, i) {
        if (i) { topCursor += BLOCK_GAP; }
        place(r, (blockW - r._w) / 2, topCursor);
        topCursor += r._h;
    });

    function makeCard(n) {
        var card = document.createElement('div');
        card.className = 'oc-card';
        card.setAttribute('data-id', n.id);
        card.setAttribute('data-parent', n.parent === null ? '' : n.parent);
        card.setAttribute('data-type', n.type);
        card.setAttribute('data-name', n.name);
        card.style.left = (PAD + n._x) + 'px';
        card.style.top = (PAD + n._y) + 'px';
        card.style.width = CARD_W + 'px';
        card.style.height = CARD_H + 'px';

        var top = document.createElement('div');
        top.className = 'oc-top';
        var name = document.createElement('span');
        name.className = 'oc-name';
        name.textContent = n.name;
        var type = document.createElement('span');
        type.className = 'oc-type';
        type.textContent = n.typeName;
        top.appendChild(name);
        top.appendChild(type);

        var meta = document.createElement('div');
        meta.className = 'oc-meta';
        var hasKids = n.children && n.children.length > 0;
        function appendPair(label, total, own) {
            meta.appendChild(document.createTextNode(label + ' '));
            var b = document.createElement('b');
            b.textContent = total;
            meta.appendChild(b);
            if (hasKids && own > 0 && own !== total) {
                var s = document.createElement('span');
                s.className = 'oc-own';
                s.textContent = '（本级 ' + own + '）';
                meta.appendChild(s);
            }
        }
        appendPair('账号', n.users, n.ownUsers);
        // 课程归属专业、专业归属院系：院系卡片显示下属专业汇总，专业卡片显示直属课程，班级不挂课程
        if (n.type === '1' || n.type === '2') {
            meta.appendChild(document.createTextNode(' · '));
            appendPair('课程', n.courses, n.ownCourses);
        }

        var ops = document.createElement('div');
        ops.className = 'oc-ops';
        [['add-child', '＋ 下级'], ['edit', '编辑'], ['del', '删除']].forEach(function (a) {
            var b = document.createElement('button');
            b.type = 'button';
            b.setAttribute('data-act', a[0]);
            b.textContent = a[1];
            // 置空自身的 title，避免鼠标停在操作按钮上时弹出整张卡片的详情
            b.title = '';
            if (a[0] === 'del') { b.className = 'is-danger'; }
            ops.appendChild(b);
        });
        card.title = buildNativeTip(n);
        card.appendChild(top);
        card.appendChild(meta);
        card.appendChild(ops);
        return card;
    }

    var NAT_W = 0, NAT_H = 0;
    function renderChart() {
        if (!raw.length) { return; }
        var totalW = NAT_W = blockW + PAD * 2;
        var totalH = NAT_H = blockH + PAD * 2;
        inner.style.width = totalW + 'px';
        inner.style.height = totalH + 'px';

        var svgNS = 'http://www.w3.org/2000/svg';
        var svg = document.createElementNS(svgNS, 'svg');
        svg.setAttribute('class', 'org-lines');
        svg.setAttribute('width', totalW);
        svg.setAttribute('height', totalH);
        svg.setAttribute('viewBox', '0 0 ' + totalW + ' ' + totalH);
        svg.setAttribute('aria-hidden', 'true');

        function drawLinks(n) {
            if (!n.children.length) { return; }
            var px = PAD + n._x + CARD_W;
            var py = PAD + n._y + CARD_H / 2;
            var midX = px + GAP_X / 2;
            var firstY = PAD + n.children[0]._y + CARD_H / 2;
            var lastY = PAD + n.children[n.children.length - 1]._y + CARD_H / 2;
            var d = 'M' + px + ' ' + py + ' H' + midX + ' M' + midX + ' ' + firstY + ' V' + lastY;
            n.children.forEach(function (c) {
                d += ' M' + midX + ' ' + (PAD + c._y + CARD_H / 2) + ' H' + (PAD + c._x);
            });
            var p = document.createElementNS(svgNS, 'path');
            p.setAttribute('d', d);
            svg.appendChild(p);
            n.children.forEach(drawLinks);
        }
        roots.forEach(drawLinks);
        inner.appendChild(svg);

        raw.forEach(function (n) {
            var card = makeCard(n);
            cards.push(card);
            inner.appendChild(card);
        });
    }
    // 画布宽度超出容器时等比缩放适应页面宽度（最小 0.72，再窄则横向滚动）
    function fitChart() {
        if (!raw.length || !NAT_W) { return; }
        var avail = wrap.clientWidth;
        if (avail <= 0) { avail = NAT_W; }
        var s = NAT_W > avail ? Math.max(0.72, avail / NAT_W) : 1;
        var dw = Math.round(NAT_W * s);
        var dh = Math.round(NAT_H * s);
        viewport.style.width = dw + 'px';
        viewport.style.height = dh + 'px';
        viewport.style.margin = dw < avail ? '0 auto' : '0';
        inner.style.transform = s === 1 ? '' : 'scale(' + s + ')';
    }
    renderChart();
    fitChart();
    var resizeTimer = null;
    window.addEventListener('resize', function () {
        window.clearTimeout(resizeTimer);
        resizeTimer = window.setTimeout(fitChart, 120);
    });

    // ---------- 卡片悬浮详情：使用原生 title 提示（账号 / 课程明细） ----------
    function appendTipList(lines, items, emptyText) {
        if (!items || !items.length) {
            lines.push('  ' + (emptyText || '暂无'));
            return;
        }
        var max = 8;
        for (var i = 0; i < items.length && i < max; i++) {
            lines.push('· ' + items[i]);
        }
        if (items.length > max) {
            lines.push('… 另有 ' + (items.length - max) + ' 项未显示');
        }
    }
    function buildNativeTip(n) {
        var lines = [n.name + '（' + n.typeName + '）'];
        var hasKids = n.children && n.children.length > 0;
        var acc = '账号：共 ' + n.users + ' 个';
        if (hasKids) {
            acc += '（本级 ' + n.ownUsers + ' 个、下级 ' + Math.max(0, n.users - n.ownUsers) + ' 个）';
        } else if (n.ownUsers !== n.users) {
            acc += '（本级 ' + n.ownUsers + ' 个）';
        }
        lines.push(acc);
        appendTipList(lines, n.userNames, '本级及下级暂无账号');
        if (n.type === '1' || n.type === '2') {
            lines.push('课程：共 ' + n.courses + ' 门' + (n.type === '1' ? '（含下属各专业）' : '（归属本专业）'));
            appendTipList(lines, n.courseNames, n.type === '1' ? '下属专业暂无挂接课程' : '暂无挂接课程');
        }
        if (hasKids) {
            var cnt = {};
            (function countDesc(list) {
                list.forEach(function (c) {
                    cnt[c.type] = (cnt[c.type] || 0) + 1;
                    countDesc(c.children || []);
                });
            })(n.children);
            var parts = [];
            if (cnt['1']) { parts.push(cnt['1'] + ' 个院系'); }
            if (cnt['2']) { parts.push(cnt['2'] + ' 个专业'); }
            if (cnt['3']) { parts.push(cnt['3'] + ' 个班级'); }
            lines.push('下级：' + parts.join('、'));
        }
        return lines.join('\n');
    }

    // ---------- 抽屉表单（新增 / 编辑） ----------
    var drawerMask = document.getElementById('orgDrawerMask');
    var form = document.getElementById('orgForm');
    var formAction = document.getElementById('orgFormAction');
    var formId = document.getElementById('orgFormId');
    var nameInput = document.getElementById('orgName');
    var nameErr = document.getElementById('orgNameErr');
    var parentField = document.getElementById('orgParentField');
    var parentSel = document.getElementById('orgParent');
    var titleEl = document.getElementById('orgDrawerTitle');
    var subEl = document.getElementById('orgDrawerSub');
    var submitBtn = document.getElementById('orgSubmitBtn');
    var typeRadios = document.querySelectorAll('input[name="type"]');
    var quickBtn = document.getElementById('quickCreateBtn');
    var quickBox = document.getElementById('quickParentBox');
    var quickInput = document.getElementById('quickParentName');
    var drawMode = 'add';
    var editingId = '';

    function typeLabel(t) {
        return t === '1' ? '院系' : (t === '2' ? '专业' : '班级');
    }
    function getType() {
        for (var i = 0; i < typeRadios.length; i++) {
            if (typeRadios[i].checked) { return typeRadios[i].value; }
        }
        return '1';
    }
    function setType(t) {
        for (var i = 0; i < typeRadios.length; i++) {
            typeRadios[i].checked = (typeRadios[i].value === t);
        }
    }
    function descendantsOf(id) {
        var out = {};
        var stack = [String(id)];
        while (stack.length) {
            var cur = stack.pop();
            raw.forEach(function (n) {
                if (n.parent !== null && String(n.parent) === cur && !out[String(n.id)]) {
                    out[String(n.id)] = true;
                    stack.push(String(n.id));
                }
            });
        }
        return out;
    }

    // 院系无上级，直接隐藏上级字段；专业/班级可自由选择，编辑时排除自己与下级
    function syncParent() {
        var t = getType();
        if (t === '1') {
            parentField.hidden = true;
            parentSel.value = '';
            parentSel.disabled = true;
            quickBox.hidden = true;
            return;
        }
        parentField.hidden = false;
        parentSel.disabled = false;
        var banned = (drawMode === 'edit' && editingId) ? descendantsOf(editingId) : {};
        Array.prototype.forEach.call(parentSel.options, function (opt) {
            var id = opt.getAttribute('data-id');
            var dis = false;
            if (id && drawMode === 'edit' && editingId) {
                if (String(editingId) === id || banned[id]) { dis = true; }
            }
            opt.disabled = dis;
        });
        var cur = parentSel.options[parentSel.selectedIndex];
        if (cur && cur.disabled) { parentSel.value = ''; }
    }

    function openDrawer(o) {
        drawMode = o.mode;
        editingId = o.id ? String(o.id) : '';
        formAction.value = o.mode === 'edit' ? 'update' : 'add';
        formId.value = editingId;
        nameInput.value = o.name || '';
        nameInput.classList.remove('input-error');
        nameErr.textContent = '';
        submitBtn.disabled = false;
        submitBtn.textContent = '保存';
        quickBox.hidden = true;
        quickInput.value = '';
        setType(o.type || '1');
        parentSel.value = '';
        syncParent();
        if (o.parentId) { parentSel.value = String(o.parentId); }
        titleEl.textContent = o.title || (o.mode === 'edit' ? '编辑组织' : '新增组织');
        if (o.sub) {
            subEl.textContent = o.sub;
        } else {
            subEl.textContent = o.mode === 'edit'
                ? '修改后点击保存，组织架构图会同步更新'
                : '填写名称即可完成创建，保存后立即显示在架构图中';
        }
        drawerMask.hidden = false;
        document.body.classList.add('drawer-open');
        window.setTimeout(function () { nameInput.focus(); }, 40);
    }

    function closeDrawer() {
        drawerMask.hidden = true;
        document.body.classList.remove('drawer-open');
    }

    document.getElementById('openOrgAddCollege').addEventListener('click', function () {
        openDrawer({ mode: 'add', type: '1', title: '新增院系' });
    });
    document.getElementById('openOrgAdd').addEventListener('click', function () {
        openDrawer({ mode: 'add', type: '2', title: '新增专业' });
    });
    Array.prototype.forEach.call(typeRadios, function (r) {
        r.addEventListener('change', function () {
            if (drawMode === 'add') { titleEl.textContent = '新增' + typeLabel(getType()); }
            syncParent();
        });
    });

    // 节点操作（事件委托）
    inner.addEventListener('click', function (e) {
        var btn = e.target.closest ? e.target.closest('button[data-act]') : null;
        if (!btn || !inner.contains(btn)) { return; }
        var card = btn.closest('.oc-card');
        var id = card.getAttribute('data-id');
        var name = card.getAttribute('data-name');
        var type = card.getAttribute('data-type');
        var parentId = card.getAttribute('data-parent') || '';
        var act = btn.getAttribute('data-act');
        if (act === 'add-child') {
            var childType = type === '1' ? '2' : '3';
            openDrawer({
                mode: 'add', type: childType, parentId: id,
                title: '新增' + typeLabel(childType),
                sub: '上级组织：' + name + '，保存后自动挂在它的下一级'
            });
        } else if (act === 'edit') {
            openDrawer({ mode: 'edit', id: id, name: name, type: type, parentId: parentId, title: '编辑组织' });
        } else if (act === 'del') {
            document.getElementById('orgDelId').value = id;
            document.getElementById('orgDelText').textContent =
                '确认删除组织「' + name + '」？存在下级组织、关联账号或课程时无法删除。';
            document.getElementById('orgDelMask').hidden = false;
        }
    });

    // 名称校验与提交防连点
    nameInput.addEventListener('input', function () {
        nameInput.classList.remove('input-error');
        nameErr.textContent = '';
    });
    form.addEventListener('submit', function (e) {
        var v = nameInput.value.replace(/^\s+|\s+$/g, '');
        if (!v) {
            e.preventDefault();
            nameInput.classList.add('input-error');
            nameErr.textContent = '请输入组织名称';
            nameInput.focus();
            return;
        }
        nameInput.value = v;
        submitBtn.disabled = true;
        submitBtn.textContent = '保存中…';
    });

    // 弹窗内快捷新建院系
    quickBtn.addEventListener('click', function () {
        quickBox.hidden = false;
        quickInput.value = '';
        quickInput.focus();
    });
    document.getElementById('quickParentCancel').addEventListener('click', function () {
        quickBox.hidden = true;
    });
    document.getElementById('quickParentSave').addEventListener('click', function () {
        var qName = quickInput.value.replace(/^\s+|\s+$/g, '');
        if (!qName) { quickInput.focus(); return; }
        var saveBtn = this;
        saveBtn.disabled = true;
        fetch(ctx + '/teacher/org', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                'X-Requested-With': 'XMLHttpRequest'
            },
            credentials: 'same-origin',
            body: 'ajax=1&action=add&type=1&name=' + encodeURIComponent(qName)
        }).then(function (r) { return r.json(); }).then(function (d) {
            saveBtn.disabled = false;
            if (!d || d.code !== 200) {
                var msg = (d && d.msg) || '创建失败，请稍后重试';
                alert(msg);
                if (d && d.code === 401) {
                    setTimeout(function () { window.location.href = ctx + '/login.jsp'; }, 1200);
                }
                return;
            }
            var org = d.data || {};
            var opt = document.createElement('option');
            opt.value = String(org.id);
            opt.setAttribute('data-id', String(org.id));
            opt.setAttribute('data-type', org.type);
            opt.setAttribute('data-parent', '');
            opt.setAttribute('data-name', org.name);
            opt.textContent = org.name + '（' + org.typeName + '）';
            parentSel.appendChild(opt);
            parentSel.value = String(org.id);
            quickBox.hidden = true;
        }).catch(function () {
            saveBtn.disabled = false;
            alert('网络异常，请稍后重试');
        });
    });
    quickInput.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' || e.keyCode === 13) {
            e.preventDefault();
            document.getElementById('quickParentSave').click();
        }
    });

    document.getElementById('orgDrawerClose').addEventListener('click', closeDrawer);
    document.getElementById('orgDrawerCancel').addEventListener('click', closeDrawer);
    drawerMask.addEventListener('click', function (e) { if (e.target === drawerMask) { closeDrawer(); } });

    var delMask = document.getElementById('orgDelMask');
    document.getElementById('orgDelCancel').addEventListener('click', function () { delMask.hidden = true; });
    delMask.addEventListener('click', function (e) { if (e.target === delMask) { delMask.hidden = true; } });

    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape' || e.keyCode === 27) {
            if (!drawerMask.hidden) { closeDrawer(); }
            else if (!delMask.hidden) { delMask.hidden = true; }
        }
    });

    // 类型页签 + 名称搜索：仅淡化无关节点并高亮命中项，不改变架构布局
    var filterType = 'all';
    var keyword = '';
    var tabs = Array.prototype.slice.call(document.querySelectorAll('.org-tab'));
    var searchInput = document.getElementById('orgSearch');
    function applyFilter() {
        var kw = keyword.toLowerCase();
        var hasKw = kw.length > 0;
        var hasType = filterType !== 'all';
        cards.forEach(function (c) {
            var mType = !hasType || c.getAttribute('data-type') === filterType;
            var mKw = !hasKw || c.getAttribute('data-name').toLowerCase().indexOf(kw) !== -1;
            var hit = mType && mKw;
            c.classList.toggle('is-dim', (hasKw || hasType) && !hit);
            c.classList.toggle('is-hit', hit && (hasKw || hasType));
        });
    }
    tabs.forEach(function (tab) {
        tab.addEventListener('click', function () {
            tabs.forEach(function (t) { t.classList.remove('is-active'); });
            tab.classList.add('is-active');
            filterType = tab.getAttribute('data-filter');
            applyFilter();
        });
    });
    searchInput.addEventListener('input', function () {
        keyword = searchInput.value.replace(/^\s+|\s+$/g, '');
        applyFilter();
    });
})();
</script>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
