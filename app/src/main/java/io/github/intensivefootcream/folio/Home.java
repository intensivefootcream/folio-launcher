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
    "Today",
    "Notes",
    "Library",
    "Tasks",
    "All apps",
    "Settings",
    "Recent",
    "Desk pins",
    "Calendar",
    "Email"
  };
  private static final int[] ICONS = {
    today, notes, books, tasks, apps, settings, 0, 0, agenda, mail
  };
  final Covers covers = new Covers(this);
  final Planner planner = new Planner(this);
  final Appearance look = new Appearance(this);
  private int tab, page;
  private final Focus session = new Focus(this);
  private Widgets widgets;
  private Summary coach;
  private TextView message;
  private String query = "";
  private boolean wide, compact;
  private Shortcut choosing;
  private final NativeApps nativeApps = new NativeApps(this);
  private LinearLayout body, results;
  private List<Item> items, installed;
  private final BroadcastReceiver dateChange =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          if (tab == 0 || tab == 8) draw();
        }
      };

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (!prefs.getBoolean("measuredOnly", false))
      prefs.edit().putBoolean("measuredOnly", true).remove("coachDay").remove("coach").apply();
    widgets = new Widgets(this);
    coach = new Summary(this);
    if (b != null) {
      tab = b.getInt("tab");
      covers.picking = b.getString("coverKey");
      page = b.getInt("page");
      query = b.getString("q", "");
      String pending = b.getString("choosingShortcut");
      if (pending != null) choosing = Shortcut.valueOf(pending);
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle b) {
    b.putInt("tab", tab);
    b.putString("coverKey", covers.picking);
    b.putInt("page", page);
    b.putString("q", query);
    if (choosing != null) b.putString("choosingShortcut", choosing.name());
    super.onSaveInstanceState(b);
  }

  @Override
  protected void onStart() {
    super.onStart();
    widgets.start();
    IntentFilter f = new IntentFilter(Intent.ACTION_DATE_CHANGED);
    f.addAction(Intent.ACTION_TIME_CHANGED);
    f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
    if (Build.VERSION.SDK_INT >= 33) registerReceiver(dateChange, f, RECEIVER_NOT_EXPORTED);
    else registerReceiver(dateChange, f);
  }

  @Override
  protected void onStop() {
    session.stopUpdates();
    widgets.stop();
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

  void go(int n) {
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

  void draw() {
    session.stopUpdates();
    if (tab >= TABS.length) tab = 0;
    message = null;
    items = Item.all(prefs);
    wide = width() >= 600;
    compact = width() < (wide ? 730 : 520);
    root.removeAllViews();
    LinearLayout shell = row();
    grow(root, shell);
    if (wide) {
      LinearLayout rail = col();
      shell.addView(rail, dp(width() > 850 ? 185 : 155), MATCH_PARENT);
      rule(shell, ruleColor);
      LinearLayout nav = col();
      ScrollView sc = new ScrollView(this);
      sc.addView(nav);
      grow(rail, sc);
      gap(nav, 18);
      for (int i : new int[] {0, 1, 2, 3, 8, 9, 4}) {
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
      for (int n : new int[] {0, 1, 2, 3}) {
        TextView v = icon(ICONS[n], TABS[n], () -> navigate(n));
        localShortcut(v, n);
        if (n == tab) select(v, n);
        grow(bar, v);
      }
      grow(
          bar,
          icon(
              more,
              "More",
              () ->
                  choose(
                      "Go to",
                      new String[] {"Calendar", "Email", "All apps", "Settings"},
                      k -> navigate(new int[] {8, 9, 4, 5}[k]))));
      rule(area, ruleColor);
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
    if (tab == 1 || tab == 2) {
      Shortcut shortcut = tab == 1 ? Shortcut.NOTES : Shortcut.LIBRARY;
      String mode = prefs.getString(shortcut.key, "Auto");
      if (mode.contains("/") || mode.equals("Auto") && !nativeApps.builtIns(shortcut).isEmpty())
        top.addView(
            compact
                ? icon(export, "Open native app", () -> route(shortcut))
                : button("Open app", export, null, () -> route(shortcut)));
    }
    if (tab == 1) {
      top.addView(
          compact
              ? icon(agenda, "Today’s journal", this::journal)
              : button("Journal", agenda, "Today’s journal", this::journal));
      top.addView(
          compact
              ? icon(add, "New note", this::noteMenu)
              : action("New note", add, this::noteMenu, false));
    }
    if (tab == 2) top.addView(action("Add file", add, this::pick, false));
    if (tab == 3) top.addView(action("Add task", add, () -> task(null), false));
    if (choosing != null) top.addView(button("Cancel", 0, null, () -> go(5)));
    gap(body, 20);
    rule(body, inkColor);
    if (tab == 8 || tab == 9) {
      planner.show(body, items, tab == 8);
      return;
    }
    if (tab == 5) {
      options();
      return;
    }
    if (tab == 4) installed = appsList();
    if (tab != 3) {
      EditText search = input("Search " + TABS[tab].toLowerCase(Locale.ROOT));
      search.setText(query);
      search.setSelection(query.length());
      if (tab == 1 || tab == 2) {
        LinearLayout filters = row();
        body.addView(filters);
        grow(filters, search);
        boolean grid = prefs.getBoolean("covers", true);
        filters.addView(
            button(
                grid ? "List" : "Covers",
                grid ? tasks : apps,
                null,
                () -> {
                  prefs.edit().putBoolean("covers", !grid).apply();
                  page = 0;
                  draw();
                }));
      } else body.addView(search);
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
    click(v, () -> navigate(n), accent(), false);
    v.setTextColor(paperColor);
    v.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(paperColor));
  }

  private void name() {
    EditText field = input("Your name or nickname");
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(22)});
    field.setText(prefs.getString("nickname", ""));
    field.setSelectAllOnFocus(true);
    LinearLayout wrap = col();
    pad(wrap, 22, 10);
    wrap.addView(field);
    new AlertDialog.Builder(this)
        .setTitle("What should I call you?")
        .setView(wrap)
        .setNegativeButton("Cancel", null)
        .setNeutralButton(
            "Clear",
            (d, n) -> {
              prefs.edit().remove("nickname").apply();
              draw();
            })
        .setPositiveButton(
            "Save",
            (d, n) -> {
              prefs.edit().putString("nickname", field.getText().toString().trim()).apply();
              draw();
            })
        .show();
  }

  private String greeting() {
    int hour = LocalTime.now().getHour();
    String hello =
        hour < 5
            ? "Hello"
            : hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
    String name = prefs.getString("nickname", "");
    return name.isEmpty() ? hello : hello + ",\n" + name;
  }

  void updateMessage() {
    if (message == null) return;
    LocalDate now = LocalDate.now();
    int[] total = Progress.totals(prefs, now, false);
    String s =
        now.toString().equals(prefs.getString("coachDay", "")) ? prefs.getString("coach", "") : "";
    if (s.isEmpty()) {
      if (total[0] >= Progress.goal(prefs, 0))
        s = "Reading goal reached. A line about what stayed with you would make a lovely bookmark.";
      else if (total[1] >= Progress.goal(prefs, 1) || total[2] > 0)
        s = "You put something on the page today. A little reading might spark the next idea.";
      else if (total[0] > 0)
        s =
            "You’ve viewed "
                + total[0]
                + (total[0] == 1 ? " PDF page" : " PDF pages")
                + " today. What’s one thought worth keeping?";
      else {
        String[] ideas = {
          "Start with one page. Leave yourself a sentence to come back to.",
          "A quiet ten minutes and a good book. The rest can wait.",
          "Write the sentence you’ve been carrying around.",
          "What would feel good to finish today? Start with the smallest part.",
          "Open a favourite book and borrow a little courage from it.",
          "Leave one small idea on the page for tomorrow.",
          "Make a little room for a book today. Even a paragraph counts."
        };
        s = ideas[now.getDayOfWeek().getValue() - 1];
      }
    }
    message.setText(s);
  }

  private void desk() {
    if (session.render(body)) return;
    planner.bind(items);
    LinearLayout hero = row(), date = col();
    body.addView(hero);
    TextView stamp =
        cap(
            LocalDate.now()
                .format(
                    DateTimeFormatter.ofPattern(
                        compact ? "EEE, d MMM" : "EEEE, d MMMM", Locale.ENGLISH))
                .toUpperCase(Locale.ENGLISH));
    date.addView(stamp);
    gap(date, 6);
    TextView hello = title(greeting(), compact ? 24 : 32);
    hello.setMaxLines(2);
    hello.setEllipsize(TextUtils.TruncateAt.END);
    date.addView(hello);
    date.setOnClickListener(v -> name());
    date.setContentDescription("Edit greeting");
    hero.addView(
        date,
        new LinearLayout.LayoutParams(0, WRAP_CONTENT, prefs.getInt("art", 0) == 6 ? 1f : 1.28f));
    gap(hero, 6);
    look.header(hero, compact);
    LinearLayout note = row();
    body.addView(note);
    pad(note, 0, 9);
    if (prefs.getBoolean("pip", true)) {
      ImageView cat = new ImageView(this);
      cat.setImageResource(pip);
      if (dark) cat.setColorFilter(documentFilter());
      else
        cat.setColorFilter(
            new android.graphics.LightingColorFilter(0x00ffffff, accent() & 0x00ffffff));
      cat.setContentDescription("Pip the reading cat");
      note.addView(cat, dp(49), dp(48));
      gap(note, 13);
    }
    message = label("", compact ? 16 : 18);
    message.setMinHeight(dp(48));
    message.setLineSpacing(dp(2), 1);
    grow(note, message);
    updateMessage();
    note.setOnClickListener(
        v -> {
          if (Provider.get(prefs).configured()) coach.refresh(false);
          else name();
        });
    if (Provider.get(prefs).configured())
      note.addView(icon(redo, "Refresh message", () -> coach.refresh(false)));
    rule(body, inkColor);
    session.intentionRow(body);
    Progress.render(this, body);
    gap(body, 14);
    LinearLayout quick = row();
    body.addView(quick);
    quick(quick, "New note", pen, () -> route(Shortcut.NEW_NOTE), true);
    quick(quick, "Open file", folder, this::pick, false);
    quick(quick, "Add task", add, () -> task(null), false);
    gap(body, 13);
    Item resumed = resumeReading();
    widgets.render(body);
    if (prefs.getBoolean("showAgenda", true)
        && Agenda.enabled(this)
        && prefs.getBoolean("planEvents", true)) {
      section("Agenda", "Calendar", () -> go(8));
      LinearLayout schedule = col();
      body.addView(schedule);
      LocalDate today = LocalDate.now();
      Agenda.load(
          this,
          today,
          today.plusDays(1),
          data -> {
            if (!schedule.isAttachedToWindow()) return;
            int n = 0;
            for (Agenda.Event e : data.events) {
              if (e.end < System.currentTimeMillis() && !"All day".equals(e.when)) continue;
              if (n++ == 3) break;
              TextView row =
                  button(e.when + "     " + e.title, brief, null, () -> planner.event(e));
              row.setGravity(START | CENTER_VERTICAL);
              row.setMaxLines(2);
              schedule.addView(row);
              rule(schedule, ruleColor);
            }
            if (n == 0)
              hint(schedule, data.unavailable ? "Calendar unavailable." : "No more events today.");
          });
      gap(body, 8);
    }
    section("Tasks", "View all", () -> go(3));
    List<Item> open = new ArrayList<>();
    String todayKey = LocalDate.now().toString();
    for (Item item : items)
      if (item.kind.equals("Task")
          && !item.done
          && (item.due.isEmpty() || item.due.compareTo(todayKey) <= 0)) open.add(item);
    open.sort(Planner.ORDER);
    for (int k = 0; k < Math.min(3, open.size()); k++) entry(body, open.get(k));
    if (open.isEmpty()) hint(body, "Nothing due today.");
    if (prefs.getBoolean("showMail", false)) {
      gap(body, 10);
      section("Saved email", "Email", () -> go(9));
      int count = 0;
      for (Item item : items)
        if (item.kind.equals("Mail") && count++ < 2) {
          TextView row =
              button(item.name, mail, null, () -> planner.detail(item, planner.linked(item.key)));
          row.setGravity(START | CENTER_VERTICAL);
          row.setMaxLines(2);
          body.addView(row);
          rule(body, ruleColor);
        }
      if (count == 0) hint(body, "Save an email in Folio, or add your mail app’s widget.");
    }
    gap(body, 10);
    section("My desk", "Edit", this::deskMenu);
    int count = 0;
    for (Item i : items)
      if (i.pinned) {
        entry(body, i);
        count++;
      }
    if (count == 0) hint(body, "Pin a favourite note, book or app here.");
    body.addView(button("Add widget", add, null, widgets::add), WRAP_CONTENT, WRAP_CONTENT);
    gap(body, 8);
    section("Recent", "See all", () -> go(6));
    count = 0;
    for (Item i : items)
      if ((i.note() || i.kind.equals("File")) && !i.pinned && i != resumed && count++ < 4)
        entry(body, i);
    if (count == 0) hint(body, "Recent Folio notes and documents appear here.");
    coach.auto();
  }

  private Item resumeReading() {
    if (!prefs.getBoolean("resumeBook", true)) return null;
    for (Item item : items)
      if (item.kind.equals("File")
          && (prefs.contains("page:" + item.key)
              || item.name.toLowerCase(Locale.ROOT).endsWith(".epub"))) {
        int page = prefs.getInt("page:" + item.key, -1) + 1;
        LinearLayout row = row();
        body.addView(row);
        LinearLayout label = col();
        grow(row, label);
        label.addView(cap("CONTINUE READING"));
        TextView name = title(item.name, 19);
        name.setMaxLines(1);
        name.setEllipsize(TextUtils.TruncateAt.END);
        label.addView(name);
        pad(label, 0, 9);
        click(label, () -> open(item), paperColor, false);
        row.addView(
            button(
                page == 0 ? "Open" : "p. " + page,
                right,
                "Continue " + item.name + (page == 0 ? "" : ", page " + page),
                () -> open(item)));
        row.addView(icon(focus, "Focus on " + item.name, () -> session.start(item)));
        rule(body, ruleColor);
        return item;
      }
    return null;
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
    rule(body, inkColor);
  }

  void hint(LinearLayout l, String t) {
    TextView v = label(t, 16);
    v.setTextColor(secondaryColor);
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
    if (tab == 3) found.sort(Planner.ORDER);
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
    boolean grid = (tab == 1 || tab == 2) && prefs.getBoolean("covers", true);
    int area =
        Math.min(900, width() - (wide ? (width() > 850 ? 186 : 156) : 0) - (compact ? 32 : 64));
    int columns = Math.max(1, area / 145);
    int tileHeight = Math.max(126, Math.min(205, (area / columns - 20) * 4 / 3));
    if (grid) per = Math.max(1, (height() - (wide ? 245 : 275)) / (tileHeight + 64)) * columns;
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
    if (grid) {
      for (int start = page * per;
          start < Math.min(found.size(), (page + 1) * per);
          start += columns) {
        LinearLayout line = row();
        line.setGravity(TOP);
        results.addView(line);
        for (int k = 0; k < columns; k++) {
          if (start + k < found.size()) covers.tile(line, found.get(start + k), tileHeight);
          else grow(line, new Space(this));
        }
      }
      return;
    }
    for (int j = page * per; j < Math.min(found.size(), (page + 1) * per); j++)
      entry(results, found.get(j));
  }

  void entry(LinearLayout parent, Item i) {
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
      v.setTextColor(secondaryColor);
    }
    grow(line, v);
    if (task && !i.due.isEmpty() && tab != 8) {
      TextView due = label(LocalDate.parse(i.due).format(DateTimeFormatter.ofPattern("d MMM")), 14);
      due.setTextColor(accent());
      line.addView(due);
    }
    if (!task && choosing == null) {
      if ((tab == 0 || tab == 7) && !compact) {
        TextView tag = cap(i.kind.toUpperCase(Locale.ROOT));
        tag.setTextColor(secondaryColor);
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
    rule(parent, ruleColor);
  }

  void menu(Item i) {
    if (i.kind.equals("Task")) {
      choose(
          i.name,
          new String[] {
            "Edit task",
            "Set date",
            "Clear date",
            "Create calendar event",
            "Delete task",
            "Suggest steps with AI",
            "Start focus"
          },
          n -> {
            if (n == 0) task(i);
            if (n == 1) planner.date(i);
            if (n == 2) {
              i.due = "";
              i.save(prefs);
              draw();
            }
            if (n == 3)
              planner.insert(i.name, i.due.isEmpty() ? LocalDate.now() : LocalDate.parse(i.due));
            if (n == 4) remove(i);
            if (n == 5) coach.steps(i);
            if (n == 6) session.start(i);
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
          "Choose cover image…",
          covers.manual(i) ? "Restore automatic cover" : "Cover image guide",
          i.note() ? "Delete note" : "Forget shortcut",
          "Start focus"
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
          if (n == 2) covers.pick(i);
          if (n == 3) {
            if (covers.manual(i)) {
              covers.remove(i.key);
              draw();
            } else
              new AlertDialog.Builder(this)
                  .setTitle("Cover images")
                  .setMessage(
                      "Use a portrait PNG, JPEG or WebP, ideally 600 × 800 px (3∶4), up to 32"
                          + " megapixels. Folio fits the image without cropping. Automatic covers"
                          + " use Folio notes, PDF first pages or embedded EPUB art when"
                          + " available.")
                  .setPositiveButton("OK", null)
                  .show();
          }
          if (n == 4) remove(i);
          if (n == 5) session.start(i);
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

  void remove(Item i) {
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
              prefs
                  .edit()
                  .remove("template:" + i.key)
                  .remove("high:" + i.key)
                  .remove("high:" + i.key + ":day")
                  .remove("ink:" + i.key)
                  .remove("page:" + i.key)
                  .remove("read:" + i.key)
                  .remove("read:" + i.key + ":day")
                  .remove("viewed:" + i.key)
                  .remove("viewed:" + i.key + ":day")
                  .apply();
              covers.remove(i.key);
              if (i.note()) new android.util.AtomicFile(getFileStreamPath(i.key)).delete();
              prefs.edit().remove(i.key).apply();
              draw();
            })
        .show();
  }

  void edit(String title, String old, java.util.function.Consumer<String> fn) {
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

  private void navigate(int n) {
    go(n);
  }

  private void localShortcut(View v, int tabNumber) {
    if (tabNumber == 1 || tabNumber == 2) {
      v.setOnLongClickListener(
          view -> {
            route(tabNumber == 1 ? Shortcut.NOTES : Shortcut.LIBRARY);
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
        new String[] {"Handwritten page", "Text note", "Today’s journal"},
        n -> {
          if (n == 2) journal();
          else create(n == 0 ? "Ink" : "Text");
        });
  }

  private void journal() {
    LocalDate now = LocalDate.now();
    String key = prefs.getString("currentJournal", "");
    Item page = Item.read(prefs, key);
    if (page != null
        && "Ink".equals(page.kind)
        && now.toString().equals(prefs.getString("journalDate", ""))) {
      open(page);
      return;
    }
    choose(
        "Today’s journal",
        InkPage.TEMPLATES,
        index -> {
          Item item =
              new Item("Ink", "Journal · " + now.format(DateTimeFormatter.ofPattern("d MMM yyyy")));
          item.save(prefs);
          prefs
              .edit()
              .putString("currentJournal", item.key)
              .putString("journalDate", now.toString())
              .putInt("template:" + item.key, index)
              .apply();
          open(item);
        });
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

  void open(Item i) {
    if (i.kind.equals("Task")) {
      i.done = !i.done;
      i.completed = i.done ? System.currentTimeMillis() : 0;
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
      startActivity(new Intent(this, PageReader.class).putExtra("book", i.key));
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
    if (widgets.result(request, result, data)) return;
    if (request == 44) {
      covers.receive(result == RESULT_OK && data != null ? data.getData() : null);
      return;
    }
    if (request == 43 && result == RESULT_OK && data != null) {
      look.load(data.getData());
      return;
    }
    if (request != 42 || result != RESULT_OK || data == null || data.getData() == null) return;
    query = "";
    page = 0;
    Uri uri = data.getData();
    if (!"content".equals(uri.getScheme())) return;
    for (Item i : Item.all(prefs))
      if (i.kind.equals("File") && i.target.equals(uri.toString())) {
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

  List<Item> appsList() {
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
        if (saved.kind.equals("App") && saved.target.equals(id)) {
          i = saved;
          break;
        }
      found.add(i);
    }
    found.sort(Comparator.comparing(i -> i.name, String.CASE_INSENSITIVE_ORDER));
    return found;
  }

  void startApp(String id) {
    ComponentName c = ComponentName.unflattenFromString(id);
    if (c != null)
      launch(
          Intent.makeMainActivity(c)
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
  }

  void launch(Intent i) {
    try {
      startActivity(i);
    } catch (RuntimeException e) {
      say("Unavailable on this device. Check the app or system settings.");
    }
  }

  @Override
  public void onRequestPermissionsResult(int code, String[] names, int[] grants) {
    super.onRequestPermissionsResult(code, names, grants);
    if (code == 88) {
      boolean ok = grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED;
      prefs.edit().putBoolean("readEvents", ok).apply();
      if (!ok) say("Calendar access is off. You can allow it in Android app permissions.");
      draw();
    }
  }

  private void options() {
    body.addView(cap("TODAY"));
    option("Name  ·  " + prefs.getString("nickname", "Set a nickname"), this::name);
    option("Automatic progress", () -> Progress.settings(this));
    option("Add a widget", widgets::add);
    option(
        "Home previews",
        () -> {
          boolean[] picks = {
            prefs.getBoolean("showAgenda", true),
            prefs.getBoolean("showMail", false),
            prefs.getBoolean("pip", true),
            prefs.getBoolean("intentions", true),
            prefs.getBoolean("resumeBook", true)
          };
          new AlertDialog.Builder(this)
              .setTitle("Show on Today")
              .setMultiChoiceItems(
                  new String[] {
                    "Calendar events",
                    "Saved email subjects",
                    "Pip the reading cat",
                    "Intention and focus",
                    "Continue reading"
                  },
                  picks,
                  (d, n, c) -> picks[n] = c)
              .setNegativeButton("Cancel", null)
              .setPositiveButton(
                  "Save",
                  (d, n) -> {
                    prefs
                        .edit()
                        .putBoolean("showAgenda", picks[0])
                        .putBoolean("showMail", picks[1])
                        .putBoolean("pip", picks[2])
                        .putBoolean("intentions", picks[3])
                        .putBoolean("resumeBook", picks[4])
                        .apply();
                    draw();
                  })
              .show();
        });
    gap(body, 18);
    body.addView(cap("APPEARANCE"));
    gap(body, 6);
    look.settings();
    gap(body, 20);
    body.addView(cap("AI MESSAGES"));
    coach.settings();
    hint(
        body,
        "Connect your own provider for a short message on Today and suggested steps in task menus."
            + " Tap the message to request an update. API charges may apply.");
    gap(body, 20);
    body.addView(cap("HOME"));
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
    for (Shortcut s : new Shortcut[] {Shortcut.CALENDAR, Shortcut.MAIL}) {
      option(
          s.title + "  ·  " + prefs.getString(s.key + "Label", s.local),
          () ->
              choose(
                  s.title,
                  new String[] {s.local, "Choose an app…"},
                  k -> {
                    if (k == 0) setShortcut(s, "Auto", s.local);
                    else {
                      choosing = s;
                      tab = 4;
                      query = "";
                      page = 0;
                    }
                    draw();
                  }));
    }
    hint(
        body,
        "Notes and Library show previews. Hold either shortcut to open the native app, or hold New"
            + " note for Folio’s editor.");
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
    body.addView(cap("FOLIO   /   1.4"));
    hint(
        body,
        "Folio keeps notes and tasks on this device. Export important notes before uninstalling."
            + " Preview PDFs here or open your reader. Display refresh and pen speed depend on your"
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

  void option(String s, Runnable fn) {
    TextView v = button(s, 0, null, fn);
    v.setGravity(START | CENTER_VERTICAL);
    v.setMinHeight(dp(60));
    v.setTextSize(18);
    body.addView(v);
    rule(body, ruleColor);
  }
}
