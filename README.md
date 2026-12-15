# WA Hide AI

Android app that hides the Meta AI floating button in WhatsApp (and WhatsApp Business).

It is an Accessibility Service: it locates the small Meta AI button and draws a solid
patch over it in the WhatsApp background colour. The patch blocks taps on that spot.
Nothing is read outside WhatsApp, stored, or sent anywhere. No internet permission.

## Get the APK (GitHub)
1. Create a new GitHub repo and upload everything in this folder (keep the `.github` folder).
2. Open the **Actions** tab, run **Build APK** (it also runs on every push).
3. When it finishes, download the **WaHideAI-apk** artifact, unzip it, install `app-debug.apk`.

## Setup on the phone
1. Open **WA Hide AI**, tap **Open Accessibility settings**, enable the service.
2. Android 13+ may block it for sideloaded apps: Settings > Apps > WA Hide AI > ⋮ >
   **Allow restricted settings**, then enable the service again.
3. Open WhatsApp.

## If the button is still visible
WhatsApp changes its UI often and labels vary by language. The app matches buttons whose
accessibility description contains "meta ai". Find the real label (e.g. with
`adb shell uiautomator dump`, or Android Studio's Layout Inspector) and add it under
"Extra button descriptions" in the app. If the patch colour looks off, set a custom hex colour.

Note: this is a cosmetic cover, not a removal. It cannot change WhatsApp itself.
