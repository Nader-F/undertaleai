package com.companyname.empty;

import android.content.Context;
import android.content.res.Configuration;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.util.DisplayMetrics;
import android.util.Log;
import com.undertale.ai.AiNativeBridge;
import com.yoyogames.runner.RunnerJNILib;
import java.io.IOException;
import java.io.InputStream;
import java.nio.IntBuffer;
import java.util.Locale;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class DemoRenderer implements GLSurfaceView.Renderer {
    private static final String TAG = "yoyo";

    public enum eState {
        Startup,
        WaitOnTimer,
        InitRunner,
        Process
    }

    public static eState m_state = eState.Startup;
    public static int m_defaultFrameBuffer = 0;
    public static String m_apkFilePath = "";
    public static String m_saveFilesDir = "";

    private final Context m_context;
    private int m_width = 1280;
    private int m_height = 720;
    private boolean m_aiInitialized = false;

    public DemoRenderer(Context context) {
        this.m_context = context;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        IntBuffer buf = IntBuffer.allocate(1);
        gl.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, buf);
        m_defaultFrameBuffer = buf.get(0);

        try {
            String pkg = m_context.getPackageName();
            m_apkFilePath = m_context.getPackageManager().getApplicationInfo(pkg, 0).sourceDir;
        } catch (Exception e) {
            m_apkFilePath = m_context.getPackageCodePath();
        }
        m_saveFilesDir = m_context.getFilesDir().getAbsolutePath() + "/";

        RunnerJNILib.SetKeyValue(0, RunnerActivity.isTablet(m_context) ? 1 : 0, "");
        RunnerJNILib.SetKeyValue(1, 0, m_context.getCacheDir().getAbsolutePath());
        RunnerJNILib.SetKeyValue(2, 0, Locale.getDefault().getLanguage());
        DisplayMetrics dm = m_context.getResources().getDisplayMetrics();
        RunnerJNILib.SetKeyValue(3, (int) dm.xdpi, "");
        RunnerJNILib.SetKeyValue(4, (int) dm.ydpi, "");
        RunnerJNILib.SetKeyValue(5, 60, "");
        String country = Locale.getDefault().getCountry();
        RunnerJNILib.SetKeyValue(8, 0, (country != null && country.length() == 2) ? country.toLowerCase(Locale.US) : "zz");

        Log.i(TAG, "onSurfaceCreated: apk=" + m_apkFilePath + " saveDir=" + m_saveFilesDir + " fbo=" + m_defaultFrameBuffer);

        if (m_state == eState.Startup || m_state == eState.WaitOnTimer) {
            m_state = eState.InitRunner;
        }
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        m_width = Math.max(1, width);
        m_height = Math.max(1, height);
        gl.glViewport(0, 0, m_width, m_height);
        Log.i(TAG, "onSurfaceChanged :: width=" + m_width + " height=" + m_height);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        if (m_state == eState.WaitOnTimer || m_state == eState.Startup) {
            return;
        }

        if (m_state == eState.InitRunner) {
            String pkg = m_context.getPackageName();
            RunnerJNILib.Startup(m_apkFilePath, m_saveFilesDir, pkg);
            if (!m_aiInitialized) {
                AiNativeBridge.INSTANCE.initEngine(m_context);
                m_aiInitialized = true;
            }
            m_state = eState.Process;
        }

        if (m_state == eState.Process) {
            if (RunnerJNILib.ms_exitcalled) {
                return;
            }
            Configuration cfg = m_context.getResources().getConfiguration();
            int keypad = (cfg.navigation == Configuration.NAVIGATION_DPAD &&
                    cfg.navigationHidden == Configuration.NAVIGATIONHIDDEN_NO) ? 1 : 0;

            int ret = RunnerJNILib.Process(
                    m_width,
                    m_height,
                    RunnerActivity.AccelX,
                    RunnerActivity.AccelY,
                    RunnerActivity.AccelZ,
                    keypad,
                    RunnerActivity.Orientation
            );

            if (ret == 0) {
                RunnerJNILib.ExitApplication();
                return;
            } else if (ret == 2) {
                Log.i(TAG, "RunnerJNILib.Process requested restart");
            }

            if (m_aiInitialized) {
                AiNativeBridge.INSTANCE.onGameFrame();
            }

            if (RunnerJNILib.canFlip()) {
                // GLSurfaceView swaps buffers automatically after onDrawFrame returns
            }
        }
    }

    public InputStream getResourceAsReader(String name) {
        try {
            return m_context.getAssets().open(name);
        } catch (IOException e) {
            return null;
        }
    }

    public static int getNextPow2(int v) {
        int p = 1;
        while (p < v) p <<= 1;
        return p;
    }
}
