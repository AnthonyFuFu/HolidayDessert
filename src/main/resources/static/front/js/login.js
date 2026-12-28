$(function () {
    new Vue({
        el: '#login',
        data: {
            memEmail: '',
            memPassword: '',
            passwordType: 'password'
        },
        methods: {
            async login() {
                try {
                    const { data } = await axios.post('/front/login', { memEmail: this.memEmail, memPassword: this.memPassword })
                    if (data.STATUS === 'Y') {
                        Site.go(Site.nextPath())
                    } else {
                        FormTool.warning(data.MSG)
                    }
                } catch (error) {
                    FormTool.warning('執行失敗，請稍後再試')
                }
            },
            // 按住時顯示密碼
            passwordVision(visible) {
                this.passwordType = visible ? 'text' : 'password'
            }
        }
    })
})
