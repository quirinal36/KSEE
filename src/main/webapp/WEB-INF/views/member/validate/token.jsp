<%@page contentType="text/html" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>${title }</title>
<c:import url="/inc/head"></c:import>
<script src="<c:url value="/resources/js/passwordForm.js"/>"></script>
</head>
<body>
<div id="wrap">
	<c:import url="/inc/header"></c:import>
	<div id="container_wrap">
		<div id="container">
			<div id="contentsTitle">
				<div>
					<h2><spring:message code="member.change_password" text="member.change_password"></spring:message></h2>
				</div>
			</div>
			
			<c:choose>
				<c:when test="${not empty user}">
					<form id="passwordForm" action="<c:url value="/member/newPwd/send/${user.id }"/>" method="POST">
						<div id="contentsPrint">
							<!-- 새 비밀번호 -->
							<div class="member member_form1">
								<div class="paper">
									<dl>
										<dt><spring:message code="member.new_pwd"/></dt>
										<dd>
											<input type="password" placeholder="<spring:message code="member.new_pwd"/>" class="ipt1" name="password">
											<p class="message six-letters"><spring:message code="member.new_pwd.over_six"/></p>
										</dd>
									</dl>
									<dl>
										<dt><spring:message code="member.new_pwd.confirm"/></dt>
										<dd>
											<input type="password" placeholder="<spring:message code="member.new_pwd.confirm.hint"/>" class="ipt1" name="password_confirm">
											<p class="message error"><spring:message code="member.password_not_match"/></p>
											<p class="message confirm"><spring:message code="member.password_match"/></p>
										</dd>
									</dl>
									<input type="hidden" name="resetToken" value="<c:out value="${resetToken}"/>"/>
									<input type="hidden" name="my-info-url" value="<c:url value="/member/login"/>"/>
									<input type="submit" value="<spring:message code="member.new_pwd.submit"/>" class="bt3" disabled>
								</div>
							</div>
						</div>
					</form>
				</c:when>
				<c:otherwise>
					<div id="contentsPrint">
						<spring:message code="member.new_pwd.expired_token"/>
					</div>
				</c:otherwise>
			</c:choose>
		</div>
	</div>
	<c:import url="/inc/footer"></c:import>
</div>
</body>
</html>