$(function () {
    const { success, warning, emailRules, validate } = FormTool

    new Vue({
        el: '#verification',
        data: {
            memEmail: ''
        },
        methods: {
            async reSendEmail() {
                if (!validate(this, emailRules('memEmail', this.memEmail))) return
                try {
                    const { data } = await axios.post('/member/reSendEmail', { memEmail: this.memEmail })
                    const show = data.STATUS === 'F' ? warning : success
                    show(data.MSG)
                } catch (error) {
                    warning('執行失敗，請稍後再試')
                }
            }
        }
    })
})
