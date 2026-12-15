<p align="center">
  <img src="docs/images/banner.png" width="100%" alt="Folio · A quiet home for reading and writing">
</p>
<p align="center">
  <a href="https://github.com/intensivefootcream/folio-launcher/releases/latest"><img alt="Download APK" src="https://img.shields.io/badge/Download-APK-22221f?style=for-the-badge&amp;logo=android&amp;logoColor=white"></a>
  <a href="#compatibility"><img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-434640?style=for-the-badge"></a>
  <a href="https://github.com/intensivefootcream/folio-launcher/releases/tag/v1.2.1"><img alt="90.9 KB" src="https://img.shields.io/badge/v1.2.1-90.9_KB-434640?style=for-the-badge"></a>
  <a href="#permissions-and-privacy"><img alt="Direct API optional" src="https://img.shields.io/badge/Direct_API-optional-446052?style=for-the-badge"></a>
</p>

<p align="center"><b>Press Home to get back to the page, the book and the three things you wanted to do.</b></p>

## New in 1.2.1

**Install 1.2.1 for automatic book covers.** This patch fixes the Android handoff between the isolated renderer and Library in 1.2.

**Choose what you see when you sit down to read.** Keep the monochrome desk, or add a colour accent, a favourite illustration and book covers. A navigation column without the top logo makes room for Calendar, Email and Summary. On a narrow window, find these under **More (⋮)**.

- **Covers** show your handwritten or typed Folio pages, the first page of a PDF, or artwork embedded in a compatible EPUB. Hold a cover to replace it.
- **Calendar** puts appointments and dated tasks together. Tap an event or a saved email to make a task.
- **Summary** prepares a day or week for review. Edit the request, then share it to another app or send it to a provider you choose.

[Download Folio 1.2.1](https://github.com/intensivefootcream/folio-launcher/releases/download/v1.2.1/Folio.apk) · [Earlier 1.1 build without Internet or calendar permissions](https://github.com/intensivefootcream/folio-launcher/releases/tag/v1.1)

## Native apps

**Keep the Folio desk and use your tablet’s own pen and reading tools.** On supported BOOX firmware, tap Notes for the stock notebook list, New note for a quick note and Library for the built-in bookshelf. Folio launches the original screens. Your work stays in the app that created it.

**Updating from 1.0, 1.1 or 1.2?** Install [Folio.apk](https://github.com/intensivefootcream/folio-launcher/releases/download/v1.2.1/Folio.apk) over the existing installation. Keep your app data. Folio respects your earlier New note choice, so switch it to Automatic if you want BOOX Quick Note.

| Shortcut | Automatic on compatible BOOX firmware | Hold to use Folio |
|---|---|---|
| Notes | BOOX Notes | Your existing Folio notes |
| New note on Today | BOOX Quick Note | Choose handwriting or text |
| Library | BOOX Library | Your Folio file shortcuts |

In **Settings → Native apps**, check each row to see which target Folio detected. You can change each one separately. On any Android tablet, select **Choose an app…** for your own notes app, e-reader or file manager. Pick **Automatic** to restore detection. If Android rejects a shortcut, Folio falls back to its own screen. **Open file** still uses Android’s document picker.

These BOOX shortcuts are firmware-dependent. Android can confirm a screen is available but cannot tell whether the manufacturer displayed the intended tab. Test all three on your device. Automatic detection only considers enabled, exported system components. Folio never reads BOOX’s notebook or reading databases. You can keep pinning apps, local notes and document shortcuts. Recent shows only the notes and documents you opened in Folio.

## The problem

You sit down to read a chapter. The screen greets you with every app you installed. Your notes are in one place, the book in another, and a swipe through the app drawer leaves a faint trace on the screen.

A monochrome wallpaper can change the look. The same menus and scrolling remain. [BOOX documents the trade-off between static clarity and faster updates](https://help.boox.com/fa5fa/66f00/fd1e1) and offers [manual refresh for ghosting](https://help.boox.com/41d97/2c76c/d339a).

## The fix

Folio is a replacement Android Home screen. The first page is a small working desk with a date, a pen-and-ink landscape, six places for favourites and three open tasks. All apps stays within reach. No animated wallpaper, bouncing icons, live feed or ticking clock.

```mermaid
flowchart TD
  H["Press Home"] --> T["Today"]
  T --> D["My desk"]
  T --> Q["New note"]
  T --> R["Open file"]
  T --> K["Add task"]
  D --> F["Pinned note, file or app"]
  Q --> N["Quick Note, ink, text or writing app"]
  R --> B["Android picker and reader"]
  K --> L["Local checklist"]
  L --> C["Calendar"]
  M["Saved email"] --> L
  C --> S["Editable summary request"]
```

## What makes it different

| | Typical icon-grid setup | Folio |
|---|---|---|
| First screen | App icons and widgets | Notes, documents, apps and tasks |
| Find a book | Open a reading app and browse | Pin a document and open it directly in a compatible reader |
| Take a note | Find the writing app first | Choose a blank ink page, typed note or favourite app |
| Find an app | Swipe through screens | Search by name or turn pages |
| Visual cues | App colours and logos | Dark text with optional blue, green, terracotta or mulberry accents |

## Screenshots

Actual Android 10 emulator screens with sample content. Your desk starts empty.

| Today | Notes | Settings |
|:---:|:---:|:---:|
| [![Desk, tasks and recent work](docs/images/today.png)](docs/images/today.png) | [![Notes with bookmarks](docs/images/notes.png)](docs/images/notes.png) | [![Home selection and writing preferences](docs/images/options.png)](docs/images/options.png) |
| Baltic blue and Copenhagen | Folio page covers | Appearance and native apps |

[Illustration gallery](docs/images/illustrations.png) · [Review a summary request](docs/images/summary.png)

Earlier 1.0 layouts · [Landscape tablet](docs/images/wide.png) · [Narrow screen](docs/images/narrow.png)

## Install

1. Download [Folio.apk](https://github.com/intensivefootcream/folio-launcher/releases/latest/download/Folio.apk) from the [latest release](https://github.com/intensivefootcream/folio-launcher/releases/latest).
2. Open it. If prompted, allow installs from this browser or file manager. You can turn that permission off again after installation.
3. Launch **Folio** from your existing app list. Try writing, opening a file and launching your favourite app.
4. To make the change permanent, go to **Folio → Settings → Set as Home** and choose Folio. On narrow screens tap **More → Settings**.
5. To return to the previous launcher, choose **Settings → Change Home app**. You can also use Android's default app settings. Keep the original launcher installed.

Android defines a [Home role](https://developer.android.com/reference/android/app/role/RoleManager#ROLE_HOME). Device software can restrict the choice. Folio works as a standalone dashboard when the device allows installation but locks Home.

## Permissions and privacy

Folio declares **zero Android permissions**. Direct API optional, analytics, ads, accounts, background service or vendor SDK.

| Access | Purpose | Required? |
|---|---|---|
| INTERNET | Send a reviewed summary request directly to your HTTPS provider | Granted by Android at install time. Use of the feature is optional |
| READ_CALENDAR | Show events from the [Android calendar provider](https://developer.android.com/identity/providers/calendar-provider) | Optional. Requested when you tap Connect calendars |
| Selected images and shared text | Store a resized picture or a reviewed email excerpt | Only when you choose to import |
| Home role | Respond to the Home button or gesture | Optional |
| Launchable apps, Home activities and three BOOX packages | List apps and find built-in shortcuts | Built-in Android queries, no runtime grant |
| Selected document | Keep a read shortcut and pass it to the reader when opened | Only when you choose a file |
| Export destination | Write a copy of one note as PNG or TXT | Only when you export |

Notes, tasks, saved email excerpts, custom images, preferences and document references are stored in the app's private storage. Android backups are disabled. Files remain with their original provider. The [system picker](https://developer.android.com/training/data-storage/shared/documents-files) may show cloud services. Those services, the keyboard, and any reader or writing app you choose have their own data policies.

**What leaves your device?** A calendar editor receives the proposed title and time when you ask to create an event. The email client handles drafts. An AI request is sent only after you share it or confirm a direct submission. Copy places the request on the system clipboard. Review the destination, the content, the provider’s terms and any costs. Check generated summaries for mistakes. Folio never sends whole notebooks, attachments, email excerpts or address books automatically.

**Export important notes before clearing data or uninstalling.** Folio has no cloud recovery. Tasks and pins have no export. Files you pinned are separate and remain where you saved them.

## Customise your desk

Open **Settings → Appearance**. Select Monochrome, Baltic blue, Pine green, Terracotta or Mulberry. Classic mixes serif headings and sans-serif text. Sans serif, Book serif, Condensed and Monospace apply to Folio’s own text. Android supplies the fonts and system dialogs. Colour screens vary by firmware and refresh mode.

Tap the picture on Today or **Settings → Illustration**. Choose Mountain lake, Sailing boats, Pine forest, Copenhagen, Night sky, Dunes, no illustration or a picture of your own.

| Image | Recommended dimensions | How to change |
|---|---|---|
| Today illustration | 1040 × 432 px, landscape, 65∶27 | Tap the image → Choose my image |
| Book or note cover | 600 × 800 px, portrait, 3∶4 | Hold the cover or tap the row menu → Choose cover image… |

Use PNG, JPEG or WebP up to 32 megapixels. Use crisp lines and a white or transparent background for the header. Folio fits images without cropping, stores a resized local copy, and shows them in greyscale in Monochrome. Remove the saved illustration from the gallery or choose **Restore automatic cover** from the item menu.

### Notes and books

Hold **Notes** or **Library** to enter Folio when a native shortcut is active. Toggle **List** and **Covers** beside the search field. Today keeps its text list so note contents stay off Home. Long-press an image or tap its menu to pin, rename or change the cover.

Automatic previews use Folio’s own ink or text, a readable PDF first page, or an EPUB 2 or 3 package with embedded cover art. The Android renderer runs in an isolated process. Folio reads selected documents when displaying covers. A cloud file provider may retrieve them over the network. The title appears instead for unsupported, protected, unavailable or oversized files. EPUB scans are limited to 4,096 entries and 64 MiB of decompressed data per pass, with an 8 MiB cover limit. BOOX’s private bookshelf and notebook previews stay inside its own apps.

### Calendar and email

1. Set preferred **Calendar** and **Email** apps under **Settings → Native apps** or use Android defaults.
2. Open **Calendar**. Tap the date, arrows or **Day / Week** to browse. Add tasks without granting calendar access. Use **Connect calendars** for read-only access. Pick one visible calendar or all visible calendars, and filter events and tasks separately. Calendar reads up to 300 matching instances. Disconnect stops reads. Revoke the permission in Android app settings if desired.
3. Tap an appointment to open it or create a linked task. Use a task’s menu to set or clear its date, or **Create calendar event** to open an editable draft. Confirm the event in the calendar app. Changes to a saved event and to a Folio task are independent.
4. In **Email**, open the chosen app or compose there. Share plain text from a mail app to **Save to Folio** or choose **Save an email** and paste. Check the subject and optional excerpt before saving. Search saved messages or filter by follow-up status. Tap a saved message to add or complete a task. Deleting the local copy leaves the original and the task intact. Folio does not read or sync the inbox.

### Day and week summaries

1. Open **Summary**. Choose Today, This week, Last week or Next week. Weeks begin on Monday. Tasks are included by creation date, due date or recorded completion date. Optionally add event times and titles from the selected calendar source or the subjects of emails saved during the period.
2. Tap **Prepare summary request**. Read and edit the text. Remove anything sensitive. **Share to app** opens Android’s share sheet. **Copy** works for apps that only accept pasted prompts.
3. For an answer inside Folio, choose **Connect provider**. Pick [OpenAI](https://platform.openai.com/docs/api-reference/chat/create), [Gemini](https://ai.google.dev/gemini-api/docs/openai), [Claude](https://platform.claude.com/docs/en/api/messages/create) or a custom OpenAI-compatible HTTPS chat completions URL. Enter the exact model ID provided by your account. Custom endpoints must accept a POST without URL credentials, query strings or redirects.
4. Enter a key to store it encrypted using [Android Keystore](https://developer.android.com/privacy-and-security/keystore), or leave blank and enter it for each request. When you tap **Send to provider**, check the host and model before confirming. **Disconnect** removes the saved provider and key. Direct API use may be billed separately by the provider. There is no shared developer key or Folio server.

## Using Folio

- **My desk** holds six pins. Use the item menu in Covers or the bookmark in a list. To remove a pin, use the same menu or tap the bookmark again. Opening a note or file moves it up the list.
- **New note** follows your choice in **Settings → Native apps**. On Android 14+, Folio first asks a manually selected app to [create a stylus note](https://developer.android.com/develop/ui/views/touch-and-input/stylus-input/create-a-note-taking-app). Otherwise it opens the app. Hold New note for the local handwritten or typed options.
- **Handwriting** uses a fixed portrait page that fits the window. Tap **Pen** to switch to the eraser. Undo and redo work within the current session. Tap **Touch** to ignore fingers when the device reports stylus input. Tap **Pen only** to restore touch.
- **Save and export** by leaving the note with the back arrow or tapping the export arrow for a separate PNG or TXT copy. The editor also saves after a short pause.
- **Open file** adds a shortcut to Folio Library and hands the document to a reader. The reader controls page position, annotation and file support. The menu beside a shortcut lets you forget it without deleting the original.
- **Tasks** shows all tasks, with completed items last. Today shows up to three open tasks with the earliest dates first. Tap a task to toggle it or use its menu to edit or delete it.
- **Recent** on Today shows up to four unpinned notes and documents opened through Folio. **See all** also includes pinned work. Folio does not inspect activity in other apps.

## Troubleshooting

<details>
<summary>Why is my calendar empty or my mail missing?</summary>

Choose **Events & tasks** and **All visible calendars**. Check Calendar permissions and sync. Some native apps keep data outside the Android provider. Choose the app explicitly in Native apps if the default fails. Email shows only the copies you save. Use a text selection or paste if the mail client has no share command.
</details>

<details>
<summary>My provider returns an error.</summary>

Check the model ID, API credentials, network and quota. A chat subscription may have separate API billing. A custom provider must accept the Chat Completions format and return a non-streaming message. Use Share to app or Copy if it does not.
</details>

<details>
<summary>Where are the built-in BOOX notebooks and library?</summary>

Start with **Settings → Native apps**. Select Automatic for Notes and Library. If your firmware offers no direct route, try **Settings → Open another Home** and choose the factory launcher. This sends a standard Android Home intent to that launcher. Some firmware restricts it. Switching the default Home back remains an option. Folio cannot read a private notebook database or import proprietary ink strokes.
</details>

<details>
<summary>My pen feels slower than in the factory notes app.</summary>

Folio uses Android touch and stylus events. A manufacturer's own notes app may use a faster pen path. Choose **Settings → Native apps → New note → Choose an app…** if it appears there. The external app manages its own notes.
</details>

<details>
<summary>There are faint marks after I switch apps.</summary>

On supported BOOX firmware, start with HD mode for the static desk. Try Speed for more frequent changes, or use Full Refresh in Control Center. Other tablets have their own display controls. Folio does not force display waveforms.
</details>

<details>
<summary>A file shortcut stopped working.</summary>

The original may have moved, the provider may be offline, or access may have expired. Select the file again using Open file. Install a compatible reader if Android cannot find one.
</details>

<details>
<summary>Android refuses an update.</summary>

Use a release signed with the same certificate. A debug build has a different key. Export notes before removing an incompatible installation.
</details>

## Build from source

Use JDK 17, Gradle 8.14.3, Android Gradle Plugin 8.7.3, Android SDK 35 and Build Tools 35.0.0. Point ANDROID_HOME at the official SDK.

```sh
sdkmanager "platforms;android-35" "build-tools;35.0.0"
gradle :app:assembleDebug :app:lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Release builds take an absolute keystore path in `FOLIO_STORE` and the PKCS12 password in `FOLIO_PASSWORD`, with alias `folio`. Run `gradle :app:assembleRelease`. Without these credentials the release output is unsigned. Keep signing material outside the checkout. See [Android app signing](https://developer.android.com/studio/publish/app-signing).

The Android workflow builds and lints on pushes and pull requests. The release workflow checks a separately staged signed APK against the hash in `release.json`, the release certificate, package name, version and permissions before publishing. The private key stays off GitHub.

| Source | Responsibility |
|---|---|
| `app/src/main/AndroidManifest.xml` | Home and launcher intents, package visibility |
| `Home.java` | Today, pins, app search, file picker and Home settings |
| `NativeApps.java` | BOOX system activities, user-selected apps and Android stylus intents |
| `Paper.java`, `Landscape.java` | Shared controls, window insets and landscape drawing |
| `Appearance.java`, `Covers.java`, `BookRenderer.java` | Image import, cover grid and isolated book previews |
| `Planner.java`, `Agenda.java`, `ShareMail.java` | Dated tasks, filtered events, mail handoff and review |
| `Summary.java`, `Provider.java` | Editable requests, share sheet, encrypted credentials and direct HTTPS |
| `Item.java` | Local metadata and sorting |
| `Editor.java`, `InkPage.java` | Note storage, strokes, undo, redo and export |
| `app/src/main/res/` | Vector icons, theme and backup rules |

For the framework instrumentation checks, use a test emulator with the debug build installed.

```sh
gradle :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w io.github.intensivefootcream.folio.test/io.github.intensivefootcream.folio.ShortcutChecks
```

The checks simulate vendor activities. They validate the Android requests and reject disabled, restricted, non-exported or non-system targets without opening real notebooks. Synthetic tests also cover old data, date boundaries, summary field selection, API message formats and PDF and EPUB 2 and 3 thumbnails, including the return path from an isolated Android service.

## Compatibility

Android 10 or later, API 29 minimum, targeting API 35. Designed for the BOOX Note Air 6C and other Android e-ink devices. Native BOOX shortcuts are optional.

Tested on the Android 10 x86_64 emulator at 800 × 1120, 1120 × 800 and 412 × 850. Checks included installing over an earlier build, selecting Home, opening Calendar from a pin, returning Home, toggling tasks, reopening saved text, synthetic ink strokes, undo and redo. **No physical tablet tests yet.** Version 1.2 was installed over 1.1 on the portrait emulator, then updated to 1.2.1. A local Android calendar event appeared alongside the dated tasks. Tests included switching cover and list views, saving a shared email as a task, viewing the same task in a week, preparing a summary and checking encrypted test credentials against a changed endpoint. The direct API formats were tested with fixtures. No live provider account or synced mailbox was used. Pen latency, palm rejection, refresh behaviour, vendor shortcuts, file providers and exports need device testing.

The BOOX integration uses community-reported Android actions. See [Ink Home](https://github.com/YadaCoder/ink-home), [SuperBoox’s Notes compatibility notes](https://github.com/rn-os/superboox/blob/86527bd762449e6a1a225c55ddacfb0cf8b88c76/app/src/main/java/com/superboox/quickaccess/BooxNotes.kt) and [this launcher report](https://www.reddit.com/r/Onyx_Boox/comments/1x9pbwg/my_palma_2_pro_as_a_penfirst_productivity_device/). Folio is independent of BOOX.

## Licence

<img src="docs/images/folio-128.png" width="36" alt="Folio logo">

[MIT](LICENSE) © intensivefootcream
