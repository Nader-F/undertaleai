package com.companyname.empty;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;
import com.undertale.ai.AiHudOverlay;
import com.undertale.ai.AiNativeBridge;
import com.undertale.ai.TabletGamepadOverlay;
import com.yoyogames.runner.RunnerJNILib;

public class RunnerActivity extends AppCompatActivity implements SensorEventListener {
    public static RunnerActivity CurrentActivity = null;
    public static float AccelX = 0f;
    public static float AccelY = 0f;
    public static float AccelZ = 0f;
    public static int Orientation = 0;
    public static int DefaultOrientation = 0;
    public static int ConfigOrientation = 0;
    public static int AllowedOrientationMask = 0xF;
    public static int DisplayWidth = 0;
    public static int DisplayHeight = 0;
    public static boolean FocusOverride = false;
    public static boolean HasFocus = true;
    public static boolean HasRestarted = false;
    public static boolean XPeriaPlay = false;
    public static boolean YoYoRunner = false;
    public static boolean UseAPKExpansionFile = false;
    public static boolean APKExpansionFileReady = true;
    public static String SaveFilesDir = "";
    public static String InputStringResult = "";
    public static int ShowQuestionYesNo = 0;
    public static Handler ViewHandler = new Handler(Looper.getMainLooper());
    public static Object[] mExtension = new Object[0];
    public static IniBundle mYYPrefs = null;

    private DemoGLSurfaceView glSurfaceView;
    private DemoRenderer renderer;
    private TabletGamepadOverlay gamepadOverlay;
    private AiHudOverlay aiHudOverlay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CurrentActivity = this;
        RunnerJNILib.Init(getApplicationContext());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        SaveFilesDir = getFilesDir().getAbsolutePath() + "/";
        Orientation = getDeviceDefaultOrientation();
        Gamepad.EnumerateDevices();

        setupView();
        setupUiVisibility();
    }

    public void setupView() {
        setContentView(R.layout.activity_runner);
        FrameLayout root = findViewById(R.id.root_container);

        glSurfaceView = findViewById(R.id.gl_surface_view);
        renderer = new DemoRenderer(this);
        glSurfaceView.setRenderer(renderer);

        gamepadOverlay = new TabletGamepadOverlay(this);
        root.addView(gamepadOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        aiHudOverlay = new AiHudOverlay(this, gamepadOverlay);
        aiHudOverlay.attach(root);
    }

    public static boolean isTablet(Context ctx) {
        int layout = ctx.getResources().getConfiguration().screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK;
        return layout >= Configuration.SCREENLAYOUT_SIZE_LARGE;
    }

    public int getDeviceDefaultOrientation() {
        int rot = getWindowManager().getDefaultDisplay().getRotation();
        Configuration cfg = getResources().getConfiguration();
        if (((rot == android.view.Surface.ROTATION_0 || rot == android.view.Surface.ROTATION_180) &&
                cfg.orientation == Configuration.ORIENTATION_LANDSCAPE) ||
            ((rot == android.view.Surface.ROTATION_90 || rot == android.view.Surface.ROTATION_270) &&
                cfg.orientation == Configuration.ORIENTATION_PORTRAIT)) {
            return Configuration.ORIENTATION_LANDSCAPE;
        }
        return Configuration.ORIENTATION_PORTRAIT;
    }

    public void RestrictOrientation(boolean p, boolean lp, boolean l, boolean rl, boolean s) {
        runOnUiThread(() -> setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE));
    }

    public void setupUiVisibility() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        CurrentActivity = this;
        setupUiVisibility();
        if (glSurfaceView != null) {
            glSurfaceView.onResume();
        }
        RunnerJNILib.Resume(0);
    }

    @Override
    protected void onPause() {
        AiNativeBridge.INSTANCE.nativeSaveProgress();
        RunnerJNILib.Pause(0);
        if (glSurfaceView != null) {
            glSurfaceView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (aiHudOverlay != null) {
            aiHudOverlay.detach();
        }
        AiNativeBridge.INSTANCE.nativeSaveProgress();
        if (CurrentActivity == this) {
            CurrentActivity = null;
        }
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        HasFocus = hasFocus;
        if (hasFocus) {
            setupUiVisibility();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (aiHudOverlay != null) {
            aiHudOverlay.handleActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        Gamepad.handleKeyEvent(keyCode, true);
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            RunnerJNILib.KeyEvent(0, keyCode);
            return true;
        }
        RunnerJNILib.KeyEvent(0, keyCode);
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        Gamepad.handleKeyEvent(keyCode, false);
        RunnerJNILib.KeyEvent(1, keyCode);
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        Gamepad.handleGenericMotionEvent(ev);
        return super.dispatchGenericMotionEvent(ev);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return false;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        return false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {}

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
