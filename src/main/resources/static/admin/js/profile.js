$(function () {
	$('#profileForm').on('submit', function (event) {
		event.preventDefault();
		AdminTools.post('/admin/profile', { name: $('#profileName').val(), phone: $('#profilePhone').val(), email: $('#profileEmail').val() })
			.then(() => {
				$('.user-info .name').text($('#profileName').val().trim());
				$('.user-info .email').text($('#profileEmail').val().trim());
				AdminTools.toast('個人資料已更新');
			})
			.catch(AdminTools.fail);
	});

	$('#passwordForm').on('submit', function (event) {
		event.preventDefault();
		if ($('#newPassword').val() !== $('#confirmPassword').val()) {
			AdminTools.toast('兩次輸入的新密碼不一樣');
			return;
		}
		AdminTools.post('/admin/password', { current: $('#currentPassword').val(), password: $('#newPassword').val() })
			.then(() => {
				this.reset();
				AdminTools.toast('密碼已更新，下次登入請使用新密碼');
			})
			.catch(AdminTools.fail);
	});
});
