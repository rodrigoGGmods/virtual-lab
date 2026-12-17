# Third-party notices

The Gradle Wrapper (gradlew, gradlew.bat and gradle/wrapper/gradle-wrapper.jar) is build tooling from the Gradle project, licensed under Apache License 2.0. Its notices are retained in generated scripts and gradle/WRAPPER_LICENSE.txt. It is not embedded in the Android application.

Android SDK/NDK, Gradle and the Android Gradle Plugin are separate build tools and are not bundled in the APK. The APK contains no advertising SDK.

## Bundled in the APK since 0.15.0

The virtual-space engine and its runtime dependencies are bundled in the APK. A copy of these notices and of the license texts ships inside the APK at `assets/licencas/`.

| Component | Source | License |
|---|---|---|
| NewBlackbox (Bcore and black-reflection), commit 6e6d901, modified by `motor/newblackbox_rme.patch` | https://github.com/LamPPKK/NewBlackbox | Apache License 2.0, Copyright 2022 BlackBox |
| Dobby (prebuilt static library inside NewBlackbox) | https://github.com/jmpews/Dobby | Apache License 2.0 |
| xDL (sources inside NewBlackbox) | https://github.com/hexhacking/xDL | MIT, Copyright (c) 2020-2024 HexHacking Team |
| FreeReflection 3.2.2 | https://github.com/tiann/FreeReflection | MIT, Copyright (c) 2018 weishu |
| toml4j 0.7.2 | https://github.com/mwanji/toml4j | MIT, Copyright (c) 2013-2015 Moandji Ezana |
| AndroidX AppCompat 1.7.1, Material Components 1.13.0 and their AndroidX dependencies | https://developer.android.com/jetpack/androidx | Apache License 2.0 |

NewBlackbox states that it derives from VirtualApp and VirtualAPK. The provenance of the inherited code has not been audited. See `motor/LEIAME.md`.

The NewBlackbox modifications are:

- the log sender that uploaded device logs to a third party is disabled;
- root hiding and anti-detection are removed;
- guest processes are made inspectable;
- the native build is adjusted.

These modifications are described in `motor/LEIAME.md`.
