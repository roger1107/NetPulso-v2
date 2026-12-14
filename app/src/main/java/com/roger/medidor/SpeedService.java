package com.roger.medidor;
import android.app.*; import android.content.Intent; import android.graphics.*; import android.graphics.drawable.Icon;
import android.net.TrafficStats; import android.os.*;

public class SpeedService extends Service {
  static long start, used; static final float[] down = new float[61], up = new float[61];
  private final Handler h = new Handler(Looper.getMainLooper());
  private long rx, tx, baseline, last;
  private int n; private String today = "";
  private final Runnable tick = new Runnable() { public void run() {
    long r = TrafficStats.getTotalRxBytes(), t = TrafficStats.getTotalTxBytes(), now = SystemClock.elapsedRealtime();
    float s = Math.max(1, now - last) / 1000f;
    float d = Math.max(0, r - rx) / 1024f / s, u = Math.max(0, t - tx) / 1024f / s;
    rx = r; tx = t; last = now; used = Math.max(0, r + t - baseline);
    System.arraycopy(down, 1, down, 0, 60); System.arraycopy(up, 1, up, 0, 60);
    down[60] = d; up[60] = u;
    if (n++ % 10 == 0) {
      long t0 = Usage.day(0), end = System.currentTimeMillis();
      long md = Usage.total(SpeedService.this, Usage.DATA, t0, end), wf = Usage.total(SpeedService.this, Usage.WIFI, t0, end);
      today = md < 0 || wf < 0 ? "Activa el acceso a datos de uso" : "Datos: " + MainActivity.size(md) + "   Wifi: " + MainActivity.size(wf);
    }
    getSystemService(NotificationManager.class).notify(1, build(d, u));
    h.postDelayed(this, 1000);
  }};

  private Notification build(float d, float u) {
    float v = d + u; boolean mb = v >= 1000;
    Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b); Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER); p.setTypeface(Typeface.DEFAULT_BOLD);
    p.setTextSize(56);
    c.drawText(mb ? String.format("%.1f", v / 1024) : String.valueOf((int) v), 48, 52, p);
    p.setTextSize(36); c.drawText(mb ? "MB/s" : "KB/s", 48, 92, p);
    PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Builder(this, "v").setSmallIcon(Icon.createWithBitmap(b))
      .setContentTitle(String.format("Velocidad: %.0f KB/s", v) + signal())
      .setContentText(today)
      .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).build();
  }

  private String signal() {
    android.net.ConnectivityManager cm = getSystemService(android.net.ConnectivityManager.class);
    android.net.NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
    if (c == null || !c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)) return "";
    int dbm = c.getSignalStrength();
    return dbm == Integer.MIN_VALUE ? "" : "   Wifi " + Math.max(0, Math.min(100, (dbm + 100) * 2)) + "%";
  }

  @Override public void onCreate() {
    super.onCreate();
    getSystemService(NotificationManager.class).createNotificationChannel(
      new NotificationChannel("v", "Velocidad", NotificationManager.IMPORTANCE_LOW));
    rx = TrafficStats.getTotalRxBytes(); tx = TrafficStats.getTotalTxBytes();
    baseline = rx + tx; used = 0; start = last = SystemClock.elapsedRealtime();
    startForeground(1, build(0, 0)); h.postDelayed(tick, 1000);
  }
  @Override public int onStartCommand(Intent i, int f, int id) { return START_STICKY; }
  @Override public void onDestroy() { h.removeCallbacks(tick); start = 0; }
  @Override public IBinder onBind(Intent i) { return null; }
}
