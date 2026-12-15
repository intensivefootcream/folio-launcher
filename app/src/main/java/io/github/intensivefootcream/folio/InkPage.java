package io.github.intensivefootcream.folio;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.io.*;
import java.util.ArrayList;

/** A single ruled sheet in fixed coordinates, letterboxed across rotations. */
@android.annotation.SuppressLint({"ViewConstructor", "ClickableViewAccessibility"})
final class InkPage extends View {
  private static final int W = 1200, H = 1600, VERSION = 1;

  private static class Stroke {
    final boolean white;
    final Path path = new Path();
    final ArrayList<PointF> points = new ArrayList<>();

    Stroke(boolean white) {
      this.white = white;
    }

    void add(float x, float y) {
      if (points.isEmpty()) {
        path.moveTo(x, y);
        path.lineTo(x + .1f, y);
      } else path.lineTo(x, y);
      points.add(new PointF(x, y));
    }
  }

  private final ArrayList<Stroke> lines = new ArrayList<>(), undone = new ArrayList<>();
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Runnable changed;
  private int active = -1;
  private float scale, ox, oy;
  static final String[] TEMPLATES = {"Ruled", "Dot grid", "Blank", "Daily reflection", "Gratitude"};
  private int template;

  void template(int index) {
    template = index;
    invalidate();
  }

  boolean eraser, stylus;

  InkPage(Context c, Runnable changed) {
    super(c);
    this.changed = changed;
    setBackgroundColor(((Paper) c).dark ? Color.BLACK : 0xffeeeeee);
    setContentDescription("Handwriting page");
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
  }

  boolean hasInk() {
    return lines.stream().anyMatch(s -> !s.white && !s.points.isEmpty());
  }

  void undo() {
    if (!lines.isEmpty() && active == -1) {
      undone.add(lines.remove(lines.size() - 1));
      invalidate();
      changed.run();
    }
  }

  void redo() {
    if (!undone.isEmpty() && active == -1) {
      lines.add(undone.remove(undone.size() - 1));
      invalidate();
      changed.run();
    }
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldW, int oldH) {
    scale = Math.min(w / (float) W, h / (float) H);
    ox = (w - scale * W) / 2;
    oy = (h - scale * H) / 2;
  }

  @Override
  protected void onDraw(Canvas c) {
    c.save();
    c.translate(ox, oy);
    c.scale(scale, scale);
    sheet(c, ((Paper) getContext()).dark);
    c.restore();
  }

  private void sheet(Canvas c, boolean dark) {
    c.clipRect(0, 0, W, H);
    c.drawColor(dark ? Color.BLACK : Color.WHITE);
    guide(c, template, dark);
    p.setStyle(Paint.Style.STROKE);
    for (Stroke s : lines) {
      p.setColor(s.white != dark ? Color.WHITE : Color.BLACK);
      p.setStrokeWidth(s.white ? 40 : 4);
      c.drawPath(s.path, p);
    }
  }

  static void guide(Canvas c, int index, boolean dark) {
    if (index == 2) return;
    Paint lines = new Paint(Paint.ANTI_ALIAS_FLAG);
    lines.setColor(dark ? 0xff606060 : 0xffc7c7c7);
    lines.setStrokeWidth(1.7f);
    if (index == 1) {
      for (int y = 64; y < H; y += 48)
        for (int x = 48; x < W; x += 48) c.drawCircle(x, y, 3.2f, lines);
      return;
    }
    if (index == 0) {
      for (int y = 100; y < H; y += 64) c.drawLine(36, y, W - 36, y, lines);
      return;
    }
    Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    text.setTypeface(Typeface.SERIF);
    text.setTextSize(37);
    text.setColor(dark ? Color.WHITE : Color.BLACK);
    String[] prompts =
        index == 3
            ? new String[] {
              "What mattered today?", "What did I learn?", "What can wait until tomorrow?"
            }
            : new String[] {
              "One small thing I enjoyed",
              "Someone I appreciated",
              "A kindness I can offer tomorrow"
            };
    for (int i = 0; i < 3; i++) {
      int top = 82 + i * 512;
      c.drawText(prompts[i], 42, top, text);
      for (int k = 1; k <= 6; k++) c.drawLine(36, top + 64 * k, W - 36, top + 64 * k, lines);
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent e) {
    int action = e.getActionMasked(), idx = e.getActionIndex();
    if (action == MotionEvent.ACTION_CANCEL) {
      active = -1;
      changed.run();
      return true;
    }
    if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
      int tool = e.getToolType(idx);
      if (action == MotionEvent.ACTION_DOWN) active = -1;
      if (active != -1
          || (stylus
              && tool != MotionEvent.TOOL_TYPE_STYLUS
              && tool != MotionEvent.TOOL_TYPE_ERASER)) return true;
      if (e.getX(idx) < ox
          || e.getY(idx) < oy
          || e.getX(idx) > ox + scale * W
          || e.getY(idx) > oy + scale * H) return true;
      active = e.getPointerId(idx);
      undone.clear();
      lines.add(new Stroke(eraser || tool == MotionEvent.TOOL_TYPE_ERASER));
    }
    if (active == -1) return true;
    int n = e.findPointerIndex(active);
    if (n < 0) return true;
    Stroke s = lines.get(lines.size() - 1);
    for (int j = 0; j < e.getHistorySize(); j++)
      s.add((e.getHistoricalX(n, j) - ox) / scale, (e.getHistoricalY(n, j) - oy) / scale);
    s.add((e.getX(n) - ox) / scale, (e.getY(n) - oy) / scale);
    invalidate();
    if (action == MotionEvent.ACTION_UP
        || (action == MotionEvent.ACTION_POINTER_UP && e.getPointerId(idx) == active)) {
      active = -1;
      changed.run();
    }
    return true;
  }

  void write(DataOutputStream d) throws IOException {
    d.writeInt(VERSION);
    d.writeInt(lines.size());
    for (Stroke s : lines) {
      d.writeBoolean(s.white);
      d.writeInt(s.points.size());
      for (PointF point : s.points) {
        d.writeFloat(point.x);
        d.writeFloat(point.y);
      }
    }
  }

  void load(DataInputStream d) throws IOException {
    if (d.readInt() != VERSION) throw new IOException();
    int count = d.readInt();
    for (int k = 0; k < count; k++) {
      Stroke s = new Stroke(d.readBoolean());
      int n = d.readInt();
      for (int j = 0; j < n; j++) s.add(d.readFloat(), d.readFloat());
      lines.add(s);
    }
  }

  void export(OutputStream out) throws IOException {
    Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
    try {
      sheet(new Canvas(b), false);
      if (!b.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException();
    } finally {
      b.recycle();
    }
  }
}
