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
    return "log:" + day + ":" + kind;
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
    String k = "read:" + id;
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

  private static final String[] LABEL = {"Pages read", "Words added", "Ink pages"};
  private static final int[] DEFAULT = {10, 150, 1};

  static int goal(SharedPreferences p, int k) {
    return p.getInt("goal" + k, DEFAULT[k]);
  }

  static void render(Home h, LinearLayout body) {
    boolean week = h.prefs.getBoolean("weekly", false);
    LocalDate now = LocalDate.now();
    int[] totals = totals(h.prefs, now, week);
    LinearLayout head = h.row();
    body.addView(head);
    h.grow(head, h.cap("MY PROGRESS"));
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
    head.addView(h.icon(R.drawable.add, "Log progress", () -> edit(h, false)));
    LinearLayout row = h.row();
    body.addView(row);
    for (int k = 0; k < 3; k++) {
      final int kind = k;
      if (k > 0) h.gap(row, h.width() < 520 ? 10 : 22);
      LinearLayout cell = h.col();
      h.grow(row, cell);
      int target = goal(h.prefs, k) * (week ? 7 : 1);
      LinearLayout numbers = h.row();
      cell.addView(numbers);
      TextView v = h.title("", h.width() < 520 ? 23 : 27);
      String value = String.valueOf(totals[k]);
      SpannableString line = new SpannableString(value + "  / " + target);
      line.setSpan(
          new android.text.style.RelativeSizeSpan(0.61f),
          value.length(),
          line.length(),
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      line.setSpan(
          new android.text.style.ForegroundColorSpan(Paper.GREY),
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
      bar.setBackgroundColor(0xffdedede);
      bar.setWeightSum(1);
      View fill = new View(h);
      fill.setBackgroundColor(h.accent());
      bar.addView(
          fill,
          new LinearLayout.LayoutParams(0, h.dp(4), Math.min(1f, totals[k] / (float) target)));
      cell.addView(bar);
      h.gap(cell, 6);
      h.click(cell, () -> edit(h, false), Paper.WHITE, false);
      cell.setContentDescription(
          LABEL[k] + ", " + totals[k] + " of " + target + ". Edit today's totals.");
    }
  }

  static void edit(Home h, boolean goals) {
    LocalDate now = LocalDate.now();
    LinearLayout form = h.col();
    h.pad(form, 22, 10);
    ScrollView sc = new ScrollView(h);
    sc.addView(form);
    EditText[] fields = new EditText[3];
    for (int k = 0; k < 3; k++) {
      LinearLayout line = h.row();
      form.addView(line);
      h.grow(line, h.label(LABEL[k], 17));
      EditText field = h.input("0");
      field.setInputType(InputType.TYPE_CLASS_NUMBER);
      field.setSelectAllOnFocus(true);
      field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(6)});
      field.setText(String.valueOf(goals ? goal(h.prefs, k) : value(h.prefs, now, k)));
      fields[k] = field;
      line.addView(field, h.dp(92), ViewGroup.LayoutParams.WRAP_CONTENT);
    }
    h.hint(
        form,
        goals
            ? "Weekly goals are seven times your daily goals. The week starts on Monday."
            : "Enter today’s totals, including other apps. Folio tracks marked PDF pages, growth in"
                + " text notes and ink pages edited. Each ink page counts once a day.");
    AlertDialog d =
        new AlertDialog.Builder(h)
            .setTitle(goals ? "Daily goals" : "Today’s progress")
            .setView(sc)
            .setNegativeButton("Cancel", null)
            .setNeutralButton(goals ? "Log today" : "Edit goals", (dlg, n) -> edit(h, !goals))
            .setPositiveButton("Save", null)
            .show();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              SharedPreferences.Editor change = h.prefs.edit();
              for (int k = 0; k < 3; k++) {
                int n;
                try {
                  n = Integer.parseInt(fields[k].getText().toString());
                } catch (NumberFormatException e) {
                  n = -1;
                }
                if (n < (goals ? 1 : 0)) {
                  fields[k].setError(goals ? "Enter at least 1" : "Enter a total");
                  return;
                }
                change.putInt(goals ? "goal" + k : key(now, k), n);
              }
              change.apply();
              d.dismiss();
              h.draw();
            });
  }
}
