$(function() {
	$('#member-table').DataTable({
        responsive: true,
        bAutoWidth: false,
		serverSide: true,
		processing: true,
		ordering: true,
        ajax: "memberTables",
        oSearch: { sSearch: AdminTools.query('q') },
        aaSorting: [],
        oLanguage: {
			sProcessing: "處理中...",
			sLengthMenu: "顯示 _MENU_ 筆",
			sZeroRecords: "目前無資料",
			sEmptyTable: "目前無資料",
			sInfo: "目前顯示： 第 _START_ 筆 到 第 _END_ 筆， 共有 _TOTAL_ 筆",
			sInfoEmpty: "找尋不到相關資料",
			sInfoFiltered: "(已過濾 _MAX_ 筆)",
			sSearch: "搜尋：",
			oPaginate: {
				sFirst: "First",
				sPrevious: "上一頁",
				sNext: "下一頁",
				sLast: "Last"
			},
			select: {
				rows: {
					_: "，已選擇 %d 筆"
				}
			}
		},
		select: {
			style: 'multi'
		},
		columnDefs: [
			{
				targets: [0],
				data: "MEM_ID",
				searching: false,
				orderable: true,
				render: function(data, type, row, meta) {
					return row.MEM_ID;
				}
			},
			{
				targets: [1],
				data: "MEM_NAME",
				searching: false,
				orderable: true,
				render: function(data, type, row, meta) {
					return row.MEM_NAME;
				}
			},
			{
				targets: [2],
				data: "MEM_ACCOUNT",
				searching: false,
				orderable: true,
				render: function(data, type, row, meta) {
					return row.MEM_ACCOUNT;
				}
			},
			{
				targets: [3],
				data: "MEM_PHONE",
				searching: false,
				orderable: true,
				render: function(data, type, row, meta) {
					return row.MEM_PHONE;
				}
			},
			{
				targets: [4],
				data: "MEM_EMAIL",
				searching: false,
				orderable: true,
				render: function(data, type, row, meta) {
					return row.MEM_EMAIL;
				}
			},
			{
				targets: [5],
				data: "MEM_ADDRESS",
				searching: false,
				orderable: true,
				render: function(data, type, row, meta) {
					return row.MEM_ADDRESS;
				}
			},
			{
				targets: [6],
				data: "MEM_BIRTHDAY",
				searching: false,
				orderable: true,
				render: function(data, type, row, meta) {
					return row.MEM_BIRTHDAY;
				}
			},
			{
				targets: [7],
				data: "GENDER",
				searching: false,
				orderable: true,
				render: function(data, type, row, meta) {
					return row.GENDER;
				}
			},
			{
				targets: [8],
				data: "MEM_STATUS",
				searching: false,
				orderable: false,
				render: function(data, type, row, meta) {
					const active = Number(data) === 1;
					return `${active ? '正常' : '停權'} <button type="button" class="btn btn-xs btn-default member-status" data-id="${row.MEM_ID}" data-status="${active ? 0 : 1}">${active ? '停權' : '恢復'}</button>`;
				}
			}
		],
		columns: [
			{
				data: "MEM_ID",
				defaultContent: ""
			},
			{
				data: "MEM_NAME",
				defaultContent: ""
			},
			{
				data: "MEM_ACCOUNT",
				defaultContent: ""
			},
			{
				data: "MEM_PHONE",
				defaultContent: ""
			},
			{
				data: "MEM_EMAIL",
				defaultContent: ""
			},
			{
				data: "MEM_ADDRESS",
				defaultContent: ""
			},
			{
				data: "MEM_BIRTHDAY",
				defaultContent: ""
			},
			{
				data: "GENDER",
				defaultContent: ""
			},
			{
				data: "MEM_STATUS",
				defaultContent: ""
			}
		]
    });

	$('#member-table').on('click', '.member-status', function() {
		const status = $(this).data('status');
		if (status === 0 && !confirm('停權後這位會員不能登入、下訂單或傳訊息，確定要停權嗎？')) return;
		AdminTools.post('/admin/member/status', { id: $(this).data('id'), status: status })
			.then(() => {
				$('#member-table').DataTable().ajax.reload(null, false);
				AdminTools.toast(status === 0 ? '已停權' : '已恢復');
			})
			.catch(AdminTools.fail);
	});
});
