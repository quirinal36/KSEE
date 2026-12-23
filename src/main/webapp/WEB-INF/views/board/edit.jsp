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
				<form id="boardEdit" action="<c:url value="/board/editBoard"/>" method="post">
					<input type="hidden" name="id" value="${board.id}"/>
					<input type="hidden" id="detailUrl" value="<c:url value="${detailUrl}"/>"/>
					<div class="board_write" style="margin-top:60px;">
						<div class="board_write_title">
							<div class="title"><spring:message code="board.title"/></div>
							<div class="title_ipt">
								<input type="text" placeholder="<spring:message code="board.title"/>" name="title" autocomplete="off" value="<c:out value="${board.title}"/>">
							</div>
							<div class="writer"><spring:message code="board.user"/></div>
							<div class="writer_ipt"><input type="text" placeholder="<spring:message code="board.user"/>" value="${board.writerName }" readonly autocomplete="off"></div>
						</div>
						
						<div class="board_write_title en">
							<div class="title"><spring:message code="board.title" text="board.title"></spring:message>(en)</div>
							<div class="title_ipt">
								<input type="text" placeholder="title" name="title_en" autocomplete="off" value="<c:out value="${board.title_en}"/>">
							</div>
						</div>
						
						<div class="board_write_cont">
							<textarea name="content" id="ir1" rows="10" style="width:100%; height:412px; display:none;"><c:out value="${board.content}"/></textarea>
						</div>
						<div class="board_write_img">
							<dl>
								<dt><spring:message code="board.image"/></dt>
								<dd>
									<!-- 사진 목록 -->
									<ul id="picture_ul">
										<c:forEach items="${photoList }" var="item">
											<li style="background-image: url(<c:url value="/picture/${item.id}"/>);">
												<input type="button" title="삭제" class="bt_del_img" value="${item.id}" data-remove="removedPictures">
											</li>
										</c:forEach>
									</ul>
									<!-- 첨부하기 버튼 -->
									<input id="imageupload" type="file" name="files[]" 
										accept="image/*" data-url="<c:url value="/upload/image"/>" multiple>
								</dd>
							</dl>
						</div>
						<div class="board_write_file">
							<dl>
								<dt><spring:message code="board.attachment"/></dt>
								<dd>
									<!-- 첨부파일 목록 -->
									<ul id="file_ul">
										<c:forEach items="${fileList }" var="item">
											<li>
												<span><c:out value="${item.name}"/></span>
												<input type="button" title="삭제" class="bt_del_file" value="${item.id}" data-remove="removedFiles">
											</li>
										</c:forEach>
									</ul>
									<input id="fileupload" type="file" name="files[]" 
										data-url="<c:url value="/upload/file"/>" multiple>
								</dd>
							</dl>
						</div>
						<div class="bt_wrap">
							<a href="#" class="bt1 on"><spring:message code="board.submit"/></a>
							<a href="<c:url value="${detailUrl}"/>" class="bt1"><spring:message code="board.cancel"/></a>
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