# 建置支援工具

## 格式

`Format-Java.ps1` 固定使用 google-java-format 1.28.0，採 AOSP 四空格縮排。`-Check` 只查核，不修改檔案；未指定時會整理 `src/main/java` 與本目錄的 Java 檔。

排版器固定 SHA-256：

```text
32342e7c1b4600f80df3471da46aee8012d3e1445d5ea1be1fb71289b07cc735
```

官方來源：<https://github.com/google/google-java-format/releases/tag/v1.28.0>。

## 重建編譯用 API 橋接

```powershell
./build-support/Regenerate-ApiStubs.ps1 -Output 'target/api-stubs/rebuilt.jar'
```

使用 JDK 21，可透過 `-JavaHome` 指定位置；`-MavenRepository` 可指定 Maven 快取。輸出必須是新檔案，腳本不覆蓋現有 JAR。旁邊的 `.inputs.json` 記錄輸入與輸出雜湊。

輸入需先存在本機 Maven 快取：

| 用途 | 版本 |
| --- | --- |
| Bukkit 基底 API | Spigot API 1.8.8-R0.1-SNAPSHOT |
| 較新版 API 簽章 | Paper API 1.21.4-R0.1-SNAPSHOT |
| NMS／CraftBukkit | Spigot 1.8.8、1.12.2、1.13.2、1.14.4、1.15.2、1.16.5，皆為 R0.1-SNAPSHOT |
| 產生工具 | ASM、ASM Tree、ASM Commons 9.10.1 |

`api-stubs-inputs.json` 保存這次使用的八個伺服器 API 輸入雜湊；若快取中的 SNAPSHOT 已變更，腳本會停止，避免悄悄生成不同的橋接。ASM JAR 需另存在相同 Maven 快取中。

`BuildApiStubs.java` 合併新舊 Bukkit API，複製本機伺服器 JAR 的 NMS、CraftBukkit、Netty、Authlib 與 Brigadier 類別。`v1_9_R2` 由 `v1_8_R3` 重映射後補簽章，Badlion Timer API 則由已知簽章產生。這兩者仍屬編譯橋接，沒有以真實執行期替代品驗證。

本次重建的 27,296 個 class 與現有 `deps/provided-api-stubs.jar` 每個 class 的位元組一致；排序與固定 ZIP 時間後，連續兩次重建的整份 JAR SHA-256 亦相同：

```text
6beb09a81aee43745080bf645bbb3fc773bf50f279cb8246941d581d72e871f8
```

這是新生成 JAR 的雜湊，與既有 JAR 因 ZIP 順序／時間造成的容器差異分開看待。已保留現有橋接檔。

## 依賴修正

重建專案原本同時打包 MiniMessage 4.26.1 與 Adventure API 4.18.0，缺少 `Component.append(List)` 與 `Component.object(ObjectContents)`。根目錄 POM 現在優先匯入 Adventure 4.26.1 BOM，保留 Adventure Platform 4.4.1。

修正後對 JAR 內類別所引用的 23,843 個不同方法／欄位目標做靜態解析，在目前的 Maven／編譯橋接 classpath 下沒有缺少成員或無法解析的外部父型別。這項檢查不會執行網路、資料庫或 Minecraft 伺服器流程，也不代表所有可選的反射載入類別均已驗證。
