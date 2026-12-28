package com.holidaydessert.controller.admin;

import java.util.Collections;
import java.util.List;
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

import com.holidaydessert.constant.AdminSession;
import com.holidaydessert.dto.ProductCollectionForm;
import com.holidaydessert.dto.ProductForm;
import com.holidaydessert.dto.ProductPicForm;
import com.holidaydessert.model.Product;
import com.holidaydessert.model.ProductCollection;
import com.holidaydessert.model.ProductPic;
import com.holidaydessert.service.CommonService;
import com.holidaydessert.service.ProductCollectionService;
import com.holidaydessert.service.ProductPicService;
import com.holidaydessert.service.ProductService;
import static com.holidaydessert.constant.BuildPath.*;
import static com.holidaydessert.utils.ControllerUtil.*;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/product")
@Hidden
@RequiredArgsConstructor
public class ProductManagement {
	
	private final ProductService productService;
	
	private final ProductCollectionService productCollectionService;
	
	private final ProductPicService productPicService;

	private final CommonService commonService;

	@RequestMapping(value = "/list", method = { RequestMethod.GET, RequestMethod.POST })
	public String list(Model model) {
		
		List<Map<String, Object>> productList = productService.getPicList();
		for (Map<String, Object> product : productList) {
			ProductPic productPic = new ProductPic();
			productPic.setPdId(product.get("PD_ID").toString());
			product.put("productPicList", productPicService.list(productPic));
		}
		
		model.addAttribute("productList", productList);
		return "admin/product/list";

	}
	
	@ResponseBody
	@GetMapping("/productTables")
	public Map<String, Object> productTables(@RequestParam Map<String, String> params) {
		return productService.list(params);
	}
	
	@ResponseBody
	@GetMapping("/productCollectionTables")
	public Map<String, Object> productCollectionTables(@RequestParam Map<String, String> params) {
		return productCollectionService.list(params);
	}

	@RequestMapping(value = "/addProduct" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addProduct(Model model) {

		model.addAttribute("productCollectionList", safe("productCollectionList", productCollectionService::getList, Collections.emptyList()));
		model.addAttribute("product", new Product());
		return "admin/product/productForm";
	}
	
	@RequestMapping(value = "/updateProduct" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateProduct(@RequestParam String pdId, Model model) {

		model.addAttribute("productCollectionList", safe("productCollectionList", productCollectionService::getList, Collections.emptyList()));
		model.addAttribute("product", productService.getData(pdId));
		return "admin/product/productForm";
	}
	
	@PostMapping("/productAddSubmit")
	public String productAddSubmit(@ModelAttribute ProductForm form, HttpServletRequest request, Model model) {

		Product product = form.toEntity();
		String empName = AdminSession.requireEmployee(request).getEmpName();
		product.setPdCreateBy(empName);
		product.setPdUpdateBy(empName);
		return addSubmit(model, ADMIN_PRODUCT_LIST, () -> productService.add(product));
	}
	
	@PostMapping("/productUpdateSubmit")
	public String productUpdateSubmit(@ModelAttribute ProductForm form, HttpServletRequest request, Model model) {

		Product product = form.toEntity();
		product.setPdUpdateBy(AdminSession.requireEmployee(request).getEmpName());
		return updateSubmit(model, ADMIN_PRODUCT_LIST, () -> productService.update(product));
	}
	
	@RequestMapping(value = "/addProductCollection" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addProductCollection(Model model) {

		model.addAttribute("productCollection", new ProductCollection());
		return "admin/product/productCollectionForm";
	}
	
	@RequestMapping(value = "/updateProductCollection" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateProductCollection(@RequestParam String pdcId, Model model) {

		model.addAttribute("productCollection", productCollectionService.getData(pdcId));
		return "admin/product/productCollectionForm";
	}
	
	@PostMapping("/productCollectionAddSubmit")
	public String productCollectionAddSubmit(@ModelAttribute ProductCollectionForm form, Model model) {

		return addSubmit(model, ADMIN_PRODUCT_LIST, () -> productCollectionService.add(form.toEntity()));
	}
	
	@PostMapping("/productCollectionUpdateSubmit")
	public String productCollectionUpdateSubmit(@ModelAttribute ProductCollectionForm form, Model model) {

		return updateSubmit(model, ADMIN_PRODUCT_LIST, () -> productCollectionService.update(form.toEntity()));
	}
	
	@RequestMapping(value = "/editProductPic" , method = {RequestMethod.GET, RequestMethod.POST})
	public String editProductPic(@RequestParam String pdId, Model model) {

		model.addAttribute("product", productService.getData(pdId));
		model.addAttribute("productPicList", productPicService.list(ProductPic.builder().pdId(pdId).build()));
		return "admin/product/editProductPic";
	}
	
	@RequestMapping(value = "/addProductPic" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addProductPic(@RequestParam(required = false) String pdId, Model model) {

		Product productData = productService.getData(pdId);
		ProductPic productPic = new ProductPic();
		productPic.setPdId(productData.getPdId());
		productPic.setPdName(productData.getPdName());
		model.addAttribute("productList", safe("productList", productService::getList, Collections.emptyList()));
		model.addAttribute("productPic", productPic);
		return "admin/product/productPicForm";
	}
	
	@RequestMapping(value = "/updateProductPic" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateProductPic(@RequestParam String pdPicId, Model model) {

		model.addAttribute("productPic", productPicService.getData(pdPicId));
		return "admin/product/productPicForm";
	}
	

	@PostMapping("/productPicAddSubmit")
	public String productPicAddSubmit(@ModelAttribute ProductPicForm form,
			@RequestParam MultipartFile imageFile, Model model) {

		ProductPic productPic = form.toEntity();
		return addSubmit(model, adminProductPicPath(productPic.getPdId()), () -> {
			String uploadPath = buildUploadPath(PRODUCTPIC_IMAGE_FOLDER);
			productPic.setPdImage(commonService.saveByDateNameUploadedFiles(imageFile, uploadPath));
			productPic.setPdPicture(PRODUCTPIC_WEB_PATH + productPic.getPdImage());
			productPicService.add(productPic);
		});
	}

	@PostMapping("/productPicUpdateSubmit")
	public String productPicUpdateSubmit(@ModelAttribute ProductPicForm form,
			@RequestParam MultipartFile imageFile,
			@RequestParam(required = false) String originalImage, Model model) {

		ProductPic productPic = form.toEntity();
		return updateSubmit(model, adminProductPicPath(productPic.getPdId()), () -> {
			// 若原image_url 不為空且無新檔案名稱，則image_url 設為原始image_url
			if (originalImage != null && imageFile.getOriginalFilename().equals("")) {
				productPic.setPdImage(originalImage);
			} else {
				String uploadPath = buildUploadPath(PRODUCTPIC_IMAGE_FOLDER);
				commonService.deleteUploadedFiles(originalImage, uploadPath);
				productPic.setPdImage(commonService.saveByDateNameUploadedFiles(imageFile, uploadPath));
			}
			productPic.setPdPicture(PRODUCTPIC_WEB_PATH + productPic.getPdImage());
			productPicService.update(productPic);
		});
	}

	@ResponseBody
	@PostMapping("/productPicDelete")
	public String productPicDelete(@RequestParam String pdPicId) {
		
		ProductPic productPic = productPicService.getData(pdPicId);
		productPicService.delete(productPic);
		
		return "editProductPic?pdId="+productPic.getPdId();
	}
	
}
