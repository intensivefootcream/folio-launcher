package io.github.intensivefootcream.folio;

import static io.github.intensivefootcream.folio.NativeApps.Shortcut.*;
import static io.github.intensivefootcream.folio.R.drawable.*;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Events;
import android.view.Gravity;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class Planner {
  static final Comparator<Item> ORDER =
      Comparator.comparing((Item i) -> i.done).thenComparing(i -> i.due.isEmpty() ? "~" : i.due);
  static final String[] KIND = {"Events & tasks", "Events only", "Tasks only"};
  static final String[] MAIL_FILTER = {"All saved", "Needs a task", "Open tasks", "Completed"};
  private final Home h;
  private LocalDate focus;
  private int type, mailFilter;
  private boolean week;
  private String search = "";
  private List<Item> items;
  private LinearLayout body;

  Planner(Home home) {
    h = home;
  }

  void show(LinearLayout page, List<Item> data, boolean calendar) {
    body = page;
    items = data;
    h.gap(body, 16);
    if (calendar) calendar();
    else email();
  }

  private void controls(String a, Runnable first, String b, Runnable second) {
    LinearLayout row = h.row();
    body.addView(row);
    h.grow(row, h.action(a, 0, first, true));
    h.gap(row, 10);
    h.grow(row, h.action(b, 0, second, false));
  }

  private ComponentName target(boolean calendar) {
    return ComponentName.unflattenFromString(
        h.prefs.getString((calendar ? CALENDAR : MAIL).key, "Auto"));
  }

  private void openApp(boolean calendar) {
    ComponentName app = target(calendar);
    if (app != null) {
      h.startApp(app.flattenToString());
      return;
    }
    try {
      h.startActivity(
          Intent.makeMainSelectorActivity(
              Intent.ACTION_MAIN,
              calendar ? Intent.CATEGORY_APP_CALENDAR : Intent.CATEGORY_APP_EMAIL));
    } catch (RuntimeException missing) {
      if (calendar)
        h.launch(
            new Intent(
                Intent.ACTION_VIEW,
                CalendarContract.CONTENT_URI
                    .buildUpon()
                    .appendPath("time")
                    .appendPath(
                        String.valueOf(Agenda.start(focus == null ? LocalDate.now() : focus)))
                    .build()));
      else h.say("Choose your email app in Settings → Native apps.");
    }
  }

  private void send(Intent intent, boolean calendar) {
    ComponentName app = target(calendar);
    if (app != null) intent.setPackage(app.getPackageName());
    try {
      h.startActivity(intent);
    } catch (RuntimeException missing) {
      h.say("No compatible app for this action. Check Settings → Native apps.");
    }
  }

  void insert(String name, LocalDate day) {
    long time = day.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    send(
        new Intent(Intent.ACTION_INSERT, Events.CONTENT_URI)
            .putExtra(Events.TITLE, name)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, time)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, time + 3600000),
        true);
  }

  void date(Item i) {
    LocalDate d = i.due.isEmpty() ? LocalDate.now() : LocalDate.parse(i.due);
    new DatePickerDialog(
            h,
            (v, y, m, day) -> {
              i.due = LocalDate.of(y, m + 1, day).toString();
              i.save(h.prefs);
              h.draw();
            },
            d.getYear(),
            d.getMonthValue() - 1,
            d.getDayOfMonth())
        .show();
  }

  private void task(String title, String source, LocalDate day) {
    h.edit(
        "Add task",
        title,
        s -> {
          Item item = new Item("Task", s);
          item.source = source;
          item.due = day.toString();
          item.save(h.prefs);
          h.draw();
          h.say("Task added for " + day);
        });
  }

  private Item linked(String source) {
    for (Item i : items) if (i.kind.equals("Task") && i.source.equals(source)) return i;
    return null;
  }

  private void event(Agenda.Event e) {
    Item t = linked(e.source());
    h.choose(
        e.title,
        new String[] {
          "Open in calendar", t == null ? "Add task" : t.done ? "Reopen task" : "Complete task"
        },
        n -> {
          if (n == 0)
            send(
                new Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(Events.CONTENT_URI, e.id))
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, e.begin)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, e.end),
                true);
          else if (t == null) task(e.title, e.source(), e.day);
          else h.open(t);
        });
  }

  private void toggle() {
    if (Agenda.enabled(h)) {
      h.prefs.edit().putBoolean("readEvents", false).remove("calendarId").apply();
      h.draw();
      return;
    }
    h.requestPermissions(new String[] {Manifest.permission.READ_CALENDAR}, 88);
  }

  private void calendar() {
    LocalDate d = focus == null ? LocalDate.now() : focus;
    LocalDate from = week ? Agenda.monday(d) : d, until = from.plusDays(week ? 7 : 1);
    controls("Open calendar", () -> openApp(true), "New event", () -> insert("", d));
    LinearLayout nav = h.row();
    h.gap(body, 14);
    body.addView(nav);
    nav.addView(
        h.icon(
            left,
            "Previous",
            () -> {
              focus = d.minusDays(week ? 7 : 1);
              h.draw();
            }));
    String title =
        week
            ? from.format(DateTimeFormatter.ofPattern("d MMM"))
                + " – "
                + until.minusDays(1).format(DateTimeFormatter.ofPattern("d MMM yyyy"))
            : d.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"));
    h.grow(
        nav,
        h.button(
            title,
            0,
            "Choose date, " + title,
            () ->
                new DatePickerDialog(
                        h,
                        (v, y, m, day) -> {
                          focus = LocalDate.of(y, m + 1, day);
                          h.draw();
                        },
                        d.getYear(),
                        d.getMonthValue() - 1,
                        d.getDayOfMonth())
                    .show()));
    nav.addView(
        h.icon(
            right,
            "Next",
            () -> {
              focus = d.plusDays(week ? 7 : 1);
              h.draw();
            }));
    LinearLayout filters = h.row();
    body.addView(filters);
    filters.addView(
        h.button(
            "Today",
            0,
            null,
            () -> {
              focus = null;
              week = false;
              h.draw();
            }));
    filters.addView(
        h.button(
            week ? "Week" : "Day",
            0,
            null,
            () -> {
              week = !week;
              h.draw();
            }));
    h.grow(
        filters,
        h.button(
            KIND[type],
            0,
            null,
            () ->
                h.choose(
                    "Show",
                    KIND,
                    k -> {
                      type = k;
                      h.draw();
                    })));
    h.rule(body, Paper.RULE);
    h.option(
        "Add task  ·  " + d.format(DateTimeFormatter.ofPattern("d MMM")), () -> task("", "", d));
    if (!Agenda.enabled(h)) {
      h.hint(
          body,
          "Dated tasks appear here. Connect Android Calendar to include events from visible"
              + " calendars. Access is read-only.");
      body.addView(h.action("Connect calendars", agenda, this::toggle, false));
      render(from, until, new Agenda());
      return;
    }
    if (type == 2) {
      render(from, until, new Agenda());
      return;
    }
    LinearLayout page = body;
    TextView busy = h.label("Reading calendar…", 16);
    body.addView(busy);
    Agenda.load(
        h,
        from,
        until,
        data -> {
          if (page != body || !page.isAttachedToWindow()) return;
          page.removeView(busy);
          long id = h.prefs.getLong("calendarId", -1);
          LinearLayout bar = h.row();
          body.addView(bar);
          h.grow(
              bar,
              h.button(
                  id == -1
                      ? "All visible calendars"
                      : data.calendars.getOrDefault(id, "Choose calendar"),
                  agenda,
                  null,
                  () -> {
                    List<Long> ids = new ArrayList<>(data.calendars.keySet());
                    ids.add(0, -1L);
                    List<String> names = new ArrayList<>(data.calendars.values());
                    names.add(0, "All visible calendars");
                    h.choose(
                        "Calendar source",
                        names.toArray(new String[0]),
                        k -> {
                          h.prefs.edit().putLong("calendarId", ids.get(k)).apply();
                          h.draw();
                        });
                  }));
          bar.addView(h.button("Disconnect", 0, null, this::toggle));
          if (data.unavailable) h.hint(body, "Calendar data is unavailable on this device.");
          else if (data.calendars.isEmpty())
            h.hint(body, "No visible calendars. Check sync in your calendar app.");
          if (data.truncated) h.hint(body, "Showing the first 300 events.");
          render(from, until, data);
        });
  }

  private void heading(String name) {
    h.gap(body, 22);
    body.addView(h.cap(name.toUpperCase(Locale.ROOT)));
    h.gap(body, 9);
    h.rule(body, h.accent());
  }

  private void render(LocalDate from, LocalDate until, Agenda data) {
    boolean any = false;
    for (LocalDate day = from; day.isBefore(until); day = day.plusDays(1)) {
      boolean started = false;
      String label = day.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"));
      for (Agenda.Event e : data.events)
        if (e.day.equals(day)) {
          if (!started) {
            heading(label);
            started = true;
          }
          String text =
              e.when + "   ·   " + e.title + (linked(e.source()) == null ? "" : "   ·   Task");
          TextView row = h.button(text, agenda, null, () -> event(e));
          row.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
          row.setMaxLines(3);
          body.addView(row);
          h.rule(body, Paper.RULE);
        }
      if (type != 1)
        for (Item i : items)
          if (i.kind.equals("Task") && i.due.equals(day.toString())) {
            if (!started) {
              heading(label);
              started = true;
            }
            h.entry(body, i);
          }
      any |= started;
    }
    if (!any) h.hint(body, "Nothing scheduled in this view.");
  }

  private void email() {
    controls(
        "Open email",
        () -> openApp(false),
        "Compose",
        () -> send(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), false));
    h.hint(
        body,
        "Share selected text from your mail app to Save to Folio, or paste it here. Only saved"
            + " excerpts appear below.");
    body.addView(
        h.action(
            "Save an email", add, () -> h.startActivity(new Intent(h, ShareMail.class)), false));
    heading("Saved email");
    LinearLayout filters = h.row();
    body.addView(filters);
    h.grow(
        filters,
        h.button(
            MAIL_FILTER[mailFilter],
            0,
            null,
            () ->
                h.choose(
                    "Show",
                    MAIL_FILTER,
                    n -> {
                      mailFilter = n;
                      h.draw();
                    })));
    h.grow(
        filters,
        h.button(
            search.isEmpty() ? "Search" : "Clear search",
            0,
            null,
            () -> {
              if (!search.isEmpty()) {
                search = "";
                h.draw();
              } else
                h.edit(
                    "Search saved email",
                    "",
                    s -> {
                      search = s;
                      h.draw();
                    });
            }));
    if (!search.isEmpty()) h.hint(body, "Matching “" + search + "”");
    int count = 0;
    for (Item i : items)
      if (i.kind.equals("Mail")) {
        if (!(i.name + " " + i.target)
            .toLowerCase(Locale.ROOT)
            .contains(search.toLowerCase(Locale.ROOT))) continue;
        Item t = linked(i.key);
        int status = t == null ? 1 : t.done ? 3 : 2;
        if (mailFilter != 0 && mailFilter != status) continue;
        count++;
        TextView row =
            h.button(
                i.name
                    + "\n"
                    + Agenda.local(i.time, false)
                    + "   ·   "
                    + new String[] {"", "No task", "Open task", "Completed"}[status],
                mail,
                null,
                () -> detail(i, t));
        row.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        h.pad(row, 4, 14);
        body.addView(row);
        h.rule(body, Paper.RULE);
      }
    if (count == 0) h.hint(body, "No saved email in this view.");
  }

  private void detail(Item i, Item t) {
    new AlertDialog.Builder(h)
        .setTitle(i.name)
        .setMessage(
            i.target
                + (t == null
                    ? ""
                    : "\n\nTask · " + t.name + (t.due.isEmpty() ? "" : " · " + t.due)))
        .setPositiveButton(
            t == null ? "Add task" : t.done ? "Reopen task" : "Complete task",
            (d, k) -> {
              if (t == null) task(i.name, i.key, LocalDate.now());
              else h.open(t);
            })
        .setNeutralButton("Delete copy", (d, k) -> h.remove(i))
        .setNegativeButton("Close", null)
        .show();
  }
}
