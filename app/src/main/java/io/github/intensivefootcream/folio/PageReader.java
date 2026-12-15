package io.github.intensivefootcream.folio;

import static io.github.intensivefootcream.folio.R.drawable.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.LocalDate;

/** Single-page, button-driven reading. Every PDF is rendered by the isolated service. */
public final class PageReader extends Paper implements ServiceConnection {
  private Item book;
  private int page, count, request;
  private boolean bound, ready;
  private IBinder renderer;
  private ImageView image;
  private TextView status, markPage, prev, next;
  private final Handler main = new Handler(Looper.getMainLooper());

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    book = Item.read(prefs, getIntent().getStringExtra("book"));
    if (book == null || !"File".equals(book.kind)) {
      finish();
      return;
    }
    LinearLayout bar = row();
    root.addView(bar);
    bar.addView(icon(back, "Back", this::finish));
    TextView title = title(book.name, 18);
    title.setMaxLines(2);
    title.setEllipsize(android.text.TextUtils.TruncateAt.END);
    grow(bar, title);
    bar.addView(button("Open in…", 0, null, this::external));
    rule(root, RULE);
    image = new ImageView(this);
    image.setScaleType(ImageView.ScaleType.FIT_CENTER);
    grow(root, image);
    image.setContentDescription("Document preview");
    if (accent() == INK) {
      ColorMatrix matrix = new ColorMatrix();
      matrix.setSaturation(0);
      image.setColorFilter(new ColorMatrixColorFilter(matrix));
    }
    status = button("Opening…", 0, null, this::jump);
    root.addView(status);
    LinearLayout nav = row();
    root.addView(nav);
    pad(nav, 12, 8);
    prev = icon(left, "Previous page", () -> show(page - 1));
    nav.addView(prev);
    markPage = action("Read & next", done, this::read, true);
    grow(nav, markPage);
    next = icon(right, "Next page", () -> show(page + 1));
    nav.addView(next);
    page = prefs.getInt("page:" + book.key, 0);
    Uri uri = Uri.parse(book.target);
    boolean pdf = book.name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf");
    try {
      pdf |= "application/pdf".equals(getContentResolver().getType(uri));
    } catch (RuntimeException ignored) {
    }
    if (!pdf) {
      fallback("Book cover");
      return;
    }
    try {
      bound = bindService(new Intent(this, BookRenderer.class), this, BIND_AUTO_CREATE);
    } catch (RuntimeException ignored) {
    }
    if (!bound) fallback("Preview unavailable");
  }

  private void fallback(String message) {
    ready = false;
    request++;
    status.setText(getString(R.string.open_external, message));
    status.setOnClickListener(v -> external());
    prev.setVisibility(View.GONE);
    next.setVisibility(View.GONE);
    markPage.setEnabled(true);
    markPage.setText(R.string.log_pages);
    markPage.setOnClickListener(
        v -> {
          EditText field = input("Pages read");
          field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
          field.setFilters(
              new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(5)});
          new AlertDialog.Builder(this)
              .setTitle("Add pages to today")
              .setView(field)
              .setPositiveButton(
                  "Add",
                  (dialog, n) -> {
                    try {
                      int pages = Integer.parseInt(field.getText().toString());
                      if (pages > 0) {
                        Progress.add(prefs, LocalDate.now(), 0, pages);
                        say("Added " + pages + " pages");
                      }
                    } catch (NumberFormatException e) {
                      say("Enter a page count.");
                    }
                  })
              .setNegativeButton("Cancel", null)
              .show();
        });
    TextView name = title(book.name, 26);
    name.setGravity(Gravity.CENTER);
    pad(name, 20, 24);
    root.addView(name, 2);
    Covers.preview(this, book, name, image);
  }

  void external() {
    Uri u = Uri.parse(book.target);
    try {
      String mime = getContentResolver().getType(u);
      startActivity(
          new Intent(Intent.ACTION_VIEW)
              .setDataAndType(u, mime == null ? "*/*" : mime)
              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    } catch (RuntimeException e) {
      say("No compatible reader, or the document has moved.");
    }
  }

  private void jump() {
    if (!ready) return;
    EditText number = input("Page 1–" + count);
    number.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
    new AlertDialog.Builder(this)
        .setTitle("Go to page")
        .setView(number)
        .setNegativeButton("Cancel", null)
        .setPositiveButton(
            "Go",
            (d, n) -> {
              try {
                int value = Integer.parseInt(number.getText().toString());
                if (value >= 1 && value <= count) {
                  show(value - 1);
                  return;
                }
              } catch (NumberFormatException ignored) {
              }
              say("Choose a page from 1 to " + count);
            })
        .show();
  }

  private void read() {
    if (!ready) return;
    boolean added = Progress.page(prefs, book.key, page, LocalDate.now());
    if (page + 1 < count) show(page + 1);
    else {
      say(added ? "Last page. Nicely done!" : "Already counted today.");
      finish();
    }
  }

  private void show(int target) {
    if (renderer == null || target < 0 || target >= count && count > 0) return;
    int serial = ++request;
    ready = false;
    status.setText(getString(R.string.opening_page, target + 1));
    prev.setEnabled(false);
    next.setEnabled(false);
    markPage.setEnabled(false);
    ResultReceiver result =
        new ResultReceiver(main) {
          @Override
          protected void onReceiveResult(int code, Bundle data) {
            if (serial != request || isFinishing() || isDestroyed()) return;
            Bitmap pageImage = data == null ? null : data.getParcelable("cover");
            if (pageImage == null) {
              fallback("Preview unavailable");
              return;
            }
            ready = true;
            page = data.getInt("page");
            count = data.getInt("count");
            prefs.edit().putInt("page:" + book.key, page).apply();
            image.setImageBitmap(pageImage);
            status.setText(getString(R.string.page_status, page + 1, count));
            prev.setEnabled(page > 0);
            next.setEnabled(page + 1 < count);
            markPage.setEnabled(true);
            prev.setAlpha(page > 0 ? 1f : .25f);
            next.setAlpha(page + 1 < count ? 1f : .25f);
            markPage.setText(page + 1 < count ? "Read & next" : "Read & finish");
          }
        };
    main.postDelayed(
        () -> {
          if (!ready && request == serial) result.send(0, null);
        },
        20000);
    new Thread(
            () -> {
              try (ParcelFileDescriptor file =
                  getContentResolver().openFileDescriptor(Uri.parse(book.target), "r")) {
                Covers.request(renderer, file, false, result, target);
              } catch (Exception e) {
                result.send(0, null);
              }
            })
        .start();
  }

  @Override
  public void onServiceConnected(ComponentName name, IBinder binder) {
    renderer = binder;
    show(page);
  }

  @Override
  public void onServiceDisconnected(ComponentName name) {
    renderer = null;
    if (!isDestroyed()) {
      say("Preview service stopped.");
      finish();
    }
  }

  @Override
  protected void onDestroy() {
    request++;
    main.removeCallbacksAndMessages(null);
    if (bound) unbindService(this);
    super.onDestroy();
  }
}
