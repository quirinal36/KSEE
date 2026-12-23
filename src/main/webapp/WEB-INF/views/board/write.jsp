<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<c:set var="baseUrl" value="${pageContext.request.contextPath}"></c:set>
<!doctype html>
<html>
<head>
	<c:import url="/inc/head"></c:import>
	<link href="<c:url value="/resources/css/dropzone.css"/>" type="text/css" rel="stylesheet" />
	<link rel="stylesheet" href="<c:url value="/resources/css/css.css"/>">
	<script type="text/javascript" src="<c:url value="/resources/js/service/HuskyEZCreator.js"/>" charset="utf-8"></script>
	
	<script type="text/javascript">
	$(document).ready(function(){
		var isLoginUrl = $("input[name='isLoginUrl']").val();
		var loginUrl = $("input[name='loginUrl']").val();
		var redirectUrl = $("input[name='currentUrl']").val();
		$.ajax({
			url : isLoginUrl,
			type: "GET",
			dataType: 'json'
		}).done(function(json){
			if(!json.result){
				alert("로그인해주세요.");
				window.location.replace(loginUrl +"?loginRedirect=" + encodeURIComponent(redirectUrl));
			}
		});
	});
	
	</script>
</head>
<body>
<div id="wrap">
	<c:import url="/inc/header"></c:import>
	<div class="container_wrap">
		<div class="container">
			<c:import url="/inc/lnb_wrap">
				<c:param name="id">${curMenu.id }</c:param>
			</c:import>
			<c:import url="/inc/contentsTitle">
				<c:param name="id">${curMenu.id }</c:param>
			</c:import>
			<div id="contentsPrint">
				<form id="boardWrite" action="<c:url value="/board/insertBoard"/>" method="post">
					<input type="hidden" name="boardType" value="${boardType }"/>
					<input type="hidden" name="isLoginUrl" value="<c:url value="${authUrl }"/>"/>
					<input type="hidden" name="loginUrl" value="<c:url value="/member/login"/>"/>
					<input type="hidden" name="currentUrl" value="${current }"/>
					<input type="hidden" name="listUrl" value="${listUrl }"/>
					
					<div class="board_write" style="margin-top:60px;">
						<div class="board_write_title">
							<div class="title"><spring:message code="board.title" text="board.title"></spring:message></div>
							<div class="title_ipt">
								<input type="text" placeholder="<spring:message code="board.title" text="board.title"></spring:message>" name="title" autocomplete="off" >
							</div>
							<div class="writer"><spring:message code="board.user" text="board.user"></spring:message></div>
							<div class="writer_ipt"><input type="text" placeholder="<spring:message code="board.user" text="board.user"></spring:message>" value="${user.username }" readonly autocomplete="off"></div>
						</div>
						<div class="board_write_title en">
							<div class="title"><spring:message code="board.title" text="board.title"></spring:message>(en)</div>
							<div class="title_ipt">
								<input type="text" placeholder="title" name="title_en" autocomplete="off" >
							</div>
						</div>
						<div class="board_write_cont">
							<textarea name="content" id="ir1" rows="10" style="width:100%; height:412px; display:none;"></textarea>	                        
						</div>
						<div class="board_write_img" id="dropzone-img">
							<dl>
								<dt><spring:message code="board.image" text="board.image"></spring:message></dt>
								<dd>
									<!-- 사진 목록 -->
									<ul id="picture_ul">
									</ul>
									<!-- 첨부하기 버튼 -->
									<input id="imageupload" type="file" name="files[]" 
										accept="image/*" data-url="<c:url value="/upload/image"/>" multiple>
								    <div id="progress_img" role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="0">
								        <div class="progress-bar" style="width: 0%;" ></div>
								    </div>
								</dd>
							</dl>
						</div>
						<div class="board_write_file" id="dropzone-file">
							<dl>
								<dt><spring:message code="board.attachment" text="board.attachment"></spring:message></dt>
								<dd>
									<!-- 첨부파일 목록 -->
									<ul id = "file_ul">
									</ul>
									<input id="fileupload" type="file" name="files[]" 
										data-url="<c:url value="/upload/file"/>" multiple>
								    <div id="progress_file">
								        <div class="progress-bar" style="width: 0%;"></div>
								    </div>
								</dd>
							</dl>
						</div>
						<div class="bt_wrap">
							<a href="#" class="bt1 on"><spring:message code="board.submit" text="board.submit"></spring:message></a>
							<a href="#:;" onClick="history.back();" class="bt1"><spring:message code="board.cancel" text="board.cancel"></spring:message></a>
						</div>
					</div>
				</form>
			</div>
		</div>
	</div>
	<c:import url="/inc/footer"></c:import>
</div>
<script src="<c:url value="/resources/js/jquery.ui.widget.js"/>"></script>
<script src="<c:url value="/resources/js/jquery.iframe-transport.js"/>"></script>
<script src="<c:url value="/resources/js/jquery.fileupload.js"/>"></script>
<script src="<c:url value="/resources/js/bootstrap.min.js"/>"></script>
<script src="<c:url value="/resources/js/boardForm.js"/>"></script>
</body>
</html>