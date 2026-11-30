# MyOS 14 SystemUI APK analysis

## Input

- File: SystemUI_MFV_abroad.apk
- Size: 118,424,822 bytes (about 113 MiB)
- SHA-256: cb794a652ca8c5a9ebd805748d96bd8fedc1f36b3b2dbee999b4f47d298b7240
- ZIP entries: 9,336
- DEX files: classes.dex, classes2.dex, classes3.dex
- DEX sizes: 9,356,952; 9,370,344; 8,395,564 bytes
- resources.arsc: 25,642,040 bytes
- assets entries: 340

The class names and superclass relationships below were read from DEX
class definitions, not guessed from strings.

## Confirmed classes

| Purpose | Class | Superclass |
|---|---|---|
| Status bar view | com.android.systemui.statusbar.phone.PhoneStatusBarView | android.widget.FrameLayout |
| Notification shade view | com.android.systemui.shade.NotificationPanelView | android.widget.FrameLayout |
| Shade controller override | com.zte.controlcenter.policy.MfvNotificationPanelViewController | com.android.systemui.shade.NotificationPanelViewController |
| Navigation bar view | com.android.systemui.navigationbar.NavigationBarView | android.widget.FrameLayout |
| Keyguard status view | com.android.keyguard.KeyguardStatusView | android.widget.GridLayout |
| MyOS QS container | com.zte.mifavor.qs.MfvQSContainerImpl | android.widget.FrameLayout |
| MyOS QS panel | com.zte.mifavor.qs.MfvQSPanel | android.widget.LinearLayout |
| MyOS quick QS panel | com.zte.mifavor.qs.MfvQuickQSPanel | com.zte.mifavor.qs.MfvQSPanel |
| Control Center panel | com.zte.controlcenter.view.ControlCenterPanelView | android.widget.LinearLayout |
| Volume dialog background view | com.zte.mifavor.views.VolumeDialogBackView | androidx.constraintlayout.widget.ConstraintLayout |

The com.zte.adapt.* classes such as KeyguardStatusViewAdapt,
NavigationBarViewAdapt, MfvQSContainerImplAdapt, and
NotificationPanelViewControllerAdapt extend com.zte.base.ClassAdaptor.
They are adaptor/wrapper objects, not Android View subclasses. Do not hook
them as Views.

## Resource-table names observed

Names relevant to future view mapping include:

- zte_qs_background_primary
- zte_qs_tile_corner_radius
- zte_qs_detail_round_background
- statusbar_bg
- statusbar_bg_card
- notification_panel
- super_notification_shade
- super_notification_shade_mfv
- volume_dialog_background_color
- volume_panel_parent_layout
- volume_dialog_mfv

These names were found in the compiled resource table. Their numeric resource
IDs, configuration variants, and exact layout/view usage have not yet been
decoded. Do not hardcode guessed numeric IDs.

## Repository changes

- SystemUIHooks now targets the MyOS QS container before generic QS fallbacks.
- The volume target now hooks VolumeDialogBackView, a confirmed View subclass,
  instead of assuming a VolumeDialogImpl$CustomDialog class exists.
- Shade, status bar, navigation bar, and keyguard use classes confirmed in
  this APK's DEX.
- Effects remain OFF by default.

## Important limitations

A class existing in DEX and extending View does not prove that it is the
correct backdrop surface. RenderEffect applied to a whole panel can blur
foreground text, icons, and controls. The next step is to decode the resource
table/layout references and inspect the actual runtime view hierarchy before
enabling a target.

This analysis does not claim that the project builds successfully or that
Liquid Glass has been tested on the device. No APK was built from this change.
