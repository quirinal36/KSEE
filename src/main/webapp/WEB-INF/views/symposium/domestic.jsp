<%@page contentType="text/html" pageEncoding="utf-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib prefix="su" uri="/WEB-INF/tlds/customTags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="symp" tagdir="/WEB-INF/tags" %>
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>${title }</title>
<c:import url="/inc/head"></c:import>
<link rel="stylesheet" href="<c:url value='/resources/css/registration.css'/>">
<script defer src="<c:url value='/resources/js/registration.js'/>"></script>
<script type="text/javascript" src="<c:url value="/resources/js/list.js"/>"></script>
<%-- 이미지에 인쇄된 일정이나 장소가 바뀌면 기존 DB 안내를 표시한다. --%>
<c:set var="winterArtwork" value="${not empty featured and where eq 'domestic' and locale.language eq 'ko'
		and featured.id eq 45 and (featured.registrationStatus eq 'UPCOMING' or featured.registrationStatus eq 'OPEN')
		and featured.title eq '제20회 한국효소공학연구회 동계심포지엄' and featured.place eq '제주 썬호텔 3층 더볼룸'
		and featured.startDate eq '2027-02-18' and featured.finishDate eq '2027-02-20'
		and featured.applyStart eq '2026-12-16' and featured.applyFinish eq '2027-01-31'}"/>
<c:if test="${winterArtwork}">
	<style>
		.symposium-poster { display: block; width: 90%; max-width: 1300px; margin: 24px auto 0; }
		.symposium-poster picture, .symposium-poster img { display: block; width: 100%; height: auto; }
		.symposium-poster:focus-visible { outline: 3px solid #325cb2; outline-offset: 4px; }
		.symposium-poster + .board_list_typeB.symposium { margin-top: 24px; }
		@media (max-width: 900px) {
			.symposium-poster { width: calc(100% - 40px); max-width: 624px; }
		}
	</style>
</c:if>
</head>
<body>
<div id="wrap">
	<c:import url="/inc/header"></c:import>
	<div id="container_wrap">
		<div id="container">
			<c:import url="/inc/lnb_wrap">
				<c:param name="id">${curMenu.id }</c:param>
			</c:import>
			<c:import url="/inc/contentsTitle">
				<c:param name="id">${curMenu.id }</c:param>
			</c:import>
			<div id="contentsPrint">
				<c:if test="${winterArtwork}">
					<c:set var="winterImages" value="${pageContext.request.contextPath}/resources/img/symposium/winter-2027"/>
					<a class="symposium-poster" href="<c:url value='/symposium/apply/${featured.id}'/>">
						<picture>
							<source media="(max-width: 900px)" width="624" height="337"
								srcset="${winterImages}/card.png 1x, ${winterImages}/card@2x.png 2x">
							<img width="1300" height="152" src="${winterImages}/banner.png"
								srcset="${winterImages}/banner.png 1x, ${winterImages}/banner@2x.png 2x"
								alt="제20회 한국효소공학연구회 동계심포지엄. 2027년 2월 18일~20일, 제주 썬호텔 3층 더볼룸. 사전등록은 한국 시간 2026년 12월 16일 00시부터 2027년 1월 31일까지. 사전등록 화면으로 이동">
						</picture>
					</a>
				</c:if>
				<c:if test="${not empty featured and not winterArtwork}">
					<section class="registration-banner">
						<div>
							<h2><a href="<c:url value='/symposium/${where}/view/${featured.id}'/>">
								<c:out value="${locale.language eq 'en' and not empty featured.title_en ? featured.title_en : featured.title}"/>
							</a></h2>
							<p><c:out value="${featured.startDate}"/> ~ <c:out value="${featured.finishDate}"/>
								· <c:out value="${locale.language eq 'en' and not empty featured.place_en ? featured.place_en : featured.place}"/></p>
						</div>
						<div class="registration-action">
							<symp:registration event="${featured}"/>
						</div>
					</section>
				</c:if>
				<div class="board_list board_list_typeB symposium">
					<ul class="list">
						<li class="head">
							<div class="num"><spring:message code="symposium.num"/></div>
							<div class="title"><spring:message code="symposium.name_of_event"/></div>
							<div class="period"><spring:message code="symposium.dates"/></div>
							<div class="place"><spring:message code="symposium.place"/></div>
							<div class="apply"><spring:message code="symposium.attendant"/></div>
						</li>
						<c:forEach items="${list }" var="item" varStatus="sts">
							<li>
								<div class="num">${paging.totalCount - (sts.index) - (paging.pageSize * (paging.pageNo-1))}</div>
								<div class="title">
									<a href="<c:url value="/symposium/${where }/view/${item.id }"/>">
										<c:out value="${locale.language eq 'en' and not empty item.title_en ? item.title_en : item.title}"/>
									</a>
								</div>
								<div class="period"><c:out value="${item.startDate}"/> ~ <c:out value="${item.finishDate}"/></div>
								<div class="place">
									<c:out value="${locale.language eq 'en' and not empty item.place_en ? item.place_en : item.place}"/>
								</div>
								<div class="apply">
									<symp:registration event="${item}" compact="true"/>
								</div>
							</li>
						</c:forEach>
					</ul>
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
				</div>
			</div>
		</div>
	</div>
	<c:import url="/inc/footer"></c:import>
</div>
</body>
</html>
