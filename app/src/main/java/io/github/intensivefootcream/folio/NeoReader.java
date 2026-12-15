package io.github.intensivefootcream.folio;

import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import java.util.regex.*;

/** Optional read-only book position on firmware exposing the Onyx metadata provider. */
final class NeoReader {
  private static final String AUTHORITY = "com.onyx.content.database.ContentProvider";
  private static final Uri URI = Uri.parse("content://" + AUTHORITY + "/Metadata");
  private static final Pattern POSITION =
      Pattern.compile("\\s*([0-9]{1,8})\\s*/\\s*([0-9]{1,8})\\s*");
  final int page, total;

  NeoReader(int page, int total) {
    this.page = page;
    this.total = total;
  }

  static boolean supported(Context c) {
    try {
      ProviderInfo provider = c.getPackageManager().resolveContentProvider(AUTHORITY, 0);
      return provider != null
          && provider.exported
          && provider.enabled
          && (provider.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0
          && (provider.readPermission == null
              || c.checkSelfPermission(provider.readPermission)
                  == PackageManager.PERMISSION_GRANTED);
    } catch (RuntimeException denied) {
      return false;
    }
  }

  static NeoReader latest(Cursor rows) {
    if (rows == null) return null;
    int position = rows.getColumnIndexOrThrow("progress"),
        time = rows.getColumnIndexOrThrow("lastAccess"),
        status = rows.getColumnIndexOrThrow("status");
    long newest = 0;
    NeoReader last = null;
    while (rows.moveToNext()) {
      if (rows.getInt(status) != 0 || rows.isNull(time) || rows.isNull(position)) continue;
      long stamp = rows.getLong(time);
      if (stamp <= newest) continue;
      String s = rows.getString(position);
      if (s == null || s.length() > 48) continue;
      Matcher m = POSITION.matcher(s);
      if (!m.matches()) continue;
      int page = Integer.parseInt(m.group(1)), total = Integer.parseInt(m.group(2));
      if (page <= 0 || page > total) continue;
      last = new NeoReader(page, total);
      newest = stamp;
    }
    return last;
  }

  static NeoReader read(Context c) {
    if (!supported(c)) return null;
    try (Cursor rows =
        c.getContentResolver()
            .query(URI, new String[] {"progress", "lastAccess", "status"}, null, null, null)) {
      return latest(rows);
    } catch (RuntimeException denied) {
      return null;
    }
  }
}
