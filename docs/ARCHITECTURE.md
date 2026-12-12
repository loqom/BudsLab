# Buds Lab Architecture

Buds Lab follows Clean Architecture + MVVM across 19 Gradle modules:

- **Pure Kotlin/JVM Layer (`:core:common`, `:domain`, `:audio-engine`)**: Zero Android framework dependencies, enabling fast JVM unit testing of all DSP mathematics and use cases.
- **Core Android Layer (`:core:design`, `:core:database`, `:core:audio`, `:core:bluetooth`, `:core:permissions`)**: Isolated platform adapters. Bluetooth protocol logic is strictly separated from the DSP engine so all audio features work even when no earbuds are connected.
- **Data Layer (`:data`)**: Room persistence (`PresetDao`, `CalibrationDao`, `PlaylistDao`, `RecentTrackDao`), DataStore preferences (`SoundProfileRepositoryImpl`, `SettingsRepositoryImpl`), and `MusicPlayerRepositoryImpl` wrapping Media3 `ExoPlayer`.
- **Feature Layer (`:feature:*`)**: 9 Jetpack Compose feature modules hosting all 18 screens, injected via Hilt.
