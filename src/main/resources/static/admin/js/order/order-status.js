// 查看訂單內容與修改訂單狀態
$(function () {
	const STATUS = { 0: '未完成', 1: '已完成', 2: '配送中', 3: '已取消' };
	const NEXT = { 0: [2, 1, 3], 2: [1, 3] };
	const ACTION = { 1: '標記為已完成', 2: '開始配送', 3: '取消訂單' };
	const PAYMENT = { 0: '貨到付款', 1: '信用卡' };
	const DELIVERY = { 0: '超商取貨', 1: '宅配' };
	const text = AdminTools.escape;

	async function open(id) {
		try {
			const order = await AdminTools.get('/admin/order/data?id=' + encodeURIComponent(id));
			$('#orderModalTitle').text(`訂單 ${order.ORD_ID}（${STATUS[order.ORD_STATUS]}）`);
			const rows = [
				['下訂時間', order.ORD_CREATE],
				['會員', `${order.MEM_NAME}　${order.MEM_EMAIL}`],
				['收件人', `${order.ORD_RECIPIENT}　${order.ORD_RECIPIENT_PHONE}`],
				['收件地址', order.ORD_ADDRESS],
				['配送與付款', `${DELIVERY[order.ORD_DELIVERY] || ''}　${PAYMENT[order.ORD_PAYMENT] || ''}`],
				['備註', order.ORD_NOTE || '無']
			];
			$('#orderModalBody').html(
				`<dl class="order-info">${rows.map(([name, value]) => `<dt>${name}</dt><dd>${text(value)}</dd>`).join('')}</dl>` +
				'<table class="table"><thead><tr><th>品項</th><th>數量</th><th>金額</th></tr></thead><tbody>' +
				order.ITEMS.map(item => `<tr><td>${text(item.PD_NAME)}</td><td>${item.ORDD_NUMBER}</td><td>$${item.ORDD_DISCOUNT_PRICE}</td></tr>`).join('') +
				`</tbody></table><p class="order-total">小計 $${order.ORD_SUBTOTAL}　運費 $${order.ORD_DELIVERY_FEE}　<b>總計 $${order.ORD_TOTAL}</b></p>`);
			$('#orderActions').html((NEXT[order.ORD_STATUS] || []).map(status =>
				`<button type="button" class="btn ${status === 3 ? 'btn-default' : 'btn-primary'}" data-id="${order.ORD_ID}" data-status="${status}">${ACTION[status]}</button>`).join(' '));
			$('#orderModal').modal('show');
		} catch (error) {
			AdminTools.fail(error);
		}
	}

	$('#order-table').on('click', '.order-open', function () {
		open($(this).data('id'));
	});

	$('#orderActions').on('click', 'button', function () {
		const id = $(this).data('id');
		const status = $(this).data('status');
		if (status !== 2 && !confirm(`確定要把訂單 ${id} 改為「${STATUS[status]}」嗎？之後不能再修改。`)) return;
		$('#orderActions button').prop('disabled', true);
		AdminTools.post('/admin/order/status', { id: id, status: status })
			.then(() => AdminTools.toast('訂單狀態已更新'))
			.catch(AdminTools.fail)
			.finally(() => {
				$('#order-table').DataTable().ajax.reload(null, false);
				AdminTools.refresh();
				open(id);
			});
	});

	if (AdminTools.query('ordId')) open(AdminTools.query('ordId'));
});
