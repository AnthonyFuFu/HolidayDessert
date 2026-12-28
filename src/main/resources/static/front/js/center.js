(function () {
    const { site, api, toast, query } = Site

    const TABS = [
        { key: 'profile', name: '個人資料' },
        { key: 'orders', name: '我的訂單' },
        { key: 'coupons', name: '優惠券' },
        { key: 'password', name: '修改密碼' }
    ]

    const now = new Date()

    new Vue({
        el: '#center',
        data() {
            return {
                site,
                tabs: TABS,
                tab: '',
                orderStatus: ['處理中', '已完成', '配送中', '已取消'],
                today: new Date(now - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10),
                profile: { memName: '', memPhone: '', memGender: '', memBirthday: '', memAddress: '' },
                password: { current: '', password: '', again: '' },
                orders: [],
                coupons: [],
                status: '',
                busy: false
            }
        },
        watch: {
            // 重新整理後要等後端確認登入狀態，才能讀取資料
            'site.member': {
                immediate: true,
                handler(member) {
                    if (!member) return
                    Object.keys(this.profile).forEach(key => { this.profile[key] = member[key] || '' })
                    this.load()
                }
            },
            tab() {
                this.load()
            }
        },
        methods: {
            selectTab() {
                const key = query('tab')
                this.tab = TABS.some(item => item.key === key) ? key : 'profile'
            },
            async load() {
                if (!this.site.member || (this.tab !== 'orders' && this.tab !== 'coupons')) return
                this.status = '載入中'
                try {
                    if (this.tab === 'orders') this.orders = await api('/shop/orders')
                    else this.coupons = await api('/shop/coupons')
                    this.status = ''
                } catch (error) {
                    this.status = error.message
                }
            },
            async saveProfile() {
                this.busy = true
                try {
                    this.site.member = await api('/shop/profile', this.profile)
                    toast('個人資料已更新')
                } catch (error) {
                    toast(error.message, true)
                }
                this.busy = false
            },
            async savePassword() {
                if (this.password.password !== this.password.again) {
                    toast('兩次輸入的新密碼不一樣', true)
                    return
                }
                this.busy = true
                try {
                    await api('/shop/password', { current: this.password.current, password: this.password.password })
                    this.site.member.hasPassword = true
                    this.password = { current: '', password: '', again: '' }
                    toast('密碼已更新')
                } catch (error) {
                    toast(error.message, true)
                }
                this.busy = false
            }
        },
        created() {
            this.selectTab()
        }
    })
})()
