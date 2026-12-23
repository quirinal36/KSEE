<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="symp" tagdir="/WEB-INF/tags" %>
<html>
<head>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
<title>${title }</title>
<c:import url="/inc/head"></c:import>
<link rel="stylesheet" href="<c:url value='/resources/css/registration.css'/>">
<script defer src="<c:url value='/resources/js/registration.js'/>"></script>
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
				<div class="board_view symposium">
					<div class="board_view_title">
						<div class="title">
							<c:out value="${locale.language eq 'en' and not empty symposium.title_en ? symposium.title_en : symposium.title}"/>
						</div>
						<div class="file">${fn:length(posters) + fn:length(photos)}</div>
						<div class="view">${symposium.viewCnt }</div>
					</div>
					<c:if test="${empty detailList}">
						<dl class="symposium-info">
							<dt><spring:message code="symposium.dates"/></dt>
							<dd><c:out value="${symposium.startDate}"/> ~ <c:out value="${symposium.finishDate}"/></dd>
							<dt><spring:message code="symposium.place"/></dt>
							<dd><c:out value="${locale.language eq 'en' and not empty symposium.place_en ? symposium.place_en : symposium.place}"/></dd>
							<c:if test="${not empty posters}">
								<dt><spring:message code="symposium.attendant"/></dt>
								<dd><symp:registration event="${symposium}" compact="true"/></dd>
							</c:if>
						</dl>
					</c:if>
					<c:if test="${not empty posters}">
						<spring:message code="symposium.poster.open" var="posterOpen"/>
						<div class="symposium-posters">
							<c:forEach items="${posters}" var="poster" varStatus="sts">
								<c:url value="${poster.smallUrl}" var="posterSmall"/>
								<c:url value="${poster.largeUrl}" var="posterLarge"/>
								<c:set var="posterText" value="${locale.language eq 'en' and not empty poster.description_en ? poster.description_en : poster.description}"/>
								<c:if test="${empty posterText}">
									<c:set var="posterText" value="${locale.language eq 'en' and not empty symposium.title_en ? symposium.title_en : symposium.title} ${sts.count}"/>
								</c:if>
								<a href="${posterLarge}" target="_blank" rel="noopener">
									<img src="${posterSmall}" width="${poster.width}" height="${poster.height}" ${sts.first ? '' : 'loading="lazy"'} decoding="async"
										srcset="${posterSmall} ${poster.smallWidth}w<c:if test="${poster.width gt poster.smallWidth}">, ${posterLarge} ${poster.width}w</c:if>"
										sizes="(max-width: 800px) calc(100vw - 40px), (max-width: 1244px) 90vw, 1120px"
										alt="<c:out value='${posterText}. ${posterOpen}'/>">
								</a>
							</c:forEach>
						</div>
					</c:if>
					<c:if test="${not empty detailList}">
					<div class="board_view_tab">
						<div class="tab">
							<ul>
								<c:forEach items="${detailList }" var="item" varStatus="sts">
									<li>
										<a href="<c:url value="/symposium/${where}/view/${item.symposiumId }/${item.stype}"/>"
											<c:if test="${tab eq item.stype}">class="on"</c:if>>
											<spring:message code="symposium.type.${item.msgKey}" text="symposium.type.${item.msgKey}"></spring:message>
										</a>
									</li>
								</c:forEach>
							</ul>
						</div>
						
						<div class="cont">
							<c:forEach items="${detailList }" var="item" varStatus="sts">
								<c:if test="${tab eq item.stype}">
									<div class="detail_title">
										<strong><spring:message code="symposium.type.${item.msgKey}" text="symposium.type.${item.msgKey}"></spring:message></strong>
										<p></p>
									</div>
									<div class="detail_cont">
										<div>
											<c:forEach items="${photos }" var="photo">
												<img src="<c:url value="${photo.url }"/>" style="display: block; width: 100%; margin-bottom: 30px;" alt="${photo.name }">
											</c:forEach>
										</div>
										<div>
											${item.content }
										</div>
									</div>
								</c:if>
							</c:forEach>
						</div>
					</div>
					</c:if>
					<div class="bt_wrap">
						<symp:registration event="${symposium}" countdown="true"/>
						<a href="<c:url value="/symposium/${where }"/>" class="bt1"><spring:message code="board.list"/></a>
					</div>
				</div>
			</div>
		</div>
	</div>
	<c:import url="/inc/footer"></c:import>
</div>
</body>
</html>
