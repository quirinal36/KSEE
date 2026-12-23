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
var receiverKey = "ksee.admin.selectedRecipients";
var selected = new Set();
function storeRecipients() {
	try {
		sessionStorage.setItem(receiverKey, JSON.stringify({ids: Array.from(selected), expires: Date.now() + 3600000}));
	} catch (ignored) { /* Selection still works on the current page. */ }
}
$(function(){
	try {
		var saved = JSON.parse(sessionStorage.getItem(receiverKey));
		if (saved && saved.expires > Date.now()) selected = new Set(saved.ids);
	} catch (ignored) { /* Start with an empty selection. */ }
	var all = $("#chk0");
	var rows = $(".chk1").not(all);
	function refresh() {
		rows.each(function(){ this.checked = selected.has(this.value); });
		var count = rows.filter(":checked").length;
		all.prop("checked", count > 0 && count === rows.length);
		all.prop("indeterminate", count > 0 && count < rows.length);
		$("#recipientCount").text(selected.size);
	}
	function toggle(row, checked) {
		if (checked) selected.add(row.value);
		else selected.delete(row.value);
	}
	rows.on("change", function(){
		toggle(this, this.checked);
		storeRecipients();
		refresh();
	});
	all.on("change", function(){
		var checked = this.checked;
		rows.each(function(){ toggle(this, checked); });
		storeRecipients();
		refresh();
	});
	$("#clearRecipients").on("click", function(){
		selected.clear();
		storeRecipients();
		refresh();
	});
	refresh();
});

function downloadExcel(){
	window.location.replace("/admin/members/download/excel");
}
function sendMail(){
	if (!selected.size) return alert("메일을 받을 회원을 선택해 주세요.");
	if (confirm("선택한 " + selected.size + "명에게 보낼 메일을 작성하시겠습니까?")) {
		var ids = Array.from(selected).join(",");
		selected.clear();
		storeRecipients();
		window.location.assign("/admin/members/mail/write?ids=" + ids);
	}
}
function sendMailAll(){
	window.location.assign("/admin/members/mail/write");
}
function deleteUser(url){
	if (!confirm("이 회원을 삭제하시겠습니까?")) return;
	$.post(url, null, null, "json").done(function(result){
		if (result.result === 1) {
			selected.delete(url.split("/").pop());
			storeRecipients();
			alert("회원을 삭제했습니다.");
			window.location.reload();
		} else {
			alert("회원을 삭제하지 못했습니다.");
		}
	}).fail(function(){ alert("회원을 삭제하지 못했습니다."); });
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
				<!-- 회원 관리 -->
				<div class="board_list">
					<div class="admin_title">${title }</div>
					<div class="admin_search">
						<form action="<c:url value="${listUrl }"/>">
							<input type="text" name="query" placeholder="검색어를 입력하세요." value="<c:out value="${paging.query}"/>"/>

							<input type="hidden" name="sortBy" value="<c:out value="${paging.sortBy}"/>"/>
							<input type="button" value="검색" onclick="search(this.form);">
						</form>
					</div>
					<div class="search_result_message">
						<c:if test="${not empty paging.query }">
							<p><span>“<c:out value="${paging.query}"/>”</span></p>
						</c:if>
					</div>
					<table class="tbl1 td_center">
						<thead>
							<tr>
								<th>
									<input type="checkbox" id="chk0" class="chk1" value="0">
									<label for="chk0"></label>
								</th>
								<th><a href="javascript:arangeList('user_role')">회원구분</a></th>
								<th><a href="javascript:arangeList('username')">이름</a></th>
								<th><a href="javascript:arangeList('classification')">소속</a></th>
								<th><a href="javascript:arangeList('level')">직위</a></th>
								<th><a href="javascript:arangeList('email')">이메일</a></th>
								<th><a href="javascript:arangeList('mdate')">가입일</a></th>
								<th>삭제</th>
							</tr>
						</thead>
						<tbody>
							<c:forEach items="${members }" var="item" varStatus="sts">
								<tr>
									<td>
										<input type="checkbox" id="chk${sts.count }" class="chk1" value="${item.id }">
										<label for="chk${sts.count }"></label>
									</td>
									<td>${item.role_name_kr }</td>
									<td><a href="<c:url value="/admin/members/view/${item.id }"/>">${item.username }</a></td>
									<td>${item.classification }</td>
									<td>${item.level }</td>
									<td>${item.email }@${item.domain }</td>
									<td>
										<fmt:formatDate value="${item.mdate}" pattern="yyyy-MM-dd" />
									</td>
									<td>
										
										<a href="javascript:deleteUser('<c:url value="/admin/members/delete/${item.id }"/>');" class="bt1">삭제</a>
									</td>
								</tr>
							</c:forEach>
						</tbody>
					</table>
					<div class="page">
						<a href="javascript:pageGo(${paging.firstPageNo})" class="bt first">맨 처음 페이지로 가기</a>
						<a href="javascript:pageGo(${paging.prevPageNo})" class="bt prev">이전 페이지로 가기</a>
						<c:choose>
							<c:when test="${paging.finalPageNo eq 0}">
								<a href="javascript:pageGo(1)" class="num on">1</a>
							</c:when>
							<c:otherwise>
								<c:forEach begin="${paging.startPageNo }" end="${paging.endPageNo}" varStatus="loop">
									<a href="javascript:pageGo(${loop.current })" class="num <c:if test="${loop.current eq paging.pageNo }">on</c:if>">
									${loop.current }
									</a>
								</c:forEach>
							</c:otherwise>
						</c:choose>
						<a href="javascript:pageGo(${paging.nextPageNo})" class="bt next">다음 페이지로 가기</a>
						<a href="javascript:pageGo(${paging.finalPageNo})" class="bt last">마지막 페이지로 가기</a>
					</div>
					<div class="bt_wrap">
						<a href="javascript:sendMail();" class="bt1">선택회원 이메일 발송 (<span id="recipientCount">0</span>)</a>
						<button type="button" id="clearRecipients" class="bt1">선택 해제</button>
						<a href="javascript:sendMailAll();" class="bt1">일괄 이메일 발송 (기업회원 제외)</a>
						<a href="javascript:downloadExcel();" class="bt1">엑셀 저장 (기업회원 제외)</a>
					</div>
				</div>
			</div>
		</div>
	</div>
</div>
</body>
</html>