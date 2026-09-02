package org.repeato.player;

import org.repeato.model.MouseButton;
import org.repeato.model.ScreenInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Protokollierende {@link InputSink}-Attrappe für Player-Tests (`docs/plan.md` §18):
 * sendet nichts wirklich, hält nur fest, was gesendet worden wäre.
 */
class RecordingInputSink implements InputSink {

    final List<String> calls = new ArrayList<>();

    private List<ScreenInfo> screens = List.of();
    private String clipboard = "";
    private int throwAtCall = -1;
    private RuntimeException toThrow;

    void screens(List<ScreenInfo> screens) {
        this.screens = screens;
    }

    void clipboard(String text) {
        this.clipboard = text;
    }

    void throwOnCall(int callIndex, RuntimeException exception) {
        this.throwAtCall = callIndex;
        this.toThrow = exception;
    }

    private void record(String call) {
        calls.add(call);
        if (calls.size() == throwAtCall) {
            throw toThrow;
        }
    }

    @Override
    public void moveMouse(int x, int y) {
        record("moveMouse(" + x + "," + y + ")");
    }

    @Override
    public void mouseDown(MouseButton button) {
        record("mouseDown(" + button + ")");
    }

    @Override
    public void mouseUp(MouseButton button) {
        record("mouseUp(" + button + ")");
    }

    @Override
    public void scroll(int amount, boolean horizontal) {
        record("scroll(" + amount + "," + horizontal + ")");
    }

    @Override
    public void keyDown(int keyCode) {
        record("keyDown(" + keyCode + ")");
    }

    @Override
    public void keyUp(int keyCode) {
        record("keyUp(" + keyCode + ")");
    }

    @Override
    public List<ScreenInfo> currentScreens() {
        record("currentScreens()");
        return screens;
    }

    @Override
    public void setClipboardText(String text) {
        record("setClipboardText(" + text + ")");
        clipboard = text;
    }

    @Override
    public String getClipboardText() {
        record("getClipboardText()");
        return clipboard;
    }
}
