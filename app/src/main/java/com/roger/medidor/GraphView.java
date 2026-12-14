package com.roger.medidor;
import android.content.Context; import android.graphics.*; import android.view.View;

public class GraphView extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  GraphView(Context c) { super(c); }
  @Override protected void onDraw(Canvas c) {
    float dp = getResources().getDisplayMetrics().density, left = 40 * dp, top = 10 * dp;
    float w = getWidth() - left - 10 * dp, h = getHeight() - top - 20 * dp, max = 10;
    for (int i = 0; i <= 60; i++) max = Math.max(max, Math.max(SpeedService.down[i], SpeedService.up[i]));
    p.setStyle(Paint.Style.FILL); p.setColor(Color.GRAY); p.setTextSize(11 * dp);
    for (int i = 0; i <= 5; i++) c.drawText(String.valueOf((int) (max * i / 5)), 4 * dp, top + h - h * i / 5, p);
    for (int i = 0; i <= 60; i += 10) c.drawText(String.valueOf(i), left + w * i / 60 - 5 * dp, top + h + 14 * dp, p);
    c.drawText("KB/s", 4 * dp, top + h + 14 * dp, p);
    line(c, SpeedService.down, Color.rgb(74, 122, 188), left, top, w, h, max, dp);
    line(c, SpeedService.up, Color.DKGRAY, left, top, w, h, max, dp);
  }
  private void line(Canvas c, float[] v, int color, float x, float y, float w, float h, float max, float dp) {
    Path path = new Path();
    for (int i = 0; i <= 60; i++) {
      float px = x + w * i / 60, py = y + h - h * v[i] / max;
      if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
    }
    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * dp); p.setColor(color); c.drawPath(path, p);
  }
}
