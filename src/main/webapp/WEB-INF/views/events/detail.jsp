<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="${empty event ? '행사 상세' : event.title}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="container py-4 py-md-5">
  <a class="d-inline-block mb-3 muted fw-semibold" href="${ctx}/events">← 행사 목록</a>

  <c:if test="${not empty loadError}">
    <div class="sg-state sg-state-error" role="alert"><p class="sg-state-title">문제가 발생했습니다</p><p><c:out value="${loadError}"/></p></div>
  </c:if>

  <c:if test="${not empty event}">
    <div class="row g-4 g-lg-5">
      <div class="col-md-4">
        <div class="sg-card sg-detail-poster" style="max-width:360px">
          <c:set var="posterEvent" value="${event}"/>
          <%@ include file="/WEB-INF/views/common/poster.jspf" %>
        </div>
      </div>

      <div class="col-md-8">
        <p class="sg-meta m-0"><c:out value="${event.category}"/> · <c:out value="${event.district}"/></p>
        <h1 class="mt-1"><c:out value="${event.title}"/></h1>
        <div class="d-flex flex-wrap gap-2 my-2">
          <span class="sg-chip sg-chip-${event.status}"><c:out value="${event.statusLabel}"/></span>
          <c:if test="${event.free}"><span class="sg-chip sg-chip-free">무료</span></c:if>
        </div>

        <dl class="sg-info">
          <div class="sg-info-row"><dt>기간</dt><dd><c:out value="${event.periodText}"/></dd></div>
          <c:if test="${not empty event.runTime}"><div class="sg-info-row"><dt>시간</dt><dd><c:out value="${event.runTime}"/></dd></div></c:if>
          <c:if test="${not empty event.place}"><div class="sg-info-row"><dt>장소</dt><dd><c:out value="${event.place}"/></dd></div></c:if>
          <c:if test="${not empty event.feeText}"><div class="sg-info-row"><dt>요금</dt><dd><c:out value="${event.feeText}"/></dd></div></c:if>
          <c:if test="${not empty event.target}"><div class="sg-info-row"><dt>대상</dt><dd><c:out value="${event.target}"/></dd></div></c:if>
          <c:if test="${not empty event.orgName}"><div class="sg-info-row"><dt>주최</dt><dd><c:out value="${event.orgName}"/></dd></div></c:if>
          <c:if test="${not empty event.performer}"><div class="sg-info-row"><dt>출연</dt><dd><c:out value="${event.performer}"/></dd></div></c:if>
        </dl>

        <%-- 링크는 http/https 로 시작하는 주소만 허용 (javascript: 등 차단) --%>
        <c:if test="${fn:startsWith(event.linkUrl, 'http://') or fn:startsWith(event.linkUrl, 'https://')}">
          <a class="btn btn-outline" href="<c:out value='${event.linkUrl}'/>" target="_blank" rel="noopener noreferrer">공식 안내 페이지 ↗</a>
        </c:if>

        <c:if test="${not empty sessionScope.loginUser}">
          <div class="mt-3">
            <button type="button" id="fav-btn" class="btn ${empty favorite ? 'btn-outline' : 'btn-primary'}"
                    aria-pressed="${not empty favorite}" data-api="${ctx}/api/favorites" data-event-id="${event.id}"
                    data-fav-id="${empty favorite ? '' : favorite.id}">${empty favorite ? '♡ 찜하기' : '♥ 찜한 행사'}</button>
            <p class="sg-alert-error mt-2" id="fav-error" role="alert" hidden></p>
          </div>
        </c:if>

        <div class="sg-card p-4 mt-3" id="plan-box">
          <h2 class="mb-3">내 일정</h2>
          <c:choose>
            <c:when test="${empty sessionScope.loginUser}">
              <p class="muted">로그인하면 이 행사를 내 일정에 담고 메모를 남길 수 있습니다.</p>
              <a class="btn btn-primary" href="${ctx}/login?redirect=<c:url value='/events/detail?id=${event.id}'/>">로그인하고 일정에 담기</a>
            </c:when>
            <c:when test="${not empty plan}">
              <p>이미 내 일정에 담긴 행사입니다.
                <span class="sg-chip sg-chip-${fn:toLowerCase(plan.status)}"><c:out value="${plan.statusLabel}"/></span></p>
              <a class="btn btn-outline" href="${ctx}/my/plans">내 일정에서 수정하기</a>
            </c:when>
            <c:otherwise>
              <button type="button" class="btn btn-primary" id="plan-open" aria-controls="plan-form-wrap">내 일정에 담기</button>
              <div id="plan-form-wrap" hidden>
                <form data-plan-form="create" data-api="${ctx}/api/plans" data-event-id="${event.id}"
                      data-min="${event.startDateStr}" data-max="${event.endDateStr}" novalidate>
                  <div class="mb-3">
                    <label class="form-label" for="visitDate">방문 예정일 (선택)</label>
                    <input type="date" class="form-control" id="visitDate" name="visitDate" min="${event.startDateStr}" max="${event.endDateStr}">
                    <div class="field-error" data-error-for="visitDate"></div>
                  </div>
                  <div class="mb-3">
                    <label class="form-label" for="memo">메모 (선택)</label>
                    <textarea class="form-control" id="memo" name="memo" rows="3" maxlength="600"
                              placeholder="같이 갈 사람, 예약 여부, 준비물 등을 적어 두세요."></textarea>
                    <div class="field-hint" data-count-for="memo">0 / 500자</div>
                    <div class="field-error" data-error-for="memo"></div>
                  </div>
                  <p class="sg-alert-error" data-form-error role="alert" hidden></p>
                  <div class="d-flex gap-2">
                    <button type="submit" class="btn btn-primary">일정에 담기</button>
                    <button type="button" class="btn btn-outline" id="plan-cancel">취소</button>
                  </div>
                </form>
              </div>
            </c:otherwise>
          </c:choose>
        </div>

        <div class="sg-card p-4 mt-3" id="review-box">
          <h2 class="mb-3">내 후기</h2>
          <c:choose>
            <c:when test="${empty sessionScope.loginUser}">
              <p class="muted">로그인하면 별점과 한줄평을 남길 수 있습니다.</p>
              <a class="btn btn-outline" href="${ctx}/login?redirect=<c:url value='/events/detail?id=${event.id}'/>">로그인하고 후기 남기기</a>
            </c:when>
            <c:when test="${not empty review}">
              <div data-review-id="${review.id}" data-api="${ctx}/api/reviews/${review.id}">
                <div data-view>
                  <c:set var="starValue" value="${review.rating}"/>
                  <%@ include file="/WEB-INF/views/common/stars.jspf" %>
                  <c:if test="${not empty review.comment}"><p class="sg-plan-memo mt-2"><c:out value="${review.comment}"/></p></c:if>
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
                <c:set var="mode" value="edit"/><c:set var="idSuffix" value="detail"/><c:set var="formReview" value="${review}"/>
                <div hidden data-edit-wrap><%@ include file="/WEB-INF/views/common/reviewform.jspf" %></div>
              </div>
            </c:when>
            <c:otherwise>
              <button type="button" class="btn btn-outline" id="review-open" aria-controls="review-form-wrap">후기 남기기</button>
              <div id="review-form-wrap" hidden>
                <c:set var="mode" value="create"/><c:set var="idSuffix" value="new"/><c:set var="formReview" value="${null}"/>
                <%@ include file="/WEB-INF/views/common/reviewform.jspf" %>
              </div>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
    </div>

    <c:if test="${not empty event.description or not empty event.program}">
      <div class="sg-card p-4 mt-4">
        <c:if test="${not empty event.description}"><h2>안내</h2><p class="sg-pre"><c:out value="${event.description}"/></p></c:if>
        <c:if test="${not empty event.program}"><h2 class="mt-3">프로그램</h2><p class="sg-pre mb-0"><c:out value="${event.program}"/></p></c:if>
      </div>
    </c:if>
  </c:if>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
