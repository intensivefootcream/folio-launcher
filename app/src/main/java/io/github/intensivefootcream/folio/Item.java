package io.github.intensivefootcream.folio;

import android.content.SharedPreferences;
import java.util.*;
import org.json.*;

final class Item {
  String key, kind, name, target = "";
  boolean pinned, done;
  long time, completed;
  String due = "", source = "";

  Item(String kind, String name) {
    this.kind = kind;
    this.name = name;
    key = "item-" + UUID.randomUUID();
    time = System.currentTimeMillis();
  }

  boolean note() {
    return kind.equals("Ink") || kind.equals("Text");
  }

  void save(SharedPreferences prefs) {
    JSONArray a =
        new JSONArray()
            .put(kind)
            .put(name)
            .put(target)
            .put(pinned)
            .put(done)
            .put(time)
            .put(due)
            .put(source)
            .put(completed);
    prefs.edit().putString(key, a.toString()).apply();
  }

  static Item read(SharedPreferences prefs, String key) {
    if (key == null) return null;
    try {
      JSONArray a = new JSONArray(prefs.getString(key, "[]"));
      Item i = new Item(a.getString(0), a.getString(1));
      i.key = key;
      i.target = a.getString(2);
      i.pinned = a.getBoolean(3);
      i.done = a.getBoolean(4);
      i.time = a.getLong(5);
      i.due = a.optString(6);
      i.source = a.optString(7);
      i.completed = a.optLong(8);
      return i;
    } catch (JSONException e) {
      return null;
    }
  }

  static List<Item> all(SharedPreferences prefs) {
    List<Item> list = new ArrayList<>();
    for (String key : prefs.getAll().keySet())
      if (key.startsWith("item-")) {
        Item i = read(prefs, key);
        if (i != null) list.add(i);
      }
    list.sort(Comparator.comparingLong((Item i) -> i.time).reversed());
    return list;
  }
}
