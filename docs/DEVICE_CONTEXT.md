# P606F17 Liquid Glass project context

Last updated: 2026-12-01

## Device and runtime

- Device: nubia P606F17 / Z2458
- ROM: stock MyOS 14
- Android: 14 / API 34
- Build: UP1A.231005.007 / 20250611.234510
- Fingerprint: nubia/P606F17/P606F17:14/UP1A.231005.007/20250611.234510:user/release-keys
- Architecture: ARM64
- Root: KernelSU
- Xposed framework: LSPosed Zygisk v2.2.2
- SystemUI package: com.android.systemui
- Module package: com.kyant.glassxposed

## Repository

- Repository: https://github.com/FeaturedPr0ject/TestNubiaLiquidBrand
- Device branch: nubia-p606f17-android14
- Base lineage: fork of danish3311/LiquidGlassXposed
- Keep this branch isolated from the Android 15 master branch.
- Build workflow: .github/workflows/build.yml
- Workflow builds both app-debug.apk and app-release.apk on each push.
- Latest known successful build before this context update: run #12, commit 6c0505d.

## Confirmed SystemUI targets from the stock APK DEX

- com.android.systemui.statusbar.phone.PhoneStatusBarView
- com.android.systemui.shade.NotificationPanelView
- com.android.systemui.navigationbar.NavigationBarView
- com.android.keyguard.KeyguardStatusView
- com.zte.mifavor.qs.MfvQSContainerImpl
- com.zte.mifavor.qs.MfvQSPanel
- com.zte.mifavor.qs.MfvQuickQSPanel
- com.zte.controlcenter.view.ControlCenterPanelView
- com.zte.mifavor.views.VolumeDialogBackView
- com.zte.controlcenter.policy.MfvNotificationPanelViewController

The com.zte.adapt.* *Adapt classes are ClassAdaptor wrappers, not Views.
Do not hook them as View instances.

## Existing source that must be preserved

- AGSL rounded-rectangle refraction and chromatic dispersion:
  app/src/main/java/com/kyant/glassxposed/shader/GlassShaders.kt
- Grain and tint shader:
  app/src/main/java/com/kyant/glassxposed/shader/NoiseTintShader.kt
- Effect factory:
  app/src/main/java/com/kyant/glassxposed/shader/GlassEffectFactory.kt
- Settings UI and persistence:
  app/src/main/java/com/kyant/glassxposed/settings/
  app/src/main/java/com/kyant/glassxposed/prefs/GlassPrefs.kt
- Third-party notices and licenses: NOTICE.md

Do not replace these files with a reduced sample project.

## Confirmed runtime log facts

Observed on 2026-12-01:

- LSPosed injected the module into com.android.systemui.
- Device guard passed for P606F17 and Android 14.
- Status bar, shade, nav bar, lockscreen, and volume view hooks mapped.
- MyOS QS hook mapped to MfvQSContainerImpl.addQSContent(LayoutInflater).
- The view returned for quick_settings_background was android.view.View and
  measured 0x0 at the time of the log.
- WindowManager.isCrossWindowBlurEnabled returned true.
- ro.surface_flinger.supports_background_blur returned 1.
- The shade window initially had FLAG_BLUR_BEHIND=false and radius 0.

## Current implementation status

- SystemUI hooks for status bar, shade, nav bar, lockscreen, and volume are
  mapping/diagnostic hooks; their generic whole-view RenderEffect path is
  intentionally skipped to keep text and icons sharp.
- The QS background hook previously only inspected a single resource view.
- GlassEffectFactory and AGSL shader sources exist but are not yet wired to a
  verified isolated backdrop view.
- OtherAppsHooks applies RenderEffect to the whole selected app decor view;
  this is separate from SystemUI glass and can blur foreground content too.
- The existing Quick settings panel setting is the opt-in for the native
  blur-behind preview. It is off by default.
- The native blur-behind preview affects content behind the whole SystemUI
  window, not a local QS card. Verify the visual region before adding tint or
  refraction.
- QuickSettingsViewDiagnostics records the actual view tree and relevant
  resource/method candidates after the next Debug install.

## Safe-work rules

- Do not modify boot, init_boot, vbmeta, recovery, or framework partitions.
- Do not flash anything.
- Only target com.android.systemui on this exact device/Android build.
- Keep effects off by default.
- Never apply RenderEffect to NotificationPanelView, QS panel, or another
  whole panel just to obtain backdrop blur; that would blur foreground text
  and controls.
- Preserve existing shader, UI, settings, and attribution files when fixing
  device-specific hooks.
- When a runtime resource or class is not confirmed, log it and keep the
  code path disabled rather than guessing a resource ID.
