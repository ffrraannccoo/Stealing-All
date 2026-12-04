package com.stealingall.game;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.UiModeManager;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

import java.util.Locale;

/**
 * Juego StealingAll dentro de un WebView a pantalla completa.
 * - Sirve el HTML desde assets con un origen https (localStorage y audio funcionan bien).
 * - Intercepta joystick / cruceta / control remoto y se los pasa al juego (window.SAPad).
 */
public class MainActivity extends Activity {

    private static final String START_URL = "https://appassets.androidplatform.net/assets/www/index.html";

    private WebView web;
    private boolean isTv;
    private long lastBackAt = 0;

    // estado de ejes enviado por última vez (lx, ly, rx, ry, hatX, hatY, LT, RT)
    private final float[] lastAxes = new float[8];
    private long lastAxesSent = 0;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        UiModeManager um = (UiModeManager) getSystemService(UI_MODE_SERVICE);
        PackageManager pm = getPackageManager();
        isTv = (um != null && um.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION)
                || pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
                || !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN);

        web = new WebView(this);
        web.setBackgroundColor(0xFF000000);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        // El HTML detecta "SATV" y activa el modo TV (HUD más grande, sin botones táctiles).
        s.setUserAgentString(s.getUserAgentString() + (isTv ? " SATV" : " SAAPP"));

        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setHorizontalScrollBarEnabled(false);
        web.setVerticalScrollBarEnabled(false);

        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void exit() {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        finish();
                    }
                });
            }
        }, "SAAndroid");

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            @SuppressWarnings("deprecation")
            public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                return loader.shouldInterceptRequest(Uri.parse(url));
            }
        });

        web.loadUrl(START_URL);
        hideSystemUi();
    }

    // ---------------------------------------------------------------- pantalla completa

    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        web.resumeTimers();
        hideSystemUi();
    }

    @Override
    protected void onPause() {
        web.onPause();
        web.pauseTimers();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.removeJavascriptInterface("SAAndroid");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    // ---------------------------------------------------------------- entrada: botones

    /** Índice "standard gamepad" (el mismo que usa la Gamepad API del navegador) o -1. */
    private static int padIndex(int keyCode, KeyEvent e) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_BUTTON_1:
                return 0;
            case KeyEvent.KEYCODE_BUTTON_B:
            case KeyEvent.KEYCODE_BUTTON_2:
                return 1;
            case KeyEvent.KEYCODE_BUTTON_X:
            case KeyEvent.KEYCODE_BUTTON_3:
                return 2;
            case KeyEvent.KEYCODE_BUTTON_Y:
            case KeyEvent.KEYCODE_BUTTON_4:
                return 3;
            case KeyEvent.KEYCODE_BUTTON_L1:
            case KeyEvent.KEYCODE_BUTTON_5:
                return 4;
            case KeyEvent.KEYCODE_BUTTON_R1:
            case KeyEvent.KEYCODE_BUTTON_6:
                return 5;
            case KeyEvent.KEYCODE_BUTTON_L2:
            case KeyEvent.KEYCODE_BUTTON_7:
                return 6;
            case KeyEvent.KEYCODE_BUTTON_R2:
            case KeyEvent.KEYCODE_BUTTON_8:
                return 7;
            case KeyEvent.KEYCODE_BUTTON_SELECT:
            case KeyEvent.KEYCODE_BUTTON_9:
                return 8;
            case KeyEvent.KEYCODE_BUTTON_START:
            case KeyEvent.KEYCODE_BUTTON_10:
            case KeyEvent.KEYCODE_MENU:
                return 9;
            case KeyEvent.KEYCODE_BUTTON_THUMBL:
                return 10;
            case KeyEvent.KEYCODE_BUTTON_THUMBR:
                return 11;
            case KeyEvent.KEYCODE_BUTTON_MODE:
                return 16;
            case KeyEvent.KEYCODE_DPAD_UP:
                return isDpadSource(e) ? 12 : -1;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return isDpadSource(e) ? 13 : -1;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return isDpadSource(e) ? 14 : -1;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return isDpadSource(e) ? 15 : -1;
            case KeyEvent.KEYCODE_DPAD_CENTER:
                return isDpadSource(e) ? 0 : -1;
            default:
                return -1;
        }
    }

    /** true si la tecla viene de una cruceta (control remoto / gamepad) y no de un teclado. */
    private static boolean isDpadSource(KeyEvent e) {
        int src = e.getSource();
        return (src & InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD
                || (src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent ev) {
        if (web == null) return super.dispatchKeyEvent(ev);
        int code = ev.getKeyCode();
        boolean down = ev.getAction() == KeyEvent.ACTION_DOWN;

        if (code == KeyEvent.KEYCODE_BACK) {
            if (down && ev.getRepeatCount() == 0) handleBack();
            return true;
        }

        int idx = padIndex(code, ev);
        if (idx >= 0) {
            if (!down || ev.getRepeatCount() == 0) {
                js("window.SAPad&&SAPad.b(" + idx + "," + (down ? 1 : 0) + ")");
            }
            return true;
        }
        return super.dispatchKeyEvent(ev);
    }

    // ---------------------------------------------------------------- entrada: sticks y gatillos

    private static float axis(MotionEvent ev, int axis) {
        return ev.getAxisValue(axis);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        if (web != null
                && (ev.getSource() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                && ev.getAction() == MotionEvent.ACTION_MOVE) {

            float[] cur = new float[8];
            cur[0] = axis(ev, MotionEvent.AXIS_X);
            cur[1] = axis(ev, MotionEvent.AXIS_Y);
            cur[2] = axis(ev, MotionEvent.AXIS_Z);
            cur[3] = axis(ev, MotionEvent.AXIS_RZ);
            cur[4] = axis(ev, MotionEvent.AXIS_HAT_X);
            cur[5] = axis(ev, MotionEvent.AXIS_HAT_Y);
            cur[6] = Math.max(axis(ev, MotionEvent.AXIS_LTRIGGER), axis(ev, MotionEvent.AXIS_BRAKE));
            cur[7] = Math.max(axis(ev, MotionEvent.AXIS_RTRIGGER), axis(ev, MotionEvent.AXIS_GAS));

            boolean changed = false;
            boolean allZero = true;
            for (int i = 0; i < 8; i++) {
                if (Math.abs(cur[i] - lastAxes[i]) > 0.015f) changed = true;
                if (Math.abs(cur[i]) > 0.02f) allZero = false;
            }
            if (!changed) return true;

            long now = SystemClock.uptimeMillis();
            if (!allZero && now - lastAxesSent < 8) return true; // limita la frecuencia
            lastAxesSent = now;
            System.arraycopy(cur, 0, lastAxes, 0, 8);

            js(String.format(Locale.US, "window.SAPad&&SAPad.n(%.3f,%.3f,%.3f,%.3f,%.0f,%.0f,%.3f,%.3f)",
                    cur[0], cur[1], cur[2], cur[3], cur[4], cur[5], cur[6], cur[7]));
            return true;
        }
        return super.dispatchGenericMotionEvent(ev);
    }

    // ---------------------------------------------------------------- Atrás

    private void handleBack() {
        web.evaluateJavascript("(window.SAPad?SAPad.back():false)", new android.webkit.ValueCallback<String>() {
            @Override
            public void onReceiveValue(String value) {
                if ("true".equals(value)) return; // el juego cerró un menú o abrió la configuración
                long now = SystemClock.uptimeMillis();
                if (now - lastBackAt < 2000) {
                    finish();
                } else {
                    lastBackAt = now;
                    Toast.makeText(MainActivity.this, "Presioná Atrás otra vez para salir", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void js(String code) {
        if (web != null) web.evaluateJavascript(code, null);
    }
}
