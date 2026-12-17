package com.yoyogames.runner;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import com.companyname.empty.DemoGLSurfaceView;
import com.companyname.empty.DemoRenderer;
import com.companyname.empty.Gamepad;
import com.companyname.empty.RunnerActivity;
import java.io.File;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * JNI bridge expected by GameMaker Studio's libyoyo.so.
 */
public class RunnerJNILib {
    private static final String TAG = "yoyo";

    public static Context ms_context = null;
    public static boolean ms_exitcalled = false;
    public static MediaPlayer ms_mp = null;
    public static Object m_runnerFacebook = null;

    public static final int eOF_AchievementSendOK = 1;
    public static final int eOF_AchievementSendFail = 2;
    public static final int eOF_HighScoreSendOK = 3;
    public static final int eOF_HighScoreSendFail = 4;
    public static final int eOF_UserLoggedIn = 5;
    public static final int eOF_UserLoggedOut = 6;

    public static int mAdNum = 0;
    public static int mAdX = 0;
    public static int mAdY = 0;
    public static boolean mPlaybackStateStored = false;
    public static boolean mStoredPlaybackLoop = false;
    public static long mStoredPlaybackOffset = 0;
    public static int mStoredPlaybackPosition = 0;
    public static int mStoredPlaybackSessionId = 0;
    public static long mStoredPlaybackSize = 0;
    public static float mStoredVolume = 1.0f;

    static {
        try {
            System.loadLibrary("openal");
            System.loadLibrary("yoyo");
            System.loadLibrary("undertale_ai");
        } catch (UnsatisfiedLinkError e) {
            Log.e(TAG, "Failed to load native libraries: " + e.getMessage(), e);
        }
    }

    // Native methods implemented in libyoyo.so
    public static native void Startup(String apkPath, String saveFilesDir, String packageName);
    public static native int Process(int width, int height, float accelX, float accelY, float accelZ, int keypadStatus, int orientation);
    public static native void Pause(int arg);
    public static native void Resume(int arg);
    public static native void TouchEvent(int action, int finger, float x, float y);
    public static native void KeyEvent(int action, int keyCode);
    public static native void SetKeyValue(int key, int intVal, String strVal);
    public static native void RenderSplash(String apkPath, String splashName, int w, int h, int texW, int texH, int useTex, int texId);
    public static native int initGLFuncs(int usingGL2);
    public static native boolean canFlip();
    public static native String GetAppID(int arg);
    public static native String GetSaveFileName(String name);
    public static native int getGuiWidth();
    public static native int getGuiHeight();
    public static native int CreateVersionDSMap(int sdkInt, String release, String model, String device, String manufacturer, String cpuAbi, String cpuAbi2, String bootloader, String board, String osVersion, String region);
    public static native void CreateAsynEventWithDSMap(int dsMap, int eventIndex);
    public static native void DsMapAddDouble(int dsMap, String key, double val);
    public static native void DsMapAddString(int dsMap, String key, String val);
    public static native int jCreateDsMap(String[] keys, String[] strVals, double[] dblVals);
    public static native int dsMapCreate();
    public static native void dsMapAddInt(int map, String key, int val);
    public static native void dsMapAddString(int map, String key, String val);
    public static native int dsListCreate();
    public static native void dsListAddInt(int list, int val);
    public static native void dsListAddString(int list, String val);
    public static native void HttpResult(byte[] data, int status, int id, String url, String headers);
    public static native void HttpResultString(String data, int status, int id);
    public static native void HttpProgress(byte[] data, int status, int id, String url, String headers, int totalBytes);
    public static native void InputResult(String result, int status, int id);
    public static native void CloudResultData(byte[] data, int status, int id);
    public static native void CloudResultString(String data, int status, int id);
    public static native void LoginResult(String user, String token, int status);
    public static native void OnLoginSuccess(String a, String b, String c, String d, String e, String f, String g);
    public static native void GCMPushResult(String data, int type, boolean foreground);
    public static native void BackKeyLongPressEvent();
    public static native void iCadeEventDispatch(int button, boolean down);
    public static native void registerGamepadConnected(int id, int buttons, int axes);
    public static native void setUpBreakpad(String path);
    public static native void callreward(int a, int b, String c);
    public static native void crash();
    public static native void onItemPurchase(String id, int status);
    public static native void SetAchievementsAvailable(boolean available);
    public static native void LoadPicForUserWithUrl(String userId, String url);
    public static native void IAPConsumeEvent(String json);
    public static native void IAPProductDetailsReceived(String json);
    public static native void IAPProductPurchaseEvent(String json);
    public static native void IAPRestoreEvent(int status);
    public static native void IAPStoreLoadEvent(int status);

    // Java callbacks invoked by libyoyo.so
    public static void Init() {
        Log.i(TAG, "RunnerJNILib.Init()");
    }

    public static void Init(Context context) {
        ms_context = context;
        Log.i(TAG, "RunnerJNILib.Init(Context)");
    }

    public static Context GetApplicationContext() {
        return ms_context;
    }

    public static int UsingGL2() {
        return DemoGLSurfaceView.m_usingGL2 ? 1 : 0;
    }

    public static int GetDefaultFrameBuffer() {
        return DemoRenderer.m_defaultFrameBuffer;
    }

    public static int OsGetInfo() {
        String osVer = System.getProperty("os.version", "");
        String region = System.getProperty("user.region", "");
        return CreateVersionDSMap(
                Build.VERSION.SDK_INT,
                Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "",
                Build.MODEL != null ? Build.MODEL : "",
                Build.DEVICE != null ? Build.DEVICE : "",
                Build.MANUFACTURER != null ? Build.MANUFACTURER : "",
                Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "armeabi-v7a",
                Build.SUPPORTED_ABIS.length > 1 ? Build.SUPPORTED_ABIS[1] : "",
                Build.BOOTLOADER != null ? Build.BOOTLOADER : "",
                Build.BOARD != null ? Build.BOARD : "",
                osVer != null ? osVer : "",
                region != null ? region : ""
        );
    }

    public static String GetUDID() {
        try {
            if (ms_context != null) {
                String id = Settings.Secure.getString(ms_context.getContentResolver(), Settings.Secure.ANDROID_ID);
                if (id != null && !id.isEmpty()) return id;
            }
        } catch (Exception ignored) {}
        return UUID.nameUUIDFromBytes("undertale-ai-tablet".getBytes()).toString();
    }

    public static void ExitApplication() {
        ms_exitcalled = true;
        if (RunnerActivity.CurrentActivity != null) {
            RunnerActivity.CurrentActivity.runOnUiThread(() -> {
                if (RunnerActivity.CurrentActivity != null) {
                    RunnerActivity.CurrentActivity.finish();
                }
            });
        }
    }

    public static void ShowMessage(final String msg) {
        if (RunnerActivity.CurrentActivity == null) return;
        RunnerActivity.CurrentActivity.runOnUiThread(() ->
                new AlertDialog.Builder(RunnerActivity.CurrentActivity)
                        .setMessage(msg)
                        .setPositiveButton("OK", null)
                        .show());
    }

    public static void ShowMessageAsync(final String msg, final int id) {
        ShowMessage(msg);
    }

    public static int ShowQuestion(final String msg) {
        return 1;
    }

    public static void ShowQuestionAsync(final String msg, final int id) {}

    public static String InputString(final String msg, final String def) {
        return def != null ? def : "";
    }

    public static void InputStringAsync(final String msg, final String def, final int id) {
        InputResult(def != null ? def : "", 1, id);
    }

    public static void OpenURL(final String url) {
        if (RunnerActivity.CurrentActivity == null || url == null) return;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            RunnerActivity.CurrentActivity.startActivity(i);
        } catch (Exception e) {
            Log.w(TAG, "OpenURL failed: " + e.getMessage());
        }
    }

    public static boolean isNetworkConnected() {
        try {
            if (ms_context == null) return false;
            ConnectivityManager cm = (ConnectivityManager) ms_context.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo ni = cm != null ? cm.getActiveNetworkInfo() : null;
            return ni != null && ni.isConnected();
        } catch (Exception e) {
            return false;
        }
    }

    public static void HttpGet(String url, int id) {
        HttpResultString("", 0, id);
    }

    public static void HttpPost(String url, String postData, int id) {
        HttpResultString("", 0, id);
    }

    public static void HttpRequest(String url, String method, String headers, String body, int id) {
        HttpResultString("", 0, id);
    }

    public static boolean DownloadFileTo(String url, String dest) {
        return false;
    }

    public static void RestrictOrientation(boolean p, boolean lp, boolean l, boolean rl, boolean s) {
        if (RunnerActivity.CurrentActivity != null) {
            RunnerActivity.CurrentActivity.RestrictOrientation(p, lp, l, rl, s);
        }
    }

    public static void powersaveEnable(boolean enable) {
        if (RunnerActivity.CurrentActivity == null) return;
        RunnerActivity.CurrentActivity.runOnUiThread(() -> {
            if (enable) {
                RunnerActivity.CurrentActivity.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                RunnerActivity.CurrentActivity.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        });
    }

    public static void DumpUsedMemory() {
        if (ms_context != null) {
            ActivityManager am = (ActivityManager) ms_context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                Log.i(TAG, "Avail mem: " + (mi.availMem / (1024 * 1024)) + " MB");
            }
        }
    }

    // Audio helpers (Undertale uses OpenAL + .ogg directly; MP3 stubs kept for JNI completeness)
    public static void PlayMP3(String file, int loop) {}
    public static void StopMP3() {
        if (ms_mp != null) {
            try { ms_mp.stop(); ms_mp.release(); } catch (Exception ignored) {}
            ms_mp = null;
        }
    }
    public static void PauseMP3() {}
    public static void ResumeMP3() {}
    public static boolean PlayingMP3() { return false; }
    public static void SetMP3Volume(float vol) { mStoredVolume = vol; }
    public static void StoreMP3State() {}
    public static void RestoreMP3State() {}

    // Gamepad bridge
    public static int GamepadsCount() { return Gamepad.GetCount(); }
    public static boolean GamepadConnected(int idx) { return Gamepad.IsConnected(idx); }
    public static float[] GamepadAxesValues(int idx) { return Gamepad.GetAxesValues(idx); }
    public static float[] GamepadButtonValues(int idx) { return Gamepad.GetButtonValues(idx); }
    public static String GamepadDescription(int idx) { return Gamepad.GetDescription(idx); }
    public static int GamepadGMLMapping(int idx, int axis) { return axis; }

    // Extension dispatch
    public static Object CallExtensionFunction(String className, String funcName, int argCount, Object[] args) {
        return null;
    }

    public static Object CallExtensionFunction(String className, String funcName, int argCount, String[] strArgs, double[] dblArgs, int[] argTypes) {
        try {
            if (RunnerActivity.mExtension != null) {
                for (Object ext : RunnerActivity.mExtension) {
                    if (ext != null && ext.getClass().getSimpleName().equals(className)) {
                        for (Method m : ext.getClass().getMethods()) {
                            if (m.getName().equals(funcName) && m.getParameterTypes().length == argCount) {
                                Object[] callArgs = new Object[argCount];
                                for (int i = 0; i < argCount; i++) {
                                    if (argTypes != null && i < argTypes.length && argTypes[i] == 1) {
                                        callArgs[i] = strArgs != null ? strArgs[i] : "";
                                    } else {
                                        callArgs[i] = dblArgs != null ? dblArgs[i] : 0.0;
                                    }
                                }
                                return m.invoke(ext, callArgs);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "CallExtensionFunction error: " + e.getMessage());
        }
        return null;
    }

    public static String[] ExpandCompressedFile(String dest, String src) { return new String[0]; }

    // Unused social / ads / IAP / achievement stubs required by libyoyo.so lookup
    public static void analyticsEvent(String e) {}
    public static void analyticsEventExt(String e, String[] p) {}
    public static void AchievementEvent(String s) {}
    public static void AchievementGetInfo(String s) {}
    public static void AchievementLoadFriends() {}
    public static void AchievementLoadLeaderboard(String a, int b, int c, int d) {}
    public static void AchievementLoadPic(String s) {}
    public static void AchievementLogin() {}
    public static int AchievementLoginStatus() { return 0; }
    public static void AchievementLogout() {}
    public static void AchievementShow(int a, String b, int c) {}
    public static void IncrementAchievement(String a, float b) {}
    public static void SendAchievement(String a, float b) {}
    public static void SendHighScore(String a, int b) {}
    public static void OpenAchievements() {}
    public static void OpenLeaderboards() {}
    public static void ShowLogin(String a, String b, int c) {}
    public static void EnableAds(int a, int b, int c) {}
    public static void DisableAds(int a) {}
    public static void MoveAds(int a, int b, int c) {}
    public static int AdsDisplayWidth(int a) { return 0; }
    public static int AdsDisplayHeight(int a) { return 0; }
    public static boolean AdsEngagementActive() { return false; }
    public static boolean AdsEngagementAvailable() { return false; }
    public static void AdsEngagementLaunch() {}
    public static void AdsEvent(String s) {}
    public static void AdsEventPreload(String s) {}
    public static boolean AdsInterstitialAvailable() { return false; }
    public static boolean AdsInterstitialDisplay() { return false; }
    public static void AdsRewardCallback(int a) {}
    public static void AdsSetup(String s) {}
    public static void AcquireInAppPurchase(String a, String b, int c) {}
    public static void ConsumeInAppPurchase(String a, String b) {}
    public static void EnableInAppBilling(String[] a) {}
    public static void GetInAppPurchaseDetail(String a) {}
    public static void RestoreInAppPurchases() {}
    public static void LeaveRating(String a, String b, String c, String d) {}
    public static void PushCancelLocalNotification(int a) {}
    public static int PushGetLocalNotification(int a, int b) { return 0; }
    public static void PushLocalNotification(float a, String b, String c, String d) {}
    public static void PlayHavenAddNotificationBadge(int a, int b, int c, int d, String e) {}
    public static void PlayHavenHideNotificationBadge() {}
    public static void PlayHavenPositionNotificationBadge(int a, int b, int c, int d) {}
    public static void PlayHavenUpdateNotificationBadge() {}
    public static void cloudStringSave(String a, String b, int c) {}
    public static void cloudSynchronise(int a) {}
    public static String FacebookAccessToken() { return ""; }
    public static boolean FacebookCheckPermission(String p) { return false; }
    public static void FacebookDialog(String a, String[] b, int c) {}
    public static void FacebookGraphRequest(String a, String b, String[] c, int d) {}
    public static void FacebookInit(String a) {}
    public static void FacebookInviteDialog(String a, String[] b, int c) {}
    public static void FacebookLogin(String[] a) {}
    public static String FacebookLoginStatus() { return ""; }
    public static void FacebookLogout() {}
    public static int FacebookRequestPermissions(String[] a, boolean b) { return 0; }
    public static String FacebookUserId() { return ""; }
    public static boolean checkFBInitialised(String a) { return false; }
    public static void OFNotify(int a, String b, String c, String d, String e) {}
    public static void PocketChangeDisplayReward() {}
    public static void PocketChangeDisplayShop() {}
}
