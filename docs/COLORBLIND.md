# Color blind mode

Color blind mode (#39) puts a correction filter over everything NovaRedux draws: the home screen, the drawer, folders, menus and Settings. It moves the colors you can't tell apart toward colors you can, the way Android's own Color correction does (daltonization). Turn it on in **Settings › Modes › Color blind mode**, and pick the filter under it:

- **Red-green** (deuteranomaly), the most common, and the default.
- **Green-red** (protanomaly).
- **Blue-yellow** (tritanomaly).

## The whole phone

NovaRedux can only filter its own screens. For power users, **Settings › Modes › Advanced › Change colors system-wide (adb)** lets Color blind mode set Android's own Color correction to the same filter while the mode is on, so every app follows, and put it back as it was when the mode goes off. It needs a permission granted once over adb; see [The whole phone through colour correction](CALM.md#the-whole-phone-through-colour-correction).

## With other modes

Grey goes over the filter: with Calm mode's Grey screen or E-ink mode on, NovaRedux's screens are grey, and with the Advanced switch on, Android's color correction is set to Grayscale while Grey screen is in effect.

## How the filter is made

The color as the eye sees it is simulated in the LMS cone space (Viénot, Brettel and Mollon, 1999). What is lost, the color less its simulation, is shifted into the channels the eye can see and added back (Fidaner, Lin and Ozguven). White, black and greys stay as they are. The matrices are in `modes/colorblind/Daltonize.kt`.
