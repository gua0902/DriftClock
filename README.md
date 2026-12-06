# 浮時 DriftClock

一款為讀書、專注與床邊靜置設計的原生 Android 時鐘。純黑 OLED 背景搭配巨大、極粗且負字距重疊的圓體數字；相鄰數字使用不同顏色，重疊處與中央雙點使用更淺的第三色。時間、音樂封面和播放鍵會各自慢速漂浮，但位移、旋轉與縮放都有固定上限。

![浮時新版版面比例示意](docs/design-preview.png)

> 上圖是依實際字體與版面係數產生的離線比例示意，不是實機截圖；實際音樂封面、系統安全區與字體渲染仍以手機為準。

## 已完成

- 巨大數字時鐘，跟隨系統 12／24 小時制；12 小時制會顯示上午／下午標記。
- 數字使用真正的字形輪廓交集，重疊區填入第三色，不是透明度模擬。
- 相鄰數字交替使用 A／B 兩色，全畫面最多三個前景色。
- 冒號上點改為音樂封面，下點改為播放／暫停按鈕；兩點都使用較淺的第三色。
- 通知大圖優先，MediaSession 位圖備援；自動選擇目前播放或最近活動的媒體工作階段。
- 純黑背景、全螢幕沉浸模式，以及只在 App 前景生效的保持螢幕開啟。
- 數字組、封面與播放鍵有獨立週期的慢速漂浮，尊重系統「移除動畫」設定。
- 五組配色；選擇會保存，全部配色集中在一個檔案。
- 點一下畫面顯示配色、歌曲資訊與權限說明，數秒後自動隱藏。
- 沒有充電偵測、廣告、帳號或網路功能。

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

通知存取不是一般執行期權限，App 無法直接替你開啟，所以必須在系統設定確認。保持螢幕開啟則不需要權限。

## 配色擴充

編輯 `app/src/main/java/com/antigravity/driftclock/ui/theme/ClockPalettes.kt`，在 `ClockPalettes.presets` 加入一個 `ClockPalette` 即可。切換按鈕、保存與備援邏輯會自動套用，不需要修改時鐘畫面。

```kotlin
ClockPalette(
    id = "my-theme",                // 必須唯一
    displayName = "我的配色",
    digitA = Color(0xFFC7A6FF),     // 第 1、3 個數字
    digitB = Color(0xFFFF9D7A),     // 第 2、4 個數字
    accent = Color(0xFFE8FF70),     // 較淺的第三色：中央雙點與重疊處
    background = Color(0xFF000000), // 建議保持純黑
)
```

`control`、`onControl`、`secondaryText`、`panel` 都由這三個角色衍生，不會偷偷增加第四個色相。

漂浮上限則集中在 `ui/components/LiquidDrift.kt`；每個元件只在呼叫處指定自己的 `DriftLimits`，不是無限制隨機位移。

## 隱私與相容性

- Manifest 沒有 `INTERNET`、儲存空間、藍牙或 `WAKE_LOCK` 權限。
- 音樂服務只在記憶體保留目前封面、歌名、歌手與播放狀態，不儲存通知清單，也不上傳任何資料。
- 音樂 App 必須提供標準 MediaSession，並在通知中提供大圖，或在媒體 metadata 中提供位圖封面。
- 為維持離線與隱私，目前不會從封面 URL 下載圖片；只提供網址而沒有位圖的播放器可能顯示音樂符號。
- 各品牌系統對通知存取設定的名稱與入口可能不同。若重新開機後沒有更新，回到 App 或重新播放音樂即可觸發重連。
- 這不是系統 Always-on Display；離開 App 或螢幕由系統關閉後，就不會繼續常亮。

> OLED 長期顯示固定內容仍有烙印風險。漂浮可降低局部固定，但不能完全消除風險；長時間使用請降低螢幕亮度。

## 測試

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

測試涵蓋 12／24 小時制、跨分鐘更新、配色唯一性與循環、三色上限、相鄰數字異色、版面寬高邊界、中央雙點比例，以及漂浮參數檢查。音樂通知與實際常亮仍需要在 Android 裝置上手動驗證。

## 主要程式位置

| 功能 | 檔案 |
| --- | --- |
| Activity、全螢幕、常亮、權限入口 | `MainActivity.kt` |
| 時鐘與所有 UI | `ui/DriftClockScreen.kt` |
| 巨大數字與第三色重疊 | `ui/components/OverlappingDigitPair.kt` |
| 版面比例計算 | `ui/ClockLayout.kt` |
| 漂浮動效 | `ui/components/LiquidDrift.kt` |
| 配色 presets | `ui/theme/ClockPalettes.kt` |
| 通知與 MediaSession | `media/MusicNotificationListener.kt` |
| UI 音樂狀態 | `media/MediaUiState.kt` |
| 時間格式化 | `ClockTime.kt` |

數字字體為 [M PLUS Rounded 1c Black](https://fonts.google.com/specimen/M+PLUS+Rounded+1c)（weight 900），授權為 SIL Open Font License 1.1；完整授權見 `FONT-LICENSE.txt`。
