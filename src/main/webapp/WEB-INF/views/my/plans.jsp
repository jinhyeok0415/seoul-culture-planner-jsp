<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="내 일정"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="container py-4 py-md-5">
  <header class="mb-4">
    <h1 class="mb-1">내 일정</h1>
    <p class="muted m-0">담아 둔 행사의 방문일과 메모를 관리하세요.</p>
  </header>

  <nav class="sg-tabs" aria-label="일정 상태">
    <a class="sg-tab ${tab == 'ALL' ? 'active' : ''}" href="${ctx}/my/plans">전체 <span class="sg-tab-count"><c:out value="${countAll}"/></span></a>
    <a class="sg-tab ${tab == 'PLANNED' ? 'active' : ''}" href="${ctx}/my/plans?status=PLANNED">예정 <span class="sg-tab-count"><c:out value="${countPlanned}"/></span></a>
    <a class="sg-tab ${tab == 'DONE' ? 'active' : ''}" href="${ctx}/my/plans?status=DONE">다녀옴 <span class="sg-tab-count"><c:out value="${countDone}"/></span></a>
  </nav>

  <c:choose>
    <c:when test="${not empty loadError}">
      <div class="sg-state sg-state-error" role="alert">
        <p class="sg-state-title">문제가 발생했습니다</p><p><c:out value="${loadError}"/></p>
        <a class="btn btn-outline" href="${ctx}/my/plans">다시 시도</a>
      </div>
    </c:when>
    <c:when test="${countAll == 0}">
      <div class="sg-state">
        <p class="sg-state-title">아직 담아 둔 일정이 없어요</p>
        <p>마음에 드는 행사를 찾아 내 일정에 담아 보세요.</p>
        <a class="btn btn-primary" href="${ctx}/events">행사 찾으러 가기</a>
      </div>
    </c:when>
    <c:when test="${empty plans}">
      <div class="sg-state"><p class="sg-state-title">해당 상태의 일정이 없습니다</p></div>
    </c:when>
    <c:otherwise>
      <ul class="list-unstyled d-grid gap-3 m-0">
        <c:forEach var="p" items="${plans}">
          <li class="sg-card sg-plan-item" data-plan-id="${p.id}" data-api="${ctx}/api/plans/${p.id}">
            <a class="sg-plan-thumb" href="${ctx}/events/detail?id=${p.event.id}">
              <c:set var="posterEvent" value="${p.event}"/>
              <%@ include file="/WEB-INF/views/common/poster.jspf" %>
            </a>

            <div class="d-grid gap-1 align-content-start" style="min-width:0">
              <div class="d-flex flex-wrap align-items-center gap-2">
                <span class="sg-chip sg-chip-${fn:toLowerCase(p.status)}"><c:out value="${p.statusLabel}"/></span>
                <span class="sg-meta"><c:out value="${p.event.category}"/> · <c:out value="${p.event.district}"/></span>
              </div>
              <h3 class="sg-event-title"><a href="${ctx}/events/detail?id=${p.event.id}" class="text-reset"><c:out value="${p.event.title}"/></a></h3>
              <p class="sg-event-date m-0">행사 기간 <c:out value="${p.event.periodText}"/></p>
              <p class="m-0"><strong>방문 예정일</strong>
                <c:out value="${empty p.visitDateStr ? '정하지 않음' : p.visitDateStr.replace('-', '.')}"/></p>
              <c:if test="${not empty p.memo}"><p class="sg-plan-memo m-0"><c:out value="${p.memo}"/></p></c:if>

              <p class="sg-alert-error" data-action-error role="alert" hidden></p>

              <div class="d-flex flex-wrap gap-2 mt-1" data-view>
                <button type="button" class="btn btn-outline btn-sm" data-action="edit">수정</button>
                <button type="button" class="btn btn-outline btn-sm" data-action="toggle"
                        data-next="${p.status == 'DONE' ? 'PLANNED' : 'DONE'}">${p.status == 'DONE' ? '예정으로 되돌리기' : '다녀옴으로 표시'}</button>
                <button type="button" class="btn btn-ghost-danger btn-sm" data-action="ask-delete">삭제</button>
              </div>

              <div class="sg-confirm" data-confirm role="alertdialog" aria-label="삭제 확인" hidden>
                <p class="mb-2">이 일정을 삭제할까요? 되돌릴 수 없습니다.</p>
                <div class="d-flex gap-2">
                  <button type="button" class="btn btn-danger-soft btn-sm" data-action="delete">삭제</button>
                  <button type="button" class="btn btn-outline btn-sm" data-action="cancel-delete">취소</button>
                </div>
              </div>

              <form data-plan-form="edit" data-min="${p.event.startDateStr}" data-max="${p.event.endDateStr}" hidden novalidate>
                <div class="mb-3">
                  <label class="form-label" for="visit-${p.id}">방문 예정일 (선택)</label>
                  <input type="date" class="form-control" id="visit-${p.id}" name="visitDate" value="${p.visitDateStr}"
                         min="${p.event.startDateStr}" max="${p.event.endDateStr}">
                  <div class="field-error" data-error-for="visitDate"></div>
                </div>
                <div class="mb-3">
                  <label class="form-label" for="memo-${p.id}">메모 (선택)</label>
                  <textarea class="form-control" id="memo-${p.id}" name="memo" rows="3" maxlength="600"><c:out value="${p.memo}"/></textarea>
                  <div class="field-hint" data-count-for="memo">0 / 500자</div>
                  <div class="field-error" data-error-for="memo"></div>
                </div>
                <p class="sg-alert-error" data-form-error role="alert" hidden></p>
                <div class="d-flex gap-2">
                  <button type="submit" class="btn btn-primary btn-sm">수정 저장</button>
                  <button type="button" class="btn btn-outline btn-sm" data-action="cancel-edit">취소</button>
                </div>
              </form>
            </div>
          </li>
        </c:forEach>
      </ul>
    </c:otherwise>
  </c:choose>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
