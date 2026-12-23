<%@page contentType="text/html" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<html>
<head>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<title>${title }</title>
	<c:import url="/inc/head_admin"></c:import>
	<style>
		#poster_edit > p { margin: 10px 0; font-size: 14px; }
		#poster_list > li { display: flex; gap: 20px; align-items: center; padding: 15px 0; border-bottom: 1px solid #ddd; }
		#poster_list .poster_no { width: 20px; text-align: center; }
		#poster_list img { width: 110px; height: 155px; object-fit: contain; background: #eee; }
		#poster_list .poster_text { flex: 1; }
		#poster_list .poster_text label { display: block; margin-bottom: 8px; font-size: 14px; }
		#poster_list .poster_text input { display: block; width: 100%; margin-top: 4px; }
		#poster_edit button, .poster_file { display: inline-block; padding: 8px 12px; border: 1px solid #aaa; background: #fff; font-size: 14px; cursor: pointer; }
		#poster_edit button:disabled { opacity: .35; cursor: default; }
		.poster_file input { position: absolute; width: 1px; height: 1px; opacity: 0; }
		.poster_file:focus-within, #poster_edit button:focus-visible { outline: 3px solid #325cb2; outline-offset: 2px; }
	</style>
	<script type="text/javascript" src="https://cdn.jsdelivr.net/momentjs/latest/moment.min.js"></script>
	<script type="text/javascript" src="https://cdn.jsdelivr.net/npm/daterangepicker/daterangepicker.min.js"></script>
	<script type="text/javascript" src="<c:url value="/resources/js/symposium.js"/>"></script>
	<script type="text/javascript" src="<c:url value="/resources/js/posterForm.js"/>"></script>
	<link rel="stylesheet" type="text/css" href="https://cdn.jsdelivr.net/npm/daterangepicker/daterangepicker.css" />
	<script type="text/javascript">
	$(document).ready(function(){
		var options = {
				"opens": 'left',
				"autoApply": true,
				 "minYear": 2019,
				 "locale": {
				        "format": "YYYY-MM-DD",
				        "separator": " - ",
				        "customRangeLabel": "Custom",
				        "weekLabel": "W",
				        "daysOfWeek": [
				            "일",
				            "월",
				            "화",
				            "수",
				            "목",
				            "금",
				            "토"
				        ],
				        "monthNames": [
				            "1월",
				            "2월",
				            "3월",
				            "4월",
				            "5월",
				            "6월",
				            "7월",
				            "8월",
				            "9월",
				            "10월",
				            "11월",
				            "12월"
				        ]
				 }
			};
		
		function bindPeriod(button, startField, endField) {
			var fields = $(button).closest(".date_chk");
			var start = fields.find("input[name='" + startField + "']");
			var end = fields.find("input[name='" + endField + "']");
			var settings = $.extend(true, {}, options);
			if (start.val() && end.val()) {
				settings.startDate = start.val();
				settings.endDate = end.val();
			}
			$(button).daterangepicker(settings).on("apply.daterangepicker", function(event, picker) {
				start.val(picker.startDate.format("YYYY-MM-DD"));
				end.val(picker.endDate.format("YYYY-MM-DD"));
				fields.find("input[name='period']").val(start.val() + " ~ " + end.val());
			});
		}
		bindPeriod("#symposium_date_btn", "startDate", "finishDate");
		bindPeriod("#apply_date_btn", "applyStart", "applyFinish");
	});
	
	function deleteSymposium(){
		var url = $("input[name='deleteUrl']").val();
		if(confirm("삭제하시겠습니까?")){
			$.ajax({
				url : url,
				dataType: 'json',
				type : 'POST'
			}).done(function(json){
				if(json.result> 0){
					alert("삭제되었습니다.");
					history.go(-1);
				}
			});
		}
	}
	
	function updateSymposium(){
		if (!posterForm.ready()) return;
		var url = $("input[name='updateUrl']").val();
		if(confirm("수정하시겠습니까?")){
			var param = $("#symposiumForm").serialize();
			$.ajax({
				url : url,
				data : param,
				dataType: 'json',
				type : 'POST'
			}).done(function(json){
				if(json.result> 0){
					alert("완료되었습니다.");
					history.go(-1);
				}else{
					alert(json.msg);
				}
			}).fail(function(){
				alert("학술대회를 수정하지 못했습니다. 다시 시도해 주세요.");
			});
		}
	}
	</script>
</head>
<body>
	<div id="wrap">
	<c:import url="/inc/header_admin"></c:import>
	<div id="container_wrap">
		<c:import url="/admin/sidebar"></c:import>
		<div id="container">
			<div id="contentsPrint">
				<div class="admin_title">학술대회 등록</div>
				
				<form id="symposiumForm" action="<c:url value="/admin/${where }/write"/>" method="POST">
					<input type="hidden" name="listUrl" value="${listUrl }"/>
					<table class="tbl1">
						<colgroup>
							<col width="15%">
							<col width="35%">
							<col width="15%">
							<col width="35%">
						</colgroup>
						<tbody>
							<tr>
								<th>행사명</th>
								<td>
									<input type="text" placeholder="행사명 입력" class="w90 ipt2" name="title" value="<c:out value='${symposium.title}'/>">
								</td>
								<th>장소</th>
								<td>
									<input type="text" placeholder="장소 입력" class="w90 ipt2" name="place" value="<c:out value='${symposium.place}'/>">
								</td>
							</tr>
							<tr>
								<th>행사명(영문)</th>
								<td>
									<input type="text" placeholder="행사명 입력" class="w90 ipt2" name="title_en" value="<c:out value='${symposium.title_en}'/>">
								</td>
								<th>장소(영문)</th>
								<td>
									<input type="text" placeholder="장소 입력" class="w90 ipt2" name="place_en" value="<c:out value='${symposium.place_en}'/>">
								</td>
							</tr>
							<tr>
								<th>행사기간</th>
								<td>
									<div class="date_chk date_chk_symposium">
										<input type="hidden" value="${symposium.startDate }" name="startDate"/>
										<input type="hidden" value="${symposium.finishDate }" name="finishDate"/>
										<input type="text" value="${symposium.startDate } ~ ${symposium.finishDate }" class="ipt_date" name="period" readonly>
										<input type="button" value="날짜 선택" class="bt_date_chk" id="symposium_date_btn">
									</div>
								</td>
								<th>접수기간</th>
								<td>
									<div class="date_chk date_chk_apply">
										<input type="hidden" value="${symposium.applyStart }" name="applyStart"/>
										<input type="hidden" value="${symposium.applyFinish }" name="applyFinish"/>
										<input type="text" value="${symposium.applyStart } ~ ${symposium.applyFinish }" class="ipt_date" name="period" readonly>
										<input type="button" value="날짜 선택" class="bt_date_chk" id="apply_date_btn">
									</div>
								</td>
							</tr>
						</tbody>
					</table>
					<p>접수 시작일 00시부터 종료일 다음 날 00시 전까지 신청할 수 있습니다. 한국 시간 기준입니다.</p>
					<div class="admin_title" id="posters">포스터 이미지</div>
					<div id="poster_edit" data-upload="<c:url value="/admin/symposium/poster"/>" data-context="${pageContext.request.contextPath}">
						<input type="hidden" name="postersSubmitted" value="true"/>
						<p>상세 페이지에 아래 순서대로 표시됩니다. 국문과 영문 화면에 같은 이미지를 사용합니다. RGB 색상의 JPG, PNG 파일을 올려 주세요.</p>
						<ul id="poster_list">
							<c:forEach items="${posters }" var="poster">
								<li>
									<span class="poster_no"></span>
									<input type="hidden" data-field="name" value="<c:out value="${poster.name }"/>">
									<img src="<c:url value="${poster.smallUrl }"/>" alt="">
									<div class="poster_text">
										<label>이미지 설명 (화면 낭독기용)<input type="text" class="ipt2" data-field="description" maxlength="300" value="<c:out value="${poster.description }"/>"></label>
										<label>이미지 설명 (영문)<input type="text" class="ipt2" data-field="description_en" maxlength="300" value="<c:out value="${poster.description_en }"/>"></label>
									</div>
									<div>
										<label class="poster_file">교체<input type="file" class="poster_replace" accept="image/jpeg,image/png"></label>
										<button type="button" data-move="up" aria-label="위로">▲</button>
										<button type="button" data-move="down" aria-label="아래로">▼</button>
										<button type="button" class="poster_delete">삭제</button>
									</div>
								</li>
							</c:forEach>
						</ul>
						<p id="poster_empty">등록된 이미지가 없습니다.</p>
						<p>
							<label class="poster_file">이미지 추가<input type="file" id="poster_add" accept="image/jpeg,image/png" multiple></label>
							<span id="poster_status" role="status"></span>
						</p>
					</div>
					<script type="text/template" id="poster_template">
						<li>
							<span class="poster_no"></span>
							<input type="hidden" data-field="name">
							<img alt="">
							<div class="poster_text">
								<label>이미지 설명 (화면 낭독기용)<input type="text" class="ipt2" data-field="description" maxlength="300"></label>
								<label>이미지 설명 (영문)<input type="text" class="ipt2" data-field="description_en" maxlength="300"></label>
							</div>
							<div>
								<label class="poster_file">교체<input type="file" class="poster_replace" accept="image/jpeg,image/png"></label>
								<button type="button" data-move="up" aria-label="위로">▲</button>
								<button type="button" data-move="down" aria-label="아래로">▼</button>
								<button type="button" class="poster_delete">삭제</button>
							</div>
						</li>
					</script>
					<div class="bt_wrap mb-60">
						<c:if test="${empty symposium }">
							<a href="#:;" class="bt1 on" onclick="javascript:registSymposium();">등록</a>
							<a href="#" onclick="history.back();" class="bt1">취소</a>
						</c:if>
						<c:if test="${not empty symposium }">
							<input type="hidden" name="deleteUrl" value="<c:url value="/admin/symposium/delete/${symposium.id }"/>"/>
							<input type="hidden" name="updateUrl" value="<c:url value="/admin/symposium/update/${symposium.id }"/>"/>
							<input type="hidden" name="id" value="${symposium.id }"/>
							<a href="#:;" class="bt1 on" onclick="javascript:updateSymposium();">수정</a>
							<a href="#:;" class="bt1" onclick="javascript:deleteSymposium();">삭제</a>
						</c:if>
					</div>
				</form>
			</div>
		</div>
	</div>
</div>
</body>
</html>