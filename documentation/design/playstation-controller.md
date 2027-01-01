# PlayStation controller interface

## Current milestone

The Android PlayStation screen uses independent Jetpack Compose controls. The current product-owner reference is the 4K design in [controller references](controller-references.md); it omits the touchpad by request. The UI has been repositioned to match that updated reference while retaining separate hit targets and genuine input handling.

The middle utility row is compact. The D-pad, face-button cluster, and analog sticks keep larger proportions and independent touch boundaries. All positions are calculated from the live landscape bounds.

The analog stick bezel uses a subdued metallic rim and a brighter cyan lower arc to match the reference lighting.

## Responsive layout

The interface uses normalized positions within the available controller area:

- L2/R2: upper outer corners; L1/R1: directly below them.
- D-pad center: 17% of width, 50% of height.
- Left/right stick centers: 32%/69% of width, 69% of height.
- Face cluster center: 86.5% of width, 48.5% of height.
- Center utility control centers: 34%, 42.5%, 50%, 57.5%, and 66% of width, all at 44.5% of height.
- Face-button diameter: 12% of the shorter screen side, clamped to 36–64 dp.
- D-pad diameter: 36% of the shorter side (capped at 19% of width); analog-stick diameter: 33%.

The center utility controls can be smaller without scaling down the main play controls. Face-button spacing is greater than each button diameter, so their visual and touch regions do not overlap.

## Components and input

`ControllerComponents.kt` contains separate components for shoulders, triggers, the D-pad, face buttons, analog sticks, center controls, and settings. Artwork is limited to individual icon and face-button assets; there is no full-screen controller image.

`ControllerInput.kt` keeps normalized local state for buttons, both sticks, both triggers, haptics, click sounds, and the configurable stick dead zone. D-pad input covers eight directions. Each stick is tracked separately and returns to center after release. Trigger values range from 0.0 to 1.0 and are derived from the touch position over the trigger surface.

Input events stream to the Windows receiver when paired. Offline mode stays local. Physical gameplay validation is pending. The touchpad and its state were removed after the product owner requested that it be omitted.

## Figma

The editable design is in [Phone2Pad Controller Components](https://www.figma.com/design/Q3pc2PBCzwlp2KhT8TLEG5/Phone2Pad-Controller-Components?node-id=4-4). The `Components` page contains reusable vector control sources, individual icon image layers, color variables, and idle/pressed button variants. The `PlayStation Controller` page composes the visible screen from component instances.

## Validation status

- The updated controller positions, immersive system bars, and toolbar-free gameplay screen were installed and inspected on the Pixel 7a in landscape for both PS and Xbox.
- The PlayStation center gear and Xbox Guide long-press opened settings; layout editing is available from the settings panel.
- The newest cosmetic pass (filled D-pad arrows, hidden idle combo markers, brighter PS mark) has passed the Android build and unit tests but still needs its own reinstall and visual check.
- Full simultaneous multi-touch, Windows input, networking, and gameplay remain hardware validation items.
