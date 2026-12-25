package com.rifthunter.survival;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;
import android.widget.Toast;

/**
 * Touch-enabled native OpenGL ES map viewer.
 * Drag to orbit the camera; pinch to zoom in and out.
 */
public final class NeonMapView extends GLSurfaceView {
    private final NeonMapRenderer renderer;
    private float previousX;
    private float previousY;
    private float previousSpan;
    private boolean pinching;

    public NeonMapView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        // Recreate the GL context after resume instead of reusing stale OEM driver state.
        setPreserveEGLContextOnPause(false);
        renderer = new NeonMapRenderer();
        renderer.setFailureListener(message -> post(() -> {
            setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
            Toast.makeText(getContext(), "RIFT HUNTER: " + message,
                    Toast.LENGTH_LONG).show();
        }));
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                previousX = event.getX();
                previousY = event.getY();
                pinching = false;
                return true;

            case MotionEvent.ACTION_POINTER_DOWN:
                if (event.getPointerCount() >= 2) {
                    previousSpan = span(event);
                    pinching = true;
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() >= 2) {
                    float currentSpan = span(event);
                    if (previousSpan > 0f && currentSpan > 0f) {
                        renderer.zoom(currentSpan / previousSpan);
                    }
                    previousSpan = currentSpan;
                    pinching = true;
                } else if (!pinching) {
                    float x = event.getX();
                    float y = event.getY();
                    renderer.orbit(x - previousX, y - previousY);
                    previousX = x;
                    previousY = y;
                }
                return true;

            case MotionEvent.ACTION_POINTER_UP:
                previousSpan = 0f;
                pinching = event.getPointerCount() > 2;
                if (event.getPointerCount() >= 2) {
                    int remaining = event.getActionIndex() == 0 ? 1 : 0;
                    previousX = event.getX(remaining);
                    previousY = event.getY(remaining);
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                pinching = false;
                previousSpan = 0f;
                return true;

            default:
                return true;
        }
    }

    private static float span(MotionEvent event) {
        if (event.getPointerCount() < 2) return 0f;
        float dx = event.getX(0) - event.getX(1);
        float dy = event.getY(0) - event.getY(1);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
}
