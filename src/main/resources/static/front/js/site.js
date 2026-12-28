// 導覽列、商品頁、購物車、會員中心與客服共用的狀態與功能（對應 Vue 專案的 src/store/site.js）
// 登入狀態以後端的 session 為準，不存在瀏覽器
const Site = (function () {
    const NEWS_SEEN_KEY = 'newsSeen'

    const site = Vue.observable({
        ready: false,        // 已向後端確認登入狀態
        member: null,        // 登入中的會員，未登入為 null
        cart: null,          // { items, count, subtotal }，未登入為 null
        categories: [],
        news: [],
        newsSeen: Number(localStorage.getItem(NEWS_SEEN_KEY)) || 0,
        deliveryFee: 0,
        chatOnline: true,    // 客服是否在線上，由後台設定
        chatOpen: false,
        toast: null          // { text, error }
    })

    // 舊版把會員資料（含密碼）存在瀏覽器，已經不使用，直接清掉
    localStorage.removeItem('memberSession')

    let toastTimer = 0

    function toast(text, error = false) {
        site.toast = { text, error }
        clearTimeout(toastTimer)
        toastTimer = setTimeout(() => { site.toast = null }, 3000)
    }

    /** /products?category=1 → /products.html?category=1 */
    function url(path) {
        return path.replace(/^[^?#]*/, name => name + '.html')
    }

    function go(path) {
        location.href = url(path)
    }

    function currentPath() {
        return location.pathname === '/' ? '/index' : location.pathname.replace(/\.html$/, '')
    }

    /** 登入後回到目前這一頁 */
    function loginPath() {
        const path = currentPath()
        return path.startsWith('/member/') && path !== '/member/center' ? '/member/login' : '/member/login?next=' + encodeURIComponent(path + location.search)
    }

    /** 登入頁的 ?next=，只接受本站的路徑 */
    function nextPath() {
        const next = query('next')
        return /^\/(?![/\\])/.test(next) ? next : '/index'
    }

    function query(name) {
        return new URLSearchParams(location.search).get(name) || ''
    }

    function imageUrl(picture) {
        return picture ? '/' + picture : '/front/images/carousel-images1.jpg'
    }

    function signedOut() {
        site.member = null
        site.cart = null
        site.chatOpen = false
    }

    /** 成功時回傳 result；失敗時丟出可以直接顯示的訊息，登入過期會先導向登入頁 */
    async function api(path, data) {
        try {
            const response = await (data === undefined ? axios.get(path) : axios.post(path, data))
            return response.data.result
        } catch (error) {
            const response = error.response
            if (response && response.status === 401) {
                signedOut()
                go(loginPath())
            }
            throw new Error((response && response.data && response.data.message) || '連線失敗，請稍後再試')
        }
    }

    async function loadSite() {
        try {
            Object.assign(site, await api('/shop/state'), { ready: true })
        } catch (error) {
            toast(error.message, true)
        }
    }

    async function addToCart(pdId) {
        if (!site.ready) await loadSite()
        if (!site.member) {
            go(loginPath())
            return
        }
        try {
            site.cart = await api('/shop/cart/add', { pdId, quantity: 1 })
            toast('已加入購物車')
        } catch (error) {
            toast(error.message, true)
        }
    }

    async function logout() {
        try {
            await axios.post('/front/logout')
            signedOut()
            go('/index')
        } catch (error) {
            toast('登出失敗，請稍後再試', true)
        }
    }

    async function openChat() {
        if (!site.ready) await loadSite()
        if (site.member) {
            site.chatOpen = true
        } else {
            go(loginPath())
        }
    }

    function markNewsSeen() {
        site.newsSeen = Math.max(site.newsSeen, ...site.news.map(item => item.NEWS_ID))
        localStorage.setItem(NEWS_SEEN_KEY, site.newsSeen)
    }

    loadSite()

    $(function () {
        $('<div id="chat">').appendTo('body').load('/load/chat.html')
        // 首頁輪播會複製商品卡，複製出來的按鈕沒有 Vue 事件，所以統一在這裡處理
        $(document).on('click', '[data-add-cart]', function () {
            addToCart(Number($(this).attr('data-add-cart')))
        })
        // 網址的 # 目標（聯絡表單、消息、說明）是後來才載入的，等它出現再捲動
        const target = location.hash.slice(1)
        let tries = 30
        const timer = target && setInterval(() => {
            const el = document.getElementById(target)
            if (el && site.ready) el.scrollIntoView()
            if ((el && site.ready) || --tries === 0) clearInterval(timer)
        }, 100)
    })

    return { site, toast, url, go, currentPath, loginPath, nextPath, query, imageUrl, api, loadSite, addToCart, logout, openChat, markNewsSeen }
})()
