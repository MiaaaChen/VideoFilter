package com.car.videofilter.egl;

import android.graphics.SurfaceTexture;
import android.opengl.EGL14;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.view.Surface;

import com.car.videofilter.filter.GLFilter;
import com.car.videofilter.filter.GLVideoFilter;

public class GLRenderThread extends HandlerThread {

    private Handler handler;
    private EglCore eglCore;
    private EGLSurface eglSurface = EGL14.EGL_NO_SURFACE;

    private static final int MSG_SURFACE_CREATED = 1;
    private static final int MSG_SURFACE_CHANGED = 2;
    private static final int MSG_SURFACE_DESTROYED = 3;
    private static final int MSG_FRAME_AVAILABLE = 4;
    private static final int MSG_CHANGE_FILTER = 5;

    private GLFilter glFilter;
    private GLVideoFilter glVideoFilter;
    private int textureId;
    private SurfaceTexture videoSurfaceTexture;
    private float[] mSTMatrix = new float[16];

    public SurfaceTexture getVideoSurfaceTexture() {
        return videoSurfaceTexture;
    }

    public GLRenderThread() {
        super("GLRenderThread");
    }

    public synchronized Handler getHandler() {
        if (handler == null) {
            handler = new Handler(getLooper()) {
                @Override
                public void handleMessage(Message msg) {
                    switch (msg.what) {
                        case MSG_SURFACE_CREATED:
                            handleSurfaceCreated((SurfaceTexture) msg.obj);
                            break;
                        case MSG_SURFACE_CHANGED:
                            handleSurfaceChanged(msg.arg1, msg.arg2);
                            break;
                        case MSG_SURFACE_DESTROYED:
                            handleSurfaceDestroyed();
                            break;
                        case MSG_FRAME_AVAILABLE:
                            handleFrameAvailable();
                            break;
                        case MSG_CHANGE_FILTER:
                            int newType = msg.arg1;
                            if (glVideoFilter != null) {
                                glVideoFilter.setFilterType(newType);
                            }
                            break;
                    }
                }
            };
        }
        return handler;
    }

    public void surfaceCreated(SurfaceTexture surface) {
        Handler h = getHandler();
        h.sendMessage(h.obtainMessage(MSG_SURFACE_CREATED, surface));
    }

    public void surfaceChanged(int width, int height) {
        Handler h = getHandler();
        h.sendMessage(h.obtainMessage(MSG_SURFACE_CHANGED, width, height));
    }

    public void surfaceDestroyed() {
        Handler h = getHandler();
        h.sendMessage(h.obtainMessage(MSG_SURFACE_DESTROYED));
        quitSafely();
    }

    public interface RenderListener {
        void onVideoSurfaceCreated(SurfaceTexture videoSurfaceTexture);
    }

    private RenderListener renderListener;

    public void setRenderListener(RenderListener listener) {
        this.renderListener = listener;
    }

    private void handleSurfaceCreated(SurfaceTexture surfaceTexture) {
        eglCore = new EglCore();
        eglSurface = eglCore.createWindowSurface(new Surface(surfaceTexture));
        eglCore.makeCurrent(eglSurface);

        GLES20.glClearColor(0.12f, 0.12f, 0.12f, 1.0f); // #1F1F1F

        glVideoFilter = new GLVideoFilter();
        glVideoFilter.init();

        textureId = glVideoFilter.createTextureObject();
        videoSurfaceTexture = new SurfaceTexture(textureId);

        videoSurfaceTexture.setOnFrameAvailableListener(new SurfaceTexture.OnFrameAvailableListener() {
            @Override
            public void onFrameAvailable(SurfaceTexture surfaceTexture) {
                handler.sendEmptyMessage(MSG_FRAME_AVAILABLE);
            }
        }, handler);

        if (onVideoSurfaceReadyListener != null) {
            onVideoSurfaceReadyListener.onReady(videoSurfaceTexture);
        }

        if (renderListener != null) {
            renderListener.onVideoSurfaceCreated(videoSurfaceTexture);
        }
    }

    private void handleSurfaceChanged(int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        drawFrame();
    }

    private void handleFrameAvailable() {
        eglCore.makeCurrent(eglSurface);
        videoSurfaceTexture.updateTexImage();
        videoSurfaceTexture.getTransformMatrix(mSTMatrix);
        drawFrame();
    }

    private void drawFrame() {
        if (eglCore == null || eglSurface == EGL14.EGL_NO_SURFACE) return;

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);

        if (glVideoFilter != null) {
            glVideoFilter.draw(textureId, mSTMatrix);
        }

        eglCore.swapBuffers(eglSurface);
    }

    private void handleSurfaceDestroyed() {
        if (videoSurfaceTexture != null) {
            videoSurfaceTexture.release();
            videoSurfaceTexture = null;
        }

        if (glVideoFilter != null) {
            glVideoFilter.release();
            glVideoFilter = null;
        }

        if (glFilter != null) {
            glFilter.release();
            glFilter = null;
        }

        if (eglCore != null) {
            eglCore.destroySurface(eglSurface);
            eglCore.release();
        }
        eglSurface = EGL14.EGL_NO_SURFACE;
        eglCore = null;
    }

    public interface OnVideoSurfaceReadyListener {
        void onReady(SurfaceTexture videoSurfaceTexture);
    }

    private OnVideoSurfaceReadyListener onVideoSurfaceReadyListener;
    public void setOnVideoSurfaceReadyListener(OnVideoSurfaceReadyListener listener) {
        this.onVideoSurfaceReadyListener = listener;
    }

    public void changeFilterMode(int filterType) {
        Message msg = handler.obtainMessage(MSG_CHANGE_FILTER, filterType, 0);
        handler.sendMessage(msg);
    }
}
