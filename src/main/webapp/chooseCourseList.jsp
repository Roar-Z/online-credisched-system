<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<div class="course-list-snapshot" data-kw="<c:out value='${kw}'/>" data-week="<c:out value='${week}'/>" data-state="<c:out value='${state}'/>">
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
