function pageGo(pageNum) {
	var url = new URL(window.location.href);
	url.searchParams.set("pageNo", Math.max(1, pageNum));
	window.location.assign(url.href);
}
function search(form) {
	form.submit();
}
function arangeList(sortBy) {
	var url = new URL(window.location.href);
	url.searchParams.set("sortBy", sortBy);
	url.searchParams.set("pageNo", 1);
	window.location.assign(url.href);
}
