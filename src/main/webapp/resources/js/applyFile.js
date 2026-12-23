function delButtonClick(button) {
	$(button).closest("li").remove();
}

$(function() {
	$('#fileupload').fileupload({
		formData: [],
		dropZone: $('#dropzone-file'),
		dataType: 'json',
		singleFileUploads: false,
		add: function(e, data) {
			if ($(this).fileupload("active") || $("#submit").prop("disabled")) return;
			if (data.files.length !== 1) return alert(jQuery.i18n.prop("symposium.submit_form"));
			data.submit();
		},
		done: function(e, data) {
			var file = data.result && data.result.file;
			if (!file || !file.id || !(data.result.result > 0)) return alert(jQuery.i18n.prop("board.edit.upload.failed"));
			$("#speaker_chk1").prop("checked", true);
			var remove = $("<input>", {type: "button", "class": "bt_del_file", title: "삭제"}).val(file.id)
				.on("click", function(){ delButtonClick(this); });
			$("#file_ul").empty().append($("<li>").append($("<span>").text(file.name), remove));
		},
		fail: function() { alert(jQuery.i18n.prop("board.edit.upload.failed")); },
		progressall: function(e, data) {
			var percent = data.loaded === data.total ? 0 : data.loaded / data.total * 100;
			$("#progress_file .progress-bar").css("width", percent + "%");
		}
	});
});
