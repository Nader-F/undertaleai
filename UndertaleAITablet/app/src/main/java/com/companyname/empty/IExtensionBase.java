package com.companyname.empty;

import android.content.Intent;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;

public interface IExtensionBase {
    void onStart();
    void onRestart();
    void onStop();
    void onDestroy();
    void onPause();
    void onResume();
    void onActivityResult(int requestCode, int resultCode, Intent data);
    boolean onKeyLongPress(int keyCode, KeyEvent event);
    void onWindowFocusChanged(boolean hasFocus);
    boolean onCreateOptionsMenu(Menu menu);
    boolean onOptionsItemSelected(MenuItem item);
    boolean onKeyDown(int keyCode, KeyEvent event);
    boolean onKeyUp(int keyCode, KeyEvent event);
    boolean dispatchGenericMotionEvent(MotionEvent event);
    boolean dispatchKeyEvent(KeyEvent event);
}
