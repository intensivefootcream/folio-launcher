package io.github.intensivefootcream.folio;

import static android.view.Gravity.*;
import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.folio.R.drawable.*;

import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import io.github.intensivefootcream.folio.NativeApps.Shortcut;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Home extends Paper {
  private static final String[] TABS = {
    "Today", "Notes", "Library", "Tasks", "All apps", "Settings", "Recent", "Desk pins"
  };
  private static final int[] ICONS = {today, notes, books, tasks, apps, settings};
  private int tab, page;
  private String query = "";
  private boolean wide, compact;
  private Shortcut choosing;
  private final NativeApps nativeApps = new NativeApps(this);
  private LinearLayout body, results;
  private List<Item> items, installed;
  private final BroadcastReceiver dateChange =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          if (tab == 0) draw();
        }
      };

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (b != null) {
      tab = b.getInt("tab");
      page = b.getInt("page");
      query = b.getString("q", "");
      String pending = b.getString("choosingShortcut");
      if (pending != null) choosing = Shortcut.valueOf(pending);
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle b) {
    b.putInt("tab", tab);
    b.putInt("page", page);
    b.putString("q", query);
    if (choosing != null) b.putString("choosingShortcut", choosing.name());
    super.onSaveInstanceState(b);
  }

  @Override
  protected void onStart() {
    super.onStart();
    IntentFilter f = new IntentFilter(Intent.ACTION_DATE_CHANGED);
    f.addAction(Intent.ACTION_TIME_CHANGED);
    f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
    if (Build.VERSION.SDK_INT >= 33) registerReceiver(dateChange, f, RECEIVER_NOT_EXPORTED);
    else registerReceiver(dateChange, f);
  }

  @Override
  protected void onStop() {
    unregisterReceiver(dateChange);
    super.onStop();
  }

  @Override
  protected void onResume() {
    super.onResume();
    draw();
  }

  @Override
  protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    go(0);
  }

  @Override
  public void onBackPressed() {
    if (choosing != null) go(5);
    else if (tab != 0) go(0);
    else if (!isHome()) moveTaskToBack(true);
  }

  private void go(int n) {
    hideKeys();
    choosing = null;
    page = 0;
    query = "";
    tab = n;
    draw();
  }

  private boolean isHome() {
    RoleManager r = getSystemService(RoleManager.class);
    return r != null
        && r.isRoleAvailable(RoleManager.ROLE_HOME)
        && r.isRoleHeld(RoleManager.ROLE_HOME);
  }

  private void draw() {
    items = Item.all(prefs);
    wide = width() >= 600;
    compact = width() < (wide ? 730 : 520);
    root.removeAllViews();
    LinearLayout shell = row();
    grow(root, shell);
    if (wide) {
      LinearLayout rail = col();
      shell.addView(rail, dp(width() > 850 ? 185 : 155), MATCH_PARENT);
      rule(shell, 0xffaaaaaa);
      LinearLayout nav = col();
      ScrollView sc = new ScrollView(this);
      sc.addView(nav);
      grow(rail, sc);
      LinearLayout logo = row();
      pad(logo, 18, 0);
      gap(nav, 34);
      nav.addView(logo);
      ImageView image = new ImageView(this);
      image.setImageResource(folio);
      logo.addView(image, dp(32), dp(32));
      gap(logo, 9);
      logo.addView(title("Folio", 29));
      gap(nav, 46);
      for (int i = 0; i < 5; i++) {
        nav.addView(nav(i));
        gap(nav, 6);
      }
      rail.addView(nav(5));
      gap(rail, 22);
    }
    LinearLayout area = col();
    shell.addView(area, new LinearLayout.LayoutParams(0, MATCH_PARENT, 1));
    if (!wide) {
      LinearLayout bar = row();
      area.addView(bar);
      for (int i = 0; i < 6; i++) {
        final int n = i;
        TextView v = icon(ICONS[i], TABS[i], () -> navigate(n));
        localShortcut(v, n);
        if (i == tab) select(v, n);
        grow(bar, v);
      }
      rule(area, RULE);
    }
    ScrollView scroll = new ScrollView(this);
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    scroll.setVerticalScrollBarEnabled(false);
    scroll.setSmoothScrollingEnabled(false);
    grow(area, scroll);
    body = col();
    scroll.addView(body);
    int x = Math.max(compact ? 16 : 32, (width() - (wide ? 186 : 0) - 900) / 2);
    pad(body, x, wide ? 30 : 18);
    if (tab == 0) {
      desk();
      return;
    }
    LinearLayout top = row();
    body.addView(top);
    grow(top, title(choosing != null ? "App for " + choosing.title : TABS[tab], compact ? 30 : 38));
    if (tab == 1) top.addView(action("New note", add, this::noteMenu, false));
    if (tab == 2) top.addView(action("Add file", add, this::pick, false));
    if (tab == 3) top.addView(action("Add task", add, () -> task(null), false));
    if (choosing != null) top.addView(button("Cancel", 0, null, () -> go(5)));
    gap(body, 20);
    rule(body, INK);
    if (tab == 5) {
      options();
      return;
    }
    if (tab == 4) installed = appsList();
    if (tab != 3) {
      EditText search = input("Search " + TABS[tab].toLowerCase(Locale.ROOT));
      search.setText(query);
      search.setSelection(query.length());
      body.addView(search);
      search.addTextChangedListener(
          new TextWatcher() {
            public void onTextChanged(CharSequence s, int a, int b, int c) {
              query = s.toString();
              page = 0;
              list();
            }

            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

            public void afterTextChanged(Editable s) {}
          });
    }
    results = col();
    body.addView(results);
    list();
  }

  private TextView nav(int n) {
    TextView v = button(TABS[n], ICONS[n], null, () -> navigate(n));
    localShortcut(v, n);
    v.setGravity(START | CENTER_VERTICAL);
    v.setTextSize(17);
    v.setMinHeight(dp(56));
    pad(v, 20, 0);
    v.setCompoundDrawablePadding(dp(13));
    if (n == tab) select(v, n);
    return v;
  }

  private void select(TextView v, int n) {
    click(v, () -> navigate(n), INK, false);
    v.setTextColor(WHITE);
    v.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(WHITE));
  }

  private void desk() {
    LocalDate d = LocalDate.now();
    LinearLayout hero = row(), date = col();
    body.addView(hero);
    date.addView(
        cap(
            d.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
                .toUpperCase(Locale.ENGLISH)),
        WRAP_CONTENT,
        WRAP_CONTENT);
    gap(date, 5);
    date.addView(
        title(d.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)), compact ? 33 : 43),
        WRAP_CONTENT,
        WRAP_CONTENT);
    hero.addView(date, WRAP_CONTENT, WRAP_CONTENT);
    gap(hero, 8);
    hero.addView(new Landscape(this), new LinearLayout.LayoutParams(0, dp(compact ? 74 : 112), 1));
    gap(body, 16);
    rule(body, INK);
    gap(body, 22);
    LinearLayout quick = row();
    body.addView(quick);
    quick(quick, "New note", pen, () -> route(Shortcut.NEW_NOTE), true);
    quick(quick, "Open file", folder, this::pick, false);
    quick(quick, "Add task", add, () -> task(null), false);
    gap(body, 26);
    section("My desk", "Edit", this::deskMenu);
    int count = 0;
    for (Item i : items)
      if (i.pinned) {
        entry(body, i);
        count++;
      }
    if (count == 0) {
      hint(body, "Keep a notebook, book or app within reach.");
      body.addView(button("Pin to desk", pin, null, this::deskMenu), WRAP_CONTENT, WRAP_CONTENT);
    }
    gap(body, 22);
    section("Tasks", "View all", () -> go(3));
    count = 0;
    for (Item i : items) if (i.kind.equals("Task") && !i.done && count++ < 3) entry(body, i);
    if (count == 0)
      body.addView(button("Add a task", add, null, () -> task(null)), WRAP_CONTENT, WRAP_CONTENT);
    gap(body, 22);
    section("Recent", "See all", () -> go(6));
    count = 0;
    for (Item i : items)
      if (!i.kind.equals("Task") && !i.pinned && !i.kind.equals("App") && count++ < 4)
        entry(body, i);
    if (count == 0) hint(body, "Notes and files you open in Folio appear here.");
  }

  private void quick(LinearLayout l, String text, int id, Runnable fn, boolean black) {
    if (l.getChildCount() > 0) gap(l, compact ? 6 : 12);
    TextView v = action(text, id, fn, black);
    if (id == pen)
      v.setOnLongClickListener(
          view -> {
            noteMenu();
            return true;
          });
    if (compact) {
      Drawable d = v.getCompoundDrawables()[0];
      v.setCompoundDrawables(null, d, null, null);
      v.setTextSize(14);
      v.setCompoundDrawablePadding(dp(5));
      pad(v, 2, 9);
    } else {
      v.setMinHeight(dp(56));
      pad(v, 16, 0);
    }
    grow(l, v);
  }

  private void section(String text, String link, Runnable fn) {
    LinearLayout line = row();
    body.addView(line);
    grow(line, title(text, 26));
    TextView v = button(link, 0, null, fn);
    v.setTextSize(15);
    line.addView(v);
    rule(body, INK);
  }

  private void hint(LinearLayout l, String t) {
    TextView v = label(t, 16);
    v.setTextColor(GREY);
    pad(v, 0, 14);
    l.addView(v);
  }

  private void deskMenu() {
    choose(
        "My desk",
        new String[] {"Pin an app", "Pin a note", "Pin a file", "Manage pins"},
        n -> go(new int[] {4, 1, 2, 7}[n]));
  }

  private void list() {
    results.removeAllViews();
    List<Item> found = new ArrayList<>();
    for (Item i : tab == 4 ? installed : items) {
      boolean match =
          tab == 1
              ? i.note()
              : tab == 2
                  ? i.kind.equals("File")
                  : tab == 3
                      ? i.kind.equals("Task")
                      : tab == 6 ? (i.note() || i.kind.equals("File")) : tab == 7 ? i.pinned : true;
      if (match && i.name.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT)))
        found.add(i);
    }
    if (tab == 3) found.sort(Comparator.comparing(i -> i.done));
    if (found.isEmpty()) {
      hint(
          results,
          !query.isEmpty()
              ? "No matches."
              : tab == 1
                  ? "Use New note to start a handwritten page or a text note."
                  : tab == 2
                      ? "Add a document to keep a shortcut here. The original stays in its folder."
                      : tab == 3
                          ? "No tasks yet."
                          : tab == 7
                              ? "Use the bookmark button in Notes, Library or All apps to pin an"
                                  + " item."
                              : "Nothing here yet.");
      return;
    }
    int per = Math.max(4, (height() - (wide ? 265 : 300)) / 64);
    int pages = (found.size() + per - 1) / per;
    page = Math.min(page, pages - 1);
    if (pages > 1) {
      LinearLayout controls = row();
      results.addView(controls);
      grow(controls, cap("PAGE " + (page + 1) + " / " + pages));
      TextView prev =
          icon(
              left,
              "Previous page",
              () -> {
                page--;
                list();
              });
      TextView next =
          icon(
              right,
              "Next page",
              () -> {
                page++;
                list();
              });
      if (page == 0) prev.setVisibility(View.INVISIBLE);
      if (page + 1 == pages) next.setVisibility(View.INVISIBLE);
      controls.addView(prev);
      controls.addView(next);
    }
    for (int j = page * per; j < Math.min(found.size(), (page + 1) * per); j++)
      entry(results, found.get(j));
  }

  private void entry(LinearLayout parent, Item i) {
    boolean task = i.kind.equals("Task"), app = i.kind.equals("App");
    int glyph =
        task
            ? (i.done ? done : box)
            : app ? apps : i.note() ? (i.kind.equals("Ink") ? pen : type) : file;
    LinearLayout line = row();
    parent.addView(line);
    TextView v = button(i.name, glyph, null, () -> open(i));
    v.setGravity(START | CENTER_VERTICAL);
    v.setMinHeight(dp(task ? 56 : 64));
    v.setTextSize(compact ? 16 : 18);
    v.setMaxLines(2);
    v.setEllipsize(TextUtils.TruncateAt.END);
    v.setCompoundDrawablePadding(dp(16));
    pad(v, 3, 5);
    if (task && i.done) {
      v.setPaintFlags(v.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
      v.setTextColor(GREY);
    }
    grow(line, v);
    if (!task && choosing == null) {
      if ((tab == 0 || tab == 7) && !compact) {
        TextView tag = cap(i.kind.toUpperCase(Locale.ROOT));
        tag.setTextColor(GREY);
        line.addView(tag);
      } else if (tab != 0 && tab != 7)
        line.addView(
            icon(
                i.pinned ? pin : mark,
                (i.pinned ? "Unpin " : "Pin ") + i.name,
                () -> togglePin(i)));
    }
    if (choosing == null && (!app || tab == 0 || tab == 7))
      line.addView(icon(more, "Options for " + i.name, () -> menu(i)));
    rule(parent, RULE);
  }

  private void menu(Item i) {
    if (i.kind.equals("Task")) {
      choose(
          i.name,
          new String[] {"Edit task", "Delete task"},
          n -> {
            if (n == 0) task(i);
            else remove(i);
          });
      return;
    }
    if (i.kind.equals("App")) {
      choose(
          i.name,
          new String[] {"Unpin from desk", "App info"},
          n -> {
            if (n == 0) togglePin(i);
            else
              launch(
                  new Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.parse(
                          "package:"
                              + ComponentName.unflattenFromString(i.target).getPackageName())));
          });
      return;
    }
    choose(
        i.name,
        new String[] {
          i.pinned ? "Unpin from desk" : "Pin to desk",
          "Rename",
          i.note() ? "Delete note" : "Forget shortcut"
        },
        n -> {
          if (n == 0) togglePin(i);
          if (n == 1)
            edit(
                "Rename",
                i.name,
                name -> {
                  i.name = name;
                  i.save(prefs);
                  draw();
                });
          if (n == 2) remove(i);
        });
  }

  private void togglePin(Item i) {
    if (!i.pinned && items.stream().filter(a -> a.pinned).count() >= 6) {
      say("My desk holds six pins. Unpin one first.");
      return;
    }
    i.pinned = !i.pinned;
    say(i.pinned ? "Pinned to My desk" : "Removed from My desk");
    if (!i.pinned && i.kind.equals("App")) prefs.edit().remove(i.key).apply();
    else i.save(prefs);
    draw();
  }

  private void remove(Item i) {
    new AlertDialog.Builder(this)
        .setTitle(i.kind.equals("File") ? "Forget this shortcut?" : "Delete “" + i.name + "”?")
        .setMessage(
            i.kind.equals("File")
                ? "The original file will stay in place."
                : "This cannot be undone.")
        .setNegativeButton("Cancel", null)
        .setPositiveButton(
            i.kind.equals("File") ? "Forget" : "Delete",
            (d, n) -> {
              if (i.kind.equals("File"))
                try {
                  getContentResolver()
                      .releasePersistableUriPermission(
                          Uri.parse(i.target), Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (RuntimeException ignored) {
                }
              if (i.note()) new android.util.AtomicFile(getFileStreamPath(i.key)).delete();
              prefs.edit().remove(i.key).apply();
              draw();
            })
        .show();
  }

  private void edit(String title, String old, java.util.function.Consumer<String> fn) {
    EditText e = input(title);
    e.setText(old);
    e.setSelection(old.length());
    LinearLayout wrap = col();
    pad(wrap, 22, 6);
    wrap.addView(e);
    AlertDialog d =
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setView(wrap)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create();
    d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    d.show();
    e.requestFocus();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              String value = e.getText().toString().trim();
              if (value.isEmpty()) {
                e.setError("Enter a name");
                return;
              }
              d.dismiss();
              fn.accept(value);
            });
    e.setOnEditorActionListener(
        (v, a, k) -> {
          d.getButton(-1).performClick();
          return true;
        });
  }

  private void task(Item old) {
    edit(
        old == null ? "Add task" : "Edit task",
        old == null ? "" : old.name,
        s -> {
          Item i = old == null ? new Item("Task", s) : old;
          i.name = s;
          i.save(prefs);
          page = 0;
          draw();
        });
  }

  // Keep internal links (including the desk pin manager) local. Only the
  // navigation controls themselves opt into external apps.
  private void navigate(int n) {
    if (n == 1) route(Shortcut.NOTES);
    else if (n == 2) route(Shortcut.LIBRARY);
    else go(n);
  }

  private void localShortcut(View v, int tabNumber) {
    if (tabNumber == 1 || tabNumber == 2) {
      v.setOnLongClickListener(
          view -> {
            go(tabNumber);
            return true;
          });
    }
  }

  private void route(Shortcut shortcut) {
    hideKeys();
    String mode = prefs.getString(shortcut.key, "Auto");
    if (mode.equals("Auto")) {
      List<Intent> candidates = nativeApps.builtIns(shortcut);
      for (Intent candidate : candidates) if (nativeApps.open(candidate)) return;
      if (!candidates.isEmpty()) say("BOOX could not open this shortcut. Using Folio.");
    } else if (mode.contains("/")) {
      if (nativeApps.openChosen(shortcut, mode)) return;
      say("Selected app unavailable. Using Folio. Change it in Settings.");
    } else if (shortcut == Shortcut.NEW_NOTE && (mode.equals("Ink") || mode.equals("Text"))) {
      create(mode);
      return;
    }
    if (shortcut == Shortcut.NEW_NOTE) noteMenu();
    else go(shortcut == Shortcut.NOTES ? 1 : 2);
  }

  private void setShortcut(Shortcut shortcut, String mode, String label) {
    prefs.edit().putString(shortcut.key, mode).putString(shortcut.key + "Label", label).apply();
  }

  private void shortcutSetting(Shortcut shortcut) {
    boolean detected = !nativeApps.builtIns(shortcut).isEmpty();
    String auto = detected ? shortcut.boox : shortcut.local;
    String mode = prefs.getString(shortcut.key, "Auto");
    String current =
        mode.equals("Auto")
            ? "Auto · " + auto
            : prefs.getString(shortcut.key + "Label", shortcut.local);
    option(
        shortcut.title + "  ·  " + current,
        () -> {
          List<String> labels = new ArrayList<>();
          labels.add("Automatic · " + auto);
          labels.add(shortcut.local);
          if (shortcut == Shortcut.NEW_NOTE) {
            labels.add("Handwritten page");
            labels.add("Text note");
          }
          labels.add("Choose an app…");
          choose(
              shortcut.title,
              labels.toArray(new String[0]),
              n -> {
                if (n == labels.size() - 1) {
                  choosing = shortcut;
                  tab = 4;
                  query = "";
                  page = 0;
                } else {
                  setShortcut(
                      shortcut, new String[] {"Auto", "Local", "Ink", "Text"}[n], labels.get(n));
                }
                draw();
              });
        });
  }

  private void noteMenu() {
    choose(
        "New note",
        new String[] {"Handwritten page", "Text note"},
        n -> create(n == 0 ? "Ink" : "Text"));
  }

  private void create(String kind) {
    query = "";
    page = 0;
    Item i =
        new Item(
            kind,
            (kind.equals("Ink") ? "Page" : "Note")
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern(" · d MMM, HH:mm")));
    i.save(prefs);
    open(i);
  }

  private void open(Item i) {
    if (i.kind.equals("Task")) {
      i.done = !i.done;
      i.save(prefs);
      draw();
      return;
    }
    if (i.kind.equals("App")) {
      if (choosing != null) {
        setShortcut(choosing, i.target, i.name);
        go(5);
      } else startApp(i.target);
      return;
    }
    if (i.note()) startActivity(new Intent(this, Editor.class).putExtra("key", i.key));
    else {
      Uri u = Uri.parse(i.target);
      try {
        String mime = getContentResolver().getType(u);
        startActivity(
            new Intent(Intent.ACTION_VIEW)
                .setDataAndType(u, mime == null ? "*/*" : mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
      } catch (RuntimeException e) {
        say("Could not open this file. Check the original or install a compatible reader.");
        return;
      }
    }
    i.time = System.currentTimeMillis();
    i.save(prefs);
  }

  private void pick() {
    try {
      startActivityForResult(
          new Intent(Intent.ACTION_OPEN_DOCUMENT)
              .setType("*/*")
              .addCategory(Intent.CATEGORY_OPENABLE)
              .addFlags(
                  Intent.FLAG_GRANT_READ_URI_PERMISSION
                      | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),
          42);
    } catch (RuntimeException e) {
      say("No Android document picker found. Open your file manager from All apps.");
    }
  }

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request != 42 || result != RESULT_OK || data == null || data.getData() == null) return;
    query = "";
    page = 0;
    Uri uri = data.getData();
    if (!"content".equals(uri.getScheme())) return;
    for (Item i : Item.all(prefs))
      if (i.target.equals(uri.toString())) {
        try {
          getContentResolver()
              .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (RuntimeException ignored) {
        }
        open(i);
        return;
      }
    String name = "Document";
    try (Cursor c =
        getContentResolver()
            .query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
      if (c != null && c.moveToFirst() && !c.isNull(0)) name = c.getString(0);
    } catch (RuntimeException ignored) {
    }
    Item i = new Item("File", name);
    i.target = uri.toString();
    try {
      getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
    } catch (RuntimeException e) {
      say("This provider only grants temporary access. You may need to select the file again.");
    }
    i.save(prefs);
    open(i);
  }

  private List<Item> appsList() {
    List<Item> found = new ArrayList<>();
    PackageManager pm = getPackageManager();
    Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
      ActivityInfo a = ri.activityInfo;
      if (!a.exported || getPackageName().equals(a.packageName)) continue;
      String id = new ComponentName(a.packageName, a.name).flattenToString();
      Item i = new Item("App", ri.loadLabel(pm).toString());
      i.target = id;
      for (Item saved : items)
        if (saved.target.equals(id)) {
          i = saved;
          break;
        }
      found.add(i);
    }
    found.sort(Comparator.comparing(i -> i.name, String.CASE_INSENSITIVE_ORDER));
    return found;
  }

  private void startApp(String id) {
    ComponentName c = ComponentName.unflattenFromString(id);
    if (c != null)
      launch(
          Intent.makeMainActivity(c)
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
  }

  private void launch(Intent i) {
    try {
      startActivity(i);
    } catch (RuntimeException e) {
      say("Unavailable on this device. Check the app or system settings.");
    }
  }

  private void options() {
    hint(
        body,
        isHome()
            ? "Folio is your Home app."
            : "Try Folio first. You can change Home at any time if your device allows it.");
    option(
        isHome() ? "Change Home app" : "Set as Home",
        () -> {
          RoleManager r = getSystemService(RoleManager.class);
          if (!isHome() && r != null && r.isRoleAvailable(RoleManager.ROLE_HOME)) {
            try {
              startActivityForResult(r.createRequestRoleIntent(RoleManager.ROLE_HOME), 11);
              return;
            } catch (RuntimeException ignored) {
            }
          }
          homeSettings();
        });
    option("Home app settings", this::homeSettings);
    option("Open another Home", this::otherHomes);
    option("Android settings", () -> launch(new Intent(Settings.ACTION_SETTINGS)));
    gap(body, 20);
    body.addView(cap("NATIVE APPS"));
    shortcutSetting(Shortcut.NOTES);
    shortcutSetting(Shortcut.NEW_NOTE);
    shortcutSetting(Shortcut.LIBRARY);
    hint(
        body,
        "Auto uses available BOOX screens. Hold Notes, Library or New note on Today to use Folio"
            + " instead.");
    gap(body, 14);
    body.addView(cap("PREFERENCES"));
    option(
        prefs.getBoolean("clean", true) ? "Show status bar" : "Hide status bar",
        () -> {
          prefs.edit().putBoolean("clean", !prefs.getBoolean("clean", true)).apply();
          bars();
          draw();
        });
    option("Manage desk pins", () -> go(7));
    gap(body, 24);
    body.addView(cap("FOLIO   /   1.1"));
    hint(
        body,
        "Folio keeps notes and tasks on this device. Export important notes before uninstalling."
            + " Files open in your chosen reader. Display refresh and pen speed depend on your"
            + " tablet.");
  }

  // Some e-ink devices bundle their notebook and library inside the vendor Home.
  // Ask Android for exported Home activities instead of guessing private package names.
  private void otherHomes() {
    PackageManager pm = getPackageManager();
    Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    List<ResolveInfo> choices = new ArrayList<>();
    for (ResolveInfo info : pm.queryIntentActivities(q, PackageManager.MATCH_DEFAULT_ONLY)) {
      ActivityInfo a = info.activityInfo;
      if (a.exported && !a.packageName.equals(getPackageName()) && !a.packageName.equals("android"))
        choices.add(info);
    }
    if (choices.isEmpty()) {
      say("No other Home app was found. Try Home app settings.");
      return;
    }
    String[] names = new String[choices.size()];
    for (int i = 0; i < names.length; i++) names[i] = choices.get(i).loadLabel(pm).toString();
    choose(
        "Open without changing your default",
        names,
        n -> {
          ActivityInfo a = choices.get(n).activityInfo;
          launch(q.setClassName(a.packageName, a.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        });
  }

  private void homeSettings() {
    try {
      startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
    } catch (RuntimeException e) {
      launch(new Intent(Settings.ACTION_SETTINGS));
    }
  }

  private void option(String s, Runnable fn) {
    TextView v = button(s, 0, null, fn);
    v.setGravity(START | CENTER_VERTICAL);
    v.setMinHeight(dp(60));
    v.setTextSize(18);
    body.addView(v);
    rule(body, RULE);
  }
}
