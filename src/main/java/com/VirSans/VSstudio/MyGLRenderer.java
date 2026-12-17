package com.VirSans.VSstudio;

import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class MyGLRenderer implements GLSurfaceView.Renderer {

    private Cube cubeMesh;
    private Scene activeScene;

    private final float[] projectionMatrix = new float[16];
    private final float[] viewMatrix = new float[16];

    private float targetX = 0.0f;
    private float targetY = 0.0f;
    private float targetZ = 0.0f;

    private float cameraYaw = 0.0f;
    private float cameraPitch = 30.0f;
    private float cameraDistance = 5.0f;

    private long lastTimeNanos = 0;

    public void setScene(Scene scene) {
        this.activeScene = scene;
    }

    public void addCameraRotation(float deltaYaw, float deltaPitch) {
        this.cameraYaw += deltaYaw;
        this.cameraPitch += deltaPitch;

        if (this.cameraPitch > 89.0f) this.cameraPitch = 89.0f;
        if (this.cameraPitch < -89.0f) this.cameraPitch = -89.0f;
    }

    public void addCameraZoom(float deltaDistance) {
        this.cameraDistance += deltaDistance;
        if (this.cameraDistance < 1.5f) this.cameraDistance = 1.5f;
        if (this.cameraDistance > 30.0f) this.cameraDistance = 30.0f;
    }

    public void moveCamera(float dx, float dy, float dz) {
        double yawRad = Math.toRadians(cameraYaw);

        targetX += (float) (dx * Math.cos(yawRad) + dz * Math.sin(yawRad));
        targetY += dy;
        targetZ += (float) (-dx * Math.sin(yawRad) + dz * Math.cos(yawRad));
    }

    public void focusOnPosition(float x, float y, float z) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES30.glClearColor(0.12f, 0.12f, 0.14f, 1.0f);
        GLES30.glEnable(GLES30.GL_DEPTH_TEST);

        cubeMesh = new Cube();
        lastTimeNanos = System.nanoTime();
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES30.glViewport(0, 0, width, height);
        float aspect = (float) width / (height == 0 ? 1 : height);
        Matrix.perspectiveM(projectionMatrix, 0, 45.0f, aspect, 0.1f, 100.0f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long now = System.nanoTime();
        float deltaTime = (now - lastTimeNanos) / 1000000000.0f;
        lastTimeNanos = now;

        // Cap max delta time to prevent physics clipping on lag spikes
        if (deltaTime > 0.1f) deltaTime = 0.1f;

        if (activeScene != null) {
            activeScene.update(deltaTime);
        }

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT | GLES30.GL_DEPTH_BUFFER_BIT);

        double yawRad = Math.toRadians(cameraYaw);
        double pitchRad = Math.toRadians(cameraPitch);

        float eyeX = targetX + (float) (cameraDistance * Math.cos(pitchRad) * Math.sin(yawRad));
        float eyeY = targetY + (float) (cameraDistance * Math.sin(pitchRad));
        float eyeZ = targetZ + (float) (cameraDistance * Math.cos(pitchRad) * Math.cos(yawRad));

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, targetX, targetY, targetZ, 0f, 1.0f, 0f);

        if (activeScene != null) {
            for (GameObject obj : activeScene.getGameObjects()) {
                obj.draw(cubeMesh, viewMatrix, projectionMatrix);
            }
        }
    }
}