# Approved controller visual references

These product-owner supplied 4K images are the current visual references for the Android controller screens. They are stored in the Phone2Pad repository so design work can continue from the same files on every branch.

## PlayStation

![Phone2Pad PlayStation 4K controller design](references/Phone2Pad_PlayStation_4K.png)

Key layout: L2 above L1 at the upper left; R2 above R1 at the upper right; D-pad on the left; a compact Share, keyboard, PS, settings, and Options row near the center; both analog sticks in the lower half; and the four face buttons on the right. The updated design has no touchpad.

## Xbox

![Phone2Pad Xbox 4K controller design](references/Phone2Pad_Xbox_4K.png)

Key layout: LT above LB at the upper left; RT above RB at the upper right; Xbox mark centered at the top; left stick in the upper-left area; D-pad in the lower center-left; right stick in the lower-right area; and the ABXY cluster on the right. The trigger controls remain separate pressure inputs, while LB/RB are independent digital buttons.

## Implementation rule

Use these images as visual references. Implement the UI as independently interactive Compose controls and layered drawing. Do not use either whole-screen image as the controller UI. Preserve their proportions, spacing, and visual direction while keeping touch areas functional and accessible. Record any intentional adaptation in the controller design notes and validate it on device.

## On-screen controls

The controller screens hide the app toolbar during play so it does not cover the references. Android Back exits the controller screen. The PlayStation center gear toggles settings; holding the Xbox Guide button toggles the same settings panel. Both screens retain the layout editor through **Edit layout** in settings.
