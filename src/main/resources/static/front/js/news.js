(function () {
    const { site, imageUrl } = Site

    new Vue({
        el: '#news',
        data() {
            return {
                site
            }
        },
        methods: {
            imageUrl
        }
    })
})()
