$(function () {
	var form = $("#popupForm");
	var pending = 0;
	var saving = false;
	var start = form.find("[name=startDate]");
	var finish = form.find("[name=finishDate]");
	var dateButton = $("#symposium_date_btn");

	function setDates(first, last) {
		start.val(first.format("YYYY-MM-DD"));
		finish.val(last.format("YYYY-MM-DD"));
		form.find("[name=period]").val(start.val() + " ~ " + finish.val());
	}
	if (dateButton.daterangepicker) {
		var options = {
			opens: "left", autoApply: true, minYear: 2019,
			locale: {
				format: "YYYY-MM-DD",
				daysOfWeek: ["일", "월", "화", "수", "목", "금", "토"],
				monthNames: ["1월", "2월", "3월", "4월", "5월", "6월", "7월", "8월", "9월", "10월", "11월", "12월"]
			}
		};
		if (start.val() && finish.val()) {
			options.startDate = start.val();
			options.endDate = finish.val();
		}
		dateButton.daterangepicker(options).on("apply.daterangepicker", function (event, picker) {
			setDates(picker.startDate, picker.endDate);
		});
	} else {
		// The date picker is loaded from a CDN. Keep the form usable offline.
		form.find(".date_chk").children().hide();
		start.add(finish).attr("type", "date").show();
	}

	function uploadFailed() {
		alert("사진을 올리지 못했습니다. 파일을 확인하고 다시 시도해 주세요.");
	}
	form.find("input[type=file]").each(function () {
		var zone = $(this).closest(".popup_write_img");
		$(this).fileupload({
			dropZone: zone,
			dataType: "json",
			formData: [],
			singleFileUploads: false,
			add: function (event, data) {
				if (saving || zone.data("busy")) return;
				if (data.files.length !== 1) return alert("사진은 한 장씩 선택해 주세요.");
				zone.data("busy", true);
				pending++;
				data.submit();
			},
			done: function (event, data) {
				var file = data.result && data.result.file;
				if (!file || !file.id || !file.url || !(data.result.result > 0)) return uploadFailed();
				var remove = $("<input>", {type: "button", title: "삭제", "class": "bt_del_img"}).val(file.id);
				zone.find("ul").empty().append($("<li>").css("background-image", "url(" + file.url + ")").append(remove));
			},
			fail: uploadFailed,
			progressall: function (event, data) {
				zone.find(".progress-bar").css("width", 100 * data.loaded / data.total + "%");
			},
			always: function () {
				pending--;
				zone.data("busy", false).find(".progress-bar").css("width", 0);
			}
		});
	});
	form.on("click", ".bt_del_img", function () {
		if (!saving && confirm("이 사진을 팝업에서 제외하시겠습니까?")) $(this).closest("li").remove();
	});
	$("#savePopup").on("click", function (event) {
		event.preventDefault();
		form.trigger("submit");
	});
	form.on("submit", function (event) {
		event.preventDefault();
		if (saving) return;
		if (pending) return alert("사진 업로드가 끝난 후 저장해 주세요.");
		if (!start.val() || !finish.val() || finish.val() < start.val()) return alert("등록기간을 확인해 주세요.");
		var ko = $("#dropzone-img .bt_del_img").val();
		var en = $("#dropzone-img-en .bt_del_img").val();
		if (!ko && !en) return alert("팝업 사진을 선택해 주세요.");
		if (!confirm("저장하시겠습니까?")) return;
		saving = true;
		var fields = form.serializeArray();
		// A single image is shared by the two languages.
		fields.push({name: "fileId", value: ko || en}, {name: "enFileId", value: en || ko});
		$.post(form.attr("action"), fields, null, "json").done(function (json) {
			if (json.result > 0) {
				window.location.replace(form.attr("action").replace(/[^/]+$/, ""));
			} else {
				saving = false;
				alert(json.msg || "팝업을 저장하지 못했습니다.");
			}
		}).fail(function () {
			saving = false;
			alert("팝업을 저장하지 못했습니다. 다시 시도해 주세요.");
		});
	});
});
