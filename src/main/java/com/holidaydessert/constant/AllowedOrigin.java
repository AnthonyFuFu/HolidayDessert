package com.holidaydessert.constant;

import java.util.ArrayList;
import java.util.List;

public class AllowedOrigin {

	public static final String OFFICAIL_HOST = "http://localhost:8080";
	public static final String OFFICAIL_VUE_HOST = "http://localhost:8081";
	
	public static final int PORT_HTML = 8080;   // 有 .html
	public static final int PORT_VUE  = 8081;   // 無 .html
	
    // CorsConfig 使用（setAllowedOrigins 接受 List<String>）
	public static final List<String> OFFICAIL = new ArrayList<String>() {{
        add(OFFICAIL_HOST);
        add(OFFICAIL_VUE_HOST);
    }};
	
    // WebSocketConfig 使用（setAllowedOrigins 接受 String...）
    public static final String[] OFFICAIL_ARRAY = OFFICAIL.toArray(new String[0]);

    /**
     * 合併內建的本機來源與設定檔提供的額外來源（例如正式環境的 GitHub Pages 網址）。
     * 額外來源由 app.cors.allowed-origins 設定，容器中可用環境變數 APP_CORS_ALLOWEDORIGINS（逗號分隔）。
     */
    public static List<String> withExtra(String[] extraOrigins) {
        List<String> origins = new ArrayList<String>(OFFICAIL);
        if (extraOrigins != null) {
            for (String origin : extraOrigins) {
                if (origin != null && !origin.isBlank() && !origins.contains(origin.trim())) {
                    origins.add(origin.trim());
                }
            }
        }
        return origins;
    }
    
}
