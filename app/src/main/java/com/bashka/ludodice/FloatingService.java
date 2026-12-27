package com.bashka.ludodice;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Random;

public class FloatingService extends Service {
    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout panel;
    private Button bubble;
    private boolean collapsed = false;
    private final Button[] numBtns = new Button[7];
    private final int[] counts = new int[7];
    private int selected = 0;
    private TextView status;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private GradientDrawable bg(int color, int radius, int strokeColor, int strokeW) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (strokeW > 0) d.setStroke(dp(strokeW), strokeColor);
        return d;
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundWithNotification();
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dp(16);
        params.y = dp(140);

        panel = buildPanel();
        bubble = buildBubble();
        wm.addView(panel, params);
    }

    private void startForegroundWithNotification() {
        String channelId = "bashka_ludo";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    channelId, "Bashka Ludo 1-6", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, channelId)
                : new Notification.Builder(this);
        Notification n = b.setContentTitle("🎲 Bashka Ludo 1–6")
                .setContentText("Floating lambarradu way shaqaynayaan")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
        startForeground(1, n);
    }

    private LinearLayout buildPanel() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10), dp(8), dp(10), dp(10));
        root.setBackground(bg(0xF0071633, 22, 0xFFE8B400, 2));

        // Header (drag handle + minimize + close)
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("⠿ BASHKA 🎲 1–6");
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFFE8B400);
        title.setPadding(dp(4), dp(4), dp(8), dp(4));
        header.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button min = smallBtn("—");
        min.setOnClickListener(v -> collapse());
        header.addView(min);

        Button close = smallBtn("✕");
        close.setOnClickListener(v -> stopSelf());
        header.addView(close);

        header.setOnTouchListener(new DragListener(false));
        root.addView(header);

        // Numbers 1-6, two rows of three
        for (int row = 0; row < 2; row++) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 1; col <= 3; col++) {
                final int n = row * 3 + col;
                Button b = new Button(this);
                b.setText(n + "\n×0");
                b.setTextSize(22);
                b.setTypeface(Typeface.DEFAULT_BOLD);
                b.setTextColor(Color.WHITE);
                b.setAllCaps(false);
                b.setPadding(0, 0, 0, 0);
                b.setBackground(bg(0xFF0B3D91, 16, 0xFF2E7DFF, 2));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(62), dp(66));
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                b.setLayoutParams(lp);
                b.setOnClickListener(v -> select(n, true));
                numBtns[n] = b;
                r.addView(b);
            }
            root.addView(r);
        }

        status = new TextView(this);
        status.setText("Lambar dooro");
        status.setTextSize(18);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setTextColor(Color.WHITE);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(6), 0, dp(6));
        root.addView(status);

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);

        Button roll = new Button(this);
        roll.setText("🎲 ROLL");
        roll.setTextSize(16);
        roll.setTypeface(Typeface.DEFAULT_BOLD);
        roll.setTextColor(Color.BLACK);
        roll.setAllCaps(false);
        roll.setBackground(bg(0xFFE8B400, 14, Color.WHITE, 1));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(46), 2f);
        rlp.setMargins(dp(3), dp(3), dp(3), dp(3));
        roll.setLayoutParams(rlp);
        roll.setOnClickListener(v -> rollAnimated());
        footer.addView(roll);

        Button reset = new Button(this);
        reset.setText("↺");
        reset.setTextSize(18);
        reset.setTypeface(Typeface.DEFAULT_BOLD);
        reset.setTextColor(Color.WHITE);
        reset.setAllCaps(false);
        reset.setBackground(bg(0xFF26324D, 14, 0xFF2E7DFF, 1));
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        xlp.setMargins(dp(3), dp(3), dp(3), dp(3));
        reset.setLayoutParams(xlp);
        reset.setOnClickListener(v -> {
            for (int i = 1; i <= 6; i++) counts[i] = 0;
            selected = 0;
            refresh();
            status.setText("Tiradu waa nadiif");
        });
        footer.addView(reset);

        root.addView(footer);
        return root;
    }

    private Button smallBtn(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(16);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setPadding(0, 0, 0, 0);
        b.setBackground(bg(0xFF26324D, 12, 0xFF2E7DFF, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(42), dp(38));
        lp.setMargins(dp(3), dp(2), dp(3), dp(2));
        b.setLayoutParams(lp);
        return b;
    }

    private Button buildBubble() {
        Button b = new Button(this);
        b.setText("🎲");
        b.setTextSize(28);
        b.setMinWidth(dp(68));
        b.setMinHeight(dp(68));
        b.setTextColor(Color.BLACK);
        b.setAllCaps(false);
        b.setPadding(0, 0, 0, 0);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(0xFFE8B400);
        d.setStroke(dp(2), Color.WHITE);
        b.setBackground(d);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(64), dp(64)));
        b.setOnTouchListener(new DragListener(true));
        return b;
    }

    private void collapse() {
        if (collapsed) return;
        collapsed = true;
        params.width = dp(68);
        params.height = dp(68);
        bubble.setText(selected > 0 ? String.valueOf(selected) : "🎲");
        try { wm.removeView(panel); } catch (Exception ignored) {}
        wm.addView(bubble, params);
    }

    private void expand() {
        if (!collapsed) return;
        collapsed = false;
        params.width = WindowManager.LayoutParams.WRAP_CONTENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        try { wm.removeView(bubble); } catch (Exception ignored) {}
        wm.addView(panel, params);
    }

    private void select(int n, boolean countIt) {
        selected = n;
        if (countIt) counts[n]++;
        refresh();
        status.setText("Doorashadaada: " + n + "  (" + counts[n] + " jeer)");
        vibrate(35);
    }

    private void rollAnimated() {
        final int steps = 10;
        for (int i = 0; i < steps; i++) {
            final int idx = i;
            handler.postDelayed(() -> {
                int n = 1 + random.nextInt(6);
                selected = n;
                refresh();
                status.setText("🎲 " + n + " ...");
                if (idx == steps - 1) {
                    counts[n]++;
                    refresh();
                    status.setText("Doorashadaada: " + n + "  (" + counts[n] + " jeer)");
                    vibrate(70);
                }
            }, i * 75L);
        }
    }

    private void refresh() {
        for (int i = 1; i <= 6; i++) {
            if (numBtns[i] == null) continue;
            numBtns[i].setText(i + "\n×" + counts[i]);
            if (i == selected) {
                numBtns[i].setBackground(bg(0xFFE8B400, 16, Color.WHITE, 2));
                numBtns[i].setTextColor(Color.BLACK);
            } else {
                numBtns[i].setBackground(bg(0xFF0B3D91, 16, 0xFF2E7DFF, 2));
                numBtns[i].setTextColor(Color.WHITE);
            }
        }
    }

    private void vibrate(long ms) {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(ms);
            }
        } catch (Exception ignored) {}
    }

    private class DragListener implements View.OnTouchListener {
        private final boolean isBubble;
        private int startX, startY;
        private float touchX, touchY;
        private boolean moved;

        DragListener(boolean isBubble) { this.isBubble = isBubble; }

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startX = params.x;
                    startY = params.y;
                    touchX = e.getRawX();
                    touchY = e.getRawY();
                    moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int) (e.getRawX() - touchX);
                    int dy = (int) (e.getRawY() - touchY);
                    if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) moved = true;
                    params.x = startX + dx;
                    params.y = startY + dy;
                    try { wm.updateViewLayout(collapsed ? bubble : panel, params); } catch (Exception ignored) {}
                    return true;
                case MotionEvent.ACTION_UP:
                    if (isBubble && !moved) expand();
                    return true;
                default:
                    return false;
            }
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (wm != null) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
            try { wm.removeView(bubble); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }
}
