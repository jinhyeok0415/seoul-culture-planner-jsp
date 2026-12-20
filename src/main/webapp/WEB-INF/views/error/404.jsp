<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="페이지를 찾을 수 없습니다"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="container py-5">
  <div class="sg-state">
    <p class="sg-state-title">페이지를 찾을 수 없습니다</p>
    <p>주소를 다시 확인해 주세요.</p>
    <a class="btn btn-primary" href="${ctx}/">홈으로</a>
  </div>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
