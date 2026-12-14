package com.port.puzzleexpress;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import java.io.InputStream;
import java.util.Random;

public class GameView extends View {
    private static final int ROWS = 7;
    private static final int COLS = 9;
    private final int[][] board = new int[ROWS][COLS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final int[] palette = {
        Color.rgb(220, 68, 55),
        Color.rgb(66, 133, 244),
        Color.rgb(15, 157, 88),
        Color.rgb(244, 180, 0),
        Color.rgb(171, 71, 188)
    };
    private int score = 0;
    private int selRow = -1, selCol = -1;
    private Bitmap customTile = null;

    public GameView(Context context) {
        super(context);
        initBoard();
        loadOptionalAsset(context);
    }

    private void loadOptionalAsset(Context context) {
        try {
            InputStream is = context.getAssets().open("extracted/PuzzleExpress_001.bmp");
            customTile = BitmapFactory.decodeStream(is);
            is.close();
        } catch (Exception ignored) {
            // Menggunakan render vektor bawaan jika aset BMP belum dipetakan
        }
    }

    private void initBoard() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                board[r][c] = random.nextInt(palette.length);
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(28, 32, 38));

        int tileSize = Math.min((getWidth() - 120) / COLS, (getHeight() - 140) / ROWS);
        int startX = (getWidth() - (tileSize * COLS)) / 2;
        int startY = 100;

        paint.setColor(Color.WHITE);
        paint.setTextSize(42f);
        canvas.drawText("Puzzle Express (Android Port)  |  Skor: " + score, startX, 65f, paint);

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int left = startX + c * tileSize;
                int top = startY + r * tileSize;
                paint.setColor(palette[board[r][c]]);
                canvas.drawRoundRect(left + 4, top + 4, left + tileSize - 4, top + tileSize - 4, 14f, 14f, paint);

                if (r == selRow && c == selCol) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(6f);
                    paint.setColor(Color.WHITE);
                    canvas.drawRect(left + 2, top + 2, left + tileSize - 2, top + tileSize - 2, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            int tileSize = Math.min((getWidth() - 120) / COLS, (getHeight() - 140) / ROWS);
            int startX = (getWidth() - (tileSize * COLS)) / 2;
            int startY = 100;

            int c = (int) ((event.getX() - startX) / tileSize);
            int r = (int) ((event.getY() - startY) / tileSize);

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
