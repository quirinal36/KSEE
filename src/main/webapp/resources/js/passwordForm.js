$(function () {
	var form = $("#passwordForm");
	if (!form.length) return;
	var password = form.find("[name=password]");
	var repeat = form.find("[name=password_confirm]");
	var button = form.find(".bt3");
	var saving = false;

	function validate() {
		var longEnough = password.val().length >= 6;
		var matches = longEnough && password.val() === repeat.val();
		form.find(".six-letters").toggle(!longEnough && password.val().length > 0);
		form.find(".error").toggle(longEnough && !matches && repeat.val().length > 0);
		form.find(".confirm").toggle(matches);
		button.toggleClass("on", matches && !saving).prop("disabled", !matches || saving);
		return matches;
	}

	password.add(repeat).on("input change", validate);
	validate();
	form.on("submit", function (event) {
		event.preventDefault();
		if (saving || !validate()) return;
		saving = true;
		validate();
		function failed(message) {
			saving = false;
			validate();
			alert(message || jQuery.i18n.prop("member.new_pwd.failed"));
		}
		$.post(form.attr("action"), form.serialize(), null, "json").done(function (json) {
			if (!(json.result > 0)) return failed(json.message);
			alert(jQuery.i18n.prop("member.change_pwd.complete"));
			location.replace(form.find("[name=my-info-url]").val());
		}).fail(function () { failed(); });
	});
});
