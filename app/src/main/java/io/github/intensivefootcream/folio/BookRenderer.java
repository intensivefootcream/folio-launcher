package io.github.intensivefootcream.folio;

import android.app.Service;
import android.content.Intent;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.os.*;
import android.util.Xml;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import org.xmlpull.v1.XmlPullParser;

/** Isolated process. Receives only a read descriptor and returns one small bitmap. */
public final class BookRenderer extends Service {
  private HandlerThread worker;
  private Messenger channel;

  @Override
  public IBinder onBind(Intent intent) {
    if (worker == null) {
      worker = new HandlerThread("Book covers");
      worker.start();
      channel =
          new Messenger(
              new Handler(
                  worker.getLooper(),
                  msg -> {
                    Bundle request = msg.getData(), reply = new Bundle();
                    ResultReceiver to = request.getParcelable("reply");
                    try (ParcelFileDescriptor file = request.getParcelable("file")) {
                      Bitmap image =
                          request.getBoolean("epub")
                              ? epub(file)
                              : pdf(file, request.getInt("page", -1), reply);
                      if (image != null) reply.putParcelable("cover", image);
                    } catch (Exception ignored) {
                      /* Unavailable, encrypted or malformed. Use the title cover. */
                    }
                    if (to != null) to.send(0, reply);
                    return true;
                  }));
    }
    return channel.getBinder();
  }

  @Override
  public void onDestroy() {
    if (worker != null) worker.quitSafely();
    super.onDestroy();
  }

  static Bitmap pdf(ParcelFileDescriptor file) throws IOException {
    return pdf(file, -1, new Bundle());
  }

  static Bitmap pdf(ParcelFileDescriptor file, int index, Bundle reply) throws IOException {
    try (PdfRenderer doc = new PdfRenderer(file);
        PdfRenderer.Page page =
            doc.openPage(Math.min(doc.getPageCount() - 1, Math.max(index, 0)))) {
      reply.putInt("count", doc.getPageCount());
      reply.putInt("page", page.getIndex());
      float ratio = Math.min(300f / page.getWidth(), 400f / page.getHeight()) * (index < 0 ? 1 : 4);
      Bitmap result =
          Bitmap.createBitmap(
              Math.max(1, Math.round(ratio * page.getWidth())),
              Math.max(1, Math.round(ratio * page.getHeight())),
              Bitmap.Config.ARGB_8888);
      result.eraseColor(Color.WHITE);
      page.render(result, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
      return result;
    }
  }

  // Inspect the package manifest first. No ZIP entries are written to disk.
  static Bitmap epub(ParcelFileDescriptor file) throws Exception {
    try (FileInputStream in = new ParcelFileDescriptor.AutoCloseInputStream(file)) {
      String cover = scan(in);
      if (cover == null) return null;
      in.getChannel().position(0);
      byte[] payload = entries(in, cover);
      if (payload == null) return null;
      return ImageDecoder.decodeBitmap(
          ImageDecoder.createSource(java.nio.ByteBuffer.wrap(payload)),
          (d, info, src) -> {
            int w = info.getSize().getWidth(), h = info.getSize().getHeight();
            if ((long) w * h > 32000000) throw new IllegalArgumentException();
            d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            double scale = Math.min(1, Math.min(300.0 / w, 400.0 / h));
            d.setTargetSize(Math.max(1, (int) (w * scale)), Math.max(1, (int) (h * scale)));
          });
    }
  }

  private static String scan(InputStream in) throws Exception {
    String[] path = {null};
    byte[] data = entries(in, null, path);
    if (data == null) return null;
    XmlPullParser xml = Xml.newPullParser();
    xml.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false);
    xml.setInput(new ByteArrayInputStream(data), null);
    String id = null, href = null, fallback = null;
    Map<String, String> images = new HashMap<>();
    for (int t = xml.next(); t != XmlPullParser.END_DOCUMENT; t = xml.next()) {
      if (t != XmlPullParser.START_TAG) continue;
      if ("meta".equals(xml.getName()) && "cover".equals(xml.getAttributeValue(null, "name")))
        id = xml.getAttributeValue(null, "content");
      if (!"item".equals(xml.getName())) continue;
      String file = xml.getAttributeValue(null, "href"), key = xml.getAttributeValue(null, "id");
      if (file == null) continue;
      if (key != null) images.put(key, file);
      String props = xml.getAttributeValue(null, "properties");
      if (props != null && Arrays.asList(props.split("\\s+")).contains("cover-image")) href = file;
      if (file.toLowerCase(Locale.ROOT).matches("(.*/)?cover[.](jpg|jpeg|webp|png)"))
        fallback = file;
    }
    if (href == null) href = images.get(id);
    if (href == null) href = fallback;
    if (href == null) return null;
    java.net.URI base = new java.net.URI(null, null, "/" + path[0], null);
    java.net.URI resolved = base.resolve(href.replace(" ", "%20")).normalize();
    return resolved.isAbsolute() || resolved.getPath() == null
        ? null
        : resolved.getPath().substring(1);
  }

  private static byte[] entries(InputStream in, String target, String... path) throws IOException {
    // Bounded scans handle oversized entries and archives without exhausting memory.
    int remaining = 64 * 1024 * 1024;
    byte[] buf = new byte[16384];
    try (ZipInputStream zip =
        new ZipInputStream(
            new FilterInputStream(in) {
              @Override
              public void close() {}
            })) {
      for (int n = 0; n < 4096; n++) {
        ZipEntry entry = zip.getNextEntry();
        if (entry == null) break;
        String name = entry.getName();
        boolean match =
            target == null ? name.toLowerCase(Locale.ROOT).endsWith(".opf") : name.equals(target);
        int cap = target == null ? 1024 * 1024 : 8 * 1024 * 1024;
        ByteArrayOutputStream data = match ? new ByteArrayOutputStream() : null;
        int read;
        while ((read = zip.read(buf)) != -1) {
          remaining -= read;
          if (remaining < 0) return null;
          if (match) {
            if (data.size() + read > cap) return null;
            data.write(buf, 0, read);
          }
        }
        if (match) {
          if (path.length > 0) path[0] = name;
          return data.toByteArray();
        }
      }
    }
    return null;
  }
}
