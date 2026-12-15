package io.github.intensivefootcream.folio;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.Random;

/** A static pen-and-ink vignette. Same contours on each redraw. */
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

  Landscape(Context context) {
    super(context);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  @Override
  protected void onDraw(Canvas c) {
    rng.setSeed(624);
    float s = Math.min(getWidth() / 260f, getHeight() / 108f);
    c.translate(getWidth() - 260 * s, (getHeight() - 108 * s) / 2);
    c.scale(s, s);
    p.setColor(Paper.INK);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(1.15f);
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
    p.setColor(Paper.INK);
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
    p.setColor(Color.WHITE);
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
    p.setColor(Paper.INK);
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
}
