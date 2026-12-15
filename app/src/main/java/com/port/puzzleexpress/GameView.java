package com.port.puzzleexpress;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import java.io.InputStream;
import java.util.Random;

public class GameView extends View {
    private static final float VIRTUAL_W = 800f;
    private static final float VIRTUAL_H = 600f;
    private static final int COLS = 17; // 17 * 25px = 425px
    private static final int ROWS = 9;  // 9 * 25px = 225px (pas di dalam gerbong 425x230)
    private static final int CELL = 25;

    private static final int CAR_LEFT = 335;
    private static final int CAR_TOP  = 245;
    private static final int GRID_LEFT = CAR_LEFT;
    private static final int GRID_TOP  = CAR_TOP + 2;

    private static final String SCENE_BG_ASSET = "extracted/PuzzleExpress_652.png";
    private static final String FRAME_ASSET    = "extracted/PuzzleExpress_689.png";
    private static final String TRACK_ASSET    = "extracted/PuzzleExpress_309.png";
    private static final String CAR_ASSET      = "extracted/PuzzleExpress_231.png";

    private static final String[] TILE_ASSETS = {
        "extracted/PuzzleExpress_541.png",
        "extracted/PuzzleExpress_542.png",
        "extracted/PuzzleExpress_544.png",
        "extracted/PuzzleExpress_545.png",
        "extracted/PuzzleExpress_548.png",
        "extracted/PuzzleExpress_549.png"
    };

    private final int[][] board = new int[ROWS][COLS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Random random = new Random();
    private final Rect dstRect = new Rect();
    private final int[] fallbackColors = {
        Color.rgb(220, 50, 50), Color.rgb(50, 190, 70), Color.rgb(50, 110, 230),
        Color.rgb(235, 195, 30), Color.rgb(175, 60, 210), Color.rgb(235, 125, 30)
    };

    private Bitmap sceneBg, frameOverlay, trackSprite, carSprite;
    private final Bitmap[] tileSprites = new Bitmap[TILE_ASSETS.length];

    private int score = 0;
    private int selRow = -1, selCol = -1;
    private int dragStartRow = -1, dragStartCol = -1;
    private float touchDownX = 0f, touchDownY = 0f;

    public GameView(Context context) {
        super(context);
        sceneBg = loadBitmap(context, SCENE_BG_ASSET, false);
        frameOverlay = loadBitmap(context, FRAME_ASSET, true);
        trackSprite = loadBitmap(context, TRACK_ASSET, true);
        carSprite = loadBitmap(context, CAR_ASSET, true);
        for (int i = 0; i < TILE_ASSETS.length; i++) {
            tileSprites[i] = loadBitmap(context, TILE_ASSETS[i], true);
        }
        initBoard();
    }

    private Bitmap loadBitmap(Context context, String assetPath, boolean stripMagenta) {
        try (InputStream is = context.getAssets().open(assetPath)) {
            Bitmap raw = BitmapFactory.decodeStream(is);
            if (raw == null || !stripMagenta) return raw;
            Bitmap argb = raw.copy(Bitmap.Config.ARGB_8888, true);
            int w = argb.getWidth(), h = argb.getHeight();
            int[] pixels = new int[w * h];
            argb.getPixels(pixels, 0, w, 0, 0, w, h);
            for (int i = 0; i < pixels.length; i++) {
                if ((pixels[i] & 0x00FFFFFF) == 0x00FF00FF) pixels[i] = Color.TRANSPARENT;
            }
            argb.setPixels(pixels, 0, w, 0, 0, w, h);
            return argb;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void initBoard() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int t;
                do {
                    t = random.nextInt(TILE_ASSETS.length);
                } while ((c >= 2 && board[r][c - 1] == t && board[r][c - 2] == t) ||
                         (r >= 2 && board[r - 1][c] == t && board[r - 2][c] == t));
                board[r][c] = t;
            }
        }
    }

    private boolean resolveMatches() {
        boolean anyCleared = false;
        while (true) {
            boolean[][] mark = new boolean[ROWS][COLS];
            boolean found = false;
            for (int r = 0; r < ROWS; r++) {
                for (int c = 0; c < COLS - 2; c++) {
                    int t = board[r][c];
                    if (t >= 0 && t == board[r][c + 1] && t == board[r][c + 2]) {
                        mark[r][c] = mark[r][c + 1] = mark[r][c + 2] = true;
                        found = true;
                    }
                }
            }
            for (int c = 0; c < COLS; c++) {
                for (int r = 0; r < ROWS - 2; r++) {
                    int t = board[r][c];
                    if (t >= 0 && t == board[r + 1][c] && t == board[r + 2][c]) {
                        mark[r][c] = mark[r + 1][c] = mark[r + 2][c] = true;
                        found = true;
                    }
                }
            }
            if (!found) break;
            anyCleared = true;
            for (int r = 0; r < ROWS; r++) {
                for (int c = 0; c < COLS; c++) {
                    if (mark[r][c]) {
                        board[r][c] = -1;
                        score += 10;
                    }
                }
            }
            for (int c = 0; c < COLS; c++) {
                int writeRow = ROWS - 1;
                for (int r = ROWS - 1; r >= 0; r--) {
                    if (board[r][c] != -1) {
                        board[writeRow--][c] = board[r][c];
                    }
                }
                while (writeRow >= 0) {
                    board[writeRow--][c] = random.nextInt(TILE_ASSETS.length);
                }
            }
        }
        return anyCleared;
    }

    private void trySwap(int r1, int c1, int r2, int c2) {
        if (r2 < 0 || r2 >= ROWS || c2 < 0 || c2 >= COLS) return;
        int tmp = board[r1][c1];
        board[r1][c1] = board[r2][c2];
        board[r2][c2] = tmp;
        if (!resolveMatches()) {
            board[r2][c2] = board[r1][c1];
            board[r1][c1] = tmp;
        }
        selRow = -1;
        selCol = -1;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.BLACK);

        float scale = Math.min(getWidth() / VIRTUAL_W, getHeight() / VIRTUAL_H);
        float offsetX = (getWidth() - VIRTUAL_W * scale) / 2f;
        float offsetY = (getHeight() - VIRTUAL_H * scale) / 2f;

        canvas.save();
        canvas.translate(offsetX, offsetY);
        canvas.scale(scale, scale);

        if (sceneBg != null) {
            dstRect.set(20, 72, 780, 527);
            canvas.drawBitmap(sceneBg, null, dstRect, paint);
        }
        if (frameOverlay != null) {
            dstRect.set(0, 0, 800, 600);
            canvas.drawBitmap(frameOverlay, null, dstRect, paint);
        }
        if (trackSprite != null) {
            dstRect.set(0, 175, 800, 216);
            canvas.drawBitmap(trackSprite, null, dstRect, paint);
        }
        if (carSprite != null) {
            dstRect.set(CAR_LEFT, CAR_TOP, CAR_LEFT + 425, CAR_TOP + 230);
            canvas.drawBitmap(carSprite, null, dstRect, paint);
        } else {
            paint.setColor(Color.argb(200, 30, 35, 45));
            canvas.drawRect(CAR_LEFT, CAR_TOP, CAR_LEFT + 425, CAR_TOP + 230, paint);
        }

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int left = GRID_LEFT + c * CELL;
                int top = GRID_TOP + r * CELL;
                int type = board[r][c];
                if (type >= 0 && type < tileSprites.length && tileSprites[type] != null) {
                    dstRect.set(left, top, left + CELL, top + CELL);
                    canvas.drawBitmap(tileSprites[type], null, dstRect, paint);
                } else if (type >= 0) {
                    paint.setColor(fallbackColors[type % fallbackColors.length]);
                    canvas.drawRect(left + 1, top + 1, left + CELL - 1, top + CELL - 1, paint);
                }
                if (r == selRow && c == selCol) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(2.5f);
                    paint.setColor(Color.YELLOW);
                    canvas.drawRect(left + 1, top + 1, left + CELL - 1, top + CELL - 1, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
            }
        }

        paint.setColor(Color.argb(175, 15, 20, 30));
        canvas.drawRoundRect(24f, 245f, 245f, 325f, 10f, 10f, paint);
        paint.setColor(Color.WHITE);
        paint.setTextSize(26f);
        canvas.drawText("SKOR: " + score, 42f, 294f, paint);

        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float scale = Math.min(getWidth() / VIRTUAL_W, getHeight() / VIRTUAL_H);
        float offsetX = (getWidth() - VIRTUAL_W * scale) / 2f;
        float offsetY = (getHeight() - VIRTUAL_H * scale) / 2f;
        float vx = (event.getX() - offsetX) / scale;
        float vy = (event.getY() - offsetY) / scale;

        int c = (int) ((vx - GRID_LEFT) / CELL);
        int r = (int) ((vy - GRID_TOP) / CELL);

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            if (r >= 0 && r < ROWS && c >= 0 && c < COLS) {
                dragStartRow = r;
                dragStartCol = c;
                touchDownX = vx;
                touchDownY = vy;
                if (selRow == -1) {
                    selRow = r;
                    selCol = c;
                } else if (Math.abs(selRow - r) + Math.abs(selCol - c) == 1) {
                    trySwap(selRow, selCol, r, c);
                    dragStartRow = -1;
                } else {
                    selRow = r;
                    selCol = c;
                }
                invalidate();
            }
        } else if (event.getAction() == MotionEvent.ACTION_MOVE && dragStartRow != -1) {
            float dx = vx - touchDownX;
            float dy = vy - touchDownY;
            if (Math.abs(dx) > 14f || Math.abs(dy) > 14f) {
                int tr = dragStartRow + (Math.abs(dy) > Math.abs(dx) ? (dy > 0 ? 1 : -1) : 0);
                int tc = dragStartCol + (Math.abs(dx) >= Math.abs(dy) ? (dx > 0 ? 1 : -1) : 0);
                trySwap(dragStartRow, dragStartCol, tr, tc);
                dragStartRow = -1;
                invalidate();
            }
        }
        return true;
    }
}
