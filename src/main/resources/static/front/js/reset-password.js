$(function () {
    const { warning, passwordRules, validate } = FormTool

    new Vue({
        el: '#resetPassword',
        data: {
            password: '',
            again: '',
            busy: false
        },
        methods: {
            async reset() {
                if (this.busy || !validate(this, passwordRules('password', this.password, 'again', this.again))) return
                this.busy = true
                try {
                    const { data } = await axios.post('/member/resetPassword', { code: Site.query('code'), password: this.password })
                    if (data.STATUS === 'T') {
                        swal({ title: data.MSG, type: 'success', confirmButtonColor: '#3085d6', confirmButtonText: '前往登入' }, () => Site.go('/member/login'))
                    } else {
                        warning(data.MSG)
                    }
                } catch (error) {
                    warning('執行失敗，請稍後再試')
                }
                this.busy = false
            }
        }
    })
})
