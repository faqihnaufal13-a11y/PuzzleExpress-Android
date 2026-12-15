package com.port.puzzleexpress;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.io.InputStream;
import java.util.*;

public class GameView extends View {
    private static final float VIRTUAL_W = 800f, VIRTUAL_H = 600f;
    private static final int COLS = 15, ROWS = 12, CELL = 25;
    private static final int BOARD_LEFT = 365, BOARD_TOP = 215;

    private static final String SCENE_ASSET = "extracted/PuzzleExpress_652.png";
    private static final String HUD_ASSET   = "";
    private static final String B_TOP_ASSET = "extracted/PuzzleExpress_309.png";
    private static final String B_BOT_ASSET = "extracted/PuzzleExpress_310.png";
    private static final String B_L_ASSET   = "extracted/PuzzleExpress_311.png";
    private static final String B_R_ASSET   = "extracted/PuzzleExpress_312.png";
    private static final String BOARD_ASSET = "extracted/PuzzleExpress_081.png";
    private static final String LOCO_ASSET  = "extracted/PuzzleExpress_175.png";
    private static final String CAR_ASSET   = "extracted/PuzzleExpress_178.png";
    private static final String RAIL_ASSET  = "extracted/PuzzleExpress_262.png";
    private static final String[] TILE_ASSETS = { "extracted/PuzzleExpress_541.png", "extracted/PuzzleExpress_542.png", "extracted/PuzzleExpress_544.png", "extracted/PuzzleExpress_545.png", "extracted/PuzzleExpress_548.png", "extracted/PuzzleExpress_549.png" };

    private final int[][] board = new int[ROWS][COLS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Random random = new Random();
    private final Rect dstRect = new Rect();
    private final int[] crateColors = {
        Color.rgb(215,55,55), Color.rgb(55,185,70), Color.rgb(55,115,225),
        Color.rgb(235,195,35), Color.rgb(175,65,210), Color.rgb(235,125,35)
    };

    private Bitmap sceneBg, hudOverlay, borderTop, borderBot, borderLeft, borderRight;
    private Bitmap boardBg, locoSprite, carSprite, railSprite;
    private final Bitmap[] tileSprites = new Bitmap[TILE_ASSETS.length];
    private final int[] carTargetColor = new int[3], carRequired = new int[3], carLoaded = new int[3];
    private int score = 0, level = 1;
    private float trainOffsetX = -520f;
    private boolean trainDeparting = false;
    private String statusMsg = "Ketuk 3+ peti sewarna!";

    public GameView(Context context) {
        super(context);
        sceneBg = loadBitmap(context, SCENE_ASSET, false);
        hudOverlay = HUD_ASSET.isEmpty() ? null : loadBitmap(context, HUD_ASSET, true);
        borderTop = loadBitmap(context, B_TOP_ASSET, true);
        borderBot = loadBitmap(context, B_BOT_ASSET, true);
        borderLeft = loadBitmap(context, B_L_ASSET, true);
        borderRight = loadBitmap(context, B_R_ASSET, true);
        boardBg = loadBitmap(context, BOARD_ASSET, true);
        locoSprite = loadBitmap(context, LOCO_ASSET, true);
        carSprite = loadBitmap(context, CAR_ASSET, true);
        railSprite = loadBitmap(context, RAIL_ASSET, true);
        for (int i = 0; i < TILE_ASSETS.length; i++) tileSprites[i] = loadBitmap(context, TILE_ASSETS[i], true);
        fillBoard();
        spawnTrain();
    }

    private Bitmap loadBitmap(Context context, String assetPath, boolean stripMagenta) {
        try (InputStream is = context.getAssets().open(assetPath)) {
            Bitmap raw = BitmapFactory.decodeStream(is);
            if (raw == null || !stripMagenta) return raw;
            Bitmap argb = raw.copy(Bitmap.Config.ARGB_8888, true);
            int w = argb.getWidth(), h = argb.getHeight();
            int[] px = new int[w * h];
            argb.getPixels(px, 0, w, 0, 0, w, h);
            for (int i = 0; i < px.length; i++) if ((px[i] & 0x00FFFFFF) == 0x00FF00FF) px[i] = Color.TRANSPARENT;
            argb.setPixels(px, 0, w, 0, 0, w, h);
            return argb;
        } catch (Exception ignored) { return null; }
    }

    private void fillBoard() {
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++)
                board[r][c] = random.nextInt(TILE_ASSETS.length);
    }

    private void spawnTrain() {
        trainOffsetX = -480f; trainDeparting = false;
        for (int i = 0; i < 3; i++) {
            carTargetColor[i] = random.nextInt(TILE_ASSETS.length);
            carRequired[i] = 3 + Math.min(3, level / 2);
            carLoaded[i] = 0;
        }
    }

    private List<int[]> findConnectedGroup(int sr, int sc) {
        List<int[]> group = new ArrayList<>();
        int target = board[sr][sc];
        if (target < 0) return group;
        boolean[][] vis = new boolean[ROWS][COLS];
        List<int[]> q = new ArrayList<>();
        q.add(new int[]{sr, sc});
        vis[sr][sc] = true;
        int[] dr = {-1, 1, 0, 0}, dc = {0, 0, -1, 1};
        while (!q.isEmpty()) {
            int[] cur = q.remove(0);
            group.add(cur);
            for (int d = 0; d < 4; d++) {
                int nr = cur[0] + dr[d], nc = cur[1] + dc[d];
                if (nr >= 0 && nr < ROWS && nc >= 0 && nc < COLS && !vis[nr][nc] && board[nr][nc] == target) {
                    vis[nr][nc] = true;
                    q.add(new int[]{nr, nc});
                }
            }
        }
        return group;
    }

    private void applyGravity() {
        for (int c = 0; c < COLS; c++) {
            int wr = ROWS - 1;
            for (int r = ROWS - 1; r >= 0; r--) if (board[r][c] != -1) board[wr--][c] = board[r][c];
            while (wr >= 0) board[wr--][c] = random.nextInt(TILE_ASSETS.length);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.BLACK);
        if (!trainDeparting && trainOffsetX < 75f) {
            trainOffsetX = Math.min(75f, trainOffsetX + 18f);
            postInvalidateDelayed(16);
        } else if (trainDeparting) {
            trainOffsetX += 22f;
            if (trainOffsetX > 860f) { level++; spawnTrain(); }
            postInvalidateDelayed(16);
        }

        float scale = Math.min(getWidth() / VIRTUAL_W, getHeight() / VIRTUAL_H);
        float ox = (getWidth() - VIRTUAL_W * scale) / 2f;
        float oy = (getHeight() - VIRTUAL_H * scale) / 2f;
        canvas.save();
        canvas.translate(ox, oy);
        canvas.scale(scale, scale);

        if (sceneBg != null) { dstRect.set(20, 95, 780, 550); canvas.drawBitmap(sceneBg, null, dstRect, paint); }
        if (railSprite != null) {
            for (int rx = 20; rx < 780; rx += 230) {
                dstRect.set(rx, 148, Math.min(780, rx + 230), 172);
                canvas.drawBitmap(railSprite, null, dstRect, paint);
            }
        }
        int tx = (int) trainOffsetX;
        if (locoSprite != null) { dstRect.set(tx + 510, 114, tx + 672, 152); canvas.drawBitmap(locoSprite, null, dstRect, paint); }
        for (int i = 0; i < 3; i++) {
            int cx = tx + i * 168;
            if (carSprite != null) { dstRect.set(cx, 118, cx + 160, 152); canvas.drawBitmap(carSprite, null, dstRect, paint); }
            int tt = carTargetColor[i];
            if (tileSprites[tt] != null) { dstRect.set(cx + 12, 122, cx + 37, 147); canvas.drawBitmap(tileSprites[tt], null, dstRect, paint); }
            paint.setColor(carLoaded[i] >= carRequired[i] ? Color.GREEN : Color.WHITE);
            paint.setTextSize(18f);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText(carLoaded[i] + "/" + carRequired[i], cx + 46f, 141f, paint);
        }

        if (hudOverlay != null) { dstRect.set(0, 0, 800, 600); canvas.drawBitmap(hudOverlay, null, dstRect, paint); }
        else {
            if (borderTop != null) { dstRect.set(0, 0, 800, 41); canvas.drawBitmap(borderTop, null, dstRect, paint); }
            if (borderBot != null) { dstRect.set(0, 565, 800, 600); canvas.drawBitmap(borderBot, null, dstRect, paint); }
            if (borderLeft != null) { dstRect.set(0, 41, 41, 565); canvas.drawBitmap(borderLeft, null, dstRect, paint); }
            if (borderRight != null) { dstRect.set(765, 41, 800, 565); canvas.drawBitmap(borderRight, null, dstRect, paint); }
        }

        if (boardBg != null) { dstRect.set(BOARD_LEFT, BOARD_TOP, BOARD_LEFT + 375, BOARD_TOP + 300); canvas.drawBitmap(boardBg, null, dstRect, paint); }
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int l = BOARD_LEFT + c * CELL, t = BOARD_TOP + r * CELL, tp = board[r][c];
                if (tp >= 0 && tileSprites[tp] != null) { dstRect.set(l, t, l + CELL, t + CELL); canvas.drawBitmap(tileSprites[tp], null, dstRect, paint); }
                else if (tp >= 0) { paint.setColor(crateColors[tp % 6]); canvas.drawRect(l + 1, t + 1, l + CELL - 1, t + CELL - 1, paint); }
            }
        }

        paint.setColor(Color.argb(200, 18, 24, 34));
        canvas.drawRoundRect(52f, 215f, 330f, 415f, 12f, 12f, paint);
        paint.setColor(Color.rgb(255, 215, 80)); paint.setTextSize(24f);
        canvas.drawText("KERETA #" + level, 72f, 252f, paint);
        paint.setColor(Color.WHITE); paint.setTextSize(22f);
        canvas.drawText("SKOR: " + score, 72f, 288f, paint);
        paint.setColor(Color.LTGRAY); paint.setTextSize(15f);
        canvas.drawText(statusMsg, 72f, 322f, paint);
        paint.setColor(Color.rgb(185, 65, 45));
        canvas.drawRoundRect(72f, 348f, 230f, 392f, 8f, 8f, paint);
        paint.setColor(Color.WHITE); paint.setTextSize(17f);
        canvas.drawText("ACAK PETI", 102f, 376f, paint);
        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_DOWN) return true;
        float scale = Math.min(getWidth() / VIRTUAL_W, getHeight() / VIRTUAL_H);
        float vx = (event.getX() - (getWidth() - VIRTUAL_W * scale) / 2f) / scale;
        float vy = (event.getY() - (getHeight() - VIRTUAL_H * scale) / 2f) / scale;
        if (vx >= 72f && vx <= 230f && vy >= 348f && vy <= 392f) { fillBoard(); statusMsg = "Peti diacak!"; invalidate(); return true; }
        int c = (int) ((vx - BOARD_LEFT) / CELL), r = (int) ((vy - BOARD_TOP) / CELL);
        if (r >= 0 && r < ROWS && c >= 0 && c < COLS && !trainDeparting) {
            int picked = board[r][c];
            List<int[]> grp = findConnectedGroup(r, c);
            if (grp.size() >= 3) {
                for (int[] cell : grp) board[cell[0]][cell[1]] = -1;
                applyGravity();
                score += grp.size() * 15;
                boolean hit = false;
                for (int i = 0; i < 3; i++) {
                    if (carTargetColor[i] == picked && carLoaded[i] < carRequired[i]) {
                        carLoaded[i] = Math.min(carRequired[i], carLoaded[i] + grp.size());
                        hit = true; break;
                    }
                }
                statusMsg = hit ? ("+" + grp.size() + " peti dimuat!") : ("+" + (grp.size() * 15) + " poin");
                if (carLoaded[0] >= carRequired[0] && carLoaded[1] >= carRequired[1] && carLoaded[2] >= carRequired[2]) {
                    score += 200; statusMsg = "Kereta berangkat (+200)!"; trainDeparting = true;
                }
            } else { statusMsg = "Minimal 3 peti sewarna!"; }
            invalidate();
        }
        return true;
    }
}
