package io.sts1ios.gdx;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import java.util.Arrays;

public class GdxSdlInput implements Input {
    private static final int MAX_POINTERS = 10;
    private static final int MAX_KEYS = 260;

    private final int[] touchX = new int[MAX_POINTERS];
    private final int[] touchY = new int[MAX_POINTERS];
    private final int[] deltaX = new int[MAX_POINTERS];
    private final int[] deltaY = new int[MAX_POINTERS];
    private final boolean[] touched = new boolean[MAX_POINTERS];
    private final int[] pointerButton = new int[MAX_POINTERS];
    private final boolean[] buttonsPressed = new boolean[5];

    private final boolean[] keyPressed = new boolean[MAX_KEYS];
    private final boolean[] keyJustPressed = new boolean[MAX_KEYS];
    private final boolean[] catchKey = new boolean[MAX_KEYS];

    private boolean justTouched;
    private int pressedKeysCount;
    private InputProcessor processor;
    private long currentEventTimeNs;

    // Two-finger right-click gesture tracking
    private int activeFingerCount;
    private boolean twoFingerCandidate;
    private long twoFingerStartMs;
    private int finger0DownX, finger0DownY;
    private int finger1DownX, finger1DownY;

    // One-frame latch for LWJGL Mouse.isButtonDown() / InputHelper
    private volatile boolean syntheticRightHold;
    private volatile long syntheticRightExpireMs;

    private final int[] tmpInts = new int[5];
    private final float[] tmpFloats = new float[3];

    private final GdxSdlGraphics graphics;

    public GdxSdlInput(GdxSdlGraphics graphics) {
        this.graphics = graphics;
        int cx = graphics.getWidth() / 2;
        int cy = graphics.getHeight() / 2;
        Arrays.fill(touchX, cx);
        Arrays.fill(touchY, cy);
    }

    public void processEvents(GdxSdlApplication app) {
        justTouched = false;
        Arrays.fill(keyJustPressed, false);
        Arrays.fill(deltaX, 0);
        Arrays.fill(deltaY, 0);

        if (syntheticRightHold && System.currentTimeMillis() > syntheticRightExpireMs) {
            syntheticRightHold = false;
            buttonsPressed[Buttons.RIGHT] = false;
        }

        if (!GdxSdlNatives.areNativesAvailable()) return;

        int w = Math.max(graphics.getWidth(), 1);
        int h = Math.max(graphics.getHeight(), 1);
        boolean twoFingerEnabled = GdxSdlNatives.getTouchConfig().twoFingerInspect;

        while (GdxSdlNatives.nativePollEvent(tmpInts, tmpFloats)) {
            int type = tmpInts[0];
            int ptr = tmpInts[1];
            int btn = tmpInts[2];
            int keyCode = tmpInts[3];
            int unicode = tmpInts[4];
            float fx = tmpFloats[0];
            float fy = tmpFloats[1];
            float scrollY = tmpFloats[2];
            currentEventTimeNs = System.nanoTime();

            if (type == 0) { // DOWN
                if (ptr < 0 || ptr >= MAX_POINTERS) continue;
                int px = clamp((int) Math.round(fx * w), 0, w - 1);
                int py = clamp((int) Math.round(fy * h), 0, h - 1);
                deltaX[ptr] = 0;
                deltaY[ptr] = 0;
                touchX[ptr] = px;
                touchY[ptr] = py;
                boolean wasDown = touched[ptr];
                touched[ptr] = true;
                pointerButton[ptr] = btn;
                if (!wasDown) activeFingerCount++;

                if (twoFingerEnabled && activeFingerCount == 1 && ptr == 0) {
                    finger0DownX = px;
                    finger0DownY = py;
                    twoFingerCandidate = false;
                } else if (twoFingerEnabled && activeFingerCount == 2) {
                    finger1DownX = px;
                    finger1DownY = py;
                    twoFingerCandidate = true;
                    twoFingerStartMs = System.currentTimeMillis();
                    // Release accidental left-hold when user initiates two-finger inspect
                    if (buttonsPressed[Buttons.LEFT]) {
                        buttonsPressed[Buttons.LEFT] = false;
                        if (processor != null) processor.touchUp(touchX[0], touchY[0], 0, Buttons.LEFT);
                    }
                    continue;
                }

                justTouched = true;
                if (btn >= 0 && btn < buttonsPressed.length) {
                    buttonsPressed[btn] = true;
                }
                if (processor != null) {
                    processor.touchDown(px, py, ptr, btn);
                }
            } else if (type == 1) { // UP
                if (ptr < 0 || ptr >= MAX_POINTERS) continue;
                int px = clamp((int) Math.round(fx * w), 0, w - 1);
                int py = clamp((int) Math.round(fy * h), 0, h - 1);
                touchX[ptr] = px;
                touchY[ptr] = py;
                if (touched[ptr]) activeFingerCount = Math.max(0, activeFingerCount - 1);
                touched[ptr] = false;
                int releaseBtn = btn != 0 ? btn : pointerButton[ptr];
                pointerButton[ptr] = 0;

                if (twoFingerCandidate && activeFingerCount <= 1) {
                    long elapsed = System.currentTimeMillis() - twoFingerStartMs;
                    if (elapsed < 380L) {
                        int mx = (finger0DownX + finger1DownX) / 2;
                        int my = (finger0DownY + finger1DownY) / 2;
                        touchX[0] = mx;
                        touchY[0] = my;
                        emitSyntheticRightClick(mx, my);
                    }
                    if (activeFingerCount == 0) twoFingerCandidate = false;
                    buttonsPressed[Buttons.LEFT] = false;
                    continue;
                }
                if (activeFingerCount == 0) twoFingerCandidate = false;

                if (releaseBtn >= 0 && releaseBtn < buttonsPressed.length) {
                    buttonsPressed[releaseBtn] = false;
                }
                if (processor != null) {
                    processor.touchUp(px, py, ptr, releaseBtn);
                }
            } else if (type == 2) { // MOVE / DRAG
                if (ptr < 0 || ptr >= MAX_POINTERS) continue;
                int px = clamp((int) Math.round(fx * w), 0, w - 1);
                int py = clamp((int) Math.round(fy * h), 0, h - 1);
                deltaX[ptr] += (px - touchX[ptr]);
                deltaY[ptr] += (py - touchY[ptr]);
                touchX[ptr] = px;
                touchY[ptr] = py;
                if (twoFingerCandidate) {
                    if (ptr == 0 && Math.hypot(px - finger0DownX, py - finger0DownY) > w * 0.045f) {
                        twoFingerCandidate = false;
                    } else if (ptr == 1 && Math.hypot(px - finger1DownX, py - finger1DownY) > w * 0.045f) {
                        twoFingerCandidate = false;
                    }
                    continue;
                }
                if (processor != null) {
                    if (touched[ptr]) processor.touchDragged(px, py, ptr);
                    else if (ptr == 0) processor.mouseMoved(px, py);
                }
            } else if (type == 3) { // KEY_DOWN
                if (keyCode > 0 && keyCode < MAX_KEYS) {
                    if (!keyPressed[keyCode]) {
                        keyPressed[keyCode] = true;
                        keyJustPressed[keyCode] = true;
                        pressedKeysCount++;
                    }
                    if (processor != null) processor.keyDown(keyCode);
                }
            } else if (type == 4) { // KEY_UP
                if (keyCode > 0 && keyCode < MAX_KEYS) {
                    if (keyPressed[keyCode]) {
                        keyPressed[keyCode] = false;
                        pressedKeysCount = Math.max(0, pressedKeysCount - 1);
                    }
                    if (processor != null) processor.keyUp(keyCode);
                }
            } else if (type == 5) { // KEY_TYPED
                if (processor != null && unicode > 0) {
                    processor.keyTyped((char) unicode);
                }
            } else if (type == 6) { // SCROLL
                if (processor != null && scrollY != 0f) {
                    processor.scrolled(scrollY > 0 ? 1 : -1);
                }
            } else if (type == 7) { // LIFECYCLE
                if (ptr == 0) app.onPauseFromHost();
                else if (ptr == 1) app.onResumeFromHost();
                else if (ptr == 2) app.onResizeFromHost((int) fx, (int) fy);
            }
        }
    }

    private void emitSyntheticRightClick(int mx, int my) {
        buttonsPressed[Buttons.RIGHT] = true;
        syntheticRightHold = true;
        syntheticRightExpireMs = System.currentTimeMillis() + 90L;
        if (processor != null) {
            processor.touchDown(mx, my, 0, Buttons.RIGHT);
            processor.touchUp(mx, my, 0, Buttons.RIGHT);
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    @Override public float getAccelerometerX() { return 0; }
    @Override public float getAccelerometerY() { return 0; }
    @Override public float getAccelerometerZ() { return 0; }
    @Override public float getGyroscopeX() { return 0; }
    @Override public float getGyroscopeY() { return 0; }
    @Override public float getGyroscopeZ() { return 0; }
    @Override public int getX() { return touchX[0]; }
    @Override public int getX(int pointer) { return (pointer >= 0 && pointer < MAX_POINTERS) ? touchX[pointer] : touchX[0]; }
    @Override public int getDeltaX() { return deltaX[0]; }
    @Override public int getDeltaX(int pointer) { return (pointer >= 0 && pointer < MAX_POINTERS) ? deltaX[pointer] : deltaX[0]; }
    @Override public int getY() { return touchY[0]; }
    @Override public int getY(int pointer) { return (pointer >= 0 && pointer < MAX_POINTERS) ? touchY[pointer] : touchY[0]; }
    @Override public int getDeltaY() { return deltaY[0]; }
    @Override public int getDeltaY(int pointer) { return (pointer >= 0 && pointer < MAX_POINTERS) ? deltaY[pointer] : deltaY[0]; }
    @Override public boolean isTouched() {
        for (boolean t : touched) if (t) return true;
        return false;
    }
    @Override public boolean justTouched() { return justTouched; }
    @Override public boolean isTouched(int pointer) { return pointer >= 0 && pointer < MAX_POINTERS && touched[pointer]; }
    @Override public boolean isButtonPressed(int button) {
        return button >= 0 && button < buttonsPressed.length && buttonsPressed[button];
    }
    @Override public boolean isKeyPressed(int key) {
        if (key == Keys.ANY_KEY) return pressedKeysCount > 0;
        return key > 0 && key < MAX_KEYS && keyPressed[key];
    }
    @Override public boolean isKeyJustPressed(int key) {
        if (key == Keys.ANY_KEY) {
            for (boolean b : keyJustPressed) if (b) return true;
            return false;
        }
        return key > 0 && key < MAX_KEYS && keyJustPressed[key];
    }
    @Override public void getTextInput(TextInputListener listener, String title, String text, String hint) {
        GdxSdlNatives.nativeShowKeyboard(text);
    }
    @Override public void setOnscreenKeyboardVisible(boolean visible) {
        if (visible) GdxSdlNatives.nativeShowKeyboard("");
        else GdxSdlNatives.nativeHideKeyboard();
    }
    @Override public void vibrate(int milliseconds) {}
    @Override public void vibrate(long[] pattern, int repeat) {}
    @Override public void cancelVibrate() {}
    @Override public float getAzimuth() { return 0; }
    @Override public float getPitch() { return 0; }
    @Override public float getRoll() { return 0; }
    @Override public void getRotationMatrix(float[] matrix) {}
    @Override public long getCurrentEventTime() { return currentEventTimeNs; }
    @Override public void setCatchBackKey(boolean catchBack) { catchKey[Keys.BACK] = catchBack; }
    @Override public boolean isCatchBackKey() { return catchKey[Keys.BACK]; }
    @Override public void setCatchMenuKey(boolean catchMenu) { catchKey[Keys.MENU] = catchMenu; }
    @Override public boolean isCatchMenuKey() { return catchKey[Keys.MENU]; }
    public void setCatchKey(int keycode, boolean catchKey) { if (keycode > 0 && keycode < MAX_KEYS) this.catchKey[keycode] = catchKey; }
    public boolean isCatchKey(int keycode) { return keycode > 0 && keycode < MAX_KEYS && catchKey[keycode]; }
    @Override public void setInputProcessor(InputProcessor processor) { this.processor = processor; }
    @Override public InputProcessor getInputProcessor() { return processor; }
    @Override public boolean isPeripheralAvailable(Peripheral peripheral) {
        return peripheral == Peripheral.MultitouchScreen || peripheral == Peripheral.HardwareKeyboard || peripheral == Peripheral.OnscreenKeyboard;
    }
    @Override public int getRotation() { return 0; }
    @Override public Orientation getNativeOrientation() { return Orientation.Landscape; }
    @Override public void setCursorCatched(boolean catched) {}
    @Override public boolean isCursorCatched() { return false; }
    @Override public void setCursorPosition(int x, int y) { touchX[0] = x; touchY[0] = y; }
}
