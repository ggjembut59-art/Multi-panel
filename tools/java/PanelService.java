package com.demo.multipanel;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

public class PanelService extends Service {
    public static boolean running = false;
    public static PanelService instance;

    private WindowManager wm;
    private SharedPreferences sp;
    private PackageManager pm;
    private LinearLayout root;
    private LinearLayout panel;
    private LinearLayout grid;
    private TextView bubble;
    private WindowManager.LayoutParams lp;
    private boolean open = false;
    private int sw, sh;

    private int dp(int v) {
        return Ui.dp(this, v);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startAsForeground();
        if (root == null) {
            build();
        }
        instance = this;
        running = true;
        return START_STICKY;
    }

    private void startAsForeground() {
        String ch = "mp_ch";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(ch, "Multi Panel", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, ch);
        } else {
            b = new Notification.Builder(this);
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        b.setContentTitle("Multi Panel aktif")
                .setContentText("Ketuk untuk mengatur aplikasi favorit")
                .setSmallIcon(android.R.drawable.ic_menu_agenda)
                .setContentIntent(pi)
                .setOngoing(true);
        Notification n = b.build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    private void readScreen() {
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        sw = dm.widthPixels;
        sh = dm.heightPixels;
    }

    private TextView round(String s, int size) {
        TextView t = Ui.text(this, s, 14, Ui.TX, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.oval(this, 0x22FFFFFF, 0, false));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(size), dp(size));
        p.setMargins(dp(3), 0, 0, 0);
        t.setLayoutParams(p);
        return t;
    }

    private void build() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        sp = getSharedPreferences("mp", MODE_PRIVATE);
        pm = getPackageManager();
        readScreen();

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        bubble = Ui.text(this, "\u2630", 20, Ui.DARK, true);
        bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(Ui.oval(this, 0, 0, true));
        root.addView(bubble, new LinearLayout.LayoutParams(dp(52), dp(52)));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Ui.box(this, 0xF2141821, 22, Ui.LINE));
        panel.setPadding(dp(10), dp(10), dp(10), dp(10));
        panel.setVisibility(View.GONE);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.text(this, "Aplikasi favorit", 13, Ui.TX, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView gear = round("\u2699", 30);
        TextView close = round("\u2715", 30);
        head.addView(gear);
        head.addView(close);
        panel.addView(head);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        panel.addView(grid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.setMargins(0, dp(8), 0, 0);
        root.addView(panel, pp);

        lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = sp.getInt("px", 0);
        lp.y = sp.getInt("py", (int) (sh * 0.4f));

        root.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_OUTSIDE && open) {
                setOpen(false);
            }
            return false;
        });

        bubble.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy;
            float tx, ty;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = lp.x;
                        sy = lp.y;
                        tx = e.getRawX();
                        ty = e.getRawY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - tx;
                        float dy = e.getRawY() - ty;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                            moved = true;
                        }
                        if (moved) {
                            lp.x = sx + (int) dx;
                            lp.y = sy + (int) dy;
                            wm.updateViewLayout(root, lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (moved) {
                            clamp();
                        } else {
                            setOpen(!open);
                        }
                        return true;
                }
                return false;
            }
        });

        gear.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            setOpen(false);
        });
        close.setOnClickListener(v -> stopSelf());

        wm.addView(root, lp);
    }

    private void clamp() {
        if (root == null) {
            return;
        }
        int w = Math.max(root.getWidth(), dp(52));
        int h = Math.max(root.getHeight(), dp(52));
        lp.x = Math.max(0, Math.min(sw - w, lp.x));
        lp.y = Math.max(0, Math.min(sh - h, lp.y));
        try {
            wm.updateViewLayout(root, lp);
        } catch (Exception ignored) {
        }
        sp.edit().putInt("px", lp.x).putInt("py", lp.y).apply();
    }

    private void setOpen(boolean o) {
        open = o;
        if (o) {
            rebuildGrid();
        }
        panel.setVisibility(o ? View.VISIBLE : View.GONE);
        root.post(this::clamp);
    }

    public void reload() {
        if (open && root != null) {
            rebuildGrid();
            root.post(this::clamp);
        }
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

    private void rebuildGrid() {
        grid.removeAllViews();
        ArrayList<String> list = favs();
        int sz = (int) Math.max(1, Math.min(3, sp.getLong("isz", 2)));
        int cols = sz == 1 ? 5 : (sz == 2 ? 4 : 3);
        int icon = dp(sz == 1 ? 36 : (sz == 2 ? 44 : 54));
        int cell = icon + dp(24);
        int added = 0;
        LinearLayout row = null;
        for (String pkg : list) {
            if (pm.getLaunchIntentForPackage(pkg) == null) {
                continue;
            }
            if (added % cols == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                grid.addView(row);
            }
            row.addView(makeCell(pkg, icon, cell));
            added++;
        }
        if (added == 0) {
            TextView t = Ui.text(this, "Belum ada favorit.\nBuka pengaturan dan pilih aplikasi.", 12, Ui.MU, false);
            t.setPadding(dp(4), dp(10), dp(4), dp(6));
            grid.addView(t);
        }
    }

    private View makeCell(final String pkg, int icon, int cell) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(0, dp(8), 0, dp(4));
        ImageView iv = new ImageView(this);
        try {
            iv.setImageDrawable(pm.getApplicationIcon(pkg));
        } catch (Exception ignored) {
        }
        c.addView(iv, new LinearLayout.LayoutParams(icon, icon));
        String label = pkg;
        try {
            label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception ignored) {
        }
        TextView t = Ui.text(this, label, 10, Ui.TX, false);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        c.addView(t, new LinearLayout.LayoutParams(cell, ViewGroup.LayoutParams.WRAP_CONTENT));
        c.setLayoutParams(new LinearLayout.LayoutParams(cell, ViewGroup.LayoutParams.WRAP_CONTENT));
        c.setOnClickListener(v -> launch(pkg));
        return c;
    }

    private void launch(String pkg) {
        Intent i = pm.getLaunchIntentForPackage(pkg);
        if (i == null) {
            Toast.makeText(this, "Aplikasi tidak ditemukan", Toast.LENGTH_SHORT).show();
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (sp.getBoolean("adj", false)) {
            i.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        }
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Gagal membuka aplikasi", Toast.LENGTH_SHORT).show();
        }
        setOpen(false);
    }

    @Override
    public void onDestroy() {
        if (root != null && wm != null) {
            try {
                wm.removeView(root);
            } catch (Exception ignored) {
            }
        }
        root = null;
        running = false;
        instance = null;
        super.onDestroy();
    }
                        }
