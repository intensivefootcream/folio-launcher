package io.github.intensivefootcream.folio;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.util.AtomicFile;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

final class Covers {
  private static final ExecutorService IO = Executors.newSingleThreadExecutor();
  private final Home h;
  private final Handler main = new Handler(Looper.getMainLooper());
  String picking;

  Covers(Home h) {
    this.h = h;
  }

  private AtomicFile cover(String key) {
    return new AtomicFile(h.getFileStreamPath("cover-" + key + ".png"));
  }

  void remove(String key) {
    cover(key).delete();
  }

  boolean manual(Item item) {
    return cover(item.key).getBaseFile().exists();
  }

  void pick(Item i) {
    picking = i.key;
    try {
      h.startActivityForResult(
          new Intent(Intent.ACTION_OPEN_DOCUMENT)
              .setType("image/*")
              .addCategory(Intent.CATEGORY_OPENABLE)
              .putExtra(
                  Intent.EXTRA_MIME_TYPES, new String[] {"image/png", "image/jpeg", "image/webp"}),
          44);
    } catch (RuntimeException e) {
      h.say("No document picker available.");
    }
  }

  void receive(Uri uri) {
    String key = picking;
    picking = null;
    if (key == null || uri == null || !"content".equals(uri.getScheme())) return;
    IO.execute(
        () -> {
          AtomicFile f = cover(key);
          FileOutputStream stream = null;
          try {
            Bitmap bmp =
                ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(h.getContentResolver(), uri),
                    (decoder, info, src) -> {
                      int w = info.getSize().getWidth(), height = info.getSize().getHeight();
                      if ((long) w * height > 32000000
                          || !info.getMimeType().matches("image/(jpeg|png|webp)"))
                        throw new IllegalArgumentException();
                      decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                      double ratio = Math.min(1, Math.min(600.0 / w, 800.0 / height));
                      decoder.setTargetSize(
                          Math.max(1, (int) Math.round(w * ratio)),
                          Math.max(1, (int) Math.round(height * ratio)));
                    });
            stream = f.startWrite();
            if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new IOException();
            f.finishWrite(stream);
            main.post(
                () -> {
                  if (!h.isDestroyed()) {
                    h.prefs.edit().putBoolean("covers", true).apply();
                    h.draw();
                    h.say("Cover saved. See it in Folio Notes or Library.");
                  }
                });
          } catch (IOException | RuntimeException e) {
            if (stream != null) f.failWrite(stream);
            main.post(() -> h.say("Choose a PNG, JPEG or WebP up to 32 megapixels."));
          }
        });
  }

  private Bitmap render(Item i) throws IOException {
    if (manual(i))
      try (InputStream in = cover(i.key).openRead()) {
        return BitmapFactory.decodeStream(in);
      }
    if (!i.note()) return null;
    AtomicFile sheet = new AtomicFile(h.getFileStreamPath(i.key));
    if (!sheet.getBaseFile().exists()) return null;
    Bitmap thumb = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(thumb);
    c.drawColor(Color.WHITE);
    if (i.kind.equals("Ink")) {
      try (DataInputStream d = new DataInputStream(new BufferedInputStream(sheet.openRead()))) {
        if (d.readInt() != 1) return null;
        int n = d.readInt();
        if (n < 1) return null;
        Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.save();
        c.scale(.25f, .25f);
        InkPage.guide(c, h.prefs.getInt("template:" + i.key, 0), false);
        c.restore();
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        for (int k = 0; k < n; k++) {
          boolean erase = d.readBoolean();
          pen.setColor(erase ? Color.WHITE : Color.BLACK);
          pen.setStrokeWidth(erase ? 10 : 1.75f);
          int count = d.readInt();
          Path path = new Path();
          for (int p = 0; p < count; p++) {
            float x = d.readFloat() / 4, y = d.readFloat() / 4;
            if (p == 0) {
              path.moveTo(x, y);
              path.lineTo(x + .1f, y);
            } else path.lineTo(x, y);
          }
          c.drawPath(path, pen);
        }
      }
    } else {
      try (Reader in = new InputStreamReader(sheet.openRead(), StandardCharsets.UTF_8)) {
        char[] chars = new char[1200];
        int n = in.read(chars);
        if (n <= 0) return null;
        String t = new String(chars, 0, n);
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(20);
        p.setColor(Color.BLACK);
        p.setTypeface(h.font(false));
        c.translate(20, 18);
        StaticLayout.Builder.obtain(t, 0, t.length(), p, 260)
            .setMaxLines(14)
            .setLineSpacing(3, 1)
            .build()
            .draw(c);
      }
    }
    return thumb;
  }

  void tile(LinearLayout line, Item item, int height) {
    LinearLayout cell = h.col();
    h.grow(line, cell);
    h.pad(cell, 6, 6);
    FrameLayout frame = new FrameLayout(h);
    frame.setBackground(h.bg(h.paperColor, true));
    h.pad(frame, 3, 3);
    LinearLayout.LayoutParams size =
        new LinearLayout.LayoutParams(h.dp(height * 3 / 4), h.dp(height));
    size.gravity = Gravity.CENTER_HORIZONTAL;
    cell.addView(frame, size);
    TextView title = h.title(item.name, 17);
    title.setGravity(Gravity.CENTER);
    title.setMaxLines(4);
    title.setEllipsize(TextUtils.TruncateAt.END);
    h.pad(title, 12, 8);
    frame.addView(title);
    ImageView image = new ImageView(h);
    frame.addView(image);
    image.setScaleType(ImageView.ScaleType.FIT_CENTER);
    if (h.accent() == h.inkColor) {
      ColorMatrix matrix = new ColorMatrix();
      matrix.setSaturation(0);
      image.setColorFilter(new ColorMatrixColorFilter(matrix));
    }
    if (h.dark && item.note() && !manual(item)) image.setColorFilter(h.documentFilter());
    frame.setOnClickListener(v -> h.open(item));
    frame.setOnLongClickListener(
        v -> {
          h.menu(item);
          return true;
        });
    frame.setContentDescription("Open " + item.name);
    LinearLayout name = h.row();
    cell.addView(name);
    TextView label = h.button(item.name, 0, null, () -> h.open(item));
    label.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    label.setMaxLines(2);
    label.setEllipsize(TextUtils.TruncateAt.END);
    label.setTextSize(15);
    h.pad(label, 2, 2);
    h.grow(name, label);
    name.addView(
        h.icon(
            item.pinned ? R.drawable.pin : R.drawable.more,
            "Options for " + item.name,
            () -> h.menu(item)));
    IO.execute(
        () -> {
          try {
            Bitmap bmp = render(item);
            main.post(
                () -> {
                  if (!frame.isAttachedToWindow()) return;
                  if (bmp != null) {
                    title.setVisibility(View.GONE);
                    image.setImageBitmap(bmp);
                  } else if (item.kind.equals("File") && !manual(item)) book(item, title, image);
                });
          } catch (IOException | RuntimeException ignored) {
          }
        });
  }

  // Messenger unmarshals framework classes. Transmit the platform receiver and its
  // Binder callback without the local subclass or the UI objects it encloses.
  static void request(
      IBinder binder, ParcelFileDescriptor file, boolean epub, ResultReceiver receiver)
      throws RemoteException {
    request(binder, file, epub, receiver, -1);
  }

  static void request(
      IBinder binder, ParcelFileDescriptor file, boolean epub, ResultReceiver receiver, int page)
      throws RemoteException {
    Parcel parcel = Parcel.obtain();
    try {
      receiver.writeToParcel(parcel, 0);
      parcel.setDataPosition(0);
      ResultReceiver callback = ResultReceiver.CREATOR.createFromParcel(parcel);
      Bundle data = new Bundle();
      data.putParcelable("file", file);
      data.putBoolean("epub", epub);
      data.putInt("page", page);
      data.putParcelable("reply", callback);
      Message msg = Message.obtain();
      msg.setData(data);
      new Messenger(binder).send(msg);
    } finally {
      parcel.recycle();
    }
  }

  static void preview(Paper context, Item item, TextView title, ImageView image) {
    File f = context.getFileStreamPath("cover-" + item.key + ".png");
    if (f.exists()) {
      Bitmap cover = BitmapFactory.decodeFile(f.getPath());
      if (cover != null) {
        title.setVisibility(View.GONE);
        image.setImageBitmap(cover);
        return;
      }
    }
    book(item, title, image);
  }

  private static void book(Item item, TextView title, ImageView image) {
    Uri uri = Uri.parse(item.target);
    if (!"content".equals(uri.getScheme())) return;
    Context app = image.getContext().getApplicationContext();
    Handler main = new Handler(Looper.getMainLooper());
    class Job extends ResultReceiver implements ServiceConnection {
      boolean complete;

      Job() {
        super(main);
      }

      void stop() {
        if (!complete) {
          complete = true;
          app.unbindService(this);
        }
      }

      @Override
      protected void onReceiveResult(int code, Bundle bundle) {
        if (!complete && image.isAttachedToWindow()) {
          Bitmap cover = bundle.getParcelable("cover");
          if (cover != null) {
            title.setVisibility(View.GONE);
            image.setImageBitmap(cover);
          }
        }
        stop();
      }

      @Override
      public void onServiceDisconnected(ComponentName name) {
        stop();
      }

      @Override
      public void onServiceConnected(ComponentName name, IBinder binder) {
        IO.execute(
            () -> {
              try {
                ContentResolver cr = app.getContentResolver();
                String type = cr.getType(uri);
                boolean epub =
                    "application/epub+zip".equals(type)
                        || item.name.toLowerCase(java.util.Locale.ROOT).endsWith(".epub");
                if (!epub
                    && !"application/pdf".equals(type)
                    && !item.name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
                  main.post(this::stop);
                  return;
                }
                try (ParcelFileDescriptor file = cr.openFileDescriptor(uri, "r")) {
                  request(binder, file, epub, this);
                }
              } catch (Exception e) {
                main.post(this::stop);
              }
            });
      }
    }
    Job job = new Job();
    try {
      if (app.bindService(new Intent(app, BookRenderer.class), job, Context.BIND_AUTO_CREATE))
        main.postDelayed(job::stop, 18000);
    } catch (RuntimeException ignored) {
    }
  }
}
