[<img width="100%" height="auto" src="/screenshots/en/github-screenshot.png" alt="Buckwheat logo with screenshots" />](https://buckwheat.app/)

[![Latest release][release-badge]](https://github.com/danilkinkin/buckwheat/releases)
[![Crowdin localization][localization-badge]](https://translate.buckwheat.app)

> **Note:** This is a **fork** of [danilkinkin/buckwheat](https://github.com/danilkinkin/buckwheat) that can log your spends automatically from payment notifications. It installs beside the original app as `com.sasly2048.buckwheat`. All credit for the original app goes to its author; the store links below lead to the original, without auto-capture.

### Automatic spend capture (this fork)

When a payment app or bank SMS notification says money was spent, the amount is added to your budget and you get a notification with **Undo**. If the wording is unclear, it asks first.

- **Works out of the box with:** Kotak811, Kotak Mobile Banking, HDFC Bank, ICICI iMobile, Google Pay, PhonePe, Paytm, BHIM, CRED, super.money, and bank SMS in Google Messages or Samsung Messages. Any other installed app can be added in settings.
- **Ignores:** money received, failed and reversed payments, personal chats and marketing SMS.
- **Counts once:** the same payment reported by two apps within three minutes is added once.
- **Private:** the app has no internet permission, so nothing it reads can leave your phone.

**Install:** build it with `./gradlew assembleRelease` and install `app/build/outputs/apk/release/app-release.apk`.

**Turn it on:** open settings, enable *Auto-capture spends*, then grant *Notification access*. If Android says the setting is restricted, open the phone's Settings > Apps > Buckwheat, tap the three dots, choose *Allow restricted settings*, and try again.

[**Buckwheat**](https://buckwheat.app) is an app that helps you spend money wisely. 
Writing down each spending sobers the mind and gives you an idea of how much and how you can spend.

Are you going on a business trip or vacation? Buckwheat helps you save money during your trip.

[<img alt='Get it on Google Play' height="60" src='/screenshots/en/get-it-on-google-play.png' />](https://play.google.com/store/apps/details?id=com.danilkinkin.buckwheat)
[<img alt='Get it on GitHub' height="60" src='/screenshots/en/get-it-on-github.png' />](https://github.com/danilkinkin/buckwheat/releases)
[<img alt='Get it on IzzyOnDroid' height="60" src='/screenshots/en/get-it-on-izzy-on-droid.png' />](https://apt.izzysoft.de/fdroid/index/apk/com.danilkinkin.buckwheat)
[<img alt='Get it on F-Droid' height="60" src='/screenshots/en/get-it-on-fdroid.png' />](https://f-droid.org/packages/com.danilkinkin.buckwheat)

### Motivation

A couple of years ago, I used the [tzlvt](https://www.fuckgrechka.ru/tzlvt/) app. I liked his idea and it helped me learn how to manage money. After I decided to improve this idea and it inspired me to create buckwheat

### Translations

If your language is missing or incomplete, please help to translate via [crowdin service](https://translate.buckwheat.app)

### Donate

If you want to support my work, you can share my app with friends or check another options on [special page](https://buckwheat.app/contribute)

### Other information

**Press Kit**: [Google Drive](https://drive.google.com/drive/folders/1DsVynLPhYvKJNIlFAz87GnK53ja3Suap?usp=sharing)

**Policy**: [You can read there](./POLICY.md)

**License**: [GNU GPL v3](LICENSE)

Developed by [Danil Зakhvatkin](https://github.com/danilkinkin) and [contributors](https://github.com/danilkinkin/buckwheat/graphs/contributors)

[comment]: <> (Images)
[release-badge]: https://img.shields.io/github/v/tag/danilkinkin/buckwheat?color=orange&label=release
[localization-badge]: https://badges.crowdin.net/buckwheat/localized.svg
