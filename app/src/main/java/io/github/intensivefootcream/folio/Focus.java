package io.github.intensivefootcream.folio;

import static android.view.Gravity.*;
import static io.github.intensivefootcream.folio.R.drawable.*;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.time.LocalDate;

/** A quiet Home timer. No alarm, background service or notification permission. */
final class Focus {
  private final Home h;
  private final Handler main = new Handler(Looper.getMainLooper());

  Focus(Home home) {
    h = home;
  }

  void stopUpdates() {
    main.removeCallbacksAndMessages(null);
  }

  private String intention() {
    return LocalDate.now().toString().equals(h.prefs.getString("intentionDay", ""))
        ? h.prefs.getString("intention", "")
        : "";
  }

  void intentionRow(LinearLayout page) {
    if (!h.prefs.getBoolean("intentions", true)) return;
    LinearLayout row = h.row();
    page.addView(row);
    String s = intention();
    TextView name =
        h.button(
            s.isEmpty() ? "Set today’s intention" : s,
            pen,
            "Today's intention" + (s.isEmpty() ? "" : ", " + s),
            this::edit);
    name.setMaxLines(2);
    name.setEllipsize(TextUtils.TruncateAt.END);
    name.setGravity(START | CENTER_VERTICAL);
    h.pad(name, 0, 2);
    h.grow(row, name);
    TextView timer = h.button("Focus", focus, null, () -> start(null));
    timer.setTextColor(h.accent());
    row.addView(timer);
    h.rule(page, h.ruleColor);
  }

  private void edit() {
    EditText field = h.input("One thing for today");
    field.setText(intention());
    field.setSelection(field.length());
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(120)});
    LinearLayout form = h.col();
    h.pad(form, 22, 10);
    form.addView(field);
    new AlertDialog.Builder(h)
        .setTitle("Today’s intention")
        .setView(form)
        .setNeutralButton("Clear", (d, k) -> save(""))
        .setNegativeButton("Cancel", null)
        .setPositiveButton("Save", (d, k) -> save(field.getText().toString().trim()))
        .show();
  }

  private void save(String value) {
    h.prefs
        .edit()
        .putString("intention", value)
        .putString("intentionDay", LocalDate.now().toString())
        .apply();
    h.draw();
  }

  private int boot() {
    return Settings.Global.getInt(h.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
  }

  static long remaining(long end, long paused, long now) {
    return paused >= 0 ? paused : Math.max(0, end - now);
  }

  long left() {
    return remaining(
        h.prefs.getLong("focusEnd", 0),
        h.prefs.getLong("focusPaused", -1),
        SystemClock.elapsedRealtime());
  }

  private boolean exists() {
    if (!h.prefs.contains("focusEnd")) return false;
    if (h.prefs.getInt("focusBoot", -2) == boot()) return true;
    clear();
    return false;
  }

  void start(Item target) {
    if (exists()) {
      h.go(0);
      return;
    }
    String name = target == null ? intention() : target.name;
    if (name.isEmpty()) name = "Quiet time";
    final String title = name;
    h.choose(
        title,
        new String[] {"5 minutes", "15 minutes", "25 minutes", "45 minutes", "60 minutes"},
        n -> {
          int minutes = new int[] {5, 15, 25, 45, 60}[n];
          h.prefs
              .edit()
              .putLong("focusEnd", SystemClock.elapsedRealtime() + minutes * 60000L)
              .putString("focusTitle", title)
              .putInt("focusDuration", minutes)
              .putInt("focusBoot", boot())
              .putString("focusTarget", target == null ? "" : target.key)
              .remove("focusPaused")
              .apply();
          h.go(0);
          if (target != null && !target.kind.equals("Task")) h.open(target);
        });
  }

  private void clear() {
    stopUpdates();
    h.prefs
        .edit()
        .remove("focusEnd")
        .remove("focusPaused")
        .remove("focusTarget")
        .remove("focusTitle")
        .remove("focusDuration")
        .remove("focusBoot")
        .apply();
  }

  boolean render(LinearLayout page) {
    if (!exists()) return false;
    boolean paused = h.prefs.contains("focusPaused");
    long millis = left();
    boolean finished = millis == 0;
    LinearLayout content = h.col();
    content.setGravity(CENTER_HORIZONTAL);
    h.pad(content, Math.max(0, (h.width() - 760) / 2), Math.min(96, h.height() / 12));
    page.addView(content);
    content.addView(h.cap(finished ? "SESSION COMPLETE" : paused ? "FOCUS PAUSED" : "FOCUS"));
    h.gap(content, 16);
    TextView title = h.title(h.prefs.getString("focusTitle", ""), h.width() < 520 ? 27 : 34);
    title.setGravity(CENTER);
    title.setMaxLines(3);
    title.setEllipsize(TextUtils.TruncateAt.END);
    content.addView(title);
    h.gap(content, 24);
    TextView clock = h.title("", h.width() < 520 ? 66 : 92);
    content.addView(clock);
    content.addView(h.label(finished ? "minutes on the timer" : "minutes left", 18));
    h.gap(content, 26);
    if (finished) clock.setText(String.valueOf(h.prefs.getInt("focusDuration", 0)));
    else {
      Runnable update =
          new Runnable() {
            public void run() {
              long ms = left();
              if (ms == 0) {
                h.draw();
                return;
              }
              clock.setText(String.valueOf((ms + 59999) / 60000));
              if (!paused) main.postDelayed(this, (ms - 1) % 60000 + 1);
            }
          };
      update.run();
    }
    Item target = Item.read(h.prefs, h.prefs.getString("focusTarget", ""));
    if (target != null && !target.kind.equals("Task")) {
      content.addView(
          h.action(
              target.note() ? "Return to note" : "Return to book",
              target.note() ? pen : books,
              () -> h.open(target),
              true));
    } else if (target != null && !target.done) {
      content.addView(
          h.action(
              "Complete task",
              done,
              () -> {
                clear();
                h.open(target);
              },
              true));
    } else if (!finished) {
      LinearLayout tools = h.row();
      content.addView(tools);
      tools.addView(h.button("Library", books, null, () -> h.go(2)));
      h.gap(tools, 14);
      tools.addView(h.button("Notes", notes, null, () -> h.go(1)));
    }
    h.gap(content, 12);
    LinearLayout bar = h.row();
    content.addView(bar);
    if (!finished) {
      bar.addView(
          h.action(
              paused ? "Resume" : "Pause",
              0,
              () -> {
                if (left() == 0) {
                  h.draw();
                  return;
                }
                SharedPreferences.Editor change = h.prefs.edit();
                if (paused)
                  change
                      .putLong("focusEnd", SystemClock.elapsedRealtime() + left())
                      .remove("focusPaused");
                else change.putLong("focusPaused", left());
                change.apply();
                h.draw();
              },
              false));
      h.gap(bar, 12);
    }
    bar.addView(
        h.button(
            finished ? "Back to Today" : "End focus",
            0,
            null,
            () -> {
              clear();
              h.draw();
            }));
    return true;
  }
}
