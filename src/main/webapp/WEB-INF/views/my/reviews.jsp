<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="내 후기"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="container py-4 py-md-5">
  <header class="mb-4">
    <h1 class="mb-1">내 후기</h1>
    <p class="muted m-0">다녀온 행사에 남긴 별점과 한줄평입니다.</p>
  </header>

  <c:choose>
    <c:when test="${not empty loadError}">
      <div class="sg-state sg-state-error" role="alert">
        <p class="sg-state-title">문제가 발생했습니다</p><p><c:out value="${loadError}"/></p>
        <a class="btn btn-outline" href="${ctx}/my/reviews">다시 시도</a>
      </div>
    </c:when>
    <c:when test="${empty reviews}">
      <div class="sg-state">
        <p class="sg-state-title">아직 남긴 후기가 없어요</p>
        <p>행사 상세에서 별점과 한줄평을 남겨 보세요.</p>
        <a class="btn btn-primary" href="${ctx}/events">행사 찾으러 가기</a>
      </div>
    </c:when>
    <c:otherwise>
      <ul class="list-unstyled d-grid gap-3 m-0">
        <c:forEach var="r" items="${reviews}">
          <li class="sg-card sg-plan-item" data-review-id="${r.id}" data-api="${ctx}/api/reviews/${r.id}">
            <a class="sg-plan-thumb" href="${ctx}/events/detail?id=${r.event.id}">
              <c:set var="posterEvent" value="${r.event}"/>
              <%@ include file="/WEB-INF/views/common/poster.jspf" %>
            </a>
            <div class="d-grid gap-1 align-content-start" style="min-width:0">
              <p class="sg-meta m-0"><c:out value="${r.event.category}"/> · <c:out value="${r.event.district}"/></p>
              <h3 class="sg-event-title"><a href="${ctx}/events/detail?id=${r.event.id}" class="text-reset"><c:out value="${r.event.title}"/></a></h3>
              <p class="sg-event-date m-0">행사 기간 <c:out value="${r.event.periodText}"/></p>

              <div data-view>
                <c:set var="starValue" value="${r.rating}"/>
                <%@ include file="/WEB-INF/views/common/stars.jspf" %>
                <c:if test="${not empty r.comment}"><p class="sg-plan-memo mt-2 mb-0"><c:out value="${r.comment}"/></p></c:if>
                <div class="d-flex flex-wrap gap-2 mt-2">
                  <button type="button" class="btn btn-outline btn-sm" data-action="edit">수정</button>
                  <button type="button" class="btn btn-ghost-danger btn-sm" data-action="ask-delete">삭제</button>
                </div>
              </div>

              <p class="sg-alert-error" data-action-error role="alert" hidden></p>
              <div class="sg-confirm" data-confirm role="alertdialog" aria-label="후기 삭제 확인" hidden>
                <p class="mb-2">이 후기를 삭제할까요? 되돌릴 수 없습니다.</p>
                <div class="d-flex gap-2">
                  <button type="button" class="btn btn-danger-soft btn-sm" data-action="delete">삭제</button>
                  <button type="button" class="btn btn-outline btn-sm" data-action="cancel-delete">취소</button>
                </div>
              </div>
              <c:set var="mode" value="edit"/><c:set var="idSuffix" value="r${r.id}"/><c:set var="formReview" value="${r}"/>
              <div hidden data-edit-wrap><%@ include file="/WEB-INF/views/common/reviewform.jspf" %></div>
            </div>
          </li>
        </c:forEach>
      </ul>
    </c:otherwise>
  </c:choose>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
