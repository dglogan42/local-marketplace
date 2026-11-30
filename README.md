# Stoop

Local classifieds without Facebook. Private sellers, a two-week listing life, and no canned “is this available?” button.

Android-first. English-only. One city in the demo (Auckland). The home screen is **today’s listings**, not a login wall.

This is an original product. It is not Facebook Marketplace, does not use that name or look, and does not talk to Meta.

License: [MIT](LICENSE).

## Features (MVP)

- Email sign-in / sign-up, or continue as a seeded neighbor
- Onboarding: name + neighborhood
- **Browse** — photo-first grid, search, category, neighborhood, max price
- Listing detail: condition, expiry, seller trades (not a public star rating)
- Save, hide, offer a price, mark sold
- Create a listing (expires in 14 days)
- Inbox tied to a listing; first message is typed
- Edit your profile

Not in v1: maps SDK, shipping, payments, push, shops, ads, Play Store.

## Layout

```
app/src/main    UI, domain, Room demo backend, Auckland seed
```

No Firebase flavor. Demo is Room on-device.

## Requirements

- JDK **17** or **21** for Gradle. JDK **26** does not work — Gradle 8.11.1’s Kotlin DSL cannot parse `26.0.2`.
- Android SDK with `platforms;android-35` and `build-tools;35.0.0`
- Android Studio (optional) or the command-line SDK

Set:

```bash
export JAVA_HOME="/path/to/jdk-17-or-21"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/platform-tools:$JAVA_HOME/bin:$PATH"
```

On this machine JDK 17 is `~/.local/jdk-17`, JDK 21 is `/home/oem/jdk/usr/lib/jvm/jdk-21.0.12-oracle-x64`, and the SDK is `~/Android/Sdk`. If the default `java` is 26, `org.gradle.java.home` in `gradle.properties` is already pointed at 21.

## Build

```bash
./gradlew :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

In Android Studio: File → Open this folder, run configuration **debug**.

## Demo accounts

No Google account. Prices are NZ$. Seeded Auckland neighbors (Aroha Bennett, Sione Taufa, Ananya Shah, Mei Lim, Leilani Ioane, Callum Reid, Sophie Fraser, Ravi Nair) plus eighteen listings (kayak, Avanti Giro, Minilogue, jandals, and the rest).

Suburbs in the filters: Mt Eden, Balmoral (Dominion Road), Ponsonby, Grey Lynn, Kingsland, Newmarket, Onehunga, Devonport, Henderson, Manukau, Papatoetoe, Ōtāhuhu.

- Continue as a listed neighbor, or create a profile
- Email sign-in: `aroha@stoop.demo` and any password

Tabs: **Browse** · **Saved** · **Inbox** · **You**

Aroha already has threads on the vinyl lot and the Avanti.

## License

[MIT](LICENSE) © 2026 Stoop contributors.
