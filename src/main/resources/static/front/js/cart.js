(function () {
    const { site, api, toast, imageUrl, loadSite } = Site

    new Vue({
        el: '#cart',
        data() {
            return {
                site,
                coupons: [],
                form: { recipient: '', phone: '', delivery: 1, address: '', store: '', note: '', couponId: null },
                busy: false,
                orderId: null
            }
        },
        computed: {
            discount() {
                const coupon = this.coupons.find(item => item.MEM_CP_ID === this.form.couponId)
                return coupon ? Math.min(coupon.CP_DISCOUNT, this.site.cart.subtotal) : 0
            },
            payable() {
                return this.site.cart.subtotal - this.discount + this.site.deliveryFee
            }
        },
        watch: {
            // 重新整理後要等後端確認登入狀態，才有會員資料可以帶入
            'site.member': {
                immediate: true,
                handler(member) {
                    if (!member) return
                    this.form.recipient = this.form.recipient || member.memName.slice(0, 20)
                    this.form.phone = this.form.phone || member.memPhone || ''
                    this.form.address = this.form.address || member.memAddress || ''
                    this.loadCoupons()
                }
            }
        },
        methods: {
            imageUrl,
            async loadCoupons() {
                try {
                    this.coupons = await api('/shop/coupons')
                    if (!this.coupons.some(item => item.MEM_CP_ID === this.form.couponId)) this.form.couponId = null
                } catch (error) {
                    toast(error.message, true)
                }
            },
            async save(path, data) {
                this.busy = true
                try {
                    this.site.cart = await api(path, data)
                } catch (error) {
                    toast(error.message, true)
                }
                this.busy = false
            },
            change(item, step) {
                this.save('/shop/cart/update', { pdId: item.PD_ID, quantity: item.QUANTITY + step })
            },
            remove(item) {
                this.save('/shop/cart/remove', { pdId: item.PD_ID })
            },
            async checkout() {
                if (this.busy) return
                this.busy = true
                try {
                    this.orderId = await api('/shop/checkout', {
                        recipient: this.form.recipient,
                        phone: this.form.phone,
                        delivery: this.form.delivery,
                        address: this.form.delivery === 1 ? this.form.address : this.form.store,
                        note: this.form.note,
                        couponId: this.form.couponId,
                        payable: this.payable
                    })
                    window.scrollTo(0, 0)
                } catch (error) {
                    toast(error.message, true)
                }
                // 成功時購物車已清空；失敗可能是價格或優惠券有變動，都要重新讀取
                await loadSite()
                this.busy = false
            }
        }
    })
})()
