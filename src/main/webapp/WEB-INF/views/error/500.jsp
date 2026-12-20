<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="오류가 발생했습니다"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="container py-5">
  <div class="sg-state sg-state-error">
    <p class="sg-state-title">일시적인 오류가 발생했습니다</p>
    <p>잠시 후 다시 시도해 주세요. 문제가 계속되면 서버 로그를 확인해 주세요.</p>
    <a class="btn btn-primary" href="${ctx}/">홈으로</a>
  </div>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
