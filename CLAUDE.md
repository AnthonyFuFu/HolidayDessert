# 假日甜點 HolidayDessert（後端、Java 版前台與後台）

甜點電商、後台管理與搶票系統。Java 17、Spring Boot 4.2、MySQL、Redis。功能與搶票設計見 `README.md`。Vue 版前台是另一個專案 `holiday-dessert`（全小寫）。

## 開發憲法

- Controller 只處理 HTTP，Service 負責規則與交易，Repository／Dao 只存取資料。一個類別只做其中一件事。
- 前台是多頁網站（MPA）的靜態 HTML 加 Vue 2，後台是 Thymeleaf 伺服器渲染；不引入前端打包工具。
- 金額、庫存、權限只相信後端算出來的結果。
- 每個會讀取資料的畫面都要處理四種狀態：載入中、沒有資料、失敗、成功。四種都要實際看過。
- 規範互相衝突時的順序：安全與資料正確、使用者能不能用（含無障礙）、效能、寫法一致。
- 先用最簡單的做法。同樣的東西出現第二次才抽共用，真的有多種做法才用設計模式。
- 新寫的程式必須符合規範。各份規範最後的「尚未達到」是舊程式的落差：改到那裡時提出來，由使用者決定要不要一起改；補好後刪掉那一行。

各主題的規範，改到相關檔案時會自動載入；設計新功能前，先讀相關的幾份：

- `.claude/rules/architecture.md`：系統設計：分層與高併發
- `.claude/rules/api-design.md`：API 設計
- `.claude/rules/data-access.md`：資料存取與資料庫
- `.claude/rules/error-handling.md`：錯誤處理與紀錄
- `.claude/rules/security.md`：安全設計
- `.claude/rules/frontend.md`：前台與後台：版型、元件與渲染方式
- `.claude/rules/ui-quality.md`：響應式設計與無障礙設計
- `.claude/rules/seo.md`：SEO 與 Meta 管理
- `.claude/rules/testing.md`：測試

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

## 發布

push 到 `master` 後，CI 會測試並建立版本 tag `1.0.N`；正式站由 `ApplicationDelivery` 專案的 `scripts/release.sh holiday-dessert 1.0.N` 部署。
