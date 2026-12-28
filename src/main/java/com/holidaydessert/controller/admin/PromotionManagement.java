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

import com.holidaydessert.dto.PromotionDetailForm;
import com.holidaydessert.dto.PromotionForm;
import com.holidaydessert.model.Promotion;
import com.holidaydessert.model.PromotionDetail;
import com.holidaydessert.service.ProductService;
import com.holidaydessert.service.PromotionDetailService;
import com.holidaydessert.service.PromotionService;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import static com.holidaydessert.constant.BuildPath.*;
import static com.holidaydessert.utils.ControllerUtil.*;

@Controller
@RequestMapping("/admin/promotion")
@Hidden
@RequiredArgsConstructor
public class PromotionManagement {
	
	private final PromotionService promotionService;

	private final ProductService productService;
	
	private final PromotionDetailService promotionDetailService;
	
	@RequestMapping(value = "/list", method = { RequestMethod.GET, RequestMethod.POST })
	public String list() {
		
		return "admin/promotion/list";
	}
	
	@ResponseBody
	@GetMapping("/promotionTables")
	public Map<String, Object> promotionTables(@RequestParam Map<String, String> params) {
		return promotionService.list(params);
	}
	
	@ResponseBody
	@GetMapping("/promotionDetailTables")
	public Map<String, Object> promotionDetailTables(@RequestParam Map<String, String> params) {
		return promotionDetailService.list(params);
	}
	
	@ResponseBody
	@RequestMapping(value = "/issuePromotionTables", method = { RequestMethod.GET, RequestMethod.POST })
	public Map<String, Object> issuePromotionTables(@RequestParam Map<String, String> params) {
		return productService.issuePromotionList(params);
	}
	
	@RequestMapping(value = "/addPromotion" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addPromotion(Model model) {

		model.addAttribute("promotion", new Promotion());
		return "admin/promotion/promotionForm";
	}
	
	@RequestMapping(value = "/updatePromotion" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updatePromotion(@RequestParam String pmId, Model model) {

		model.addAttribute("promotion", promotionService.getData(pmId));
		return "admin/promotion/promotionForm";
	}
	
	@PostMapping("/promotionAddSubmit")
	public String promotionAddSubmit(@ModelAttribute PromotionForm form, Model model) {

		return addSubmit(model, ADMIN_PROMOTION_LIST, () -> promotionService.add(form.toEntity()));
	}
	
	@PostMapping("/promotionUpdateSubmit")
	public String promotionUpdateSubmit(@ModelAttribute PromotionForm form, Model model) {

		return updateSubmit(model, ADMIN_PROMOTION_LIST, () -> promotionService.update(form.toEntity()));
	}
	
	@RequestMapping(value = "/issuePromotion" , method = {RequestMethod.GET, RequestMethod.POST})
	public String issuePromotion(Model model) {

		model.addAttribute("promotionList", safe("promotionList", promotionService::getList, Collections.emptyList()));
		return "admin/promotion/promotionDetailForm";
	}

	@PostMapping("/issueDailyPromotionSubmit")
	public String issueDailyPromotionSubmit(@RequestParam(required = false) String products,
			@RequestParam(required = false) String promotionId, Model model) {

		return addSubmit(model, ADMIN_PROMOTION_LIST, () -> {
			promotionDetailService.batchAddOneDayPromotion(promotionService.getData(promotionId), products != null ? products.split(",") : null);
		});
	}

	@PostMapping("/issueWeeklyPromotionSubmit")
	public String issueWeeklyPromotionSubmit(@RequestParam(required = false) String products,
			@RequestParam(required = false) String promotionId, Model model) {

		return addSubmit(model, ADMIN_PROMOTION_LIST, () -> {
			promotionDetailService.batchAddOneWeekPromotion(promotionService.getData(promotionId), products != null ? products.split(",") : null);
		});
	}
	
	@RequestMapping(value = "/addOneProductPromotion" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addOneProductPromotion(Model model) {

		model.addAttribute("productList", safe("productList", productService::issueOneProductList, Collections.emptyList()));
		model.addAttribute("promotionList", safe("promotionList", promotionService::getList, Collections.emptyList()));
		model.addAttribute("promotionDetail", new PromotionDetail());
		return "admin/promotion/oneProductPromotionForm";
	}
	
	@RequestMapping(value = "/updateOneProductPromotion" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateOneProductPromotion(@RequestParam String pmdId, Model model) {

		model.addAttribute("productList", safe("productList", productService::getList, Collections.emptyList()));
		model.addAttribute("promotionList", safe("promotionList", promotionService::getList, Collections.emptyList()));
		model.addAttribute("promotionDetail", promotionDetailService.getData(pmdId));
		return "admin/promotion/oneProductPromotionForm";
	}

	@PostMapping("/oneProductPromotionAddSubmit")
	public String oneProductPromotionAddSubmit(@ModelAttribute PromotionDetailForm form, Model model) {

		return addSubmit(model, ADMIN_PROMOTION_LIST, () -> promotionDetailService.addOne(form.toEntity()));
	}

	@PostMapping("/oneProductPromotionUpdateSubmit")
	public String oneProductPromotionUpdateSubmit(@ModelAttribute PromotionDetailForm form, Model model) {

		return updateSubmit(model, ADMIN_PROMOTION_LIST, () -> promotionDetailService.update(form.toEntity()));
	}
	
}
