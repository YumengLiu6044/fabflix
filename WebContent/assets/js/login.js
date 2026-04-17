// Toggle password visibility
const visibilityButton = jQuery("#hide-password-button");
const visibilityIcon = visibilityButton.find("i");

visibilityButton.on("click", () => {
	const isVisible = visibilityIcon.hasClass("bi-eye");

	$("#password").attr("type", isVisible ? "password" : "text");

	visibilityIcon.toggleClass("bi-eye", !isVisible);
	visibilityIcon.toggleClass("bi-eye-slash", isVisible);
});

// Handle form submission
const loginForm = $("#login-form");
loginForm.submit(function (e) {
	e.preventDefault();

	$.ajax({
		type: "POST",
		url: "../api/login",
		data: loginForm.serialize(),
		success: function (_) {
			window.location = "./index.html";
		},
		error: function (resp) {
			const errorElement = $('#login-error-message');
			const messageElement = $('#login-error-message-body');

			errorElement.removeClass('hidden');
			errorElement.addClass('flex');

			messageElement.text(resp.responseJSON.message);
			grecaptcha.reset();
		},
	});

});
