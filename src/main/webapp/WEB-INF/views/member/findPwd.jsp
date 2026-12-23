<%@page contentType="text/html" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>${title }</title>
<c:import url="/inc/head"></c:import>

<script type="text/javascript">
function sendEmail(button){
	$(button).removeClass("on");
	$(button).attr("disabled", true);
	
	var url = $("#requestResetForm").attr("action");
	var param = $("#requestResetForm").serialize();
	
	$.ajax({
		url : url,
		data: param,
		type: 'POST',
		dataType: 'json'
	}).done(function(json){
		$(".error").hide();
		
		if(json.result > 0){
			$("#result_msg p").text(json.msg);
			$("#requestResetForm").hide();
			$("#result_msg").show();
		}else if(json.result == 0){
			$(".email").show();
			$(".email").text(json.msg);
			
			$(button).addClass("on");
			$(button).attr("disabled", false);
		}else if(json.result < 0){
			$(".login").show();
			$(".login").text(json.msg);
			
			$(button).addClass("on");
			$(button).attr("disabled", false);
		}
	}).fail(function(){
		$(".email").text(jQuery.i18n.prop("member.find.password.failed")).show();
		$(button).addClass("on").prop("disabled", false);
	});
}
</script>
</head>
<body>
<div id="wrap">
	<c:import url="/inc/header"></c:import>
	<div id="container_wrap">
		<div id="container">
			<div id="contentsTitle">
				<div>
					<h2><spring:message code="member.find_password" text="member.find_password"></spring:message></h2>
				</div>
			</div>
			<div id="contentsPrint">
				<!-- 비밀번호 찾기 -->
				<div class="member member_form1">
					<div class="paper">
						<form id="requestResetForm" action="<c:url value="/member/findPwd/submit"/>" method="POST">
							<dl>
								<dt><spring:message code="member.id" text="member.id"></spring:message></dt>
								<dd>
									<input type="text" placeholder="<spring:message code="member.id" text="member.id"></spring:message>" class="ipt1" name="login">
									<p class="message error login"><spring:message code="member.enter_your_id" text="member.enter_your_id"></spring:message></p>
								</dd>
							</dl>
							<dl>
								<dt><spring:message code="member.email" text="member.email"></spring:message></dt>
								<dd>
									<input type="text" placeholder="<spring:message code="member.email" text="member.email"></spring:message>" class="ipt1" name="email">
									<p class="message error email"><spring:message code="member.enter_your_email" text="member.enter_your_email"></spring:message></p>
								</dd>
							</dl>
							
							<input type="button" value="<spring:message code="member.find_password" text="member.find_password"></spring:message>" class="bt3 on" onclick="javascript:sendEmail(this);">
						</form>
						<div class="result" id="result_msg">
							<p>
								${user.email }<br>
								<spring:message code="member.send_email" text="member.send_email"></spring:message><br>
								<spring:message code="member.send_email2" text="member.send_email2"></spring:message>
							</p>
							<p style="display:none;">
								메일 발송 횟수(10회) 초과로 인해 메일을 보낼 수 없습니다.<br>
								내일 다시 시도하시거나 관리자에게 문의하세요.
							</p>
							<div class="bt_wrap">
								<a href="<c:url value="/member/login"/>"><spring:message code="member.login" text="member.login"></spring:message></a>
							</div>
						</div>
					</div>
				</div>
			</div>
		</div>
	</div>
	<c:import url="/inc/footer"></c:import>
</div>
</body>
</html>