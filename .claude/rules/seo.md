---
paths:
  - "src/main/resources/static/*.html"
  - "src/main/resources/static/robots.txt"
  - "src/main/resources/static/sitemap.xml"
  - "src/main/resources/templates/**"
---

# SEO 與 Meta 管理

- 這個專案的前台是搜尋引擎收錄的正式版本，Vue 版的 canonical 也指向這裡。
- 公開頁面的 `<head>` 要有：不重複的標題（「頁面名稱｜假日甜點」）、description、canonical、完整的 `og:*`、`twitter:card`。直接寫在 HTML，不用 JavaScript 產生。
- 個人頁面、後台與錯誤頁加 `noindex`；找不到的網址要回傳真正的 404 狀態碼。
- 新增或移除公開頁面時，同步修改 `sitemap.xml`、`robots.txt` 與 Vue 的 `src/constants/seo.js`。
- 標題與內文用文字，不放在圖片裡；不堆疊關鍵字，不寫不實的評價或價格。
