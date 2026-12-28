$(function () {
	new Vue({
		el: '#login',
		data: {
			memEmail: '',
			memPassword: '',
			passwordType: 'password'
		},
		methods: {
			login() {
				axios.post('/front/login', {
					memEmail: this.memEmail,
					memPassword: this.memPassword
				})
				.then(response => {
					if (response.data.STATUS == "N") {
						this.warning(response.data.MSG);
					} else {
						Site.go(Site.nextPath());
					}
				})
				.catch(error => {
					console.log(error);
					this.warning("執行失敗");
				});
			},
			passwordVision(isMouseDown) {
				// 切換密碼可視性
				this.passwordType = isMouseDown ? 'text' : 'password';
			},
			warning(message) {
				swal({
					title: message,
					type: "warning",
					confirmButtonColor: "#DD6B55",
					confirmButtonText: "確定",
					closeOnConfirm: false
				});
			}
		}
	});
});
