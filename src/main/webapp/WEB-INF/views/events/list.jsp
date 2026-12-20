<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="행사 찾기"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="container py-4 py-md-5">
  <header class="mb-4">
    <h1 class="mb-1">행사 찾기</h1>
    <p class="muted m-0">서울시 문화행사 정보를 검색하고 조건으로 좁혀 보세요.</p>
  </header>

  <%-- 검색·필터·정렬 폼: GET 으로 보내 주소(URL)가 곧 검색 조건이 된다 (새로고침·링크 공유 가능) --%>
  <form class="sg-card sg-filters" method="get" action="${ctx}/events" role="search" aria-label="행사 검색">
    <div class="d-flex flex-wrap gap-2 mb-3">
      <input type="search" name="q" class="form-control flex-grow-1" style="min-width:200px;flex-basis:300px"
             placeholder="행사명 또는 장소 검색" value="<c:out value='${criteria.q}'/>" aria-label="행사명 또는 장소 검색" maxlength="100">
      <button type="submit" class="btn btn-primary">검색</button>
      <button type="button" class="btn btn-outline d-md-none" data-bs-toggle="collapse" data-bs-target="#filter-panel"
              aria-expanded="false" aria-controls="filter-panel">필터 펼치기</button>
    </div>
    <div id="filter-panel" class="collapse d-md-block">
      <div class="row g-3 align-items-end">
        <div class="col-6 col-md-3">
          <label class="form-label" for="f-category">분류</label>
          <select id="f-category" name="category" class="form-select">
            <option value="">전체 분류</option>
            <c:forEach var="c" items="${categories}">
              <option value="<c:out value='${c}'/>" ${criteria.category == c ? 'selected' : ''}><c:out value="${c}"/></option>
            </c:forEach>
          </select>
        </div>
        <div class="col-6 col-md-3">
          <label class="form-label" for="f-district">자치구</label>
          <select id="f-district" name="district" class="form-select">
            <option value="">전체 자치구</option>
            <c:forEach var="d" items="${districts}">
              <option value="<c:out value='${d}'/>" ${criteria.district == d ? 'selected' : ''}><c:out value="${d}"/></option>
            </c:forEach>
          </select>
        </div>
        <div class="col-6 col-md-3">
          <label class="form-label" for="f-period">기간</label>
          <select id="f-period" name="period" class="form-select">
            <option value="current" ${criteria.period == 'current' ? 'selected' : ''}>진행중 · 예정</option>
            <option value="ongoing" ${criteria.period == 'ongoing' ? 'selected' : ''}>진행중</option>
            <option value="upcoming" ${criteria.period == 'upcoming' ? 'selected' : ''}>예정</option>
            <option value="ended" ${criteria.period == 'ended' ? 'selected' : ''}>종료</option>
            <option value="all" ${criteria.period == 'all' ? 'selected' : ''}>전체</option>
          </select>
        </div>
        <div class="col-6 col-md-3">
          <label class="form-label" for="f-sort">정렬</label>
          <select id="f-sort" name="sort" class="form-select">
            <option value="end_asc" ${criteria.sort == 'end_asc' ? 'selected' : ''}>종료 임박순</option>
            <option value="start_asc" ${criteria.sort == 'start_asc' ? 'selected' : ''}>시작일 빠른순</option>
            <option value="start_desc" ${criteria.sort == 'start_desc' ? 'selected' : ''}>시작일 늦은순</option>
            <option value="title_asc" ${criteria.sort == 'title_asc' ? 'selected' : ''}>제목순 (가나다)</option>
          </select>
        </div>
        <div class="col-12 d-flex flex-wrap align-items-center gap-3">
          <div class="form-check m-0">
            <input class="form-check-input" type="checkbox" name="free" value="1" id="f-free" ${criteria.free ? 'checked' : ''}>
            <label class="form-check-label" for="f-free">무료만 보기</label>
          </div>
          <button type="submit" class="btn btn-outline btn-sm">조건 적용</button>
          <a class="btn btn-sm btn-link text-decoration-none muted" href="${ctx}/events">조건 초기화</a>
        </div>
      </div>
    </div>
  </form>

  <c:choose>
    <c:when test="${not empty loadError}">
      <div class="sg-state sg-state-error" role="alert">
        <p class="sg-state-title">문제가 발생했습니다</p>
        <p><c:out value="${loadError}"/></p>
        <a class="btn btn-outline" href="${ctx}/events">다시 시도</a>
      </div>
    </c:when>
    <c:otherwise>
      <p class="mb-2" aria-live="polite">
        총 <strong><c:out value="${result.total}"/></strong>건
        <c:if test="${result.total > 0}"><span class="muted"> · <c:out value="${result.page}"/> / <c:out value="${result.totalPages}"/> 페이지</span></c:if>
      </p>

      <c:choose>
        <c:when test="${empty result.items}">
          <div class="sg-state">
            <p class="sg-state-title">조건에 맞는 행사가 없습니다</p>
            <p><c:out value="${criteria.filtered ? '검색어나 필터를 바꾸거나 조건을 초기화해 보세요.' : '아직 수집된 행사가 없습니다. 아래 버튼으로 최신 데이터를 가져와 보세요.'}"/></p>
            <c:if test="${criteria.filtered}"><a class="btn btn-outline" href="${ctx}/events">조건 초기화</a></c:if>
          </div>
        </c:when>
        <c:otherwise>
          <div class="row row-cols-2 row-cols-md-3 row-cols-lg-4 row-cols-xl-5 g-3 g-md-4">
            <c:forEach var="ev" items="${result.items}">
              <div class="col">
                <a class="sg-card sg-event-card" href="${ctx}/events/detail?id=${ev.id}">
                  <div class="sg-poster-wrap">
                    <c:set var="posterEvent" value="${ev}"/>
                    <%@ include file="/WEB-INF/views/common/poster.jspf" %>
                    <span class="sg-chip sg-chip-status sg-chip-${ev.status}"><c:out value="${ev.statusLabel}"/></span>
                    <c:if test="${ev.free}"><span class="sg-chip sg-chip-free">무료</span></c:if>
                  </div>
                  <div class="sg-event-body">
                    <p class="sg-meta m-0"><c:out value="${ev.category}"/> · <c:out value="${ev.district}"/></p>
                    <h3 class="sg-event-title"><c:out value="${ev.title}"/></h3>
                    <p class="sg-event-date m-0"><c:out value="${ev.periodText}"/></p>
                    <p class="sg-event-place m-0"><c:out value="${empty ev.place ? '장소 정보 없음' : ev.place}"/></p>
                  </div>
                </a>
              </div>
            </c:forEach>
          </div>

          <%-- 페이지네이션: 현재 검색 조건(baseQuery)을 유지한 채 page 만 바꾼다 --%>
          <c:if test="${result.totalPages > 1}">
            <c:set var="qs" value="${criteria.baseQuery}${empty criteria.baseQuery ? '' : '&'}"/>
            <nav class="mt-5" aria-label="페이지 이동">
              <ul class="pagination sg-pagination justify-content-center flex-wrap">
                <li class="page-item ${result.page <= 1 ? 'disabled' : ''}">
                  <a class="page-link" href="<c:out value='${ctx}/events?${qs}page=${result.page - 1}'/>">이전</a>
                </li>
                <c:forEach var="p" items="${result.pageNumbers}">
                  <li class="page-item ${p == result.page ? 'active' : ''}">
                    <a class="page-link" href="<c:out value='${ctx}/events?${qs}page=${p}'/>" ${p == result.page ? 'aria-current="page"' : ''}><c:out value="${p}"/></a>
                  </li>
                </c:forEach>
                <li class="page-item ${result.page >= result.totalPages ? 'disabled' : ''}">
                  <a class="page-link" href="<c:out value='${ctx}/events?${qs}page=${result.page + 1}'/>">다음</a>
                </li>
              </ul>
            </nav>
          </c:if>
        </c:otherwise>
      </c:choose>
    </c:otherwise>
  </c:choose>

  <footer class="mt-5 pt-3 border-top small">
    <p class="muted mb-2">데이터 출처: 서울 열린데이터광장 · 문화행사 정보</p>
    <c:choose>
      <c:when test="${not empty sessionScope.loginUser}">
        <button type="button" class="btn btn-outline" id="sync-btn" data-sync-url="${ctx}/api/sync">최신 행사 데이터 가져오기</button>
        <p class="field-hint" id="sync-msg" role="status"></p>
      </c:when>
      <c:otherwise>
        <p class="field-hint">로그인하면 최신 데이터를 직접 가져올 수 있습니다.</p>
      </c:otherwise>
    </c:choose>
  </footer>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
