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
			<form id="passwordForm" action="<c:url value="/member/newPwd/send"/>" method="POST">
				<div id="contentsPrint">
					<!-- 새 비밀번호 -->
					<div class="member member_form1">
						<div class="paper">
							<dl>
								<dt><spring:message code="member.new_password" text="member.new_password"></spring:message></dt>
								<dd>
									<input type="password" placeholder="<spring:message code="member.new_password" text="member.new_password"></spring:message>" class="ipt1" name="password">
									<p class="message six-letters"><spring:message code="member.new_pwd.over_six"/></p>
								</dd>
							</dl>
							<dl>
								<dt><spring:message code="member.confirm_password" text="member.confirm_password"></spring:message></dt>
								<dd>
									<input type="password" placeholder="<spring:message code="member.confirm_password" text="member.confirm_password"></spring:message>" class="ipt1" name="password_confirm">
									<p class="message error"><spring:message code="member.password_not_match" text="member.password_not_match"></spring:message></p>
									<p class="message confirm"><spring:message code="member.password_match" text="member.password_match"></spring:message></p>
								</dd>
							</dl>
							<input type="hidden" name="login" value="${user.login }"/>
							<input type="hidden" name="my-info-url" value="<c:url value="/member/myinfo"/>"/>
							<input type="submit" value="<spring:message code="member.change_password" text="member.change_password"></spring:message>" class="bt3" disabled>
						</div>
					</div>
				</div>
			</form>
		</div>
	</div>
	<c:import url="/inc/footer"></c:import>
</div>
</body>
</html>