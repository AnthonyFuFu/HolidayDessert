# 系統設計：分層與高併發

| 層 | 位置 | 負責 | 不可以 |
| --- | --- | --- | --- |
| 入口 | `controller/` | 路徑、輸入檢查、回應格式 | 寫商業規則或 SQL |
| 規則 | `service/` | 商業規則、交易、跨表處理 | 使用 `HttpServletRequest`、組 HTML |
| 資料 | `repository/`、`dao/` | 查詢與寫入 | 判斷權限 |
| 傳遞 | `dto/` | 請求與回應的格式 | 對應資料表 |
| 實體 | `model/` | 對應資料表 | 直接回傳給前台 |

- 依賴用建構子注入（`@RequiredArgsConstructor`），不用欄位 `@Autowired`；不能循環依賴。
- 一次修改多張表的方法加 `@Transactional`。寄信、呼叫外部服務、上傳檔案不要放在交易裡面。
- 會被同時修改的資料要先決定怎麼避免衝突：訂單用 `FOR UPDATE` 鎖定，票種用 `@Version`，搶票用 Redis Lua。用到哪一種，要能說明原因。
- 會被重複送出的操作（下單、付款、搶票）要能承受重送，不會產生兩筆。
- 快取要有到期時間，並說明資料改變時怎麼更新；Redis 不能是唯一的資料來源，搶票結果最後要寫回 MySQL。
- 正式站目前一個實例。新功能不要把必須共用的狀態放在 JVM 的記憶體，需要時放 Redis。

## 本專案的做法

- 前後端傳遞的資料放 `dto/`，優先用 `record`；`model/` 只放資料表實體，表單不要直接綁到實體。
- 新的 API 參考 `RecipientController`：以 HTTP 方法區分動作、`@Valid` 檢查輸入、回傳 `ApiReturnObject`。
- 要給使用者看的錯誤丟 `ShopException`，由 `ApiExceptionAdvice` 轉成 JSON。
- 會員身分一律用 `CurrentMember.requireId`，員工用 `AdminSession.requireEmployee`；不要相信前端傳來的會員或員工 ID。
- **新增後台功能**要同時改 `AdminAuthInterceptor.FUNCTIONS` 與 SQL 的 `emp_function`；只改一邊，任何登入的員工都能使用。
- 會修改資料的網址不接受 `GET`。這裡沒有 CSRF Token，靠 CORS 允許清單阻擋。
- 搶票的扣票與配位只在 Redis Lua Script 完成（`TicketConstant`），不要拆成多個 Redis 指令，會超賣。
