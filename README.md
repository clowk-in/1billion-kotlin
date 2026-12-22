<p align="center">
  <a href="https://1billion.clowk.in">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/clowk-in/1billion-kotlin/main/.github/assets/logo-white.svg">
      <img src="https://raw.githubusercontent.com/clowk-in/1billion-kotlin/main/.github/assets/logo-color.svg" alt="1billion" height="64">
    </picture>
  </a>
</p>

<p align="center">
  <b>Push notifications on Android, with 1billion.</b><br>
  The official SDK for Kotlin.
</p>

<p align="center">
  <a href="https://1billion.clowk.in"><b>Website</b></a> ·
  <a href="https://app.1billion.clowk.in"><b>Console</b></a> ·
  <a href="CHANGELOG.md"><b>Changelog</b></a>
</p>

> Push is in closed beta: it works only for the accounts that we turned on.

It asks for the permission, gives you the token of the device, and tells your app about each push and each tap,
also the tap that opened the app.

- **It starts by itself.** No service, no channel and no code in your activity.
- **Only the libraries of Google:** it uses Firebase Messaging, the only way to send to an Android phone.
- **It never talks to 1billion.** The API key stays in your backend, and your backend registers the token.
- **A "no" of the person is an answer**, not an error.

Android 7 (API 24) or newer, with Google Play services. For a Tauri app, use
[1billion-tauri](https://github.com/clowk-in/1billion-tauri), which has this SDK in it.

## Install

The library is in the GitHub Pages of this repo, so an app needs no account and no token. Add it in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://clowk-in.github.io/1billion-kotlin") { content { includeGroup("in.clowk") } }
    }
}
```

In `build.gradle.kts` of your app:

```kotlin
plugins {
    id("com.google.gms.google-services") version "4.6.0"
}

dependencies {
    implementation("in.clowk:onebillion-push:0.1.0")
}
```

Then, in the [Firebase console](https://console.firebase.google.com), make a project, add your Android app, and put its
`google-services.json` beside this `build.gradle.kts`. The service account of the same project goes in the console of
1billion: your app, card **Push**, **Android**.

## Ask for the permission

`register()` asks by itself, so most apps need nothing more. To show a screen of your own first, look at the answer and
ask when you want:

```kotlin
import clowk.onebillion.push.OneBillionPush
import clowk.onebillion.push.Permission

when (OneBillionPush.permission()) {
    // Nobody asked yet. Say why a push is useful, then ask:
    Permission.PROMPT -> OneBillionPush.requestPermission() // GRANTED or DENIED

    // Only the settings of the phone change it for sure:
    Permission.DENIED -> startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    )

    Permission.GRANTED -> Unit
}
```

`requestPermission()` only asks. To get the token, call `register()`. Before Android 13 there is no question: the
permission is there from the start.

## Register the device

Call `register` after a tap of the person: Android asks two times at most.

```kotlin
lifecycleScope.launch {
    val device = OneBillionPush.register() ?: return@launch // the person said no

    backend.save(device) // token, platform and sandbox
}
```

Your backend knows who is signed in, and registers the device:

```bash
curl https://api.1billion.clowk.in/push/devices \
  -H "Authorization: Bearer $ONEBILLION_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"user_id": "user_42", "platform": "android", "token": "<device.token>"}'
```

A token can change. So call `register` at each start too, when `permission()` is `GRANTED`. It asks nothing then.

## Pushes and taps

```kotlin
OneBillionPush.onReceived = { push -> refreshBills() }
OneBillionPush.onTapped = { push -> openBill(push.data["bill_id"]) }
```

Set them when your screen is ready: a tap from before waits for `onTapped`. The first activity of your app must be a
`ComponentActivity` (an `AppCompatActivity` is one).

## Sign-out

Ask your backend to call `DELETE /push/devices` with the token, and call `OneBillionPush.unregister()`. Without it, the
next person in this phone can get a push of the one before.

## All the calls

All are in `OneBillionPush`. The listeners run on the main thread.

### `permission(): Permission`

What the person decided: `GRANTED`, `DENIED` or `PROMPT` (nobody asked yet). It asks nothing.

### `suspend requestPermission(): Permission`

Shows the question of Android, two times at most. After that, it gives the same answer and shows nothing. It needs an open
activity.

### `suspend register(): Device?`

Asks for the permission when it is not there, and gives the `Device`, or `null` when the person said no. It throws a
`PushException` when Google gives no token, for example with no network or without `google-services.json`.

### `suspend unregister()`

This device stops to receive. Call `register()` to start again. It throws a `PushException` with no network.

### `onDevice: ((Device) -> Unit)?`

Each token that Google gives, also the one of `register()`. Use it to send every token to your backend from one place. It
can give the same token two times.

### `onReceived: ((PushNotification) -> Unit)?`

A push that arrived with the app open.

### `onTapped: ((PushNotification) -> Unit)?`

A tap on a push, also the one that opened the app.

### `foreground: Boolean`

If Android shows a push that arrives with the app open. The default is `true`.

### The types

| Type | Fields |
|---|---|
| `Device` | `token`, `platform` (always `android`), `sandbox` (always `false`) |
| `PushNotification` | `title`, `body`, `data` (`Map<String, String>`) |
| `Permission` | `GRANTED`, `DENIED`, `PROMPT` |

## The look of a push

**The icon.** Android wants a white icon with a transparent background. Without one, it uses the icon of your app, which is
often a white square. In your `AndroidManifest.xml`, in `<application>`:

```xml
<meta-data
    android:name="com.google.firebase.messaging.default_notification_icon"
    android:resource="@drawable/ic_push" />
```

**The name of the channel**, which the person sees in the settings, is "Notifications". To change it, put your own text in
`strings.xml`:

```xml
<string name="onebillion_push_channel">Bills</string>
```

## Good to know

- **A tap comes from outside your app.** Another app can open yours with false data. Use `data` to choose a screen, never
  to do an action by itself.
- **Another library with a `FirebaseMessagingService`:** Android gives the pushes to only one. Keep one of the two.
- **No Google Play services** (some Huawei phones): `register()` throws.

## License

[MIT](LICENSE)
