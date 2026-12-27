package com.bashka.ludodice;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Random;

public class MainActivity extends Activity {
    private TextView status;
    private TextView result;
    private final Button[] numBtns = new Button[7];
    private final int[] counts = new int[7];
    private int selected = 0;

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private GradientDrawable bg(int color, int radius, int strokeColor, int strokeW) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (strokeW > 0) d.setStroke(dp(strokeW), strokeColor);
        return d;
    }

    private TextView text(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private Button button(String s, int color, int textColor) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(17);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(textColor);
        b.setAllCaps(false);
        b.setBackground(bg(color, 16, 0xFFE8B400, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58));
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF071633);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));
        scroll.addView(root);

        TextView title = text("🎲 BASHKA LUDO 1–6", 30, 0xFFE8B400, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = text("Floating lambar 1 ilaa 6 — Ludo Star dusha ka shaqeeya", 16, Color.WHITE, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(6), 0, dp(14));
        root.addView(sub);

        TextView note = text("Sida loo isticmaalo:\n1) Ogolaanshaha “Draw over other apps” sii\n2) Taabo “Bilow Floating 1–6”\n3) Fur Ludo Star — lambarradu way dul sabbaynayaan\n4) Lambar taabo ama 🎲 ROLL taabo. Madaxa panel-ka jiid si aad u dhaqaajiso, “—” waa yareyn, “✕” waa xirid.\n\nApp-kani waa helper/tracker oo keliya: dice-ka Ludo Star ma beddelo.",
                15, 0xFFD6E4FF, false);
        note.setBackground(bg(0xFF0B2A5E, 16, 0xFF2E7DFF, 1));
        note.setPadding(dp(14), dp(14), dp(14), dp(14));
        root.addView(note);

        status = text("", 15, 0xFF7CFFB2, true);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(14), 0, dp(4));
        root.addView(status);

        Button perm = button("1) Ogolaansho sii — Draw over other apps", 0xFF0B3D91, Color.WHITE);
        perm.setOnClickListener(v -> openOverlaySettings());
        root.addView(perm);

        Button start = button("2) ▶ Bilow Floating 1–6", 0xFFE8B400, Color.BLACK);
        start.setOnClickListener(v -> startFloating());
        root.addView(start);

        Button stop = button("■ Jooji Floating-ka", 0xFF8E1020, Color.WHITE);
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, FloatingService.class));
            Toast.makeText(this, "Floating waa la joojiyay", Toast.LENGTH_SHORT).show();
        });
        root.addView(stop);

        Button ludo = button("3) Fur Ludo Star", 0xFF0E7A3E, Color.WHITE);
        ludo.setOnClickListener(v -> openLudo());
        root.addView(ludo);

        TextView testTitle = text("Halkan ku tijaabi 1–6:", 17, Color.WHITE, true);
        testTitle.setPadding(0, dp(18), 0, dp(6));
        root.addView(testTitle);

        for (int row = 0; row < 2; row++) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 1; col <= 3; col++) {
                final int n = row * 3 + col;
                Button b = new Button(this);
                b.setText(n + "\n×0");
                b.setTextSize(24);
                b.setTypeface(Typeface.DEFAULT_BOLD);
                b.setTextColor(Color.WHITE);
                b.setAllCaps(false);
                b.setBackground(bg(0xFF0B3D91, 18, 0xFF2E7DFF, 2));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(84), 1f);
                lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                b.setLayoutParams(lp);
                b.setOnClickListener(v -> select(n, true));
                numBtns[n] = b;
                r.addView(b);
            }
            root.addView(r);
        }

        result = text("Lambar dooro ama ROLL taabo", 18, 0xFFE8B400, true);
        result.setGravity(Gravity.CENTER);
        result.setPadding(0, dp(10), 0, dp(6));
        root.addView(result);

        Button roll = button("🎲 ROLL — lambar random ah", 0xFFE8B400, Color.BLACK);
        roll.setOnClickListener(v -> select(1 + new Random().nextInt(6), true));
        root.addView(roll);

        Button reset = button("↺ Tirada nadiifi", 0xFF26324D, Color.WHITE);
        reset.setOnClickListener(v -> {
            for (int i = 1; i <= 6; i++) counts[i] = 0;
            selected = 0;
            refresh();
            result.setText("Tiradu waa nadiif");
        });
        root.addView(reset);

        TextView foot = text("Bashka Studio • Bilaash • Internet ma isticmaalo • Token ma rabo", 13, 0xFF9FB6DD, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(16), 0, 0);
        root.addView(foot);

        setContentView(scroll);
    }

    private void select(int n, boolean countIt) {
        selected = n;
        if (countIt) counts[n]++;
        refresh();
        result.setText("Lambarku waa: " + n + "  (" + counts[n] + " jeer)");
    }

    private void refresh() {
        for (int i = 1; i <= 6; i++) {
            if (numBtns[i] == null) continue;
            numBtns[i].setText(i + "\n×" + counts[i]);
            if (i == selected) {
                numBtns[i].setBackground(bg(0xFFE8B400, 18, Color.WHITE, 2));
                numBtns[i].setTextColor(Color.BLACK);
            } else {
                numBtns[i].setBackground(bg(0xFF0B3D91, 18, 0xFF2E7DFF, 2));
                numBtns[i].setTextColor(Color.WHITE);
            }
        }
    }

    private void openOverlaySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        }
    }

    private void startFloating() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Marka hore ogolaanshaha sii", Toast.LENGTH_LONG).show();
            openOverlaySettings();
            return;
        }
        Intent i = new Intent(this, FloatingService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
        Toast.makeText(this, "Floating 1–6 waa bilowday ✅ Hadda Ludo Star fur", Toast.LENGTH_LONG).show();
    }

    private void openLudo() {
        String[] pkgs = {"com.superking.ludo.star", "com.gameberry.ludo.star", "com.ludo.king"};
        for (String p : pkgs) {
            Intent i = getPackageManager().getLaunchIntentForPackage(p);
            if (i != null) {
                startActivity(i);
                return;
            }
        }
        Toast.makeText(this, "Ludo Star gacanta ku fur — floating-ku dusha ayuu ahaanayaa", Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (status != null) {
            status.setText(Settings.canDrawOverlays(this)
                    ? "✅ Ogolaanshuhu waa diyaar — Bilow Floating taabo"
                    : "⚠️ Ogolaanshuhu wali ma jiro — badhanka 1 taabo");
        }
    }
}
