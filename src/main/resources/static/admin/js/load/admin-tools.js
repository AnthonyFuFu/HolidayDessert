// 圖片框（樣式在 admin-tools.css 的 .pic-frame）
function pictureThumb(picture, shape) {
	const image = picture ? $('<img class="pic-main" alt="">').attr('src', '/' + picture) : ''
	return $('<div class="pic-frame pic-thumb">').addClass(shape).toggleClass('is-empty', !picture)
		.append(image, '<div class="pic-empty"><i class="material-icons">image</i></div>')[0].outerHTML
}

function showPicture(frame, file) {
	$(frame).find('.pic-blur, .pic-main').attr('src', URL.createObjectURL(file))
	$(frame).find('.pic-frame').removeClass('is-empty')
}

// 檔案不存在時改為沒有圖片的樣子
document.addEventListener('error', function (event) {
	if (event.target.matches && event.target.matches('.pic-frame img')) {
		event.target.parentElement.classList.add('is-empty')
	}
}, true)
$(function () {
	$('.pic-frame .pic-main[src]').each(function () {
		if (this.complete && !this.naturalWidth) {
			$(this).parent().addClass('is-empty')
		}
	})
})

// 後台每一頁共用：訊息提醒、待辦事項、搜尋與設定
const AdminTools = (function () {
	const POLL_MS = 10000;
	const MEMBER_PAGE = '/admin/member/list';
	const seenKey = 'adminNoticeSeen.' + ($('#loginEmpId').val() || '');
	const pageTitle = document.title;
	let settings = { popup: true, sound: true, desktop: false };
	let audio = null;
	let expired = false;

	function escape(text) {
		return $('<div>').text(text ?? '').html().replace(/"/g, '&quot;').replace(/'/g, '&#39;');
	}

	function query(name) {
		return new URLSearchParams(location.search).get(name) || '';
	}

	async function request(url, options) {
		const response = await fetch(url, options);
		const body = await response.json().catch(() => null);
		if (!response.ok || !body) {
			const error = new Error(body?.message || '連線失敗，請稍後再試');
			error.status = response.status;
			throw error;
		}
		return body.result;
	}

	function get(url) {
		return request(url);
	}

	function post(url, data) {
		return send('POST', url, data);
	}

	function send(method, url, data) {
		return request(url, {
			method,
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify(data)
		});
	}

	function toast(text, url) {
		let $area = $('#adminToasts');
		if (!$area.length) $area = $('<div id="adminToasts" role="status" aria-live="polite">').appendTo('body');
		const $toast = $(url ? '<a>' : '<div>').addClass('admin-toast').text(text).appendTo($area);
		if (url) $toast.attr('href', url);
		setTimeout(() => $toast.remove(), url ? 8000 : 4000);
	}

	function fail(error) {
		toast(error.message);
	}

	// =============================================
	// 提醒
	// =============================================
	function chatUrl(chat) {
		return `${MEMBER_PAGE}?tab=message_animation&room=${chat.ROOM_ID}`;
	}

	function item(url, icon, color, title, detail) {
		return `<li><a href="${escape(url)}"><div class="icon-circle ${color}"><i class="material-icons">${icon}</i></div>` +
			`<div class="menu-info"><h4>${escape(title)}</h4><p>${escape(detail)}</p></div></a></li>`;
	}

	function fill(id, count, items) {
		const $notice = $(id);
		$notice.find('.label-count').text(count > 99 ? '99+' : count).prop('hidden', count === 0);
		$notice.find('.menu').html(items.join('') || '<li class="notice-empty">目前沒有新的項目</li>');
	}

	function render(data) {
		const messages = data.chats.reduce((sum, chat) => sum + chat.UNREAD, 0) + data.forms;
		const chats = data.chats.map(chat =>
			item(chatUrl(chat), 'chat', 'bg-cyan', `${chat.MEM_NAME}（${chat.UNREAD} 則未讀）`, `${chat.LAST_TIME}　${chat.CONTENT || ''}`));
		if (data.forms) {
			chats.push(item(`${MEMBER_PAGE}?tab=form_animation`, 'mail', 'bg-orange', '聯絡表單', `${data.forms} 則新的留言`));
		}
		fill('#messageNotice', messages, chats);

		const tasks = [];
		if (data.orders) tasks.push(item('/admin/order/list?q=未完成', 'payment', 'bg-red', '待處理的訂單', `${data.orders} 筆`));
		if (data.shipping) tasks.push(item('/admin/order/list?q=配送中', 'local_shipping', 'bg-light-green', '配送中的訂單', `${data.shipping} 筆`));
		if (data.schedules) tasks.push(item('/admin/calendar/list?tab=review', 'date_range', 'bg-purple', '等待審核的假單', `${data.schedules} 筆`));
		fill('#taskNotice', data.orders + data.shipping + data.schedules, tasks);

		document.title = messages ? `(${messages}) ${pageTitle}` : pageTitle;
		// 手機版的提醒收在選單裡，選單按鈕上也要看得到
		$('.navbar-toggle').toggleClass('has-notice', messages > 0);
		$(document).trigger('admin:notifications', [data]);
	}

	// 和上次看到的數量比較，只提醒新增加的。存在瀏覽器裡，換頁或開多個分頁都不會重複提醒
	function announce(data) {
		const now = { chats: Object.fromEntries(data.chats.map(chat => [chat.ROOM_ID, chat.UNREAD])), forms: data.forms, orders: data.orders };
		const before = JSON.parse(localStorage.getItem(seenKey) || 'null');
		localStorage.setItem(seenKey, JSON.stringify(now));
		if (!before) return;
		const news = data.chats.filter(chat => chat.UNREAD > (before.chats[chat.ROOM_ID] || 0))
			.map(chat => ({ text: `${chat.MEM_NAME}：${chat.CONTENT || '傳來新訊息'}`, url: chatUrl(chat) }));
		if (data.forms > before.forms) news.push({ text: '收到新的聯絡表單', url: `${MEMBER_PAGE}?tab=form_animation` });
		if (data.orders > before.orders) news.push({ text: '收到新的訂單', url: '/admin/order/list?q=未完成' });
		if (!news.length) return;
		if (settings.popup) news.forEach(one => toast(one.text, one.url));
		if (settings.sound) beep();
		if (settings.desktop && 'Notification' in window && Notification.permission === 'granted') {
			news.forEach(one => {
				const notice = new Notification('假日甜點後台', { body: one.text });
				notice.onclick = () => {
					window.focus();
					location.href = one.url;
				};
			});
		}
	}

	async function refresh() {
		if (expired) return;
		try {
			const data = await get('/admin/notifications');
			render(data);
			announce(data);
		} catch (error) {
			if (error.status === 401) {
				expired = true;
				toast('登入已過期，請點這裡重新登入', '/admin/login');
			}
		}
	}

	// 瀏覽器規定要先在頁面上操作過，才能播放聲音
	$(document).one('click keydown', () => {
		audio = new AudioContext();
	});

	function beep() {
		if (!audio) return;
		[660, 880].forEach((frequency, index) => {
			const start = audio.currentTime + index * 0.16;
			const oscillator = audio.createOscillator();
			const gain = audio.createGain();
			oscillator.frequency.value = frequency;
			gain.gain.setValueAtTime(0.15, start);
			gain.gain.exponentialRampToValueAtTime(0.001, start + 0.15);
			oscillator.connect(gain).connect(audio.destination);
			oscillator.start(start);
			oscillator.stop(start + 0.15);
		});
	}

	// =============================================
	// 設定
	// =============================================
	function showSettings() {
		$('[data-setting]').each(function () {
			this.checked = Boolean(settings[$(this).data('setting')]);
		});
		$('#deliveryFee').val(settings.deliveryFee);
		$('#deliveryFeeSetting').toggle(settings.manager);
	}

	async function changeSetting() {
		const name = $(this).data('setting');
		const on = this.checked;
		try {
			if (name === 'desktop' && on && (!('Notification' in window) || await Notification.requestPermission() !== 'granted')) {
				throw new Error('瀏覽器沒有允許通知，請在網址列旁的網站設定開啟');
			}
			await post('/admin/settings', { name: name, value: on ? '1' : '0' });
			settings[name] = on;
			toast('設定已儲存');
			if (name === 'sound' && on) beep();
		} catch (error) {
			this.checked = !on;
			fail(error);
		}
	}

	// =============================================
	// 搜尋
	// =============================================
	function setupSearch() {
		const $input = $('.search-bar input[type="text"]');
		const $results = $('#searchResults');
		let timer = null;
		let latest = 0;
		$input.on('input', function () {
			clearTimeout(timer);
			const text = this.value.trim();
			const id = ++latest;
			if (!text) {
				$results.prop('hidden', true).empty();
				return;
			}
			timer = setTimeout(async () => {
				try {
					const items = await get('/admin/search?q=' + encodeURIComponent(text));
					if (id !== latest) return; // 已經輸入新的關鍵字
					$results.html(items.map(one =>
						`<a href="${escape(one.url)}"><span class="search-type">${escape(one.type)}</span><span>${escape(one.title)}</span><small>${escape(one.detail)}</small></a>`
					).join('') || '<p>找不到符合的資料</p>').prop('hidden', false);
				} catch (error) {
					fail(error);
				}
			}, 250);
		}).on('keydown', function (event) {
			const first = $results.find('a')[0];
			if (event.key === 'Enter' && first) location.href = first.href;
		});
		// 關閉搜尋時（關閉鈕或 Esc）一併清掉結果
		$('.search-bar .close-search').on('click', clear);
		$input.on('keyup', event => {
			if (event.key === 'Escape') clear();
		});
		function clear() {
			latest++;
			clearTimeout(timer);
			$results.prop('hidden', true).empty();
		}
	}

	// 表格的內容有些是會員輸入的，顯示前先轉成純文字，避免被當成網頁程式執行
	$(document).on('xhr.dt', function (event, table, json) {
		(json?.data || []).forEach(row => {
			Object.keys(row).forEach(key => {
				if (typeof row[key] === 'string') row[key] = escape(row[key]);
			});
		});
	});

	async function start() {
		try {
			settings = await get('/admin/settings');
			showSettings();
		} catch (error) {
			if (error.status !== 401) fail(error);
		}
		refresh();
		setInterval(refresh, POLL_MS);
	}

	$(function () {
		if (!$('#messageNotice').length) return; // 登入頁沒有導覽列
		const tab = query('tab');
		if (/^\w+$/.test(tab)) $(`a[href="#${tab}"]`).tab('show');
		setupSearch();
		$('[data-setting]').on('change', changeSetting);
		$('#deliveryFeeForm').on('submit', function (event) {
			event.preventDefault();
			post('/admin/settings', { name: 'deliveryFee', value: $('#deliveryFee').val() })
				.then(() => toast('運費已更新，之後的訂單會使用新的運費'))
				.catch(fail);
		});
		start();
	});

	return { escape, query, get, post, send, toast, fail, refresh };
})();
