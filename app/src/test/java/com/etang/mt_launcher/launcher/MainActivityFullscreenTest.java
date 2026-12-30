package com.etang.mt_launcher.launcher;

import android.os.Build;
import android.view.View;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MainActivityFullscreenTest {

    @Test
    public void fullscreenFlagsHideBarsAndUseImmersiveOnKitkat() {
        int flags = MainActivity.getFullscreenSystemUiFlags(true, Build.VERSION_CODES.KITKAT);

        assertTrue((flags & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0);
        assertTrue((flags & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) != 0);
        assertTrue((flags & View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN) != 0);
        assertTrue((flags & View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION) != 0);
        assertTrue((flags & View.SYSTEM_UI_FLAG_LAYOUT_STABLE) != 0);
        assertTrue((flags & View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY) != 0);
    }

    @Test
    public void fullscreenFlagsRemainCompatibleBeforeKitkat() {
        int flags = MainActivity.getFullscreenSystemUiFlags(true, Build.VERSION_CODES.JELLY_BEAN);

        assertTrue((flags & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0);
        assertTrue((flags & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) != 0);
        assertEquals(0, flags & View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Test
    public void disabledFullscreenRestoresVisibleSystemUi() {
        assertEquals(View.SYSTEM_UI_FLAG_VISIBLE,
                MainActivity.getFullscreenSystemUiFlags(false, Build.VERSION_CODES.R));
    }
}
