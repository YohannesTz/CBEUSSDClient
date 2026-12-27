# Developing CBE USSD

A big, simple, Amharic-first Android app for USSD banking. It dials `*889#`, reads the bank's screens and answers them, so nobody has to race the USSD timeout.

**Not made by, or connected to, the Commercial Bank of Ethiopia.**

## Setting it up

1. Install the APK and allow phone calls.
2. Turn on **CBE USSD** under Settings → Accessibility. If Android says "Restricted setting": open the app's info, tap ⋮, then **Allow restricted settings**.

Android has no other way to answer a USSD menu with several steps: `sendUssdRequest` handles only one question. The accessibility service only looks at the phone app's windows, and does nothing unless a session was started from this app.

## What keeps money safe

- The recipient's name and the amount are shown as the *bank* wrote them, and the PIN that pays is asked for only then.
- If the amount or the account differs from what was typed, the session stops.
- A PIN is never saved, logged, or sent twice by itself.
- Screens are recognised by their words, not their order. Unknown ones are shown to the user, not answered.
- If the bank goes silent after the PIN, the app says that the money *may* have been sent.

These rules are in the code (`SchemeFlow`, `Session`) and can't be turned off by the menu file.

## Adding or changing a service

[`services.json`](../app/src/main/assets/services.json) holds every service: name, code, actions, and steps.

```json
{ "id": "...", "name": {"en": "...", "am": "..."}, "code": "*123#", "login": "words on the PIN screen",
  "actions": [ { "kind": "balance | send | menu", "name": {...}, "steps": [ ... ] } ] }
```

A step names a screen with `has` (words on it) or `option` (a menu entry it shows), and gives one answer:

| Answer | Does |
|---|---|
| `press` | picks the menu entry with this name |
| `type` | types text; `{recipient}` and `{amount}` are filled in |
| `account` | picks the user's account, or asks if there are several |
| `balance`, `row` | reads the amount and the list with patterns |
| `pay` | reads `name`, `amount` and `account`, checks them, and asks for the PIN |

`say` is the line in the timeline. To publish a change without a new app: raise `version`, run `tools/publish-services.sh`, then commit and push `docs/services.json`. The app looks a few times a day and asks before using it. Settings → Bank menus → Sync does it at once.

## Releasing

Raise the version in `app/build.gradle`, write `docs/releases/<version>.json`, commit, push, and run `tools/release.sh`. Installed apps look for it every time they open. "Later" keeps that version quiet for a day.

Both published files are signed with `scheme-key.pem`, and the APK with `keystore.properties`. Neither is in this repository. Without the first, phones refuse new menus; without the second, they refuse new versions.

## Building

JDK 17: `./gradlew testDebugUnitTest assembleDebug`. `fakebank` is a small app that shows the same dialogs as the bank, for trying things without an account (PIN 1234):

```
adb shell am start -n com.github.yohannestz.cbeussd/.ui.MainActivity --ez fake true
```

## License

GPLv2, see [LICENSE](../LICENSE). A few files under `org.telegram` come from [Telegram for Android](https://github.com/DrKLO/Telegram).
