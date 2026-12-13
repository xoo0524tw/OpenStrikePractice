# 建置支援工具

## 格式

`Format-Java.ps1` 在指定 `-Reflow` 時使用 google-java-format 1.28.0，採 AOSP 四空格縮排。`-Check` 只查核，不修改檔案；預設檢查核心、測試、modern 及所有 NMS 模組的 Java 檔。

排版器固定 SHA-256：

```text
32342e7c1b4600f80df3471da46aee8012d3e1445d5ea1be1fb71289b07cc735
```

官方來源：<https://github.com/google/google-java-format/releases/tag/v1.28.0>。

## Maven 多版本編譯

使用 JDK 21 和 Maven 3.9 在專案根目錄建置。以下 PowerShell 指令使用全新的快取目錄，適合驗證沒有依賴本機預先安裝的 JAR。

```powershell
$repo = Join-Path $env:TEMP ("strikepractice-m2-" + [guid]::NewGuid())
mvn -B "-Dmaven.repo.local=$repo" clean package
```

| 模組 | 編譯用途 | 伺服器版本 |
| --- | --- | --- |
| modern | 新版方塊、事件、玩家、藥水及世界 API | Paper API 1.21.4 |
| core | 共用邏輯、v1_8_R3 與方塊更新器 | Spigot API 與 Spigot 1.8.8 |
| nms/v1_9_R2 | 封包及伺服器內部實作 | Spigot 1.9.4 |
| nms/v1_12_R1 | 同上 | Spigot 1.12.2 |
| nms/v1_13_R2 | 同上 | Spigot 1.13.2 |
| nms/v1_14_R1 | 同上 | Spigot 1.14.4 |
| nms/v1_15_R1 | 同上 | Spigot 1.15.2 |
| nms/v1_16_R3 | 同上 | Spigot 1.16.5 |
| plugin | Maven Shade 合併為 target/StrikePractice-4.0.0.jar | Java 8 位元碼 |

伺服器內部實作使用 CodeMC NMS 倉庫的 org.spigotmc:spigot。各版本只引用對應伺服器和核心模組。舊版 Badlion Timer API 從 JitPack 取得 com.github.BadlionNetwork:BadlionClientTimerAPI:1.2.2。Paper API、Spigot 及 Citizens 使用 SNAPSHOT，遠端快照可能變動。核心依賴 modern 的編譯結果，Paper API 不會傳入核心的 classpath。請勿將中間模組 JAR 或伺服器 JAR 放進 plugins。

## 依賴修正

重建專案原本同時打包 MiniMessage 4.26.1 與 Adventure API 4.18.0，缺少 `Component.append(List)` 與 `Component.object(ObjectContents)`。根目錄 POM 現在優先匯入 Adventure 4.26.1 BOM，保留 Adventure Platform 4.4.1。

根 POM 也固定 Adventure Platform 4.4.1 與 PaperLib 1.0.7，以保持核心和最終打包版本一致。

## Spigot 本機載入驗證

在專案根目錄使用 Python 3 與 Java 8。預設核心取自本機 Maven 快取，可用 `--core` 指定其他版本的可執行 Spigot JAR。插件請選 Maven package 產生的完整 JAR。只有在已閱讀並同意 [Minecraft EULA](https://aka.ms/MinecraftEULA) 後才可使用 `--accept-eula`。

```powershell
$java8 = "$env:USERPROFILE/.jdks/temurin-1.8.0_514/bin/java.exe"
python build-support/verify-spigot.py --java $java8 --plugin target/StrikePractice-4.0.0.jar --accept-eula
```

每次執行會在 `analysis/phase12/server-*` 新建一個測試服，複製兩個 JAR，寫入 EULA 及設定，然後在同一目錄冷啟動與重啟各一次。僅監聽 127.0.0.1 的動態埠，開啟白名單及正版驗證，停用 RCON、Query 和兩項統計服務。未限制對外連線，請使用可信的 JAR。

兩輪都會查詢插件版本，執行兩次 `strikepractice debug`，在伺服器就緒約十秒後送出 `stop`。重啟前檢查四個資料檔存在。回傳碼 0 表示兩輪依序出現啟用、就緒、指令回應、停用與存檔訊息，程序正常退出，且主控台沒有匹配錯誤關鍵字。請另查 `console-1.log` 和 `console-2.log` 的 WARN 訊息。目錄會保留世界與插件資料，無須手動關服。這項測試未驗證玩家對戰、資料內容或外掛整合。

本機以 Java 8 驗證 1.8.8、1.9.4、1.12.2、1.13.2、1.14.4、1.15.2 及 1.16.5。1.16.5 預設平坦世界的生成設定會觸發 `No key layers` 與 `No key structures`。下列指令對 1.16.5 改用 `--single-world`，讓競技場與出生點共用普通世界，不啟用堆疊。此選項僅修改測試服設定，未驗證該版多世界堆疊。

```powershell
# $repo 指向建置時使用的 Maven 快取。若使用預設快取，請設為 "$env:USERPROFILE/.m2/repository"。
foreach ($version in '1.8.8','1.9.4','1.12.2','1.13.2','1.14.4','1.15.2','1.16.5') {
    $id = "$version-R0.1-SNAPSHOT"
    $core = "$repo/org/spigotmc/spigot/$id/spigot-$id.jar"
    $options = @()
    if ($version -eq '1.16.5') { $options += '--single-world' }
    python build-support/verify-spigot.py --java $java8 --core $core --plugin target/StrikePractice-4.0.0.jar --accept-eula @options
    if ($LASTEXITCODE -ne 0) { throw "Spigot $version 驗證失敗" }
}
```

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

## 部署檔檢查與實機情境

在專案根目錄執行下列指令。CI 會執行格式檢查、建置、單元測試和部署檔檢查。實機測試需要單獨執行。

```powershell
python build-support/check-package.py target/StrikePractice-4.0.0.jar
```

檢查涵蓋七個 NMS 實作、相容模式、原始資源、Java 8 類別版本，以及部分伺服器端 API 是否誤打包。版本化的模組描述檔不列入 Java 8 基礎類別檢查。

以下指令沿用前節的本機路徑與 EULA 前提。每種模式都建立獨立伺服器與資料庫。請預留數分鐘，並從輸出的第一行找本次的伺服器目錄。

```powershell
$gameArgs = @(
    '--java', $java8,
    '--plugin', 'target/StrikePractice-4.0.0.jar',
    '--bin', $bin,
    '--extra', $papi, 'analysis/phase12/Citizens.jar',
    '--accept-eula'
)
python build-support/test-game.py @gameArgs --extended
python build-support/test-game.py @gameArgs --parties
python build-support/test-game.py @gameArgs --events
python build-support/test-game.py @gameArgs --editor
python build-support/test-game.py @gameArgs --replay-errors file
python build-support/test-game.py @gameArgs --replay-errors database
```

- `--editor` 讓 RedTest 設定編輯地點，交換鑽石劍與終界珍珠，透過鐵砧選單儲存。第二次啟動須能直接回到編輯地點，載入後 36 格物品和 NBT 都須吻合。
- `--replay-errors file` 與 `--replay-errors database` 在新建的測試目錄或資料庫放入 `match: invalid`。兩者都會觸發插件清除無效回放，測試同時檢查日誌與實際刪除結果。此資料為有效 YAML，測試的是欄位型別錯誤。
- `--extended` 檢查套裝編輯、自訂套裝選單標題、排名擊殺門檻、授予 BlueTest 管理權限後的排名勝負、關服後的 Elo，以及 Citizens Bot 難度選取與投降。未測試完整物品編輯或所有 AI 策略。
- `--parties` 建立四名客戶端，驗證 Party FFA、分隊、兩隊對戰。再把場地改為 FFA，重啟後檢查兩種加入指令與死亡重生。
- `--events` 使用 sumoevent 與 brackets 專用場地，測試 Sumo、Brackets、Juggernaut、LMS 和 KOTH。KOTH 計時在測試目錄縮短至 7 秒。Juggernaut 用指令淘汰 RedTest，LMS 由一名玩家斷線觸發勝負結算。各活動的斷言見 `hosted_events`。

原版備份名稱只精確到分鐘。若第一次啟動已備份預置設定，載入測試會在必要時等到下一分鐘再重啟。手動於同分鐘連續重啟仍可能看到 FileAlreadyExistsException。測試保留此例外的失敗判定。

原版的排名訊息模板使用 `<new1>`、`<new2>`，程式傳入 `<elo1>`、`<elo2>`。原版解碼後 Duel 位元碼的常數位移為 41、56，PartyVsParty 為 151、166。顯示可能留下未替換的文字，排名測試另以關服後的資料表驗證實際分數。

## 啟動故障測試

沿用上方的 Java 8、Spigot 1.8.8 與 EULA 設定。腳本建立兩個獨立目錄，在回環介面模擬資料庫拒絕連線，另以不完整的 YAML 測試設定載入失敗。

```powershell
$core = "$env:USERPROFILE/.m2/repository/org/spigotmc/spigot/1.8.8-R0.1-SNAPSHOT/spigot-1.8.8-R0.1-SNAPSHOT.jar"
python build-support/test-startup-failure.py --core $core --plugin target/StrikePractice-4.0.0.jar --java $java8 --accept-eula
```

兩案均須出現預期原因並停用插件，伺服器須能完成啟動和關服。正常載入與故障測試使用不同的成功條件。完整結果見[驗證紀錄](VERIFICATION.zh-TW.md)。
