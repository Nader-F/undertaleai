package com.companyname.empty;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ConfigurationInfo;
import android.opengl.GLSurfaceView;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import com.yoyogames.runner.RunnerJNILib;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLDisplay;

public class DemoGLSurfaceView extends GLSurfaceView {
    private static final String TAG = "yoyo";
    public static boolean m_usingGL2 = false;

    public DemoGLSurfaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public DemoGLSurfaceView(Context context) {
        super(context);
        init(context);
    }

    private void init(Context context) {
        if (checkGL20Support(context)) {
            m_usingGL2 = true;
            setEGLContextClientVersion(2);
            RunnerJNILib.initGLFuncs(1);
        } else {
            m_usingGL2 = false;
            RunnerJNILib.initGLFuncs(0);
        }

        setEGLConfigChooser(new EGLConfigChooser() {
            @Override
            public EGLConfig chooseConfig(EGL10 egl, EGLDisplay display) {
                int renderable = m_usingGL2 ? 4 : 1;
                int[] spec = new int[]{
                        EGL10.EGL_RED_SIZE, 8,
                        EGL10.EGL_GREEN_SIZE, 8,
                        EGL10.EGL_BLUE_SIZE, 8,
                        EGL10.EGL_ALPHA_SIZE, 8,
                        EGL10.EGL_DEPTH_SIZE, 16,
                        EGL10.EGL_RENDERABLE_TYPE, renderable,
                        EGL10.EGL_NONE
                };
                EGLConfig[] configs = new EGLConfig[1];
                int[] numConfig = new int[1];
                if (egl.eglChooseConfig(display, spec, configs, 1, numConfig) && numConfig[0] > 0) {
                    return configs[0];
                }
                int[] fallbackSpec = new int[]{
                        EGL10.EGL_RED_SIZE, 5,
                        EGL10.EGL_GREEN_SIZE, 6,
                        EGL10.EGL_BLUE_SIZE, 5,
                        EGL10.EGL_DEPTH_SIZE, 16,
                        EGL10.EGL_RENDERABLE_TYPE, renderable,
                        EGL10.EGL_NONE
                };
                egl.eglChooseConfig(display, fallbackSpec, configs, 1, numConfig);
                return configs[0];
            }
        });

        setPreserveEGLContextOnPause(true);
    }

    public static boolean checkGL20Support(Context context) {
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            ConfigurationInfo info = am != null ? am.getDeviceConfigurationInfo() : null;
            if (info != null) {
                return info.reqGlEsVersion >= 0x20000;
            }
        } catch (Exception e) {
            Log.w(TAG, "GL2 check failed: " + e.getMessage());
        }
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int idx = event.getActionIndex();
        int pointerId = event.getPointerId(idx);

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                RunnerJNILib.TouchEvent(0, pointerId, event.getX(idx), event.getY(idx));
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL:
                RunnerJNILib.TouchEvent(1, pointerId, event.getX(idx), event.getY(idx));
                break;
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < event.getPointerCount(); i++) {
                    RunnerJNILib.TouchEvent(2, event.getPointerId(i), event.getX(i), event.getY(i));
                }
                break;
        }
        return true;
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        Gamepad.handleGenericMotionEvent(event);
        return super.onGenericMotionEvent(event);
    }
}
