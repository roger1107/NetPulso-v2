package com.roger.medidor;
import android.app.Activity; import android.graphics.Color; import android.os.Bundle; import android.widget.*;
import java.text.SimpleDateFormat; import java.util.*;
public class HistoryActivity extends Activity {
  private TableLayout table;
  @Override protected void onCreate(Bundle s) {
    super.onCreate(s);
    ScrollView sv = new ScrollView(this); table = new TableLayout(this); table.setStretchAllColumns(true);
    table.setBackgroundColor(Color.WHITE); sv.addView(table); setContentView(sv);
    row("Fecha", "Datos", "Wifi", "Total", 0xFF478BEC);
    new Thread(() -> {
      SimpleDateFormat f = new SimpleDateFormat("d MMM yyyy", new Locale("es"));
      long now = System.currentTimeMillis();
      int today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
      for (int i = 0; i < 30; i++)
        add(i == 0 ? "Hoy" : f.format(new Date(Usage.day(i))), Usage.day(i), i == 0 ? now : Usage.day(i - 1), 0xFFEDF3FD);
      add("Este mes", Usage.day(today - 1), now, 0xFFB2CFF6);
    }).start();
  }
  private void add(String name, long from, long to, int color) {
    long d = Usage.total(this, Usage.DATA, from, to), w = Usage.total(this, Usage.WIFI, from, to);
    runOnUiThread(() -> row(name, fmt(d), fmt(w), d < 0 || w < 0 ? "—" : fmt(d + w), color));
  }
  private String fmt(long b) { return b < 0 ? "—" : MainActivity.size(b); }
  private void row(String a, String b, String c, String d, int color) {
    TableRow r = new TableRow(this);
    for (String t : new String[]{a, b, c, d}) {
      TextView v = new TextView(this); v.setText(t); v.setTextColor(Color.BLACK); v.setPadding(12, 16, 12, 16);
      v.setBackgroundColor(r.getChildCount() == 0 ? 0xFF478BEC : color);
      TableRow.LayoutParams p = new TableRow.LayoutParams(); p.setMargins(4, 4, 4, 4); r.addView(v, p);
    }
    table.addView(r);
  }
}
