# GLVideoFilter 

This project is a real-time video filtering pipeline built on Android GLES 2.0. By leveraging a dedicated, standalone EGL environment, it applies pixel-level visual effects directly to OES video textures within the GPU Fragment Shader, achieving zero-latency and stutter-free rendering.

## Technical Highlights

* **Zero-Copy Pipeline:** Directly samples `samplerExternalOES` texture streams decoded from `MediaPlayer`. All image operations are executed entirely within GPU memory, completely eliminating CPU matrix copy overhead.

* **Asynchronous Render Thread:** Fully decouples video rendering from the Android Main UI threads by autonomously managing the lifecycles of the `EGLDisplay`, `EGLContext`, `EGLSurface`.

## Supported Filter Modes

The application boots directly into a fullscreen playback loop. Simply tap the screen to instantly cycle through the 5 distinct filter modes sequentially.

1. **Original:** The raw, unmodified video stream.
    <br/><img src=".github/assets/filter_original.png" width="320" alt="Original" />

2. **Grayscale:** Converts the video to a classic black-and-white view.
    <br/><img src=".github/assets/filter_grayscale.png" width="320" alt="Grayscale" />

3. **Sepia:** Applies a warm, vintage photographic tone.
    <br/><img src=".github/assets/filter_sepia.png" width="320" alt="Sepia" />

4. **Mosaic:** Creates a pixelated privacy mask effect over the image.wq
    <br/><img src=".github/assets/filter_mosaic.png" width="320" alt="Mosaic" />
    
5. **Invert:** Inverts all video colors to produce a negative-film look.
    <br/><img src=".github/assets/filter_invert.png" width="320" alt="Invert" />

The test video is from [Pexels](https://www.pexels.com/zh-tw/video/37903233/).