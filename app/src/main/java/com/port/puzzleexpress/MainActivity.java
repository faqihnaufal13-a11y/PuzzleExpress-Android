package com.port.puzzleexpress;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;

public class MainActivity extends Activity {
    private static final int REQ_FILE = 101;
    private static final int REQ_DIR  = 102;
    private TextView statusText;
    private Button startBtn;
    private File resDir;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(android.R.style.Theme_Material_NoActionBar);
        super.onCreate(savedInstanceState);
        resDir = new File(getFilesDir(), "puzzle_res");
        if (!resDir.exists()) resDir.mkdirs();

        if (getIntent().getBooleanExtra("PLAY_MODE", false) && hasResources()) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            setContentView(new GameView(this));
            return;
        }
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        buildLauncherUI();
        refreshStatus(null);
    }

    private boolean hasResources() {
        File[] f = resDir.listFiles();
        return f != null && f.length >= 20;
    }

    private void refreshStatus(String customMsg) {
        if (hasResources()) {
            int count = resDir.listFiles().length;
            statusText.setText("Game resources loaded (" + count + " assets).\nReady to play.");
            statusText.setTextColor(Color.rgb(160, 255, 160));
            startBtn.setEnabled(true);
            startBtn.setBackgroundColor(Color.rgb(225, 225, 225));
            startBtn.setTextColor(Color.rgb(20, 60, 20));
        } else {
            statusText.setText(customMsg != null ? customMsg : "Game resources not found.\nPlease import game to continue.");
            statusText.setTextColor(Color.rgb(245, 225, 130));
            startBtn.setEnabled(false);
            startBtn.setBackgroundColor(Color.rgb(130, 155, 130));
            startBtn.setTextColor(Color.rgb(80, 100, 80));
        }
    }

    private Button makeBtn(LinearLayout parent, String label, int topMargin) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(15f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackgroundColor(Color.rgb(222, 222, 222));
        b.setTextColor(Color.rgb(25, 25, 25));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = topMargin;
        parent.addView(b, lp);
        return b;
    }

    private void buildLauncherUI() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.rgb(30, 92, 34));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(56, 64, 56, 64);
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("Puzzle Express Portable");
        title.setTextSize(28f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        statusText = new TextView(this);
        statusText.setTextSize(15f);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(0, 20, 0, 32);
        root.addView(statusText);

        TextView h1 = new TextView(this);
        h1.setText("Import Game Resources");
        h1.setTextSize(18f);
        h1.setTypeface(Typeface.DEFAULT_BOLD);
        h1.setTextColor(Color.WHITE);
        root.addView(h1);

        TextView d1 = new TextView(this);
        d1.setText("Pilih file game (.dat / .exe / .zip) atau pilih folder Exagear/Program Files/PuzzleExpress (ketuk titik tiga > Tampilkan penyimpanan internal jika memori HP tidak muncul).");
        d1.setTextSize(14f);
        d1.setTextColor(Color.rgb(220, 240, 220));
        d1.setPadding(0, 8, 0, 20);
        root.addView(d1);

        Button btnFile = makeBtn(root, "SELECT GAME FILE (.DAT / .EXE / .ZIP)", 12);
        btnFile.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_FILE);
        });

        Button btnDir = makeBtn(root, "SELECT RESOURCE FOLDER", 24);
        btnDir.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            startActivityForResult(i, REQ_DIR);
        });

        startBtn = makeBtn(root, "START GAME", 56);
        startBtn.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.putExtra("PLAY_MODE", true);
            startActivity(i);
        });

        setContentView(sv);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        statusText.setText("Mengekstrak aset game...");
        new Thread(() -> {
            List<String> seen = new ArrayList<>();
            int nextIdx = 1;
            try {
                if (req == REQ_FILE) {
                    String path = uri.toString().toLowerCase();
                    if (path.endsWith(".zip")) {
                        try (InputStream is = getContentResolver().openInputStream(uri);
                             ZipInputStream zis = new ZipInputStream(is)) {
                            ZipEntry ze;
                            while ((ze = zis.getNextEntry()) != null) {
                                if (!ze.isDirectory()) {
                                    seen.add(ze.getName());
                                    nextIdx = unpackStream(zis, nextIdx);
                                }
                            }
                        }
                    } else {
                        try (InputStream is = getContentResolver().openInputStream(uri)) {
                            nextIdx = unpackStream(is, nextIdx);
                        }
                    }
                } else if (req == REQ_DIR) {
                    String rootId = DocumentsContract.getTreeDocumentId(uri);
                    nextIdx = scanTree(uri, rootId, 0, seen, nextIdx);
                }
            } catch (Exception e) {
                String err = "Gagal membaca: " + e.getMessage();
                runOnUiThread(() -> refreshStatus(err));
                return;
            }
            String detail = seen.isEmpty()
                ? "Folder kosong atau izin ditolak. Coba tombol SELECT GAME FILE."
                : "Aset PNG tidak ditemukan di: " + seen.subList(0, Math.min(5, seen.size()));
            runOnUiThread(() -> refreshStatus(detail));
        }).start();
    }

    private int scanTree(Uri treeUri, String docId, int depth, List<String> seen, int idx) throws IOException {
        if (depth > 3) return idx;
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId);
        try (Cursor c = getContentResolver().query(children, new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
            while (c != null && c.moveToNext()) {
                String childId = c.getString(0);
                String name = c.getString(1);
                String mime = c.getString(2);
                if (name == null) continue;
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    idx = scanTree(treeUri, childId, depth + 1, seen, idx);
                } else {
                    seen.add(name);
                    String low = name.toLowerCase();
                    if (low.endsWith(".dat") || low.endsWith(".exe") || low.endsWith(".pak") || low.endsWith(".bin")) {
                        Uri fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId);
                        try (InputStream is = getContentResolver().openInputStream(fileUri)) {
                            idx = unpackStream(is, idx);
                        }
                    }
                }
            }
        }
        return idx;
    }

    private int unpackStream(InputStream in, int idx) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
        byte[] dat = bos.toByteArray();
        byte[] sig = new byte[]{(byte)0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        for (int i = 0; i <= dat.length - 8; i++) {
            boolean match = true;
            for (int k = 0; k < 8; k++) if (dat[i + k] != sig[k]) { match = false; break; }
            if (!match) continue;
            int p = i + 8;
            while (p + 12 <= dat.length) {
                int len = ((dat[p] & 0xFF) << 24) | ((dat[p+1] & 0xFF) << 16) | ((dat[p+2] & 0xFF) << 8) | (dat[p+3] & 0xFF);
                if (len < 0 || p + 12 + len > dat.length) break;
                boolean isEnd = dat[p+4]=='I' && dat[p+5]=='E' && dat[p+6]=='N' && dat[p+7]=='D';
                p += 12 + len;
                if (isEnd) {
                    File out = new File(resDir, String.format("PuzzleExpress_%03d.png", idx++));
                    try (FileOutputStream fos = new FileOutputStream(out)) { fos.write(dat, i, p - i); }
                    i = p - 1;
                    break;
                }
            }
        }
        return idx;
    }
}
