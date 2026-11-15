package pl.netflixcursor.xiaomi;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android 6.0 (API 23): accessibility keyboard filter + trusted non-touchable cursor overlay.
 * No raw /dev/input access, no system modification, no Netflix credentials.
 */
public class RemoteCursorService extends AccessibilityService {
    private static final String TAG = "NetflixMouseRemote";
    static final String PREFS = "cursor_settings";
    static final String KEY_ENABLED = "enabled";
    static final String KEY_STEP = "step";
    private static final String NETFLIX = "com.netflix.mediaclient";
    private static final long HIDE_AFTER_MS = 6500;

    private WindowManager windowManager;
    private CursorOverlay cursor;
    private boolean cursorAttached = false;
    private boolean targetForeground = false;
    private boolean keyFilteringActive = false;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService tapExecutor = Executors.newSingleThreadExecutor();
    private final Runnable hideCursor = new Runnable() {
        @Override public void run() {
            if (cursor != null) cursor.setVisibility(View.INVISIBLE);
        }
    };

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED |
                    AccessibilityEvent.TYPE_WINDOWS_CHANGED |
                    AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
            setServiceInfo(info);
        }
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        Log.i(TAG, "Accessibility service connected");
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        final int type = event.getEventType();
        // Window focus transitions are preferred. Content events only help with apps
        // that don't always report a state change on their initial startup.
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                type != AccessibilityEvent.TYPE_WINDOWS_CHANGED &&
                type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return;

        String pkg = event.getPackageName().toString();
        String cls = event.getClassName() == null ? "" : event.getClassName().toString();
        boolean isNetflix = NETFLIX.equals(pkg);
        boolean isTest = getPackageName().equals(pkg) &&
                prefs().getBoolean("test_open", false);

        if (isNetflix || isTest) {
            if (!targetForeground) {
                targetForeground = true;
                keyFilteringActive = true;
                if (prefs().getBoolean(KEY_ENABLED, true)) {
                    ensureOverlay();
                    revealCursor();
                }
            }
        } else if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                !pkg.equals("com.android.systemui") &&
                !pkg.equals("com.android.inputmethod.latin") &&
                !pkg.startsWith("com.google.android.inputmethod")) {
            // Don't consume the remote in the launcher, system settings, or other apps.
            targetForeground = false;
            keyFilteringActive = false;
            hideOverlay();
        }
    }

    @Override protected boolean onKeyEvent(KeyEvent event) {
        if (!targetForeground || !keyFilteringActive ||
                !prefs().getBoolean(KEY_ENABLED, true)) return false;

        int code = event.getKeyCode();
        boolean arrow = code == KeyEvent.KEYCODE_DPAD_LEFT ||
                code == KeyEvent.KEYCODE_DPAD_RIGHT ||
                code == KeyEvent.KEYCODE_DPAD_UP ||
                code == KeyEvent.KEYCODE_DPAD_DOWN;
        boolean enter = code == KeyEvent.KEYCODE_ENTER ||
                code == KeyEvent.KEYCODE_DPAD_CENTER ||
                code == KeyEvent.KEYCODE_NUMPAD_ENTER;

        if (!arrow && !enter) return false; // BACK, HOME, volume always work normally.
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            ensureOverlay();
            revealCursor();
            if (arrow) {
                int step = prefs().getInt(KEY_STEP, 80);
                if (event.getRepeatCount() > 2) step *= 2;
                int dx = 0, dy = 0;
                switch (code) {
                    case KeyEvent.KEYCODE_DPAD_LEFT:  dx = -step; break;
                    case KeyEvent.KEYCODE_DPAD_RIGHT: dx = step; break;
                    case KeyEvent.KEYCODE_DPAD_UP:    dy = -step; break;
                    case KeyEvent.KEYCODE_DPAD_DOWN:  dy = step; break;
                }
                if (cursor != null) cursor.moveBy(dx, dy);
            } else if (event.getRepeatCount() == 0) {
                clickCursor();
            }
        }
        // Consume BOTH down and up, keeping the stream consistent.
        return true;
    }

    private void ensureOverlay() {
        if (cursorAttached || windowManager == null) return;
        cursor = new CursorOverlay(this);
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.setTitle("Netflix mouse cursor");
        try {
            windowManager.addView(cursor, params);
            cursorAttached = true;
        } catch (RuntimeException ex) {
            Log.e(TAG, "Cannot create accessibility overlay", ex);
            cursor = null;
        }
    }

    private void revealCursor() {
        if (cursor == null) return;
        cursor.setVisibility(View.VISIBLE);
        ui.removeCallbacks(hideCursor);
        ui.postDelayed(hideCursor, HIDE_AFTER_MS);
    }

    private void hideOverlay() {
        ui.removeCallbacks(hideCursor);
        if (cursorAttached && cursor != null) {
            try { windowManager.removeView(cursor); }
            catch (RuntimeException ex) { Log.w(TAG, "Overlay removal: " + ex); }
        }
        cursorAttached = false;
        cursor = null;
    }

    private void clickCursor() {
        if (cursor == null) return;
        final int[] coords = cursor.getScreenCoordinates();
        cursor.flashClick();
        // Root is needed on Android 6 for touch injection from a background service;
        // AccessibilityService.dispatchGesture() did not exist until Android 7.
        tapExecutor.execute(new Runnable() {
            @Override public void run() {
                Process process = null;
                try {
                    process = new ProcessBuilder("su", "-c",
                            "/system/bin/input tap " + coords[0] + " " + coords[1])
                            .redirectErrorStream(true).start();
                    BufferedReader out = new BufferedReader(
                            new InputStreamReader(process.getInputStream()));
                    String line;
                    while ((line = out.readLine()) != null) Log.d(TAG, "su: " + line);
                    int result = process.waitFor();
                    if (result != 0) Log.w(TAG, "Root tap failed, exit=" + result);
                } catch (Exception ex) {
                    Log.e(TAG, "Root tap failed", ex);
                } finally {
                    if (process != null) process.destroy();
                }
            }
        });
    }

    @Override public void onInterrupt() {
        // The system may interrupt accessibility; when resumed it will send events again.
    }

    @Override public void onDestroy() {
        hideOverlay();
        tapExecutor.shutdownNow();
        super.onDestroy();
    }
}
