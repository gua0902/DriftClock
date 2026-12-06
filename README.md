# 浮時 DriftClock

一款為讀書、專注與床邊靜置設計的原生 Android 時鐘。純黑 OLED 背景搭配巨大、極粗且負字距重疊的圓體數字；四個數字各自漂浮，相鄰數字使用不同顏色，重疊輪廓即時填入第三色。中央雙圓共用一套運動並保持正圓，封面使用羽化邊緣淡出。

![浮時版面示意](docs/design-preview.png)

> 上圖是依實際字體與版面係數產生的離線示意，不是實機截圖；示意圖中的專輯圖為假圖，實際封面、安全區與字體渲染仍以手機為準。

## 已完成

- 巨大數字時鐘，跟隨系統 12／24 小時制；12 小時制會顯示上午／下午標記。
- 四個數字各自有不同的漂浮相位；字形交集每帧依實際輪廓重算，第三色重疊會隨動作呼吸。
- 相鄰數字交替使用 A／B 兩色，全畫面最多三個前景色。
- 中央兩個圓共用同一套漂浮，但保持等比縮放與正圓；上圓為封面，下圓為播放／暫停。
- 封面會從 MediaSession URI 與通知圖中選最大像素來源，再用柔和邊緣融入黑色背景。
- 固定橫向顯示（sensorLandscape）。
- 五組配色；原本的五組色值與順序保持不變，選擇會保存。
- 純黑背景、全螢幕沉浸模式，以及只在 App 前景生效的保持螢幕開啟。
- 點一下畫面顯示配色、歌曲資訊與權限說明，數秒後自動隱藏。
- 沒有充電偵測、廣告、帳號或網路功能；番茄鐘不在本版範圍。
- **沒有隱形 seek／進度波紋、沒有陀螺儀視差。**

## 建置

需求：JDK 17、Android SDK（compileSdk 37）。專案附有 Gradle Wrapper，不需要另外安裝 Gradle。

```powershell
.\gradlew.bat :app:assembleDebug
```

APK 輸出：

```text
app\build\outputs\apk\debug\app-debug.apk
```

若已連接 Android 裝置並開啟 USB 偵錯：

```powershell
$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe install -r .\app\build\outputs\apk\debug\app-debug.apk
```

## 使用

1. 先在你的音樂 App 開始播放一首歌，確認系統通知列有音樂控制通知。
2. 開啟「浮時」，按 **開啟通知存取**。
3. 在 Android 系統設定中找到「浮時」，允許通知存取，再返回 App。
4. 上圓點會顯示封面；下圓點可控制播放／暫停。
5. 點一下空白畫面可切換配色或查看歌曲名稱。從螢幕邊緣滑動可暫時喚出系統列。

通知存取不是一般執行期權限，App 無法直接替你開啟，所以必須在系統設定確認。保持螢幕開啟則不需要權限。App 會固定橫向；Android 多視窗或桌面模式可能忽略方向鎖。

## 配色

五組配色集中在 `app/src/main/java/com/antigravity/driftclock/ui/theme/ClockPalettes.kt`，色值保留原本的配置：

- 青檸薰衣草
- 蜜桃汽水
- 冰川薄荷
- 靜謐牛奶
- 杏桃夕陽

新增配色時加入一個 `ClockPalette` 即可：

```kotlin
ClockPalette(
    id = "my-theme",                // 必須唯一
    displayName = "我的配色",
    digitA = Color(0xFFC7A6FF),     // 第 1、3 個數字
    digitB = Color(0xFFFF9D7A),     // 第 2、4 個數字
    accent = Color(0xFFE8FF70),     // 中央雙點與重疊處
    background = Color(0xFF000000), // 建議保持純黑
)
```

`control`、`onControl`、`secondaryText`、`panel` 都由這三個角色衍生，不會偷偷增加第四個色相。漂浮上限集中在 `ui/components/LiquidDrift.kt`；每個元件只在呼叫處指定自己的 `DriftLimits`，不是無限制隨機位移。

## 隱私與相容性

- Manifest 沒有 `INTERNET`、儲存空間、藍牙、震動或 `WAKE_LOCK` 權限。
- 音樂服務只在記憶體保留目前封面、歌名、歌手與播放狀態，不儲存通知清單，也不上傳任何資料。
- 音樂 App 必須提供標準 MediaSession，並提供可讀取的 `content://`／`file://` 封面 URI，或在 metadata／通知中提供位圖封面。
- 為維持離線與隱私，不會從 `https://` 封面網址下載圖片；只提供網址而沒有位圖的播放器會顯示音樂符號。
- 封面高解析 URI 只在播放器允許時讀取，失敗會回退到通知提供的 bitmap。

## 測試

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

測試涵蓋 12／24 小時制、跨分鐘更新、配色唯一性與循環、原始五組色值不變、三色上限、相鄰數字異色、版面寬高邊界，以及漂浮參數檢查。音樂通知、封面載入與實際正圓仍需在 Android 裝置上手動驗證。

## 主要程式位置

| 功能 | 檔案 |
| --- | --- |
| Activity、全螢幕、常亮、權限入口 | `MainActivity.kt` |
| 時鐘與所有 UI | `ui/DriftClockScreen.kt` |
| 巨大數字與動態第三色重疊 | `ui/components/OverlappingDigitPair.kt` |
| 版面比例計算 | `ui/ClockLayout.kt` |
| 漂浮動效 | `ui/components/LiquidDrift.kt` |
| 封面羽化 | `ui/components/FeatheredCircle.kt` |
| 配色 presets | `ui/theme/ClockPalettes.kt` |
| 通知與 MediaSession | `media/MusicNotificationListener.kt` |
| 高解析封面載入 | `media/ArtworkLoader.kt` |
| UI 音樂狀態 | `media/MediaUiState.kt` |
| 時間格式化 | `ClockTime.kt` |

數字字體為 [M PLUS Rounded 1c Black](https://fonts.google.com/specimen/M+PLUS+Rounded+1c)（weight 900），授權為 SIL Open Font License 1.1；完整授權見 `FONT-LICENSE.txt`。
