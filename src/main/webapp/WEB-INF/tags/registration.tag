<%@ tag pageEncoding="UTF-8" body-content="empty" trimDirectiveWhitespaces="true" %>
<%@ attribute name="event" required="true" type="www.ksee.kr.vo.Symposium" %>
<%@ attribute name="compact" type="java.lang.Boolean" %>
<%@ attribute name="countdown" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<c:if test="${not compact and event.registrationStatus ne 'UNAVAILABLE'}">
	<p class="registration-period">
		<spring:message code="symposium.apply.period"/>
		<strong><c:out value="${event.applyStart}"/> ~ <c:out value="${event.applyFinish}"/></strong>
		(<spring:message code="symposium.apply.timezone"/>)
	</p>
</c:if>
<c:choose>
	<c:when test="${event.registrationStatus eq 'OPEN'}">
		<a href="<c:url value='/symposium/apply/${event.id}'/>" class="${compact ? 'bt2' : 'bt1'} on">
			<spring:message code="symposium.apply.open"/>
		</a>
	</c:when>
	<c:when test="${event.registrationStatus eq 'UPCOMING' and (compact or countdown)}">
		<jsp:useBean id="registrationNow" class="java.util.Date" scope="request"/>
		<fmt:parseDate value="${event.applyStart}" pattern="yyyy-MM-dd" timeZone="Asia/Seoul" var="opensAt"/>
		<spring:message code="symposium.apply.datePattern" var="datePattern"/>
		<fmt:formatDate value="${opensAt}" pattern="${datePattern}" timeZone="Asia/Seoul" var="openDate"/>
		<spring:message code="symposium.apply.upcoming" var="upcomingLabel"/>
		<c:set var="tipId" value="registration-tip-${event.id}-${compact ? 'compact' : 'full'}"/>
		<span class="registration-wait" tabindex="0" role="group" aria-label="${upcomingLabel}"
			aria-describedby="${tipId}" data-open-ms="${opensAt.time}" data-server-ms="${registrationNow.time}">
			<button type="button" disabled>
				<svg width="15" height="15" viewBox="0 0 20 20" fill="none" stroke="currentColor"
					stroke-width="1.65" stroke-linecap="round" aria-hidden="true">
					<circle cx="10" cy="10" r="8"/><path d="M10 5.5V10l3 2"/>
				</svg>
				${upcomingLabel}
			</button>
			<span class="registration-tip" id="${tipId}" role="tooltip">
				<span class="registration-tip-content">
					<span><spring:message code="symposium.apply.starts" arguments="${openDate}" argumentSeparator="|"/></span>
					<span class="registration-timer" role="timer" aria-live="off"></span>
					<span class="registration-zone"><spring:message code="symposium.apply.midnight"/></span>
				</span>
			</span>
		</span>
	</c:when>
	<c:when test="${event.registrationStatus eq 'UPCOMING'}">
		<span class="registration-status upcoming"><spring:message code="symposium.apply.msg.ready" arguments="${event.applyStart}"/></span>
	</c:when>
	<c:when test="${event.registrationStatus eq 'CLOSED'}">
		<span class="registration-status">
			<spring:message code="${compact ? 'symposium.apply.closed' : 'symposium.apply.msg.expired'}"/>
		</span>
	</c:when>
	<c:otherwise>
		<span class="registration-status">
			<spring:message code="${compact ? 'symposium.apply.unavailable' : 'symposium.apply.msg.unavailable'}"/>
		</span>
	</c:otherwise>
</c:choose>
