package io.github.intensivefootcream.folio;

import static android.view.Gravity.*;
import static android.view.ViewGroup.LayoutParams.*;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

abstract class Paper extends Activity {
  static final int INK = 0xff121212, WHITE = Color.WHITE, GREY = 0xff505050, RULE = 0xffb0b0b0;
  SharedPreferences prefs;
  static final String[] PALETTES = {
    "Monochrome", "Baltic blue", "Pine green", "Terracotta", "Mulberry"
  };
  static final int[] ACCENTS = {INK, 0xff194b82, 0xff125442, 0xff943618, 0xff662c66};
  static final String[] FONTS = {
    "Classic",
    "Sans serif",
    "Book serif",
    "Condensed",
    "Monospace",
    "Literata",
    "Atkinson Hyperlegible",
    "Literata + Atkinson"
  };

  int accent() {
    return ACCENTS[prefs.getInt("palette", 0)];
  }

  Typeface font(boolean headline) {
    return fontFor(prefs.getInt("face", 7), headline);
  }

  Typeface fontFor(int face, boolean headline) {
    switch (face) {
      case 5:
        return getResources().getFont(R.font.literata);
      case 6:
        return getResources().getFont(R.font.atkinson);
      case 7:
        return getResources().getFont(headline ? R.font.literata : R.font.atkinson);
      case 1:
        return Typeface.SANS_SERIF;
      case 2:
        return Typeface.SERIF;
      case 3:
        return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
      case 4:
        return Typeface.MONOSPACE;
      default:
        return headline ? Typeface.SERIF : Typeface.SANS_SERIF;
    }
  }

  LinearLayout root;

  int dp(float x) {
    return Math.round(x * getResources().getDisplayMetrics().density);
  }

  int width() {
    return getResources().getConfiguration().screenWidthDp;
  }

  int height() {
    return getResources().getConfiguration().screenHeightDp;
  }

  void say(String s) {
    Toast.makeText(this, s, Toast.LENGTH_LONG).show();
  }

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getSharedPreferences("paper", MODE_PRIVATE);
    root = col();
    setContentView(root);
    if (Build.VERSION.SDK_INT >= 30) {
      getWindow().setDecorFitsSystemWindows(false);
      root.setOnApplyWindowInsetsListener(
          (v, i) -> {
            Insets s =
                i.getInsets(
                    WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout()
                        | WindowInsets.Type.ime());
            v.setPadding(s.left, s.top, s.right, s.bottom);
            return i;
          });
    }
    bars();
  }

  void bars() {
    if (prefs.getBoolean("clean", true))
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
  }

  LinearLayout col() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  LinearLayout row() {
    LinearLayout l = new LinearLayout(this);
    l.setGravity(CENTER_VERTICAL);
    return l;
  }

  void grow(LinearLayout l, View v) {
    boolean h = l.getOrientation() == LinearLayout.HORIZONTAL;
    l.addView(v, new LinearLayout.LayoutParams(h ? 0 : MATCH_PARENT, h ? WRAP_CONTENT : 0, 1));
  }

  void pad(View v, int x, int y) {
    v.setPadding(dp(x), dp(y), dp(x), dp(y));
  }

  void gap(LinearLayout l, int n) {
    l.addView(new Space(this), dp(n), dp(n));
  }

  void rule(LinearLayout l, int color) {
    View v = new View(this);
    v.setBackgroundColor(color);
    boolean h = l.getOrientation() == LinearLayout.HORIZONTAL;
    l.addView(v, h ? dp(1) : MATCH_PARENT, h ? MATCH_PARENT : dp(1));
  }

  TextView label(String t, int size) {
    TextView v = new TextView(this);
    v.setText(t);
    v.setTypeface(font(false));
    v.setTextSize(size);
    v.setTextColor(INK);
    v.setGravity(CENTER_VERTICAL);
    v.setIncludeFontPadding(false);
    return v;
  }

  TextView title(String t, int size) {
    TextView v = label(t, size);
    v.setTypeface(font(true));
    v.setTextColor(accent());
    return v;
  }

  TextView cap(String t) {
    TextView v = label(t, 12);
    v.setLetterSpacing(.13f);
    v.setTypeface(font(false), Typeface.BOLD);
    v.setTextColor(accent());
    return v;
  }

  GradientDrawable bg(int color, boolean border) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    if (border) {
      g.setStroke(dp(1), INK);
      g.setCornerRadius(dp(5));
    }
    return g;
  }

  void click(View v, Runnable fn, int normal, boolean border) {
    StateListDrawable s = new StateListDrawable();
    int down = normal == accent() ? 0xff444444 : 0xffdddddd;
    s.addState(new int[] {android.R.attr.state_pressed}, bg(down, border));
    s.addState(new int[] {android.R.attr.state_focused}, bg(down, border));
    s.addState(new int[] {}, bg(normal, border));
    v.setBackground(s);
    v.setFocusable(true);
    v.setOnClickListener(x -> fn.run());
  }

  TextView button(String t, int icon, String desc, Runnable fn) {
    TextView v = label(t, 16);
    v.setMinWidth(dp(48));
    v.setMinHeight(dp(50));
    v.setGravity(CENTER);
    if (icon != 0) {
      Drawable d = getDrawable(icon).mutate();
      d.setTint(accent());
      d.setBounds(0, 0, dp(22), dp(22));
      v.setCompoundDrawables(d, null, null, null);
      v.setCompoundDrawablePadding(t.isEmpty() ? 0 : dp(10));
    }
    if (desc != null) v.setContentDescription(desc);
    click(v, fn, WHITE, false);
    pad(v, t.isEmpty() ? 13 : 8, 0);
    return v;
  }

  TextView icon(int res, String desc, Runnable fn) {
    return button("", res, desc, fn);
  }

  TextView action(String t, int res, Runnable fn, boolean black) {
    TextView v = button(t, res, null, fn);
    click(v, fn, black ? accent() : WHITE, true);
    if (black) {
      v.setTextColor(WHITE);
      v.setCompoundDrawableTintList(ColorStateList.valueOf(WHITE));
    }
    return v;
  }

  EditText input(String hint) {
    EditText e = new EditText(this);
    e.setTypeface(font(false));
    e.setHint(hint);
    e.setTextColor(INK);
    e.setHintTextColor(GREY);
    e.setSingleLine();
    e.setTextSize(18);
    e.setMinHeight(dp(52));
    return e;
  }

  void hideKeys() {
    getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(), 0);
  }

  void choose(String heading, String[] labels, java.util.function.IntConsumer selected) {
    new AlertDialog.Builder(this)
        .setTitle(heading)
        .setItems(labels, (d, i) -> selected.accept(i))
        .setNegativeButton("Cancel", null)
        .show();
  }
}
