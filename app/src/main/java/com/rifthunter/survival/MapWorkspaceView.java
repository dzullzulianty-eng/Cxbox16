package com.rifthunter.survival;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Empty native map workspace.
 *
 * This view intentionally draws no terrain, props, spawn zones, player,
 * character, enemies, textures, or imported map assets. It is the clean
 * Java Canvas starting point for rebuilding the world from zero.
 */
public final class MapWorkspaceView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF panel = new RectF();
    private final float density;

    private final int backgroundColor = Color.rgb(16, 24, 19);
    private final int panelColor = Color.rgb(24, 34, 27);
    private final int borderColor = Color.rgb(52, 68, 56);
    private final int primaryTextColor = Color.rgb(235, 242, 232);
    private final int secondaryTextColor = Color.rgb(151, 168, 153);
    private final int accentColor = Color.rgb(157, 205, 117);

    public MapWorkspaceView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        setFocusable(true);
        setFocusableInTouchMode(true);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
    }

    private float dp(float value) {
        return value * density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        final float width = getWidth();
        final float height = getHeight();

        // Completely empty workspace background: no old world is rendered.
        canvas.drawColor(backgroundColor);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(panelColor);
        panel.set(dp(14), dp(18), width - dp(14), dp(88));
        canvas.drawRoundRect(panel, dp(15), dp(15), paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(borderColor);
        canvas.drawRoundRect(panel, dp(15), dp(15), paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        paint.setTextSize(dp(17));
        paint.setColor(primaryTextColor);
        canvas.drawText("RIFT HUNTER", dp(28), dp(47), paint);

        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextSize(dp(9));
        paint.setColor(accentColor);
        canvas.drawText("JAVA NATIVE MAP WORKSPACE", dp(29), dp(66), paint);

        // The large central area is intentionally blank for a future map.
        float left = dp(14);
        float top = dp(105);
        float right = width - dp(14);
        float bottom = Math.max(top + dp(160), height - dp(58));
        panel.set(left, top, right, bottom);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(panelColor);
        canvas.drawRoundRect(panel, dp(14), dp(14), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(borderColor);
        canvas.drawRoundRect(panel, dp(14), dp(14), paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-bold", Typeface.NORMAL));
        paint.setTextSize(dp(13));
        paint.setColor(primaryTextColor);
        float centerX = width / 2f;
        float centerY = (top + bottom) / 2f;
        canvas.drawText("KANVAS MAP KOSONG", centerX, centerY - dp(10), paint);

        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        paint.setTextSize(dp(10));
        paint.setColor(secondaryTextColor);
        canvas.drawText("Belum ada terrain, objek, atau karakter.", centerX, centerY + dp(12), paint);
        canvas.drawText("Dunia akan dibuat dari nol.", centerX, centerY + dp(30), paint);

        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTextSize(dp(8));
        paint.setColor(secondaryTextColor);
        canvas.drawText("NATIVE ANDROID  •  JAVA CANVAS  •  TANPA THREE.JS",
                dp(18), height - dp(24), paint);
    }
}
