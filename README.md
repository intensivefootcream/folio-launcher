<p align="center">
  <img src="docs/images/banner.png" width="100%" alt="Folio · A quiet home for reading and writing">
</p>
<p align="center">
  <a href="https://github.com/intensivefootcream/folio-launcher/releases/latest"><img alt="Download APK" src="https://img.shields.io/badge/Download-APK-22221f?style=for-the-badge&amp;logo=android&amp;logoColor=white"></a>
  <a href="#compatibility"><img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-434640?style=for-the-badge"></a>
  <a href="https://github.com/intensivefootcream/folio-launcher/releases/tag/v1.4"><img alt="214 KB" src="https://img.shields.io/badge/v1.4-214_KB-434640?style=for-the-badge"></a>
  <a href="#permissions-and-privacy"><img alt="Direct API optional" src="https://img.shields.io/badge/Direct_API-optional-446052?style=for-the-badge"></a>
</p>

<p align="center"><b>Press Home to pick up your book, open today’s journal or focus on one task.</b></p>

## Folio 1.4

**[Download Folio.apk](https://github.com/intensivefootcream/folio-launcher/releases/download/v1.4/Folio.apk)** · Android 10 and up · 213,568 bytes · [Release notes](https://github.com/intensivefootcream/folio-launcher/releases/tag/v1.4)

Install over your existing Folio release to keep your notes, pins and settings. The daily intention, quiet timer and guided journal take inspiration from [Margin](https://github.com/intensivefootcream/margin). They fit into the Home screen and notebook you already use.

- **Set today’s intention** and start a [focus session](#focus-and-journal) for a task, book or note. Press Home to see time remaining.
- **Continue reading** returns to the last saved PDF page. **Notes → Journal** reopens one handwriting page for the day.
- **Settings → Theme** offers Light, AMOLED and System. Light is the default for e-ink.

- **Today** greets you by name. A small reading cat called Pip sits beside a short message. Tap your greeting to pick a nickname.
- **Widgets** show information from compatible Android apps. Add a calendar, an inbox or a notebook using **Settings → Add a widget**. Choose what you want to see in **Home previews**.
- **My progress** appears when there is measured activity. Folio tracks PDF pages viewed, words added and ink pages edited automatically. Open **Settings → Automatic progress** to include time spent in other apps. [How it works](#progress-and-reading)
- **Calendar → Filters** lets you tick several calendars together and choose whether to see events, tasks and completed tasks.
- **Typeface** includes Literata and Atkinson Hyperlegible. Try the paired setting for serif headings and easy-to-read labels.
- **AI messages** live in Settings. Connect your own API to personalise the line on Today or turn a task into small, selectable steps. The launcher works without an API account.

## The problem

You sit down to read a chapter. The screen greets you with every app you installed. Your notes are in one place, the book in another, and a swipe through the app drawer leaves a faint trace on the screen.

A monochrome wallpaper can change the look. The same menus and scrolling remain. [BOOX documents the trade-off between static clarity and faster updates](https://help.boox.com/fa5fa/66f00/fd1e1) and offers [manual refresh for ghosting](https://help.boox.com/41d97/2c76c/d339a).

## The fix

Folio replaces the Android Home screen where your firmware allows it. Today shows up to three upcoming events for the day and three open tasks. Future tasks stay in Tasks and Calendar. A short list of pinned notes, books and apps gives you a place to resume. You can check an event, add a follow-up or turn a PDF page without leaving Folio.

```mermaid
flowchart TD
  H["Press Home"] --> T["Today"]
  T --> F["Focus on one thing"]
  T --> W["Your Android widgets"]
  T --> A["Agenda and saved email"]
  T --> R["Notes and Library"]
  A --> K["Follow-up tasks"]
  R --> P["Read a PDF or write a page"]
  P --> G["Daily and weekly progress"]
  R --> B["Hold for native apps"]
```

## What makes it different

| | Typical icon-grid setup | Folio |
|---|---|---|
| First screen | App icons and widgets | Agenda, goals, widgets, saved work and tasks |
| Find a book | Open a reading app and browse | Pin a file and preview it on the desk |
| Take a note | Find the writing app first | Reopen today’s journal or choose a note or native app |
| Find an app | Swipe through screens | Search by name or turn pages |
| Visual cues | App colours and logos | Light or black paper with optional colour accents |

## Screenshots

Android 10 emulator with fictional sample data. Tap any screen to enlarge it.

| Today · Light | Today · AMOLED | Focus |
|:---:|:---:|:---:|
| [![Home with automatic progress](docs/images/today.png)](docs/images/today.png) | [![Home on pure black](docs/images/dark.png)](docs/images/dark.png) | [![Quiet 25 minute session](docs/images/focus.png)](docs/images/focus.png) |
| One intention and three tasks | Same desk on a black background | The timer replaces the feed |
| **Daily reflection** | **Calendar widget** | **Settings** |
| [![Journal prompts and writing lines](docs/images/journal.png)](docs/images/journal.png) | [![Android Calendar widget on Today](docs/images/widgets.png)](docs/images/widgets.png) | [![Settings for Today and Appearance](docs/images/options.png)](docs/images/options.png) |
| Change the template over existing ink | The provider draws this part of Home | Choose which previews to show |

[Typeface](docs/images/fonts.png) · [Earlier cover gallery](docs/images/notes.png) · [Illustrations](docs/images/illustrations.png) · [Landscape](docs/images/wide.png) · [Narrow screen](docs/images/narrow.png)

## Install

1. Download [Folio.apk](https://github.com/intensivefootcream/folio-launcher/releases/latest/download/Folio.apk) from the [latest release](https://github.com/intensivefootcream/folio-launcher/releases/latest).
2. Open it. If prompted, allow installs from this browser or file manager. You can turn that permission off again after installation.
3. Launch **Folio** from your existing app list. Try writing, opening a file and launching your favourite app.
4. To make the change permanent, go to **Folio → Settings → Set as Home** and choose Folio. On narrow screens tap **More → Settings**.
5. To return to the previous launcher, choose **Settings → Change Home app**. You can also use Android's default app settings. Keep the original launcher installed.

Android defines a [Home role](https://developer.android.com/reference/android/app/role/RoleManager#ROLE_HOME). Device software can restrict the choice. Folio works as a standalone dashboard when the device allows installation but locks Home.

## Permissions and privacy

Folio declares four permissions. It has no ads, analytics, shared API key or Folio account.

| Access | Purpose | When |
|---|---|---|
| INTERNET | Contact the AI provider you choose over HTTPS | Android grants Internet at installation. AI is off by default |
| READ_CALENDAR | Show events from the [Android calendar provider](https://developer.android.com/identity/providers/calendar-provider) | Optional. Requested by Connect calendars |
| PACKAGE_USAGE_STATS | Calculate foreground time in your chosen apps from [Android usage events](https://developer.android.com/reference/android/app/usage/UsageStatsManager) | Optional special access. Choose apps first and allow Folio in Android’s Usage access settings |
| BIND_APPWIDGET | Display [Android Home widgets](https://developer.android.com/develop/ui/views/appwidgets/host) | Optional. Android handles authorisation for widget binding |
| Home role | Respond to the Home button or gesture | Optional |
| Launchable apps, Home activities and BOOX components | List apps and find built-in shortcuts | Android package queries |
| Selected images, files and shared text | Store resized images or reviewed text, preview files and pass read access to a reader | On selection or import |
| Export destination | Write a copy of one note as PNG or TXT | On export |

Notes, tasks, progress, saved email excerpts, custom images, preferences and document references are stored in the app's private storage. Android backups are disabled. Files remain with their original provider. The [system picker](https://developer.android.com/training/data-storage/shared/documents-files) may show cloud services. Those services, the keyboard, and any reader or writing app you choose have their own data policies.

**What leaves your device?** A calendar editor receives the proposed title and time when you ask to create an event. Your mail client handles drafts. Widgets may show private information on Home and use their provider’s network connection. Folio excludes widget contents, external app usage, selected package names and NeoReader positions from AI requests. AI requests go directly to the configured provider and may incur charges. See [AI messages](#ai-messages) for the exact choices.

**Export important notes before clearing data or uninstalling.** Folio has no cloud recovery. Tasks and pins have no export. Files you pinned are separate and remain where you saved them.

## Customise your desk

Tap the greeting to add your name. Under **Settings → Home previews**, choose whether to show calendar events, saved email subjects, Pip, the intention row and Continue reading. Saved subjects are hidden by default.

**Settings → Theme** remembers your choice. Light uses white paper. AMOLED uses a pure black background. System follows Android’s light or dark setting. Widgets, photographs and system pickers can retain their own colours. In a PDF, tap **Original** to restore the page’s colours in dark mode. Tap **Night** to invert them again.

Under **Settings → Appearance**, pick Monochrome, Baltic blue, Pine green, Terracotta or Mulberry. **Typeface** previews Literata, Atkinson Hyperlegible, their pairing and five system styles. Folio bundles both fonts for offline use. The Literata file is a Latin subset with optical size 14 and weight 450. Android supplies fallback characters and controls system dialogs. Colour and contrast vary with display and refresh mode.

Tap the picture on Today or **Settings → Illustration**. Choose Mountain lake, Sailing boats, Pine forest, Copenhagen, Night sky, Dunes, no illustration or a picture of your own.

| Image | Recommended dimensions | How to change |
|---|---|---|
| Today illustration | 1040 × 432 px, landscape, 65∶27 | Tap the image → Choose my image |
| Book or note cover | 600 × 800 px, portrait, 3∶4 | Hold the cover or tap the row menu → Choose cover image… |

Use PNG, JPEG or WebP up to 32 megapixels. Use crisp lines and a white or transparent background for the header. Folio fits images without cropping, stores a resized local copy, and shows them in greyscale in Monochrome. Remove the saved illustration from the gallery or choose **Restore automatic cover** from the item menu.

### Widgets and native apps

In **Settings → Add a widget**, choose an installed app’s Home widget. Approve the Android prompt and complete any provider setup. Use the widget’s **⋯** menu to resize it, move it up or down, or remove it. Hide the built-in agenda under **Home previews** if your calendar widget already covers it.

| Control | Tap | Hold |
|---|---|---|
| Notes | Folio notebooks | Your notes app or supported BOOX notebooks |
| Library | Folio files | Your reader or supported BOOX bookshelf |
| New note on Today | Preferred writing action, including BOOX Quick Note on compatible firmware | Folio handwriting or text |

**Settings → Native apps** lets you change each target. **Automatic** checks enabled, exported system components for BOOX actions. On other tablets choose an installed app. A shortcut may open a different tab on some firmware. Only app developers can supply their widgets and decide which taps open the app. A shortcut alone gives Folio no access to a proprietary library, notebook or activity history.

### Focus and journal

1. Tap **Set today’s intention** and enter one short sentence. Tap it again to change or clear it. A new local day starts with an empty intention.
2. Tap **Focus** or choose **Start focus** in a task, note or file menu. Choose 5, 15, 25, 45 or 60 minutes. A selected note or book opens immediately. Return to Today to pause, resume or end the session.
3. The clock updates once per minute on screen. It survives leaving Folio and resets on reboot. Finishing is silent, with no background alarm, notification blocking or automatic task completion.
4. Open **Notes → Journal** or hold **New note** and choose **Today’s journal**. Choose Ruled, Dot grid, Blank, Daily reflection or Gratitude. Later visits reopen the same page that day. Earlier pages remain in Notes.
5. The **Page template** button changes the guides while preserving ink. PNG exports use white paper in every theme.

### Notes and books

Tap **Notes** or **Library** and switch between **List** and **Covers**. Hold a cover to pin, rename or change its artwork. The **Open app** control appears when you have a native target.

**Continue reading** shows the most recently used eligible file. A PDF opens at its saved page in Folio. An EPUB opens its preview, with reading position managed by your external reader.

Automatic previews use Folio’s own ink or text, a readable PDF first page, or an EPUB 2 or 3 package with embedded cover art. The Android renderer runs in an isolated process. Folio reads selected documents when displaying covers. A cloud file provider may retrieve them over the network. The title appears instead for unsupported, protected, unavailable or oversized files. EPUB scans are limited to 4,096 entries and 64 MiB of decompressed data per pass, with an 8 MiB cover limit. BOOX’s private bookshelf and notebook previews stay inside its own apps.

### Progress and reading

My progress appears on Today once Folio has something to show. There is no manual log. Totals from 1.3 could include manual entries, so automatic measurements start separately in 1.4. Your previous goals are preserved.

| Measurement | What counts |
|---|---|
| PDF pages | A fully rendered page in Folio must remain in focus for 10 continuous seconds. Each page of a document counts once per day. Skipping and jumping add no intervening pages. A page view cannot prove someone read the text. |
| Words added | Growth in a saved Folio text note above its previous highest word count that day. Reopening or retyping deleted words up to that count adds nothing. Pasted words can count and word boundaries are approximate in languages without spaces. |
| Ink pages | Each non-empty Folio handwriting page edited and saved counts once per day. |
| Reader apps and writing apps | Approximate foreground time in the apps you chose, including idle time while open. A book’s page count cannot be inferred from time. |
| NeoReader position | The latest readable saved page and total on compatible firmware. This is a bookmark. It stays separate from daily and weekly measurements. |

**Connect your apps**

1. Open **Settings → Automatic progress → Reading apps**. Tick your readers and choose **Save**. Choose **Writing apps** for notes. If detected, BOOX NeoReader and BOOX Notes appear near the top. The shared BOOX launcher is excluded because its time could represent many different activities.
2. Allow **Folio** in Android’s **Usage access** panel if you want app time. Android grants visibility into usage across this profile. Folio uses it on demand to calculate your selected apps’ totals. It keeps your choices and a single week of daily time totals locally, with no background monitoring. It does not keep an activity timeline. Revoke in the same Android settings panel.
3. Return to Today after using a selected app. Tap the period near **My progress** to switch between today and the current week, starting Monday. Under **Daily goals** adjust goals for pages, words, ink pages and app minutes. Weekly goals are seven times the daily values. **Show on Today** hides the panel.

Android keeps detailed usage events for only a few days. Folio reads available events for the week, with up to a day of lookback to handle midnight. It keeps the highest daily values observed to avoid adding the same history twice. App changes reset the time cache. Screen-off and lock events stop counting. In split screen, only the most recently resumed activity counts. Missing events, an incomplete week or a device restart can affect the totals.

**Optional BOOX position** appears as **NeoReader position** if Android exposes a compatible system content provider. With your opt-in, Folio requests only progress, access time and status when displaying Today. It does not request titles or paths, write to the provider, store the position or send it to AI. The [community-reported metadata format](https://github.com/selrahcO/booxsync/blob/master/device.py) is firmware-dependent. If access fails or there is no valid record, no position appears. The built-in [BOOX Reading Dashboard](https://help.boox.com/fa5fa/f5293/c043c) remains available on supported devices.

### Calendar and email

1. Set preferred **Calendar** and **Email** apps under **Settings → Native apps** or use Android defaults.
2. Open **Calendar** for a day or week of tasks. **Connect calendars** enables read-only access to visible Android calendars. In **Filters**, tick any combination of calendars, events, tasks and completed tasks. Choose **Apply**. The built-in agenda uses the same event sources. Provider widgets have their own settings.
3. Tap an appointment to add a linked task. From a task’s menu, set a date or use **Create calendar event** for an editable draft. Confirm the event in your calendar app. Changes to each are independent. Calendar reads up to 300 matching instances. Disconnect to stop reads.
4. For a live inbox preview, add your mail app’s widget if it has one. **Email** also keeps a separate local collection. Share plain text to **Save to Folio** or paste under **Save an email**. Check the subject and optional excerpt. Search, filter by follow-up status, or tap a saved message to add or complete a task. Deleting a copy leaves the original and the task intact. Folio has no mailbox credentials or inbox sync.

### AI messages

1. Go to **Settings → AI messages → Connect AI provider**. Choose OpenAI, Gemini, Claude or a compatible HTTPS Chat Completions endpoint. Enter the exact model ID and your own API key. Save the key encrypted with [Android Keystore](https://developer.android.com/privacy-and-security/keystore) or enter it per request. A chat subscription may have separate API billing.
2. Tap the message on Today to review, edit and send a short request. The **Today / This week** progress setting determines the period. The default request contains only Folio’s own PDF views, words added and ink page counts, the date and instructions. **Message sources** can add relevant task titles, dates and status, filtered event titles and times, and saved mail subjects. Review the destination, your data and any costs. No document text, ink, email body, attachments or nickname are added automatically.
3. **Daily message** is a separate opt-in. It allows one automatic attempt on the first visit to Today each day, using daily totals and your selected sources without a review prompt. Changing provider or sources disables this option. Without a fresh reply, Folio can show a brief built-in encouragement. There is no separate AI screen, share-sheet option or clipboard workflow.
4. For a difficult task, choose **⋯ → Suggest steps with AI**. The request starts with just that title and instructions. Review it before sending, then tick the proposed steps worth adding. Check generated advice for mistakes. Folio never completes tasks or sends emails on the model’s behalf.
5. **Disconnect and remove key** clears the provider settings and saved credential. This does not erase any data already received by an external provider.

## Using Folio

- **My desk** holds six pins. Use the item menu in Covers or the bookmark in a list. To remove a pin, use the same menu or tap the bookmark again. Opening a note or file moves it up the list.
- **New note** follows your choice in **Settings → Native apps**. On Android 14+, Folio first asks a manually selected app to [create a stylus note](https://developer.android.com/develop/ui/views/touch-and-input/stylus-input/create-a-note-taking-app). Otherwise it opens the app. Hold New note for the local handwritten or typed options.
- **Handwriting** uses a fixed portrait page that fits the window. Tap **Pen** to switch to the eraser. Undo and redo work within the current session. Tap **Touch** to ignore fingers when the device reports stylus input. Tap **Pen only** to restore touch.
- **Save and export** by leaving the note with the back arrow or tapping the export arrow for a separate PNG or TXT copy. The editor also saves after a short pause.
- **Open file** adds a shortcut to Folio Library. Read a compatible PDF in Folio, preview a book cover or use **Open in…** for your preferred reader. The menu beside a shortcut lets you forget it without deleting the original.
- **Tasks** shows all tasks, with completed items last. Today shows up to three overdue, due today or undated tasks. Tap a task to toggle it or use its menu to edit or delete it.
- **Recent** on Today shows up to four unpinned notes and documents opened through Folio. **See all** also includes pinned work. The optional usage totals never populate Recent.

## Troubleshooting

<details>
<summary>Why is My progress missing?</summary>

Check **Settings → Automatic progress → Show on Today**. Save a few words in a Folio note or keep a PDF page in focus for at least 10 seconds. For other apps, select the app, allow usage access, spend time in it and return to Today. Unsupported native apps may have no measurable activity. Folio hides empty metrics.
</details>

<details>
<summary>Why is an app missing from Add a widget?</summary>

Folio lists Android Home widgets exposed by the current user’s apps. Firmware can restrict hosting and some apps provide no widgets. Try a native shortcut instead. Use the widget’s menu to resize it if its content is clipped. Colour and refresh frequency are up to the provider.
</details>

<details>
<summary>Why is my calendar empty or my mail missing?</summary>

Tick **Events** and **All visible calendars** under **Calendar → Filters**. Check Calendar permissions and sync. Some native apps keep data outside the Android provider. Choose the app explicitly in Native apps if the default fails. Email shows only the copies you save. Use a text selection or paste if the mail client has no share command.
</details>

<details>
<summary>My provider returns an error.</summary>

Check the model ID, API credentials, network and quota. A chat subscription may have separate API billing. A custom provider must accept the Chat Completions format and return a non-streaming message.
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

Release builds take an absolute keystore path in `FOLIO_STORE` and the PKCS12 password in `FOLIO_PASSWORD`, with alias `folio`. Run `gradle :app:assembleRelease`. Release builds fail if signing credentials are missing. Debug builds use a separate development key. Keep signing material outside the checkout. See [Android app signing](https://developer.android.com/studio/publish/app-signing).

The Android workflow builds and lints on pushes and pull requests. There are two release paths. Choose one per version.

- **Local signing** was used for 1.4. The release workflow checks a staged signed APK against the hash in `release.json`, release certificate, package name, version and permission list before publishing. This path requires no signing secrets on GitHub.
- **Version tags** can build and sign on GitHub Actions. The maintainer must first configure the repository secrets `FOLIO_KEYSTORE_BASE64` and `FOLIO_PASSWORD` using the original Folio key. Increment both version fields and push a matching tag such as `v1.5` from trusted code. The workflow verifies the certificate, version, package and permissions before creating the release. Never commit signing material. Independent forks should use their own key and update their certificate checks and repository conditions.

| Source | Responsibility |
|---|---|
| `app/src/main/AndroidManifest.xml` | Home and launcher intents, package visibility |
| `Home.java` | Today, pins, app search, file picker and Home settings |
| `Focus.java` | Daily intention and quiet focus sessions |
| `NativeApps.java` | BOOX system activities, user-selected apps and Android stylus intents |
| `Paper.java`, `Landscape.java` | Shared controls, window insets and landscape drawing |
| `Appearance.java`, `Covers.java`, `BookRenderer.java` | Image import, cover grid and isolated book previews |
| `Planner.java`, `Agenda.java`, `ShareMail.java` | Dated tasks, filtered events, mail handoff and review |
| `Summary.java`, `Provider.java` | Motivational messages, task suggestions, encrypted credentials and HTTPS |
| `Widgets.java` | Android widget selection, binding, configuration, layout and removal |
| `AppTime.java`, `NeoReader.java` | Optional foreground time and read-only native book position |
| `Progress.java`, `PageReader.java` | Daily and weekly goals, word and page counters, PDF navigation |
| `Item.java` | Local metadata and sorting |
| `Editor.java`, `InkPage.java` | Note storage, strokes, undo, redo and export |
| `app/src/main/res/` | Vector icons, theme and backup rules |

For the framework instrumentation checks, use a test emulator with the debug build installed.

```sh
gradle :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w io.github.intensivefootcream.folio.test/io.github.intensivefootcream.folio.ShortcutChecks
```

The checks simulate vendor activities. They validate the Android requests and reject disabled, restricted, non-exported or non-system targets without opening real notebooks. Synthetic tests also cover old data, timer arithmetic, journal templates, date boundaries, calendar selection, duplicate events, midnight boundaries, locked intervals, NeoReader position parsing, bundled fonts, AI field selection, API message formats, PDF pages and EPUB 2 and 3 thumbnails, including the return path from an isolated Android service.

## Compatibility

Android 10 or later, API 29 minimum, targeting API 35. Designed for the BOOX Note Air 6C and other Android e-ink devices. Native BOOX shortcuts are optional.

Version 1.4 was installed over 1.3 on an Android 10 emulator. The test selected a stand-in app to verify actual foreground time and checked PDF dwell time, repeated pages, a saved text note and daily and weekly totals. Home was checked at 412 × 850, 800 × 1120 and 1120 × 800. Further checks covered Light, AMOLED and System settings, pause and resume, reopening the journal, white-paper export, PDF night mode and returning to a saved PDF page. The BOOX position parser was checked with synthetic rows only.

Version 1.3 was installed over 1.2.1 on an Android 10 x86_64 emulator at 800 × 1120. Checks included a real Android Calendar widget with a synthetic local event, a two-page PDF with a repeated page, day and week totals, task and calendar filters, in-app navigation, font loading and AI request fixtures. Earlier versions were also checked at 1120 × 800 and 412 × 850.

**No physical e-ink tablet, live AI account or synced mailbox has been tested.** Pen latency, palm rejection, refresh behaviour, vendor shortcuts, third-party widget layouts and document providers can vary by device. A manufacturer may restrict replacing Home.

The BOOX integration uses community-reported Android actions. See [Ink Home](https://github.com/YadaCoder/ink-home), [SuperBoox’s Notes compatibility notes](https://github.com/rn-os/superboox/blob/86527bd762449e6a1a225c55ddacfb0cf8b88c76/app/src/main/java/com/superboox/quickaccess/BooxNotes.kt) and [this launcher report](https://www.reddit.com/r/Onyx_Boox/comments/1x9pbwg/my_palma_2_pro_as_a_penfirst_productivity_device/). Folio is independent of BOOX.

## Licence

<img src="docs/images/folio-128.png" width="36" alt="Folio logo">

[MIT](LICENSE) © intensivefootcream

The bundled [Atkinson Hyperlegible](https://github.com/google/fonts/tree/main/ofl/atkinsonhyperlegible) and [Literata](https://github.com/google/fonts/tree/main/ofl/literata) fonts are distributed under the SIL Open Font License 1.1. See the [font licence files](app/src/main/assets/licences).
