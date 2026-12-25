# Phone2Pad project checklist

This checklist reflects the repository and device work completed so far. A visual UI pass does not count as proof of PC gameplay input.

Legend: `[x]` completed, `[~]` partially complete or awaiting validation, `[ ]` not started.

## Phase 0 — Repository audit

- [x] Inspect the existing Android project, Gradle setup, current branch, controller screens, and resources.
- [x] Keep development work on `codex/ps-controller-ui` and preserve existing Git history.
- [~] Continue the full-repository audit as the Windows and protocol phases begin.

## Phase 1 — Controller UI reconstruction

- [~] PlayStation layout is implemented as independent Compose controls and is being refined against the updated panel reference.
- [~] Xbox layout exists as a separate green controller design and received its own face-button and D-pad refinements.
- [x] Landscape controller screen uses runtime constraints and normalized positions.
- [x] Immersive controller view hides Android system bars.
- [x] PlayStation center utility controls are compact; the D-pad, face buttons, and analog sticks have larger proportions.
- [x] Face buttons have independent boundaries and spaced diamond placement.
- [x] Individual icon and face-button assets are used; neither controller is one flattened screen image.
- [x] Editable Figma source components and a PlayStation preview are available in [Phone2Pad Controller Components](https://www.figma.com/design/Q3pc2PBCzwlp2KhT8TLEG5/Phone2Pad-Controller-Components?node-id=4-4).
- [~] Final visual comparison against the supplied references is ongoing; the current implementation is not claimed to be pixel-identical.

## Phase 2 — Local controller interaction

- [x] Local press/release state and tactile animation are connected to Compose touch handlers.
- [x] Independent left/right stick values, circular clamping, dead-zone setting, and spring return are implemented.
- [x] Eight-way D-pad state is implemented.
- [x] L2/R2 values range from 0.0 to 1.0 and update from vertical touch position.
- [x] Haptic feedback and click sound settings are persisted locally.
- [~] Separate pointer handling is in place, but simultaneous multi-finger use still needs hands-on Pixel verification.
- [ ] Motion sensor controls and calibration.
- [ ] Touchpad gestures; the product owner asked to remove the touchpad from the updated PlayStation design.
- [ ] A stable externally consumable controller event stream. Current input state stays on the phone.

## Phase 3 — Customisation and profiles

- [~] Local settings currently cover haptics, click sounds, and stick dead zone.
- [ ] Drag/resize/opacity editor and control remapping.
- [ ] Saved profiles, persistence model, and JSON import/export.

## Phase 4 — Windows companion

- [ ] Windows dashboard, device management, controller diagnostics, and output configuration.

## Phase 5 — Phone-to-PC protocol and Wi-Fi

- [ ] Transport evaluation, discovery, pairing, authentication, heartbeat, reconnect, and failsafe.
- [ ] Protocol schema and documentation.

## Phase 6 — Input processing and mapping

- [ ] Windows packet receiver, validation, common state model, and configurable PS/Xbox mapping.
- [ ] Keyboard and mouse mapping output.

## Phase 7 — Virtual gamepad

- [ ] Evaluate maintained Windows virtual gamepad backends and their licensing/distribution requirements.
- [ ] Implement the backend abstraction and verify Windows controller recognition.

## Phase 8 — End-to-end gameplay

- [ ] Test controller, analog, trigger, and disconnect-release behavior in Windows tools and a compatible game.

## Phase 9 — Transport and performance

- [ ] Measure latency, packet loss, connection recovery, and battery usage before making performance claims.
- [ ] Evaluate additional transports only after the Wi-Fi path is stable.

## Phase 10 — Advanced features

- [ ] Motion control, multi-phone sessions, player slots, and advanced profiles.

## Phase 11 — Release preparation

- [~] UI milestone documentation and validation notes are present.
- [ ] Architecture, protocol, security, setup, compatibility, and full test documentation.
- [ ] Select a project licence with the owner; do not choose one silently.
- [ ] Release packaging and GitHub release.

## Current validation

- [x] `:app:assembleDebug` passed.
- [x] `:app:testDebugUnitTest` passed.
- [x] Debug app installed and visually inspected on Pixel 7a in landscape.
- [x] Latest stick-ring refinement is built, installed, and visually checked on the Pixel 7a.
- [~] Single-pointer interaction visuals checked for a face button, D-pad direction, analog movement/spring-back, and L2 press/release.
- [ ] Multi-touch, Windows connectivity, virtual controller recognition, and actual game input are not verified.

## Next milestone

Continue the reference-matching PlayStation visual pass, then verify simultaneous controls and release behavior on the Pixel 7a. Start Windows networking only after the Android interface milestone is accepted.
