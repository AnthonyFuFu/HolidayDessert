---
paths:
  - "src/main/resources/static/**"
  - "src/main/resources/templates/**"
---

# 前台與後台：版型、元件與渲染方式

- 渲染方式固定：前台是 MPA，每頁一個 `.html`；後台是 Thymeleaf SSR。不要把前台改成 SPA，SPA 版本是 Vue 專案。
- 版型與內容分開：前台的導覽列、頁尾、客服放 `static/load/`，由 `site.js` 載入；後台的側欄、CSS、JS 放 `templates/admin/load/` 的 fragment。頁面不能複製一份。
- 一頁對應一個 `front/js/<頁面>.js`；兩頁以上使用的功能放 `site.js`。
- 狀態：共用的會員與購物車在 `Site.site`，只由 `site.js` 的函式修改；單頁資料放該頁的 `data`；分類與搜尋字放網址參數。
- 第三方程式只在需要的頁面載入，放頁尾或加 `defer`；清單圖片加 `loading="lazy"`。
- 後台資料表格用伺服器分頁，不能一次載入全部資料。

## 尚未達到

- 前台各頁的 `<script>` 都放在 `<head>` 而且沒有 `defer`，會延後畫面出現。

## 與 Vue 專案同步

- 前台功能要兩邊一起改：這裡的 `static/` 頁面與 `front/js/site.js`，對應 Vue 專案的 `src/views/` 與 `src/store/site.js`。
- `front/css/` 的 `header`、`chat`、`shop`、`index`、`login` 五個檔案與 Vue 的 `src/css/` 內容相同（`index`、`login` 只差換行格式），改一邊就要改另一邊。
- 改 API 路徑時，同步更新 Vue 的 `src/constants/Env.js`。
- 這裡的前台是 Vue 2，沒有打包，網址帶 `.html`；Vue 專案是 Vue 3，不能直接複製元件。
