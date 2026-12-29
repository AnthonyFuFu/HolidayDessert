# 假日甜點 HolidayDessert（後端、Java 版前台與後台）

甜點電商、後台管理與搶票系統。Java 17、Spring Boot 3.5、MySQL、Redis。功能與搶票設計見 `README.md`。Vue 版前台是另一個專案 `holiday-dessert`（全小寫）。

## 指令

- 啟動：`./mvnw spring-boot:run -Dspring-boot.run.profiles=<profile>`，前台 http://localhost:8080/index.html ，後台 `/admin/index`
- 單一測試類別：`./mvnw test -Dtest=ShopServiceTest`
- 不需要資料庫的測試：`./mvnw test -Dtest='*ServiceTest,*ControllerTest,JWTUtilTest'`
- 完整檢查，與 CI 相同，需要 MySQL、Redis：`SPRING_PROFILES_ACTIVE=local ./mvnw verify -Dtest='!TicketSeckillIntegrationTest'`
- Linux、macOS 第一次先 `chmod +x mvnw`；Windows 用 `mvnw.cmd`

## 必須遵守

- **`holiday_dessert分大小寫.sql` 會先刪除所有資料表再重建。絕對不要對正式資料庫執行整份檔案**；正式站只執行這次新增的語句，並先備份。
- **先問再做**：push、部署、修改正式資料庫，每次都要使用者同意；上一次的同意不能沿用。
- **拉下來就要能跑**：這是面試展示專案。不要移除 `application.yml` 各開發機 profile 的密碼與路徑，也不要更改預設的 `spring.profiles.active`；要動先問。
- **範例程式要保留**：Jasypt、Kafka、AES、OpenAI、OCR、PDF、S3、OpenSearch、高併發練習與它們的測試頁都是參考用的，看起來沒人呼叫也不能刪。
- 正式環境的密碼與金鑰只能由環境變數提供，不能寫進 Git 或顯示在輸出裡。

## 與 Vue 專案同步

- 前台功能要兩邊一起改：這裡的 `static/` 頁面與 `front/js/site.js`，對應 Vue 專案的 `src/views/` 與 `src/store/site.js`。
- `front/css/` 的 `header`、`chat`、`shop`、`index`、`login` 五個檔案與 Vue 的 `src/css/` 內容相同（`index`、`login` 只差換行格式），改一邊就要改另一邊。
- 改 API 路徑時，同步更新 Vue 的 `src/constants/Env.js`。
- 這裡的前台是 Vue 2，沒有打包，網址帶 `.html`；Vue 專案是 Vue 3，不能直接複製元件。

## 程式慣例

- 前後端傳遞的資料放 `dto/`，優先用 `record`；`model/` 只放資料表實體，表單不要直接綁到實體。
- 新的 API 參考 `RecipientController`：以 HTTP 方法區分動作、`@Valid` 檢查輸入、回傳 `ApiReturnObject`。
- 要給使用者看的錯誤丟 `ShopException`，由 `ApiExceptionAdvice` 轉成 JSON。
- 會員身分一律用 `CurrentMember.requireId`，員工用 `AdminSession.requireEmployee`；不要相信前端傳來的會員或員工 ID。
- **新增後台功能**要同時改 `AdminAuthInterceptor.FUNCTIONS` 與 SQL 的 `emp_function`；只改一邊，任何登入的員工都能使用。
- 會修改資料的網址不接受 `GET`。這裡沒有 CSRF Token，靠 CORS 允許清單阻擋。
- 搶票的扣票與配位只在 Redis Lua Script 完成（`TicketConstant`），不要拆成多個 Redis 指令，會超賣。

## 資料庫

- 建表與示範資料只有上面那一份 SQL；`ddl-auto` 是 `none`，新增欄位要自己寫進去。
- MySQL 在 Linux 上會區分資料表名稱的大小寫，要與檔案一致。

## 畫面與測試

- 改畫面要在 1440、768、375 寬度各看一次，確認對齊且沒有橫向捲動；介面不新增 emoji。
- 新增核心類別時，加進 `pom.xml` 的 JaCoCo 清單（行覆蓋率至少 70%）。

## 發布

push 到 `master` 後，CI 會測試並建立版本 tag `1.0.N`；正式站由 `ApplicationDelivery` 專案的 `scripts/release.sh holiday-dessert 1.0.N` 部署。
