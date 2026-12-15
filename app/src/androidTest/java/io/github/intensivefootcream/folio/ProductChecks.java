package io.github.intensivefootcream.folio;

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
