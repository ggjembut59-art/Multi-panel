package com.demo.multipanel;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

public class MainActivity extends Activity {
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    static final int MAX_FAV = 16;

    static class AppInfo {
        String pkg;
        String label;
        Drawable icon;
        TextView check;
    }

    private SharedPreferences sp;
    private LinearLayout root;
    private LinearLayout listBox;
    private TextView startBtn;
    private TextView statusText;
    private TextView favCount;
    private View statusDot;
    private final TextView[] modeChips = new TextView[2];
    private final TextView[] sizeChips = new TextView[3];
    private final Handler handler = new Handler(Looper.getMainLooper());

    static class LogoView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        LogoView(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float s = w / 108f;
            float rad = w * 0.23f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, 0, 0, h, 0xFF1F2536, 0xFF090B10, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(0, 0, w, h), rad, rad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x26FFFFFF);
            p.setStrokeWidth(2f);
            c.drawRoundRect(new RectF(1, 1, w - 1, h - 1), rad, rad, p);
            p.setStyle(Paint.Style.FILL);
            int[] cols = {Ui.A1, 0xFFA78BFA, 0xFFA78BFA, Ui.A2};
            float[][] pos = {{34, 34}, {56, 34}, {34, 56}, {56, 56}};
            for (int i = 0; i < 4; i++) {
                p.setColor(cols[i]);
                float x = pos[i][0] * s;
                float y = pos[i][1] * s;
                c.drawRoundRect(new RectF(x, y, x + 18f * s, y + 18f * s), 5f * s, 5f * s, p);
            }
        }
    }

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    private LinearLayout.LayoutParams lay(int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(MATCH, WRAP);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    private LinearLayout hrow() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    private LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Ui.box(this, Ui.CARD, 18, Ui.LINE));
        c.setPadding(dp(16), dp(14), dp(16), dp(16));
        TextView t = Ui.text(this, title, 11, Ui.MU, true);
        t.setLetterSpacing(0.12f);
        c.addView(t, lay(0, 0, 0, 8));
        root.addView(c, lay(0, 0, 0, 12));
        return c;
    }

    private TextView chip(String s) {
        TextView t = Ui.text(this, s, 13, Ui.TX, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(4), dp(11), dp(4), dp(11));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, WRAP, 1f);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        t.setLayoutParams(p);
        return t;
    }

    private ArrayList<String> favs() {
        ArrayList<String> out = new ArrayList<>();
        String s = sp.getString("favs", "");
        if (s.length() > 0) {
            for (String p : s.split(",")) {
                if (p.length() > 0) {
                    out.add(p);
                }
            }
        }
        return out;
    }

    private void saveFavs(ArrayList<String> l) {
        StringBuilder sb = new StringBuilder();
        for (String p : l) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(p);
        }
        sp.edit().putString("favs", sb.toString()).apply();
        if (PanelService.instance != null) {
            PanelService.instance.reload();
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        setTheme(android.R.style.Theme_DeviceDefault_NoActionBar);
        super.onCreate(state);
        sp = getSharedPreferences("mp", MODE_PRIVATE);
        getWindow().setBackgroundDrawable(new ColorDrawable(Ui.BG));
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Ui.BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.setPadding(dp(18), dp(20), dp(18), dp(28));
        sv.addView(root, new ViewGroup.LayoutParams(MATCH, WRAP));

        LinearLayout head = hrow();
        head.addView(new LogoView(this), new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout tt = new LinearLayout(this);
        tt.setOrientation(LinearLayout.VERTICAL);
        tt.setPadding(dp(14), 0, 0, 0);
        tt.addView(Ui.text(this, "Multi Panel", 22, Ui.TX, true));
        tt.addView(Ui.text(this, "Panel pintasan aplikasi melayang", 13, Ui.MU, false));
        head.addView(tt);
        root.addView(head, lay(0, 0, 0, 16));

        LinearLayout c0 = card("STATUS");
        LinearLayout sr = hrow();
        statusDot = new View(this);
        sr.addView(statusDot, new LinearLayout.LayoutParams(dp(10), dp(10)));
        statusText = Ui.text(this, "", 15, Ui.TX, true);
        statusText.setPadding(dp(10), 0, 0, 0);
        sr.addView(statusText);
        c0.addView(sr, lay(0, 0, 0, 10));
        startBtn = Ui.text(this, "", 15, Ui.DARK, true);
        startBtn.setGravity(Gravity.CENTER);
        startBtn.setPadding(dp(8), dp(15), dp(8), dp(15));
        startBtn.setOnClickListener(v -> toggle());
        c0.addView(startBtn, lay(0, 0, 0, 0));
        c0.addView(Ui.text(this, "Bulatan kecil akan muncul di atas semua aplikasi. Ketuk untuk membuka daftar "
                + "favorit, geser untuk memindahkannya, dan ketuk di luar panel untuk menutupnya.",
                11, Ui.MU, false), lay(0, 10, 0, 0));

        LinearLayout c1 = card("PENGATURAN");
        c1.addView(Ui.text(this, "Cara membuka aplikasi", 13, Ui.TX, true));
        LinearLayout mr = hrow();
        String[] mn = {"Biasa", "Berdampingan"};
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            TextView t = chip(mn[i]);
            t.setOnClickListener(v -> {
                sp.edit().putBoolean("adj", idx == 1).apply();
                refresh();
            });
            modeChips[i] = t;
            mr.addView(t);
        }
        c1.addView(mr, lay(0, 4, 0, 0));
        c1.addView(Ui.text(this, "Berdampingan bekerja saat layar sedang terbagi dua. Kalau tidak, aplikasi "
                + "terbuka seperti biasa.", 11, Ui.MU, false), lay(0, 2, 0, 10));
        c1.addView(Ui.text(this, "Ukuran ikon di panel", 13, Ui.TX, true));
        LinearLayout ir = hrow();
        String[] sn = {"Kecil", "Sedang", "Besar"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView t = chip(sn[i]);
            t.setOnClickListener(v -> {
                sp.edit().putLong("isz", idx + 1).apply();
                if (PanelService.instance != null) {
                    PanelService.instance.reload();
                }
                refresh();
            });
            sizeChips[i] = t;
            ir.addView(t);
        }
        c1.addView(ir, lay(0, 4, 0, 0));

        LinearLayout c2 = card("PILIH APLIKASI FAVORIT");
        favCount = Ui.text(this, "", 12, Ui.MU, false);
        c2.addView(favCount, lay(0, 0, 0, 6));
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.addView(Ui.text(this, "Memuat daftar aplikasi...", 13, Ui.MU, false));
        c2.addView(listBox);

        setContentView(sv);
        refresh();
        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void loadApps() {
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            Intent q = new Intent(Intent.ACTION_MAIN);
            q.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> ris = pm.queryIntentActivities(q, 0);
            final ArrayList<AppInfo> out = new ArrayList<>();
            HashSet<String> seen = new HashSet<>();
            for (ResolveInfo ri : ris) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || seen.contains(pkg)) {
                    continue;
                }
                seen.add(pkg);
                AppInfo a = new AppInfo();
                a.pkg = pkg;
                a.label = String.valueOf(ri.loadLabel(pm));
                a.icon = ri.loadIcon(pm);
                out.add(a);
            }
            Collections.sort(out, (x, y) -> x.label.compareToIgnoreCase(y.label));
            runOnUiThread(() -> showApps(out));
        }).start();
    }

    private void styleCheck(TextView t, boolean sel) {
        t.setText(sel ? "\u2713" : "");
        t.setTextColor(Ui.DARK);
        t.setBackground(sel ? Ui.oval(this, 0, 0, true) : Ui.oval(this, 0, Ui.MU, false));
    }

    private void showApps(ArrayList<AppInfo> apps) {
        listBox.removeAllViews();
        for (final AppInfo a : apps) {
            LinearLayout row = hrow();
            row.setPadding(0, dp(8), 0, dp(8));
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(a.icon);
            row.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
            TextView name = Ui.text(this, a.label, 14, Ui.TX, false);
            name.setPadding(dp(12), 0, dp(8), 0);
            name.setSingleLine(true);
            row.addView(name, new LinearLayout.LayoutParams(0, WRAP, 1f));
            a.check = Ui.text(this, "", 14, Ui.DARK, true);
            a.check.setGravity(Gravity.CENTER);
            styleCheck(a.check, favs().contains(a.pkg));
            row.addView(a.check, new LinearLayout.LayoutParams(dp(26), dp(26)));
            row.setOnClickListener(v -> {
                ArrayList<String> f = favs();
                if (f.contains(a.pkg)) {
                    f.remove(a.pkg);
                } else if (f.size() >= MAX_FAV) {
                    Toast.makeText(this, "Maksimal " + MAX_FAV + " aplikasi", Toast.LENGTH_SHORT).show();
                    return;
                } else {
                    f.add(a.pkg);
                }
                saveFavs(f);
                styleCheck(a.check, f.contains(a.pkg));
                refresh();
            });
            listBox.addView(row);
        }
    }

    private void refresh() {
        boolean on = PanelService.running;
        statusDot.setBackground(Ui.oval(this, on ? Ui.OK : Ui.BAD, 0, false));
        statusText.setText(on ? "Panel aktif" : "Panel belum aktif");
        startBtn.setText(on ? "Matikan panel" : "Nyalakan panel");
        startBtn.setTextColor(on ? Ui.TX : Ui.DARK);
        startBtn.setBackground(on ? Ui.box(this, 0x1AFFFFFF, 14, Ui.LINE) : Ui.grad(this, 14));
        boolean adj = sp.getBoolean("adj", false);
        for (int i = 0; i < 2; i++) {
            boolean sel = (i == 1) == adj;
            modeChips[i].setBackground(Ui.box(this, sel ? 0x227DD3FC : 0x0DFFFFFF, 12, sel ? Ui.A1 : Ui.LINE));
            modeChips[i].setTextColor(sel ? Ui.A1 : Ui.TX);
        }
        long z = sp.getLong("isz", 2);
        for (int i = 0; i < 3; i++) {
            boolean sel = z == i + 1;
            sizeChips[i].setBackground(Ui.box(this, sel ? 0x227DD3FC : 0x0DFFFFFF, 12, sel ? Ui.A1 : Ui.LINE));
            sizeChips[i].setTextColor(sel ? Ui.A1 : Ui.TX);
        }
        favCount.setText(favs().size() + " dari " + MAX_FAV + " dipilih. Ketuk baris untuk memilih.");
    }

    private void toggle() {
        if (PanelService.running) {
            stopService(new Intent(this, PanelService.class));
            handler.postDelayed(this::refresh, 350);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izinkan 'Tampil di atas aplikasi lain', lalu kembali ke sini",
                    Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        Intent i = new Intent(this, PanelService.class);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(i);
        } else {
            startService(i);
        }
        handler.postDelayed(this::refresh, 450);
    }
                            }
