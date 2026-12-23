// Poster list in the symposium edit form. Each row is submitted as posters[n].*
var posterForm = (function() {
	var uploading = 0;

	function renumber() {
		var rows = $("#poster_list > li");
		rows.each(function(index) {
			$(this).find("[data-field]").each(function() {
				this.name = "posters[" + index + "]." + $(this).data("field");
			});
			$(this).find(".poster_no").text(index + 1);
			$(this).find("[data-move=up]").prop("disabled", index === 0);
			$(this).find("[data-move=down]").prop("disabled", index === rows.length - 1);
		});
		$("#poster_empty").toggle(rows.length === 0);
	}

	function upload(file, done) {
		var data = new FormData();
		data.append("file", file);
		uploading++;
		$("#poster_status").text("이미지를 올리는 중입니다.");
		$.ajax({
			url: $("#poster_edit").data("upload"),
			type: "POST",
			data: data,
			processData: false,
			contentType: false,
			dataType: "json"
		}).done(function(json) {
			if (json.result > 0) done(json);
			else alert(file.name + "\n" + json.msg);
		}).fail(function() {
			alert(file.name + "\n이미지를 올리지 못했습니다. 로그인 상태를 확인하고 다시 시도해 주세요.");
		}).always(function() {
			uploading--;
			if (!uploading) $("#poster_status").text("저장해야 사이트에 반영됩니다.");
		});
	}

	function show(row, json) {
		row.find("[data-field=name]").val(json.name);
		row.find("img").attr("src", $("#poster_edit").data("context") + json.url);
	}

	$(function() {
		var list = $("#poster_list");
		if (!list.length) return;

		$("#poster_add").on("change", function() {
			$.each($.makeArray(this.files), function(i, file) {
				// Reserve the place now so uploads that finish out of order keep the chosen order.
				var marker = $(document.createComment("poster")).appendTo(list);
				upload(file, function(json) {
					var row = $($.trim($("#poster_template").html()));
					show(row, json);
					marker.replaceWith(row);
					renumber();
				});
			});
			this.value = "";
		});
		list.on("change", ".poster_replace", function() {
			var row = $(this).closest("li");
			if (this.files[0]) upload(this.files[0], function(json) { show(row, json); });
			this.value = "";
		});
		list.on("click", "[data-move]", function() {
			var row = $(this).closest("li");
			if ($(this).data("move") === "up") row.prevAll("li").first().before(row);
			else row.nextAll("li").first().after(row);
			renumber();
		});
		list.on("click", ".poster_delete", function() {
			$(this).closest("li").remove();
			renumber();
			$("#poster_status").text("저장해야 사이트에 반영됩니다.");
		});
		renumber();
	});

	return {
		ready: function() {
			if (uploading) alert("이미지를 모두 올린 후 저장해 주세요.");
			return !uploading;
		}
	};
})();
