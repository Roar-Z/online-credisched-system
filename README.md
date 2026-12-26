# 在线选课系统

这是《Java Web 应用开发》课程设计做的项目，用 JSP + Servlet + JDBC 写了一个在线选课系统，数据库用 MySQL，跑在 Tomcat 上，最基础的 Servlet 三层

系统分三种人：学生选课、退选、看自己的课表和学分；教师管自己带的课程、看选课人数、给班里学生发通知；管理员管账号、组织架构和一些全局设置。

## 一、技术栈

| 用到的 | 版本 / 说明 |
|---|---|
| JDK | 1.8 |
| Tomcat | 9.0（Servlet 4.0 / JSP 2.3）|
| MySQL | 8.x |
| 后端 | JSP + Servlet + JDBC，没用框架 |
| 前端 | 原生 HTML/CSS/JS，图表用本地的 ECharts 5.5.1，学生名单导出用了 POI |

分层就是 entity（实体）、dao（数据库操作）、servlet（控制）、jsp（页面）四层，登录用 Session，权限用 Filter 拦。ECharts 和 POI 只是画图和生成 Excel 的工具，业务还是 Servlet + JDBC 自己写的。

## 二、目录结构

```
online-course-selection/
├── pom.xml
├── sql/                         建库和模拟数据的脚本，按顺序执行
├── src/main/
│   ├── java/com/course/
│   │   ├── entity/              实体类
│   │   ├── dao/                 数据库操作
│   │   ├── util/                工具类（DBUtil、时间、冲突判断等）
│   │   ├── filter/              过滤器（编码、权限、异常、登录）
│   │   ├── listener/            启动预热连接池
│   │   └── servlet/             控制器
│   ├── resources/db.properties  数据库连接配置
│   └── webapp/
│       ├── login.jsp            登录页
│       ├── chooseCourse.jsp     学生选课页
│       ├── chooseCourseList.jsp 选课列表局部刷新片段
│       ├── viewCourse.jsp       我的选课
│       ├── courseList.jsp       课程列表（教师 / 管理员）
│       ├── addCourse.jsp / editCourse.jsp   新增 / 编辑课程
│       ├── messages.jsp / notices.jsp / templates.jsp   消息与通知
│       ├── stats.jsp            教学概览 / 数据总览
│       ├── monitor.jsp / creditWarning.jsp / exports.jsp   监控、预警、导出
│       ├── org.jsp / users.jsp / settings.jsp / logs.jsp   组织、账号、设置、日志
│       ├── teacherProfile.jsp / teacherStudents.jsp / security.jsp
│       ├── _topbar.jsp / _sidebar.jsp / _bell.jsp / _admin_user.jsp   公共片段
│       └── assets/              css 和 js
```

## 三、数据库

### 3.1 建库脚本

用 Navicat 或命令行按顺序执行 `sql/` 下的脚本：

1. `init.sql`：建库 `course_selection`，建 `user`、`course`、`elective` 三张主表和 `operation_log`、`notice`、`course_schedule`，插入一份演示数据。
2. `migrate_admin.sql`：加管理员账号，放开角色约束。
3. `migrate_enterprise.sql`：建扩展表，初始化组织和通知模板。
4. `migrate_classroom.sql`：建教室字典表，配合 `RoomUtil` 把"教三-401"和"教三401"当成同一间教室。不执行也能跑，只是少了候选提示。
5. `migrate_system_notice.sql`：给 `notice_meta` 加通知类型，建定向收件人表，支撑改课程、改账号后自动通知本人。

要复现下面的演示账号，接着按顺序执行 `mock_accounts.sql`、`mock_courses_enrollments.sql`、`mock_more_accounts.sql`、`mock_teaching.sql`、`mock_enrollment_rebalance.sql`，最后执行 `mock_demo_seed.sql`。这些都是追加数据，不覆盖已有的。

注意：学生账号 `s001` 是 `mock_demo_seed.sql` 把 `20250101` 改名得到的，所以要登录 `s001` 就必须把这一组脚本执行完。演示账号的密码已经写进脚本里了（`t001`、`s001` 是 `Gk123456`，`admin` 是 `admin123456`），建完库直接用即可，不用再手动改。

换台机器部署时，先把 `src/main/resources/db.properties` 里的 `jdbc.password` 改成那台机器 MySQL 的密码，再按上面的顺序建库。

### 3.2 表说明

库里一共 17 张业务表（还有几张 `*_bak_*` 是当时改账号、改密码留下的备份表，不参与业务）。

三张主表按课程设计指导书的结构建，字段没动：

| 表 | 字段 | 说明 |
|---|---|---|
| `user` | username、password、realname、role | 账号、密码、姓名、角色（0 学生 / 1 教师 / 2 管理员）|
| `course` | course_id、course_name、teacher、point、time_1、time_2、location、limited | 课程编号、名称、教师、学分、时间、地点、限选人数 |
| `elective` | username、course_id | 选课关系，两个字段联合主键 |

`time_1`、`time_2`、`location` 是指导书里的老字段，现在只用来兼容显示，真实排课以 `course_schedule` 为准。联合主键保证一个学生不会重复选同一门课，两个外键让选课记录不会指向不存在的账号或课程。

另外 14 张表是在主表之外新建的，没改主表结构：

| 类别 | 表 | 作用 |
|---|---|---|
| 排课 | `course_schedule` | 一门课每周几次、每次周几、起止时间、教室；冲突检测就靠它 |
| 教室 | `classroom` | 教室字典，给输入框做候选 |
| 通知 | `notice`、`notice_meta`、`notice_read`、`notice_delete`、`notice_target`、`notice_template` | 公告正文、状态、已读、隐藏、定向收件人、模板 |
| 组织 | `org_unit`、`user_org`、`course_org` | 院系 / 专业 / 班级三级树，账号和课程挂到组织上 |
| 选课时间 | `elective_time` | 记录选课时间，用来画近 7 日趋势 |
| 审计 | `operation_log` | 谁、什么时候、做了什么 |
| 设置 | `system_setting` | 一行配置，控制选课开关、学期、学分和门数上限 |

发布人、操作人这些字段存的是姓名快照，改名后历史记录不会跟着变，所以没建硬外键。

### 3.3 学分和门数怎么配

写在 `Constants.java` 里，也能在"系统设置"页面改 `system_setting` 表：

| 配置 | 当前值 | 作用 |
|---|---|---|
| 最低学分预警线 | 8 | 低于这个分进学分预警名单 |
| 每学期学分上限 | 11 | 选课时累加，超了不让选 |
| 每学期最多选课门数 | 5 | 同上，按门数再拦一道 |

## 四、前置条件

1. 打开 `src/main/resources/db.properties`，把 `jdbc.password` 改成自己机器的 MySQL 密码，再按第三章的顺序导入 SQL 脚本。
2. IDEA 里 File → Open，选 `online-course-selection` 这一层（能看到 `pom.xml`），当 Maven 项目打开。
3. Project Structure → Project，SDK 选 JDK 1.8，language level 选 8。
4. 右侧 Maven 面板点 Reload All Maven Projects，再双击 Lifecycle → package，生成 `target` 目录（首次需要联网下载依赖）。仓库里不带 `target`，这一步不能跳。
5. File → Project Structure → Artifacts，点 `+` → Web Application: Exploded → From Modules，选中 `online-course-selection`，建出 `online-course-selection:war exploded` 工件。仓库没带现成的工件定义，所以要手动建一次。
6. Run → Edit Configurations → Tomcat Server → Local，Application server 选 Tomcat 9，JRE 选 JDK 1.8；Deployment 里加 `online-course-selection:war exploded`，Application context 填 `/online-course-selection`。
7. 点运行，浏览器打开 `http://localhost:8080/online-course-selection/`，会跳到登录页。

演示账号：

| 账号 | 密码 | 角色 |
|---|---|---|
| `admin` | `admin123456` | 管理员 |
| `t001` | `Gk123456` | 教师（王海运）|
| `s001` | `Gk123456` | 学生（张明）|

## 五、功能

### 学生

- 选课：课程列表分页展示，能按星期、选课状态筛，也能搜课程编号和名称。下拉切换直接刷新，搜索框清空时自动刷新，输其他内容要按回车或点查询。列表会标出已选、满员和时间冲突的课，满员和冲突的按钮是灰的。刷新只更新列表区域，不掉回页面顶部。
- 选课和退选都在事务里做，查名额用 `SELECT ... FOR UPDATE` 上锁，防止多人抢最后一个名额时超选。
- 我的选课：已选课程、总学分、课表预览、退选，还能打印课表。
- 消息中心：公告、班级通知、系统通知都在这里看，标题前有来源标签，没读的有红点。学生端只有这一个消息入口，旧的通知地址会跳过来。

### 教师

- 教学概览：自己带了几门课、多少选课人次、多少学分，图表用 ECharts 画。只统计本人承担的课。
- 课程列表：默认只看自己带的课，可以切到全部课程。能调整名额、导出名单、删除课程，只有本人的课才有这些操作。筛选、排序、翻页都不丢条件。
- 添加 / 编辑课程：填课程信息和每周上课安排，课程编号输入时就查重、忽略大小写和符号；保存时检查教师撞课和教室占用。编辑后如果时间地点变了，会通知已经选了这门课的学生。
- 学生管理：看自己带的学生，能筛选、重置密码、导出名单。
- 学分预警：选过自己课、总学分低于 8 分的学生列出来。
- 选课监控：快满和零人选的课程，可以直接调名额或导名单。
- 通知公告：给自己授课班级发通知，能看到谁读了；可以撤回、重新发布、彻底删除，还能套用模板。系统通知不进"我发布的"。

### 管理员

- 数据总览：全校的课程数、选课记录、参与学生等，能按院系筛下面的报表。
- 课程管理：能改所有课程的字段，也能增删。
- 账号管理：增删教师和学生账号，CSV 批量导入、批量重置密码。教师名下还有课时不让删，要先删课或转给别人。
- 组织架构：院系 / 专业 / 班级三级维护，有下级、有账号或有课时不让删。
- 操作日志：新增课程、调名额、删课程、导名单这些敏感操作都记下来，能筛选。
- 系统设置：选课开关、学期起止、学分和门数上限。
- 导出中心：课程清单、账号清单、学分预警名单，导出成带 BOM 的 CSV，Excel 打开不乱码；每次导出写日志。

顶栏头像下拉里能改密码，三个密码框都有眼睛按钮切换明文，输入时实时提示两次新密码是否一致。登录成功和退出都有一次性提示，管理员的登录提示是顶部浮层，几秒后自己消失。

## 六、几个实现上的点

**统一响应格式**：所有 AJAX 接口返回 `{"code":...,"msg":"...","data":...}`。code：200 成功、400 参数错、401 没登录、403 没权限、404 找不到、409 业务冲突、500 系统异常。msg 是能直接给用户看的中文，不把 SQL 和堆栈吐出去。表单提交还是老办法，Session 存提示再重定向。

**权限**：`JspGuardFilter` 挡所有 jsp，只放行登录、错误、首页，业务 jsp 只能由 Servlet 转发进来。`AuthFilter` 拦 `/student/*` 和 `/teacher/*`，异步请求返回 JSON 而不是跳登录页。角色从 Session 读，敏感操作在 Servlet 里再查一次归属，教师只能改自己的课，导名单要校验课程是不是本人的。

**异常处理**：`ApiExceptionFilter` 兜底异步请求的未捕获异常，返回友好的文案，堆栈只写日志。

**账号和密码**：登录失败按账号计数，连续 5 次密码错锁 10 分钟，验证码错了不计。密码强度要 8 到 20 位、四类字符（大写、小写、数字、符号）至少三类。CSV 导入导出做了公式注入防护，组织列支持路径和唯一名称。

## 七、开发中遇到的问题

写的时候踩过几个坑，记一下，免得以后再犯。

1. **AJAX 取不到参数**：一开始用 FormData，它按 multipart 发，后端按普通表单解析取到的全是 null。换成 URLSearchParams，并显式带上 `Content-Type: application/x-www-form-urlencoded;charset=UTF-8` 就好了。后来登录的 AJAX 也用这套。
2. **CSS 不生效**：两个原因叠在一起。一个是编码过滤器里错调了 `setContentType("text/html;charset=UTF-8")`，把 css、js 也声明成 html，浏览器就不应用样式了，改成只设 `setCharacterEncoding("UTF-8")`。另一个是浏览器缓存，css 引用后面加版本号破缓存，改一次样式所有页面的版本号一起升。排查就按 Ctrl+F5 → 直接访问 css 地址 → Rebuild Project → 看 target 里有没有这个文件。
3. **@WebServlet 不生效**：早期依赖了旧的 servlet-api 2.5，不支持注解。换成 `javax.servlet-api:4.0.1` 后正常。
4. **登录校验改了三遍**：先是原生的 required 气泡挡按钮，去掉改用表单 novalidate；再是四个字段一起冒红字太吵，改成按顺序只显示第一个错；最后失败时整页刷新要重填，改成 AJAX 局部提示、成功再跳转。验证码是一次性的，输了就换图，错了只清验证码框，用户名密码留着。
5. **第一次登录慢两秒**：加了分阶段计时才发现，同一条 SQL 第一次 1948ms、第二次 8ms，差在第一次要加载 MySQL 驱动、建物理连接。加了个 `DBWarmupListener`，Tomcat 启动时先取一次连接归还，把这点开销挪到启动阶段。
6. **JSP 首次访问慢**：JSP 第一次访问要先翻译成 Servlet。在 `web.xml` 里把全部 27 个 jsp 声明成 `<jsp-file>` 加 `<load-on-startup>1`，启动时就编译好。日常改 jsp 内容重启就行；新增或删除 jsp 时跑一下 `python scripts/setup_jsp_precompile.py` 重新生成声明。
7. **表格列很空**：`table-layout:auto` 下长文本挤占列宽，短字段被压窄。改成 `table-layout:fixed`、百分比列宽合计 100%，只放跟场景有关的列。
8. **导出名单的越权**：原来非本人的课程也显示导出按钮，后端 `ExportRosterServlet` 也没校验，拼个 courseId 就能导别人的名单。现在前端对非本人课程禁用按钮，后端查名单前校验课程教师是不是当前登录人，不匹配返回 403，成功导出写日志。客户端的限制都能绕过，服务端必须自己查一遍。
9. **教室名写法不一致**："教三-401"和"教三401"会被当成两间教室。加了 `RoomUtil.normalize` 统一比较键，忽略空白、连接符、全半角和大小写，再配上教室字典表做候选。
10. **学分上限和登录锁放哪**：学分上限放在 `ElectiveDao.selectCourse()` 的同一个事务里，和满员、冲突校验共用一个回滚边界，超了直接 rollback 返回 CREDIT_LIMIT；上限值放 `Constants` 里，别在 jsp 和 servlet 各写一份。登录锁用 `ConcurrentHashMap` 按账号计数，不用框架。

## 八、冲突检测

按场景分三种，只有落在同一教师、同一教室、同一学生的已选课表里才算冲突。不同教师、不同教室的课哪怕同一时间也能并存，同一门课不同老师各开各班也行。判断按每段实际时间重叠（`startA < endB && startB < endA`），首尾相接不算冲突。

| 场景 | 怎么判断 | 在哪触发 | 效果 |
|---|---|---|---|
| 教师撞课 | 同一教师名下所有课的上课安排，同一天时间重叠 | 新增、编辑保存时后端拦；输入框改动时异步预检，走同一入口 | 拦下保存，提示跟哪门课撞了 |
| 教室占用 | 同一教室（按规范化后的名字比对），同一天时间重叠，不看教师 | 和上面同一个入口的第二段 | 拦下保存，提示教室被哪门课占了 |
| 学生撞课 | 要选的课 vs 这个学生已选所有课，两两比时间 | 后端在选课事务里查，前端列表也逐门标出来 | 列表里按钮变成不可点的"时间冲突"，后端也会拒绝 |

编辑课程时换教师，用换之后的姓名查冲突。教师改名会同步更新 `course.teacher`，不会漏检。编辑上课安排后还会查一遍已选学生会不会因此和其他课撞上，会的话拦下来并说是哪个学生哪门课。

排课编辑器自己有规则：1 到 10 次课、周一到周五每天最多 2 次、08:00 到 21:30、单次 30 分钟到 5 小时、同一天不能重叠、地点必填且不超过 50 字，前后端共用同一套。

相关代码：

- `TimeUtil`：时间区间重叠判断和换算
- `ScheduleUtil`：表单解析、规则校验、冲突入口
- `CourseDao`：`findTeacherConflict`、`findRoomConflict`、`findStudentConflictAfterEdit`
- `ElectiveDao.selectCourse()`：事务里的学生冲突校验
- `AddCourseServlet` / `EditCourseServlet`：保存时强制校验和异步预检
- `ChooseCourseServlet`：选课列表的冲突标记

## 九、还没做的

- 冲突校验是在应用层的事务里做的，数据库没法表达"时间区间重叠"这种约束。同一学生开两个窗口、同一瞬间选两门互相冲突的课，理论上都可能通过。正常操作、连点、抢最后名额都有行锁，不会超选。
- 教室虽然能随便输，但检测时会规范化比对。现在部署用的是 HTTP，真要放到公网上得配 HTTPS，再在代理层加限流。
