# Material 3 UI Migration Plan

Refactor core UI screens (Home, Settings, Player, Queue, Search) to adhere to Material 3 (M3) design principles and use `androidx.compose.material3` components (`MaterialTheme`, `Surface`, `Card`, `TopAppBar`, M3 buttons, and color schemes).

## User Review Required

> [!IMPORTANT]
> This refactor will update core UI components across Home, Settings, Player, Queue, and Search screens to follow Material 3 guidelines while retaining ViMusic's custom color palettes and existing playback engine functionality.

## Proposed Changes

### Theme & Design System
#### [MODIFY] [MainActivity.kt](file:///C:/Users/Nanerbs25/Pictures/ViMusicRevamped/app/src/main/kotlin/com/nanerbs25/vimusicrevamped/MainActivity.kt)
- Wrap root app content with Material 3 `MaterialTheme` mapped to ViMusic's `Appearance` and `ColorPalette`.

### Home Screen
#### [MODIFY] [HomeScreen.kt](file:///C:/Users/Nanerbs25/Pictures/ViMusicRevamped/app/src/main/kotlin/com/nanerbs25/vimusicrevamped/ui/screens/home/HomeScreen.kt)
- Adopt M3 surface cards, top app bar styling, and typography for home tabs and cards.

### Settings Screen
#### [MODIFY] [SettingsScreen.kt](file:///C:/Users/Nanerbs25/Pictures/ViMusicRevamped/app/src/main/kotlin/com/nanerbs25/vimusicrevamped/ui/screens/settings/SettingsScreen.kt)
- Update settings menu cards and appearance settings items to use M3 Surface cards and list item styling.

### Player & Controls UI
#### [MODIFY] [Player.kt](file:///C:/Users/Nanerbs25/Pictures/ViMusicRevamped/app/src/main/kotlin/com/nanerbs25/vimusicrevamped/ui/screens/player/Player.kt)
#### [MODIFY] [Controls.kt](file:///C:/Users/Nanerbs25/Pictures/ViMusicRevamped/app/src/main/kotlin/com/nanerbs25/vimusicrevamped/ui/screens/player/Controls.kt)
- Refactor player bottom sheet, top bar, and transport controls to follow M3 tonal button and surface styling.

### Queue UI
#### [MODIFY] [Queue.kt](file:///C:/Users/Nanerbs25/Pictures/ViMusicRevamped/app/src/main/kotlin/com/nanerbs25/vimusicrevamped/ui/screens/player/Queue.kt)
- Update queue bottom sheet, segmented tab bar, and suggestion action buttons to M3 segmented buttons and cards.

### Search UI
#### [MODIFY] [SearchScreen.kt](file:///C:/Users/Nanerbs25/Pictures/ViMusicRevamped/app/src/main/kotlin/com/nanerbs25/vimusicrevamped/ui/screens/search/SearchScreen.kt)
- Refactor search bar and search results to use M3 search view and card components.

## Verification Plan

### Automated Tests
- Run Gradle build (`:app:assembleDebug`) to ensure clean compilation and zero linter/type errors.

### Manual Verification
- Deploy app to test device/emulator and verify visual appearance and navigation across Home, Settings, Player, Queue, and Search screens.
