---
paths:
  - "src/main/java/**"
  - "src/main/resources/templates/error.html"
  - "src/main/resources/static/front/js/**"
---

# 錯誤處理與紀錄

- 預期內的錯誤（庫存不足、重複、找不到）丟 `ShopException`，訊息要讓使用者知道下一步。
- 預期外的錯誤不要攔截後忽略；讓統一處理回傳 500，回應不能包含堆疊、SQL 或類別名稱。
- 紀錄用 `@Slf4j`，不用 `System.out` 與 `printStackTrace`；要記錄例外本身與相關 ID，不能記錄密碼、Token 與完整個資。
- 呼叫外部服務要設定逾時；失敗時不能拖垮主要流程，例如寄信失敗不影響訂單。
- 網頁錯誤用 `templates/error.html`，API 錯誤回 JSON，兩者不能混用。
- 前台的 `api()` 丟出的 `message` 可以直接顯示；沒有資料與讀取失敗的文字要不同。

## 尚未達到

- `ApiExceptionAdvice` 沒有處理未預期的例外，API 出錯時的格式與其他錯誤不同。
- 還有約 25 處使用 `System.out` 或 `printStackTrace`。
