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
| Opening the app | - | You start on the Home tab. |
| Tabs (Home, Subscriptions, History, Downloads, You) | - | On a TV they sit at the top, under the title, so Up always gets back to them however far down you went. |
| Tabs | Down | Into the tab's content (videos, the You list, the Sign in button). |
| Video grid | Left / Right at the edge of a row | Stay on that row (they no longer jump to the buttons at the top). |
| Home feed | Left on the first column | Jump to the tabs. |
| Home feed | Back | Go back to the top and to the tabs. Back again leaves the app. |
| Another tab | Back | Back to the previous tab, with the focus on that tab. |
| Player, controls hidden | OK | Pause / play. |
| Player, controls hidden | Left / Right | Go 10 seconds back / forward. |
| Player, controls hidden | Up / Down | Show the controls. |
| Player, controls shown | Arrows and OK | Move between the buttons and press them. |
| Player | Play/Pause, Rewind, Fast-forward keys | Work at any time. |

## Signing in

A TV box usually has no web browser, so on a TV the sign-in screen does not open anything (before, the
official YouTube app took the link and signed itself in instead of NewTube). It shows a QR code and a short
address with a code: scan the QR code with your phone, or open the address on your phone and type the code,
then allow access. NewTube signs in by itself a few seconds later.

## How it works (for developers)

- `TvMode` decides once whether the app runs on a TV (TV UI mode, or a leanback device
  without a touchscreen).
- `TvFocusRing` draws one white outline on the window's overlay, around the focused view.
  No layout had to change; views that fill the window (the video) get no outline.
- `TvGridEdges` stops left/right at a grid's edge.
- `MobileGrid` uses about 240dp per column on a TV (4 cards on a 1080p screen) instead of
  the phone's 460dp.
- `MobilePlaybackActivity.onTvRemoteKey` handles the remote in the player.
- `MobileBrowseActivity.moveTabsToTopOnTv` moves the tabs to the top by re-pointing the layout's
  constraints (the phone layout file is unchanged); the same class places the first focus on the
  current tab and gives it back to that tab when the focused view disappears or Back changes tab.
- The manifest adds a `LEANBACK_LAUNCHER` entry and the `tv_banner` banner, and no longer
  requires a touchscreen.
