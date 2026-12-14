package com.roger.medidor;
import android.app.usage.*; import android.content.Context; import java.util.Calendar;
class Usage {
  static final int DATA = 0, WIFI = 1;
  static long day(int ago) {
    Calendar c = Calendar.getInstance(); c.add(Calendar.DAY_OF_MONTH, -ago);
    c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
    return c.getTimeInMillis();
  }
  static long total(Context x, int type, long from, long to) {
    try {
      NetworkStats.Bucket b = x.getSystemService(NetworkStatsManager.class).querySummaryForDevice(type, null, from, to);
      return b.getRxBytes() + b.getTxBytes();
    } catch (Exception e) { return -1; }
  }
}
