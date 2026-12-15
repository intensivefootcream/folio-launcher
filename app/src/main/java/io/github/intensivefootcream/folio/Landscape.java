package io.github.intensivefootcream.folio;

import android.graphics.*;
import android.view.View;
import java.util.Random;

/** A static pen-and-ink vignette. Same contours on each redraw. */
@android.annotation.SuppressLint(
    "ViewConstructor") // Drawn programmatically, never inflated from XML.
final class Landscape extends View {
  private static final int[] FAR =
      new int[] {
        4, 75, 31, 66, 54, 49, 66, 54, 84, 42, 99, 47, 133, 22, 148, 34, 152, 34, 174, 51, 193, 44,
        220, 63, 255, 73
      };
  private static final int[] NEAR =
      new int[] {
        8, 76, 45, 68, 82, 57, 101, 63, 124, 57, 154, 66, 186, 57, 215, 48, 236, 56, 255, 75
      };
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Random rng = new Random();
  private final Path b = new Path(), bank = new Path();

  static final String[] ART = {
    "Mountain lake",
    "Sailing boats",
    "Pine forest",
    "Copenhagen",
    "Night sky",
    "Dunes",
    "No illustration",
    "My image"
  };
  private final int style, accent, background, ink;
  private final Bitmap custom;
  private final RectF target = new RectF();
  private final ColorMatrixColorFilter gray;

  Landscape(Paper context, int style, Bitmap custom) {
    super(context);
    this.style = style;
    this.accent = context.accent();
    background = context.paperColor;
    ink = context.inkColor;
    this.custom = custom;
    ColorMatrix matrix = new ColorMatrix();
    matrix.setSaturation(0);
    gray = new ColorMatrixColorFilter(matrix);
  }

  @Override
  protected void onDraw(Canvas c) {
    rng.setSeed(624);
    float s = Math.min(getWidth() / 260f, getHeight() / 108f);
    c.translate(getWidth() - 260 * s, (getHeight() - 108 * s) / 2);
    c.scale(s, s);
    p.setColor(accent);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(1.15f);
    if (style == 7 && custom != null) {
      float ratio = Math.min(260f / custom.getWidth(), 108f / custom.getHeight());
      float w = custom.getWidth() * ratio, h = custom.getHeight() * ratio;
      target.set((260 - w) / 2, (108 - h) / 2, (260 + w) / 2, (108 + h) / 2);
      p.setFilterBitmap(true);
      if (accent == ink) p.setColorFilter(gray);
      c.drawBitmap(custom, null, target, p);
      return;
    }
    if (style == 6) return;
    if (style >= 1 && style <= 5) {
      scene(c);
      return;
    }
    if (accent != ink) {
      p.setColor(background == Color.BLACK ? 0xffffaa71 : 0xffcc592b);
      p.setStyle(Paint.Style.FILL);
      c.drawCircle(181, 32, 19, p);
      p.setStyle(Paint.Style.STROKE);
      p.setColor(accent);
    }
    c.drawCircle(181, 32, 19, p);
    for (int i = 0; i < 3; i++) {
      int x = 65 + i * 16, y = i == 1 ? 20 : 28 + i * 2;
      b.reset();
      b.moveTo(x, y);
      b.rQuadTo(4, -1, 7, 3);
      b.rQuadTo(3, -5, 7, -5);
      c.drawPath(b, p);
    }
    ridge(c, FAR, 5);
    ridge(c, NEAR, 3);
    p.setStyle(Paint.Style.FILL);
    c.drawRect(0, 76, 260, 108, paper());
    p.setColor(accent);
    c.drawRect(15, 76, 249, 77, p);
    for (int i = 0; i < 70; i++) {
      float y = 78 + rng.nextFloat() * 24, x = 129 + (rng.nextFloat() - .5f) * (215 - 5 * (y - 78));
      c.drawRect(x, y, x + 2 + rng.nextFloat() * 18, y + .8f, p);
    }
    for (int side = 0; side < 2; side++) {
      c.save();
      if (side == 1) {
        c.translate(260, 5);
        c.scale(-1, 1);
      }
      bank.reset();
      bank.moveTo(0, 76);
      bank.lineTo(27, 65);
      bank.lineTo(96, 80);
      bank.lineTo(20, 80);
      bank.close();
      c.drawPath(bank, p);
      for (int i = 0; i < 39; i++) {
        float x = 8 + rng.nextFloat() * 67, h = (.15f + rng.nextFloat() * .52f) * (80 - x), y = 76;
        c.drawRect(x - .65f, y - h, x + .65f, y, p);
        for (float a = 1; a < h; a += 1.3f) {
          float w = a * (.07f + rng.nextFloat() * .12f);
          c.drawLine(x - w, y - h + a + 2, x, y - h + a, p);
          c.drawLine(x + w, y - h + a + 2, x, y - h + a, p);
        }
      }
      c.restore();
    }
  }

  private Paint paper() {
    p.setColor(background);
    return p;
  }

  private void ridge(Canvas c, int[] pts, int step) {
    Path path = new Path();
    path.moveTo(pts[0], 78);
    for (int i = 2; i < pts.length; i += 2) {
      for (int x = pts[i - 2]; x < pts[i]; x += 2) {
        float y =
            pts[i - 1]
                + (float) (pts[i + 1] - pts[i - 1]) * (x - pts[i - 2]) / (pts[i] - pts[i - 2])
                + rng.nextFloat() * 2;
        path.lineTo(x, y);
      }
    }
    path.lineTo(pts[pts.length - 2], 78);
    path.close();
    p.setStyle(Paint.Style.FILL);
    c.drawPath(path, paper());
    p.setStyle(Paint.Style.STROKE);
    p.setColor(accent);
    c.drawPath(path, p);
    c.save();
    c.clipPath(path);
    p.setStrokeWidth(.8f);
    for (int x = 0; x < 270; x += step) {
      float len = rng.nextInt(20) + 8;
      c.drawLine(x, 78, x + len, 78 - len * 1.35f, p);
      if (x > 128 && x < 165) c.drawLine(x, 65, x + 12, 32, p);
    }
    c.restore();
    p.setStrokeWidth(1.15f);
  }

  private void line(Canvas c, float x, float y, float end, float top) {
    c.drawLine(x, y, end, top, p);
  }

  private void water(Canvas c) {
    p.setStrokeWidth(1);
    for (int i = 0; i < 72; i++) {
      float y = 81 + rng.nextFloat() * 22;
      float x = 118 + (rng.nextFloat() - .5f) * (233 - 4 * (y - 81));
      line(c, x, y, x + 3 + rng.nextInt(19), y);
    }
  }

  private void sun(Canvas c, int x, int y, int r) {
    p.setStyle(Paint.Style.FILL);
    p.setColor(accent == ink ? background : 0xffcb5423);
    c.drawCircle(x, y, r, p);
    p.setColor(accent);
    p.setStyle(Paint.Style.STROKE);
    c.drawCircle(x, y, r, p);
  }

  private void ship(Canvas c, int x, int y, int h) {
    c.save();
    c.translate(x, y);
    float a = h / 60f;
    c.scale(a, a);
    p.setStrokeWidth(1.7f);
    line(c, 0, 0, 0, -60);
    b.reset();
    b.moveTo(-2, -56);
    b.lineTo(-27, -9);
    b.lineTo(-2, -9);
    b.close();
    c.drawPath(b, p);
    b.reset();
    b.moveTo(3, -48);
    b.lineTo(22, -9);
    b.lineTo(3, -9);
    b.close();
    p.setStyle(Paint.Style.FILL);
    c.drawPath(b, p);
    b.reset();
    b.moveTo(-33, -6);
    b.lineTo(30, -6);
    b.lineTo(22, 0);
    b.lineTo(-26, 0);
    b.close();
    c.drawPath(b, p);
    p.setStyle(Paint.Style.STROKE);
    c.restore();
  }

  private void scene(Canvas c) {
    switch (style) {
      case 1:
        sun(c, 181, 30, 17);
        line(c, 4, 78, 255, 78);
        ship(c, 76, 80, 52);
        ship(c, 137, 77, 68);
        ship(c, 217, 79, 31);
        water(c);
        break;
      case 2:
        sun(c, 113, 29, 21);
        for (int i = 0; i < 30; i++) {
          float x = 10 + i * 8, y = 84 + 8 * (float) Math.sin(i / 5f);
          int h = 17 + rng.nextInt(28) + (int) Math.abs(i - 14) * 2;
          p.setStrokeWidth(i % 3 == 0 ? 1.8f : 1.1f);
          line(c, x, y, x, y - h);
          for (int k = 3; k < h - 4; k += 2) {
            float w = k * (.11f + rng.nextFloat() * .13f);
            line(c, x - w, y - h + k + 5, x, y - h + k);
            line(c, x, y - h + k, x + w, y - h + k + 5);
          }
        }
        b.reset();
        b.moveTo(4, 86);
        b.cubicTo(98, 109, 144, 61, 257, 86);
        c.drawPath(b, p);
        break;
      case 3:
        sun(c, 196, 26, 15);
        for (int i = 0; i < 8; i++) {
          int x = 13 + 29 * i, top = 39 + rng.nextInt(16);
          b.reset();
          b.moveTo(x, 79);
          b.lineTo(x, top);
          b.lineTo(x + 14, top - (i == 4 ? 34 : 12));
          b.lineTo(x + 28, top);
          b.lineTo(x + 28, 79);
          b.close();
          c.drawPath(b, p);
          line(c, x, top, x + 28, top);
          for (int row = top + 6; row < 75; row += 10)
            for (int col = 5; col < 26; col += 8) c.drawRect(x + col, row, x + col + 3, row + 5, p);
        }
        line(c, 0, 79, 260, 79);
        water(c);
        break;
      case 4:
        for (int i = 0; i < 33; i++) {
          int x = 5 + rng.nextInt(247), y = 8 + rng.nextInt(55);
          int r = i % 6 == 0 ? 3 : 1;
          line(c, x - r, y, x + r, y);
          line(c, x, y - r, x, y + r);
        }
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(176, 31, 20, p);
        c.drawCircle(184, 25, 18, paper());
        p.setColor(accent);
        p.setStyle(Paint.Style.STROKE);
        c.translate(0, 16);
        ridge(c, FAR, 3);
        ridge(c, NEAR, 2);
        break;
      case 5:
        sun(c, 100, 38, 25);
        for (int k = 0; k < 4; k++) {
          int y = 66 + 9 * k;
          b.reset();
          b.moveTo(3, y);
          b.cubicTo(70, y - (k % 2 == 0 ? 55 : 16), 163, y + 26, 257, y - 12);
          b.lineTo(257, 105);
          b.lineTo(3, 105);
          b.close();
          p.setStyle(Paint.Style.FILL);
          c.drawPath(b, paper());
          p.setColor(accent);
          p.setStyle(Paint.Style.STROKE);
          b.reset();
          b.moveTo(3, y);
          b.cubicTo(70, y - (k % 2 == 0 ? 55 : 16), 163, y + 26, 257, y - 12);
          c.drawPath(b, p);
        }
        break;
    }
  }
}
