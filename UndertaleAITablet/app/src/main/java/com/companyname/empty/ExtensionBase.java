package com.companyname.empty;

import android.content.Intent;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;

public class ExtensionBase implements IExtensionBase {
    @Override public void onStart() {}
    @Override public void onRestart() {}
    @Override public void onStop() {}
    @Override public void onDestroy() {}
    @Override public void onPause() {}
    @Override public void onResume() {}
    @Override public void onActivityResult(int requestCode, int resultCode, Intent data) {}
    @Override public boolean onKeyLongPress(int keyCode, KeyEvent event) { return false; }
    @Override public void onWindowFocusChanged(boolean hasFocus) {}
    @Override public boolean onCreateOptionsMenu(Menu menu) { return false; }
    @Override public boolean onOptionsItemSelected(MenuItem item) { return false; }
    @Override public boolean onKeyDown(int keyCode, KeyEvent event) { return false; }
    @Override public boolean onKeyUp(int keyCode, KeyEvent event) { return false; }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) { return false; }
    @Override public boolean dispatchKeyEvent(KeyEvent event) { return false; }
}
