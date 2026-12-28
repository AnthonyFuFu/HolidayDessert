$(function () {
    const { imageUrl, toast } = Site

    /** 讀取首頁的一個區塊；失敗時該區塊留空，不影響其他區塊 */
    async function fetchList(path) {
        try {
            const response = await axios.post(path)
            return response.data.result || []
        } catch (error) {
            toast('部分內容讀取失敗，請稍後再試', true)
            return []
        }
    }

    /** 點選輪播的項目時，把它移到中間 */
    function centerOnClick($carousel) {
        $carousel.on('click', '.owl-item > *', event => {
            $carousel.trigger('to.owl.carousel', [$(event.currentTarget).data('position'), 300])
        })
    }

    function startCarousel($carousel, options) {
        $carousel.children().each((index, item) => { $(item).attr('data-position', index) })
        $carousel.addClass('owl-carousel owl-theme').owlCarousel({ center: true, loop: true, nav: false, responsiveClass: true, ...options })
    }

    function stopCarousel($carousel) {
        $carousel.trigger('destroy.owl.carousel').removeClass('owl-carousel owl-theme')
    }

    new Vue({
        el: '#mainProduct',
        data: {
            products: [],
            activeIndex: 0
        },
        computed: {
            active() {
                return this.products[this.activeIndex] || null
            },
            descriptions() {
                return this.active ? (this.active.PD_DESCRIPTION || '').split('\n') : []
            }
        },
        methods: {
            imageUrl
        },
        async created() {
            this.products = await fetchList('/getMainProductList')
        }
    })

    new Vue({
        el: '#newArrival',
        data: {
            products: []
        },
        methods: {
            imageUrl
        },
        async created() {
            this.products = await fetchList('/getNewArrivalList')
        }
    })

    new Vue({
        el: '#popular',
        data: {
            products: []
        },
        methods: {
            imageUrl
        },
        async mounted() {
            this.products = await fetchList('/getPopularList')
            await this.$nextTick()
            const $carousel = $(this.$el).find('.popular-carousel')
            centerOnClick($carousel)
            startCarousel($carousel, {
                dots: true,
                responsive: {
                    0: { items: 2 },
                    768: { items: 3 },
                    1024: { items: 5 },
                    1600: { items: 7 }
                }
            })
        }
    })

    new Vue({
        el: '#comment',
        data: {
            comments: [],
            isCarousel: false
        },
        methods: {
            // 手機直接列出留言，較寬的畫面才用輪播
            arrange() {
                const isWide = window.innerWidth >= 480
                if (isWide === this.isCarousel) return
                this.isCarousel = isWide
                const $messages = $(this.$el).find('.comment-message')
                if (isWide) {
                    startCarousel($messages, {
                        margin: 0,
                        autoWidth: true,
                        dots: false,
                        responsive: {
                            480: { items: 2 },
                            768: { items: 3 }
                        }
                    })
                } else {
                    stopCarousel($messages)
                }
            }
        },
        async mounted() {
            this.comments = await fetchList('/getCommentList')
            await this.$nextTick()
            centerOnClick($(this.$el).find('.comment-message'))
            this.arrange()
            window.addEventListener('resize', this.arrange)
        },
        beforeDestroy() {
            window.removeEventListener('resize', this.arrange)
        }
    })
})
