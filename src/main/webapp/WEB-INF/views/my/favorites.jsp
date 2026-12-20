<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="내 찜"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="container py-4 py-md-5">
  <header class="mb-4">
    <h1 class="mb-1">내 찜</h1>
    <p class="muted m-0">관심 있는 행사를 모아 두고 나중에 다시 확인하세요.</p>
  </header>

  <c:choose>
    <c:when test="${not empty loadError}">
      <div class="sg-state sg-state-error" role="alert">
        <p class="sg-state-title">문제가 발생했습니다</p><p><c:out value="${loadError}"/></p>
        <a class="btn btn-outline" href="${ctx}/my/favorites">다시 시도</a>
      </div>
    </c:when>
    <c:when test="${empty favorites}">
      <div class="sg-state">
        <p class="sg-state-title">아직 찜한 행사가 없어요</p>
        <p>행사 상세에서 ♡ 찜하기를 눌러 보세요.</p>
        <a class="btn btn-primary" href="${ctx}/events">행사 찾으러 가기</a>
      </div>
    </c:when>
    <c:otherwise>
      <ul class="list-unstyled d-grid gap-3 m-0">
        <c:forEach var="f" items="${favorites}">
          <li class="sg-card sg-plan-item" data-fav-item="${f.id}" data-api="${ctx}/api/favorites/${f.id}">
            <a class="sg-plan-thumb" href="${ctx}/events/detail?id=${f.event.id}">
              <c:set var="posterEvent" value="${f.event}"/>
              <%@ include file="/WEB-INF/views/common/poster.jspf" %>
            </a>
            <div class="d-grid gap-1 align-content-start" style="min-width:0">
              <div class="d-flex flex-wrap align-items-center gap-2">
                <span class="sg-chip sg-chip-status sg-chip-${f.event.status}"><c:out value="${f.event.statusLabel}"/></span>
                <c:if test="${f.event.free}"><span class="sg-chip sg-chip-free">무료</span></c:if>
                <span class="sg-meta"><c:out value="${f.event.category}"/> · <c:out value="${f.event.district}"/></span>
              </div>
              <h3 class="sg-event-title"><a href="${ctx}/events/detail?id=${f.event.id}" class="text-reset"><c:out value="${f.event.title}"/></a></h3>
              <p class="sg-event-date m-0"><c:out value="${f.event.periodText}"/></p>
              <p class="m-0 muted"><c:out value="${empty f.event.place ? '장소 정보 없음' : f.event.place}"/></p>
              <p class="sg-alert-error" data-action-error role="alert" hidden></p>
              <div class="d-flex flex-wrap gap-2 mt-1">
                <a class="btn btn-outline btn-sm" href="${ctx}/events/detail?id=${f.event.id}">상세 보기</a>
                <button type="button" class="btn btn-ghost-danger btn-sm" data-action="remove-fav">찜 해제</button>
              </div>
            </div>
          </li>
        </c:forEach>
      </ul>
    </c:otherwise>
  </c:choose>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
