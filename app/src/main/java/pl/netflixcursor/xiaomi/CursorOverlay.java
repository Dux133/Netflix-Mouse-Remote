package pl.netflixcursor.xiaomi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

/** A visible, high-contrast mouse pointer; does not receive any touches or focus. */
public final class CursorOverlay extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private float x = -1, y = -1;
    private boolean clicked = false;

    CursorOverlay(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    @Override protected void onSizeChanged(int width, int height, int oldW, int oldH) {
        super.onSizeChanged(width, height, oldW, oldH);
        if (x < 0 || y < 0) {
            x = width / 2f;
            y = height / 2f;
        }
        clamp();
    }

    void moveBy(int dx, int dy) {
        if (x < 0 || y < 0) {
            x = Math.max(0, getWidth() / 2f);
            y = Math.max(0, getHeight() / 2f);
        }
        x += dx;
        y += dy;
        clamp();
        invalidate();
    }

    private void clamp() {
        x = Math.max(24, Math.min(Math.max(24, getWidth() - 24), x));
        y = Math.max(24, Math.min(Math.max(24, getHeight() - 24), y));
    }

    int[] getScreenCoordinates() {
        int[] location = new int[2];
        getLocationOnScreen(location);
        return new int[]{Math.round(x) + location[0], Math.round(y) + location[1]};
    }

    void flashClick() {
        clicked = true;
        invalidate();
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                clicked = false;
                invalidate();
            }
        }, 200);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (x < 0 || y < 0) return;
        // A black halo and white/yellow ring keep the pointer visible on any content.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(9);
        paint.setColor(Color.BLACK);
        canvas.drawCircle(x, y, clicked ? 31 : 25, paint);
        paint.setStrokeWidth(5);
        paint.setColor(clicked ? Color.rgb(60, 255, 130) : Color.YELLOW);
        canvas.drawCircle(x, y, clicked ? 31 : 25, paint);
        paint.setStrokeWidth(6);
        paint.setColor(Color.BLACK);
        canvas.drawLine(x - 36, y, x + 36, y, paint);
        canvas.drawLine(x, y - 36, x, y + 36, paint);
        paint.setStrokeWidth(3);
        paint.setColor(Color.WHITE);
        canvas.drawLine(x - 36, y, x + 36, y, paint);
        canvas.drawLine(x, y - 36, x, y + 36, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.RED);
        canvas.drawCircle(x, y, 5, paint);
    }
}
