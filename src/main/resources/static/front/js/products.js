(function () {
    const { site, api, addToCart, imageUrl, query } = Site

    new Vue({
        el: '#products',
        data() {
            return {
                site,
                products: [],
                category: query('category'),
                keyword: query('q'),
                sort: 'new',
                status: '載入中'
            }
        },
        computed: {
            shown() {
                const keyword = this.keyword.trim().toLowerCase()
                const list = this.products.filter(item => (!this.category || String(item.PDC_ID) === this.category) &&
                    (item.PD_NAME + ' ' + item.PDC_NAME + ' ' + (item.PD_DESCRIPTION || '')).toLowerCase().includes(keyword))
                if (this.sort === 'low') list.sort((a, b) => a.SALE_PRICE - b.SALE_PRICE)
                if (this.sort === 'high') list.sort((a, b) => b.SALE_PRICE - a.SALE_PRICE)
                return list
            }
        },
        methods: {
            addToCart,
            imageUrl
        },
        async created() {
            try {
                this.products = await api('/shop/products')
                this.status = '找不到符合的商品'
            } catch (error) {
                this.status = error.message
            }
        }
    })
})()
