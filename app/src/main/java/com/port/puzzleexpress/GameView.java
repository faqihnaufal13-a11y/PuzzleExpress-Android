package com.port.puzzleexpress;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.io.File;
import java.util.*;

public class GameView extends View {
    private static final float VIRTUAL_W = 800f, VIRTUAL_H = 600f;
    // Papan asli Puzzle Express: 450x450 px = 18x18 peti ukuran 25x25 px
    private static final int COLS = 18, ROWS = 18, CELL = 25;
    private static final int BOARD_LEFT = 315, BOARD_TOP = 115;

    private static final String[] STAGE_BGS = {
        "PuzzleExpress_078.png", "PuzzleExpress_079.png",
        "PuzzleExpress_627.png", "PuzzleExpress_648.png", "PuzzleExpress_690.png"
    };
    private static final String[] CRATE_FILES = {
        "PuzzleExpress_541.png", "PuzzleExpress_547.png", "PuzzleExpress_553.png",
        "PuzzleExpress_559.png", "PuzzleExpress_565.png", "PuzzleExpress_571.png"
    };

    private final int[][] board = new int[ROWS][COLS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Random random = new Random();
    private final Rect dstRect = new Rect();
    private final File resDir;

    private Bitmap bgFrame, boardGrid, locoSprite, carSprite, railSprite;
    private final Bitmap[] crates = new Bitmap[6];
    private final int[] carColor = new int[3], carNeed = new int[3], carGot = new int[3];
    private int bgIndex = 0, score = 0, level = 1;
    private float trainX = -520f;
    private boolean departing = false;
    private String hint = "Ketuk 3+ peti sewarna!";

    public GameView(Context context) {
        super(context);
        resDir = new File(context.getFilesDir(), "puzzle_res");
        loadAllAssets();
        fillBoard();
        nextTrain();
    }

    private Bitmap loadRes(String name, boolean stripMagenta) {
        File f = new File(resDir, name);
        if (!f.exists()) return null;
        Bitmap raw = BitmapFactory.decodeFile(f.getAbsolutePath());
        if (raw == null || !stripMagenta) return raw;
        Bitmap argb = raw.copy(Bitmap.Config.ARGB_8888, true);
        int w = argb.getWidth(), h = argb.getHeight();
        int[] px = new int[w * h];
        argb.getPixels(px, 0, w, 0, 0, w, h);
        for (int i = 0; i < px.length; i++) if ((px[i] & 0x00FFFFFF) == 0x00FF00FF) px[i] = Color.TRANSPARENT;
        argb.setPixels(px, 0, w, 0, 0, w, h);
        return argb;
    }

    private void loadAllAssets() {
        bgFrame = loadRes(STAGE_BGS[bgIndex], false);
        boardGrid = loadRes("PuzzleExpress_479.png", true);
        locoSprite = loadRes("PuzzleExpress_175.png", true);
        carSprite = loadRes("PuzzleExpress_178.png", true);
        railSprite = loadRes("PuzzleExpress_262.png", true);
        for (int i = 0; i < 6; i++) crates[i] = loadRes(CRATE_FILES[i], true);
    }

    private void fillBoard() {
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++)
                board[r][c] = random.nextInt(6);
    }

    private void nextTrain() {
        trainX = -520f; departing = false;
        for (int i = 0; i < 3; i++) {
            carColor[i] = random.nextInt(6);
            carNeed[i] = 4 + Math.min(4, level / 2);
            carGot[i] = 0;
        }
    }

    private List<int[]> getGroup(int sr, int sc) {
        List<int[]> g = new ArrayList<>();
        int t = board[sr][sc];
        if (t < 0) return g;
        boolean[][] v = new boolean[ROWS][COLS];
        List<int[]> q = new ArrayList<>();
        q.add(new int[]{sr, sc}); v[sr][sc] = true;
        int[] dr = {-1,1,0,0}, dc = {0,0,-1,1};
        while (!q.isEmpty()) {
            int[] cur = q.remove(0); g.add(cur);
            for (int d = 0; d < 4; d++) {
                int nr = cur[0] + dr[d], nc = cur[1] + dc[d];
                if (nr >= 0 && nr < ROWS && nc >= 0 && nc < COLS && !v[nr][nc] && board[nr][nc] == t) {
                    v[nr][nc] = true; q.add(new int[]{nr, nc});
                }
            }
        }
        return g;
    }

    private void dropCrates() {
        for (int c = 0; c < COLS; c++) {
            int wr = ROWS - 1;
            for (int r = ROWS - 1; r >= 0; r--) if (board[r][c] != -1) board[wr--][c] = board[r][c];
            while (wr >= 0) board[wr--][c] = random.nextInt(6);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(22, 28, 36));
        if (!departing && trainX < 65f) { trainX = Math.min(65f, trainX + 18f); postInvalidateDelayed(16); }
        else if (departing) {
            trainX += 22f;
            if (trainX > 850f) { level++; nextTrain(); }
            postInvalidateDelayed(16);
        }

        float scale = Math.min(getWidth() / VIRTUAL_W, getHeight() / VIRTUAL_H);
        float ox = (getWidth() - VIRTUAL_W * scale) / 2f;
        float oy = (getHeight() - VIRTUAL_H * scale) / 2f;
        canvas.save();
        canvas.translate(ox, oy);
        canvas.scale(scale, scale);

        if (bgFrame != null) { dstRect.set(0, 0, 800, 600); canvas.drawBitmap(bgFrame, null, dstRect, paint); }
        if (railSprite != null) {
            for (int rx = 0; rx < 800; rx += 230) {
                dstRect.set(rx, 66, Math.min(800, rx + 230), 90);
                canvas.drawBitmap(railSprite, null, dstRect, paint);
            }
        }

        int tx = (int) trainX;
        if (locoSprite != null) { dstRect.set(tx + 510, 32, tx + 672, 70); canvas.drawBitmap(locoSprite, null, dstRect, paint); }
        for (int i = 0; i < 3; i++) {
            int cx = tx + i * 168;
            if (carSprite != null) { dstRect.set(cx, 36, cx + 160, 70); canvas.drawBitmap(carSprite, null, dstRect, paint); }
            Bitmap targetIcon = crates[carColor[i]];
            if (targetIcon != null) { dstRect.set(cx + 12, 40, cx + 37, 65); canvas.drawBitmap(targetIcon, null, dstRect, paint); }
            paint.setColor(carGot[i] >= carNeed[i] ? Color.GREEN : Color.WHITE);
            paint.setTextSize(17f); paint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText(carGot[i] + "/" + carNeed[i], cx + 46f, 59f, paint);
        }

        if (boardGrid != null) { dstRect.set(BOARD_LEFT, BOARD_TOP, BOARD_LEFT + 450, BOARD_TOP + 450); canvas.drawBitmap(boardGrid, null, dstRect, paint); }
        int[] fb = {Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.MAGENTA, Color.rgb(255,140,0)};
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int l = BOARD_LEFT + c * CELL, t = BOARD_TOP + r * CELL, tp = board[r][c];
                if (tp >= 0 && crates[tp] != null) { dstRect.set(l, t, l + CELL, t + CELL); canvas.drawBitmap(crates[tp], null, dstRect, paint); }
                else if (tp >= 0) { paint.setColor(fb[tp % 6]); canvas.drawRect(l + 1, t + 1, l + CELL - 1, t + CELL - 1, paint); }
            }
        }

        paint.setColor(Color.argb(215, 20, 26, 36));
        canvas.drawRoundRect(24f, 125f, 290f, 390f, 12f, 12f, paint);
        paint.setColor(Color.rgb(255, 215, 80)); paint.setTextSize(24f);
        canvas.drawText("KERETA #" + level, 42f, 165f, paint);
        paint.setColor(Color.WHITE); paint.setTextSize(22f);
        canvas.drawText("SKOR: " + score, 42f, 202f, paint);
        paint.setColor(Color.LTGRAY); paint.setTextSize(15f);
        canvas.drawText(hint, 42f, 236f, paint);

        paint.setColor(Color.rgb(185, 65, 45));
        canvas.drawRoundRect(42f, 265f, 265f, 308f, 8f, 8f, paint);
        paint.setColor(Color.WHITE); paint.setTextSize(16f);
        canvas.drawText("ACAK PETI", 105f, 293f, paint);

        paint.setColor(Color.rgb(45, 115, 175));
        canvas.drawRoundRect(42f, 322f, 265f, 365f, 8f, 8f, paint);
        paint.setColor(Color.WHITE);
        canvas.drawText("GANTI LATAR (" + (bgIndex + 1) + "/5)", 66f, 350f, paint);
        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_DOWN) return true;
        float scale = Math.min(getWidth() / VIRTUAL_W, getHeight() / VIRTUAL_H);
        float vx = (event.getX() - (getWidth() - VIRTUAL_W * scale) / 2f) / scale;
        float vy = (event.getY() - (getHeight() - VIRTUAL_H * scale) / 2f) / scale;

        if (vx >= 42f && vx <= 265f && vy >= 265f && vy <= 308f) { fillBoard(); hint = "Peti diacak!"; invalidate(); return true; }
        if (vx >= 42f && vx <= 265f && vy >= 322f && vy <= 365f) {
            bgIndex = (bgIndex + 1) % STAGE_BGS.length;
            bgFrame = loadRes(STAGE_BGS[bgIndex], false);
            invalidate(); return true;
        }

        int c = (int) ((vx - BOARD_LEFT) / CELL), r = (int) ((vy - BOARD_TOP) / CELL);
        if (r >= 0 && r < ROWS && c >= 0 && c < COLS && !departing) {
            int picked = board[r][c];
            List<int[]> grp = getGroup(r, c);
            if (grp.size() >= 3) {
                for (int[] cell : grp) board[cell[0]][cell[1]] = -1;
                dropCrates();
                score += grp.size() * 15;
                boolean hit = false;
                for (int i = 0; i < 3; i++) {
                    if (carColor[i] == picked && carGot[i] < carNeed[i]) {
                        carGot[i] = Math.min(carNeed[i], carGot[i] + grp.size());
                        hit = true; break;
                    }
                }
                hint = hit ? ("+" + grp.size() + " peti dimuat!") : ("+" + (grp.size() * 15) + " poin");
                if (carGot[0] >= carNeed[0] && carGot[1] >= carNeed[1] && carGot[2] >= carNeed[2]) {
                    score += 200; hint = "Kereta penuh (+200)!"; departing = true;
                }
            } else { hint = "Minimal 3 peti sewarna!"; }
            invalidate();
        }
        return true;
    }
}
