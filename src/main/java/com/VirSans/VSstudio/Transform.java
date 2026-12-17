package com.VirSans.VSstudio;

import android.opengl.Matrix;

public class Transform {
    public float posX = 0.0f;
    public float posY = 0.0f;
    public float posZ = 0.0f;

    public float rotX = 0.0f;
    public float rotY = 0.0f;
    public float rotZ = 0.0f;

    public float scaleX = 1.0f;
    public float scaleY = 1.0f;
    public float scaleZ = 1.0f;

    public Quaternion rotationQuaternion = null;

    public void getModelMatrix(float[] modelMatrix) {
        Matrix.setIdentityM(modelMatrix, 0);
        Matrix.translateM(modelMatrix, 0, posX, posY, posZ);

        if (rotationQuaternion != null) {
            float[] rotMatrix = new float[16];
            rotationQuaternion.toRotationMatrix(rotMatrix);
            Matrix.multiplyMM(modelMatrix, 0, modelMatrix, 0, rotMatrix, 0);
        } else {
            Matrix.rotateM(modelMatrix, 0, rotZ, 0, 0, 1);
            Matrix.rotateM(modelMatrix, 0, rotY, 0, 1, 0);
            Matrix.rotateM(modelMatrix, 0, rotX, 1, 0, 0);
        }

        Matrix.scaleM(modelMatrix, 0, scaleX, scaleY, scaleZ);
    }
}