package io.github.intensivefootcream.folio;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import java.util.ArrayList;
import java.util.List;

/** Resolve only public screens. Never request notebook contents or reader metadata. */
class NativeApps {
  enum Shortcut {
    NOTES("Notes", "notesApp", "BOOX Notes", "Folio Notes"),
    LIBRARY("Library", "libraryApp", "BOOX Library", "Folio Library"),
    NEW_NOTE("New note", "writer", "BOOX Quick Note", "Ask each time"),
    CALENDAR("Calendar", "calendarApp", "", "Device default"),
    MAIL("Email", "emailApp", "", "Device default");
    final String title, key, boox, local;

    Shortcut(String title, String key, String boox, String local) {
      this.title = title;
      this.key = key;
      this.boox = boox;
      this.local = local;
    }
  }

  private static final String HOME = "com.onyx";
  private static final String EDITOR = "com.onyx.android.note";
  private static final String READER = "com.onyx.kreader";
  private static final String MAIN = "com.onyx.intent.action.MAIN_ACTIVITY";
  private static final String QUICK = "com.onyx.intent.action.QUICK_NOTE";
  private static final String LIBRARY = "com.onyx.action.LIBRARY";
  private final Context context;

  NativeApps(Context context) {
    this.context = context;
  }

  // Firmware-specific entry points observed by the BOOX community. An update can
  // remove any of them, so resolve again at launch and try the next on refusal.
  List<Intent> builtIns(Shortcut shortcut) {
    List<Intent> options = new ArrayList<>();
    switch (shortcut) {
      case NOTES:
        add(
            options,
            new Intent(Intent.ACTION_MAIN)
                .setClassName(HOME, "com.onyx.common.note.ui.NoteActivity"));
        Intent notes =
            new Intent(MAIN).setPackage(HOME).putExtra("json", "{\"action\":\"OPEN_NOTE\"}");
        add(
            options,
            new Intent(notes).setClassName(HOME, "com.onyx.tablet.main.ui.TabletMainActivity"));
        add(options, new Intent(notes).setClassName(HOME, "com.onyx.reader.main.ui.MainActivity"));
        add(options, notes);
        add(
            options,
            new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(EDITOR));
        break;
      case LIBRARY:
        add(options, new Intent(LIBRARY).setPackage(HOME));
        add(options, new Intent(LIBRARY).setPackage(READER));
        break;
      case NEW_NOTE:
        add(options, new Intent(QUICK).setPackage(EDITOR));
        add(
            options,
            new Intent(Intent.ACTION_MAIN)
                .setClassName(EDITOR, "com.onyx.android.note.note.ui.CreateQuickNoteActivity"));
        add(options, new Intent(QUICK).setPackage(HOME));
        if (Build.VERSION.SDK_INT >= 34) add(options, createNote(EDITOR));
        break;
    }
    return options;
  }

  @android.annotation.TargetApi(34)
  private static Intent createNote(String pkg) {
    return new Intent(Intent.ACTION_CREATE_NOTE)
        .setPackage(pkg)
        .putExtra(Intent.EXTRA_USE_STYLUS_MODE, true);
  }

  List<ResolveInfo> query(Intent request) {
    int flags =
        request.getComponent() == null && !request.hasCategory(Intent.CATEGORY_LAUNCHER)
            ? PackageManager.MATCH_DEFAULT_ONLY
            : 0;
    return context.getPackageManager().queryIntentActivities(request, flags);
  }

  private void add(List<Intent> options, Intent request) {
    ComponentName explicit = request.getComponent();
    String pkg = explicit != null ? explicit.getPackageName() : request.getPackage();
    try {
      for (ResolveInfo resolved : query(request)) {
        ActivityInfo info = resolved.activityInfo;
        if (info == null || !info.exported || !info.enabled || !pkg.equals(info.packageName))
          continue;
        ApplicationInfo app = info.applicationInfo;
        if (app == null
            || !app.enabled
            || (app.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))
                == 0) continue;
        if (info.permission != null
            && context.checkSelfPermission(info.permission) != PackageManager.PERMISSION_GRANTED)
          continue;
        Intent launch = new Intent(request).setClassName(pkg, info.name);
        if (options.stream().noneMatch(launch::filterEquals)) options.add(launch);
      }
    } catch (RuntimeException unavailable) {
      // A restricted package or a firmware update must never prevent Home from opening.
    }
  }

  boolean open(Intent intent) {
    try {
      context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
      return true;
    } catch (RuntimeException unavailable) {
      return false;
    }
  }

  boolean openChosen(Shortcut shortcut, String id) {
    ComponentName component = ComponentName.unflattenFromString(id);
    if (component == null || context.getPackageName().equals(component.getPackageName()))
      return false;
    if (shortcut == Shortcut.NEW_NOTE
        && Build.VERSION.SDK_INT >= 34
        && open(createNote(component.getPackageName()))) return true;
    return open(
        Intent.makeMainActivity(component).addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
  }
}
