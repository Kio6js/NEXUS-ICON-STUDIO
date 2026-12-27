# KernelSU manager adaptation

Revision 6f02d30148555d8bed2ac4a2da8e8063013bfa59, modified 2026-12-18.
Base URL https://github.com/tiann/KernelSU/tree/6f02d30148555d8bed2ac4a2da8e8063013bfa59/manager/app/src/main/java/me/weishu/kernelsu/ui/component/

- miuix/animation/DampedDragAnimation.kt → DampedDragAnimation.kt. Ported to Compose frame clock, disabled motion paths, absolute pointer coordinates and velocity settling.
- miuix/modifier/DragGestureInspector.kt → DragGestureInspector.kt. Standard Kotlin lookups and cancellation on multiple contacts.
- FloatingBottomBar.kt → RenaissanceActivity.Navigation. Adapted panel displacement, velocity deformation and selection callbacks. The Nexus glyphs, tint, glass rendering and tab semantics remain local. Upstream attributes the compose-miuix-ui IosLiquidGlassNavigationBar example under Apache-2.0.

Original file SHA-256 digests

d9feb6e69bcc294b21c9bd14f8287147817d405d79654de600ee15fb42171b51  DampedDragAnimation.kt
959e988d48d202898b286858829a6c69a97dd1d2ee378b022e7e48b177d33126  DragGestureInspector.kt
d436ab44536f7b548f61fa833354b939717971bddfa4dde1bef496f098da9305  FloatingBottomBar.kt
