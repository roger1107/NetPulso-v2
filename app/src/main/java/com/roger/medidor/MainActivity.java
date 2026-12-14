package com.roger.medidor;
import android.app.*; import android.app.usage.*; import android.content.*; import android.graphics.Color;
import android.net.*; import android.os.*; import android.provider.Settings; import android.view.*; import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
  private final Handler h = new Handler(Looper.getMainLooper());
  private TextView time, use, ip, apps; private GraphView graph; private ScrollView scroll; private Button mode;
  private boolean wifi = true, list; private int count;

  static String size(long b) {
    if (b >= 1L << 30) return String.format("%.2f GB", b / (double) (1L << 30));
    if (b >= 1L << 20) return (b >> 20) + " MB";
    return (b >> 10) + " KB";
  }
  private TextView text(ViewGroup parent, int sp, int color) {
    TextView t = new TextView(this); t.setTextSize(sp); t.setTextColor(color); t.setGravity(Gravity.CENTER);
    parent.addView(t, parent instanceof LinearLayout && ((LinearLayout) parent).getOrientation() == 0
      ? new LinearLayout.LayoutParams(0, -2, 1) : new ViewGroup.LayoutParams(-1, -2));
    return t;
  }

  @Override protected void onCreate(Bundle s) {
    super.onCreate(s);
    LinearLayout root = new LinearLayout(this); root.setOrientation(1);
    LinearLayout head = new LinearLayout(this); head.setBackgroundColor(Color.rgb(74, 122, 188)); head.setPadding(0, 30, 0, 30);
    time = text(head, 22, Color.WHITE); use = text(head, 22, Color.WHITE); root.addView(head);
    ip = text(root, 16, Color.GRAY);
    int height = (int) (260 * getResources().getDisplayMetrics().density);
    graph = new GraphView(this); root.addView(graph, -1, height);
    scroll = new ScrollView(this); apps = new TextView(this); apps.setPadding(40, 20, 40, 20); apps.setTextSize(15);
    scroll.addView(apps); scroll.setVisibility(View.GONE); root.addView(scroll, -1, height);
    Button swap = new Button(this); swap.setText("Gráfica / Aplicaciones"); root.addView(swap);
    mode = new Button(this); mode.setText("Wifi (hoy)"); mode.setVisibility(View.GONE); root.addView(mode);
    swap.setOnClickListener(v -> {
      list = !list; graph.setVisibility(list ? View.GONE : View.VISIBLE);
      scroll.setVisibility(list ? View.VISIBLE : View.GONE); mode.setVisibility(scroll.getVisibility());
      if (list) { if (!allowed()) startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); loadApps(); }
    });
    mode.setOnClickListener(v -> { wifi = !wifi; mode.setText(wifi ? "Wifi (hoy)" : "Datos (hoy)"); loadApps(); });
    Button history = new Button(this); history.setText("Historial"); root.addView(history);
    history.setOnClickListener(v -> {
      if (!allowed()) startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
      else startActivity(new Intent(this, HistoryActivity.class));
    });
    TextView label = text(root, 13, Color.DKGRAY); label.setText("Transparencia");
    SeekBar bar = new SeekBar(this); bar.setMax(70); root.addView(bar);
    SharedPreferences prefs = getPreferences(MODE_PRIVATE);
    bar.setProgress(prefs.getInt("t", 20));
    getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
    root.setBackgroundColor(Color.argb(255 - bar.getProgress() * 255 / 100, 250, 250, 250));
    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar b, int p, boolean user) {
        root.setBackgroundColor(Color.argb(255 - p * 255 / 100, 250, 250, 250)); prefs.edit().putInt("t", p).apply();
      }
      public void onStartTrackingTouch(SeekBar b) {}
      public void onStopTrackingTouch(SeekBar b) {}
    });
    setContentView(root);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    startForegroundService(new Intent(this, SpeedService.class));
  }

  private boolean allowed() {
    return getSystemService(AppOpsManager.class).unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
      android.os.Process.myUid(), getPackageName()) == AppOpsManager.MODE_ALLOWED;
  }

  private void loadApps() {
    if (!allowed()) { apps.setText("Activa \"Acceso a datos de uso\" para NetPulso y vuelve."); return; }
    apps.setText("Cargando…");
    final int type = wifi ? ConnectivityManager.TYPE_WIFI : ConnectivityManager.TYPE_MOBILE;
    new Thread(() -> {
      Calendar day = Calendar.getInstance();
      day.set(Calendar.HOUR_OF_DAY, 0); day.set(Calendar.MINUTE, 0); day.set(Calendar.SECOND, 0);
      Map<Integer, Long> total = new HashMap<>();
      try {
        NetworkStats st = getSystemService(NetworkStatsManager.class).querySummary(type, null, day.getTimeInMillis(), System.currentTimeMillis());
        NetworkStats.Bucket b = new NetworkStats.Bucket();
        while (st.getNextBucket(b)) total.merge(b.getUid(), b.getRxBytes() + b.getTxBytes(), Long::sum);
        st.close();
      } catch (Exception e) { runOnUiThread(() -> apps.setText("No se pudo leer el consumo: " + e.getMessage())); return; }
      List<Map.Entry<Integer, Long>> rows = new ArrayList<>(total.entrySet());
      rows.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
      StringBuilder out = new StringBuilder();
      for (Map.Entry<Integer, Long> e : rows) {
        String[] pk = getPackageManager().getPackagesForUid(e.getKey());
        String name = "Sistema / otros (" + e.getKey() + ")";
        if (pk != null) try { name = getPackageManager().getApplicationInfo(pk[0], 0).loadLabel(getPackageManager()).toString(); } catch (Exception ignored) {}
        out.append(name).append("  —  ").append(size(e.getValue())).append("\n");
      }
      runOnUiThread(() -> apps.setText(out.length() == 0 ? "Sin datos hoy" : out));
    }).start();
  }

  private String address() {
    ConnectivityManager cm = getSystemService(ConnectivityManager.class);
    LinkProperties lp = cm.getLinkProperties(cm.getActiveNetwork());
    if (lp != null) for (LinkAddress a : lp.getLinkAddresses())
      if (a.getAddress() instanceof java.net.Inet4Address) return a.getAddress().getHostAddress();
    return "Sin IPv4";
  }

  private final Runnable tick = new Runnable() { public void run() {
    long s = SpeedService.start == 0 ? 0 : (SystemClock.elapsedRealtime() - SpeedService.start) / 1000;
    time.setText(String.format("%02d:%02d:%02d\nTiempo de sesión", s / 3600, s / 60 % 60, s % 60));
    use.setText(size(SpeedService.used) + "\nUso de la sesión");
    ip.setText(address()); graph.invalidate(); h.postDelayed(this, 1000);
  }};
  @Override protected void onResume() { super.onResume(); h.post(tick); if (list && count++ >= 0) loadApps(); }
  @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); }
}
