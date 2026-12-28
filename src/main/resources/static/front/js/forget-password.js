$(function () {
    const { success, warning, emailRules, validate } = FormTool

    new Vue({
        el: '#forgetPassword',
        data: {
            memEmail: '',
            busy: false
        },
        methods: {
            async send() {
                if (this.busy || !validate(this, emailRules('memEmail', this.memEmail))) return
                this.busy = true
                try {
                    const { data } = await axios.post('/member/forgetPassword', { memEmail: this.memEmail })
                    const show = data.STATUS === 'T' ? success : warning
                    show(data.MSG)
                } catch (error) {
                    warning('執行失敗，請稍後再試')
                }
                this.busy = false
            }
        }
    })
})
