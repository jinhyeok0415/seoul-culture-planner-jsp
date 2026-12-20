<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="서울 문화행사 플래너"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="sg-hero">
  <div class="container">
    <div class="row align-items-center g-5">
      <div class="col-lg-6">
        <p class="sg-eyebrow">서울 문화행사 플래너</p>
        <h1>이번 주말,<br>서울에서 뭐 볼까?</h1>
        <p class="sg-hero-sub">서울시 공공데이터로 지금 열리는 전시·공연·축제를 찾고, 내 일정으로 담아 두세요.</p>
        <div class="d-flex flex-wrap gap-3 mt-4">
          <a class="btn btn-primary btn-lg" href="${ctx}/events">행사 둘러보기</a>
          <c:if test="${empty sessionScope.loginUser}">
            <a class="btn btn-outline btn-lg" href="${ctx}/signup">무료로 시작하기</a>
          </c:if>
        </div>

        <c:if test="${empty loadError}">
          <dl class="sg-stats">
            <div><dt>진행중·예정</dt><dd><c:out value="${statCurrent}"/></dd></div>
            <div><dt>지금 진행중</dt><dd><c:out value="${statOngoing}"/></dd></div>
            <div><dt>무료 행사</dt><dd><c:out value="${statFree}"/></dd></div>
          </dl>
        </c:if>
      </div>

      <div class="col-lg-6">
        <div class="sg-stack" aria-label="곧 끝나는 행사">
          <c:if test="${not empty loadError}">
            <p class="sg-alert-error" role="alert"><c:out value="${loadError}"/></p>
          </c:if>
          <c:if test="${empty loadError and empty featured}">
            <p class="muted">현재 진행중인 행사 정보를 준비 중입니다.</p>
          </c:if>
          <c:forEach var="ev" items="${featured}">
            <a class="sg-card sg-stack-card" href="${ctx}/events/detail?id=${ev.id}">
              <div class="sg-poster-wrap rounded-2">
                <c:set var="posterEvent" value="${ev}"/>
                <%@ include file="/WEB-INF/views/common/poster.jspf" %>
              </div>
              <div class="sg-stack-body">
                <p class="sg-meta m-0"><c:out value="${ev.category}"/> · <c:out value="${ev.district}"/></p>
                <h3 class="sg-event-title"><c:out value="${ev.title}"/></h3>
                <p class="sg-event-date m-0"><c:out value="${ev.periodText}"/></p>
                <span class="sg-chip sg-chip-ongoing">
                  <c:out value="${ev.daysLeft == 0 ? '오늘 종료' : 'D-'.concat(ev.daysLeft)}"/>
                </span>
              </div>
            </a>
          </c:forEach>
        </div>
      </div>
    </div>
  </div>
</section>

<section class="container py-5">
  <h2 class="fs-3 mb-4">이렇게 사용해요</h2>
  <div class="row g-3">
    <div class="col-md-4"><div class="sg-card sg-step"><span class="sg-step-n">01</span><h3 class="fs-6 fw-bold mt-1">찾는다</h3>
      <p class="muted m-0">분류·자치구·무료 여부로 서울의 전시, 공연, 축제를 좁혀 봅니다.</p></div></div>
    <div class="col-md-4"><div class="sg-card sg-step"><span class="sg-step-n">02</span><h3 class="fs-6 fw-bold mt-1">담는다</h3>
      <p class="muted m-0">마음에 드는 행사를 내 일정에 담고 방문 예정일과 메모를 남깁니다.</p></div></div>
    <div class="col-md-4"><div class="sg-card sg-step"><span class="sg-step-n">03</span><h3 class="fs-6 fw-bold mt-1">다녀온다</h3>
      <p class="muted m-0">다녀온 행사는 상태를 바꿔 두고 나만의 문화생활 기록으로 모읍니다.</p></div></div>
  </div>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
