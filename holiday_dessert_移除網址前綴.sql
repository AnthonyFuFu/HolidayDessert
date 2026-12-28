-- 網址拿掉 /holidayDessert 之前建立的資料庫，用這份把舊路徑改成新路徑。
-- 只改路徑，不會刪除資料；重複執行也沒關係。
-- 要整個重建的話不用跑這份，直接執行「holiday_dessert分大小寫.sql」（會清空原本的資料）。
USE holiday_dessert;

-- Workbench 預設的安全模式不允許沒有主鍵條件的 UPDATE，先暫時關閉
SET @OLD_SQL_SAFE_UPDATES = @@SQL_SAFE_UPDATES;
SET SQL_SAFE_UPDATES = 0;

-- 後台選單：/holidayDessert/admin/... → /admin/...
UPDATE emp_function SET FUNC_LINK = SUBSTRING(FUNC_LINK, CHAR_LENGTH('/holidayDessert') + 1) WHERE FUNC_LINK LIKE '/holidayDessert/%';

-- 圖片：holidayDessert/admin/upload/... → admin/upload/...
UPDATE employee    SET EMP_PICTURE = SUBSTRING(EMP_PICTURE, CHAR_LENGTH('holidayDessert/') + 1) WHERE EMP_PICTURE LIKE 'holidayDessert/%';
UPDATE product_pic SET PD_PICTURE  = SUBSTRING(PD_PICTURE,  CHAR_LENGTH('holidayDessert/') + 1) WHERE PD_PICTURE  LIKE 'holidayDessert/%';
UPDATE banner      SET BAN_PICTURE = SUBSTRING(BAN_PICTURE, CHAR_LENGTH('holidayDessert/') + 1) WHERE BAN_PICTURE LIKE 'holidayDessert/%';
UPDATE coupon      SET CP_PICTURE  = SUBSTRING(CP_PICTURE,  CHAR_LENGTH('holidayDessert/') + 1) WHERE CP_PICTURE  LIKE 'holidayDessert/%';
UPDATE member      SET MEM_PICTURE = SUBSTRING(MEM_PICTURE, CHAR_LENGTH('holidayDessert/') + 1) WHERE MEM_PICTURE LIKE 'holidayDessert/%';
UPDATE message     SET MSG_PICTURE = SUBSTRING(MSG_PICTURE, CHAR_LENGTH('holidayDessert/') + 1) WHERE MSG_PICTURE LIKE 'holidayDessert/%';
UPDATE `comment`   SET CMT_PICTURE = SUBSTRING(CMT_PICTURE, CHAR_LENGTH('holidayDessert/') + 1) WHERE CMT_PICTURE LIKE 'holidayDessert/%';

SET SQL_SAFE_UPDATES = @OLD_SQL_SAFE_UPDATES;

-- 檢查：兩個數字都應該是 0
SELECT (SELECT COUNT(*) FROM emp_function WHERE FUNC_LINK LIKE '%holidayDessert/%') AS 舊選單,
       (SELECT COUNT(*) FROM product_pic WHERE PD_PICTURE LIKE '%holidayDessert/%')
     + (SELECT COUNT(*) FROM employee WHERE EMP_PICTURE LIKE '%holidayDessert/%') AS 舊圖片;
