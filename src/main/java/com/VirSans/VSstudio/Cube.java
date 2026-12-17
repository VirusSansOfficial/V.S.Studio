package com.VirSans.VSstudio;

import android.opengl.GLES30;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

public class Cube {

    private final FloatBuffer vertexBuffer;
    private final FloatBuffer colorBuffer;
    private final ShortBuffer indexBuffer;

    private final int program;

    private static final float[] VERTICES = {
        -0.5f,  0.5f,  0.5f,
        -0.5f, -0.5f,  0.5f,
         0.5f, -0.5f,  0.5f,
         0.5f,  0.5f,  0.5f,
        -0.5f,  0.5f, -0.5f,
        -0.5f, -0.5f, -0.5f,
         0.5f, -0.5f, -0.5f,
         0.5f,  0.5f, -0.5f
    };

    private static final float[] COLORS = {
        1.0f, 0.2f, 0.2f, 1.0f,
        0.2f, 1.0f, 0.2f, 1.0f,
        0.2f, 0.2f, 1.0f, 1.0f,
        1.0f, 1.0f, 0.2f, 1.0f,
        1.0f, 0.2f, 1.0f, 1.0f,
        0.2f, 1.0f, 1.0f, 1.0f,
        0.6f, 0.6f, 0.6f, 1.0f,
        0.9f, 0.9f, 0.9f, 1.0f
    };

    private static final short[] INDICES = {
        0, 1, 2,  0, 2, 3,
        4, 6, 5,  4, 7, 6,
        4, 5, 1,  4, 1, 0,
        3, 2, 6,  3, 6, 7,
        4, 0, 3,  4, 3, 7,
        1, 5, 6,  1, 6, 2
    };

    private static final String VERTEX_SHADER_CODE =
        "#version 300 es\n" +
        "uniform mat4 uMVPMatrix;\n" +
        "in vec4 aPosition;\n" +
        "in vec4 aColor;\n" +
        "out vec4 vColor;\n" +
        "void main() {\n" +
        "    gl_Position = uMVPMatrix * aPosition;\n" +
        "    vColor = aColor;\n" +
        "}\n";

    private static final String FRAGMENT_SHADER_CODE =
        "#version 300 es\n" +
        "precision mediump float;\n" +
        "in vec4 vColor;\n" +
        "uniform bool uIsSelected;\n" +
        "out vec4 fragColor;\n" +
        "void main() {\n" +
        "    if (uIsSelected) {\n" +
        "        // Orange highlight tint when selected\n" +
        "        fragColor = mix(vColor, vec4(1.0, 0.6, 0.0, 1.0), 0.5);\n" +
        "    } else {\n" +
        "        fragColor = vColor;\n" +
        "    }\n" +
        "}\n";

    public Cube() {
        ByteBuffer bb = ByteBuffer.allocateDirect(VERTICES.length * 4);
        bb.order(ByteOrder.nativeOrder());
        vertexBuffer = bb.asFloatBuffer();
        vertexBuffer.put(VERTICES);
        vertexBuffer.position(0);

        ByteBuffer cb = ByteBuffer.allocateDirect(COLORS.length * 4);
        cb.order(ByteOrder.nativeOrder());
        colorBuffer = cb.asFloatBuffer();
        colorBuffer.put(COLORS);
        colorBuffer.position(0);

        ByteBuffer ib = ByteBuffer.allocateDirect(INDICES.length * 2);
        ib.order(ByteOrder.nativeOrder());
        indexBuffer = ib.asShortBuffer();
        indexBuffer.put(INDICES);
        indexBuffer.position(0);

        int vertexShader = loadShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER_CODE);
        int fragmentShader = loadShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_CODE);

        program = GLES30.glCreateProgram();
        GLES30.glAttachShader(program, vertexShader);
        GLES30.glAttachShader(program, fragmentShader);
        GLES30.glLinkProgram(program);
    }

    public void draw(float[] mvpMatrix, boolean isSelected) {
        GLES30.glUseProgram(program);

        int positionHandle = GLES30.glGetAttribLocation(program, "aPosition");
        GLES30.glEnableVertexAttribArray(positionHandle);
        GLES30.glVertexAttribPointer(positionHandle, 3, GLES30.GL_FLOAT, false, 12, vertexBuffer);

        int colorHandle = GLES30.glGetAttribLocation(program, "aColor");
        GLES30.glEnableVertexAttribArray(colorHandle);
        GLES30.glVertexAttribPointer(colorHandle, 4, GLES30.GL_FLOAT, false, 16, colorBuffer);

        int mvpMatrixHandle = GLES30.glGetUniformLocation(program, "uMVPMatrix");
        GLES30.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0);

        int selectedHandle = GLES30.glGetUniformLocation(program, "uIsSelected");
        GLES30.glUniform1i(selectedHandle, isSelected ? 1 : 0);

        GLES30.glDrawElements(GLES30.GL_TRIANGLES, INDICES.length, GLES30.GL_UNSIGNED_SHORT, indexBuffer);

        GLES30.glDisableVertexAttribArray(positionHandle);
        GLES30.glDisableVertexAttribArray(colorHandle);
    }

    private int loadShader(int type, String shaderCode) {
        int shader = GLES30.glCreateShader(type);
        GLES30.glShaderSource(shader, shaderCode);
        GLES30.glCompileShader(shader);
        return shader;
    }
}