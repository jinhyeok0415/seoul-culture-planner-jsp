<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="회원가입"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="container sg-auth">
  <div class="sg-card sg-auth-card">
    <h1 class="mb-1">회원가입</h1>
    <p class="muted">1분이면 끝나요. 가입하면 마음에 드는 행사를 내 일정에 담을 수 있습니다.</p>

    <form method="post" action="${ctx}/signup" class="mt-3" novalidate>
      <div class="mb-3">
        <label class="form-label" for="email">이메일</label>
        <input type="email" class="form-control ${empty errors.email ? '' : 'is-invalid'}" id="email" name="email" autocomplete="email"
               value="<c:out value='${email}'/>">
        <c:if test="${not empty errors.email}"><div class="field-error"><c:out value="${errors.email}"/></div></c:if>
      </div>
      <div class="mb-3">
        <label class="form-label" for="nickname">닉네임</label>
        <input type="text" class="form-control ${empty errors.nickname ? '' : 'is-invalid'}" id="nickname" name="nickname" autocomplete="nickname"
               maxlength="40" value="<c:out value='${nickname}'/>">
        <c:choose>
          <c:when test="${not empty errors.nickname}"><div class="field-error"><c:out value="${errors.nickname}"/></div></c:when>
          <c:otherwise><div class="field-hint">1~20자</div></c:otherwise>
        </c:choose>
      </div>
      <div class="mb-3">
        <label class="form-label" for="password">비밀번호</label>
        <input type="password" class="form-control ${empty errors.password ? '' : 'is-invalid'}" id="password" name="password" autocomplete="new-password">
        <c:choose>
          <c:when test="${not empty errors.password}"><div class="field-error"><c:out value="${errors.password}"/></div></c:when>
          <c:otherwise><div class="field-hint">8자 이상, 영문과 숫자를 모두 포함</div></c:otherwise>
        </c:choose>
      </div>
      <div class="mb-3">
        <label class="form-label" for="confirm">비밀번호 확인</label>
        <input type="password" class="form-control ${empty errors.confirm ? '' : 'is-invalid'}" id="confirm" name="confirm" autocomplete="new-password">
        <c:if test="${not empty errors.confirm}"><div class="field-error"><c:out value="${errors.confirm}"/></div></c:if>
      </div>
      <c:if test="${not empty errors.form}">
        <p class="sg-alert-error" role="alert"><c:out value="${errors.form}"/></p>
      </c:if>
      <button type="submit" class="btn btn-primary w-100 mt-2">가입하기</button>
    </form>

    <p class="mt-4 text-center muted">이미 계정이 있나요? <a class="fw-bold" href="${ctx}/login">로그인</a></p>
  </div>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
