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

## Spigot 1.8.8 本機載入驗證

在專案根目錄使用 Python 3 與 Java 8。預設核心取自本機 Maven 快取，可用 `--core` 指定另一個可執行的 Spigot 1.8.8 JAR。插件請選 Maven package 產生的完整 JAR。只有在已閱讀並同意 [Minecraft EULA](https://aka.ms/MinecraftEULA) 後才可使用 `--accept-eula`。

```powershell
$java8 = "$env:USERPROFILE/.jdks/temurin-1.8.0_514/bin/java.exe"
python build-support/verify-spigot.py --java $java8 --plugin target/StrikePractice-4.0.0.jar --accept-eula
```

每次執行會在 `analysis/phase12/server-*` 新建一個測試服，複製兩個 JAR，寫入 EULA 及設定，然後在同一目錄冷啟動與重啟各一次。僅監聽 127.0.0.1 的動態埠，開啟白名單及正版驗證，停用 RCON、Query 和兩項統計服務。未限制對外連線，請使用可信的 JAR。

兩輪都會查詢插件版本，執行兩次 `strikepractice debug`，在伺服器就緒約十秒後送出 `stop`。重啟前檢查四個資料檔存在。回傳碼 0 表示兩輪依序出現啟用、就緒、指令回應、停用與存檔訊息，程序正常退出，且主控台沒有匹配錯誤關鍵字。請另查 `console-1.log` 和 `console-2.log` 的 WARN 訊息。目錄會保留世界與插件資料，無須手動關服。這項測試未驗證玩家對戰、資料內容或外掛整合。

## 雙玩家與 SQL 回歸測試

`test-game.py` 使用 Python 3.10 以上版本的標準庫、兩個本機 Minecraft 1.8.8 協定客戶端、Spigot、Citizens、PlaceholderAPI 與 Windows 版 MariaDB。每次執行都會新增測試目錄。此模式只綁定 127.0.0.1，使用離線身分並在臨時服授予 RedTest 管理權限，勿對外轉發連接埠。只在已同意 [Minecraft EULA](https://aka.ms/MinecraftEULA) 時傳入 `--accept-eula`。

此次使用 [Citizens 2.0.33 build 3300](https://ci.citizensnpcs.co/job/Citizens2/3300/artifact/dist/target/Citizens-2.0.33-b3300.jar)、PlaceholderAPI 2.11.6，以及 [MariaDB4j 的 Windows x64 核心](https://repo.maven.apache.org/maven2/ch/vorburger/mariaDB4j/mariaDB4j-db-winx64/10.11.5-fix1/mariaDB4j-db-winx64-10.11.5-fix1.jar)。將 Citizens 存成 `analysis/phase12/Citizens.jar`，以 ZIP 格式解開資料庫 JAR 到 `analysis/phase12/db`。如已備妥這些檔案，可直接執行以下指令。首次啟動 Citizens 可能需連網取得相依庫。

```powershell
$java8 = "$env:USERPROFILE/.jdks/temurin-1.8.0_514/bin/java.exe"
$bin = (Get-ChildItem analysis/phase12/db -Recurse -Filter mariadbd.exe | Select-Object -First 1).DirectoryName
$papi = "$env:USERPROFILE/.m2/repository/me/clip/placeholderapi/2.11.6/placeholderapi-2.11.6.jar"
python build-support/test-game.py --java $java8 --plugin target/StrikePractice-4.0.0.jar --bin $bin --extra $papi analysis/phase12/Citizens.jar --accept-eula
```

腳本建立獨立的 MariaDB 資料目錄與隨機密碼，不註冊系統服務。它取用原始碼目錄的 config.yml，啟用 SQL 與全場次儲存，關閉地圖選單和自動堆疊，允許主場地建築。執行期間會在測試目錄寫入資料庫連線資訊，請勿散布該目錄。

測試涵蓋組隊、建立競技場、Nodebuff 配對與決鬥、BuildUHC 放置與還原方塊、回放及重啟後的紀錄讀取。勝負由伺服器指令和投降觸發。結束時核對玩家、比賽、參賽者及回放筆數。請確認輸出 PASS、程序回傳 0，並查閱同一目錄內的 integration.log、restart.log、db.log。
