# syntax=docker/dockerfile:1
# holidayDessert 正式環境 Image（Spring Boot 3 / Java 17）
#
#   docker build -t holiday-dessert-backend .
#
# 資料庫、Redis 位址與密碼等設定只在執行時以環境變數提供
# （對照 ApplicationDelivery 的 configmap.yaml 與 secret 範例）。

# ---- 建置 ----
FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /src

# 先下載相依套件，pom.xml 沒變時可重用這一層快取
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
# 測試由 GitHub Actions 執行，建置 Image 時略過。
# pom.xml 的 maven-source-plugin 會另外產生 *-sources.jar，
# 建置 Image 時略過它，並只複製可執行的 Spring Boot jar。
RUN ./mvnw -B -q package -DskipTests -Dmaven.source.skip=true \
 && jar_file="$(find target -maxdepth 1 -name '*.jar' ! -name '*-sources.jar' ! -name '*-plain.jar' | head -n 1)" \
 && test -n "$jar_file" \
 && cp "$jar_file" /src/app.jar

# ---- 執行 ----
# 使用 Ubuntu 22.04（jammy）：其 Tesseract 為 4.1，與 Tess4J 4.5.x 相容
FROM eclipse-temurin:17-jre-jammy AS runtime
SHELL ["/bin/bash", "-o", "pipefail", "-c"]

# Tesseract OCR 原生函式庫；Tess4J 透過 JNA 載入 libtesseract.so 與 liblept.so
RUN apt-get update \
 && apt-get install -y --no-install-recommends tesseract-ocr=4.1.* \
 && rm -rf /var/lib/apt/lists/* \
 && ln -sf "$(find /usr/lib -name 'libtesseract.so.4' | head -n 1)" /usr/lib/libtesseract.so \
 && ln -sf "$(find /usr/lib -name 'liblept.so.5' | head -n 1)" /usr/lib/liblept.so

WORKDIR /app

# OcrService 以相對路徑 tessdata 讀取語言檔（chi_tra、chi_sim、eng）
COPY tessdata ./tessdata
COPY --from=build /src/app.jar ./app.jar

# 檔案日誌與上傳目錄；Kubernetes 會以 emptyDir / NAS 掛載覆蓋
RUN mkdir -p /app/logs /data/upload \
 && chown -R 1000:1000 /app/logs /data/upload

USER 1000:1000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
