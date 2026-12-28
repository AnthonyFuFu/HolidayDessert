// 排班行事曆：點日期新增、點行程看內容；假單在「假單審核」分頁處理
$(function () {
	const EVENTS_URL = '/admin/calendar/events';
	const STATUS = {
		PENDING: { text: '待審核', label: 'bg-grey' },
		APPROVED: { text: '已准假', label: 'bg-green' },
		REJECTED: { text: '不准假', label: 'bg-red' }
	};
	const MOBILE_WIDTH = 768;
	const loginEmpId = $('#loginEmpId').val();
	const { escape, get, post, send, toast, fail } = AdminTools;
	let events = [];
	let selected = null; // 開啟中的行程，新增時為 null

	const calendar = new FullCalendar.Calendar($('#calendar')[0], {
		locale: 'zh-tw',
		initialView: innerWidth < MOBILE_WIDTH ? 'listMonth' : 'dayGridMonth',
		headerToolbar: {
			left: 'prev,next today',
			center: 'title',
			right: 'dayGridMonth,timeGridWeek,listMonth'
		},
		buttonText: { today: '今天', month: '月', week: '週', list: '清單' },
		allDayText: '全天',
		noEventsText: '這個月沒有行程',
		moreLinkText: count => `還有 ${count} 筆`,
		height: 'auto',
		dayMaxEvents: 4,
		events: (info, success, failure) => load().then(success, failure),
		dateClick: info => openForm(null, info.dateStr),
		eventClick(info) {
			info.jsEvent.preventDefault();
			openDetail(events.find(event => String(event.id) === info.event.id));
		}
	});
	calendar.render();
	$('a[href="#schedule"]').on('shown.bs.tab', () => calendar.updateSize());

	// =============================================
	// 讀取
	// =============================================
	async function load() {
		try {
			events = await get(EVENTS_URL);
		} catch (error) {
			fail(error);
			throw error;
		}
		renderReview();
		return events.map(toCalendarEvent);
	}

	function toCalendarEvent(event) {
		return {
			id: event.id,
			title: fullTitle(event),
			start: event.allDay ? event.start.slice(0, 10) : event.start,
			// FullCalendar 的全天行程不包含結束日，要往後一天
			end: event.allDay ? nextDay(event.end.slice(0, 10)) : event.end,
			allDay: event.allDay,
			color: event.color,
			classNames: event.leave ? ['leave-' + event.status.toLowerCase()] : []
		};
	}

	function fullTitle(event) {
		if (event.leave) {
			const reason = ['排休', event.empName].includes(event.title) ? '' : `：${event.title}`;
			return `${event.empName} 排休${reason}`;
		}
		return String(event.empId) === loginEmpId ? event.title : `${event.title}（${event.empName}）`;
	}

	function nextDay(date) {
		return moment(date).add(1, 'day').format('YYYY-MM-DD');
	}

	function timeText({ start, end, allDay }) {
		const [startDate, startTime] = moment(start).format('YYYY/MM/DD HH:mm').split(' ');
		const [endDate, endTime] = moment(end).format('YYYY/MM/DD HH:mm').split(' ');
		const sameDay = startDate === endDate;
		if (allDay) return (sameDay ? startDate : `${startDate} – ${endDate}`) + ' 全天';
		return `${startDate} ${startTime} – ${sameDay ? '' : endDate + ' '}${endTime}`;
	}

	// =============================================
	// 內容
	// =============================================
	function openDetail(event) {
		selected = event;
		$('#detailTitle').text(fullTitle(event));
		$('#detailType').text(event.leave ? `排休（${STATUS[event.status].text}）` : '行程');
		$('#detailEmployee').text(event.empName);
		$('#detailTime').text(timeText(event));
		$('#editEvent').prop('hidden', !event.canEdit);
		$('#deleteEvent').prop('hidden', !event.canDelete).text(event.leave ? '撤回申請' : '刪除');
		$('#detailModal').modal('show');
	}

	$('#editEvent').on('click', () => {
		const event = selected;
		$('#detailModal').one('hidden.bs.modal', () => openForm(event)).modal('hide');
	});

	$('#deleteEvent').on('click', () => {
		const { id, leave } = selected;
		const action = leave ? '撤回申請' : '刪除';
		$('#detailModal').modal('hide');
		swal({
			title: `確定要${action}嗎？`,
			text: fullTitle(selected),
			type: 'warning',
			showCancelButton: true,
			confirmButtonColor: '#DD6B55',
			confirmButtonText: action,
			cancelButtonText: '取消'
		}, confirmed => {
			if (confirmed) submit(send('DELETE', `${EVENTS_URL}/${id}`), leave ? '已撤回申請' : '已刪除');
		});
	});

	// =============================================
	// 新增與編輯
	// =============================================
	$('#addEvent').on('click', () => openForm(null, moment().format('YYYY-MM-DD')));
	$('input[name="type"]').on('change', showType);
	$('#eventAllDay').on('change', () => showTimes($('#eventStart').val(), $('#eventEnd').val()));

	/** date 可以只有日期，也可以包含時間（從週檢視點選） */
	function openForm(event, date) {
		selected = event;
		const start = event ? event.start : (date.length > 10 ? date.slice(0, 16) : `${date}T09:00`);
		const end = event ? event.end : moment(start).add(1, 'hour').format('YYYY-MM-DDTHH:mm');
		$('#formTitle').text(event ? '編輯行程' : '新增行程');
		$('#formError').prop('hidden', true);
		$('#typeGroup').prop('hidden', Boolean(event));
		$('#typeSchedule').prop('checked', true);
		$('#eventTitle').val(event ? event.title : '');
		$('#eventEmployee').val(event ? event.empId : $('#eventEmployee option:first').val());
		$('#eventAllDay').prop('checked', Boolean(event && event.allDay));
		const $color = $('input[name="color"]').filter((index, input) => event && input.value === event.color);
		($color.length ? $color : $('#colorBlue')).prop('checked', true);
		showType();
		showTimes(start, end);
		$('#formModal').modal('show');
	}

	function isLeave() {
		return $('#typeLeave').is(':checked');
	}

	/** 排休只能替自己申請，顏色由審核結果決定 */
	function showType() {
		const leave = isLeave();
		$('#titleLabel').text(leave ? '事由（選填）' : '標題');
		$('#employeeGroup, #colorGroup').prop('hidden', leave);
	}

	/** 全天時只選日期 */
	function showTimes(start, end) {
		const allDay = $('#eventAllDay').is(':checked');
		const value = (text, time) => text && (allDay ? text.slice(0, 10) : text.length > 10 ? text.slice(0, 16) : `${text}T${time}`);
		$('#eventStart, #eventEnd').attr('type', allDay ? 'date' : 'datetime-local');
		$('#eventStart').val(value(start, '09:00'));
		$('#eventEnd').val(value(end, '18:00'));
	}

	function readForm() {
		const allDay = $('#eventAllDay').is(':checked');
		const time = id => $(id).val() && (allDay ? `${$(id).val()}T00:00` : $(id).val());
		return {
			title: $('#eventTitle').val().trim(),
			empId: Number(isLeave() ? loginEmpId : $('#eventEmployee').val()),
			start: time('#eventStart'),
			end: time('#eventEnd'),
			allDay,
			color: $('input[name="color"]:checked').val(),
			leave: isLeave()
		};
	}

	function check({ title, start, end, allDay, leave }) {
		if (!leave && !title) return '請填寫標題';
		if (!start) return '請選擇開始時間';
		if (!end) return '請選擇結束時間';
		if (allDay ? end < start : end <= start) return '結束時間要晚於開始時間';
		return '';
	}

	$('#scheduleForm').on('submit', async function (event) {
		event.preventDefault();
		const form = readForm();
		const message = check(form);
		if (message) {
			showError(message);
			return;
		}
		$('#saveEvent').prop('disabled', true);
		try {
			await (selected ? send('PUT', `${EVENTS_URL}/${selected.id}`, form) : post(EVENTS_URL, form));
			$('#formModal').modal('hide');
			toast(form.leave ? '排休申請已送出，等待主管審核' : '行程已儲存');
			reload();
		} catch (error) {
			showError(error.message);
		}
		$('#saveEvent').prop('disabled', false);
	});

	function showError(message) {
		$('#formError').text(message).prop('hidden', false);
	}

	// =============================================
	// 假單審核
	// =============================================
	/** 還沒審核的排在前面；已經審核的假單在結束前都可以更改 */
	function renderReview() {
		const now = moment().format('YYYY-MM-DDTHH:mm:ss');
		const leaves = events.filter(event => event.canReview && (event.status === 'PENDING' || event.end >= now))
			.sort((a, b) => (b.status === 'PENDING') - (a.status === 'PENDING') || a.start.localeCompare(b.start));
		const pending = leaves.filter(event => event.status === 'PENDING').length;
		$('#pendingCount').text(pending).prop('hidden', !pending);
		$('#reviewList').html(leaves.map(reviewItem).join('') || '<li class="review-empty">目前沒有假單。員工按「新增行程／排休」並選擇「排休」送出後，會出現在這裡。</li>');
	}

	function reviewItem(event) {
		const status = STATUS[event.status];
		const button = (approved, style, text, active) =>
			`<button type="button" class="btn ${style} waves-effect" data-review="${event.id}" data-approved="${approved}"${active ? ' disabled' : ''}>${text}</button>`;
		return `<li><div class="review-main"><b>${escape(fullTitle(event))}</b> <span class="label ${status.label}">${status.text}</span>` +
			`<div class="col-grey">${escape(timeText(event))}</div></div><div>` +
			button(true, 'btn-success', '准假', event.status === 'APPROVED') + ' ' +
			button(false, 'btn-danger', '不准假', event.status === 'REJECTED') + '</div></li>';
	}

	$('#reviewList').on('click', '[data-review]', function () {
		const { review, approved } = $(this).data();
		$(this).prop('disabled', true);
		submit(post(`${EVENTS_URL}/${review}/review`, { approved }), approved ? '已准假' : '已改為不准假');
	});

	async function submit(request, message) {
		try {
			await request;
			toast(message);
		} catch (error) {
			fail(error);
		}
		reload();
	}

	function reload() {
		calendar.refetchEvents();
		AdminTools.refresh();
	}
});
