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
    private static final int ROWS = 18;
    private static final int COLS = 18;

    // Ganti nama file di bawah sesuai hasil pengamatan di Cek_Latar & Cek_Tile_25x25
    private static final String SCENE_BG_ASSET = "extracted/PuzzleExpress_652.png"; // 760x455
    private static final String FRAME_ASSET    = "extracted/PuzzleExpress_647.png"; // 800x600
    private static final String TRACK_ASSET    = "extracted/PuzzleExpress_310.png"; // 800x35
    private static final String BOARD_BG_ASSET = "extracted/PuzzleExpress_479.png"; // 450x450

    private static final String[] TILE_ASSETS = {
        "extracted/PuzzleExpress_524.png",
        "extracted/PuzzleExpress_525.png",
        "extracted/PuzzleExpress_526.png",
        "extracted/PuzzleExpress_527.png",
        "extracted/PuzzleExpress_528.png",
        "extracted/PuzzleExpress_529.png"
    };

    private final int[][] board = new int[ROWS][COLS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Random random = new Random();
    private final Rect dstRect = new Rect();
    private final int[] fallbackColors = {
        Color.rgb(220, 50, 50),
        Color.rgb(50, 190, 70),
        Color.rgb(50, 110, 230),
        Color.rgb(235, 195, 30),
        Color.rgb(175, 60, 210),
        Color.rgb(235, 125, 30)
    };

    private Bitmap sceneBg;
    private Bitmap frameOverlay;
    private Bitmap trackSprite;
    private Bitmap boardBg;
    private final Bitmap[] tileSprites = new Bitmap[TILE_ASSETS.length];

    private int score = 0;
    private int selRow = -1, selCol = -1;

    public GameView(Context context) {
        super(context);
        loadAssets(context);
        initBoard();
    }

    private void loadAssets(Context context) {
        sceneBg = loadBitmap(context, SCENE_BG_ASSET, false);
        frameOverlay = loadBitmap(context, FRAME_ASSET, true);
        trackSprite = loadBitmap(context, TRACK_ASSET, true);
        boardBg = loadBitmap(context, BOARD_BG_ASSET, true);
        for (int i = 0; i < TILE_ASSETS.length; i++) {
            tileSprites[i] = loadBitmap(context, TILE_ASSETS[i], true);
        }
    }

    private Bitmap loadBitmap(Context context, String assetPath, boolean stripMagenta) {
        try (InputStream is = context.getAssets().open(assetPath)) {
            Bitmap raw = BitmapFactory.decodeStream(is);
            if (raw == null || !stripMagenta) return raw;

            Bitmap argb = raw.copy(Bitmap.Config.ARGB_8888, true);
            int w = argb.getWidth();
            int h = argb.getHeight();
            int[] pixels = new int[w * h];
            argb.getPixels(pixels, 0, w, 0, 0, w, h);
            for (int i = 0; i < pixels.length; i++) {
                if ((pixels[i] & 0x00FFFFFF) == 0x00FF00FF) {
                    pixels[i] = Color.TRANSPARENT;
                }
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
                board[r][c] = random.nextInt(TILE_ASSETS.length);
            }
        }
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
            dstRect.set(0, 42, 800, 77);
            canvas.drawBitmap(trackSprite, null, dstRect, paint);
        }

        int boardLeft = 310;
        int boardTop = 105;
        int boardSize = 450; // 18 x 25px
        if (boardBg != null) {
            dstRect.set(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize);
            canvas.drawBitmap(boardBg, null, dstRect, paint);
        } else {
            paint.setColor(Color.argb(190, 20, 24, 32));
            canvas.drawRect(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize, paint);
        }

        int cellSize = boardSize / COLS; // 25 px
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int left = boardLeft + c * cellSize;
                int top = boardTop + r * cellSize;
                int type = board[r][c];

                if (tileSprites[type] != null) {
                    dstRect.set(left, top, left + cellSize, top + cellSize);
                    canvas.drawBitmap(tileSprites[type], null, dstRect, paint);
                } else {
                    paint.setColor(fallbackColors[type % fallbackColors.length]);
                    canvas.drawRect(left + 1, top + 1, left + cellSize - 1, top + cellSize - 1, paint);
                }

                if (r == selRow && c == selCol) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(2.5f);
                    paint.setColor(Color.YELLOW);
                    canvas.drawRect(left + 1, top + 1, left + cellSize - 1, top + cellSize - 1, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
            }
        }

        paint.setColor(Color.WHITE);
        paint.setTextSize(26f);
        canvas.drawText("SKOR: " + score, 36f, 145f, paint);

        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float scale = Math.min(getWidth() / VIRTUAL_W, getHeight() / VIRTUAL_H);
            float offsetX = (getWidth() - VIRTUAL_W * scale) / 2f;
            float offsetY = (getHeight() - VIRTUAL_H * scale) / 2f;

            float vx = (event.getX() - offsetX) / scale;
            float vy = (event.getY() - offsetY) / scale;

            int boardLeft = 310;
            int boardTop = 105;
            int cellSize = 450 / COLS;

            int c = (int) ((vx - boardLeft) / cellSize);
            int r = (int) ((vy - boardTop) / cellSize);

            if (r >= 0 && r < ROWS && c >= 0 && c < COLS) {
                if (selRow == -1) {
                    selRow = r;
                    selCol = c;
                } else {
                    if (Math.abs(selRow - r) + Math.abs(selCol - c) == 1) {
                        int tmp = board[selRow][selCol];
                        board[selRow][selCol] = board[r][c];
                        board[r][c] = tmp;
                        score += 10;
                    }
                    selRow = -1;
                    selCol = -1;
                }
                invalidate();
            }
        }
        return true;
    }
}
