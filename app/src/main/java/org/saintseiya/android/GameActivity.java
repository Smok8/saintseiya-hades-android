package org.saintseiya.android;

import android.os.Bundle;
import android.system.Os;
import android.util.Log;

import org.libsdl.app.SDLActivity;

import java.io.File;

/**
 * El juego: SDLActivity + libmain.so (Saint Seiya: The Hades recompilado,
 * runtime PS2 con renderer Vulkan via SDL3 GPU). El disco importado vive en
 * Android/data/org.saintseiya.android/files/sstheh/disc/ (game.iso +
 * SLES_541.62 o SLPS_257.44); ajustes y tarjeta de memoria en
 * files/sstheh/ (platform_data_dir con XDG_DATA_HOME=files).
 * Log alcanzable: files/sstheh/log.txt (SSTHEH_LOGFILE).
 */
public class GameActivity extends SDLActivity {
    private static final String TAG = "SaintSeiyaGame";
    private File filesDir;
    private File discDir;
    private String elfName;

    @Override protected String[] getLibraries() {
        return new String[]{"SDL3", "main"};
    }

    @Override protected String[] getArguments() {
        return new String[]{
                new File(discDir, elfName).getAbsolutePath(),
                "--iso", new File(discDir, "game.iso").getAbsolutePath(),
        };
    }

    @Override protected void onCreate(Bundle b) {
        filesDir = getExternalFilesDir(null);
        File dataDir = new File(filesDir, "sstheh");
        discDir = new File(dataDir, "disc");
        elfName = LauncherActivity.elfName(this);
        if (elfName == null) elfName = "SLES_541.62";
        try {
            Os.setenv("HOME", filesDir.getAbsolutePath(), true);
            Os.setenv("XDG_DATA_HOME", filesDir.getAbsolutePath(), true);
            Os.setenv("XDG_CACHE_HOME", new File(filesDir, "cache").getAbsolutePath(), true);
            Os.setenv("SSTHEH_LOGFILE", new File(dataDir, "log.txt").getAbsolutePath(), true);
            Os.setenv("SSTHEH_WINDOW", "full", true);
            Os.setenv("SSTHEH_VSYNC", "1", true);
            int profile = LauncherActivity.profileIndex(this);
            Os.setenv("SSTHEH_SCALE", String.valueOf(LauncherActivity.PROFILE_SCALE[profile]), true);
            Os.setenv("SSTHEH_INTERP", String.valueOf(LauncherActivity.PROFILE_INTERP[profile]), true);
            Log.i(TAG, "perfil=" + LauncherActivity.PROFILE_NAMES[profile]
                    + " escala=" + LauncherActivity.PROFILE_SCALE[profile]
                    + " interp=" + LauncherActivity.PROFILE_INTERP[profile]);
            Os.setenv("SSTHEH_PERF_LOG", "1", true);
            Os.setenv("SDL_ENABLE_SCREEN_KEYBOARD", "0", true);
            Log.i(TAG, "discDir=" + discDir + " elf=" + elfName);
        } catch (Exception e) {
            Log.w(TAG, "setenv fallo: " + e.getMessage());
        }
        super.onCreate(b);
    }
}
