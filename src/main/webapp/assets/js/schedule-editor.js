/*
 * 课程上课安排编辑器（添加课程 / 编辑课程共用）
 * 结构由 JSP 渲染初始行；本脚本负责：添加/删除次数、序号重排、前端规则校验、
 * 教师排课与教室占用冲突即时校验（调用 /teacher/add?action=checkConflict）。
 * 规则与后端 ScheduleUtil 保持一致：每周 1~10 次、每天最多 2 次、08:00~21:30、
 * 单次 30 分钟~5 小时、同一天时间不能重叠、地点必填。
 */
(function () {
    var box = document.getElementById('schedEditor');
    if (!box) { return; }
    var form = box.closest('form');
    var rowsBox = box.querySelector('.sched-rows');
    var addBtn = box.querySelector('[data-sched-add]');
    var maxTip = box.querySelector('.sched-max');
    var tip = document.getElementById('scheduleTip');
    var teacher = document.getElementById('teacher');
    var ctx = box.getAttribute('data-ctx') || '';
    var excludeId = box.getAttribute('data-exclude') || '';
    var initTip = tip ? tip.textContent : '';
    var MAX = 10;
    var DAY_NAMES = ['', '星期一', '星期二', '星期三', '星期四', '星期五'];
    var timer = null;
    var conflictFound = false;

    function setTip(text, state) {
        if (!tip) { return; }
        tip.textContent = text;
        tip.className = 'form-tip' + (state ? ' ' + state : '');
    }

    function toMinutes(t) {
        var m = /^(\d{2}):(\d{2})$/.exec(t || '');
        return m ? parseInt(m[1], 10) * 60 + parseInt(m[2], 10) : -1;
    }

    function rows() {
        return Array.prototype.slice.call(rowsBox.querySelectorAll('.sched-row'));
    }

    function buildRow(day, start, end, place) {
        var row = document.createElement('div');
        row.className = 'sched-row';
        var html = '<span class="sched-seq"></span>' +
            '<select name="day" class="form-control sched-day" aria-label="星期">';
        for (var d = 1; d <= 5; d++) {
            html += '<option value="' + d + '">' + DAY_NAMES[d] + '</option>';
        }
        html += '</select>' +
            '<input type="time" name="start" class="form-control sched-time" step="60" aria-label="开始时间" required>' +
            '<input type="time" name="end" class="form-control sched-time" step="60" aria-label="结束时间" required>' +
            '<input type="text" name="place" class="form-control sched-place" list="roomOptions" maxlength="50" placeholder="如 教三-401" aria-label="上课地点" required>' +
            '<button type="button" class="sched-del" title="删除这次课" aria-label="删除这次课">×</button>';
        row.innerHTML = html;
        row.querySelector('select').value = String(day || 1);
        row.querySelector('input[name="start"]').value = start || '08:05';
        row.querySelector('input[name="end"]').value = end || '09:50';
        row.querySelector('input[name="place"]').value = place || '';
        return row;
    }

    function refresh() {
        var list = rows();
        for (var i = 0; i < list.length; i++) {
            var seq = list[i].querySelector('.sched-seq');
            if (seq) { seq.textContent = '第 ' + (i + 1) + ' 次'; }
            var del = list[i].querySelector('.sched-del');
            if (del) { del.hidden = list.length <= 1; }
        }
        if (addBtn) { addBtn.disabled = list.length >= MAX; }
        if (maxTip) {
            maxTip.textContent = list.length >= MAX
                ? '已达每周上限 10 次'
                : '每周最多 10 次（周一至周五，每天最多 2 次）';
            maxTip.className = 'sched-max' + (list.length >= MAX ? ' is-max' : '');
        }
    }

    function collect() {
        return rows().map(function (row) {
            return {
                day: parseInt(row.querySelector('select').value, 10) || 0,
                start: row.querySelector('input[name="start"]').value || '',
                end: row.querySelector('input[name="end"]').value || '',
                place: row.querySelector('input[name="place"]').value.trim()
            };
        });
    }

    /** 与后端一致的本地校验，返回错误提示或 null */
    function localError(list) {
        if (!list.length) { return '请至少填写 1 次上课安排'; }
        if (list.length > MAX) { return '每周最多安排 10 次课（周一至周五每天最多 2 次）'; }
        var dayCount = {};
        for (var i = 0; i < list.length; i++) {
            var r = list[i];
            var p = '第 ' + (i + 1) + ' 次上课安排：';
            if (r.day < 1 || r.day > 5) { return p + '请选择星期（周一至周五）'; }
            var s = toMinutes(r.start);
            var e = toMinutes(r.end);
            if (s < 0) { return p + '请填写开始时间'; }
            if (e < 0) { return p + '请填写结束时间'; }
            if (s < 480 || e > 1290) { return p + '上课时间需安排在 08:00~21:30 之间'; }
            if (e <= s) { return p + '结束时间必须晚于开始时间'; }
            if (e - s < 30) { return p + '单次课时不能少于 30 分钟'; }
            if (e - s > 300) { return p + '单次课时不能超过 5 小时'; }
            if (!r.place) { return p + '请填写上课地点（如 教三-401）'; }
            dayCount[r.day] = (dayCount[r.day] || 0) + 1;
            if (dayCount[r.day] > 2) {
                return '同一天最多安排 2 次课，请调整 ' + DAY_NAMES[r.day] + ' 的安排';
            }
            for (var j = 0; j < i; j++) {
                var pre = list[j];
                if (pre.day !== r.day) { continue; }
                var ps = toMinutes(pre.start), pe = toMinutes(pre.end);
                if (s < pe && ps < e) {
                    return '第 ' + (j + 1) + ' 次与第 ' + (i + 1) + ' 次上课时间有重叠（' + DAY_NAMES[r.day] + '），请错开安排';
                }
            }
        }
        return null;
    }

    function checkSchedule() {
        var list = collect();
        var err = localError(list);
        if (err) {
            conflictFound = false;
            setTip(err, 'bad');
            return;
        }
        var name = teacher ? teacher.value.trim() : '';
        if (!name) {
            conflictFound = false;
            setTip(initTip, '');
            return;
        }
        setTip('正在检查教师排课与教室占用…', '');
        var params = new URLSearchParams();
        params.append('action', 'checkConflict');
        params.append('teacher', name);
        list.forEach(function (r) {
            params.append('day', r.day);
            params.append('start', r.start);
            params.append('end', r.end);
            params.append('place', r.place);
        });
        if (excludeId) { params.append('excludeId', excludeId); }
        fetch(ctx + '/teacher/add?' + params.toString(), {
            headers: {'X-Requested-With': 'XMLHttpRequest'},
            cache: 'no-store'
        }).then(function (resp) {
            return resp.json();
        }).then(function (data) {
            if (data && data.code === 401) {
                conflictFound = false;
                setTip(data.msg || '登录已失效，请重新登录', 'bad');
                return;
            }
            if (!data || data.code !== 200) {
                conflictFound = false;
                setTip((data && data.msg) || initTip, 'bad');
                return;
            }
            var d = data.data || {};
            if (d.conflict) {
                conflictFound = true;
                setTip(d.message || '排课或教室冲突，请调整后重试', 'bad');
            } else if (d.ready) {
                conflictFound = false;
                setTip(d.message || '排课与教室均可用', 'ok');
            } else {
                conflictFound = false;
                setTip(d.message || initTip, '');
            }
        }).catch(function () {
            conflictFound = false;
            setTip('冲突校验暂时不可用，保存时仍会再次校验', '');
        });
    }

    function onInput() {
        conflictFound = false;
        setTip('正在检查教师排课与教室占用…', '');
        clearTimeout(timer);
        timer = setTimeout(checkSchedule, 200);
    }

    // 编辑/删除行：事件委托
    rowsBox.addEventListener('input', function (e) {
        if (e.target && e.target.closest && e.target.closest('.sched-row')) { onInput(); }
    });
    rowsBox.addEventListener('change', function (e) {
        if (e.target && e.target.closest && e.target.closest('.sched-row')) { onInput(); }
    });
    rowsBox.addEventListener('click', function (e) {
        var del = e.target && e.target.closest ? e.target.closest('.sched-del') : null;
        if (!del) { return; }
        if (rows().length <= 1) {
            setTip('至少保留 1 次上课安排', 'bad');
            return;
        }
        var row = del.closest('.sched-row');
        if (row) { rowsBox.removeChild(row); }
        refresh();
        onInput();
    });

    if (addBtn) {
        addBtn.addEventListener('click', function () {
            var list = rows();
            if (list.length >= MAX) {
                setTip('每周最多安排 10 次课（周一至周五每天最多 2 次）', 'bad');
                return;
            }
            // 新行的星期默认取上一行下一天（周五后回到周一），时间给常见默认值，地点留空待填
            var prevDay = list.length ? (parseInt(list[list.length - 1].querySelector('select').value, 10) || 0) : 0;
            var nextDay = prevDay >= 5 ? 1 : prevDay + 1;
            var row = buildRow(nextDay, '08:05', '09:50', '');
            rowsBox.appendChild(row);
            refresh();
            var place = row.querySelector('input[name="place"]');
            if (place) { place.focus(); }
            onInput();
        });
    }

    if (teacher) {
        teacher.addEventListener('change', onInput);
        if (teacher.tagName === 'INPUT') { teacher.addEventListener('input', onInput); }
    }

    form.addEventListener('submit', function (e) {
        var err = localError(collect());
        if (err) {
            e.preventDefault();
            conflictFound = false;
            setTip(err, 'bad');
            return;
        }
        if (conflictFound) {
            e.preventDefault();
            setTip(tip.textContent || '当前排课时间冲突，请调整后再提交', 'bad');
        }
    });

    refresh();
    // 首次进入页面只在内容已填完整时检查一次（编辑回显），新增空表单不提前报错
    if (teacher && teacher.value.trim() && !localError(collect())) { checkSchedule(); }
})();
