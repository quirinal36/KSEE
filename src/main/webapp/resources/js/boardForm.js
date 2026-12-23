var oEditors = [];

var sLang = "ko_KR";
nhn.husky.EZCreator.createInIFrame({
	oAppRef: oEditors,
	elPlaceHolder: "ir1",
	sSkinURI: "/seSkin",
	htParams : {
		bUseToolbar : true,				// 툴바 사용 여부 (true:사용/ false:사용하지 않음)
		bUseVerticalResizer : true,		// 입력창 크기 조절바 사용 여부 (true:사용/ false:사용하지 않음)
		bUseModeChanger : true,			// 모드 탭(Editor | HTML | TEXT) 사용 여부 (true:사용/ false:사용하지 않음)
		I18N_LOCALE : sLang
	}, //boolean
	fCreator: "createSEditor2"
});

$(function(){
	var form = $("#boardEdit, #boardWrite");
	var editing = form.is("#boardEdit");
	var saving = false;

	function attachmentIds(selector) {
		return $(selector).map(function(){ return this.value; }).get().join(",");
	}

	function saveBoard(){
		if (saving) return;
		if ($("#imageupload").fileupload("active") || $("#fileupload").fileupload("active")) {
			alert(jQuery.i18n.prop("board.edit.upload.wait"));
			return;
		}
		if (!oEditors.getById || !oEditors.getById.ir1 || !oEditors.getById.ir1.getContents) return;
		if (!editing && !confirm(jQuery.i18n.prop("board.submit_msg"))) return;
		oEditors.getById["ir1"].exec("UPDATE_CONTENTS_FIELD", []);
		var data = form.serializeArray();
		data.push({name: "pictures", value: attachmentIds("#picture_ul .bt_del_img")});
		data.push({name: "files", value: attachmentIds("#file_ul .bt_del_file")});

		function saveFailed() {
			saving = false;
			alert(jQuery.i18n.prop("board.edit.submit.failed"));
		}

		saving = true;
		$.ajax({
			url: form.attr("action"),
			data: data,
			type: "POST",
			dataType: "json"
		}).done(function(json){
			if (json.result > 0) {
				alert(jQuery.i18n.prop(editing ? "board.edit.submit.complete" : "board.write.submit.complete"));
				window.location.replace(editing ? $("#detailUrl").val() : form.find("[name=listUrl]").val());
			} else {
				saveFailed();
			}
		}).fail(saveFailed);
	}

	form.on("submit", function(event) {
		event.preventDefault();
		saveBoard();
	});
	form.find(".bt_wrap .bt1.on").on("click", function(event) {
		event.preventDefault();
		saveBoard();
	});
	form.on("click", ".bt_del_img, .bt_del_file", function(){
		if (saving) return;
		// 기존 항목만 저장 시 삭제한다. 새로 올린 항목은 전송 목록에서 빼면 된다.
		var field = $(this).data("remove");
		if (field) {
			$("<input>", {type: "hidden", name: field, value: this.value}).appendTo(this.form);
		}
		$(this).closest("li").remove();
	});

	function uploadFailed(){
		alert(jQuery.i18n.prop("board.edit.upload.failed"));
	}

	function bindUpload(input, dropZone, onUploaded) {
		$(input).fileupload({
			dropZone: $(dropZone),
			formData: [],
			dataType: "json",
			submit: function(){ return !saving; },
			fail: uploadFailed,
			progressall: function(event, data){
				var progress = data.loaded === data.total ? 0 : data.loaded / data.total * 100;
				$(dropZone).find(".progress-bar").css("width", progress + "%");
			},
			done: function(e, data){
				var result = data.result;
				if (!result || !result.result || !result.file || !result.file.id) {
					uploadFailed();
					return;
				}
				onUploaded(result.file);
			}
		});
	}

	bindUpload("#imageupload", ".board_write_img", function(file){
		$("<li>").css("background-image", "url(" + file.url + ")")
			.append($("<input>", {type: "button", title: "삭제", "class": "bt_del_img", value: file.id}))
			.appendTo("#picture_ul");
	});
	bindUpload("#fileupload", ".board_write_file", function(file){
		$("<li>").append($("<span>").text(file.name))
			.append($("<input>", {type: "button", title: "삭제", "class": "bt_del_file", value: file.id}))
			.appendTo("#file_ul");
	});
});
