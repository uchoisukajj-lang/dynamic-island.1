package com.dynamicisland;

import android.accessibilityservice.AccessibilityService;
import android.animation.ValueAnimator;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.*;

public class IslandService extends AccessibilityService {
    // Atur supaya pas dengan posisi kamera HP kamu (satuan dp)
    static final int ATAS = 8, LEBAR = 120, TINGGI = 35;

    private WindowManager wm;
    private TextView pil;
    private WindowManager.LayoutParams p;
    private ValueAnimator anim;
    private boolean terbuka;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tutup = () -> ubah(LEBAR, TINGGI, "");

    private final BroadcastReceiver cas = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            ubah(230, TINGGI, "⚡ Mengisi  " + baterai() + "%");
            pil.setTextColor(Color.rgb(48, 209, 88));
            h.postDelayed(tutup, 3000);
        }
    };

    @Override protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        pil = new TextView(this);
        pil.setGravity(Gravity.CENTER);
        pil.setTextSize(15);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.BLACK);
        bg.setCornerRadius(dp(42));
        pil.setBackground(bg);

        p = new WindowManager.LayoutParams(dp(LEBAR), dp(TINGGI),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = dp(ATAS);
        if (Build.VERSION.SDK_INT >= 28) p.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

        pil.setOnClickListener(v -> {
            if (terbuka) { ubah(LEBAR, TINGGI, ""); return; }
            String jam = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
            ubah(340, 84, jam + "\nBaterai " + baterai() + "%");
            h.postDelayed(tutup, 4000);
        });
        wm.addView(pil, p);
        registerReceiver(cas, new IntentFilter(Intent.ACTION_POWER_CONNECTED));
    }

    private void ubah(int lebar, int tinggi, String teks) {
        h.removeCallbacks(tutup);
        if (anim != null) anim.cancel();
        terbuka = lebar != LEBAR;
        pil.setText(teks);
        pil.setTextColor(Color.WHITE);
        final int w0 = p.width, h0 = p.height, w1 = dp(lebar), h1 = dp(tinggi);
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(550);
        // pegas teredam: memantul halus seperti iOS
        anim.setInterpolator(t -> t >= 1 ? 1f
                : (float) (1 - Math.exp(-7 * t) * Math.cos(9 * t)));
        anim.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            p.width = Math.round(w0 + (w1 - w0) * f);
            p.height = Math.round(h0 + (h1 - h0) * f);
            wm.updateViewLayout(pil, p);
        });
        anim.start();
    }

    private int baterai() {
        return ((BatteryManager) getSystemService(BATTERY_SERVICE))
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    @Override public void onDestroy() {
        h.removeCallbacks(tutup);
        if (anim != null) anim.cancel();
        if (pil != null) {
            unregisterReceiver(cas);
            wm.removeView(pil);
        }
        super.onDestroy();
    }
}
