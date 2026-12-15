package io.github.intensivefootcream.folio;

import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.folio.Landscape.ART;
import static io.github.intensivefootcream.folio.Paper.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.util.AtomicFile;
import android.view.Gravity;
import android.widget.*;
import java.io.*;

final class Appearance {
  private final Home h;
  private Bitmap image;

  Appearance(Home home) {
    h = home;
  }

  private AtomicFile file() {
    return new AtomicFile(h.getFileStreamPath("header.png"));
  }

  private int style() {
    return h.prefs.getInt("art", 0);
  }

  void header(LinearLayout hero, boolean small) {
    int art = style();
    if (art == 6) return;
    if (art == 7 && image == null)
      try (InputStream in = file().openRead()) {
        image = BitmapFactory.decodeStream(in);
      } catch (IOException ignored) {
      }
    Landscape preview = new Landscape(h, art, image);
    preview.setContentDescription("Change illustration");
    preview.setOnClickListener(v -> gallery());
    hero.addView(preview, new LinearLayout.LayoutParams(0, h.dp(small ? 74 : 112), 1));
  }

  private void set(String key, int n) {
    h.prefs.edit().putInt(key, n).apply();
    h.draw();
  }

  void settings() {
    h.option(
        "Theme  ·  " + THEMES[h.prefs.getInt("theme", 0)],
        () ->
            h.choose(
                "Theme",
                THEMES,
                n -> {
                  if (n != h.prefs.getInt("theme", 0)) {
                    h.prefs.edit().putInt("theme", n).apply();
                    h.recreate();
                  }
                }));
    setting("Colour", "palette", PALETTES);
    h.option("Typeface  ·  " + FONTS[h.prefs.getInt("face", 7)], this::fonts);
    h.option("Illustration  ·  " + ART[style()], this::gallery);
  }

  private void setting(String label, String key, String[] options) {
    h.option(
        label + "  ·  " + options[h.prefs.getInt(key, 0)],
        () -> h.choose(label, options, n -> set(key, n)));
  }

  private void fonts() {
    ScrollView sc = new ScrollView(h);
    LinearLayout list = h.col();
    sc.addView(list);
    AlertDialog dialog =
        new AlertDialog.Builder(h)
            .setTitle("Typeface")
            .setView(sc)
            .setNegativeButton("Cancel", null)
            .create();
    int current = h.prefs.getInt("face", 7);
    for (int index : new int[] {7, 5, 6, 0, 1, 2, 3, 4}) {
      LinearLayout example = h.col();
      h.pad(example, 24, 12);
      TextView title = h.title((index == current ? "✓  " : "") + FONTS[index], 21);
      title.setTypeface(h.fontFor(index, true));
      TextView body = h.label("One more page before bed.", 16);
      body.setTypeface(h.fontFor(index, false));
      example.addView(title);
      h.gap(example, 4);
      example.addView(body);
      list.addView(example);
      h.rule(list, h.ruleColor);
      h.click(
          example,
          () -> {
            dialog.dismiss();
            set("face", index);
          },
          h.paperColor,
          false);
    }
    dialog.show();
  }

  private void gallery() {
    ScrollView scroll = new ScrollView(h);
    LinearLayout content = h.col();
    scroll.addView(content);
    h.pad(content, 16, 8);
    AlertDialog d =
        new AlertDialog.Builder(h)
            .setTitle("Today illustration")
            .setView(scroll)
            .setNegativeButton("Cancel", null)
            .create();
    for (int r = 0; r < 3; r++) {
      LinearLayout line = h.row();
      content.addView(line);
      for (int c = 0; c < 2; c++) {
        final int n = r * 2 + c;
        LinearLayout cell = h.col();
        h.pad(cell, 6, 6);
        h.grow(line, cell);
        Landscape art = new Landscape(h, n, null);
        cell.addView(art, MATCH_PARENT, h.dp(75));
        TextView name = h.label(ART[n], 15);
        name.setGravity(Gravity.CENTER);
        cell.addView(name);
        h.click(
            cell,
            () -> {
              d.dismiss();
              set("art", n);
            },
            h.paperColor,
            style() == n);
        if (c == 0) h.gap(line, 6);
      }
      h.gap(content, 6);
    }
    content.addView(
        h.button(
            "No illustration",
            0,
            null,
            () -> {
              d.dismiss();
              set("art", 6);
            }));
    h.rule(content, h.ruleColor);
    h.hint(
        content,
        "Use 1040 × 432 px (65∶27). PNG, JPEG or WebP up to 32 megapixels. White or transparent"
            + " background and strong lines work best. Images fit without cropping.");
    content.addView(
        h.action(
            "Choose my image",
            R.drawable.folder,
            () -> {
              d.dismiss();
              try {
                h.startActivityForResult(
                    new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("image/*")
                        .putExtra(
                            Intent.EXTRA_MIME_TYPES,
                            new String[] {"image/png", "image/jpeg", "image/webp"}),
                    43);
              } catch (RuntimeException e) {
                h.say("No document picker is available.");
              }
            },
            true));
    if (file().getBaseFile().exists()) {
      if (style() != 7)
        content.addView(
            h.button(
                "Use saved image",
                0,
                null,
                () -> {
                  d.dismiss();
                  set("art", 7);
                }));
      content.addView(
          h.button(
              "Remove saved image",
              0,
              null,
              () -> {
                d.dismiss();
                file().delete();
                image = null;
                set("art", style() == 7 ? 0 : style());
              }));
    }
    d.show();
  }

  void load(Uri uri) {
    if (uri == null || !"content".equals(uri.getScheme())) return;
    new Thread(
            () -> {
              AtomicFile f = file();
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
                          double ratio = Math.min(1, Math.min(1040.0 / w, 432.0 / height));
                          decoder.setTargetSize(
                              Math.max(1, (int) Math.round(w * ratio)),
                              Math.max(1, (int) Math.round(height * ratio)));
                        });
                stream = f.startWrite();
                if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new IOException();
                f.finishWrite(stream);
                h.runOnUiThread(
                    () -> {
                      image = bmp;
                      set("art", 7);
                      h.say("Illustration saved on this device.");
                    });
              } catch (IOException | RuntimeException e) {
                if (stream != null) f.failWrite(stream);
                h.runOnUiThread(
                    () -> h.say("Choose a readable PNG, JPEG or WebP up to 32 megapixels."));
              }
            })
        .start();
  }
}
