package io.github.intensivefootcream.folio;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.CalendarContract.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

/** Read the provider only on request. All-day instances use UTC date boundaries. */
final class Agenda {
  static class Event {
    long id, begin, end, calendar;
    LocalDate day;
    String title, when;

    String source() {
      return "event-" + id + "-" + begin;
    }
  }

  final Map<Long, String> calendars = new LinkedHashMap<>();
  final List<Event> events = new ArrayList<>();
  boolean unavailable, truncated;

  static boolean enabled(Paper p) {
    return p.prefs.getBoolean("readEvents", false)
        && p.checkSelfPermission(Manifest.permission.READ_CALENDAR)
            == PackageManager.PERMISSION_GRANTED;
  }

  static LocalDate local(long time, boolean allDay) {
    return Instant.ofEpochMilli(time)
        .atZone(allDay ? ZoneOffset.UTC : ZoneId.systemDefault())
        .toLocalDate();
  }

  static long start(LocalDate day) {
    return day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
  }

  static LocalDate monday(LocalDate d) {
    return d.with(DayOfWeek.MONDAY);
  }

  // null includes future calendars too. An empty set deliberately hides every calendar.
  static Set<String> selection(SharedPreferences prefs) {
    if (prefs.contains("calendarIds"))
      return new HashSet<>(prefs.getStringSet("calendarIds", Collections.emptySet()));
    long previous = prefs.getLong("calendarId", -1);
    return previous < 0 ? null : Collections.singleton(Long.toString(previous));
  }

  static void load(Paper p, LocalDate from, LocalDate until, Consumer<Agenda> done) {
    Set<String> selected = selection(p.prefs);
    new Thread(
            () -> {
              Agenda result = new Agenda();
              if (enabled(p))
                try {
                  result.read(p.getContentResolver(), from, until, selected);
                } catch (RuntimeException e) {
                  result.unavailable = true;
                  result.events.clear();
                }
              p.runOnUiThread(
                  () -> {
                    if (!p.isDestroyed()
                        && !p.isFinishing()
                        && enabled(p)
                        && Objects.equals(selected, selection(p.prefs))) done.accept(result);
                  });
            })
        .start();
  }

  private void read(ContentResolver cr, LocalDate from, LocalDate until, Set<String> selected) {
    try (Cursor c =
        cr.query(
            Calendars.CONTENT_URI,
            new String[] {Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME},
            Calendars.VISIBLE + "=1",
            null,
            Calendars.CALENDAR_DISPLAY_NAME)) {
      if (c == null) {
        unavailable = true;
        return;
      }
      while (c.moveToNext()) calendars.put(c.getLong(0), c.getString(1));
    }
    String[] cols = {
      Instances.EVENT_ID,
      Instances.BEGIN,
      Instances.END,
      Instances.TITLE,
      Instances.ALL_DAY,
      Instances.CALENDAR_ID,
      Instances.STATUS
    };
    try (Cursor c = Instances.query(cr, cols, start(from.minusDays(1)), start(until.plusDays(1)))) {
      if (c == null) {
        unavailable = true;
        return;
      }
      while (c.moveToNext()) {
        long calendar = c.getLong(5);
        if (!calendars.containsKey(calendar)
            || (selected != null && !selected.contains(Long.toString(calendar)))
            || c.getInt(6) == Events.STATUS_CANCELED) continue;
        Event e = new Event();
        e.id = c.getLong(0);
        e.begin = c.getLong(1);
        e.end = c.getLong(2);
        e.calendar = calendar;
        boolean allDay = c.getInt(4) != 0;
        LocalDate first = local(e.begin, allDay),
            last = local(Math.max(e.begin, e.end - 1), allDay);
        if (!first.isBefore(until) || last.isBefore(from)) continue;
        if (events.size() == 300) {
          truncated = true;
          break;
        }
        e.day = first.isBefore(from) ? from : first;
        e.title =
            c.isNull(3) || c.getString(3).trim().isEmpty() ? "Untitled event" : c.getString(3);
        e.when =
            first.isBefore(from)
                ? "Ongoing"
                : allDay
                    ? "All day"
                    : DateTimeFormatter.ofPattern("HH:mm")
                        .withZone(ZoneId.systemDefault())
                        .format(Instant.ofEpochMilli(e.begin));
        events.add(e);
      }
    }
    events.sort(Comparator.comparingLong(e -> e.begin));
  }
}
