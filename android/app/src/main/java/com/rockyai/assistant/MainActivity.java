package com.rockyai.assistant;

import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.webkit.JavascriptInterface;

import androidx.activity.EdgeToEdge;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private WindowManager wm;
    private TextView bubble;
    private WindowManager.LayoutParams params;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        getBridge().getWebView().addJavascriptInterface(
            new RockyControls(), "RockyNative"
        );
    }

    public class RockyControls {
        @JavascriptInterface
        public void requestPermission() {
            runOnUiThread(() -> {
                if (Settings.canDrawOverlays(MainActivity.this)) {
                    showBubble();
                } else {
                    Intent i = new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())
                    );
                    startActivity(i);
                }
            });
        }

        @JavascriptInterface
        public void show() {
            runOnUiThread(() -> showBubble());
        }

        @JavascriptInterface
        public void hide() {
            runOnUiThread(() -> hideBubble());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Settings.canDrawOverlays(this) && bubble == null) {
            // आइकन यूज़र के Show दबाने पर ही दिखेगा।
        }
    }

    private void showBubble() {
        if (!Settings.canDrawOverlays(this) || bubble != null) return;

        bubble = new TextView(this);
        bubble.setText("R");
        bubble.setTextColor(Color.WHITE);
        bubble.setTextSize(21);
        bubble.setGravity(Gravity.CENTER);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.rgb(0, 160, 220));
        bg.setStroke(3, Color.WHITE);
        bubble.setBackground(bg);

        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
            52, 52, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 16;
        params.y = 180;

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float downX, downY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = params.x;
                        startY = params.y;
                        downX = event.getRawX();
                        downY = event.getRawY();
                        moved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int)(event.getRawX() - downX);
                        int dy = (int)(event.getRawY() - downY);
                        if (Math.abs(dx) > 8 || Math.abs(dy) > 8) moved = true;
                        params.x = Math.max(0, startX - dx);
                        params.y = Math.max(0, startY + dy);
                        wm.updateViewLayout(bubble, params);
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            Intent launch = getPackageManager()
                                .getLaunchIntentForPackage(getPackageName());
                            if (launch != null) {
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(launch);
                            }
                        }
                        return true;
                }
                return true;
            }
        });

        wm.addView(bubble, params);
    }

    private void hideBubble() {
        if (bubble != null) {
            wm.removeView(bubble);
            bubble = null;
        }
    }

    @Override
    protected void onDestroy() {
        hideBubble();
        super.onDestroy();
    }
}
