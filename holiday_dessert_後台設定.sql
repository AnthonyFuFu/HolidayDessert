-- 既有資料庫升級用：新增後台設定表。可以重複執行，不會動到其他資料
USE holiday_dessert;

CREATE TABLE IF NOT EXISTS system_setting(
SET_KEY VARCHAR(60) NOT NULL PRIMARY KEY COMMENT '設定名稱(shop.* 店家共用 emp.員工ID.* 員工個人)',
SET_VALUE VARCHAR(200) NOT NULL COMMENT '設定值'
) COMMENT='後台設定';
