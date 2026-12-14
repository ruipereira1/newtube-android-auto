# NewTube on Android TV

NewTube was made for phones, but the same app now also works on Android TV and Google TV
(TV boxes, sticks and TVs). Nothing changes on a phone, a tablet or the car screen: every
TV change below only switches on when the app runs on a TV.

## Install

Install the APK for your box's CPU, like on a phone. Most TV boxes are `armeabi-v7a`
(32-bit) even when the chip is 64-bit; check with `adb shell getprop ro.product.cpu.abilist`.

NewTube then shows up on the TV's home screen and in its app list, with its own banner.

## Using it with the remote

| Where | Key | What it does |
|---|---|---|
| Anywhere | Arrows | Move around. A white outline shows where you are. |
| Video grid | Left / Right at the edge of a row | Stay on that row (they no longer jump to the buttons at the top). |
| Home feed | Left on the first column | Jump to the tabs at the bottom (Home, Subscriptions, History...). Up from the tabs goes back to the videos. |
| Home feed | Back | Go back to the top and to the tabs at the bottom. Back again leaves the app. |
| Player, controls hidden | OK | Pause / play. |
| Player, controls hidden | Left / Right | Go 10 seconds back / forward. |
| Player, controls hidden | Up / Down | Show the controls. |
| Player, controls shown | Arrows and OK | Move between the buttons and press them. |
| Player | Play/Pause, Rewind, Fast-forward keys | Work at any time. |

## How it works (for developers)

- `TvMode` decides once whether the app runs on a TV (TV UI mode, or a leanback device
  without a touchscreen).
- `TvFocusRing` draws one white outline on the window's overlay, around the focused view.
  No layout had to change; views that fill the window (the video) get no outline.
- `TvGridEdges` stops left/right at a grid's edge.
- `MobileGrid` uses about 240dp per column on a TV (4 cards on a 1080p screen) instead of
  the phone's 460dp.
- `MobilePlaybackActivity.onTvRemoteKey` handles the remote in the player.
- The manifest adds a `LEANBACK_LAUNCHER` entry and the `tv_banner` banner, and no longer
  requires a touchscreen.
