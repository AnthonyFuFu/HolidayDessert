// 登入、註冊、驗證信、聯絡我們共用的表單檢查與提示視窗
// 對應 Vue 專案的 src/utils/regex.js、notification.js、validate.js，修改時兩邊要一起改
const FormTool = (function () {
    const CELLPHONE = /^09\d{8}$/
    // RFC822
    const EMAIL = /^([^\x00-\x20\x22\x28\x29\x2c\x2e\x3a-\x3c\x3e\x40\x5b-\x5d\x7f-\xff]+|\x22([^\x0d\x22\x5c\x80-\xff]|\x5c[\x00-\x7f])*\x22)(\x2e([^\x00-\x20\x22\x28\x29\x2c\x2e\x3a-\x3c\x3e\x40\x5b-\x5d\x7f-\xff]+|\x22([^\x0d\x22\x5c\x80-\xff]|\x5c[\x00-\x7f])*\x22))*\x40([^\x00-\x20\x22\x28\x29\x2c\x2e\x3a-\x3c\x3e\x40\x5b-\x5d\x7f-\xff]+|\x5b([^\x0d\x5b-\x5d\x80-\xff]|\x5c[\x00-\x7f])*\x5d)(\x2e([^\x00-\x20\x22\x28\x29\x2c\x2e\x3a-\x3c\x3e\x40\x5b-\x5d\x7f-\xff]+|\x5b([^\x0d\x5b-\x5d\x80-\xff]|\x5c[\x00-\x7f])*\x5d))*$/

    function isCellphone(cellphone) {
        return CELLPHONE.test(cellphone)
    }

    function isEmail(email) {
        return EMAIL.test(email)
    }

    function success(message) {
        swal({
            title: message,
            type: 'success',
            confirmButtonColor: '#3085d6',
            confirmButtonText: '確定'
        })
    }

    function warning(message) {
        swal({
            title: message,
            type: 'warning',
            confirmButtonColor: '#DD6B55',
            confirmButtonText: '確定',
            closeOnConfirm: false
        })
    }

    function phoneRules(field, value) {
        return [
            { field, valid: value, message: '請輸入行動電話' },
            { field, valid: isCellphone(value), message: '行動電話格式不正確，請確認行動電話號碼' }
        ]
    }

    function emailRules(field, value) {
        return [
            { field, valid: value, message: '請輸入電子信箱' },
            { field, valid: isEmail(value), message: '電子信箱格式錯誤，請確認您的電子信箱' }
        ]
    }

    /** 規則與後端相同 */
    function passwordRules(field, password, againField, again) {
        return [
            { field, valid: password, message: '請輸入新密碼' },
            { field, valid: /^[\x21-\x7e]{6,20}$/.test(password), message: '新密碼請使用 6 到 20 個英文、數字或符號' },
            { field: againField, valid: password === again, message: '兩次輸入的新密碼不一樣' }
        ]
    }

    /** 依序檢查，第一個沒有通過的會跳出提示，並把游標移到該欄位（field 是欄位的 ref）；全部通過時回傳 true */
    function validate(component, rules) {
        const failed = rules.find(rule => !rule.valid)
        if (!failed) return true
        warning(failed.message)
        component.$refs[failed.field].focus()
        return false
    }

    return { isEmail, success, warning, phoneRules, emailRules, passwordRules, validate }
})()
