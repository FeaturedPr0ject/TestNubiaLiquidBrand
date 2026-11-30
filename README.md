# Liquid Glass for nubia P606F17

A device-targeted LSPosed build of LiquidGlassXposed for:

- Device: nubia P606F17 / Z2458
- ROM: stock MyOS 14
- Android: 14 / API 34
- Build: UP1A.231005.007 / 20250611.234510
- Architecture: arm64-v8a
- Root: KernelSU
- Xposed: LSPosed Zygisk

This branch is restricted to com.android.systemui and checks Build.DEVICE
equals P606F17 plus Android API 34 before installing hooks. It does not modify
boot, init_boot, framework files, or the ROM.

## Important compatibility status

The original hook names were verified against crDroid Android 15, not the
stock nubia SystemUI. This branch adds Android 14 class-name fallbacks and
logs the class selected for each target, but the exact MyOS 14 view mapping
is still unverified until the stock APK at
/system_ext/priv-app/SystemUI_MFV_abroad/SystemUI_MFV_abroad.apk is inspected.

The module uses Android RenderEffect and AGSL RuntimeShader (API 33+).
This makes the rendering APIs available on Android 14, but does not prove
that a particular MyOS SystemUI view is a suitable glass backdrop.

## Safety and performance

- Every SystemUI effect is OFF by default.
- Only add com.android.systemui to the LSPosed scope.
- Other app hooks are not installed by the entry point.
- Large views above 2.2 million pixels are skipped to reduce GPU pressure.
- Effects are cleared when a hooked view detaches or its setting is disabled
  and the view lays out again.
- Layout listeners are registered once per view; shader effects are rebuilt
  only when the view size or effect settings change.
- The lockscreen effect remains OFF by default because stock MyOS already
  provides lockscreen blur.

Applying RenderEffect to a whole panel can blur its text and icons as well as
its background. True backdrop glass requires mapping the correct background
container from the actual MyOS SystemUI APK. Do not enable Shade or QS until
that mapping is checked.

## Build

Open this repository in Android Studio with JDK 17, or run:

    ./gradlew :app:assembleDebug

The APK is generated at:

    app/build/outputs/apk/debug/app-debug.apk

GitHub Actions builds debug and release APK artifacts on each push.

## LSPosed setup

1. Install the debug APK.
2. Enable the module in LSPosed.
3. Set scope to System UI only (com.android.systemui).
4. Leave every target disabled for the first boot.
5. Inspect LSPosed logs for GlassXposed lines and confirm which MyOS classes
   were found before enabling any effect.
6. Enable one small target at a time. Restart System UI after changing scope
   or installing a new APK.

## Liquid Glass pipeline

The effect pipeline uses:

1. RenderEffect blur
2. AGSL rounded-rectangle refraction and optional chromatic dispersion
3. Optional grain and tint

Shader source is ported from Kyant0/AndroidLiquidGlass and chrisbanes/haze.
See NOTICE.md for third-party attribution and licenses.

## Remaining device-specific work

The MyOS SystemUI APK must be decoded and its DEX/resource IDs inspected to
replace generic AOSP class guesses with exact nubia view classes. Until then,
this branch is a guarded compatibility baseline, not a claim of fully working
Liquid Glass on P606F17.
