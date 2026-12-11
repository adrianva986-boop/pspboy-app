package com.pspboy;

import android.app.Activity;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.Toast;
import java.io.File;

public class EmuActivity extends Activity {
    EmuView view;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Systems.ensureDirs();
        view = new EmuView(this);
        view.setHost(new EmuView.Host() {
            public void onPsMenu() { Emu.pause(true); finish(); }
        });
        setContentView(view);
        String sysId = getIntent().getStringExtra("sys");
        String romPath = getIntent().getStringExtra("rom");
        Systems.Entry sys = Systems.byId(sysId);
        if (sys == null || romPath == null || romPath.length() == 0) {
            Toast.makeText(this, "Invalid emulator launch", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        File rom = new File(romPath);
        Emu.start(this, sys, rom, new Emu.Listener() {
            public void onStarted(int w, int h, float a) { view.setAspect(a); }
            public void onFrame(Bitmap bm) { view.setFrame(bm); }
            public void onStopped(final String err) {
                runOnUiThread(new Runnable() { public void run() {
                    if (err != null) Toast.makeText(EmuActivity.this, err, Toast.LENGTH_LONG).show();
                    finish();
                }});
            }
        });
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        return view.handleKey(e) || super.dispatchKeyEvent(e);
    }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        return view.handleMotion(e) || super.dispatchGenericMotionEvent(e);
    }
    @Override protected void onPause() { super.onPause(); Emu.pause(true); }
    @Override protected void onResume() { super.onResume(); Emu.pause(false); }
    @Override protected void onDestroy() { Emu.stop(); super.onDestroy(); }
}
