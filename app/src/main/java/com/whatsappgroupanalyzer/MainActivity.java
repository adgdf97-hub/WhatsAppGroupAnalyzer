package com.whatsappgroupanalyzer;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int PICK_FILE = 41;
    private LinearLayout results;
    private TextView status;
    // Supports common WhatsApp exports: [date, time] Name: message OR date, time - Name: message.
    private static final Pattern P1 = Pattern.compile("^\\u200e?\\[?\\d{1,4}[./-]\\d{1,2}[./-]\\d{1,4},?\\s+\\d{1,2}:\\d{2}(?::\\d{2})?\\s*(?:AM|PM|ص|م)?\\]?\\s*[-:]\\s*(.+?):\\s(.*)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern P2 = Pattern.compile("^\\u200e?\\d{1,4}[./-]\\d{1,2}[./-]\\d{1,4},?\\s+\\d{1,2}:\\d{2}(?::\\d{2})?\\s*(?:AM|PM|ص|م)?\\s+-\\s+(.+?):\\s(.*)$", Pattern.CASE_INSENSITIVE);

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(24, 28, 24, 20); page.setBackgroundColor(0xFFF4F7F6);
        TextView title = new TextView(this); title.setText("محلل مجموعات واتساب"); title.setTextSize(25); title.setTypeface(null, Typeface.BOLD); title.setTextColor(0xFF075E54); title.setGravity(Gravity.CENTER); page.addView(title);
        TextView intro = new TextView(this); intro.setText("حلّل ملف تصدير المحادثة TXT واعرف ترتيب الأعضاء حسب عدد الرسائل. التحليل يتم على الهاتف فقط."); intro.setTextSize(15); intro.setTextColor(0xFF333333); intro.setGravity(Gravity.CENTER); intro.setPadding(0, 14, 0, 18); page.addView(intro);
        Button choose = new Button(this); choose.setText("اختيار ملف محادثة TXT"); choose.setOnClickListener(v -> pickFile()); page.addView(choose);
        status = new TextView(this); status.setText("لم يتم اختيار ملف بعد"); status.setTextSize(14); status.setTextColor(0xFF555555); status.setPadding(0, 16, 0, 12); page.addView(status);
        ScrollView scroll = new ScrollView(this); results = new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL); scroll.addView(results); page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
    }

    private void pickFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("text/plain"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i, PICK_FILE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try { analyze(uri); } catch (Exception e) { status.setText("تعذرت قراءة الملف. جرّب تصدير المحادثة بصيغة TXT."); Toast.makeText(this, "خطأ في قراءة الملف", Toast.LENGTH_LONG).show(); }
        }
    }

    private void analyze(Uri uri) throws Exception {
        Map<String, Integer> counts = new LinkedHashMap<>();
        int total = 0; String current = null;
        try (InputStream in = getContentResolver().openInputStream(uri); BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = normalizeLine(line);
                  Matcher m = P1.matcher(line); if (!m.matches()) m = P2.matcher(line);
                if (m.matches()) {
                    String name = cleanName(m.group(1));
                    if (isSystemName(name)) { current = null; continue; }
                    current = name; counts.put(current, counts.containsKey(current) ? counts.get(current) + 1 : 1); total++;
                } else if (current != null) {
                    // Continuation lines belong to the previous message; do not count them as new messages.
                }
            }
        }
        final int totalMessages = total;
        ArrayList<Map.Entry<String,Integer>> sorted = new ArrayList<>(counts.entrySet());
        Collections.sort(sorted, (a,b) -> b.getValue().compareTo(a.getValue()));
        results.removeAllViews();
        TextView summary = new TextView(this); summary.setText("عدد الرسائل: " + totalMessages + "\nعدد الأعضاء: " + counts.size()); summary.setTextSize(18); summary.setTypeface(null, Typeface.BOLD); summary.setTextColor(0xFF075E54); summary.setPadding(8, 8, 8, 18); results.addView(summary);
        int rank = 1;
        for (Map.Entry<String,Integer> e : sorted) {
            double pct = totalMessages == 0 ? 0 : (100.0 * e.getValue() / totalMessages);
            TextView row = new TextView(this);
            row.setText(rank + ".  " + e.getKey() + "\n      " + e.getValue() + " رسالة  •  " + String.format(java.util.Locale.US, "%.1f%%", pct));
            row.setTextSize(16); row.setTextColor(0xFF222222); row.setPadding(14, 14, 14, 14); row.setBackgroundColor(rank % 2 == 0 ? 0xFFFFFFFF : 0xFFE6F1EE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, 0, 0, 7); results.addView(row, lp); rank++;
        }
        status.setText("تم تحليل الملف بنجاح");
    }

    private String normalizeLine(String s) {
      StringBuilder out = new StringBuilder();
      for (int i = 0; i < s.length(); i++) {
          char c = s.charAt(i);
          if (c >= '\\u0660' && c <= '\\u0669') c = (char) ('0' + c - '\\u0660');
          else if (c >= '\\u06F0' && c <= '\\u06F9') c = (char) ('0' + c - '\\u06F0');
          if (c == '\\u060C') c = ',';
          if (c == '\\u200e' || c == '\\u200f' ||
              c == '\\u202a' || c == '\\u202b' ||
              c == '\\u202c' || c == '\\u2066' ||
              c == '\\u2067' || c == '\\u2069') continue;
          out.append(c);
      }
      return out.toString().trim();
  }

  private String cleanName(String s) { return s.replace("\u200e", "").replace("\u202a", "").replace("\u202c", "").trim(); }
    private boolean isSystemName(String s) { String x = s.toLowerCase(java.util.Locale.ROOT); return x.contains("messages and calls are end-to-end encrypted") || x.contains("تم إنشاء هذه المجموعة") || x.contains("انضم") || x.contains("غادر"); }
}
