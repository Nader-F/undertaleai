package com.companyname.empty;

import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight Android InputDevice gamepad bridge compatible with RunnerJNILib gamepad queries.
 */
public class Gamepad {
    private static final int MAX_PADS = 4;
    private static final List<Integer> deviceIds = new ArrayList<>();
    private static final float[][] axes = new float[MAX_PADS][8];
    private static final float[][] buttons = new float[MAX_PADS][20];

    public static void EnumerateDevices() {
        deviceIds.clear();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice dev = InputDevice.getDevice(id);
            if (dev == null) continue;
            int src = dev.getSources();
            if ((src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) {
                if (deviceIds.size() < MAX_PADS) {
                    deviceIds.add(id);
                }
            }
        }
    }

    public static int GetCount() {
        return deviceIds.size();
    }

    public static boolean IsConnected(int index) {
        return index >= 0 && index < deviceIds.size();
    }

    public static String GetDescription(int index) {
        if (!IsConnected(index)) return "None";
        InputDevice dev = InputDevice.getDevice(deviceIds.get(index));
        return dev != null ? dev.getName() : "Gamepad";
    }

    public static float[] GetAxesValues(int index) {
        if (index < 0 || index >= MAX_PADS) return new float[8];
        return axes[index];
    }

    public static float[] GetButtonValues(int index) {
        if (index < 0 || index >= MAX_PADS) return new float[20];
        return buttons[index];
    }

    public static void handleGenericMotionEvent(MotionEvent event) {
        int idx = deviceIds.indexOf(event.getDeviceId());
        if (idx < 0) {
            EnumerateDevices();
            idx = deviceIds.indexOf(event.getDeviceId());
            if (idx < 0) return;
        }
        axes[idx][0] = event.getAxisValue(MotionEvent.AXIS_X);
        axes[idx][1] = event.getAxisValue(MotionEvent.AXIS_Y);
        axes[idx][2] = event.getAxisValue(MotionEvent.AXIS_Z);
        axes[idx][3] = event.getAxisValue(MotionEvent.AXIS_RZ);
        axes[idx][4] = event.getAxisValue(MotionEvent.AXIS_HAT_X);
        axes[idx][5] = event.getAxisValue(MotionEvent.AXIS_HAT_Y);
    }

    public static boolean handleKeyEvent(int keyCode, boolean down) {
        float val = down ? 1.0f : 0.0f;
        int btnIdx = -1;
        switch (keyCode) {
            case KeyEvent.KEYCODE_BUTTON_A: btnIdx = 0; break;
            case KeyEvent.KEYCODE_BUTTON_B: btnIdx = 1; break;
            case KeyEvent.KEYCODE_BUTTON_X: btnIdx = 2; break;
            case KeyEvent.KEYCODE_BUTTON_Y: btnIdx = 3; break;
            case KeyEvent.KEYCODE_BUTTON_L1: btnIdx = 4; break;
            case KeyEvent.KEYCODE_BUTTON_R1: btnIdx = 5; break;
            case KeyEvent.KEYCODE_BUTTON_START: btnIdx = 6; break;
            case KeyEvent.KEYCODE_BUTTON_SELECT: btnIdx = 7; break;
            case KeyEvent.KEYCODE_DPAD_UP: btnIdx = 12; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: btnIdx = 13; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: btnIdx = 14; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: btnIdx = 15; break;
        }
        if (btnIdx >= 0 && !deviceIds.isEmpty()) {
            buttons[0][btnIdx] = val;
            return true;
        }
        return false;
    }
}
