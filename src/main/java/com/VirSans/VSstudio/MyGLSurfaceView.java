package com.VirSans.VSstudio;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.util.AttributeSet;
import android.view.MotionEvent;

public class MyGLSurfaceView extends GLSurfaceView {

    private MyGLRenderer renderer;

    private float previousX;
    private float previousY;
    private float previousPinchDistance = -1f;

    public MyGLSurfaceView(Context context) {
        super(context);
        init();
    }

    public MyGLSurfaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setEGLContextClientVersion(3);
        renderer = new MyGLRenderer();
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int pointerCount = event.getPointerCount();

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_POINTER_UP:
                // Re-anchor coordinates when fingers touch or lift to prevent delta jumps
                previousX = event.getX(0);
                previousY = event.getY(0);
                previousPinchDistance = -1f;
                break;

            case MotionEvent.ACTION_MOVE:
                if (pointerCount == 1) {
                    // Single finger: Orbit rotation
                    float x = event.getX();
                    float y = event.getY();

                    float dx = x - previousX;
                    float dy = y - previousY;

                    // -dx corrects horizontal rotation direction
                    renderer.addCameraRotation(-dx * 0.4f, dy * 0.4f);

                    previousX = x;
                    previousY = y;

                } else if (pointerCount == 2) {
                    // Two fingers: Pinch to Zoom
                    float x0 = event.getX(0);
                    float y0 = event.getY(0);
                    float x1 = event.getX(1);
                    float y1 = event.getY(1);

                    float currentDistance = (float) Math.hypot(x1 - x0, y1 - y0);

                    if (previousPinchDistance > 0) {
                        float deltaDistance = currentDistance - previousPinchDistance;
                        renderer.addCameraZoom(-deltaDistance * 0.01f);
                    }

                    previousPinchDistance = currentDistance;
                    // Update single-finger tracker to primary finger so lifting 1 finger doesn't jump
                    previousX = event.getX(0);
                    previousY = event.getY(0);
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                previousPinchDistance = -1f;
                break;
        }

        return true;
    }
	
    public void setScene(Scene scene) {
        if (renderer != null) {
            renderer.setScene(scene);
        }
    }
	public void moveCamera(float dx, float dy, float dz) {
        if (renderer != null) {
            renderer.moveCamera(dx, dy, dz);
        }
    }

    public void focusOnPosition(float x, float y, float z) {
        if (renderer != null) {
            renderer.focusOnPosition(x, y, z);
        }
    }
}