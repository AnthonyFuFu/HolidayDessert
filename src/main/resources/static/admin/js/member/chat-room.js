let stompClient = null;
let currentSubscription = null;
let roomId = null;
let roomUrl = null;
let memId = null;
let isChatOpen = false;
let socket = null;
let msgDirection = '0';
$('.chat-room').on('click', function() {
	$('#member-name').text($(this).data('memname'));
	roomId = $(this).data('roomid');
	roomUrl = $(this).data('roomurl');
	memId = $(this).data('memid');
	claimAndOpenChatRoom();
});
$('#closeChatRoom').on('click', function () {
    isChatOpen = false;
    $('.chat-container').hide();

    if (stompClient) {
        stompClient.deactivate();
        stompClient = null;
    }
    if (socket) {
        socket.close();
        socket = null;
    }
});
$('#chatForm').on('submit', function(event) {
	event.preventDefault();
	var msgContent = $('#msgContent').val().trim();
	if (msgContent == '') return;
    // 假設已經有 stompClient 和 roomUrl
	if (!stompClient || !stompClient.connected || !roomUrl) {
		AdminTools.toast('聊天室連線中，請稍後再傳送');
		return;
	}
	var msg = {
		memId: memId,
		msgContent: msgContent,
		roomId: roomId,
		roomUrl: roomUrl,
		msgDirection: msgDirection
	};
	// 發送訊息
	stompClient.publish({
		destination: "/app/chat/" + roomUrl,
		body: JSON.stringify(msg)
	});
	$('#msgContent').val('');
});
function connectChatRoom(roomUrl) {
    if (!roomUrl) return;
	isChatOpen = true;
	$('.chat-container').show();
    // 若已有連線，先清掉
    if (stompClient) {
        if (currentSubscription) {
            currentSubscription.unsubscribe();
            currentSubscription = null;
        }
        stompClient.deactivate();
        stompClient = null;
    }
    stompClient = new StompJs.Client({
		webSocketFactory: () => new SockJS('/ws-chat'),
        reconnectDelay: 5000,
		// debug: (msg) => console.log(msg)
    });
    stompClient.onConnect = () => {
        currentSubscription = stompClient.subscribe('/topic/chat/' + roomUrl,
			(message) => {
				const raw = JSON.parse(message.body);
				const msg = normalizeMessage(raw);
				appendMessage(msg);
				if (msg.direction === 1) markChatRead();
            }
        );
        // 後端 @MessageExceptionHandler 的錯誤通知（只會送給自己）
        stompClient.subscribe('/user/queue/errors', (message) => {
            const body = JSON.parse(message.body);
            alert(body.message || '訊息傳送失敗');
        });
    };
    stompClient.onWebSocketError = (error) => {
        console.error('WebSocket error', error);
    };
    stompClient.onStompError = (frame) => {
        console.error('STOMP error', frame.headers['message']);
    };
    stompClient.activate();
}
function appendMessage(msg) {
    const html = renderMessage(msg);
    if (!html) return;
    $('#chatMessages').append(html);
    scrollToBottom();
}
// 訊息與姓名是會員輸入的內容，顯示前先轉成純文字
function escapeHtml(text) {
    return $('<div>').text(text).html();
}
function renderMessage(msg) {
    if (msg.direction === 1) {
        return `
            <div class="message chat-left">
                <div class="avatar">
                    <span class="first-char">
                        ${escapeHtml(msg.memName.charAt(0))}
                    </span>
                </div>
                <div class="message-left-text">${escapeHtml(msg.content)}</div>
            </div>
        `;
    }
    if (msg.direction === 0) {
        return `
            <div class="message chat-right">
                <div class="message-right-text">${escapeHtml(msg.content)}</div>
            </div>
        `;
    }
    return '';
}
function normalizeMessage(raw) {
    return {
        direction: Number(raw.MSG_DIRECTION ?? raw.msgDirection),
        content: raw.MSG_CONTENT ?? raw.msgContent,
        memName: raw.MEM_NAME ?? raw.memName ?? ''
    };
}
function scrollToBottom() {
	const chat = document.getElementById('chatMessages'); // 原生 DOM
  	chat.scrollTo({
    	top: chat.scrollHeight,
    	behavior: 'smooth'
	});
}
function claimAndOpenChatRoom() {
	$.ajax({
		url: "/claimChatRoom",
		method: 'POST',
		contentType: 'application/json',
		data: JSON.stringify({ roomId: roomId }),
		complete: function() {
			// 不論認領成功或已有負責人，都繼續開啟聊天室
			getMessageByEmp();
			connectChatRoom(roomUrl);
		}
	});
}
function getMessageByEmp() {
	$('#chatMessages').empty();
	$.ajax({
	    url: "/getMessageByEmp",
	    method: 'POST',
		contentType: 'application/json',
		data: JSON.stringify({
			memId: memId,
			roomId: roomId
		}),
		success: function(response) {
		    if (response.code === 200) {
				const list = response.result;
				let html = '';
				list.forEach(raw => {
					const msg = normalizeMessage(raw);
				    html += renderMessage(msg);
				});
				$('#chatMessages').append(html);
				scrollToBottom();
				markChatRead();
		    } else {
		        alert('取得客服對會員對話紀錄失敗：' + response.message);
		    }
		},
	    error: function(xhr, status, error) {
	        console.error('API調用失敗: ' + error);
			alert('取得客服對會員對話紀錄失敗，請稍後再試');
	    }
	});
}

// 對話開著而且看得到畫面時，才算已讀
function markChatRead() {
	if (!isChatOpen || document.hidden) return;
	AdminTools.post('/admin/chat/read', { id: roomId }).then(AdminTools.refresh).catch(AdminTools.fail);
}

document.addEventListener('visibilitychange', markChatRead);

// 每間聊天室的未讀數
$(document).on('admin:notifications', function(event, notifications) {
	const unread = Object.fromEntries(notifications.chats.map(chat => [chat.ROOM_ID, chat.UNREAD]));
	$('.chat-room').each(function() {
		const count = unread[$(this).data('roomid')] || 0;
		$(this).find('.chat-unread').text(count).prop('hidden', count === 0);
	});
});

// 從提醒點進來時，直接打開該會員的對話
$(function() {
	$('.chat-room').filter((index, tile) => String($(tile).data('roomid')) === AdminTools.query('room')).trigger('click');
});
