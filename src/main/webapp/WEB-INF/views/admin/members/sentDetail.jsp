<%@page contentType="text/html" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="su" uri="/WEB-INF/tlds/customTags" %>
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>${title }</title>
<c:import url="/inc/head_admin"></c:import>
<script type="text/javascript" src="<c:url value="/resources/js/list.js"/>"></script>
<script type="text/javascript">
</script>
</head>
<body>
	<div id="wrap">
	<c:import url="/inc/header_admin"></c:import>
	<div id="container_wrap">
		<c:import url="/admin/sidebar"></c:import>
		<div id="container">
			<div id="contentsPrint">
				<div class="admin_title">${title }</div>
				<!-- 보낸 메일함 -->
				<div class="mail_wrap">
					<table class="tbl1">
						<tbody>
							<tr><th>제목</th><td><c:out value="${sent.title}"/></td></tr>
							<tr><th>수신 대상</th><td><c:out value="${sent.receiver}"/></td></tr>
							<tr><th>요청 일시</th><td><fmt:formatDate value="${sent.wdate}" pattern="yyyy-MM-dd HH:mm:ss"/></td></tr>
							<tr><th>요청 상태</th><td>${sent.response ge 200 and sent.response lt 300 ? '접수' : (sent.response eq 0 ? '결과 미확인' : '실패')} (${sent.response})</td></tr>
						</tbody>
					</table>
					<div class="bt_wrap">
						<a href="<c:url value="/admin/members/mail/sent/list"/>" class="bt1 on">목록</a>
					</div>
				</div>
			</div>
		</div>
	</div>
	</div>
</body>
</html>