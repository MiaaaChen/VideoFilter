package com.car.videofilter;

import android.content.res.AssetFileDescriptor;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.util.Log;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.car.videofilter.egl.GLRenderThread;

public class MainActivity extends AppCompatActivity implements TextureView.SurfaceTextureListener {

    private static final String TAG = "MainActivity";
    private static final int FILTER_COUNT = 5;

    private TextureView textureView;
    private GLRenderThread glRenderThread;
    private MediaPlayer mediaPlayer;
    private Surface mediaPlayerSurface;
    private int currentFilterMode = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
        );

        textureView = findViewById(R.id.video_texture_view);
        textureView.setSurfaceTextureListener(this);

        textureView.setOnClickListener(v -> {
            if (glRenderThread == null) return;
            currentFilterMode = (currentFilterMode + 1) % FILTER_COUNT;
            glRenderThread.changeFilterMode(currentFilterMode);
            Log.d(TAG, "currentFilterMode = " + currentFilterMode);
        });
    }

    @Override
    public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
        Log.d(TAG, "onSurfaceTextureAvailable: width = " + width + ", height = " + height);

        glRenderThread = new GLRenderThread();
        glRenderThread.setOnVideoSurfaceReadyListener(new GLRenderThread.OnVideoSurfaceReadyListener() {
            @Override
            public void onReady(SurfaceTexture videoSurfaceTexture) {
                runOnUiThread(() -> startMediaPlayer(videoSurfaceTexture));
            }
        });

        glRenderThread.start();

        glRenderThread.surfaceCreated(surfaceTexture);
        glRenderThread.surfaceChanged(width, height);
    }

    private void startMediaPlayer(SurfaceTexture videoSurfaceTexture) {
        try {
            releaseMediaPlayer();

            mediaPlayer = new MediaPlayer();

            AssetFileDescriptor afd = getResources().openRawResourceFd(R.raw.test_video);
            mediaPlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();

            mediaPlayerSurface = new Surface(videoSurfaceTexture);
            mediaPlayer.setSurface(mediaPlayerSurface);

            mediaPlayer.setLooping(true);

            mediaPlayer.setOnPreparedListener(mp -> {
                Log.d(TAG, "Video player prepared");
                mediaPlayer.start();
            });
            mediaPlayer.prepareAsync();
        } catch (Exception e) {
            Log.d(TAG, "Video player error: ", e);
        }
    }

    @Override
    public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
        if (glRenderThread != null) {
            glRenderThread.surfaceChanged(width, height);
        }
    }

    @Override
    public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
        releaseMediaPlayer();

        if (glRenderThread != null) {
            glRenderThread.surfaceDestroyed();
            glRenderThread = null;
        }
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releaseMediaPlayer();
    }

    private void releaseMediaPlayer() {
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.reset();
            mediaPlayer.release();
            mediaPlayer = null;
            Log.d(TAG, "MediaPlayer released");
        }
        if (mediaPlayerSurface != null) {
            mediaPlayerSurface.release();
            mediaPlayerSurface = null;
            Log.d(TAG, "MediaPlayerSurface released");
        }
    }
}