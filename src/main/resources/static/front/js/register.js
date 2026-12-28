$(function () {
    const { isEmail, warning, phoneRules, emailRules, validate } = FormTool
    const PASSWORD_MIN_LENGTH = 6

    new Vue({
        el: '#register',
        data: {
            form: { memName: '', memPhone: '', memEmail: '', memPassword: '' },
            agreePolicy: false,
            emailTip: null,      // { text, ok }，信箱能不能使用
            passwordType: 'password',
            busy: false
        },
        methods: {
            async checkEmail() {
                if (!isEmail(this.form.memEmail)) {
                    this.emailTip = { text: 'email不符合格式', ok: false }
                    return
                }
                try {
                    const { data } = await axios.post('/member/checkMemberAccountEmail', { memEmail: this.form.memEmail })
                    this.emailTip = { text: data.MSG, ok: data.STATUS === 'T' }
                } catch (error) {
                    this.emailTip = { text: '執行失敗，請稍後再試', ok: false }
                }
            },
            checkForm() {
                const { memName, memPhone, memEmail, memPassword } = this.form
                return validate(this, [
                    { field: 'memName', valid: memName, message: '請輸入中文姓名' },
                    ...phoneRules('memPhone', memPhone),
                    ...emailRules('memEmail', memEmail),
                    { field: 'memPassword', valid: memPassword, message: '請輸入密碼' },
                    { field: 'memPassword', valid: memPassword.length >= PASSWORD_MIN_LENGTH, message: `密碼至少要 ${PASSWORD_MIN_LENGTH} 碼` },
                    { field: 'agreePolicy', valid: this.agreePolicy, message: '請勾選已閱讀會員權利說明' }
                ])
            },
            async register() {
                if (this.busy || !this.checkForm()) return
                this.busy = true
                await this.checkEmail()
                if (this.emailTip.ok) {
                    await this.submit()
                } else {
                    warning(this.emailTip.text)
                }
                this.busy = false
            },
            async submit() {
                try {
                    const { data } = await axios.post('/member/register', this.form)
                    if (data.STATUS === 'T') {
                        Site.go('/member/verification')
                    } else {
                        warning(data.MSG)
                    }
                } catch (error) {
                    warning('執行失敗，請稍後再試')
                }
            },
            // 按住時顯示密碼
            passwordVision(visible) {
                this.passwordType = visible ? 'text' : 'password'
            },
            toggleAgree() {
                this.agreePolicy = !this.agreePolicy
            }
        }
    })
})
