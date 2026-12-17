package com.VirSans.VSstudio;

public class Quaternion {
    public float w, x, y, z;

    public Quaternion() {
        identity();
    }

    public Quaternion(float w, float x, float y, float z) {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Quaternion identity() {
        this.w = 1.0f;
        this.x = 0.0f;
        this.y = 0.0f;
        this.z = 0.0f;
        return this;
    }

    public static Quaternion fromEuler(float rotXDeg, float rotYDeg, float rotZDeg) {
        double xRad = Math.toRadians(rotXDeg) * 0.5;
        double yRad = Math.toRadians(rotYDeg) * 0.5;
        double zRad = Math.toRadians(rotZDeg) * 0.5;

        float sinX = (float) Math.sin(xRad), cosX = (float) Math.cos(xRad);
        float sinY = (float) Math.sin(yRad), cosY = (float) Math.cos(yRad);
        float sinZ = (float) Math.sin(zRad), cosZ = (float) Math.cos(zRad);

        float qw = cosX * cosY * cosZ + sinX * sinY * sinZ;
        float qx = sinX * cosY * cosZ - cosX * sinY * sinZ;
        float qy = cosX * sinY * cosZ + sinX * cosY * sinZ;
        float qz = cosX * cosY * sinZ - sinX * sinY * cosZ;

        return new Quaternion(qw, qx, qy, qz).normalize();
    }

    public Vector3 toEuler() {
        float sinr_cosp = 2.0f * (w * x + y * z);
        float cosr_cosp = 1.0f - 2.0f * (x * x + y * y);
        float rotX = (float) Math.atan2(sinr_cosp, cosr_cosp);

        float sinp = 2.0f * (w * y - z * x);
        float rotY;
        if (Math.abs(sinp) >= 1)
            rotY = (float) Math.copySign(Math.PI / 2, sinp);
        else
            rotY = (float) Math.asin(sinp);

        float siny_cosp = 2.0f * (w * z + x * y);
        float cosy_cosp = 1.0f - 2.0f * (y * y + z * z);
        float rotZ = (float) Math.atan2(siny_cosp, cosy_cosp);

        return new Vector3((float) Math.toDegrees(rotX), (float) Math.toDegrees(rotY), (float) Math.toDegrees(rotZ));
    }

    public void toRotationMatrix(float[] matrix) {
        float xx = x * x, xy = x * y, xz = x * z, xw = x * w;
        float yy = y * y, yz = y * z, yw = y * w;
        float zz = z * z, zw = z * w;

        matrix[0] = 1.0f - 2.0f * (yy + zz);
        matrix[1] = 2.0f * (xy + zw);
        matrix[2] = 2.0f * (xz - yw);
        matrix[3] = 0.0f;

        matrix[4] = 2.0f * (xy - zw);
        matrix[5] = 1.0f - 2.0f * (xx + zz);
        matrix[6] = 2.0f * (yz + xw);
        matrix[7] = 0.0f;

        matrix[8] = 2.0f * (xz + yw);
        matrix[9] = 2.0f * (yz - xw);
        matrix[10] = 1.0f - 2.0f * (xx + yy);
        matrix[11] = 0.0f;

        matrix[12] = 0.0f;
        matrix[13] = 0.0f;
        matrix[14] = 0.0f;
        matrix[15] = 1.0f;
    }

    public Quaternion multiply(Quaternion q) {
        float nw = w * q.w - x * q.x - y * q.y - z * q.z;
        float nx = w * q.x + x * q.w + y * q.z - z * q.y;
        float ny = w * q.y - x * q.z + y * q.w + z * q.x;
        float nz = w * q.z + x * q.y - y * q.x + z * q.w;
        return new Quaternion(nw, nx, ny, nz);
    }

    public Quaternion conjugate() {
        return new Quaternion(w, -x, -y, -z);
    }

    public Quaternion normalize() {
        float lenSq = w * w + x * x + y * y + z * z;
        if (lenSq > 0.00001f) {
            float invLen = 1.0f / (float) Math.sqrt(lenSq);
            w *= invLen;
            x *= invLen;
            y *= invLen;
            z *= invLen;
        } else {
            identity();
        }
        return this;
    }

    public Vector3 rotateVector(Vector3 v) {
        Vector3 qv = new Vector3(x, y, z);
        Vector3 uv = qv.cross(v);
        Vector3 uuv = qv.cross(uv);

        uv = uv.scale(2.0f * w);
        uuv = uuv.scale(2.0f);

        return v.add(uv).add(uuv);
    }
}