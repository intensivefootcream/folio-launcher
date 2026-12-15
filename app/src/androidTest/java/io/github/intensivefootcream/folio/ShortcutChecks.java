package io.github.intensivefootcream.folio;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import io.github.intensivefootcream.folio.NativeApps.Shortcut;
import java.util.ArrayList;
import java.util.List;

/** Framework-only instrumented checks. No external activities start and no user data is changed. */
public class ShortcutChecks extends Instrumentation {
  private static final String HOME = "com.onyx";
  private static final String NOTE = "com.onyx.android.note";
  private static final String TABLET = "com.onyx.tablet.main.ui.TabletMainActivity";
  private static final String QUICK = "com.onyx.android.note.note.ui.CreateQuickNoteActivity";

  static class Recorder extends ContextWrapper {
    Intent last;
    boolean deny;

    Recorder(Context context) {
      super(context);
    }

    @Override
    public void startActivity(Intent i) {
      if (deny) throw new SecurityException("Activity disabled");
      last = i;
    }
  }

  static class Screens extends NativeApps {
    boolean enabled = true, exported = true, system = true, installed = true;
    String permission;

    Screens(Context c) {
      super(c);
    }

    @Override
    List<ResolveInfo> query(Intent i) {
      List<ResolveInfo> results = new ArrayList<>();
      if (!installed) return results;
      ActivityInfo a = new ActivityInfo();
      if (i.getComponent() != null) {
        a.packageName = i.getComponent().getPackageName();
        a.name = i.getComponent().getClassName();
        if (!a.name.equals(TABLET) && !a.name.equals(QUICK)) return results;
      } else if (HOME.equals(i.getPackage()) && "com.onyx.action.LIBRARY".equals(i.getAction())) {
        a.name = "ExampleLibrary";
        a.packageName = HOME;
      } else return results;
      a.enabled = enabled;
      a.exported = exported;
      a.permission = permission;
      a.applicationInfo = new ApplicationInfo();
      a.applicationInfo.enabled = true;
      a.applicationInfo.flags = system ? ApplicationInfo.FLAG_SYSTEM : 0;
      ResolveInfo r = new ResolveInfo();
      r.activityInfo = a;
      results.add(r);
      return results;
    }
  }

  private static void check(boolean ok, String name) {
    if (!ok) throw new AssertionError(name);
  }

  @Override
  public void onCreate(Bundle args) {
    super.onCreate(args);
    start();
  }

  @Override
  public void onStart() {
    Bundle status = new Bundle();
    try {
      Recorder recorder = new Recorder(getTargetContext());
      Screens s = new Screens(recorder);
      Intent notes = s.builtIns(Shortcut.NOTES).get(0);
      check(
          HOME.equals(notes.getComponent().getPackageName())
              && TABLET.equals(notes.getComponent().getClassName()),
          "Notes destination");
      check(
          "com.onyx.intent.action.MAIN_ACTIVITY".equals(notes.getAction())
              && "{\"action\":\"OPEN_NOTE\"}".equals(notes.getStringExtra("json")),
          "Notes action");
      Intent library = s.builtIns(Shortcut.LIBRARY).get(0);
      check(
          "com.onyx.action.LIBRARY".equals(library.getAction())
              && HOME.equals(library.getComponent().getPackageName()),
          "Library");
      Intent quick = s.builtIns(Shortcut.NEW_NOTE).get(0);
      check(
          NOTE.equals(quick.getComponent().getPackageName())
              && QUICK.equals(quick.getComponent().getClassName()),
          "Quick Note");
      check(
          s.open(notes)
              && recorder.last == notes
              && (notes.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK) != 0,
          "Launch flag");
      recorder.deny = true;
      check(!s.open(quick), "Rejected target");
      recorder.deny = false;
      check(
          s.openChosen(Shortcut.LIBRARY, "sample.reader/.Shelf")
              && "sample.reader.Shelf".equals(recorder.last.getComponent().getClassName()),
          "App choice");
      check(
          !s.openChosen(Shortcut.NOTES, recorder.getPackageName() + "/.Home"),
          "No recursive Home launch");
      s.exported = false;
      check(s.builtIns(Shortcut.NOTES).isEmpty(), "Non-exported");
      s.exported = true;
      s.enabled = false;
      check(s.builtIns(Shortcut.LIBRARY).isEmpty(), "Disabled");
      s.enabled = true;
      s.system = false;
      check(s.builtIns(Shortcut.NEW_NOTE).isEmpty(), "Non-system lookalike");
      s.system = true;
      s.permission = "android.permission.WRITE_SECURE_SETTINGS";
      check(s.builtIns(Shortcut.NOTES).isEmpty(), "Restricted");
      s.permission = null;
      s.installed = false;
      for (Shortcut shortcut : Shortcut.values())
        check(s.builtIns(shortcut).isEmpty(), "No vendor activity");
      ProductChecks.run(getTargetContext());
      status.putString(
          "stream",
          "PASS · shortcuts, legacy data, tasks, calendar filters, automatic progress, app time,"
              + " NeoReader positions, fonts, AI privacy, API formats, PDF pages, EPUB 2 and 3");
      finish(Activity.RESULT_OK, status);
    } catch (Throwable failure) {
      status.putString("stream", android.util.Log.getStackTraceString(failure));
      finish(Activity.RESULT_CANCELED, status);
    }
  }
}
