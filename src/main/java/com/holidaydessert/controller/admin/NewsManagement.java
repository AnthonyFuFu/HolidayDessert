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

import com.holidaydessert.dto.BannerForm;
import com.holidaydessert.dto.NewsForm;
import com.holidaydessert.model.Banner;
import com.holidaydessert.model.News;
import com.holidaydessert.service.BannerService;
import com.holidaydessert.service.CommonService;
import com.holidaydessert.service.NewsService;
import com.holidaydessert.service.PromotionService;
import static com.holidaydessert.constant.BuildPath.*;
import static com.holidaydessert.utils.ControllerUtil.*;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/news")
@Hidden
@RequiredArgsConstructor
public class NewsManagement {
	
	private final NewsService newsService;

	private final PromotionService promotionService;
	
	private final BannerService bannerService;

	private final CommonService commonService;

	
	@RequestMapping(value = "/list", method = { RequestMethod.GET, RequestMethod.POST })
	public String list(Model model) {
		
		List<Map<String, Object>> newsList = newsService.getListForBanner();
		
		for (int i = 0; i < newsList.size(); i++) {
			Banner banner = new Banner();
			banner.setNewsId(newsList.get(i).get("NEWS_ID").toString());
			List<Map<String, Object>> bannerList = bannerService.list(banner);
			newsList.get(i).put("bannerList", bannerList);
		}
		model.addAttribute("newsList", newsList);
		return "admin/news/list";

	}
	
	@ResponseBody
	@GetMapping("/newsTables")
	public Map<String, Object> newsTables(@RequestParam Map<String, String> params) {
		return newsService.list(params);
	}

	@RequestMapping(value = "/addNews" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addNews(Model model) {

		model.addAttribute("promotionList", safe("promotionList", promotionService::getList, Collections.emptyList()));
		model.addAttribute("news", new News());
		return "admin/news/newsForm";
	}
	
	@RequestMapping(value = "/updateNews" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateNews(@RequestParam String newsId, Model model) {

		model.addAttribute("promotionList", safe("promotionList", promotionService::getList, Collections.emptyList()));
		model.addAttribute("news", newsService.getData(newsId));
		return "admin/news/newsForm";
	}
	
	@PostMapping("/newsAddSubmit")
	public String newsAddSubmit(@ModelAttribute NewsForm form, Model model) {

		return addSubmit(model, ADMIN_NEWS_LIST, () -> newsService.add(form.toEntity()));
	}
	
	@PostMapping("/newsUpdateSubmit")
	public String newsUpdateSubmit(@ModelAttribute NewsForm form, Model model) {

		return updateSubmit(model, ADMIN_NEWS_LIST, () -> newsService.update(form.toEntity()));
	}

	@RequestMapping(value = "/editBanner" , method = {RequestMethod.GET, RequestMethod.POST})
	public String editBanner(@RequestParam String newsId, Model model) {

		model.addAttribute("news", newsService.getData(newsId));
		model.addAttribute("bannerList", bannerService.list(Banner.builder().newsId(newsId).build()));
		return "admin/news/editBanner";
	}

	@RequestMapping(value = "/addBanner" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addBanner(@RequestParam(required = false) String newsId, Model model) {

		News newsData = newsService.getData(newsId);
		Banner banner = new Banner();
		banner.setNewsId(newsData.getNewsId());
		banner.setNewsName(newsData.getNewsName());
		model.addAttribute("newsList", safe("newsList", newsService::getList, Collections.emptyList()));
		model.addAttribute("banner", banner);
		return "admin/news/bannerForm";
	}
	
	@RequestMapping(value = "/updateBanner" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateBanner(@RequestParam String banId, Model model) {

		model.addAttribute("banner", bannerService.getData(banId));
		return "admin/news/bannerForm";
	}
	

	@PostMapping("/bannerAddSubmit")
	public String bannerAddSubmit(@ModelAttribute BannerForm form,
			@RequestParam MultipartFile imageFile, Model model) {

		Banner banner = form.toEntity();
		return addSubmit(model, adminBannerPath(banner.getNewsId()), () -> {
			String uploadPath = buildUploadPath(BANNER_IMAGE_FOLDER);
			banner.setBanImage(commonService.saveByDateNameUploadedFiles(imageFile, uploadPath));
			banner.setBanPicture(BANNER_WEB_PATH + banner.getBanImage());
			bannerService.add(banner);
		});
	}

	@PostMapping("/bannerUpdateSubmit")
	public String bannerUpdateSubmit(@ModelAttribute BannerForm form,
			@RequestParam MultipartFile imageFile,
			@RequestParam(required = false) String originalImage, Model model) {

		Banner banner = form.toEntity();
		return updateSubmit(model, adminBannerPath(banner.getNewsId()), () -> {
			// 若原image_url 不為空且無新檔案名稱，則image_url 設為原始image_url
			if (originalImage != null && imageFile.getOriginalFilename().equals("")) {
				banner.setBanImage(originalImage);
			} else {
				String uploadPath = buildUploadPath(BANNER_IMAGE_FOLDER);
				commonService.deleteUploadedFiles(originalImage, uploadPath);
				banner.setBanImage(commonService.saveByDateNameUploadedFiles(imageFile, uploadPath));
			}
			banner.setBanPicture(BANNER_WEB_PATH + banner.getBanImage());
			bannerService.update(banner);
		});
	}

	@ResponseBody
	@PostMapping("/bannerDelete")
	public String bannerDelete(@RequestParam String banId) {
		
		Banner banner = bannerService.getData(banId);
		bannerService.delete(banner);
		
		return "editBanner?newsId="+banner.getNewsId();
	}
	
}
