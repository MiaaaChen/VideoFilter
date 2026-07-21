package com.car.videofilter.filter;

import android.opengl.GLES11Ext;
import android.opengl.GLES20;

public class GLVideoFilter extends GLFilter {
    private static final String VERTEX_SHADER =
            "uniform mat4 uTexMatrix;\n" +
            "attribute vec4 aPosition;\n" +
            "attribute vec2 aTextureCoord;\n" +
            "varying vec2 vTextureCoord;\n" +
            "void main() {\n" +
            "   gl_Position = aPosition;\n" +
            "   vTextureCoord = (uTexMatrix * vec4(aTextureCoord, 0.0, 1.0)).xy;\n" +
            "}\n";

    private static final String FRAGMENT_SHADER =
            "#extension GL_OES_EGL_image_external : require\n" +
            "precision mediump float;\n" +
            "varying vec2 vTextureCoord;\n" +
            "uniform samplerExternalOES sTexture;\n" +
            "uniform int uFilterType;\n" +
            "\n" +
            "void main() {\n" +
            "   vec4 color = texture2D(sTexture, vTextureCoord);\n" +
            "   \n" +
            "   if (uFilterType == 1) {\n" + // mode 1: grayscale
            "       float gray = dot(color.rgb, vec3(0.299, 0.587, 0.114));\n" +
            "       gl_FragColor = vec4(vec3(gray), color.a);\n" +
            "   }\n" +
            "   else if (uFilterType == 2) {\n" + // mode 2: sepia
            "       float r = dot(color.rgb, vec3(0.393, 0.769, 0.189));\n" +
            "       float g = dot(color.rgb, vec3(0.349, 0.686, 0.168));\n" +
            "       float b = dot(color.rgb, vec3(0.272, 0.534, 0.131));\n" +
            "       gl_FragColor = vec4(r, g, b, color.a);\n" +
            "   }\n" +
            "   else if (uFilterType == 3) {\n" + // mode 3: mosaic
            "       float mosaicSize = 0.01;\n" +
            "       float posX = floor(vTextureCoord.x / mosaicSize) * mosaicSize;\n" +
            "       float posY = floor(vTextureCoord.y / mosaicSize) * mosaicSize;\n" +
            "       gl_FragColor = texture2D(sTexture, vec2(posX, posY));\n" +
            "   }\n" +
            "   else if (uFilterType == 4) {\n" + // mode 4: invert
            "       gl_FragColor = vec4(1.0 - color.rgb, color.a);" +
            "   }\n" +
            "   else {\n" + // mode 0: original
            "       gl_FragColor = color;\n" +
            "   }\n" +
            "}\n";

    private int uTexMatrixLocation;
    private int uTextureLocation;
    private int uFilterTypeLocation;
    private int currentFilterType = 0;

    public void init() {
        programId = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        if (programId == 0) {
            throw new RuntimeException("Failed to create program");
        }

        aPositionLocation = GLES20.glGetAttribLocation(programId, "aPosition");
        aTextureCoordLocation = GLES20.glGetAttribLocation(programId, "aTextureCoord");
        uFilterTypeLocation = GLES20.glGetUniformLocation(programId, "uFilterType");

        uTexMatrixLocation = GLES20.glGetUniformLocation(programId, "uTexMatrix");
        uTextureLocation = GLES20.glGetUniformLocation(programId, "uTexture");
    }

    public int createTextureObject() {
        int[] textures = new int[1];
        GLES20.glGenTextures(1, textures, 0);
        int textureId = textures[0];

        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId);
        GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);

        return textureId;
    }

    public void draw(int textureId, float[] texMatrix) {
        GLES20.glUseProgram(programId);

        GLES20.glEnableVertexAttribArray(aPositionLocation);
        GLES20.glVertexAttribPointer(aPositionLocation, 2, GLES20.GL_FLOAT, false, 8, vertexBuffer);

        GLES20.glEnableVertexAttribArray(aTextureCoordLocation);
        GLES20.glVertexAttribPointer(aTextureCoordLocation, 2, GLES20.GL_FLOAT, false, 8, textureCoordBuffer);

        GLES20.glUniformMatrix4fv(uTexMatrixLocation, 1, false, texMatrix, 0);

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId);
        GLES20.glUniform1i(uTextureLocation, 0);
        GLES20.glUniform1i(uFilterTypeLocation, currentFilterType);

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);

        GLES20.glDisableVertexAttribArray(aPositionLocation);
        GLES20.glDisableVertexAttribArray(aTextureCoordLocation);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0);
        GLES20.glUseProgram(0);
    }

    public void setFilterType(int filterType) {
        this.currentFilterType = filterType;
    }
}
