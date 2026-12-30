package org.saintseiya.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.StatFs;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ArrayAdapter;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.AdapterView;
import android.widget.TextView;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Importador BYOF: el disco de Saint Seiya: The Hades nunca va dentro del APK.
 * El usuario elige un .zip que contenga la ISO de su disco (o la ISO suelta);
 * se extrae a Android/data/org.saintseiya.android/files/sstheh/disc/game.iso,
 * se verifica que es la edicion europea SLES-54162 (textos en castellano) o la
 * japonesa SLPS-25744 comprobando el SHA-1 de su ejecutable (igual que
 * tools/disc.py del proyecto), y ese ejecutable se copia junto a la ISO.
 * Al terminar se ofrece borrar el zip original para recuperar espacio; si
 * Android no concede el borrado, se avisa de que ya puede borrarlo a mano.
 */
public class LauncherActivity extends Activity {
    private static final String TAG = "SaintSeiyaLauncher";
    private static final int PICK_FILE = 42;
    // ejecutable, SHA-1 esperado (config/*.sha1 del proyecto), titulo
    private static final String[][] RELEASES = {
            {"SLES_541.62", "7ba6b0a1c05a94f28452840fcb73c204e46e79e6",
                    "Saint Seiya: The Hades (Europa, SLES-54162, textos en castellano)"},
            {"SLPS_257.44", "e9f3f2390705e17813c8013346d930f31317d468",
                    "Saint Seiya: Meiou Hades Juunikyuu-hen (Japon, SLPS-25744)"},
    };
    // layouts de sector ISO9660: tamano de sector, donde empiezan sus 2048 bytes
    private static final int[][] LAYOUTS = {{2048, 0}, {2448, 0}, {2352, 16}, {2352, 24}};

    private TextView status;
    private ProgressBar progress;
    private Button playButton;
    private Button importButton;
    private volatile boolean working;

    static File dataDir(Activity a) {
        return new File(a.getExternalFilesDir(null), "sstheh");
    }
    static File discDir(Activity a) {
        return new File(dataDir(a), "disc");
    }
    /** Nombre del ejecutable importado, o null si el disco no esta listo. */
    static String elfName(Activity a) {
        if (!new File(discDir(a), "game.iso").exists()) return null;
        for (String[] r : RELEASES) {
            if (new File(discDir(a), r[0]).exists()) return r[0];
        }
        return null;
    }
    static boolean dataReady(Activity a) {
        return elfName(a) != null;
    }
    // Perfiles de optimizacion: escala interna e interpolacion.
    static final String[] PROFILE_NAMES = {
            "Rendimiento (escala 1, sin interpolacion)",
            "Equilibrado (escala 2)",
            "Calidad (escala 3, recomendado)",
            "Maxima (escala 4, como la primera v1.0)"};
    static final int[] PROFILE_SCALE = {1, 2, 3, 4};
    static final int[] PROFILE_INTERP = {0, 1, 1, 1};
    static int profileIndex(Activity a) {
        SharedPreferences prefs = a.getSharedPreferences("ajustes", MODE_PRIVATE);
        if (prefs.contains("perfil_v2")) {
            int i = prefs.getInt("perfil_v2", 2);
            return (i >= 0 && i < PROFILE_NAMES.length) ? i : 2;
        }
        if (!prefs.contains("perfil")) return 2; // Calidad x3 por defecto
        // La lista anterior era 1/2/4: su indice 2 (escala 4) pasa al 3,
        // para no cambiar en silencio la eleccion ya guardada al anadir x3.
        int old = prefs.getInt("perfil", 1);
        return old == 2 ? 3 : ((old >= 0 && old < 2) ? old : 2);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(pad, pad, pad, pad);
        layout.setBackgroundColor(Color.BLACK);

        TextView title = new TextView(this);
        title.setText("Saint Seiya: The Hades");
        title.setTextColor(Color.WHITE);
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        status = new TextView(this);
        status.setTextColor(Color.LTGRAY);
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, pad / 2, 0, pad / 2);
        layout.addView(status);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);
        progress.setVisibility(View.GONE);
        layout.addView(progress, new LinearLayout.LayoutParams(-1, -2));

        importButton = new Button(this);
        importButton.setText("Importar la ISO en .zip (o la ISO suelta)");
        importButton.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, PICK_FILE);
        });
        layout.addView(importButton);

        TextView profileLabel = new TextView(this);
        profileLabel.setText("Perfil de optimizacion:");
        profileLabel.setTextColor(Color.WHITE);
        profileLabel.setTextSize(16);
        profileLabel.setGravity(Gravity.CENTER);
        layout.addView(profileLabel);
        Spinner profileSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, PROFILE_NAMES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        profileSpinner.setAdapter(adapter);
        profileSpinner.setSelection(profileIndex(this));
        profileSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                getSharedPreferences("ajustes", MODE_PRIVATE).edit()
                        .putInt("perfil_v2", pos).apply();
                refresh();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        layout.addView(profileSpinner);

        playButton = new Button(this);
        playButton.setText("Jugar");
        playButton.setOnClickListener(v -> launch());
        layout.addView(playButton);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        setContentView(scroll);
        refresh();
    }

    private void refresh() {
        String elf = elfName(this);
        if (elf != null) {
            status.setText("Disco listo (" + elf + ").\n"
                    + "Panoramico 16:9, 60 Hz. Perfil: "
                    + PROFILE_NAMES[profileIndex(this)] + ".\n"
                    + "Pulsa Jugar. Select+Start abre el menu de entrenamiento;\n"
                    + "el boton atras sale del juego.");
            playButton.setEnabled(true);
        } else {
            status.setText("Falta tu disco del juego (BYOF).\n\n"
                    + "1. Mete la ISO de tu Saint Seiya: The Hades de PS2\n"
                    + "   (edicion europea SLES-54162, con textos en castellano,\n"
                    + "   o japonesa SLPS-25744) dentro de un .zip.\n"
                    + "2. Pulsa Importar y elige ese zip. Se extrae la ISO,\n"
                    + "   se verifica el disco y al terminar se te ofrece\n"
                    + "   borrar el zip para recuperar el espacio.\n"
                    + "   Durante la importacion conviven zip e ISO: deja\n"
                    + "   libres unos 6 GB para ir sobrado.\n\n"
                    + "Tambien vale elegir la ISO suelta, o copiar a mano\n"
                    + "game.iso y SLES_541.62 en:\n"
                    + discDir(this).getAbsolutePath());
            playButton.setEnabled(false);
        }
        importButton.setEnabled(!working);
    }

    private void launch() {
        startActivity(new Intent(this, GameActivity.class));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK_FILE || res != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        // permiso de escritura sobre el archivo elegido: para poder ofrecer
        // borrar el zip al terminar (no siempre lo concede Android)
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception e) {
            Log.w(TAG, "sin permiso persistente: " + e.getMessage());
        }
        working = true;
        refresh();
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0);
        new Thread(() -> {
            String result;
            boolean ok = false;
            try {
                result = importDisc(uri);
                ok = true;
            } catch (Exception e) {
                Log.e(TAG, "importacion fallida", e);
                result = "No se pudo importar: " + e.getMessage();
            }
            final String msg = result;
            final boolean success = ok;
            runOnUiThread(() -> {
                working = false;
                progress.setVisibility(View.GONE);
                refresh();
                status.setText(msg + "\n\n" + status.getText());
                if (success) offerDelete(uri);
            });
        }, "import").start();
    }

    /** Tras importar y verificar, pregunta si borrar el archivo original. */
    private void offerDelete(final Uri uri) {
        new AlertDialog.Builder(this)
                .setTitle("Disco importado")
                .setMessage("El juego ya no necesita el archivo que elegiste.\n"
                        + "¿Quieres borrarlo ahora para recuperar el espacio?")
                .setPositiveButton("Borrar", (d, w) -> {
                    boolean deleted = false;
                    try {
                        deleted = DocumentsContract.deleteDocument(getContentResolver(), uri);
                    } catch (Exception e) {
                        Log.w(TAG, "borrado no concedido: " + e.getMessage());
                    }
                    status.setText((deleted
                            ? "Archivo original borrado. "
                            : "Android no me deja borrarlo desde aqui: "
                              + "ya puedes borrarlo tu a mano desde el explorador de archivos. ")
                            + "Pulsa Jugar.");
                })
                .setNegativeButton("Conservar", null)
                .show();
    }

    private void setProgress(long done, long total) {
        if (total <= 0) return;
        final int p = (int) Math.min(1000, done * 1000 / total);
        runOnUiThread(() -> progress.setProgress(p));
    }

    private long uriSize(Uri uri) {
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) return c.getLong(0);
        } catch (Exception ignored) {
        }
        return -1;
    }

    private String uriName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) return c.getString(0);
        } catch (Exception ignored) {
        }
        return "";
    }

    /** Importa el zip (o la ISO suelta), verifica el disco y deja todo listo. */
    private String importDisc(Uri uri) throws Exception {
        File dir = discDir(this);
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("no puedo crear " + dir);
        File tmpIso = new File(dir, "game.iso.tmp");
        File iso = new File(dir, "game.iso");
        String name = uriName(uri).toLowerCase();
        long total = uriSize(uri);

        // espacio: durante la importacion conviven el archivo elegido y la ISO
        StatFs fs = new StatFs(dir.getAbsolutePath());
        long free = fs.getAvailableBytes();
        Log.i(TAG, "importar " + name + " size=" + total + " libre=" + free);

        long written;
        try (InputStream raw = getContentResolver().openInputStream(uri)) {
            if (raw == null) throw new IOException("no puedo abrir el archivo elegido");
            BufferedInputStream in = new BufferedInputStream(raw, 1 << 20);
            in.mark(4);
            byte[] magic = new byte[4];
            int got = in.read(magic);
            in.reset();
            boolean isZip = got == 4 && magic[0] == 'P' && magic[1] == 'K'
                    && magic[2] == 3 && magic[3] == 4;
            if (isZip) {
                written = extractIsoFromZip(in, tmpIso);
            } else {
                written = copyStream(in, tmpIso, total);
            }
        }
        if (written < 100_000_000L) {
            tmpIso.delete();
            throw new IOException("la ISO extraida es demasiado pequena (" + written
                    + " bytes): elige el zip con la ISO del disco dentro");
        }

        // verificar el disco y sacar su ejecutable (como tools/disc.py)
        String[] release = verifyAndExtractElf(tmpIso, dir);
        if (release == null) {
            tmpIso.delete();
            throw new IOException("ese disco no es Saint Seiya: The Hades europeo "
                    + "(SLES-54162) ni japones (SLPS-25744), o su ejecutable no es el "
                    + "original (una traduccion de fans no funciona)");
        }
        if (iso.exists()) iso.delete();
        if (!tmpIso.renameTo(iso)) throw new IOException("no puedo renombrar la ISO importada");
        Log.i(TAG, "disco verificado: " + release[2]);
        return "Disco verificado: " + release[2] + ".\n"
                + "ISO importada (" + (written / (1024 * 1024)) + " MB).";
    }

    private long copyStream(InputStream in, File out, long total) throws IOException {
        long done = 0;
        byte[] buf = new byte[1 << 20];
        try (OutputStream os = new BufferedOutputStream(new FileOutputStream(out), 1 << 20)) {
            int n;
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
                done += n;
                setProgress(done, total);
            }
        }
        return done;
    }

    /** Extrae del zip la entrada .iso mas grande (la del disco). */
    private long extractIsoFromZip(InputStream in, File out) throws Exception {
        // ZipInputStream es secuencial: se recorre y se guarda la ISO mayor vista;
        // en la practica el zip lleva una sola ISO.
        ZipInputStream zip = new ZipInputStream(in);
        ZipEntry e;
        long best = -1;
        boolean found = false;
        byte[] buf = new byte[1 << 20];
        while ((e = zip.getNextEntry()) != null) {
            String en = e.getName().toLowerCase();
            if (e.isDirectory() || !en.endsWith(".iso")) continue;
            long size = e.getSize();
            if (found && size >= 0 && size <= best) continue;
            long done = 0;
            try (OutputStream os = new BufferedOutputStream(new FileOutputStream(out), 1 << 20)) {
                int n;
                while ((n = zip.read(buf)) > 0) {
                    os.write(buf, 0, n);
                    done += n;
                    setProgress(done, size);
                }
            }
            best = done;
            found = true;
        }
        if (!found) throw new IOException("el zip no contiene ninguna ISO");
        return best;
    }

    // ---- ISO9660 minimo, espejo de tools/disc.py ----

    private static class Iso {
        final RandomAccessFile f;
        final int stride, skip;
        Iso(File file) throws IOException {
            f = new RandomAccessFile(file, "r");
            for (int[] l : LAYOUTS) {
                byte[] head = new byte[6];
                f.seek(16L * l[0] + l[1]);
                if (f.read(head) == 6 && head[0] == 1 && head[1] == 'C' && head[2] == 'D'
                        && head[3] == '0' && head[4] == '0' && head[5] == '1') {
                    stride = l[0];
                    skip = l[1];
                    return;
                }
            }
            f.close();
            throw new IOException("no es una imagen de disco ISO 9660");
        }
        byte[] read(long lsn, int size) throws IOException {
            byte[] out = new byte[size];
            int sectors = (size + 2047) / 2048;
            for (int i = 0; i < sectors; i++) {
                f.seek((lsn + i) * (long) stride + skip);
                int want = Math.min(2048, size - i * 2048);
                int got = 0;
                while (got < want) {
                    int n = f.read(out, i * 2048 + got, want - got);
                    if (n < 0) throw new IOException("ISO truncada");
                    got += n;
                }
                if (stride != 2048 && want == 2048) {
                    // sector crudo: los 2048 utiles ya estan leidos desde skip
                }
            }
            return out;
        }
        /** Busca un archivo en la raiz; devuelve {lsn, size} o null. */
        long[] find(String name) throws IOException {
            byte[] pvd = read(16, 2048);
            long rootLsn = le32(pvd, 156 + 2);
            int rootSize = (int) le32(pvd, 156 + 10);
            byte[] d = read(rootLsn, rootSize);
            int off = 0;
            while (off < d.length) {
                int n = d[off] & 0xFF;
                if (n == 0) {
                    off = (off / 2048 + 1) * 2048;
                    continue;
                }
                int nl = d[off + 32] & 0xFF;
                String fn = new String(d, off + 33, nl, "ISO-8859-1")
                        .split(";")[0].toUpperCase();
                if (fn.equals(name)) return new long[]{le32(d, off + 2), le32(d, off + 10)};
                off += n;
            }
            return null;
        }
        static long le32(byte[] p, int o) {
            return (p[o] & 0xFFL) | ((p[o + 1] & 0xFFL) << 8)
                    | ((p[o + 2] & 0xFFL) << 16) | ((p[o + 3] & 0xFFL) << 24);
        }
    }

    /** Verifica el ejecutable del disco y lo copia a discDir; null si no es el juego. */
    private String[] verifyAndExtractElf(File isoFile, File dir) throws Exception {
        Iso iso = new Iso(isoFile);
        try {
            for (String[] r : RELEASES) {
                long[] hit = iso.find(r[0]);
                if (hit == null) continue;
                byte[] elf = iso.read(hit[0], (int) hit[1]);
                MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
                StringBuilder hex = new StringBuilder();
                for (byte b : sha1.digest(elf)) hex.append(String.format("%02x", b));
                if (!hex.toString().equals(r[1])) {
                    Log.w(TAG, r[0] + " SHA-1 " + hex + " != " + r[1]);
                    return null;
                }
                try (OutputStream os = new BufferedOutputStream(
                        new FileOutputStream(new File(dir, r[0])))) {
                    os.write(elf);
                }
                return r;
            }
            return null;
        } finally {
            iso.f.close();
        }
    }
}
