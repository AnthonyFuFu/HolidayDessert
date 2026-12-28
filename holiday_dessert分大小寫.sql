-- 檔案是 UTF-8，先指定連線編碼避免中文亂碼
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS holiday_dessert;
USE holiday_dessert;

-- 整個專案只有這一份 SQL：建立資料表、選單權限與示範資料，依序執行完就能啟動網站。
-- 示範資料的日期都以執行當天推算；會員、訂單、留言都是虛構的。
-- 注意：重新執行會清空原本的資料，請不要在有真實資料的資料庫執行。

-- 刪除時先不檢查外鍵，已經有資料的資料庫也能整份重跑（會清空原本的資料）
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS ticket_order;
DROP TABLE IF EXISTS ticket_type;
DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS product_pic;
DROP TABLE IF EXISTS message;
DROP TABLE IF EXISTS chat_room;
DROP TABLE IF EXISTS promotion_detail;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS product_collection;
DROP TABLE IF EXISTS member_coupon;
DROP TABLE IF EXISTS promotion;
DROP TABLE IF EXISTS coupon;
DROP TABLE IF EXISTS main_order;
DROP TABLE IF EXISTS cart;
DROP TABLE IF EXISTS receipt_information;
DROP TABLE IF EXISTS member;
DROP TABLE IF EXISTS authority;
DROP TABLE IF EXISTS emp_function;
DROP TABLE IF EXISTS employee;
DROP TABLE IF EXISTS department;
DROP TABLE IF EXISTS banner;
DROP TABLE IF EXISTS news;
DROP TABLE IF EXISTS company_information;
DROP TABLE IF EXISTS order_detail;
DROP TABLE IF EXISTS fullcalendar;
DROP TABLE IF EXISTS `form`;
DROP TABLE IF EXISTS `comment`;
DROP TABLE IF EXISTS `edit_log`;
DROP TABLE IF EXISTS system_setting;
SET FOREIGN_KEY_CHECKS = 1;
-- ================== CREATE TABLE(會員）================== --

CREATE TABLE `member`(
MEM_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '會員ID',
MEM_NAME VARCHAR(45) NOT NULL COMMENT '姓名',
MEM_ACCOUNT VARCHAR(50) NOT NULL COMMENT '帳號',
MEM_PASSWORD VARCHAR(20) NOT NULL COMMENT '密碼',
MEM_GENDER CHAR(1) COMMENT '性別(f:女 m:男)',
MEM_PHONE VARCHAR(20) COMMENT '電話',
MEM_EMAIL VARCHAR(50) NOT NULL COMMENT '信箱',
MEM_ADDRESS VARCHAR(100) COMMENT '地址',
MEM_BIRTHDAY DATE COMMENT '生日',
MEM_PICTURE VARCHAR(300) COMMENT '會員圖片路徑',
MEM_IMAGE VARCHAR(100) COMMENT '會員圖片名稱',
MEM_STATUS INT(1) DEFAULT(1) COMMENT '會員狀態(1:正常 0:停權)',
MEM_VERIFICATION_STATUS INT(1) DEFAULT(1) COMMENT '會員驗證狀態(1:開通 0:停權)',
MEM_VERIFICATION_CODE VARCHAR(100) COMMENT '會員驗證碼',
MEM_GOOGLE_UID VARCHAR(100) COMMENT '會員googleUid',
CONSTRAINT unikey_MEM_ACCOUNT UNIQUE(MEM_ACCOUNT)
) COMMENT='會員';
INSERT INTO `member`(MEM_NAME, MEM_ACCOUNT, MEM_PASSWORD, MEM_GENDER, MEM_PHONE, MEM_EMAIL,MEM_ADDRESS, MEM_BIRTHDAY,MEM_STATUS,MEM_VERIFICATION_STATUS,MEM_GOOGLE_UID)
VALUES  ('傅勝宏', 'FU830917', '830917', 'm', '0999000000','s9017611@gmail.com','台北市中正區博愛路36號',STR_TO_DATE('1994-09-17','%Y-%m-%d'),1,1,NULL),
		('阿勝', 'ASHENG', '830917', 'f', '0988000000','s9017622@gmail.com','台北市中正區博愛路36號',STR_TO_DATE('1994-09-17','%Y-%m-%d'),1,1,NULL),
        ('傅', 'FU30917', '830917', 'm', '0999000000','s9017633@gmail.com','台北市中正區博愛路36號',STR_TO_DATE('1994-09-17','%Y-%m-%d'),1,1,NULL),
        ('勝', 'FU83917', '830917', 'm', '0999000000','s9017644@gmail.com','台北市中正區博愛路36號',STR_TO_DATE('1994-09-17','%Y-%m-%d'),1,1,NULL),
        ('宏', 'FU83097', '830917', 'm', '0999000000','s9017655@gmail.com','台北市中正區博愛路36號',STR_TO_DATE('1994-09-17','%Y-%m-%d'),1,1,NULL)
        ;
-- 以下 6 位是示範會員（虛構人物，信箱使用不會寄達的 example.com），密碼都是 demo1234
INSERT INTO `member`(MEM_NAME, MEM_ACCOUNT, MEM_PASSWORD, MEM_GENDER, MEM_PHONE, MEM_EMAIL,MEM_ADDRESS, MEM_BIRTHDAY,MEM_PICTURE,MEM_IMAGE,MEM_STATUS,MEM_VERIFICATION_STATUS)
VALUES  ('林小晴', 'demo01', 'demo1234', 'f', '0900000001', 'demo01@example.com', '桃園市中壢區示範路1號', '1996-03-12', 'admin/upload/images/member/demo01.jpg', 'demo01.jpg', 1, 1),
        ('陳柏宇', 'demo02', 'demo1234', 'm', '0900000002', 'demo02@example.com', '桃園市楊梅區示範路2號', '1990-07-25', 'admin/upload/images/member/demo02.jpg', 'demo02.jpg', 1, 1),
        ('張雅筑', 'demo03', 'demo1234', 'f', '0900000003', 'demo03@example.com', '新竹縣湖口鄉示範路3號', '1988-11-03', 'admin/upload/images/member/demo03.jpg', 'demo03.jpg', 1, 1),
        ('黃子軒', 'demo04', 'demo1234', 'm', '0900000004', 'demo04@example.com', '桃園市桃園區示範路4號', '2000-01-18', 'admin/upload/images/member/demo04.jpg', 'demo04.jpg', 1, 1),
        ('吳佳穎', 'demo05', 'demo1234', 'f', '0900000005', 'demo05@example.com', '台北市中山區示範路5號', '1993-05-30', 'admin/upload/images/member/demo05.jpg', 'demo05.jpg', 1, 1),
        ('李承翰', 'demo06', 'demo1234', 'm', '0900000006', 'demo06@example.com', '桃園市平鎮區示範路6號', '1985-09-09', 'admin/upload/images/member/demo06.jpg', 'demo06.jpg', 0, 1);

-- 常用收貨資訊 --
CREATE TABLE receipt_information(
RCP_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '常用收貨資訊ID',
MEM_ID INT NOT NULL COMMENT '會員ID',
RCP_NAME VARCHAR(45) NOT NULL COMMENT '收貨者姓名',
RCP_CVS VARCHAR(255) COMMENT '超商收貨地址',
RCP_ADDRESS VARCHAR(255) COMMENT '收件人地址',
RCP_PHONE VARCHAR(20) NOT NULL COMMENT '收件人聯絡電話',
CONSTRAINT receipt_information_member_fk FOREIGN KEY (MEM_ID) REFERENCES member(MEM_ID)
) COMMENT='常用收貨資訊';
INSERT INTO receipt_information(MEM_ID,RCP_NAME,RCP_CVS,RCP_ADDRESS,RCP_PHONE)
VALUES (1,'傅勝宏','全家中壢中山店',NULL,'0999000000'),
       (6,'林小晴',NULL,'桃園市中壢區示範路1號','0900000001'),
       (7,'陳柏宇',NULL,'桃園市楊梅區示範路2號','0900000002');

-- ================== CREATE TABLE(管理員相關）================== --

-- 部門 --
CREATE TABLE department(
DEPT_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '部門ID',
DEPT_NAME VARCHAR(30) NOT NULL COMMENT '部門名稱',
DEPT_LOC VARCHAR(100) COMMENT '部門地點'
) COMMENT='部門';
INSERT INTO department(DEPT_NAME, DEPT_LOC)
VALUES  ('資訊部', '桃園市'),
		('業務部', '桃園市');

-- 管理員 --
CREATE TABLE employee(
EMP_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '管理員ID',
DEPT_ID INT(10) COMMENT '部門ID',
EMP_NAME VARCHAR(20) NOT NULL COMMENT '姓名',
EMP_PHONE VARCHAR(20) NOT NULL COMMENT '電話',
EMP_JOB VARCHAR(30) NOT NULL COMMENT '職稱',
EMP_SALARY INT(10) NOT NULL COMMENT '薪水',
EMP_PICTURE VARCHAR(300) COMMENT '照片路徑',
EMP_IMAGE VARCHAR(100) COMMENT '照片名稱',
EMP_ACCOUNT VARCHAR(20) NOT NULL COMMENT '帳號',
EMP_PASSWORD VARCHAR(20) NOT NULL COMMENT '密碼',
EMP_EMAIL VARCHAR(40) NOT NULL COMMENT '信箱',
EMP_LEVEL INT(2) NOT NULL COMMENT '等級(0:最高管理員 1:一般管理員)',
EMP_MANAGER_ID INT DEFAULT NULL COMMENT '管理者ID',
EMP_STATUS INT(1) NOT NULL DEFAULT '1' COMMENT '狀態(0:停權 1:啟用)',
EMP_HIREDATE DATE NOT NULL DEFAULT (CURRENT_DATE) COMMENT '入職日',
EMP_THEME VARCHAR(40) COMMENT '主題',
CONSTRAINT unikey_EMP_ACCOUNT UNIQUE(EMP_ACCOUNT),
CONSTRAINT employee_department_fk FOREIGN KEY (DEPT_ID) REFERENCES department(DEPT_ID),
CONSTRAINT employee_manager_fk FOREIGN KEY (EMP_MANAGER_ID) REFERENCES employee(EMP_ID) ON DELETE SET NULL
) COMMENT='管理員';
INSERT INTO employee(EMP_NAME, DEPT_ID, EMP_PHONE, EMP_JOB, EMP_SALARY, EMP_PICTURE, EMP_IMAGE, EMP_ACCOUNT, EMP_PASSWORD, EMP_EMAIL, EMP_LEVEL, EMP_STATUS,EMP_MANAGER_ID) 
VALUES  ('傅勝宏', '1', '0912345678', '軟體工程師', '46250','admin/upload/images/employee/user.jpg','user.jpg','holidaydessert101', 'emppassword1','s9017688@yahoo.com.tw','0','1',null),
		('AnthonyFu', '2', '0987654321', '行銷+美編', '31500','admin/upload/images/employee/user.jpg','user.jpg','holidaydessert102', 'emppassword2','s9017611@gmail.com','0','1',1),
		('AnthonyFu2', '2', '0987654321', '行銷+美編', '31500','admin/upload/images/employee/user.jpg','user.jpg','holidaydessert103', 'emppassword3','s9017622@gmail.com','0','1',1);
        
-- 功能-- 
CREATE TABLE emp_function(
FUNC_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '功能ID',
FUNC_NAME VARCHAR(40) NOT NULL COMMENT '功能名稱',
FUNC_LAYER VARCHAR(5) COMMENT '功能層級',
FUNC_PARENT_ID VARCHAR(5) COMMENT '功能隸屬',
FUNC_LINK VARCHAR(100) COMMENT '功能連結',
FUNC_STATUS INT(1) NOT NULL DEFAULT '1' COMMENT '功能狀態',
FUNC_ICON VARCHAR(50) COMMENT 'ICON'
) COMMENT='功能';
INSERT INTO emp_function(FUNC_NAME,FUNC_LAYER,FUNC_PARENT_ID,FUNC_LINK,FUNC_STATUS,FUNC_ICON)
VALUES ('公司管理','1','0','/admin/company/list',1,'business'),
	('員工管理','1','0','/admin/employee/list',1,'group_add'),
	('排班管理','1','0','/admin/calendar/list',1,'date_range'),
	('會員管理','1','0','/admin/member/list',1,'people'),
	('訂單管理','1','0','/admin/order/list',1,'payment'),
	('商品管理','1','0','/admin/product/list',1,'shop'),
	('優惠活動管理','1','0','/admin/promotion/list',1,'event'),
	('優惠券管理','1','0','/admin/coupon/list',1,'card_giftcard'),
	('最新消息管理','1','0','/admin/news/list',1,'fiber_new'),
	('票務管理','1','0','/admin/ticket/list',1,'confirmation_number');

-- 管理員權限 --
CREATE TABLE authority(
EMP_ID INT NOT NULL COMMENT '管理員ID',
FUNC_ID INT NOT NULL COMMENT '功能ID',
AUTH_STATUS INT(1) NOT NULL DEFAULT '1' COMMENT '權限狀態',
CONSTRAINT authority_employee_FK FOREIGN KEY (EMP_ID) REFERENCES employee(EMP_ID),
CONSTRAINT authority_emp_function_FK FOREIGN KEY (FUNC_ID) REFERENCES emp_function(FUNC_ID), 
CONSTRAINT PK_authority_emp_ID_FUNC_ID PRIMARY KEY (EMP_ID, FUNC_ID)
) COMMENT='管理員權限';
INSERT INTO authority(EMP_ID, FUNC_ID, AUTH_STATUS)
VALUES  (1,1,1),(1,2,1),(1,3,1),(1,4,1),(1,5,1),(1,6,1),(1,7,1),(1,8,1),(1,9,1),(1,10,1),
        (2,1,0),(2,2,0),(2,3,1),(2,4,1),(2,5,1),(2,6,1),(2,7,1),(2,8,1),(2,9,1),(2,10,1),
        (3,1,1),(3,2,1),(3,3,1),(3,4,1),(3,5,1),(3,6,1),(3,7,1),(3,8,1),(3,9,1),(3,10,1);

-- 最新消息 --
CREATE TABLE news(
NEWS_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '最新消息ID',
PM_ID INT COMMENT '活動優惠ID',
NEWS_NAME VARCHAR(50) COMMENT '最新消息名稱',
NEWS_CONTENT VARCHAR(500) COMMENT '最新消息內容',
NEWS_STATUS INT(1) NOT NULL DEFAULT '1' COMMENT '最新消息狀態(0:下架 1:上架 Default:0)',
NEWS_START DATETIME COMMENT '開始時間',
NEWS_END DATETIME COMMENT '結束時間',
NEWS_CREATE DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT='最新消息';
-- 起訖時間以執行這份檔案的日期往前後推算，不管哪一天匯入都有上架中的消息
INSERT INTO news(NEWS_ID,PM_ID,NEWS_NAME,NEWS_CONTENT,NEWS_STATUS,NEWS_START,NEWS_END,NEWS_CREATE)
VALUES (1,2,'假日下午茶優惠開跑','核桃胡蘿蔔蛋糕、奶茶風味可麗露、焦糖巧克力杯限時優惠中，加入購物車就會自動套用優惠價。',1,CURDATE() - INTERVAL 2 DAY,CONCAT(CURDATE() + INTERVAL 28 DAY, ' 23:59:59'),CURDATE() - INTERVAL 2 DAY),
       (2,NULL,'新品上架：馬卡龍禮盒','粉嫩繽紛的馬卡龍禮盒上架了，適合聚會分享，也適合送給想念的人。',1,CURDATE() - INTERVAL 7 DAY,CONCAT(CURDATE() + INTERVAL 60 DAY, ' 23:59:59'),CURDATE() - INTERVAL 7 DAY),
       (3,NULL,'線上客服開放使用','訂單、取貨或商品有任何問題，登入會員後點右下角的聊天室就能直接詢問我們。',1,CURDATE() - INTERVAL 14 DAY,NULL,CURDATE() - INTERVAL 14 DAY),
       (4,NULL,'甜點保存小提醒','可麗露當天吃外酥內軟，隔天可以回烤再享用；蛋糕與杯子甜點請冷藏保存，並儘早食用完畢。',1,CURDATE() - INTERVAL 30 DAY,NULL,CURDATE() - INTERVAL 30 DAY),
       (5,NULL,'下個月的新品預告','這是還沒到上架時間的消息，用來示範排程上架：時間到了才會出現在前台。',1,CURDATE() + INTERVAL 20 DAY,CONCAT(CURDATE() + INTERVAL 50 DAY, ' 23:59:59'),CURDATE());

-- BANNER --
CREATE TABLE banner(
BAN_ID	INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '公告BannerID',
NEWS_ID	 int NOT NULL COMMENT '最新消息ID',
BAN_PICTURE VARCHAR(300) COMMENT '公告Banner圖片路徑',
BAN_IMAGE VARCHAR(100) COMMENT '公告Banner圖片名稱',
CONSTRAINT banner_news_FK FOREIGN KEY (NEWS_ID) REFERENCES news(NEWS_ID)
) COMMENT='BANNER';
INSERT INTO banner(NEWS_ID, BAN_PICTURE, BAN_IMAGE)
VALUES (1, 'admin/upload/images/productPic/carrot-cake.jpg', 'carrot-cake.jpg'),
       (2, 'admin/upload/images/productPic/macaron-box.jpg', 'macaron-box.jpg'),
       (3, 'admin/upload/images/banner/online-service.jpg', 'online-service.jpg'),
       (4, 'admin/upload/images/productPic/20240731093732.jpg', '20240731093732.jpg'),
       (5, 'admin/upload/images/banner/coming-soon.jpg', 'coming-soon.jpg');

-- ================== CREATE TABLE(客服相關）================== --
-- 聊天室 --
CREATE TABLE chat_room(
	ROOM_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '聊天室ID',
	MEM_ID INT NOT NULL COMMENT '會員ID',
	EMP_ID INT COMMENT '負責客服ID',
	ROOM_URL VARCHAR(300) COMMENT '聊天室URL',
    ROOM_STATUS INT(1) NOT NULL COMMENT '聊天室狀態',
    ROOM_UPDATE_STATUS INT(1) NOT NULL COMMENT '客服未讀的訊息數(0:已讀)',
    ROOM_LAST_UPDATE DATETIME DEFAULT NOW() COMMENT '聊天室最後更新時間',
    CONSTRAINT chat_room_mem_id_uk UNIQUE (MEM_ID),
    CONSTRAINT chat_room_member_fk FOREIGN KEY (MEM_ID) REFERENCES member(MEM_ID),
    CONSTRAINT chat_room_employee_fk FOREIGN KEY (EMP_ID) REFERENCES employee(EMP_ID) ON DELETE SET NULL
) COMMENT='聊天室';
INSERT INTO chat_room (MEM_ID,EMP_ID,ROOM_URL,ROOM_STATUS,ROOM_UPDATE_STATUS,ROOM_LAST_UPDATE)
VALUES (1,1,UUID(),1,0,NOW() - INTERVAL 1 DAY),
       (6,2,UUID(),1,2,NOW() - INTERVAL 20 MINUTE),
       (7,1,UUID(),1,0,NOW() - INTERVAL 3 DAY);

-- 客服聊天紀錄 --
CREATE TABLE message(
	MSG_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '聊天紀錄ID',
	EMP_ID INT COMMENT '管理員ID',
	MEM_ID INT NOT NULL COMMENT '會員ID',
	ROOM_ID INT NOT NULL COMMENT '聊天室ID',
	MSG_CONTENT VARCHAR(3000) COMMENT '聊天內容',
	MSG_TIME DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP NOT NULL COMMENT '訊息時間',
	MSG_DIRECTION INT(1) NOT NULL COMMENT '發送方向(0:客服對會員 1:會員對客服)',
    MSG_PICTURE VARCHAR(300) COMMENT '聊天圖片路徑',
    MSG_IMAGE VARCHAR(100) COMMENT '聊天圖片名稱',
    CONSTRAINT message_member_fk FOREIGN KEY (MEM_ID) REFERENCES member(MEM_ID),
    CONSTRAINT message_chat_room_fk FOREIGN KEY (ROOM_ID) REFERENCES chat_room(ROOM_ID)
) COMMENT='客服聊天紀錄';
INSERT INTO message (EMP_ID,MEM_ID,ROOM_ID,MSG_CONTENT,MSG_TIME,MSG_DIRECTION)
VALUES (1,1,1,'您好，請問馬卡龍禮盒可以附提袋嗎？',NOW() - INTERVAL 1470 MINUTE,1),
       (1,1,1,'您好，可以的！結帳時在備註寫上「需要提袋」就可以了。',NOW() - INTERVAL 1450 MINUTE,0),
       (1,1,1,'好的，謝謝！',NOW() - INTERVAL 1440 MINUTE,1),
       (2,6,2,'哈囉，想問一下我的訂單什麼時候會出貨？',NOW() - INTERVAL 25 MINUTE,1),
       (2,6,2,'如果方便的話，希望週末前可以收到，謝謝。',NOW() - INTERVAL 20 MINUTE,1),
       (1,7,3,'請問可麗露可以放隔天吃嗎？',NOW() - INTERVAL 4345 MINUTE,1),
       (1,7,3,'可以的，隔天用烤箱稍微回烤，外殼就會恢復酥脆。',NOW() - INTERVAL 4330 MINUTE,0),
       (1,7,3,'了解，那我下單了！',NOW() - INTERVAL 4320 MINUTE,1);

-- 商品分類 --
CREATE TABLE product_collection(
	PDC_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '商品分類ID',
    PDC_NAME VARCHAR(10) NOT NULL COMMENT '商品分類名稱',
    PDC_KEYWORD VARCHAR(200) COMMENT '商品分類關鍵字',
    PDC_STATUS INT(2) NOT NULL DEFAULT 1 COMMENT '商品分類狀態(0:下架 1:上架 Default:0)'
) COMMENT='商品分類';
-- 可頌還沒有商品，先設為下架，前台不會出現空的分類
INSERT INTO product_collection(PDC_NAME,PDC_KEYWORD,PDC_STATUS)
VALUES ('可麗露','奶茶 抹茶 巧克力',1),
       ('可頌','巧克力 楓糖 蜂蜜 紅豆',0),
       ('蛋糕','核桃 胡蘿蔔 莓果 巧克力',1),
       ('杯子甜點','巧克力 焦糖 蛋白霜',1),
       ('馬卡龍','禮盒 巧克力 香草',1);

-- 商品 --
CREATE TABLE product(
	PD_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '商品ID',
    PDC_ID INT NOT NULL COMMENT '商品分類ID',
    PD_NAME VARCHAR(30) NOT NULL UNIQUE COMMENT '商品名稱', 
    PD_PRICE INT NOT NULL COMMENT '商品原價', 
    PD_DESCRIPTION VARCHAR(200) COMMENT '商品資訊', 
    PD_DISPLAY_QUANTITY INT COMMENT '商品圖片陳列數量', 
    PD_STATUS INT(2) NOT NULL DEFAULT 1 COMMENT '商品狀態(0:下架 1:上架 Default:0)', 
    PD_IS_DEL INT(1) NOT NULL DEFAULT 0 COMMENT '商品刪除(0:未刪除 1:刪除 Default:0)', 
    PD_CREATE_BY VARCHAR(20) COMMENT '商品創建人',
	PD_CREATE_TIME DATETIME COMMENT '商品創建時間',
	PD_UPDATE_BY VARCHAR(20) COMMENT '商品最後修改人',
	PD_UPDATE_TIME DATETIME COMMENT '商品最後修改時間',
    CONSTRAINT product_product_collection_fk FOREIGN KEY (PDC_ID) REFERENCES product_collection(PDC_ID)
) COMMENT='商品';
INSERT INTO product(PDC_ID, PD_NAME, PD_PRICE, PD_DESCRIPTION, PD_DISPLAY_QUANTITY, PD_STATUS, PD_IS_DEL, PD_CREATE_BY,PD_CREATE_TIME,PD_UPDATE_BY,PD_UPDATE_TIME)
VALUES (1, '奶茶風味可麗露', 300, '外殼焦香酥脆，內裡濕潤有彈性，帶著淡淡的奶茶香，最適合搭配一杯熱茶。', 1, 1, 0, 'AnthonyFu', NOW() - INTERVAL 60 DAY, 'AnthonyFu', NOW() - INTERVAL 60 DAY),
       (1, '抹茶風味可麗露', 500, '抹茶的微苦與焦糖外殼的甜剛好平衡，喜歡茶香的你不要錯過。', 1, 1, 0, 'AnthonyFu', NOW() - INTERVAL 54 DAY, 'AnthonyFu', NOW() - INTERVAL 54 DAY),
       (3, '核桃胡蘿蔔蛋糕', 180, '濕潤的胡蘿蔔蛋糕夾著滑順的乳酪奶油，撒上烤過的核桃，每一口都有香氣與口感。', 1, 1, 0, 'AnthonyFu', NOW() - INTERVAL 48 DAY, 'AnthonyFu', NOW() - INTERVAL 48 DAY),
       (3, '莓果巧克力蛋糕', 220, '濃郁的巧克力蛋糕搭配酸甜莓果，苦甜之間多了一點清爽。', 1, 1, 0, 'AnthonyFu', NOW() - INTERVAL 42 DAY, 'AnthonyFu', NOW() - INTERVAL 42 DAY),
       (4, '蛋白霜巧克力杯', 160, '輕盈的蛋白霜蓋在巧克力上，一次吃到酥脆與滑順兩種口感。', 1, 1, 0, 'AnthonyFu', NOW() - INTERVAL 36 DAY, 'AnthonyFu', NOW() - INTERVAL 36 DAY),
       (4, '焦糖巧克力杯', 150, '巧克力與焦糖層層堆疊，附上一片酥脆餅乾，挖到底最好吃。', 1, 1, 0, 'AnthonyFu', NOW() - INTERVAL 30 DAY, 'AnthonyFu', NOW() - INTERVAL 30 DAY),
       (5, '巧克力香草馬卡龍', 260, '巧克力與香草兩種經典口味，外酥內軟，午後的一點小確幸。', 1, 1, 0, 'AnthonyFu', NOW() - INTERVAL 24 DAY, 'AnthonyFu', NOW() - INTERVAL 24 DAY),
       (5, '馬卡龍禮盒', 680, '繽紛的馬卡龍裝成一盒，聚會分享或送禮都很適合。', 1, 1, 0, 'AnthonyFu', NOW() - INTERVAL 18 DAY, 'AnthonyFu', NOW() - INTERVAL 18 DAY),
       (2, '楓糖可頌', 120, '還在準備中的商品，用來示範後台的下架狀態，前台不會顯示。', 1, 0, 0, 'AnthonyFu', NOW() - INTERVAL 12 DAY, 'AnthonyFu', NOW() - INTERVAL 12 DAY);

-- 商品圖片 --
CREATE TABLE product_pic (
	PD_PIC_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '商品圖片ID',
    PD_ID INT COMMENT '商品ID',
    PD_PIC_SORT INT COMMENT '商品圖片排序',
    PD_PICTURE VARCHAR(300) COMMENT '商品圖片路徑',
    PD_IMAGE VARCHAR(100) COMMENT '商品圖片名稱',
    CONSTRAINT product_pic_product_fk FOREIGN KEY (PD_ID) REFERENCES product(PD_ID)
) COMMENT='商品圖片';
INSERT INTO product_pic(PD_ID, PD_PIC_SORT, PD_PICTURE, PD_IMAGE)
VALUES (1, 1, 'admin/upload/images/productPic/20240731093732.jpg', '20240731093732.jpg'),
       (2, 1, 'admin/upload/images/productPic/20240731093746.jpg', '20240731093746.jpg'),
       (3, 1, 'admin/upload/images/productPic/carrot-cake.jpg', 'carrot-cake.jpg'),
       (4, 1, 'admin/upload/images/productPic/berry-cake.jpg', 'berry-cake.jpg'),
       (5, 1, 'admin/upload/images/productPic/meringue-cup.jpg', 'meringue-cup.jpg'),
       (6, 1, 'admin/upload/images/productPic/caramel-cup.jpg', 'caramel-cup.jpg'),
       (7, 1, 'admin/upload/images/productPic/macaron.jpg', 'macaron.jpg'),
       (8, 1, 'admin/upload/images/productPic/macaron-box.jpg', 'macaron-box.jpg'),
       (9, 1, 'admin/upload/images/productPic/maple-croissant.jpg', 'maple-croissant.jpg');

-- ================== CREATE TABLE(優惠相關）================== --

-- 活動優惠方案 --
 CREATE TABLE promotion(
PM_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '活動優惠ID',
PM_NAME VARCHAR(45) NOT NULL COMMENT '活動名稱',
PM_DESCRIPTION VARCHAR(255) COMMENT '活動描述',
PM_DISCOUNT DECIMAL(3,2) COMMENT '折扣幅度',
PM_REGULARLY INT(1) NOT NULL COMMENT '活動例行性(0:非例行 1:例行)',
PM_STATUS INT(1) NOT NULL COMMENT '活動狀態(0:下架 1:上架)',
PM_START DATETIME COMMENT '開始時間',
PM_END DATETIME COMMENT '結束時間'
) COMMENT='活動優惠方案';
INSERT INTO promotion(PM_NAME,PM_DESCRIPTION,PM_DISCOUNT,PM_REGULARLY,PM_STATUS,PM_START,PM_END)
VALUES ('單品特價','特價商品最優惠',1.00,1,1,NULL,NULL),
       ('假日下午茶優惠','指定甜點 88 折',0.88,0,1,CURDATE() - INTERVAL 2 DAY,CONCAT(CURDATE() + INTERVAL 28 DAY, ' 23:59:59')),
       ('新品嘗鮮價','新品上架前兩週 9 折（已結束）',0.90,0,0,CURDATE() - INTERVAL 45 DAY,CONCAT(CURDATE() - INTERVAL 31 DAY, ' 23:59:59'));

-- 優惠活動明細 --
CREATE TABLE promotion_detail(
PMD_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '活動優惠明細ID',
PD_ID INT NOT NULL COMMENT '商品ID',
PM_ID INT NOT NULL COMMENT '活動優惠ID',
PMD_START DATETIME COMMENT '起始時間',
PMD_END DATETIME COMMENT '截止時間',
PMD_PD_DISCOUNT_PRICE INT COMMENT '商品活動優惠價',
CONSTRAINT promotion_detail_promotion_fk FOREIGN KEY (PM_ID) REFERENCES promotion(PM_ID),
CONSTRAINT promotion_detail_product_fk FOREIGN KEY (PD_ID) REFERENCES product(PD_ID)
) COMMENT='優惠活動明細';
INSERT INTO promotion_detail(PM_ID,PD_ID,PMD_START,PMD_END,PMD_PD_DISCOUNT_PRICE)
VALUES (2,1,CURDATE() - INTERVAL 2 DAY,CONCAT(CURDATE() + INTERVAL 28 DAY, ' 23:59:59'),264),
       (2,3,CURDATE() - INTERVAL 2 DAY,CONCAT(CURDATE() + INTERVAL 28 DAY, ' 23:59:59'),158),
       (2,6,CURDATE() - INTERVAL 2 DAY,CONCAT(CURDATE() + INTERVAL 28 DAY, ' 23:59:59'),132),
       (3,8,CURDATE() - INTERVAL 45 DAY,CONCAT(CURDATE() - INTERVAL 31 DAY, ' 23:59:59'),612);

-- 優惠券種類 --
CREATE TABLE coupon(
	CP_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '優惠券種類ID',
    CP_NAME VARCHAR(45) NOT NULL COMMENT '優惠券名稱',
    CP_DISCOUNT INT NOT NULL COMMENT '優惠券折扣價格',
    CP_STATUS INT(1) NOT NULL COMMENT '優惠券狀態(0:下架 1:上架)',
    CP_PICTURE VARCHAR(300) COMMENT '優惠券圖片路徑',
    CP_IMAGE VARCHAR(100) COMMENT '優惠券圖片名稱'
) COMMENT='優惠券種類';
INSERT INTO coupon(CP_NAME, CP_DISCOUNT, CP_STATUS, CP_PICTURE, CP_IMAGE)
VALUES ('50元購物金', 50, 1, 'admin/upload/images/coupon/coupon-50.jpg', 'coupon-50.jpg'),
       ('10元折價券', 10, 0, 'admin/upload/images/coupon/coupon-10.jpg', 'coupon-10.jpg'),
       ('新會員100元折價券', 100, 1, 'admin/upload/images/coupon/coupon-100.jpg', 'coupon-100.jpg'),
       ('生日禮200元折價券', 200, 1, 'admin/upload/images/coupon/coupon-200.jpg', 'coupon-200.jpg');
       
-- 會員優惠券 --
CREATE TABLE member_coupon(
	MEM_CP_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '會員優惠券ID',
    MEM_ID INT NOT NULL COMMENT '會員ID',
    CP_ID INT NOT NULL COMMENT '優惠券種類ID',
    MEM_CP_START DATETIME NOT NULL COMMENT '起始時間',
    MEM_CP_END DATETIME NOT NULL COMMENT '截止時間',
    MEM_CP_STATUS INT(1) NOT NULL COMMENT '使用狀態(0:不可用 1:可用)',
    MEM_CP_RECORD DATETIME COMMENT '使用紀錄',
    CONSTRAINT member_coupon_member_fk FOREIGN KEY (MEM_ID) REFERENCES member(MEM_ID),
    CONSTRAINT member_coupon_coupon_fk FOREIGN KEY (CP_ID) REFERENCES coupon(CP_ID)
) COMMENT='會員優惠券';
-- 狀態 0 並且有使用紀錄的，是已經用在下面訂單的優惠券
INSERT INTO member_coupon(MEM_ID, CP_ID, MEM_CP_START,MEM_CP_END, MEM_CP_STATUS, MEM_CP_RECORD)
VALUES (1, 1, CURDATE() - INTERVAL 1 DAY, CONCAT(CURDATE() + INTERVAL 60 DAY, ' 23:59:59'), 1, NULL),
       (1, 3, CURDATE() - INTERVAL 1 DAY, CONCAT(CURDATE() + INTERVAL 30 DAY, ' 23:59:59'), 1, NULL),
       (1, 4, CURDATE() - INTERVAL 60 DAY, CONCAT(CURDATE() - INTERVAL 30 DAY, ' 23:59:59'), 1, NULL),
       (6, 3, CURDATE() - INTERVAL 40 DAY, CONCAT(CURDATE() + INTERVAL 20 DAY, ' 23:59:59'), 0, CONCAT(CURDATE() - INTERVAL 26 DAY, ' 11:20:00')),
       (7, 1, CURDATE() - INTERVAL 30 DAY, CONCAT(CURDATE() + INTERVAL 30 DAY, ' 23:59:59'), 0, CONCAT(CURDATE() - INTERVAL 12 DAY, ' 20:05:00')),
       (8, 1, CURDATE() - INTERVAL 1 DAY, CONCAT(CURDATE() + INTERVAL 60 DAY, ' 23:59:59'), 1, NULL);

-- ================== CREATE TABLE(商品相關）================== --

-- 購物車-- 
CREATE TABLE cart(
	MEM_ID int NOT NULL COMMENT '會員ID',
    PD_ID int NOT NULL COMMENT '商品ID',
    CART_PD_QUANTITY int NOT NULL COMMENT '商品個數',
    CONSTRAINT cart_member_fk FOREIGN KEY (MEM_ID) REFERENCES member(MEM_ID),
    CONSTRAINT cart_product_fk FOREIGN KEY (PD_ID) REFERENCES product(PD_ID),
    PRIMARY KEY(MEM_ID, PD_ID)
) COMMENT='購物車';
INSERT INTO cart(MEM_ID, PD_ID, CART_PD_QUANTITY)
VALUES (1, 1, 2), (1, 8, 1), (6, 3, 1), (8, 7, 2);

-- 訂單 --
CREATE TABLE main_order(
	ORD_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '訂單ID',
    MEM_ID INT NOT NULL COMMENT '會員ID',
    MEM_CP_ID INT COMMENT '會員優惠券ID',
    ORD_SUBTOTAL INT NOT NULL COMMENT '小計(未扣cupon折扣)',
    ORD_TOTAL INT NOT NULL COMMENT '總計(扣除cupon折扣)',
    ORD_STATUS INT(1) NOT NULL DEFAULT 0 COMMENT '訂單狀態(0:未完成 1:已完成 2:配送中 3:取消)(預設 0)',
    ORD_CREATE DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '訂單成立時間',
    ORD_RECIPIENT VARCHAR(20) NOT NULL COMMENT '收件人',
    ORD_RECIPIENT_PHONE VARCHAR(20) NOT NULL COMMENT '收件人連絡電話',
    ORD_PAYMENT INT(2) NOT NULL COMMENT '付款方式(0:貨到付款 1:信用卡)',
    ORD_DELIVERY INT(2) NOT NULL COMMENT '送貨方式(0:超商取貨 1:宅配)',
    ORD_ADDRESS VARCHAR(100) NOT NULL COMMENT '收件地址',
    ORD_NOTE VARCHAR(100) COMMENT '訂單備註',
    ORD_DELIVERY_FEE INT NOT NULL COMMENT '運費',
    CONSTRAINT main_order_member_fk FOREIGN KEY (MEM_ID) REFERENCES member(MEM_ID),
    CONSTRAINT main_order_member_coupon_fk FOREIGN KEY (MEM_CP_ID) REFERENCES member_coupon(MEM_CP_ID)
) COMMENT='訂單';
-- 近兩個月的示範訂單，讓後台儀表板的營收與排行有內容；收件資料與金額在訂單明細之後補上
INSERT INTO main_order(ORD_ID, MEM_ID, MEM_CP_ID, ORD_SUBTOTAL, ORD_TOTAL, ORD_STATUS, ORD_CREATE, ORD_RECIPIENT, ORD_RECIPIENT_PHONE, ORD_PAYMENT, ORD_DELIVERY, ORD_ADDRESS, ORD_NOTE, ORD_DELIVERY_FEE)
VALUES (1, 6, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 58 DAY, ' 10:12:00'), '', '', 0, 1, '', NULL, 100),
       (2, 7, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 55 DAY, ' 19:40:00'), '', '', 0, 0, '', NULL, 100),
       (3, 8, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 52 DAY, ' 14:05:00'), '', '', 0, 1, '', NULL, 100),
       (4, 1, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 49 DAY, ' 21:18:00'), '', '', 0, 0, '', NULL, 100),
       (5, 9, NULL, 0, 0, 3, CONCAT(CURDATE() - INTERVAL 47 DAY, ' 12:30:00'), '', '', 0, 1, '', '臨時有事，先取消', 100),
       (6, 10, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 44 DAY, ' 16:22:00'), '', '', 0, 1, '', NULL, 100),
       (7, 6, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 41 DAY, ' 09:48:00'), '', '', 0, 1, '', NULL, 100),
       (8, 7, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 38 DAY, ' 20:11:00'), '', '', 0, 0, '', NULL, 100),
       (9, 8, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 35 DAY, ' 13:27:00'), '', '', 0, 1, '', NULL, 100),
       (10, 9, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 33 DAY, ' 18:09:00'), '', '', 0, 0, '', NULL, 100),
       (11, 10, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 30 DAY, ' 11:55:00'), '', '', 0, 1, '', NULL, 100),
       (12, 1, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 28 DAY, ' 15:36:00'), '', '', 0, 0, '', NULL, 100),
       (13, 6, 4, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 26 DAY, ' 11:20:00'), '', '', 0, 1, '', '請附提袋', 100),
       (14, 7, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 24 DAY, ' 17:42:00'), '', '', 0, 1, '', NULL, 100),
       (15, 8, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 22 DAY, ' 10:03:00'), '', '', 0, 0, '', NULL, 100),
       (16, 9, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 20 DAY, ' 19:15:00'), '', '', 0, 1, '', NULL, 100),
       (17, 10, NULL, 0, 0, 3, CONCAT(CURDATE() - INTERVAL 19 DAY, ' 14:48:00'), '', '', 0, 0, '', NULL, 100),
       (18, 6, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 17 DAY, ' 20:30:00'), '', '', 0, 1, '', NULL, 100),
       (19, 1, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 15 DAY, ' 12:12:00'), '', '', 0, 0, '', NULL, 100),
       (20, 8, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 14 DAY, ' 16:40:00'), '', '', 0, 1, '', NULL, 100),
       (21, 7, 5, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 12 DAY, ' 20:05:00'), '', '', 0, 1, '', NULL, 100),
       (22, 9, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 11 DAY, ' 09:33:00'), '', '', 0, 0, '', NULL, 100),
       (23, 10, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 9 DAY, ' 18:51:00'), '', '', 0, 1, '', NULL, 100),
       (24, 6, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 8 DAY, ' 13:14:00'), '', '', 0, 1, '', NULL, 100),
       (25, 7, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 6 DAY, ' 21:02:00'), '', '', 0, 0, '', NULL, 100),
       (26, 8, NULL, 0, 0, 1, CONCAT(CURDATE() - INTERVAL 5 DAY, ' 11:46:00'), '', '', 0, 1, '', NULL, 100),
       (27, 1, NULL, 0, 0, 2, CONCAT(CURDATE() - INTERVAL 4 DAY, ' 15:20:00'), '', '', 0, 1, '', NULL, 100),
       (28, 9, NULL, 0, 0, 2, CONCAT(CURDATE() - INTERVAL 3 DAY, ' 10:37:00'), '', '', 0, 1, '', NULL, 100),
       (29, 10, NULL, 0, 0, 2, CONCAT(CURDATE() - INTERVAL 3 DAY, ' 19:58:00'), '', '', 0, 0, '', NULL, 100),
       (30, 6, NULL, 0, 0, 2, CONCAT(CURDATE() - INTERVAL 2 DAY, ' 12:41:00'), '', '', 0, 1, '', NULL, 100),
       (31, 7, NULL, 0, 0, 0, CONCAT(CURDATE() - INTERVAL 1 DAY, ' 09:26:00'), '', '', 0, 1, '', '下午較方便收件', 100),
       (32, 8, NULL, 0, 0, 0, CONCAT(CURDATE() - INTERVAL 1 DAY, ' 20:44:00'), '', '', 0, 0, '', NULL, 100),
       (33, 6, NULL, 0, 0, 0, NOW() - INTERVAL 40 MINUTE, '', '', 0, 1, '', '希望週末前收到', 100),
       (34, 1, NULL, 0, 0, 0, NOW() - INTERVAL 10 MINUTE, '', '', 0, 0, '', NULL, 100);
       
-- 訂單明細 --
CREATE TABLE order_detail(
	ORD_ID INT NOT NULL COMMENT '訂單ID',
    PD_ID INT NOT NULL COMMENT '商品ID',
    ORDD_NUMBER INT NOT NULL COMMENT '商品個數',
    ORDD_PRICE INT NOT NULL COMMENT '商品單價',
    ORDD_DISCOUNT_PRICE INT NOT NULL COMMENT '商品活動優惠單價',
    CONSTRAINT order_detail_main_order_fk FOREIGN KEY (ORD_ID) REFERENCES main_order(ORD_ID),
    CONSTRAINT order_detail_product_fk FOREIGN KEY (PD_ID) REFERENCES product(PD_ID),
	PRIMARY KEY(ORD_ID, PD_ID)
) COMMENT='訂單明細';
INSERT INTO order_detail(ORD_ID, PD_ID, ORDD_NUMBER, ORDD_PRICE, ORDD_DISCOUNT_PRICE)
VALUES (1, 1, 2, 300, 300), (2, 8, 1, 680, 680), (3, 2, 1, 500, 500), (3, 5, 2, 160, 160), (4, 4, 2, 220, 220),
       (5, 8, 2, 680, 680), (6, 7, 3, 260, 260), (7, 3, 2, 180, 180), (7, 6, 2, 150, 150), (8, 1, 1, 300, 300),
       (8, 2, 1, 500, 500), (9, 8, 1, 680, 612), (9, 4, 1, 220, 220), (10, 5, 3, 160, 160), (11, 1, 3, 300, 300),
       (12, 7, 2, 260, 260), (13, 8, 1, 680, 680), (13, 1, 1, 300, 300), (14, 2, 1, 500, 500), (15, 3, 3, 180, 180),
       (16, 4, 2, 220, 220), (16, 6, 1, 150, 150), (17, 5, 1, 160, 160), (18, 7, 2, 260, 260), (18, 8, 1, 680, 680),
       (19, 1, 2, 300, 300), (20, 8, 2, 680, 680), (21, 2, 1, 500, 500), (21, 3, 2, 180, 180), (22, 6, 4, 150, 150),
       (23, 4, 1, 220, 220), (23, 7, 1, 260, 260), (24, 1, 2, 300, 300), (24, 5, 2, 160, 160), (25, 8, 1, 680, 680),
       (26, 2, 2, 500, 500), (27, 8, 1, 680, 680), (27, 4, 1, 220, 220), (28, 3, 2, 180, 180), (29, 7, 3, 260, 260),
       (30, 1, 2, 300, 264), (30, 6, 2, 150, 132), (31, 8, 2, 680, 680), (32, 5, 2, 160, 160), (32, 4, 1, 220, 220),
       (33, 1, 1, 300, 264), (33, 3, 1, 180, 158), (33, 8, 1, 680, 680), (34, 6, 2, 150, 132);

-- 收件人用會員自己的資料；小計由明細加總，總計再扣掉優惠券（運費另外記錄，和結帳功能的算法相同）
UPDATE main_order o
JOIN `member` m ON m.MEM_ID = o.MEM_ID
JOIN (SELECT ORD_ID, SUM(ORDD_NUMBER * ORDD_DISCOUNT_PRICE) SUBTOTAL FROM order_detail GROUP BY ORD_ID) d ON d.ORD_ID = o.ORD_ID
LEFT JOIN member_coupon mc ON mc.MEM_CP_ID = o.MEM_CP_ID
LEFT JOIN coupon c ON c.CP_ID = mc.CP_ID
SET o.ORD_RECIPIENT = m.MEM_NAME,
    o.ORD_RECIPIENT_PHONE = m.MEM_PHONE,
    o.ORD_ADDRESS = IF(o.ORD_DELIVERY = 1, m.MEM_ADDRESS, '全家中壢中山店'),
    o.ORD_SUBTOTAL = d.SUBTOTAL,
    o.ORD_TOTAL = d.SUBTOTAL - IFNULL(c.CP_DISCOUNT, 0);

-- 公司資訊 --
CREATE TABLE company_information(
	COM_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '公司資訊ID',
    COM_NAME VARCHAR(45) NOT NULL COMMENT '店鋪名稱',
    COM_ADDRESS VARCHAR(45) NOT NULL COMMENT '店鋪地址',
    COM_PHONE VARCHAR(20) NOT NULL COMMENT '店鋪電話',
    COM_MEMO VARCHAR(500) NOT NULL COMMENT '店鋪詳細資訊'
) COMMENT='公司資訊';
INSERT INTO company_information(COM_NAME, COM_ADDRESS, COM_PHONE, COM_MEMO)
VALUES ('假日甜點', '桃園市楊梅區甡甡路646號', '0981023222', '享受假日時光');

-- 表單 --
CREATE TABLE form(
FORM_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '送單ID',
FORM_PHONE VARCHAR(20) COMMENT '送單人電話',
FORM_EMAIL VARCHAR(40) NOT NULL COMMENT '送單人信箱',
FORM_CONTENT VARCHAR(500) COMMENT '送單內容',
FORM_CREATE_BY VARCHAR(50) COMMENT '送單人',
FORM_CREATE_TIME DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '送單創建時間'
) COMMENT='表單';
INSERT INTO form(FORM_PHONE,FORM_EMAIL,FORM_CONTENT,FORM_CREATE_BY,FORM_CREATE_TIME)
VALUES ('0911064756','s9017611@gmail.com','我想購買 怎麼聯繫您們','傅勝宏',NOW() - INTERVAL 20 DAY),
       ('0911064756','s9017688@gmail.com','我想購買','AnthonyFuFu',NOW() - INTERVAL 15 DAY),
       ('0900000003','demo03@example.com','公司下個月有活動，想訂 30 份馬卡龍禮盒，請問需要提前多久預訂？','張雅筑',NOW() - INTERVAL 6 DAY),
       ('0900000004','demo04@example.com','請問蛋糕含有堅果嗎？家人對堅果過敏。','黃子軒',NOW() - INTERVAL 2 DAY),
       ('0900000005','demo05@example.com','想請問門市有沒有內用座位？','吳佳穎',NOW() - INTERVAL 5 HOUR);
       
-- 留言 --
CREATE TABLE `comment`(
CMT_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '留言ID',
MEM_ID int NOT NULL COMMENT '留言人ID',
CMT_STATUS INT(2) NOT NULL default 1 COMMENT '是否顯示留言',
CMT_CHECK INT(1) NOT NULL default 0 COMMENT '留言是否被確認',
CMT_PICTURE VARCHAR(300) COMMENT '留言人圖片',
CMT_CONTENT VARCHAR(500) COMMENT '留言內容',
CMT_CREATE_BY VARCHAR(50) COMMENT '留言創建人',
CMT_CREATE_TIME DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT='留言';
-- 示範留言；最後兩則還沒審核，用來示範後台的留言審核
INSERT INTO `comment`(MEM_ID,CMT_PICTURE,CMT_CONTENT,CMT_CHECK,CMT_CREATE_BY,CMT_CREATE_TIME)
VALUES (1,NULL,'只屬於你的快樂時光，請你和我們一起悠閒品嘗。',1,'傅勝宏',NOW() - INTERVAL 40 DAY),
       (6,'admin/upload/images/member/demo01.jpg','可麗露外殼很脆，裡面濕潤又不會太甜，配奶茶剛剛好。',1,'林小晴',NOW() - INTERVAL 33 DAY),
       (7,'admin/upload/images/member/demo02.jpg','馬卡龍禮盒的顏色很漂亮，帶去聚會大家都搶著拍照。',1,'陳柏宇',NOW() - INTERVAL 21 DAY),
       (8,'admin/upload/images/member/demo03.jpg','胡蘿蔔蛋糕的核桃很香，乳酪奶油也不膩，家人都很喜歡。',1,'張雅筑',NOW() - INTERVAL 13 DAY),
       (9,'admin/upload/images/member/demo04.jpg','焦糖巧克力杯要挖到最底下一起吃，層次很豐富。',1,'黃子軒',NOW() - INTERVAL 8 DAY),
       (10,'admin/upload/images/member/demo05.jpg','聊天室回覆很快，訂購過程很順利。',0,'吳佳穎',NOW() - INTERVAL 1 DAY),
       (6,'admin/upload/images/member/demo01.jpg','第二次回購了，希望之後會有更多口味！',0,'林小晴',NOW() - INTERVAL 3 HOUR);

-- 操作紀錄 --
CREATE TABLE edit_log(
LOG_ID INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '操作紀錄ID',
LOG_IP VARCHAR(50) COMMENT '操作紀錄IP',
LOG_URL VARCHAR(50) COMMENT '操作紀錄URL',
LOG_TYPE VARCHAR(20) COMMENT '操作紀錄前/後台',
LOG_METHOD VARCHAR(50) COMMENT '操作紀錄請求方法',
LOG_HTTP_STATUS_CODE VARCHAR(50) COMMENT '操作紀錄狀態碼',
LOG_CONTENT LONGTEXT COMMENT '操作紀錄內容',
LOG_CREATE_BY VARCHAR(50) COMMENT '操作紀錄創建人',
LOG_CREATE_TIME DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作紀錄創建時間'
) COMMENT='操作紀錄';
INSERT INTO edit_log(LOG_IP,LOG_URL,LOG_TYPE,LOG_METHOD,LOG_HTTP_STATUS_CODE,LOG_CONTENT,LOG_CREATE_BY)
VALUES ('0:0:0:0:0:0:0:1','/form/sendForm','employee','POST',200,'{"mem_name":["傅勝宏"],"form_content":["我想購買 怎麼聯繫您們"]}',"傅勝宏"),
	   ('0:0:0:0:0:0:0:1','/form/sendForm','member','POST',200,'{"mem_name":["傅勝宏"],"form_content":["我想購買 怎麼聯繫您們"]}',"傅勝宏");

-- 後台設定 --
CREATE TABLE system_setting(
SET_KEY VARCHAR(60) NOT NULL PRIMARY KEY COMMENT '設定名稱(shop.* 店家共用 emp.員工ID.* 員工個人)',
SET_VALUE VARCHAR(200) NOT NULL COMMENT '設定值'
) COMMENT='後台設定';

-- 排班管理 --
CREATE TABLE fullcalendar (
    id INT AUTO_INCREMENT NOT NULL PRIMARY KEY COMMENT '唯一的事件 ID',
    title VARCHAR(255) NOT NULL COMMENT '事件的標題',
    start DATETIME NOT NULL COMMENT '事件的開始日期/時間',
    end DATETIME DEFAULT NULL COMMENT '事件的結束日期/時間',
    allDay INT(1) NOT NULL DEFAULT 0 COMMENT '是否為全天事件',
    url VARCHAR(2083) DEFAULT NULL COMMENT '點擊事件後開啟的連結',
    classNames VARCHAR(5000) DEFAULT NULL COMMENT '自訂的 CSS 類別名稱',
    editable INT(1) NOT NULL DEFAULT 0 COMMENT '是否允許該事件被拖動或調整大小',
    startEditable INT(1) NOT NULL DEFAULT 0 COMMENT '是否允許調整事件開始時間',
    durationEditable INT(1) NOT NULL DEFAULT 0 COMMENT '是否允許改變事件的持續時間',
    overlap INT(1) NOT NULL DEFAULT 1 COMMENT '是否允許事件重疊',
    display ENUM('auto', 'block', 'list-item', 'background', 'inverse-background', 'none') DEFAULT 'auto' COMMENT '事件的顯示方式',
    backgroundColor VARCHAR(7) DEFAULT NULL COMMENT '背景顏色',
    borderColor VARCHAR(7) DEFAULT NULL COMMENT '邊框顏色',
    textColor VARCHAR(7) DEFAULT NULL COMMENT '文字顏色',
    groupId VARCHAR(255) DEFAULT NULL COMMENT '群組 ID，用於將多個事件歸為同一群組',
    extendedProps VARCHAR(5000) DEFAULT NULL COMMENT '自訂屬性',
    isApproved INT(1) NOT NULL DEFAULT 0 COMMENT '是否已審核 (由管理員控制)',
    EMP_ID INT DEFAULT NULL COMMENT '事件擁有者 ID，對應 employee 表的 EMP_ID',
    CONSTRAINT calendar_employee_fk FOREIGN KEY (EMP_ID) REFERENCES employee(EMP_ID) ON DELETE CASCADE
) COMMENT='排班管理';
INSERT INTO fullcalendar (title, start, end, allDay, backgroundColor, borderColor,EMP_ID)
VALUES ('開店準備', CONCAT(CURDATE() + INTERVAL 0 DAY, ' 09:00:00'), CONCAT(CURDATE() + INTERVAL 0 DAY, ' 10:30:00'), 0, '#f39c12', '#f39c12', 1),
       ('製作可麗露', CONCAT(CURDATE() + INTERVAL 0 DAY, ' 10:30:00'), CONCAT(CURDATE() + INTERVAL 0 DAY, ' 13:00:00'), 0, '#00a65a', '#00a65a', 2),
       ('客服值班', CONCAT(CURDATE() + INTERVAL 0 DAY, ' 13:00:00'), CONCAT(CURDATE() + INTERVAL 0 DAY, ' 18:00:00'), 0, '#0073b7', '#0073b7', 3),
       ('食材盤點', CONCAT(CURDATE() + INTERVAL 1 DAY, ' 09:30:00'), CONCAT(CURDATE() + INTERVAL 1 DAY, ' 11:00:00'), 0, '#f39c12', '#f39c12', 2),
       ('客服值班', CONCAT(CURDATE() + INTERVAL 1 DAY, ' 13:00:00'), CONCAT(CURDATE() + INTERVAL 1 DAY, ' 18:00:00'), 0, '#0073b7', '#0073b7', 1),
       ('新品試吃會議', CONCAT(CURDATE() + INTERVAL 2 DAY, ' 14:00:00'), CONCAT(CURDATE() + INTERVAL 2 DAY, ' 15:30:00'), 0, '#f56954', '#f56954', 1),
       ('拍攝商品照片', CONCAT(CURDATE() + INTERVAL 3 DAY, ' 10:00:00'), CONCAT(CURDATE() + INTERVAL 3 DAY, ' 12:00:00'), 0, '#00a65a', '#00a65a', 2),
       ('包裝禮盒', CONCAT(CURDATE() + INTERVAL 4 DAY, ' 13:30:00'), CONCAT(CURDATE() + INTERVAL 4 DAY, ' 17:00:00'), 0, '#00a65a', '#00a65a', 3),
       ('更新網站內容', CONCAT(CURDATE() + INTERVAL 6 DAY, ' 10:00:00'), CONCAT(CURDATE() + INTERVAL 6 DAY, ' 12:00:00'), 0, '#f56954', '#f56954', 1),
       ('食材進貨', CONCAT(CURDATE() + INTERVAL 8 DAY, ' 08:30:00'), CONCAT(CURDATE() + INTERVAL 8 DAY, ' 10:00:00'), 0, '#f39c12', '#f39c12', 2),
       ('客服值班', CONCAT(CURDATE() + INTERVAL 9 DAY, ' 13:00:00'), CONCAT(CURDATE() + INTERVAL 9 DAY, ' 18:00:00'), 0, '#0073b7', '#0073b7', 3),
       ('當月檢討會議', CONCAT(CURDATE() + INTERVAL 14 DAY, ' 15:00:00'), CONCAT(CURDATE() + INTERVAL 14 DAY, ' 16:30:00'), 0, '#f56954', '#f56954', 1);
      
-- 活動資料表
CREATE TABLE ticket (
    TICKET_ID INT AUTO_INCREMENT PRIMARY KEY COMMENT '活動 ID，自動遞增',
    TICKET_NAME VARCHAR(100) NOT NULL UNIQUE COMMENT '活動名稱',
    TICKET_START DATETIME NOT NULL COMMENT '活動開始時間',
    TICKET_SALE_START DATETIME NOT NULL COMMENT '售票開始時間',
    TICKET_SALE_END DATETIME NOT NULL COMMENT '售票結束時間',
    TICKET_QUANTITY INT NOT NULL COMMENT '總票數',
    TICKET_STATUS INT(2) NOT NULL DEFAULT 0 COMMENT '活動狀態(0:尚未開始 1:開始期間 2:活動結束 3:活動取消)',
    TICKET_VENUE VARCHAR(30) NOT NULL DEFAULT 'CUSTOM' COMMENT '場地代碼(CUSTOM:自訂 TAIPEI_DOME:台北大巨蛋 TAIPEI_ARENA:台北小巨蛋)',
    TICKET_CREATE_TIME DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '建立時間',
    TICKET_UPDATE_TIME DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間'
) COMMENT='票務活動資料表';

INSERT INTO ticket (TICKET_NAME, TICKET_START, TICKET_SALE_START, TICKET_SALE_END, TICKET_QUANTITY, TICKET_STATUS)
VALUES ('五月天演唱會', CONCAT(CURDATE() + INTERVAL 45 DAY, ' 19:00:00'), CURDATE(), CONCAT(CURDATE() + INTERVAL 30 DAY, ' 23:59:59'), 1150, 1),
       ('小巨蛋動漫展', CONCAT(CURDATE() - INTERVAL 10 DAY, ' 10:00:00'), CONCAT(CURDATE() - INTERVAL 50 DAY, ' 09:00:00'), CONCAT(CURDATE() - INTERVAL 20 DAY, ' 23:59:59'), 1150, 2),
       ('跨年煙火派對', CONCAT(YEAR(CURDATE() + INTERVAL 3 MONTH), '-12-31 22:00:00'), CONCAT(CURDATE() + INTERVAL 1 DAY, ' 12:00:00'), CONCAT(YEAR(CURDATE() + INTERVAL 3 MONTH), '-12-30 23:59:59'), 1150, 0);

-- 票種資料表
CREATE TABLE ticket_type (
    TYPE_ID INT AUTO_INCREMENT PRIMARY KEY COMMENT '票種 ID',
    TICKET_ID INT NOT NULL COMMENT '對應活動 ID',
    TYPE_NAME VARCHAR(100) NOT NULL COMMENT '票種名稱 / 區域 / 價格說明',
    TYPE_PRICE INT NOT NULL COMMENT '票價',
    TYPE_QUANTITY INT NOT NULL COMMENT '可售張數',
    TYPE_REMAINING INT NOT NULL COMMENT '剩餘票數',
    TYPE_MAX_PER_PERSON INT NOT NULL DEFAULT 4 COMMENT '每人購買上限',
    TYPE_AREA VARCHAR(50) COMMENT '區域群組(座位圖分層)',
    TYPE_COLOR VARCHAR(20) COMMENT '座位圖顏色',
    TYPE_ROWS INT COMMENT '排數(NULL:自由座不配位)',
    TYPE_SEATS_PER_ROW INT COMMENT '每排座位數',
    TYPE_SORT INT NOT NULL DEFAULT 0 COMMENT '排序',
    LOCK_VERSION INT NOT NULL DEFAULT 0 COMMENT '樂觀鎖版本號',
    TYPE_CREATE_TIME DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '建立時間',
    TYPE_UPDATE_TIME DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    CONSTRAINT ticket_type_ticket_FK FOREIGN KEY (TICKET_ID) REFERENCES ticket(TICKET_ID)
) COMMENT='票種資料表';
-- 剩餘票數已經扣掉下面的示範訂單
INSERT INTO ticket_type (TICKET_ID, TYPE_NAME, TYPE_PRICE, TYPE_QUANTITY, TYPE_REMAINING)
VALUES (1, '搖滾區', 3200, 100, 98),(1, '看台區', 1800, 300, 297),(1, '一般票', 350, 250, 249),(1, '免費票', 0, 500, 500),
       (2, '搖滾區', 3200, 100, 96),(2, '看台區', 1800, 300, 300),(2, '一般票', 350, 250, 246),(2, '免費票', 0, 500, 500),
       (3, '搖滾區', 3200, 100, 100),(3, '看台區', 1800, 300, 300),(3, '一般票', 350, 250, 250),(3, '免費票', 0, 500, 500);

-- 訂單資料表
CREATE TABLE ticket_order (
    TICKET_ORD_ID INT AUTO_INCREMENT PRIMARY KEY COMMENT '訂單 ID',
    MEM_ID INT NOT NULL COMMENT '會員 ID',
    TYPE_ID INT NOT NULL COMMENT '票種 ID',
    TICKET_ORD_QUANTITY INT NOT NULL COMMENT '購買張數',
    TICKET_ORD_STATUS INT(2) NOT NULL DEFAULT 0 COMMENT '訂單狀態(0:待付款 1:已付款 2:已取消 3:退款中 4:已退款 5:逾時取消)',
    TICKET_ORD_TIME DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '下單時間',
    TICKET_ORD_AMOUNT INT NOT NULL COMMENT '實際付款金額（TYPE_PRICE × QUANTITY 快照）',
	TICKET_ORD_EXPIRE DATETIME COMMENT '付款期限（例如：下單後15分鐘）',
	TICKET_ORD_PAY_TIME DATETIME COMMENT '付款時間',
	TICKET_ORD_SEATS VARCHAR(500) COMMENT '配位結果(排-座，逗號分隔，例如 3-5,3-6)',
    CONSTRAINT ticket_order_member_FK FOREIGN KEY (MEM_ID) REFERENCES member(MEM_ID),
    CONSTRAINT ticket_order_ticket_type_FK FOREIGN KEY (TYPE_ID) REFERENCES ticket_type(TYPE_ID)
) COMMENT='訂單資料表';
INSERT INTO ticket_order (MEM_ID, TYPE_ID, TICKET_ORD_QUANTITY, TICKET_ORD_STATUS, TICKET_ORD_AMOUNT, TICKET_ORD_TIME, TICKET_ORD_EXPIRE, TICKET_ORD_PAY_TIME)
VALUES (1, 1, 2, 1, 6400, NOW(), NOW() + INTERVAL 15 MINUTE, NOW()),
       (2, 3, 1, 0, 350, NOW(), NOW() + INTERVAL 15 MINUTE, NULL),
       (6, 2, 3, 1, 5400, NOW() - INTERVAL 1 HOUR, NOW() - INTERVAL 45 MINUTE, NOW() - INTERVAL 55 MINUTE),
       (7, 5, 4, 1, 12800, NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 30 DAY + INTERVAL 15 MINUTE, NOW() - INTERVAL 30 DAY + INTERVAL 5 MINUTE),
       (8, 7, 4, 1, 1400, NOW() - INTERVAL 28 DAY, NOW() - INTERVAL 28 DAY + INTERVAL 15 MINUTE, NOW() - INTERVAL 28 DAY + INTERVAL 3 MINUTE),
       (9, 6, 2, 2, 3600, NOW() - INTERVAL 27 DAY, NOW() - INTERVAL 27 DAY + INTERVAL 15 MINUTE, NULL);
