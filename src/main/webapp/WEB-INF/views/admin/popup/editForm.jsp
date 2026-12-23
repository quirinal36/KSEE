<%@page contentType="text/html" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>${title }</title>
<c:import url="/inc/head_admin"></c:import>
<script type="text/javascript" src="https://cdn.jsdelivr.net/momentjs/latest/moment.min.js"></script>
<script type="text/javascript" src="https://cdn.jsdelivr.net/npm/daterangepicker/daterangepicker.min.js"></script>
<link rel="stylesheet" type="text/css" href="https://cdn.jsdelivr.net/npm/daterangepicker/daterangepicker.css" />
<link rel="stylesheet" type="text/css" href="<c:url value="/resources/css/popup.css"/>"/>
<script src="<c:url value="/resources/js/jquery.ui.widget.js"/>"></script>
<script src="<c:url value="/resources/js/jquery.iframe-transport.js"/>"></script>
<script src="<c:url value="/resources/js/jquery.fileupload.js"/>"></script>
<script src="<c:url value="/resources/js/bootstrap.min.js"/>"></script>
<script src="<c:url value="/resources/js/popupForm.js"/>"></script>
</head>
<body>
	<div id="wrap">
	<c:import url="/inc/header_admin"></c:import>
	<div id="container_wrap">
		<c:import url="/admin/sidebar"></c:import>
		<div id="container">
			<div id="contentsPrint">
				<!-- 여기부터 팝업 수정화면 -->
				<div class="admin_title">팝업 수정</div>
				<form id="popupForm" action="<c:url value="/admin/popup/edit"/>" method="POST">
					<table class="tbl1">
						<colgroup>
							<col width="15%">
							<col width="35%">
							<col width="15%">
							<col width="35%">
						</colgroup>
						<tbody>
							<tr>
								<th>팝업 이름</th>
								<td>
									<input type="text" placeholder="팝업 이름 입력" class="w90 ipt2" name="popupTitle" value="<c:out value="${popup.popupTitle}"/>">
								</td>
								<th>등록기간</th>
								<td>
									<div class="date_chk">
										<input type="hidden" value="${popup.startDate }" name="startDate">
										<input type="hidden" value="${popup.finishDate }" name="finishDate">
										<input type="text" value="${popup.startDate } ~ ${popup.finishDate }" class="ipt_date" name="period" readonly="">
										<input type="button" value="${popup.startDate } - ${popup.finishDate }" class="bt_date_chk" id="symposium_date_btn">
									</div>
								</td>
							</tr>
							<tr>
								<th>URL</th>
								<td colspan="3">
									<input type="text" placeholder="url 을 입력하세요." class="ipt2 w90" name="link" value="<c:out value="${popup.link}"/>">
								</td>
							</tr>
							<tr>
								<th>국문사진</th>
								<td colspan="3" class="board_write_img popup_write_img" id="dropzone-img">
									<!-- 사진 목록 -->
									<ul>
										<c:if test="${not empty photo}">
											<li style="background-image: url(${photo.url});">
												<input type="button" title="삭제" class="bt_del_img" value="${photo.id }">
											</li>
										</c:if>
									</ul>
									<!-- 첨부하기 버튼 -->
									<input class="imageupload" type="file" name="files[]" accept="image/*" data-url="/upload/image">
								    <div role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="0">
								        <div class="progress-bar" style="width: 0%;"></div>
								    </div>
								</td>
							</tr>
							<tr>
								<th>영문사진</th>
								<td colspan="3" class="board_write_img popup_write_img" id="dropzone-img-en">
									<!-- 사진 목록 -->
									<ul>
										<c:if test="${not empty enPhoto}">
											<li style="background-image: url(${enPhoto.url});">
												<input type="button" title="삭제" class="bt_del_img" value="${enPhoto.id }">
											</li>
										</c:if>
									</ul>
									<!-- 첨부하기 버튼 -->
									<input class="imageupload" type="file" name="files[]" accept="image/*" data-url="/upload/image">
								    <div role="progressbar" aria-valuemin="0" aria-valuemax="100" aria-valuenow="0">
								        <div class="progress-bar" style="width: 0%;"></div>
								    </div>
								</td>
							</tr>
						</tbody>
					</table>
					<p class="popup_img_guide">팝업 이미지의 사이즈는 624*337이며, 좌우 여백 90px이 확보되어야 합니다.</p>
					
					<div class="bt_wrap">
						<a href="#" id="savePopup" class="bt1 on">수정</a>
						<a href="javascript:history.go(-1)" class="bt1">취소</a>
					</div>
					<input type="hidden" name="id" value="${popup.id }"/>
				</form>
			</div>
		</div>
	</div>
</div>
</body>
</html>