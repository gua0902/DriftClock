# 浮時 DriftClock

目前版本：0.4.1

一款為讀書、專注與床邊靜置設計的原生 Android 時鐘。純黑 OLED 背景搭配巨大、極粗且負字距重疊的圓體數字；四個數字各自漂浮，相鄰數字使用不同顏色，重疊輪廓即時填入第三色。中央雙圓共用一套運動並保持正圓。

![浮時一般畫面](docs/design-preview.png)

![番茄鐘液面示意](docs/pomodoro-preview.png)

> 上圖是依實際字體與版面係數產生的離線示意，不是實機截圖；示意圖中的專輯圖為假圖，實際封面、安全區與手勢回饋仍以手機為準。

## 已完成

- 巨大數字時鐘，數字再放大約 9%，兩個中央圓直徑縮到約原本的三分之二；跟隨系統 12／24 小時制，12 小時制會顯示上午／下午標記。
- 依前鏡頭／螢幕切孔位置，數字與兩個圓會共同往鏡頭方向偏移 20dp，修正狀態列造成的視覺偏心。
- 四個數字各自漂浮；字形交集每帧依實際輪廓重算，第三色重疊會隨動作呼吸。
- 中央兩個圓共用同一套漂浮，保持等比縮放與正圓；上圓為封面，下圓為播放／暫停。
- 封面先在背景完成羽化 alpha bitmap，再顯示／淡入，避免白點、硬邊與鋸齒。
- 封面主色會從九組色票中匹配最接近的一組，換歌時跟著切換。
- 手動選色只鎖定目前歌曲；下一首會恢復封面自動匹配。
- Spotify 常回傳 `HARDWARE` 設定的專輯圖；這版會先轉成軟體 bitmap 再羽化，並降低快取與處理尺寸，避免播放器換封面時造成記憶體壓力。
- 雙擊封面：優先透過 `MediaController.sessionActivity` 開啟所屬播放器 App；Spotify 等播放器若沒有提供 session 入口，會退回用套件啟動意圖開啟。
- 左右滑動封面：超過圓點直徑 40% 且水平方向明確時才切歌；拖曳時只有極小的液態彈性位移，達門檻給一次極輕觸覺，放手彈回並淡入新封面。
- 長按播放鍵：啟動隱形番茄鐘；液面只出現在播放鍵內，從上往下填滿，使用每組固定的淺霧第四色與清晰液面。
- 固定橫向顯示（sensorLandscape）。
- 九組配色：原有五組保留，新增莓果霓虹、深海星雲、玫瑰石英、赤陶藍。
- 純黑背景、全螢幕沉浸模式，以及只在 App 前景生效的保持螢幕開啟。
- 點一下畫面顯示配色、歌曲資訊與權限說明，數秒後自動隱藏。
- 沒有充電偵測、廣告、帳號、網路、陀螺儀或舊的進度波紋。

## 使用

1. 先在你的音樂 App 開始播放一首歌，確認系統通知列有音樂控制通知。
2. 開啟「浮時」，按 **開啟通知存取**。
3. 在 Android 系統設定中找到「浮時」，允許通知存取，再返回 App。
4. 上圓點會顯示封面；下圓點可控制播放／暫停。
5. 點一下封面顯示控制列；雙擊封面開啟來源播放器。
6. 在封面上左滑／右滑切換下一首／上一首；需超過圓點直徑 40%。
7. 長按下方播放鍵約半秒開始 25 分鐘專注；再長按可暫停／繼續；番茄鐘啟動時雙擊播放鍵可重設。
8. 點一下空白畫面可切換配色或查看歌曲名稱。手動選色會在下一首被封面自動配色重新接管。

通知存取不是一般執行期權限，App 無法直接替你開啟，所以必須在系統設定確認。保持螢幕開啟不需要權限。App 會固定橫向；Android 多視窗或桌面模式可能忽略方向鎖。

## 番茄鐘

- 固定 25 分鐘專注、5 分鐘休息，不需要通知權限或前景服務。
- 專注時淺霧第四色從播放鍵頂端往下填；休息時同一個液面由下往上排空。
- 液面邊界清晰、不做羽化，也不參與數字重疊。
- 進度只存在播放鍵內，不新增文字、進度條或第二個圓。
- 暫停、關閉 App 或行程被回收後，下次開啟會依絕對時間恢復。
- 第四色只在番茄鐘啟動時出現；一般畫面仍嚴格維持三色。

## 封面主色與手動鎖定

- 取封面中心裁切後的主色，排除近黑、近白與低彩度像素。
- 以 OKLab 與九組色票比對，沒有足夠信心時保留目前配色。
- 手動點擊配色 chip 會鎖定目前 track；下一首自動恢復封面匹配。
- 高解析封面補載或通知更新不會被誤判為新歌。
- 自動匹配結果不寫入手動偏好；手動選擇仍會保存。

## 配色

原有五組色值保持不變。新增四組：

| 配色 | 數字 A | 數字 B | 第三色 | 番茄鐘第四色 |
|---|---|---|---|---|
| 莓果霓虹 | `#FF5C8A` | `#B388FF` | `#FFD1E8` | `#E4D9FF` |
| 深海星雲 | `#7C6CFF` | `#3DD9B4` | `#C9F7FF` | `#FFE0EA` |
| 玫瑰石英 | `#FF8A9E` | `#E6C7FF` | `#FFF0F5` | `#D9E8FF` |
| 赤陶藍 | `#FF7A59` | `#5CA8FF` | `#FFE1D6` | `#E6F7FF` |

番茄鐘第四色只會在 active 狀態使用。所有前景色在純黑上至少 3:1；舊五組與新四組由測試固定色值。

編輯 `app/src/main/java/com/antigravity/driftclock/ui/theme/ClockPalettes.kt` 可新增 `ClockPalette`：

```kotlin
ClockPalette(
    id = "my-theme",
    displayName = "我的配色",
    digitA = Color(0xFFC7A6FF),
    digitB = Color(0xFFFF9D7A),
    accent = Color(0xFFE8FF70),
    timerLiquid = Color(0xFFDCCFFF),
    background = Color(0xFF000000),
)
```

## 建置與測試

需求：JDK 17、Android SDK（compileSdk 37）。

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

APK 輸出：`app\build\outputs\apk\debug\app-debug.apk`

測試涵蓋時間格式、配色與第四色、封面主色分析、九組 Palette 匹配、羽化曲線、手勢 40% 門檻、番茄鐘狀態機、鏡頭偏移、版面邊界與漂浮參數。封面手勢、`sessionActivity`、Spotify 相容性、實機觸覺與液面觀感仍需在 Android 裝置上手動驗證。

## 隱私與相容性

- Manifest 沒有 `INTERNET`、儲存空間、藍牙、震動或 `WAKE_LOCK` 權限。
- 音樂服務只在記憶體保留目前封面、歌名、歌手、主色與播放狀態，不儲存通知清單，也不上傳資料。
- 音樂 App 必須提供標準 MediaSession；封面 URI 只讀取 `content://`／`file://`。
- 封面、主色分析與羽化都在本機完成；不從網路下載封面。
- 雙擊開啟來源 App 使用播放器提供的 `sessionActivity`，不可用時安全忽略。
- 番茄鐘狀態只存在本機 SharedPreferences。

## 主要程式位置

| 功能 | 檔案 |
| --- | --- |
| Activity、全螢幕、常亮、權限入口 | `MainActivity.kt` |
| 時鐘與所有 UI | `ui/DriftClockScreen.kt` |
| 巨大數字與動態第三色重疊 | `ui/components/OverlappingDigitPair.kt` |
| 封面手勢門檻 | `ui/components/ArtworkSwipe.kt` |
| 封面羽化與主色處理 | `media/ArtworkProcessor.kt`、`media/AlbumColorAnalyzer.kt` |
| 封面色匹配 | `media/AlbumPaletteMatcher.kt` |
| 番茄鐘狀態 | `pomodoro/PomodoroTimer.kt`、`pomodoro/PomodoroController.kt` |
| 版面比例 | `ui/ClockLayout.kt` |
| 漂浮動效 | `ui/components/LiquidDrift.kt` |
| 九組配色 | `ui/theme/ClockPalettes.kt` |
| 通知與 MediaSession | `media/MusicNotificationListener.kt` |
| 高解析封面載入 | `media/ArtworkLoader.kt` |

數字字體為 [M PLUS Rounded 1c Black](https://fonts.google.com/specimen/M+PLUS+Rounded+1c)（weight 900），SIL Open Font License 1.1；完整授權見 `FONT-LICENSE.txt`。
