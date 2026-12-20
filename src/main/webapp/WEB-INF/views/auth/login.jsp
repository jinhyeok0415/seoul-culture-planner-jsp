<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="로그인"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="container sg-auth">
  <div class="sg-card sg-auth-card">
    <h1 class="mb-1">로그인</h1>
    <p class="muted">내 일정과 관심 행사를 관리하려면 로그인해 주세요.</p>

    <c:if test="${protectedNotice}">
      <p class="sg-notice" role="status">로그인이 필요한 페이지입니다. 로그인하면 원래 보던 화면으로 돌아갑니다.</p>
    </c:if>

    <form method="post" action="${ctx}/login" class="mt-3" novalidate>
      <input type="hidden" name="redirect" value="<c:out value='${redirect}'/>">
      <div class="mb-3">
        <label class="form-label" for="email">이메일</label>
        <input type="email" class="form-control ${empty errors.email ? '' : 'is-invalid'}" id="email" name="email" autocomplete="email"
               value="<c:out value='${email}'/>">
        <c:if test="${not empty errors.email}"><div class="field-error"><c:out value="${errors.email}"/></div></c:if>
      </div>
      <div class="mb-3">
        <label class="form-label" for="password">비밀번호</label>
        <input type="password" class="form-control ${empty errors.password ? '' : 'is-invalid'}" id="password" name="password" autocomplete="current-password">
        <c:if test="${not empty errors.password}"><div class="field-error"><c:out value="${errors.password}"/></div></c:if>
      </div>
      <c:if test="${not empty errors.form}">
        <p class="sg-alert-error" role="alert"><c:out value="${errors.form}"/></p>
      </c:if>
      <button type="submit" class="btn btn-primary w-100 mt-2">로그인</button>
    </form>

    <p class="mt-4 text-center muted">아직 계정이 없나요? <a class="fw-bold" href="${ctx}/signup">회원가입</a></p>
  </div>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
