---
paths:
  - "src/main/java/**/repository/**"
  - "src/main/java/**/dao/**"
  - "src/main/java/**/model/**"
  - "*.sql"
---

# 資料存取與資料庫

- SQL 參數一律用 `?` 或具名參數，不能串接使用者輸入。
- 不在迴圈裡查詢（N+1）；用 JOIN 或 `IN` 一次取得。
- 只查需要的欄位。`WHERE`、`JOIN`、`ORDER BY` 常用的欄位要有索引。
- 必須唯一的資料用資料庫的唯一鍵保證，不能只靠程式先查再寫。
- 實體的關聯用延遲載入；離開交易前就轉成 DTO。

## 本專案的做法

- 建表與示範資料只有上面那一份 SQL；`ddl-auto` 是 `none`，新增欄位要自己寫進去。
- MySQL 在 Linux 上會區分資料表名稱的大小寫，要與檔案一致。
