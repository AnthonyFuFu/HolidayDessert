package com.holidaydessert.controller.admin;

import java.util.Collections;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.holidaydessert.dto.CouponForm;
import com.holidaydessert.model.Coupon;
import com.holidaydessert.service.CommonService;
import com.holidaydessert.service.CouponService;
import com.holidaydessert.service.MemberCouponService;
import com.holidaydessert.service.MemberService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import static com.holidaydessert.constant.BuildPath.*;
import static com.holidaydessert.utils.ControllerUtil.*;

@Controller
@RequestMapping("/admin/coupon")
@Hidden
@RequiredArgsConstructor
public class CouponManagement {

	private final CouponService couponService;

	private final MemberCouponService memberCouponService;

	private final CommonService commonService;
	
	private final MemberService memberService;
	
	@RequestMapping(value = "/list", method = { RequestMethod.GET, RequestMethod.POST })
	public String list() {
		
		return "admin/coupon/list";
	}
	
	@ResponseBody
	@GetMapping("/couponTables")
	public Map<String, Object> couponTables(@RequestParam Map<String, String> params) {
		return couponService.list(params);
	}

	@ResponseBody
	@GetMapping("/memberCouponTables")
	public Map<String, Object> memberCouponTables(@RequestParam Map<String, String> params) {
		return memberCouponService.list(params);
	}
	
	@ResponseBody
	@GetMapping("/issueCouponTables")
	public Map<String, Object> issueCouponTables(@RequestParam Map<String, String> params) {
		return memberService.issueCouponList(params);
	}
	
	@RequestMapping(value = "/addCoupon" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addCoupon(Model model) {

		model.addAttribute("coupon", new Coupon());
		return "admin/coupon/couponForm";
	}
	
	@RequestMapping(value = "/updateCoupon" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateCoupon(@RequestParam String cpId, Model model) {

		model.addAttribute("coupon", couponService.getData(cpId));
		return "admin/coupon/couponForm";
	}
	
	@PostMapping("/couponAddSubmit")
	public String couponAddSubmit(@ModelAttribute CouponForm form,
			@RequestParam MultipartFile imageFile, Model model) {

		Coupon coupon = form.toEntity();
		return addSubmit(model, ADMIN_COUPON_LIST, () -> {
			String uploadPath = buildUploadPath(COUPON_IMAGE_FOLDER);
			coupon.setCpImage(commonService.saveByDateNameUploadedFiles(imageFile, uploadPath));
			coupon.setCpPicture(COUPON_WEB_PATH + coupon.getCpImage());
			couponService.add(coupon);
		});
	}
	
	@PostMapping("/couponUpdateSubmit")
	public String couponUpdateSubmit(@ModelAttribute CouponForm form,
			@RequestParam MultipartFile imageFile,
			@RequestParam(required = false) String originalImage, Model model) {

		Coupon coupon = form.toEntity();
		return updateSubmit(model, ADMIN_COUPON_LIST, () -> {
			// 若原image_url 不為空且無新檔案名稱，則image_url 設為原始image_url
			if (originalImage != null && imageFile.getOriginalFilename().equals("")) {
				coupon.setCpImage(originalImage);
			} else {
				String uploadPath = buildUploadPath(COUPON_IMAGE_FOLDER);
				commonService.deleteUploadedFiles(originalImage, uploadPath);
				coupon.setCpImage(commonService.saveByDateNameUploadedFiles(imageFile, uploadPath));
			}
			coupon.setCpPicture(COUPON_WEB_PATH + coupon.getCpImage());
			couponService.update(coupon);
		});
	}

	@RequestMapping(value = "/issueCoupon" , method = {RequestMethod.GET, RequestMethod.POST})
	public String issueCoupon(Model model) {

		model.addAttribute("couponList", safe("couponList", couponService::getList, Collections.emptyList()));
		return "admin/coupon/memberCouponForm";
	}

	@PostMapping("/issueDailyCouponSubmit")
	public String issueDailyCouponSubmit(@RequestParam(required = false) String members,
			@RequestParam(required = false) String couponId, Model model) {

		Coupon coupon = new Coupon();
		coupon.setCpId(couponId);
		return addSubmit(model, ADMIN_COUPON_LIST, () -> memberCouponService.batchAddOneDayCoupon(coupon, members != null ? members.split(",") : null));
	}

	@PostMapping("/issueWeeklyCouponSubmit")
	public String issueWeeklyCouponSubmit(@RequestParam(required = false) String members,
			@RequestParam(required = false) String couponId, Model model) {

		Coupon coupon = new Coupon();
		coupon.setCpId(couponId);
		return addSubmit(model, ADMIN_COUPON_LIST, () -> memberCouponService.batchAddOneWeekCoupon(coupon, members != null ? members.split(",") : null));
	}

}
