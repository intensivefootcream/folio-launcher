package io.github.intensivefootcream.folio;

import android.app.*;
import android.content.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import java.util.regex.*;

/** Small local day buckets. No document text, titles or provider credentials. */
final class Progress {
  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:['’\\-][\\p{L}\\p{N}]+)*");

  static int count(CharSequence value) {
    Matcher m = WORD.matcher(value);
    int count = 0;
    while (m.find()) count++;
    return count;
  }

  static String key(LocalDate day, int kind) {
    return "measured:" + day + ":" + kind;
  }

  static int value(SharedPreferences p, LocalDate day, int kind) {
    return p.getInt(key(day, kind), 0);
  }

  static void add(SharedPreferences p, LocalDate d, int kind, int amount) {
    p.edit().putInt(key(d, kind), Math.max(0, value(p, d, kind) + amount)).apply();
  }

  // Track a high-water mark to exclude repeated saves, reopening and undo/redo.
  static void words(SharedPreferences p, String id, LocalDate day, int before, int after) {
    String key = "high:" + id;
    int high =
        p.getString(key + ":day", "").equals(day.toString()) ? p.getInt(key, before) : before;
    if (after > high) add(p, day, 1, after - high);
    p.edit().putString(key + ":day", day.toString()).putInt(key, Math.max(high, after)).apply();
  }

  static void ink(SharedPreferences p, String id, LocalDate day) {
    if (day.toString().equals(p.getString("ink:" + id, ""))) return;
    add(p, day, 2, 1);
    p.edit().putString("ink:" + id, day.toString()).apply();
  }

  static boolean page(SharedPreferences p, String id, int number, LocalDate day) {
    String k = "viewed:" + id;
    Set<String> read =
        day.toString().equals(p.getString(k + ":day", ""))
            ? new HashSet<>(p.getStringSet(k, Collections.emptySet()))
            : new HashSet<>();
    if (!read.add(String.valueOf(number))) return false;
    add(p, day, 0, 1);
    p.edit().putStringSet(k, read).putString(k + ":day", day.toString()).apply();
    return true;
  }

  static int[] totals(SharedPreferences p, LocalDate day, boolean week) {
    int[] total = new int[3];
    for (LocalDate d = week ? Agenda.monday(day) : day; !d.isAfter(day); d = d.plusDays(1))
      for (int k = 0; k < 3; k++) total[k] += value(p, d, k);
    return total;
  }

  private static final String[] LABEL = {
    "PDF pages", "Words added", "Ink pages", "Reader apps", "Writing apps"
  };
  private static final int[] DEFAULT = {10, 150, 1, 30, 20};

  static int goal(SharedPreferences p, int k) {
    return p.getInt("goal" + k, DEFAULT[k]);
  }

  private static final java.util.concurrent.ExecutorService worker =
      java.util.concurrent.Executors.newSingleThreadExecutor();

  static void render(Home h, LinearLayout body) {
    if (!h.prefs.getBoolean("progressVisible", true)) return;
    LinearLayout panel = h.col();
    body.addView(panel);
    boolean week = h.prefs.getBoolean("weekly", false);
    LocalDate now = LocalDate.now();
    int[] totals = totals(h.prefs, now, week);
    boolean previous = !week && Arrays.stream(totals(h.prefs, now, true)).sum() > 0;
    boolean time = AppTime.hasApps(h.prefs) && AppTime.allowed(h);
    boolean neo = h.prefs.getBoolean("neo", false);
    if (!time && h.prefs.contains("appWeek")) {
      SharedPreferences.Editor cleanup = h.prefs.edit();
      AppTime.clear(cleanup);
      cleanup.apply();
    }
    show(h, panel, totals, week, previous, null, null);
    if (!time && !neo) return;
    Context c = h.getApplicationContext();
    SharedPreferences p = h.prefs;
    worker.execute(
        () -> {
          if (h.isDestroyed()) return;
          AppTime usage = time ? AppTime.read(c, p) : null;
          NeoReader book = neo ? NeoReader.read(c) : null;
          h.runOnUiThread(
              () -> {
                if (h.isFinishing()
                    || h.isDestroyed()
                    || !panel.isAttachedToWindow()
                    || !now.equals(LocalDate.now())) return;
                AppTime live = usage != null && AppTime.allowed(h) ? usage : null;
                if (live != null) live.merge(p);
                show(h, panel, totals, week, previous, live, book);
              });
        });
  }

  private static void show(
      Home h,
      LinearLayout body,
      int[] totals,
      boolean week,
      boolean previous,
      AppTime usage,
      NeoReader book) {
    body.removeAllViews();
    List<Integer> metrics = new ArrayList<>();
    if (usage != null)
      for (int k = 0; k < 2; k++) {
        if (usage.millis(k, week) > 0) metrics.add(k + 3);
        if (usage.millis(k, true) > 0) previous = true;
      }
    for (int k = 0; k < 3; k++) if (totals[k] > 0) metrics.add(k);
    if (metrics.isEmpty() && !previous && book == null) return;
    LinearLayout head = h.row();
    body.addView(head);
    h.grow(head, h.cap("MY PROGRESS"));
    if (!metrics.isEmpty() || previous) {
      TextView range =
          h.button(
              week ? "This week" : "Today",
              0,
              "Switch day or week",
              () -> {
                h.prefs.edit().putBoolean("weekly", !week).apply();
                h.draw();
              });
      range.setTextColor(h.accent());
      head.addView(range);
    }
    head.addView(h.icon(R.drawable.settings, "Automatic progress", () -> settings(h)));
    if (metrics.isEmpty() && previous) h.hint(body, "No activity today. Tap Today for this week.");
    LinearLayout row = null;
    int columns = h.width() < 430 ? 2 : 3;
    if (metrics.size() == 4) columns = 2;
    for (int i = 0; i < metrics.size(); i++) {
      int k = metrics.get(i);
      if (i % columns == 0) {
        row = h.row();
        body.addView(row);
      } else h.gap(row, h.width() < 520 ? 10 : 22);
      LinearLayout cell = h.col();
      h.grow(row, cell);
      int target = goal(h.prefs, k) * (week ? 7 : 1);
      long elapsed = k >= 3 ? usage.millis(k - 3, week) : 0;
      float amount = k < 3 ? totals[k] : elapsed / 60000f;
      String value =
          k < 3
              ? String.valueOf(totals[k])
              : elapsed < 60000 ? "<1 min" : (elapsed / 60000) + " min";
      LinearLayout numbers = h.row();
      cell.addView(numbers);
      TextView v = h.title("", h.width() < 520 ? 23 : 27);
      SpannableString line = new SpannableString(value + "  / " + target);
      line.setSpan(
          new android.text.style.RelativeSizeSpan(0.61f),
          value.length(),
          line.length(),
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      line.setSpan(
          new android.text.style.ForegroundColorSpan(h.secondaryColor),
          value.length(),
          line.length(),
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      v.setText(line);
      v.setMaxLines(1);
      v.setAutoSizeTextTypeUniformWithConfiguration(
          12, h.width() < 520 ? 23 : 27, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
      numbers.addView(v, new LinearLayout.LayoutParams(0, h.dp(39), 1));
      TextView label = h.label(LABEL[k], h.width() < 520 ? 13 : 16);
      cell.addView(label);
      h.gap(cell, 10);
      LinearLayout bar = h.row();
      bar.setBackgroundColor(h.dark ? 0xff393939 : 0xffdedede);
      bar.setWeightSum(1);
      View fill = new View(h);
      fill.setBackgroundColor(h.accent());
      bar.addView(fill, new LinearLayout.LayoutParams(0, h.dp(4), Math.min(1f, amount / target)));
      cell.addView(bar);
      h.gap(cell, 6);
      h.click(cell, () -> settings(h), h.paperColor, false);
      cell.setContentDescription(
          LABEL[k]
              + ", "
              + value
              + " of "
              + target
              + (k >= 3 ? " minutes" : "")
              + ". Progress settings.");
    }
    if (book != null) {
      LinearLayout last = h.row();
      body.addView(last);
      h.grow(last, h.label("NeoReader · Last book", 15));
      last.addView(
          h.button(
              book.page
                  + " / "
                  + book.total
                  + "    "
                  + Math.round(100f * book.page / book.total)
                  + "%",
              0,
              "Latest NeoReader position",
              () -> settings(h)));
    }
  }

  static void settings(Home h) {
    SharedPreferences p = h.prefs;
    boolean visible = p.getBoolean("progressVisible", true), neo = p.getBoolean("neo", false);
    List<String> options =
        new ArrayList<>(
            Arrays.asList(
                "Show on Today  ·  " + (visible ? "On" : "Off"),
                "Daily goals",
                "Reading apps  ·  " + AppTime.selected(p, 0).size(),
                "Writing apps  ·  " + AppTime.selected(p, 1).size(),
                "Usage access  ·  " + (AppTime.allowed(h) ? "Allowed" : "Off"),
                "How it works"));
    if (neo || NeoReader.supported(h))
      options.add("NeoReader position  ·  " + (neo ? "On" : "Off"));
    h.choose(
        "Automatic progress",
        options.toArray(new String[0]),
        n -> {
          if (n == 0) {
            p.edit().putBoolean("progressVisible", !visible).apply();
            h.draw();
          }
          if (n == 1) goals(h);
          if (n == 2 || n == 3) AppTime.pick(h, n - 2);
          if (n == 4) AppTime.access(h);
          if (n == 5)
            new AlertDialog.Builder(h)
                .setTitle("Automatic progress")
                .setMessage(
                    "Today shows activity only when there’s something to report. Folio counts"
                        + " distinct PDF pages visible for 10 seconds, new words saved and ink"
                        + " pages edited each day.\n\n"
                        + "For other apps, choose Reading apps or Writing apps and allow usage"
                        + " access. Time is approximate and includes idle time in the foreground."
                        + " Android may have only a few days of history. App time and native book"
                        + " positions never go to AI.\n\n"
                        + "If BOOX makes it available, enable NeoReader position to see the last"
                        + " book’s saved page. It is separate from pages viewed.")
                .setPositiveButton("OK", (d, i) -> settings(h))
                .show();
          if (n == 6) {
            if (neo) {
              p.edit().remove("neo").apply();
              h.draw();
            } else
              new AlertDialog.Builder(h)
                  .setTitle("Show NeoReader position?")
                  .setMessage(
                      "When you return to Today, check the BOOX library for the latest saved page"
                          + " and total. Folio requests only progress, status and last access time."
                          + " Nothing is written to BOOX or saved by Folio.")
                  .setNegativeButton("Cancel", null)
                  .setPositiveButton(
                      "Enable",
                      (d, i) -> {
                        p.edit().putBoolean("neo", true).apply();
                        h.draw();
                        worker.execute(
                            () -> {
                              NeoReader last = NeoReader.read(h.getApplicationContext());
                              h.runOnUiThread(
                                  () -> {
                                    if (!h.isDestroyed() && p.getBoolean("neo", false))
                                      h.say(
                                          last == null
                                              ? "No readable position yet. The firmware may"
                                                  + " restrict access."
                                              : "NeoReader position available.");
                                  });
                            });
                      })
                  .show();
          }
        });
  }

  private static void goals(Home h) {

    LinearLayout form = h.col();
    h.pad(form, 22, 10);
    ScrollView sc = new ScrollView(h);
    sc.addView(form);
    EditText[] fields = new EditText[5];
    for (int k = 0; k < 5; k++) {
      LinearLayout line = h.row();
      form.addView(line);
      h.grow(line, h.label(LABEL[k] + (k >= 3 ? " (min)" : ""), 17));
      EditText field = h.input("0");
      field.setInputType(InputType.TYPE_CLASS_NUMBER);
      field.setSelectAllOnFocus(true);
      field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(6)});
      field.setText(String.valueOf(goal(h.prefs, k)));
      fields[k] = field;
      line.addView(field, h.dp(92), ViewGroup.LayoutParams.WRAP_CONTENT);
    }
    h.hint(
        form,
        "Weekly goals are seven times your daily goals. The week starts on Monday. Only recorded"
            + " activity appears on Today.");
    AlertDialog d =
        new AlertDialog.Builder(h)
            .setTitle("Daily goals")
            .setView(sc)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .show();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              SharedPreferences.Editor change = h.prefs.edit();
              for (int k = 0; k < 5; k++) {
                int n;
                try {
                  n = Integer.parseInt(fields[k].getText().toString());
                } catch (NumberFormatException e) {
                  n = -1;
                }
                if (n < 1) {
                  fields[k].setError("Enter at least 1");
                  return;
                }
                change.putInt("goal" + k, n);
              }
              change.apply();
              d.dismiss();
              h.draw();
            });
  }
}
