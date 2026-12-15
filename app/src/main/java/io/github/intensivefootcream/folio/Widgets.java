package io.github.intensivefootcream.folio;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** One stable Android host. Widgets and their settings live with the provider. */
final class Widgets {
  static final int BIND = 51, CONFIG = 52;
  private static final int HOST = 1329;
  private final Home h;
  private final AppWidgetManager manager;
  private final AppWidgetHost host;
  private boolean listening;

  Widgets(Home h) {
    this.h = h;
    manager = AppWidgetManager.getInstance(h);
    host = new AppWidgetHost(h, HOST);
  }

  void start() {
    try {
      host.startListening();
      listening = true;
    } catch (RuntimeException ignored) {
      listening = false;
    }
  }

  void stop() {
    try {
      if (listening) host.stopListening();
    } catch (RuntimeException ignored) {
    }
    listening = false;
  }

  List<Integer> ids() {
    List<Integer> out = new ArrayList<>();
    for (String id : h.prefs.getString("widgets", "").split(","))
      if (!id.isEmpty()) out.add(Integer.valueOf(id));
    return out;
  }

  private void save(List<Integer> ids) {
    h.prefs.edit().putString("widgets", android.text.TextUtils.join(",", ids)).apply();
  }

  private String name(AppWidgetProviderInfo info) {
    try {
      return info.loadLabel(h.getPackageManager()).toString();
    } catch (RuntimeException e) {
      return info.provider.getShortClassName();
    }
  }

  void add() {
    List<AppWidgetProviderInfo> all = new ArrayList<>();
    try {
      for (AppWidgetProviderInfo w : manager.getInstalledProviders()) {
        if ((w.widgetCategory & AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0
            && (w.widgetFeatures & AppWidgetProviderInfo.WIDGET_FEATURE_HIDE_FROM_PICKER) == 0)
          all.add(w);
      }
    } catch (RuntimeException ignored) {
    }
    if (all.isEmpty()) {
      h.say("No Home widgets available. Check installed apps or your tablet’s Home settings.");
      return;
    }
    all.sort(Comparator.comparing(this::name, String.CASE_INSENSITIVE_ORDER));
    String[] labels = new String[all.size()];
    for (int k = 0; k < all.size(); k++) {
      AppWidgetProviderInfo info = all.get(k);
      String app = info.provider.getPackageName();
      try {
        app =
            h.getPackageManager()
                .getApplicationLabel(h.getPackageManager().getApplicationInfo(app, 0))
                .toString();
      } catch (Exception ignored) {
      }
      String label = name(info);
      labels[k] = app.equalsIgnoreCase(label) ? app : app + "  ·  " + label;
    }
    h.choose("Add a widget", labels, n -> bind(all.get(n)));
  }

  private int pending() {
    return h.prefs.getInt("widgetPending", -1);
  }

  private void discard() {
    int id = pending();
    h.prefs.edit().remove("widgetPending").apply();
    if (id != -1 && !ids().contains(id)) delete(id);
  }

  private void delete(int id) {
    try {
      host.deleteAppWidgetId(id);
    } catch (RuntimeException ignored) {
    }
    h.prefs.edit().remove("size-" + id).apply();
  }

  private void bind(AppWidgetProviderInfo info) {
    discard();
    try {
      int id = host.allocateAppWidgetId();
      h.prefs.edit().putInt("widgetPending", id).apply();
      Bundle options = new Bundle();
      options.putInt(
          AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
          AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);
      if (manager.bindAppWidgetIdIfAllowed(id, info.provider, options)) configure(id);
      else
        h.startActivityForResult(
            new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, options),
            BIND);
    } catch (RuntimeException e) {
      discard();
      h.say("Android could not bind this widget. Check Home settings.");
    }
  }

  boolean result(int request, int result, Intent data) {
    if (request != BIND && request != CONFIG) return false;
    int id = pending();
    if (id < 0) return true;
    if (result != Activity.RESULT_OK
        || data != null && data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id) != id) {
      discard();
      return true;
    }
    if (request == BIND) configure(id);
    else commit(id);
    return true;
  }

  private void configure(int id) {
    try {
      AppWidgetProviderInfo info = manager.getAppWidgetInfo(id);
      if (info == null) {
        discard();
        h.say("Widget unavailable.");
        return;
      }
      if (info.configure == null) commit(id);
      else host.startAppWidgetConfigureActivityForResult(h, id, 0, CONFIG, null);
    } catch (RuntimeException e) {
      discard();
      h.say("Widget configuration is unavailable.");
    }
  }

  private void commit(int id) {
    List<Integer> widgets = ids();
    if (!widgets.contains(id)) widgets.add(id);
    save(widgets);
    h.prefs.edit().remove("widgetPending").apply();
    h.go(0);
  }

  private AppWidgetProviderInfo info(int id) {
    try {
      return manager.getAppWidgetInfo(id);
    } catch (RuntimeException e) {
      return null;
    }
  }

  private void options(int id, String name) {
    h.choose(
        name,
        new String[] {"Small", "Medium", "Large", "Move up", "Move down", "Remove from Today"},
        n -> {
          List<Integer> order = ids();
          int index = order.indexOf(id);
          if (index < 0) return;
          if (n < 3) h.prefs.edit().putInt("size-" + id, new int[] {112, 220, 360}[n]).apply();
          if (n == 3 && index > 0) Collections.swap(order, index, index - 1);
          if (n == 4 && index + 1 < order.size()) Collections.swap(order, index, index + 1);
          if (n == 5) {
            order.remove(index);
            delete(id);
          }
          save(order);
          h.draw();
        });
  }

  void render(LinearLayout body) {
    for (int id : ids()) {
      AppWidgetProviderInfo provider = info(id);
      String label = provider == null ? "Widget unavailable" : name(provider);
      LinearLayout top = h.row();
      body.addView(top);
      h.grow(top, h.cap(label.toUpperCase(Locale.ROOT)));
      top.addView(h.icon(R.drawable.more, "Options for " + label, () -> options(id, label)));
      h.rule(body, h.ruleColor);
      if (provider == null) continue;
      try {
        AppWidgetHostView v = host.createView(h, id, provider);
        int height =
            h.prefs.getInt(
                "size-" + id,
                Math.min(
                    400,
                    Math.max(
                        160,
                        Math.round(
                            provider.minHeight / h.getResources().getDisplayMetrics().density))));
        body.addView(v, ViewGroup.LayoutParams.MATCH_PARENT, h.dp(height));
        v.addOnLayoutChangeListener(
            (view, l, t, r, b, ol, ot, or, ob) -> {
              if (r - l <= 0 || b - t <= 0 || r - l == or - ol && b - t == ob - ot) return;
              float density = h.getResources().getDisplayMetrics().density;
              int width = Math.round((r - l) / density);
              try {
                v.updateAppWidgetSize(null, width, height, width, height);
              } catch (RuntimeException ignored) {
              }
            });
      } catch (RuntimeException e) {
        h.hint(body, "This widget could not load.");
      }
    }
  }
}
