# PlayStation controller interface

## Current milestone

The Android PlayStation screen uses independent Jetpack Compose controls. The current product-owner reference is the 4K design in [controller references](controller-references.md); it omits the touchpad by request.

The middle utility row is compact. The D-pad, face-button cluster, and analog sticks keep larger proportions and independent touch boundaries. All positions are calculated from the live landscape bounds.

The analog stick bezel uses a subdued metallic rim and a brighter cyan lower arc to match the reference lighting.

## Responsive layout

The interface uses normalized positions within the available controller area:

- L1/R1: upper corners; L2/R2: lower corners.
- D-pad center: 13.5% of width, 41.5% of height.
- Left/right stick centers: 31.5%/68.5% of width, 68% of height.
- Face cluster center: 86% of width, 44% of height.
- Center utility control centers: 37.5%, 43.5%, 50%, 56.5%, and 62.5% of width.
- Face-button diameter: 12% of the shorter screen side, clamped to 36–64 dp.
- D-pad diameter: 36% of the shorter side (capped at 19% of width); analog-stick diameter: 33%.

The center utility controls can be smaller without scaling down the main play controls. Face-button spacing is greater than each button diameter, so their visual and touch regions do not overlap.

## Components and input

`ControllerComponents.kt` contains separate components for shoulders, triggers, the D-pad, face buttons, analog sticks, center controls, and settings. Artwork is limited to individual icon and face-button assets; there is no full-screen controller image.

`ControllerInput.kt` keeps normalized local state for buttons, both sticks, both triggers, haptics, click sounds, and the configurable stick dead zone. D-pad input covers eight directions. Each stick is tracked separately and returns to center after release. Trigger values range from 0.0 to 1.0 and are derived from the touch position over the trigger surface.

Input events stream to the Windows receiver when paired. Offline mode stays local. Physical gameplay validation is pending. The touchpad and its state were removed after the product owner requested that it be omitted.

## Figma

The editable design is in [Phone2Pad Controller Components](https://www.figma.com/design/Q3pc2PBCzwlp2KhT8TLEG5/Phone2Pad-Controller-Components?node-id=4-4). The `Components` page contains reusable vector control sources, individual icon image layers, color variables, and idle/pressed button variants. The `PlayStation Controller` page composes the visible screen from component instances.

## Remaining validation

- Visual layout was installed and inspected on the connected Pixel 7a in landscape; system bars were hidden.
- Build and existing local unit tests pass.
- Simultaneous multi-finger behavior still needs hands-on device verification.
- Windows input, networking, and actual gameplay are outside this milestone.
