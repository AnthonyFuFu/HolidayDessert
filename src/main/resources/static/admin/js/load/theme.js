$(function () {
	skinCheck();
    skinChanger();
    activateNotificationAndTasksScroll();

    setSkinListHeightAndScroll(true);
    setSettingListHeightAndScroll(true);
    $(window).resize(function () {
        setSkinListHeightAndScroll(false);
        setSettingListHeightAndScroll(false);
    });
});

//Skin check
function skinCheck() {
	$('.navbar-right .pull-right').on('click', function() {
		let bodyClass = $('body').attr('class');
		let theme = bodyClass.match(/\btheme-(\S+)\b/);
		if (theme) {
			let empTheme = theme[1];
			if (empTheme !== '' && empTheme !== 'null' && empTheme !== null) {
				$('.right-sidebar .choose-skin li').each(function() {
					if ($(this).data('theme') === empTheme) {
						$(this).addClass('active');
					}
				});
			}
		}
	})
}

//Skin changer
function skinChanger() {
    $('.right-sidebar .choose-skin li').on('click', function () {
        let $body = $('body');
        let $this = $(this);
        let empTheme = $this.data('theme');
        let existTheme = $('.right-sidebar .choose-skin li.active').data('theme');
        
        $('.right-sidebar .choose-skin li').removeClass('active');
        $body.removeClass('theme-' + existTheme);
        $this.addClass('active');
        $body.addClass('theme-' + empTheme);
        
		updateTheme(empTheme);
    });
}

function updateTheme(empTheme) {
	$.ajax({
		url: "/admin/updateTheme",
		cache: false,
		async: false,
		type: "POST",
		data: {
			empTheme: empTheme
		}
	});
}

//Skin tab content set height and show scroll
function setSkinListHeightAndScroll(isFirstTime) {
    var height = $(window).height() - ($('.navbar').innerHeight() + $('.right-sidebar .nav-tabs').outerHeight());
    var $el = $('.choose-skin');

    if (!isFirstTime){
      $el.slimScroll({ destroy: true }).height('auto');
      $el.parent().find('.slimScrollBar, .slimScrollRail').remove();
    }

    $el.slimscroll({
        height: height + 'px',
        color: 'rgba(0,0,0,0.5)',
        size: '6px',
        alwaysVisible: false,
        borderRadius: '0',
        railBorderRadius: '0'
    });
}

//Setting tab content set height and show scroll
function setSettingListHeightAndScroll(isFirstTime) {
    var height = $(window).height() - ($('.navbar').innerHeight() + $('.right-sidebar .nav-tabs').outerHeight());
    var $el = $('.right-sidebar .demo-settings');

    if (!isFirstTime){
      $el.slimScroll({ destroy: true }).height('auto');
      $el.parent().find('.slimScrollBar, .slimScrollRail').remove();
    }

    $el.slimscroll({
        height: height + 'px',
        color: 'rgba(0,0,0,0.5)',
        size: '6px',
        alwaysVisible: false,
        borderRadius: '0',
        railBorderRadius: '0'
    });
}

//Activate notification and task dropdown on top right menu
function activateNotificationAndTasksScroll() {
    $('.navbar-right .dropdown-menu .body .menu').slimscroll({
        height: '254px',
        color: 'rgba(0,0,0,0.5)',
        size: '4px',
        alwaysVisible: false,
        borderRadius: '0',
        railBorderRadius: '0'
    });
}
