package com.holidaydessert.service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.holidaydessert.dao.ProductCollectionDao;
import com.holidaydessert.model.ApiReturnObject;
import com.holidaydessert.model.ProductCollection;
import com.holidaydessert.repository.ProductCollectionRepository;
import com.holidaydessert.utils.PageableUtil;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductCollectionService {

	private final ProductCollectionDao productCollectionDao;
	
	private final ProductCollectionRepository productCollectionRepository;
	
	// =============================================
	// back
	// =============================================
	public Map<String, Object> list(Map<String, String> dataTableParams) {
		ProductCollection condition = new ProductCollection();
		condition.setStart(dataTableParams.getOrDefault("start", "0"));
		condition.setLength(dataTableParams.getOrDefault("length", "10"));
		condition.setSearchText(PageableUtil.getSearchValue(dataTableParams));
		return PageableUtil.buildDataTable(productCollectionDao.list(condition), productCollectionDao.getCount(condition), PageableUtil.getDraw(dataTableParams));
	}
	
	public void add(ProductCollection productCollection) {
		productCollectionDao.add(productCollection);
	}
	
	public void update(ProductCollection productCollection) {
		productCollectionDao.update(productCollection);
	}
	
	public void takeDown(ProductCollection productCollection) {
		productCollectionDao.takeDown(productCollection);
	}
	
	public ProductCollection getData(ProductCollection productCollection) {
		// 查無資料時回傳空的 ProductCollection（Controller 會直接取用欄位）
		return productCollectionRepository.findDataById(productCollection.getPdcId()).orElseGet(ProductCollection::new);
	}
	
	public List<Map<String, Object>> getList() {
		return productCollectionDao.getList();
	}

	// =============================================
	// front
	// =============================================
	public ApiReturnObject getAllPdcList() {
	    List<Map<String, Object>> list = productCollectionRepository.getAllPdcList();
	    if (list.isEmpty()) {
	        return ApiReturnObject.success("查無商品分類清單", null);
	    }
	    return ApiReturnObject.success("取得商品分類清單成功", list);
	}
	
	public ApiReturnObject getPdByPdcName(String pdcName) {
	    List<Map<String, Object>> list = productCollectionRepository.getPdByPdcName(pdcName);
	    if (list.isEmpty()) {
	        return ApiReturnObject.success("查無商品分類", null);
	    }
	    return ApiReturnObject.success("取得商品分類成功", list);
	}
	
}
