# StrikePractice 4.0.0 原始碼重建

本專案由本機 StrikePractice 4.0.0 JAR 重建。應用程式包含 447 個 Java 檔，編譯目標為 Java 8；建置與維護工具使用 JDK 21。

## 建置

使用 Maven 3 與 JDK 21：

```powershell
mvn package
```

依賴已快取時可使用 `mvn -o package`。輸出為 `target/StrikePractice-4.0.0.jar`。原始插件資源保持不變，`plugin.yml` 的版本字串仍為原檔的 `4.0.0-SNAPSHOT`。

需要隔離建置時，可指定新目錄，避免混入 IDE 產生的舊 class：

```powershell
mvn -o '-Dstrikepractice.buildDirectory=target/isolated-build' package
```

## Java 格式

全部應用程式及建置支援 Java 檔採 google-java-format 1.28.0 的 AOSP 格式，使用四空格縮排，統一長運算式、參數列、方法鏈換行及 import 排序。`.editorconfig` 設定 UTF-8、LF 與檔尾換行。

```powershell
./build-support/Format-Java.ps1
./build-support/Format-Java.ps1 -Check
```

腳本會校驗排版器 SHA-256。工具不在本機時才從官方 GitHub release 下載；已有快取時可離線使用。長字串不重寫。

## 依賴與 API 橋接

Kotlin、PaperLib、XSeries、HikariCP、Adventure 與 BoostedYAML 使用 Maven 依賴，由 Shade 還原原有的套件前綴。Adventure 核心元件透過 4.26.1 BOM 對齊 MiniMessage 4.26.1，避免 FAWE BOM 將核心 API 降至 4.18.0，造成缺少方法。

`deps/provided-api-stubs.jar` 是多版本伺服器 API 的編譯橋接，必須保留在 classpath，並由 Shade 排除。它不提供執行期實作。伺服器端仍須提供對應的 Bukkit／Paper／NMS 與需要的外部插件。

重建橋接的方法、固定輸入及限制請見 [build-support/README.zh-TW.md](build-support/README.zh-TW.md)。

## 本次整理結果與驗證界線

2026-12-09 完成剩餘 165 個方法、26 個欄位與 8 個內部類別的語意命名，並整理全部 447 個 Java 檔的格式。擴大後的規則會檢查舊掃描漏掉的三字母、大小寫短名稱與註解成員；`ffa`、`elo` 等有意義名稱保留。名稱可能依實作推定，不保證全部都是作者原名。

本次比較以修正五處既有失效引用後的可建置版本為基準。依記錄的命名映射正規化後，674 個應用程式類別的位元組碼一致；ABI／enum 順序檢查通過，492 筆差分行為輸出一致。這些結果驗證本次整理，不能用來宣稱整個重建專案與最初的原始 JAR 完全等價。

實服載入、多版本 NMS、對戰、錄影、資料庫及第三方插件整合仍須另外測試。若其他插件直接使用已改名的混淆成員，需同步更新引用。

詳細證據在本機 `analysis/PROGRESS.md` 與 `analysis/maintenance-20261209-232249/`；此目錄依既有 `.gitignore` 規則不納入版本控制。
