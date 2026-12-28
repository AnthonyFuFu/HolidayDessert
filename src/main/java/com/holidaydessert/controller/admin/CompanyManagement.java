package com.holidaydessert.controller.admin;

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

import com.holidaydessert.dto.CompanyForm;
import com.holidaydessert.dto.DepartmentForm;
import com.holidaydessert.model.CompanyInformation;
import com.holidaydessert.model.Department;
import com.holidaydessert.service.CompanyInformationService;
import com.holidaydessert.service.DepartmentService;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import static com.holidaydessert.constant.BuildPath.*;
import static com.holidaydessert.utils.ControllerUtil.*;

@Controller
@RequestMapping("/admin/company")
@Hidden
@RequiredArgsConstructor
public class CompanyManagement {
	
	private final CompanyInformationService companyInformationService;
	
	private final DepartmentService departmentService;
	
	@RequestMapping(value = "/list", method = { RequestMethod.GET, RequestMethod.POST })
	public String list() {
		
		return "admin/company/list";
	}
	
	@ResponseBody
	@GetMapping("/companyTables")
	public Map<String, Object> companyTables(@RequestParam Map<String, String> params) {
		return companyInformationService.list(params);
	}
	
	@ResponseBody
	@GetMapping("/departmentTables")
	public Map<String, Object> departmentTables(@RequestParam Map<String, String> params) {
		return departmentService.list(params);
	}

	@RequestMapping(value = "/addCompany" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addCompany(Model model) {

		model.addAttribute("companyInformation", new CompanyInformation());
		return "admin/company/companyForm";
	}
	
	@RequestMapping(value = "/updateCompany" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateCompany(@RequestParam String comId, Model model) {

		model.addAttribute("companyInformation", companyInformationService.getData(comId));
		return "admin/company/companyForm";
	}

	@PostMapping("/companyAddSubmit")
	public String companyAddSubmit(@ModelAttribute CompanyForm form, Model model) {

		return addSubmit(model, ADMIN_COMPANY_LIST, () -> companyInformationService.add(form.toEntity()));
	}
	
	@PostMapping("/companyUpdateSubmit")
	public String companyUpdateSubmit(@ModelAttribute CompanyForm form, Model model) {

		return updateSubmit(model, ADMIN_COMPANY_LIST, () -> companyInformationService.update(form.toEntity()));
	}
	
	@RequestMapping(value = "/addDepartment" , method = {RequestMethod.GET, RequestMethod.POST})
	public String addDepartment(Model model) {

		model.addAttribute("department", new Department());
		return "admin/company/departmentForm";
	}
	
	@RequestMapping(value = "/updateDepartment" , method = {RequestMethod.GET, RequestMethod.POST})
	public String updateDepartment(@RequestParam String deptId, Model model) {

		model.addAttribute("department", departmentService.getData(deptId));
		return "admin/company/departmentForm";
	}

	@PostMapping("/departmentAddSubmit")
	public String departmentAddSubmit(@ModelAttribute DepartmentForm form, Model model) {

		return addSubmit(model, ADMIN_COMPANY_LIST, () -> departmentService.add(form.toEntity()));
	}
	
	@PostMapping("/departmentUpdateSubmit")
	public String departmentUpdateSubmit(@ModelAttribute DepartmentForm form, Model model) {

		return updateSubmit(model, ADMIN_COMPANY_LIST, () -> departmentService.update(form.toEntity()));
	}
	
}
