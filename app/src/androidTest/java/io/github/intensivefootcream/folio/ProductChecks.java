package io.github.intensivefootcream.folio;

import static android.app.usage.UsageEvents.Event.*;

import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.zip.*;
import org.json.*;

/** Synthetic fixtures only. No account, calendar, provider key, network or real documents. */
final class ProductChecks {
  static void check(boolean ok, String name) {
    if (!ok) throw new AssertionError(name);
  }

  private static void service(Context c, File tmp, boolean epub, int page) throws Exception {
    java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
    class Job extends ResultReceiver implements ServiceConnection {
      volatile boolean valid;

      Job() {
        super(new Handler(Looper.getMainLooper()));
      }

      @Override
      protected void onReceiveResult(int code, Bundle bundle) {
        Bitmap thumb = bundle.getParcelable("cover");
        valid =
            thumb != null
                && thumb.getWidth() == (page < 0 ? 300 : 1200)
                && thumb.getPixel(110, 110) == (page < 0 ? Color.RED : Color.BLUE)
                && (page < 0 || (bundle.getInt("count") == 2 && bundle.getInt("page") == 1));
        latch.countDown();
      }

      @Override
      public void onServiceDisconnected(ComponentName name) {
        latch.countDown();
      }

      @Override
      public void onServiceConnected(ComponentName name, IBinder binder) {
        try (ParcelFileDescriptor file =
            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)) {
          Covers.request(binder, file, epub, this, page);
        } catch (Exception e) {
          latch.countDown();
        }
      }
    }
    Job job = new Job();
    check(
        c.bindService(new Intent(c, BookRenderer.class), job, Context.BIND_AUTO_CREATE),
        "bind renderer");
    try {
      check(
          latch.await(18, java.util.concurrent.TimeUnit.SECONDS) && job.valid,
          epub ? "isolated EPUB" : "isolated PDF");
    } finally {
      c.unbindService(job);
    }
  }

  static void run(Context c) throws Exception {
    LocalDate day = LocalDate.of(2026, 12, 15);
    check(Focus.remaining(5100, -1, 100) == 5000, "running timer");
    check(Focus.remaining(5100, -1, 5300) == 0, "elapsed timer");
    check(Focus.remaining(5100, 2300, 8500) == 2300, "paused timer");
    Bitmap sample = Bitmap.createBitmap(1200, 1600, Bitmap.Config.ARGB_8888);
    Canvas samplePage = new Canvas(sample);
    for (boolean dark : new boolean[] {false, true}) {
      int paper = dark ? Color.BLACK : Color.WHITE;
      for (int template = 0; template < InkPage.TEMPLATES.length; template++) {
        sample.eraseColor(paper);
        InkPage.guide(samplePage, template, dark);
        check(sample.getPixel(1, 1) == paper, "paper colour");
        if (template == 0) check(sample.getPixel(100, 100) != paper, "ruled lines");
        if (template == 1) check(sample.getPixel(48, 64) != paper, "dot grid");
        if (template == 2) check(sample.getPixel(100, 100) == paper, "blank paper");
        if (template >= 3) check(sample.getPixel(100, 146) != paper, "journal guides");
      }
    }
    sample.recycle();
    check(Agenda.monday(day).equals(day.minusDays(1)), "week start");
    check(
        Agenda.local(Instant.parse("2026-12-15T00:00:00Z").toEpochMilli(), true).equals(day),
        "all-day date");
    Item task = new Item("Task", "Sample task"), mail = new Item("Mail", "Message subject");
    Item hidden = new Item("Text", "Private note"), old = new Item("Task", "Last month");
    old.time = 0;
    mail.target = "SENSITIVE BODY";
    mail.time = Agenda.start(day);
    task.time = 0;
    task.due = day.toString();
    task.source = mail.key;
    List<Item> items = Arrays.asList(task, mail, hidden, old);
    String request = Summary.compose(day, day.plusDays(1), items, true, true, null);
    check(
        request.contains(task.name)
            && request.contains(mail.name)
            && !request.contains(mail.target)
            && !request.contains(hidden.name)
            && !request.contains(old.name),
        "preview boundaries");
    check(
        !Summary.compose(day, day.plusDays(1), items, true, false, null).contains(mail.name),
        "email disabled");
    check(
        Summary.compose(day.plusDays(1), day.plusDays(2), items, true, true, null).isEmpty(),
        "empty period");
    SharedPreferences test = c.getSharedPreferences("isolated-tests", 0);
    test.edit()
        .clear()
        .putString(
            "item-legacy",
            new JSONArray().put("Task").put("Old").put("").put(false).put(true).put(123).toString())
        .apply();
    check(Item.read(test, "item-legacy").due.isEmpty(), "legacy item");
    task.save(test);
    Item copy = Item.read(test, task.key);
    check(copy.due.equals(task.due) && copy.source.equals(mail.key), "link persistence");
    check(Agenda.selection(test) == null, "all calendar default");
    test.edit().putLong("calendarId", 3L).apply();
    check(Agenda.selection(test).contains("3"), "previous calendar");
    Set<String> sources = new HashSet<>(Arrays.asList("1", "4"));
    test.edit().putStringSet("calendarIds", sources).apply();
    check(Agenda.selection(test).equals(sources), "multi calendar");
    test.edit().putStringSet("calendarIds", Collections.emptySet()).apply();
    check(Agenda.selection(test).isEmpty(), "empty calendar selection");
    check(Progress.count("Read twice. Skriv én sætning. It's a start!") == 8, "word count");
    test.edit().putInt("log:" + day + ":0", 900).apply();
    check(Progress.value(test, day, 0) == 0, "exclude legacy editable counts");
    long midnight = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    Set<String> reader = Collections.singleton("reader"), writer = Collections.singleton("writer");
    test.edit().putStringSet(AppTime.KEYS[0], reader).putStringSet(AppTime.KEYS[1], writer).apply();
    AppTime times = new AppTime(day, ZoneOffset.UTC, reader, writer);
    times.event(ACTIVITY_RESUMED, midnight - 30000, "reader", "one");
    times.event(ACTIVITY_RESUMED, midnight + 60000, "reader", "two");
    times.event(ACTIVITY_STOPPED, midnight + 61000, "reader", "one");
    times.event(ACTIVITY_PAUSED, midnight + 90000, "reader", "two");
    times.event(ACTIVITY_RESUMED, midnight + 92000, "writer", "a");
    times.event(SCREEN_NON_INTERACTIVE, midnight + 122000, null, null);
    times.event(ACTIVITY_RESUMED, midnight + 150000, "reader", "one");
    times.event(SCREEN_INTERACTIVE, midnight + 165000, null, null);
    times.event(ACTIVITY_RESUMED, midnight + 190000, "writer", "a");
    times.event(KEYGUARD_SHOWN, midnight + 215000, null, null);
    times.event(KEYGUARD_HIDDEN, midnight + 225000, null, null);
    times.event(ACTIVITY_RESUMED, midnight + 230000, "other", "b");
    times.event(ACTIVITY_RESUMED, midnight + 240000, "reader", "c");
    times.event(DEVICE_STARTUP, midnight + 245000, null, null);
    times.event(ACTIVITY_STOPPED, midnight + 270000, "reader", "c");
    check(
        times.millis(0, false) == 90000 && times.millis(0, true) == 120000,
        "midnight split and duplicate events");
    check(times.millis(1, true) == 55000, "screen off and lock exclusions");
    times.merge(test);
    times.merge(test);
    AppTime reduced = new AppTime(day, ZoneOffset.UTC, reader, writer);
    reduced.merge(test);
    check(reduced.millis(0, true) == 120000, "retained totals never added twice");
    AppTime later = new AppTime(day.plusWeeks(1), ZoneOffset.UTC, reader, writer);
    later.merge(test);
    check(later.millis(0, true) == 0, "Monday resets snapshot");
    try (android.database.MatrixCursor rows =
        new android.database.MatrixCursor(new String[] {"lastAccess", "progress", "status"})) {
      check(NeoReader.latest(rows) == null, "no invented page");
      rows.addRow(new Object[] {11L, "8 / 143", 0});
      rows.addRow(new Object[] {12L, "500/123", 0});
      rows.addRow(new Object[] {10L, "1/5", 0});
      rows.addRow(new Object[] {13L, "4/9", 1});
      rows.addRow(new Object[] {14L, "no position", 0});
      rows.moveToPosition(-1);
      NeoReader book = NeoReader.latest(rows);
      check(
          book != null && book.page == 8 && book.total == 143,
          "most recent valid NeoReader position");
    }
    Progress.words(test, "note", day, 40, 47);
    Progress.words(test, "note", day, 47, 45);
    Progress.words(test, "note", day, 45, 47);
    Progress.ink(test, "drawing", day);
    Progress.ink(test, "drawing", day);
    check(Progress.page(test, "book", 2, day), "first read");
    check(!Progress.page(test, "book", 2, day), "duplicate page");
    Progress.add(test, day.minusDays(1), 0, 8);
    Progress.add(test, day.minusDays(2), 0, 4);
    check(Arrays.equals(Progress.totals(test, day, false), new int[] {1, 7, 1}), "day stats");
    check(Arrays.equals(Progress.totals(test, day, true), new int[] {9, 7, 1}), "week stats");
    check(Summary.clean("# Good   job!").equals("Good job!"), "short home line");
    check(
        c.getResources().getFont(R.font.literata) != null
            && c.getResources().getFont(R.font.atkinson) != null,
        "bundled fonts");
    test.edit().clear().apply();
    check(
        !Provider.valid("http://example.org/api")
            && !Provider.valid("https://a:b@example.org/v1")
            && !Provider.valid("https://example.org/v1?key=test"),
        "endpoint restriction");
    for (int i = 0; i < 4; i++) {
      Provider p =
          new Provider(
              i,
              i == 3 ? "https://provider.example/v1/chat/completions" : Provider.URLS[i],
              "model",
              "");
      check(p.configured(), "endpoint");
      JSONObject body = p.request(request);
      check(
          body.getJSONArray("messages").getJSONObject(0).getString("content").equals(request),
          "prompt");
      check(body.has("max_tokens") == (i == 2), "token limit");
      String json =
          i == 2
              ? "{\"content\":[{\"type\":\"text\",\"text\":\"ok\"}]}"
              : "{\"choices\":[{\"message\":{\"content\":\"ok\"}}]}";
      check("ok".equals(p.parse(json)), "reply");
    }
    File tmp = File.createTempFile("fixture", ".tmp", c.getCacheDir());
    try {
      PdfDocument doc = new PdfDocument();
      try (FileOutputStream stream = new FileOutputStream(tmp)) {
        PdfDocument.Page page =
            doc.startPage(new PdfDocument.PageInfo.Builder(360, 480, 1).create());
        page.getCanvas().drawColor(Color.RED);
        doc.finishPage(page);
        page = doc.startPage(new PdfDocument.PageInfo.Builder(360, 480, 2).create());
        page.getCanvas().drawColor(Color.BLUE);
        doc.finishPage(page);
        doc.writeTo(stream);
      } finally {
        doc.close();
      }
      service(c, tmp, false, -1);
      service(c, tmp, false, 1);
      Bitmap pdf =
          BookRenderer.pdf(ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY));
      check(
          pdf.getWidth() == 300 && pdf.getHeight() == 400 && pdf.getPixel(70, 50) == Color.RED,
          "PDF thumbnail");
      for (int version = 2; version <= 3; version++) {
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(tmp))) {
          zip.putNextEntry(new ZipEntry("art/icon.png"));
          pdf.compress(Bitmap.CompressFormat.PNG, 100, zip);
          zip.closeEntry();
          String xml =
              "<package><metadata>"
                  + (version == 2 ? "<meta name='cover' content='art'/>" : "")
                  + "</metadata><manifest><item id='art' href='../art/icon.png' "
                  + (version == 3 ? "properties='cover-image'" : "")
                  + "/></manifest></package>";
          zip.putNextEntry(new ZipEntry("OEBPS/content.opf"));
          zip.write(xml.getBytes(StandardCharsets.UTF_8));
          zip.closeEntry();
        }
        service(c, tmp, true, -1);
        Bitmap epub =
            BookRenderer.epub(ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY));
        check(epub != null && epub.getPixel(10, 10) == Color.RED, "EPUB " + version);
      }
    } finally {
      tmp.delete();
    }
  }
}
