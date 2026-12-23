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
				<!-- 목록 -->
				<div class="admin_title">${title }</div>
				<div class="mail_wrap list">
					<table class="tbl1 td_center">
						<colgroup>
							<col width="10%">
							<col width="50%">
							<col width="15%">
							<col width="25%">
						</colgroup>
						<thead>
							<tr>
								<th>번호</th>
								<th>제목</th>
								<th>요청 상태</th>
								<th>발송일시</th>
							</tr>
						</thead>
						<tbody>
							<c:forEach items="${list}" var="item">
								<tr>
									<td>${item.id}</td>
									<td><a href="<c:url value="/admin/members/mail/sent/detail/${item.id}"/>"><c:out value="${empty item.title ? '(제목 없음)' : item.title}"/></a></td>
									<td>${item.response ge 200 and item.response lt 300 ? '접수' : (item.response eq 0 ? '결과 미확인' : '실패')}</td>
									<td><fmt:formatDate value="${item.wdate}" pattern="yyyy-MM-dd HH:mm"/></td>
								</tr>
							</c:forEach>
							<c:if test="${empty list}">
								<tr><td colspan="4">저장된 발송 기록이 없습니다.</td></tr>
							</c:if>
						</tbody>
					</table>
					<c:if test="${paging.finalPageNo gt 1}">
						<div class="page">
							<a href="?pageNo=${paging.prevPageNo}" class="bt prev">이전</a>
							<c:forEach begin="${paging.startPageNo}" end="${paging.endPageNo}" var="pageNum">
								<a href="?pageNo=${pageNum}" class="num ${pageNum eq paging.pageNo ? 'on' : ''}">${pageNum}</a>
							</c:forEach>
							<a href="?pageNo=${paging.nextPageNo}" class="bt next">다음</a>
						</div>
					</c:if>
					<p>메일 서비스의 접수 결과입니다. 실제 도착 여부는 수신함에서 확인할 수 있습니다.</p>
				</div>
			</div>
		</div>
	</div>
	</div>
</body>
</html>