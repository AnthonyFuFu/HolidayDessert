(function () {
    const { site, api, toast, query } = Site

    const TABS = [
        { key: 'profile', name: '個人資料' },
        { key: 'orders', name: '我的訂單' },
        { key: 'recipients', name: '常用收貨' },
        { key: 'coupons', name: '優惠券' },
        { key: 'password', name: '修改密碼' }
    ]

    // 切換到這些分頁時才讀取的清單，名稱與 data 的欄位相同
    const LISTS = { orders: '/shop/orders', recipients: '/shop/recipients', coupons: '/shop/coupons' }

    const now = new Date()

    function emptyRecipient() {
        return { id: null, name: '', phone: '', delivery: 1, address: '' }
    }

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
                recipients: [],
                recipient: null,    // 新增或修改中的收貨資訊，沒有開啟表單時為 null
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
                const tab = this.tab
                if (!this.site.member || !LISTS[tab]) return
                this.status = '載入中'
                try {
                    this[tab] = await api(LISTS[tab])
                    this.status = ''
                } catch (error) {
                    this.status = error.message
                }
            },
            /** 送出期間停用按鈕；成功時顯示 message，失敗時顯示原因 */
            async submit(message, action) {
                this.busy = true
                try {
                    await action()
                    toast(message)
                } catch (error) {
                    toast(error.message, true)
                }
                this.busy = false
            },
            saveProfile() {
                return this.submit('個人資料已更新', async () => {
                    this.site.member = await api('/shop/profile', this.profile)
                })
            },
            savePassword() {
                const { current, password, again } = this.password
                if (password !== again) {
                    toast('兩次輸入的新密碼不一樣', true)
                    return
                }
                return this.submit('密碼已更新', async () => {
                    await api('/shop/password', { current, password })
                    this.site.member.hasPassword = true
                    this.password = { current: '', password: '', again: '' }
                })
            },
            editRecipient(item = emptyRecipient()) {
                this.recipient = { ...item }
                this.$nextTick(() => this.$refs.recipientForm.scrollIntoView({ block: 'center' }))
            },
            saveRecipient() {
                const { id, ...form } = this.recipient
                return this.submit('收貨資訊已儲存', async () => {
                    await (id ? api('/shop/recipients/' + id, form, 'put') : api('/shop/recipients', form))
                    this.recipient = null
                    await this.load()
                })
            },
            removeRecipient({ id, name }) {
                if (!confirm(`確定要刪除「${name}」的收貨資訊嗎？`)) return
                return this.submit('收貨資訊已刪除', async () => {
                    await api('/shop/recipients/' + id, undefined, 'delete')
                    this.recipient = null
                    await this.load()
                })
            }
        },
        created() {
            this.selectTab()
        }
    })
})()
