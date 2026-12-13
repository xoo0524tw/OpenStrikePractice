# StrikePractice 4.0.0 原始碼重建

本專案由本機 StrikePractice 4.0.0 JAR 重建。編譯目標為 Java 8；建置與維護工具使用 JDK 21。

## 建置

從專案根目錄使用 Maven 3.9 和 JDK 21 執行以下指令。首次建置需連網，Maven 會從倉庫解析所有編譯依賴。從舊版單模組專案升級時，請先用 clean 清除舊 target 內的類別。

```powershell
mvn clean package
```

依賴已快取時可使用 `mvn -o package`。輸出為 `target/StrikePractice-4.0.0.jar`。原始插件資源保持不變，`plugin.yml` 的版本字串仍為原檔的 `4.0.0-SNAPSHOT`。

如需另外指定最終插件的輸出位置，請傳入絕對路徑。各子模組的中間產物仍放在各自的 target。

```powershell
mvn -o "-Dstrikepractice.buildDirectory=$PWD/target/isolated-build" package
```

## 回歸測試

使用 JDK 21 與 Maven 3 執行 `mvn test`。首次執行需取得 JUnit 4、Mockito 與 Surefire 的依賴，之後可用 `mvn -o test`。執行 `mvn package` 時也會跑測試。測試工具只在測試階段使用，插件的目標仍為 Java 8。

- `StrikeConfigTest` 驗證自動更新保留自訂欄位、套用新增預設值，以及停用更新時保留原檔。
- `EnumContractsTest` 核對內建選單、列舉名稱和 Bot 設定。
- `SqlResourceTest` 核對 SQL 參數、舊資料欄位、關閉順序及例外。
- `GameplayTest` 檢查 Elo 分數門檻、回合勝負、套裝類型、座標及清單行為。
- `PluginContractsTest` 檢查權限、競技場篩選、排隊資格、套裝佔位符、物品分隔符和 SQL 連線的例外處理。
- `ReplayAndLoggingTest` 檢查回放資料、指令及日誌開關。
- `VersionCompatibilityTest` 使用隔離的類別載入器及最小測試 API 模擬 1.12.2、1.20.4 的版本判定與方塊資料讀取。
- `MenuActionTest` 驗證七種選單動作、大小寫、雜湊碰撞與點擊篩選。
- `ExplosionRollbackTest` 驗證爆炸回復清單依套裝規則篩選。
- `TeleportCleanupTest` 驗證先收集再移除掉落物的順序。
- `CheckedFailureTest` 驗證回呼保留原始例外及關閉資源時附帶的例外。

以上單元測試採用 Spigot API、模擬物件與自建測試資料，沒有連線至真實資料庫，也未啟動 Minecraft 伺服器。

## Java 格式

使用四個空格縮排，依語意安排換行。預設腳本只處理 UTF-8、LF、行尾空白及檔尾換行，保留人工縮排與斷行。檢查模式不會寫入檔案。

```powershell
./build-support/Format-Java.ps1 -Check
./build-support/Format-Java.ps1
```

如需評估整份程式碼重新排版的差異，使用 `-Check -Reflow`。單獨指定 `-Reflow` 會用 google-java-format 1.28.0 AOSP 模式改寫 Java 檔案，可能改動手工換行。只有這兩種模式需要排版器，腳本會校驗 SHA-256。

## 模組與依賴

Kotlin、PaperLib、XSeries、HikariCP、Adventure 與 BoostedYAML 使用 Maven 依賴，由 Shade 還原原有的套件前綴。Adventure 核心元件透過 4.26.1 BOM 對齊 MiniMessage 4.26.1，避免 FAWE BOM 將核心 API 降至 4.18.0，造成缺少方法。

根 POM 聚合所有模組。核心及 1.8.8 實作沿用 `src/`，由 `core/pom.xml` 編譯。`modern/` 用 Paper API 1.21.4 編譯新版功能。`nms/` 下各子模組分別使用該版 Spigot，避免不同伺服器版本互相覆蓋。`plugin/` 將各模組和執行期函式庫合併成一個可部署的 JAR。請在 IDE 匯入根 POM 並重新載入 Maven 專案。

Spigot、Paper、Netty、Badlion 及其他伺服器端 API 使用 provided 範圍。伺服器仍須安裝所需的選用插件。各版本對應及測試流程見 [建置支援說明](build-support/README.zh-TW.md)。

## 本次整理結果與驗證界線

2026-12-09 完成剩餘 165 個方法、26 個欄位與 8 個內部類別的語意命名，並整理全部 447 個 Java 檔的格式。擴大後的規則會檢查舊掃描漏掉的三字母、大小寫短名稱與註解成員；`ffa`、`elo` 等有意義名稱保留。名稱可能依實作推定，不保證全部都是作者原名。

[Phase 13 至 21 驗證紀錄](build-support/VERIFICATION.zh-TW.md) 列出原版位元碼核對結果、實服測試範圍和已知差異。

早期命名整理的比較以修正五處既有失效引用後的可建置版本為基準。依記錄的命名映射正規化後，674 個應用程式類別的位元組碼一致；ABI／enum 順序檢查通過，492 筆差分行為輸出一致。這些結果驗證本次整理，不能用來宣稱整個重建專案與最初的原始 JAR 完全等價。

跨版本載入驗證與多人整合測試的覆蓋範圍不同。若其他插件直接使用已改名的混淆成員，需同步更新引用。

詳細證據在本機 `analysis/PROGRESS.md` 與 `analysis/maintenance-20261209-232249/`；此目錄依既有 `.gitignore` 規則不納入版本控制。
