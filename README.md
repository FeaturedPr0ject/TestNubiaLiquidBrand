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

The uploaded stock MyOS 14 SystemUI APK has now been inspected (SHA-256:
cb794a652ca8c5a9ebd805748d96bd8fedc1f36b3b2dbee999b4f47d298b7240).
The DEX contains the following device-vendor view classes:

- com.zte.mifavor.qs.MfvQSContainerImpl (FrameLayout)
- com.zte.mifavor.qs.MfvQSPanel (LinearLayout)
- com.zte.mifavor.qs.MfvQuickQSPanel (extends MfvQSPanel)
- com.zte.controlcenter.view.ControlCenterPanelView (LinearLayout)
- com.zte.mifavor.views.VolumeDialogBackView (ConstraintLayout)
- com.zte.controlcenter.policy.MfvNotificationPanelViewController
  (extends the AOSP NotificationPanelViewController)
- com.android.systemui.statusbar.phone.PhoneStatusBarView (FrameLayout)
- com.android.systemui.shade.NotificationPanelView (FrameLayout)
- com.android.systemui.navigationbar.NavigationBarView (FrameLayout)
- com.android.keyguard.KeyguardStatusView (GridLayout)

The com.zte.adapt.* classes named *Adapt are ClassAdaptor wrappers,
not Android Views, so they must not be treated as view targets.

Hooks now prefer the MyOS-specific QS container and volume background view,
while retaining verified Android 14 AOSP shade/status/navigation/keyguard
views. This confirms class existence and superclass types from DEX; it does
not yet prove that every candidate is the ideal visual backdrop at runtime.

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

The DEX class map has been updated from the uploaded APK. Resource-table
entry names include zte_qs_background_primary, zte_qs_tile_corner_radius,
statusbar_bg, notification_panel, and volume_dialog_background_color.
The resource table has not yet been decoded into numeric IDs or mapped to
specific runtime view instances. See [the full APK analysis](docs/MYOS14_SYSTEMUI_ANALYSIS.md).
Runtime view-tree validation and a successful device build/test are still
required before calling the effect fully working.

## Native Quick Settings blur preview (experimental)

The current debug branch can optionally request Android's native blur-behind
for the SystemUI shade window when **Quick settings panel** is enabled in the
module settings. It uses the existing Blur radius value and restores the
window's original blur flag/radius when the QS container detaches.

Important: Android blur-behind affects content behind the whole SystemUI
window, not only one Quick Settings card. The visible result depends on the
window's transparent regions and MyOS surface composition. This preview does
not yet apply the AGSL refraction shader to a confirmed isolated backdrop
surface. Keep the option off if the result affects more of the screen than
intended.

The diagnostic hook now records the MyOS QS view hierarchy, candidate resource
names, and candidate QS methods after layout changes. This is intentionally
kept in the project to support the next device-specific mapping step.
