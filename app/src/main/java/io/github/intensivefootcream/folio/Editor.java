package io.github.intensivefootcream.folio;

import static android.view.Gravity.*;
import static io.github.intensivefootcream.folio.R.drawable.*;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.util.AtomicFile;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class Editor extends Paper {
  private Item item;
  private EditText name, text;
  private InkPage ink;
  private AtomicFile file;
  private boolean ready;
  private int previousWords;
  private boolean inkTouched;
  private final Handler timer = new Handler(Looper.getMainLooper());
  private final Runnable checkpoint = () -> save();

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    item = Item.read(prefs, getIntent().getStringExtra("key"));
    if (item == null || !item.note()) {
      finish();
      return;
    }
    file = new AtomicFile(getFileStreamPath(item.key));
    LinearLayout bar = row();
    root.addView(bar);
    bar.addView(
        icon(
            back,
            "Save and return",
            () -> {
              if (save()) finish();
            }));
    name = input("Title");
    name.setText(item.name);
    name.setTypeface(font(true));
    grow(bar, name);
    bar.addView(icon(export, "Export a copy", this::exportNote));
    rule(root, inkColor);
    boolean handwritten = item.kind.equals("Ink");
    try {
      if (handwritten) {
        ink =
            new InkPage(
                this,
                () -> {
                  inkTouched = true;
                  changed();
                });
        ink.template(prefs.getInt("template:" + item.key, 0));
        if (file.getBaseFile().exists())
          try (DataInputStream d = new DataInputStream(new BufferedInputStream(file.openRead()))) {
            ink.load(d);
          }
        LinearLayout tools = row();
        root.addView(tools);
        TextView mode = button("Pen", pen, null, () -> {});
        click(
            mode,
            () -> {
              ink.eraser = !ink.eraser;
              mode.setText(ink.eraser ? "Eraser" : "Pen");
              mode.setCompoundDrawablesWithIntrinsicBounds(ink.eraser ? erase : pen, 0, 0, 0);
            },
            paperColor,
            false);
        tools.addView(mode);
        tools.addView(icon(undo, "Undo", () -> ink.undo()));
        tools.addView(icon(redo, "Redo", () -> ink.redo()));
        grow(tools, new Space(this));
        TextView stylus =
            button(prefs.getBoolean("stylus", false) ? "Pen only" : "Touch", 0, null, () -> {});
        ink.stylus = prefs.getBoolean("stylus", false);
        click(
            stylus,
            () -> {
              ink.stylus = !ink.stylus;
              prefs.edit().putBoolean("stylus", ink.stylus).apply();
              stylus.setText(ink.stylus ? "Pen only" : "Touch");
              say(
                  ink.stylus
                      ? "Finger drawing off. Use a stylus."
                      : "Fingers and stylus can draw.");
            },
            paperColor,
            false);
        tools.addView(stylus);
        tools.addView(
            icon(
                agenda,
                "Page template",
                () ->
                    choose(
                        "Page template",
                        InkPage.TEMPLATES,
                        idx -> {
                          ink.template(idx);
                          prefs.edit().putInt("template:" + item.key, idx).apply();
                        })));
        rule(root, ruleColor);
        grow(root, ink);
        ink.setFocusableInTouchMode(true);
        ink.requestFocus();
      } else {
        text = new EditText(this);
        text.setTypeface(font(false));
        text.setTextColor(inkColor);
        text.setHintTextColor(secondaryColor);
        text.setTextSize(20);
        text.setGravity(TOP | START);
        text.setBackground(null);
        text.setHint("Start writing…");
        text.setLineSpacing(dp(6), 1);
        pad(text, width() > 600 ? 40 : 18, 22);
        if (file.getBaseFile().exists())
          text.setText(new String(file.readFully(), StandardCharsets.UTF_8));
        grow(root, text);
        text.requestFocus();
        text.setSelection(text.length());
      }
    } catch (IOException e) {
      say("Could not load this page. The saved copy was left untouched.");
      finish();
      return;
    }
    if (text != null) previousWords = Progress.count(text.getText());
    ready = true;
    android.text.TextWatcher watcher =
        new android.text.TextWatcher() {
          public void onTextChanged(CharSequence s, int start, int before, int count) {
            changed();
          }

          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          public void afterTextChanged(android.text.Editable s) {}
        };
    name.addTextChangedListener(watcher);
    if (text != null) text.addTextChangedListener(watcher);
  }

  private void changed() {
    timer.removeCallbacks(checkpoint);
    timer.postDelayed(checkpoint, 1200);
  }

  @Override
  public void onBackPressed() {
    if (save()) finish();
  }

  @Override
  protected void onPause() {
    save();
    super.onPause();
  }

  private boolean save() {
    timer.removeCallbacks(checkpoint);
    if (!ready) return false;
    FileOutputStream out = null;
    try {
      out = file.startWrite();
      if (ink == null) out.write(text.getText().toString().getBytes(StandardCharsets.UTF_8));
      else {
        DataOutputStream d = new DataOutputStream(new BufferedOutputStream(out));
        ink.write(d);
        d.flush();
      }
      file.finishWrite(out);
      if (ink == null) {
        int count = Progress.count(text.getText());
        Progress.words(prefs, item.key, java.time.LocalDate.now(), previousWords, count);
        previousWords = count;
      } else if (inkTouched && ink.hasInk()) {
        Progress.ink(prefs, item.key, java.time.LocalDate.now());
        inkTouched = false;
      }
      String value = name.getText().toString().trim();
      if (!value.isEmpty()) item.name = value;
      item.save(prefs);
      return true;
    } catch (IOException ex) {
      if (out != null) file.failWrite(out);
      say("Cannot save. Check free space or export a copy.");
      return false;
    }
  }

  private void exportNote() {
    hideKeys();
    save();
    Intent i =
        new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(ink == null ? "text/plain" : "image/png")
            .putExtra(Intent.EXTRA_TITLE, item.name + (ink == null ? ".txt" : ".png"));
    try {
      startActivityForResult(i, 50);
    } catch (RuntimeException e) {
      say("No document provider available.");
    }
  }

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (!ready || request != 50 || result != RESULT_OK || data == null || data.getData() == null)
      return;
    try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
      if (out == null) throw new IOException();
      if (ink == null) out.write(text.getText().toString().getBytes(StandardCharsets.UTF_8));
      else ink.export(out);
    } catch (IOException | RuntimeException e) {
      say("Export failed. Try another location.");
      return;
    }
    say("Copy saved.");
  }
}
