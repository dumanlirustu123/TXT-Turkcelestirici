package com.example.txtturkcelestirici;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MainActivity extends Activity {
    private static final int PICK_TXT = 10, CREATE_PDF = 11;
    private TextView fileLabel, status;
    private Spinner languageSpinner;
    private ProgressBar progress;
    private String sourceText = "", translatedText = "";
    private final String[] languageNames = {"İngilizce", "Almanca", "Fransızca", "İspanyolca", "İtalyanca", "Rusça", "Arapça", "Portekizce", "Hollandaca"};
    private final String[] languageCodes = {"en", "de", "fr", "es", "it", "ru", "ar", "pt", "nl"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(28, 34, 28, 24); root.setBackgroundColor(0xFFF6F8F7);
        TextView title = new TextView(this); title.setText("TXT Türkçeleştirici"); title.setTextSize(26); title.setTypeface(null, Typeface.BOLD); title.setTextColor(0xFF124C42); root.addView(title);
        TextView intro = new TextView(this); intro.setText("TXT dosyanı seç, Türkçeye çevir ve PDF olarak kaydet."); intro.setTextSize(15); intro.setPadding(0, 10, 0, 22); root.addView(intro);
        Button choose = button("TXT DOSYASI SEÇ"); root.addView(choose); choose.setOnClickListener(v -> { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("text/plain"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i, PICK_TXT); });
        fileLabel = new TextView(this); fileLabel.setText("Henüz dosya seçilmedi"); fileLabel.setTextSize(14); fileLabel.setPadding(0, 14, 0, 18); root.addView(fileLabel);
        TextView langLabel = new TextView(this); langLabel.setText("TXT dosyasının dili:"); langLabel.setTextSize(15); root.addView(langLabel);
        languageSpinner = new Spinner(this); languageSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, languageNames)); root.addView(languageSpinner);
        Button translate = button("TÜRKÇEYE ÇEVİR"); LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2); bp.topMargin = 22; root.addView(translate, bp);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); progress.setMax(100); progress.setVisibility(View.GONE); root.addView(progress);
        status = new TextView(this); status.setText("Ücretsiz çeviri servisi internet bağlantısı gerektirir."); status.setTextSize(13); status.setPadding(0, 12, 0, 12); root.addView(status);
        Button save = button("PDF OLARAK KAYDET"); root.addView(save); save.setOnClickListener(v -> { if (translatedText.isEmpty()) { toast("Önce çeviri yapmalısın."); return; } Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType("application/pdf"); i.putExtra(Intent.EXTRA_TITLE, "Turkce_ceviri.pdf"); startActivityForResult(i, CREATE_PDF); });
        TextView note = new TextView(this); note.setText("Not: Ücretsiz MyMemory hizmetinin günlük istek/karakter sınırları vardır. Çok büyük dosyalar servis sınırına takılabilir. Çevirmek için internet gerekir."); note.setTextSize(12); note.setTextColor(0xFF555555); note.setPadding(0, 24, 0, 0); root.addView(note);
        setContentView(root);
        translate.setOnClickListener(v -> startTranslation());
    }
    private Button button(String s) { Button b = new Button(this); b.setText(s); b.setAllCaps(false); return b; }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data); if (resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == PICK_TXT) {
                StringBuilder b = new StringBuilder();
                try (InputStream in = getContentResolver().openInputStream(uri); BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) { String line; while ((line = r.readLine()) != null) b.append(line).append('\n'); }
                sourceText = b.toString(); translatedText = ""; fileLabel.setText("Seçilen dosya: " + uri.getLastPathSegment() + " (" + sourceText.length() + " karakter)"); status.setText("Dosya hazır. Çevir butonuna bas.");
            } else if (requestCode == CREATE_PDF) { writePdf(uri, translatedText); status.setText("PDF başarıyla kaydedildi."); toast("PDF kaydedildi."); }
        } catch (Exception e) { toast("Dosya işlemi başarısız: " + e.getMessage()); }
    }

    private void startTranslation() {
        if (sourceText.trim().isEmpty()) { toast("Önce bir TXT dosyası seç."); return; }
        progress.setVisibility(View.VISIBLE); progress.setProgress(0); status.setText("Çeviri başlıyor...");
        final String from = languageCodes[languageSpinner.getSelectedItemPosition()];
        new Thread(() -> {
            try {
                List<String> chunks = splitText(sourceText, 420);
                StringBuilder result = new StringBuilder();
                for (int n = 0; n < chunks.size(); n++) {
                    String translated = translateChunk(chunks.get(n), from);
                    result.append(translated).append('\n');
                    final int p = (int)(((n + 1) * 100.0) / chunks.size());
                    runOnUiThread(() -> { progress.setProgress(p); status.setText("Çevriliyor: %" + p); });
                }
                translatedText = result.toString();
                runOnUiThread(() -> { status.setText("Çeviri tamamlandı. PDF olarak kaydedebilirsin."); toast("Çeviri tamamlandı."); });
            } catch (Exception e) { runOnUiThread(() -> { status.setText("Çeviri başarısız: " + e.getMessage()); toast("Çeviri başarısız. Bir süre sonra tekrar dene."); }); }
            finally { runOnUiThread(() -> progress.setVisibility(View.GONE)); }
        }).start();
    }
    private List<String> splitText(String text, int max) {
        List<String> out = new ArrayList<>(); StringBuilder part = new StringBuilder();
        String[] words = text.split("\\s+");
        for (String word : words) { if (part.length() + word.length() + 1 > max && part.length() > 0) { out.add(part.toString()); part.setLength(0); } if (word.length() > max) { if (part.length() > 0) { out.add(part.toString()); part.setLength(0); } for (int i=0;i<word.length();i+=max) out.add(word.substring(i, Math.min(i+max, word.length()))); } else { if (part.length()>0) part.append(' '); part.append(word); } }
        if (part.length()>0) out.add(part.toString()); return out;
    }
    private String translateChunk(String text, String from) throws Exception {
        String query = "https://api.mymemory.translated.net/get?q=" + URLEncoder.encode(text, "UTF-8") + "&langpair=" + from + "%7Ctr";
        HttpURLConnection c = (HttpURLConnection)new URL(query).openConnection(); c.setRequestMethod("GET"); c.setConnectTimeout(20000); c.setReadTimeout(30000); c.setRequestProperty("User-Agent", "TXT-Turkcelestirici/1.0");
        try { int code = c.getResponseCode(); InputStream stream = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream(); ByteArrayOutputStream bytes = new ByteArrayOutputStream(); byte[] buf = new byte[4096]; int k; while ((k=stream.read(buf))!=-1) bytes.write(buf,0,k); if (code < 200 || code >= 300) throw new IOException("Sunucu HTTP " + code); JSONObject json = new JSONObject(bytes.toString("UTF-8")); JSONObject response = json.getJSONObject("responseData"); String translated = response.optString("translatedText", ""); if (translated.isEmpty()) throw new IOException("Çeviri sonucu boş"); return translated.replace("&#39;", "'").replace("&quot;", "\"").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">"); }
        finally { c.disconnect(); }
    }
    private void writePdf(Uri uri, String text) throws Exception {
        PdfDocument pdf = new PdfDocument(); Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); paint.setTextSize(11); paint.setColor(0xFF202020); paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        int pageWidth=595, pageHeight=842, margin=42, lineHeight=16, pageNo=1; PdfDocument.Page page=null; Canvas canvas=null; int y=margin;
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            String[] paragraphs = text.split("\\n", -1);
            for (String para : paragraphs) {
                String remaining = para;
                if (remaining.isEmpty()) { y += lineHeight; }
                while (!remaining.isEmpty()) {
                    if (page == null || y > pageHeight-margin) { if (page != null) pdf.finishPage(page); PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(pageWidth,pageHeight,pageNo++).create(); page=pdf.startPage(info); canvas=page.getCanvas(); y=margin; }
                    int count = paint.breakText(remaining, true, pageWidth-2*margin, null); if (count<=0) count=1; String line=remaining.substring(0,count); canvas.drawText(line, margin, y, paint); y+=lineHeight; remaining=remaining.substring(count).trim();
                }
            }
            if (page == null) { PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(pageWidth,pageHeight,1).create(); page=pdf.startPage(info); }
            pdf.finishPage(page); pdf.writeTo(out);
        } finally { pdf.close(); }
    }
}
