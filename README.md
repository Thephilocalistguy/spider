# Miles Morales Android Game Launcher (Android Studio Project)

## Important Compatibility Notice
This application is **not** a native Android port of *Marvel's Spider-Man: Miles Morales*, nor does it contain or download any copyrighted game files. Android cannot natively execute Windows x64 DirectX 12 executables. This launcher manages an existing, legally owned Windows installation and integrates honestly with external ARM64 compatibility runtimes (Winlator, Mobox/Termux, Horizon Emu).

## Modules
- `:app` — Jetpack Compose dark obsidian/crimson UI, SAF picker, external runtime handoff.
- `:core-model` — Shared Kotlin domain models and enums.
- `:core-game-detection` — SAF `DocumentFile` recursive scanner detecting `MilesMorales.exe` and `asset_archive/`.
- `:core-verification` — Streaming 1 MB buffered SHA-256 verifier (prevents OOM on multi-GB archives).
- `:core-hardware` — Android ABI/RAM/storage/thermal probe + native NDK JNI `vulkan_probe.cpp`.
- `:core-runtime` — `PackageManager` runtime detection (with `<queries>`) and profile JSON exporter.
- `:core-config` — Jetpack DataStore persistence for profiles, graphics settings, and saved URIs.
- `:core-diagnostics` — 10-case error taxonomy and bounded structured log ring buffer.

## Audit Status
- **Fully Implemented (Android)**: SAF directory selection, executable/folder detection, streaming SHA-256 hashing, ARM64 ABI check, DataStore persistence, native JNI Vulkan query, runtime package detection, profile export, diagnostics.
- **Requires External Runtime**: Executing `MilesMorales.exe`, Wine, Box64 dynarec, VKD3D-Proton DX12 translation, Turnip Mesa driver.
- **Known Limitations**: External runtime forks do not guarantee a public third-party Intent API to auto-launch an arbitrary EXE silently; users import the exported profile into Winlator/Mobox manually.
- **Test Readiness**: `GameDirectoryScannerTest.kt` runs pure JVM assertions against `GameDirectoryScanner.evaluateEntries`.
