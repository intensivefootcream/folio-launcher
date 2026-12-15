package io.github.intensivefootcream.folio;

import static android.app.usage.UsageEvents.Event.*;

import android.app.AppOpsManager;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.os.Process;
import android.provider.Settings;
import java.time.*;
import java.util.*;

/** Elapsed foreground intervals. Only per-day sums for the current week survive the query. */
final class AppTime {
  static final String[] KEYS = {"readerPackages", "writerPackages"};
  static final String READER = "com.onyx.kreader", NOTES = "com.onyx.android.note";
  private final Set<String> readers, writers;
  private final long[] boundaries = new long[8];
  final long[][] elapsed = new long[2][7];
  private final LocalDate monday;
  private final int day;
  private String active, activity;
  private int category;
  private long since;
  private boolean sleeping, locked;

  AppTime(LocalDate date, ZoneId zone, Set<String> readers, Set<String> writers) {
    this.readers = readers;
    this.writers = writers;
    monday = Agenda.monday(date);
    day = date.getDayOfWeek().getValue() - 1;
    for (int i = 0; i < 8; i++)
      boundaries[i] = monday.plusDays(i).atStartOfDay(zone).toInstant().toEpochMilli();
  }

  private void end(long time) {
    if (active == null) return;
    for (int j = 0; j <= day; j++) {
      long n = Math.min(time, boundaries[j + 1]) - Math.max(since, boundaries[j]);
      if (n > 0) elapsed[category][j] += n;
    }
    active = activity = null;
  }

  void event(int type, long time, String pkg, String cls) {
    switch (type) {
      case ACTIVITY_RESUMED:
        // Attribute a split-screen interval to just the most recently resumed activity.
        end(time);
        if (sleeping || locked || pkg == null) return;
        if (readers.contains(pkg)) category = 0;
        else if (writers.contains(pkg)) category = 1;
        else return;
        active = pkg;
        activity = cls;
        since = time;
        break;
      case ACTIVITY_PAUSED:
      case ACTIVITY_STOPPED:
        if (pkg != null
            && pkg.equals(active)
            && (cls == null || activity == null || activity.equals(cls))) end(time);
        break;
      case SCREEN_NON_INTERACTIVE:
        end(time);
        sleeping = true;
        break;
      case KEYGUARD_SHOWN:
        end(time);
        locked = true;
        break;
      case SCREEN_INTERACTIVE:
        sleeping = false;
        break;
      case KEYGUARD_HIDDEN:
        locked = false;
        break;
      case DEVICE_SHUTDOWN:
      case DEVICE_STARTUP:
        // Android may omit pause events around a restart. Discard the unfinished interval.
        active = activity = null;
        locked = sleeping = false;
        break;
    }
  }

  long millis(int group, boolean week) {
    long ms = 0;
    for (int j = week ? 0 : day; j <= day; j++) ms += elapsed[group][j];
    return ms;
  }

  static boolean allowed(Context c) {
    try {
      return c.getSystemService(AppOpsManager.class)
              .unsafeCheckOpNoThrow(
                  AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName())
          == AppOpsManager.MODE_ALLOWED;
    } catch (RuntimeException unavailable) {
      return false;
    }
  }

  static Set<String> selected(SharedPreferences p, int group) {
    return new HashSet<>(p.getStringSet(KEYS[group], Collections.emptySet()));
  }

  static boolean hasApps(SharedPreferences p) {
    return !selected(p, 0).isEmpty() || !selected(p, 1).isEmpty();
  }

  static AppTime read(Context c, SharedPreferences p) {
    if (!hasApps(p) || !allowed(c)) return null;
    try {
      Instant now = Instant.now();
      ZoneId zone = ZoneId.systemDefault();
      AppTime a = new AppTime(now.atZone(zone).toLocalDate(), zone, selected(p, 0), selected(p, 1));
      UsageStatsManager manager = c.getSystemService(UsageStatsManager.class);
      // Look back one day to see a session that crossed Sunday midnight.
      UsageEvents events = manager.queryEvents(a.boundaries[0] - 86400000L, now.toEpochMilli());
      if (events == null) return null;
      UsageEvents.Event e = new UsageEvents.Event();
      while (events.hasNextEvent() && events.getNextEvent(e))
        a.event(e.getEventType(), e.getTimeStamp(), e.getPackageName(), e.getClassName());
      // Do not infer the length of an unclosed session from the current time.
      return a;
    } catch (RuntimeException unavailable) {
      return null;
    }
  }

  // Old events expire on Android. Keep the highest observed daily totals, never add two snapshots.
  void merge(SharedPreferences p) {
    String week = monday.toString();
    if (!readers.equals(selected(p, 0)) || !writers.equals(selected(p, 1))) return;
    boolean same = week.equals(p.getString("appWeek", ""));
    SharedPreferences.Editor edit = p.edit().putString("appWeek", week);
    for (int k = 0; k < 2; k++)
      for (int j = 0; j < 7; j++) {
        String key = "ms" + k + "-" + j;
        if (same && j <= day) elapsed[k][j] = Math.max(elapsed[k][j], p.getLong(key, 0));
        edit.putLong(key, elapsed[k][j]);
      }
    edit.apply();
  }

  static void clear(SharedPreferences.Editor edit) {
    edit.remove("appWeek");
    for (int k = 0; k < 2; k++) for (int j = 0; j < 7; j++) edit.remove("ms" + k + "-" + j);
  }

  static void access(Home h) {
    new android.app.AlertDialog.Builder(h)
        .setTitle("Android usage access")
        .setMessage(
            "Android grants visibility into app usage across this profile. Folio looks for time in"
                + " the apps you select this week. Only daily totals and your choices are kept on"
                + " this device. They never go to AI. A minute in a reader does not tell us how"
                + " many pages you read.\n\n"
                + "Choose Folio on the next screen to allow or revoke access.")
        .setNegativeButton("Cancel", null)
        .setPositiveButton(
            "Open settings",
            (d, n) -> {
              try {
                h.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
              } catch (RuntimeException e) {
                h.say("Usage access settings unavailable on this device.");
              }
            })
        .show();
  }

  static void pick(Home h, int group) {
    PackageManager pm = h.getPackageManager();
    Map<String, String> visible = new LinkedHashMap<>();
    Set<String> selected = selected(h.prefs, group), other = selected(h.prefs, 1 - group);
    for (String name : new String[] {READER, NOTES}) {
      try {
        ApplicationInfo app = pm.getApplicationInfo(name, 0);
        if (app.enabled) visible.put(name, name.equals(READER) ? "BOOX NeoReader" : "BOOX Notes");
      } catch (PackageManager.NameNotFoundException ignored) {
      }
    }
    for (Item app : h.appsList()) {
      ComponentName target = ComponentName.unflattenFromString(app.target);
      if (target == null) continue;
      String name = target.getPackageName();
      if (!"com.onyx".equals(name)) visible.putIfAbsent(name, app.name);
    }
    for (String name : selected) visible.putIfAbsent(name, name + " (unavailable)");
    List<String> keys = new ArrayList<>(visible.keySet());
    if (keys.isEmpty()) {
      h.say("No eligible apps on this device.");
      return;
    }
    boolean[] boxes = new boolean[keys.size()];
    String[] labels = new String[keys.size()];
    for (int i = 0; i < keys.size(); i++) {
      String name = keys.get(i);
      boxes[i] = selected.contains(name);
      labels[i] = visible.get(name) + (other.contains(name) ? "  ·  move here" : "");
    }
    new android.app.AlertDialog.Builder(h)
        .setTitle(group == 0 ? "Reading apps" : "Writing apps")
        .setMultiChoiceItems(labels, boxes, (d, n, b) -> boxes[n] = b)
        .setNegativeButton("Cancel", null)
        .setPositiveButton(
            "Save",
            (d, n) -> {
              Set<String> next = new HashSet<>();
              for (int i = 0; i < keys.size(); i++) if (boxes[i]) next.add(keys.get(i));
              if (!next.equals(selected)) {
                other.removeAll(next);
                SharedPreferences.Editor edit =
                    h.prefs
                        .edit()
                        .putStringSet(KEYS[group], next)
                        .putStringSet(KEYS[1 - group], other);
                clear(edit);
                edit.apply();
                h.draw();
              }
              if (!next.isEmpty() && !allowed(h)) access(h);
              else Progress.settings(h);
            })
        .show();
  }
}
