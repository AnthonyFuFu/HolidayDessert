// 會員管理的「聯絡表單」與「顧客評論」
$(function () {
	const language = {
		sLengthMenu: '顯示 _MENU_ 筆',
		sZeroRecords: '目前無資料',
		sEmptyTable: '目前無資料',
		sLoadingRecords: '讀取中...',
		sInfo: '目前顯示： 第 _START_ 筆 到 第 _END_ 筆， 共有 _TOTAL_ 筆',
		sInfoEmpty: '找尋不到相關資料',
		sInfoFiltered: '(已過濾 _MAX_ 筆)',
		sSearch: '搜尋：',
		oPaginate: { sPrevious: '上一頁', sNext: '下一頁' }
	};

	let newestForm = 0;

	function markFormsSeen() {
		if (!newestForm || !$('#form_animation').hasClass('active')) return;
		AdminTools.post('/admin/member/formsSeen', { id: newestForm }).then(AdminTools.refresh).catch(AdminTools.fail);
	}

	$('#form-table').DataTable({
		bAutoWidth: false,
		ajax: '/admin/member/forms',
		aaSorting: [],
		oLanguage: language,
		columns: [
			{ data: 'FORM_CREATE_TIME', render: (data, type, row) => Number(row.NEW_FORM) ? `<span class="label label-danger">新</span> ${data}` : data },
			{ data: 'FORM_CREATE_BY', defaultContent: '' },
			{ data: 'FORM_PHONE', defaultContent: '' },
			{ data: 'FORM_EMAIL' },
			{ data: 'FORM_CONTENT', defaultContent: '' }
		],
		initComplete: function (table, json) {
			newestForm = json.data.length ? json.data[0].FORM_ID : 0;
			markFormsSeen();
		}
	});
	$('a[href="#form_animation"]').on('shown.bs.tab', markFormsSeen);

	const $comments = $('#comment-table');
	$comments.DataTable({
		bAutoWidth: false,
		ajax: '/admin/member/comments',
		aaSorting: [],
		oLanguage: language,
		columns: [
			{ data: 'CMT_CREATE_TIME' },
			{ data: 'CMT_CREATE_BY', defaultContent: '' },
			{ data: 'CMT_CONTENT', defaultContent: '' },
			{
				data: 'VISIBLE',
				orderable: false,
				render: (data, type, row) => {
					const visible = Number(data) === 1;
					return `${visible ? '顯示中' : '未顯示'} <button type="button" class="btn btn-xs btn-default comment-status" data-id="${row.CMT_ID}" data-status="${visible ? 0 : 1}">${visible ? '隱藏' : '顯示'}</button>`;
				}
			}
		]
	});
	$comments.on('click', '.comment-status', function () {
		AdminTools.post('/admin/member/commentStatus', { id: $(this).data('id'), status: $(this).data('status') })
			.then(() => {
				$comments.DataTable().ajax.reload(null, false);
				AdminTools.toast('已更新');
			})
			.catch(AdminTools.fail);
	});
});
