package br.com.cobrinha;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Picture;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Build;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = 0xff0c1315;
    private static final int WHITE = 0xffedf7ee;
    private static final int MUTED = 0xffa5bdb2;
    private static final int LIME = 0xffc7fa77;

    private static final String SAVED_GAME = "saved_game";
    private static final String SAVED_SKIN = "saved_skin";
    private static final String SAVED_MAP = "saved_map";

    private enum State { MENU, PLAYING, PAUSED, LOST, WON }

    private final SnakeGame game = new SnakeGame();
    private SnakeSkin skin = SnakeSkin.CLASSIC;
    private ArenaMap map = ArenaMap.CLASSIC;
    private State state = State.MENU;
    private SharedPreferences storage;
    private boolean canContinue;
    private int best;
    private long tick, interval;
    private float progress = 1;
    private TextView scoreText, bestText, cardTitle, cardMessage;
    private Button pauseButton, newGameButton, continueButton;
    private LinearLayout card;
    private LinearLayout content, header;
    private FrameLayout arena;
    private Board board;
    private Dialog activePicker;
    private boolean landscape;

    @Override
    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        storage = getSharedPreferences("game", MODE_PRIVATE);
        best = storage.getInt("best", 0);
        game.reset(map);
        ArenaMap savedMap = ArenaMap.fromId(storage.getString(SAVED_MAP, null));
        canContinue = game.restore(storage.getString(SAVED_GAME, null), savedMap);
        if (canContinue) {
            progress = 0;
            skin = SnakeSkin.fromId(storage.getString(SAVED_SKIN, null));
            map = savedMap;
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BACKGROUND);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            applyInsets(root, insets);
            return insets;
        });
        content = column();
        root.addView(content, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        header = new LinearLayout(this);
        scoreText = addStat(header, "PONTOS", LIME, 6);
        bestText = addStat(header, "RECORDE", WHITE, 6);
        pauseButton = button("Ⅱ", false);
        pauseButton.setTextSize(20);
        pauseButton.setOnClickListener(view -> {
            if (state == State.PLAYING) pause(State.PAUSED);
            else if (state == State.PAUSED) resumeGame();
        });
        header.addView(pauseButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        content.addView(header, row(0, 6));

        arena = new ArenaFrame(this);
        board = new Board(this);
        arena.addView(board, new FrameLayout.LayoutParams(-1, -1));
        card = column();
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(16), dp(17), dp(16), dp(16));
        card.setBackground(shape(0xff162522, dp(20), 0xff36554a));
        cardTitle = label("", 24, WHITE, true);
        cardTitle.setGravity(Gravity.CENTER);
        card.addView(cardTitle);
        cardMessage = label("", 13, MUTED, false);
        cardMessage.setGravity(Gravity.CENTER);
        card.addView(cardMessage, row(5, 13));
        newGameButton = button("Novo jogo", true);
        newGameButton.setOnClickListener(view -> showSkinPicker());
        card.addView(newGameButton, new LinearLayout.LayoutParams(-1, dp(48)));
        continueButton = button("Continuar", false);
        continueButton.setOnClickListener(view -> resumeGame());
        LinearLayout.LayoutParams continueParams = new LinearLayout.LayoutParams(-1, dp(48));
        continueParams.topMargin = dp(8);
        card.addView(continueButton, continueParams);
        FrameLayout.LayoutParams panel = new FrameLayout.LayoutParams(
                dp(230), -2, Gravity.CENTER);
        arena.addView(card, panel);
        content.addView(arena, row(0, 0));

        arrange(getResources().getConfiguration());
        setContentView(root);
        enterFullscreen();
        changeState(State.MENU);
        updateScore();
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        arrange(configuration);
        if (activePicker != null) resizePicker(activePicker);
        enterFullscreen();
    }

    private void arrange(Configuration configuration) {
        landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        content.setOrientation(landscape ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams group = (FrameLayout.LayoutParams) content.getLayoutParams();
        group.width = landscape ? -2 : -1;
        group.setMargins(dp(6), dp(4), dp(6), dp(4));
        content.setLayoutParams(group);

        header.setOrientation(landscape ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bar = landscape ? new LinearLayout.LayoutParams(dp(100), -2) : row(0, 6);
        if (landscape) bar.rightMargin = dp(6);
        header.setLayoutParams(bar);
        for (int i = 0; i < 2; i++) {
            LinearLayout.LayoutParams stat = landscape
                    ? row(0, 6) : new LinearLayout.LayoutParams(0, -2, 1);
            if (!landscape) stat.rightMargin = dp(6);
            header.getChildAt(i).setLayoutParams(stat);
        }
        pauseButton.setLayoutParams(new LinearLayout.LayoutParams(landscape ? -1 : dp(48), dp(48)));
        arena.requestLayout();
        board.invalidate();
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) enterFullscreen();
    }

    @SuppressWarnings("deprecation")
    private void enterFullscreen() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.systemBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @SuppressWarnings("deprecation")
    private static void applyInsets(View view, WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) {
            Insets cutout = insets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout());
            view.setPadding(cutout.left, cutout.top, cutout.right, cutout.bottom);
            return;
        }
        view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
    }

    @Override
    protected void onPause() {
        if (state == State.PLAYING) pause(State.MENU);
        super.onPause();
    }

    private void pause(State next) {
        saveGame();
        changeState(next);
    }

    private void saveGame() {
        canContinue = true;
        storage.edit().putString(SAVED_GAME, game.snapshot())
                .putString(SAVED_SKIN, skin.id).putString(SAVED_MAP, map.id).apply();
    }

    private void endGame(State next) {
        canContinue = false;
        storage.edit().remove(SAVED_GAME).remove(SAVED_SKIN).remove(SAVED_MAP).apply();
        changeState(next);
    }

    private void showSkinPicker() {
        SnakeSkin[] skins = SnakeSkin.values();
        showPicker("Escolha sua cobra", skins, (dialog, position) -> {
            if (skins[position].unlocked(best)) showMapPicker(skins[position]);
        }, null);
    }

    private void showMapPicker(SnakeSkin chosenSkin) {
        ArenaMap[] maps = ArenaMap.values();
        showPicker("Escolha o mapa", maps, (dialog, position) -> {
            ArenaMap chosenMap = maps[position];
            if (!chosenMap.unlocked(best)) return;
            skin = chosenSkin;
            map = chosenMap;
            game.reset(map);
            arena.requestLayout();
            progress = 0;
            updateScore();
            saveGame();
            resumeGame();
        }, (dialog, button) -> showSkinPicker());
    }

    private void showPicker(String title, GameOption[] options,
                            DialogInterface.OnClickListener select,
                            DialogInterface.OnClickListener back) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = column();
        panel.setPadding(dp(14), dp(14), dp(14), dp(12));
        panel.setBackground(shape(0xff162522, dp(20), 0xff36554a));
        panel.addView(label(title, 24, WHITE, true), row(0, 10));

        ScrollView scroll = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                int limit = dp(Math.max(72, getResources().getConfiguration().screenHeightDp - 152));
                if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED) {
                    limit = Math.min(limit, MeasureSpec.getSize(heightSpec));
                }
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
            }
        };
        LinearLayout list = column();
        scroll.addView(list);
        panel.addView(scroll, row(0, 6));
        for (int i = 0; i < options.length; i++) {
            GameOption option = options[i];
            boolean unlocked = option.unlocked(best);
            LinearLayout tile = new LinearLayout(this);
            tile.setGravity(Gravity.CENTER_VERTICAL);
            tile.setMinimumHeight(dp(52));
            tile.setPadding(dp(8), dp(5), dp(10), dp(5));
            GradientDrawable tileShape = shape(0xff1b2d29, dp(12), 0xff304941);
            tile.setBackground(unlocked
                    ? new RippleDrawable(ColorStateList.valueOf(0x34789271), tileShape, null)
                    : tileShape);
            OptionPreview preview = new OptionPreview(option);
            preview.setAlpha(unlocked ? 1f : .55f);
            tile.addView(preview, new LinearLayout.LayoutParams(dp(56), dp(40)));
            LinearLayout names = column();
            names.setPadding(dp(8), 0, dp(6), 0);
            names.addView(label(option.title(), 15, unlocked ? WHITE : MUTED, true));
            if (!unlocked) {
                names.addView(label("Recorde de " + option.requiredRecord() + " pontos", 12, MUTED, false));
            }
            tile.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
            if (unlocked) {
                tile.addView(label("›", 23, option.menuColor(), true));
                int position = i;
                tile.setOnClickListener(view -> {
                    dialog.dismiss();
                    select.onClick(dialog, position);
                });
                tile.setFocusable(true);
            }
            list.addView(tile, row(0, 5));
        }
        Button backButton = button("Voltar", false);
        backButton.setOnClickListener(view -> {
            dialog.dismiss();
            if (back != null) back.onClick(dialog, DialogInterface.BUTTON_NEGATIVE);
        });
        panel.addView(backButton, new LinearLayout.LayoutParams(-1, dp(48)));
        if (back != null) {
            dialog.setOnCancelListener(which -> back.onClick(which, DialogInterface.BUTTON_NEGATIVE));
        }
        dialog.setOnDismissListener(which -> {
            if (activePicker == dialog) activePicker = null;
        });
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        if (window != null) window.setBackgroundDrawableResource(android.R.color.transparent);
        activePicker = dialog;
        dialog.show();
        resizePicker(dialog);
    }

    private void resizePicker(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null) return;
        int width = Math.min(420, getResources().getConfiguration().screenWidthDp - 24);
        window.setLayout(dp(Math.max(1, width)), -2);
    }

    private final class OptionPreview extends View {
        private final GameOption option;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        OptionPreview(GameOption option) {
            super(MainActivity.this);
            this.option = option;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.save();
            canvas.scale(getWidth() / 56f, getHeight() / 40f);
            if (option instanceof ArenaMap) {
                ArenaMap preview = (ArenaMap) option;
                paint.setColor(preview.frame);
                canvas.drawRoundRect(0, 0, 56, 40, 7, 7, paint);
                paint.setColor(preview.floor);
                canvas.drawRoundRect(3, 3, 53, 37, 4, 4, paint);
                paint.setColor(preview.accent);
                for (int cell = 0; cell < SnakeGame.CAPACITY; cell++) {
                    if (!preview.blocked(cell, SnakeGame.ROWS)) continue;
                    float x = 17 + cell % SnakeGame.SIZE * 1.2f;
                    float y = 3 + cell / SnakeGame.SIZE * 1.2f;
                    canvas.drawRect(x, y, x + 1.15f, y + 1.15f, paint);
                }
                paint.setColor(LIME);
                canvas.drawRoundRect(24, 20, 31, 22, 1, 1, paint);
            } else {
                SnakeSkin preview = (SnakeSkin) option;
                paint.setColor(0xff0e1a19);
                canvas.drawRoundRect(0, 0, 56, 40, 7, 7, paint);
                for (int i = 4; i >= 0; i--) {
                    float x = 41 - i * 8;
                    float y = i < 2 ? 12 : 22;
                    paint.setColor(preview.side);
                    canvas.drawRoundRect(x, y + 2, x + 10, y + 12, 2.5f, 2.5f, paint);
                    paint.setColor(preview.surface(i));
                    canvas.drawRoundRect(x, y, x + 10, y + 10, 2.5f, 2.5f, paint);
                }
                paint.setColor(0xff18302a);
                canvas.drawCircle(48, 15, 1, paint);
                canvas.drawCircle(48, 19, 1, paint);
            }
            canvas.restore();
        }
    }

    private void resumeGame() {
        if (!canContinue) return;
        interval = game.stepDuration();
        tick = SystemClock.elapsedRealtimeNanos() - (long) (progress * interval);
        changeState(State.PLAYING);
    }

    private void updateScore() {
        if (game.score > best) {
            best = game.score;
            storage.edit().putInt("best", best).apply();
        }
        scoreText.setText(String.format(Locale.ROOT, "%02d", game.score));
        bestText.setText(String.format(Locale.ROOT, "%02d", best));
    }

    private void changeState(State next) {
        state = next;
        pauseButton.setEnabled(next == State.PLAYING || next == State.PAUSED);
        pauseButton.setAlpha(pauseButton.isEnabled() ? 1f : .4f);
        pauseButton.setText(next == State.PAUSED ? "▶" : "Ⅱ");
        pauseButton.setContentDescription(next == State.PAUSED ? "Continuar" : "Pausar");
        card.setVisibility(next == State.PLAYING ? View.GONE : View.VISIBLE);
        continueButton.setEnabled(canContinue);
        continueButton.setAlpha(canContinue ? 1f : .45f);
        continueButton.setVisibility(next == State.LOST || next == State.WON ? View.GONE : View.VISIBLE);
        switch (next) {
            case MENU:
                cardTitle.setText("Menu");
                cardMessage.setText(canContinue ? "Partida salva neste aparelho."
                        : "Deslize para virar e pegar as frutas.");
                break;
            case PAUSED:
                cardTitle.setText("Pausa");
                cardMessage.setText("Partida salva neste aparelho.");
                break;
            case LOST:
            case WON:
                cardTitle.setText(next == State.WON ? "Arena completa!" : "Fim de jogo");
                cardMessage.setText(game.score == 1 ? "1 ponto" : game.score + " pontos");
                break;
            case PLAYING:
                break;
        }
        board.refresh();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (state == State.PLAYING) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_DPAD_RIGHT: turnOnScreen(SnakeGame.RIGHT); return true;
                case KeyEvent.KEYCODE_DPAD_DOWN: turnOnScreen(SnakeGame.DOWN); return true;
                case KeyEvent.KEYCODE_DPAD_LEFT: turnOnScreen(SnakeGame.LEFT); return true;
                case KeyEvent.KEYCODE_DPAD_UP: turnOnScreen(SnakeGame.UP); return true;
                default: break;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private void turnOnScreen(int direction) {
        game.turn(landscape ? (direction + 3) % 4 : direction);
    }

    private final class ArenaFrame extends FrameLayout {
        ArenaFrame(Context context) { super(context); }
        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int columns = SnakeGame.SIZE + 2;
            int rows = game.rows() + 2;
            int widthUnits = landscape ? rows : columns;
            int heightUnits = landscape ? columns : rows;
            float scale = MeasureSpec.getSize(widthSpec) / (float) widthUnits;
            if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED) {
                scale = Math.min(scale, MeasureSpec.getSize(heightSpec) / (float) heightUnits);
            }
            int width = Math.round(widthUnits * scale);
            int height = Math.round(heightUnits * scale);
            int panelWidth = Math.min(dp(230), Math.max(0, width - dp(12)));
            if (card.getLayoutParams().width != panelWidth) card.getLayoutParams().width = panelWidth;
            super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
        }
    }

    private final class Board extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path flame = new Path();
        private final Path crystal = new Path();
        private final Picture arenaPicture = new Picture();
        private ArenaMap recordedMap;
        private ArenaMap recordedTerrain;
        private int recordedRows;
        private int finger = -1;
        private float anchorX, anchorY;
        private final float threshold = dp(15);
        private final Runnable frame = new Runnable() {
            @Override
            public void run() {
                if (state != State.PLAYING) return;
                advance(SystemClock.elapsedRealtimeNanos());
                invalidate();
                if (state == State.PLAYING) postOnAnimation(this);
            }
        };

        Board(Context context) {
            super(context);
            setContentDescription("Arena da cobrinha. Deslize para mudar de direção.");
        }

        void refresh() {
            removeCallbacks(frame);
            if (state == State.PLAYING) postOnAnimation(frame);
            invalidate();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (state != State.PLAYING) return false;
                    finger = event.getPointerId(0);
                    anchorX = event.getX();
                    anchorY = event.getY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int index = event.findPointerIndex(finger);
                    if (index < 0 || state != State.PLAYING) return true;
                    float x = event.getX(index);
                    float y = event.getY(index);
                    float dx = x - anchorX;
                    float dy = y - anchorY;
                    if (Math.max(Math.abs(dx), Math.abs(dy)) >= threshold) {
                        if (Math.abs(dx) >= Math.abs(dy)) {
                            turnOnScreen(dx > 0 ? SnakeGame.RIGHT : SnakeGame.LEFT);
                        } else {
                            turnOnScreen(dy > 0 ? SnakeGame.DOWN : SnakeGame.UP);
                        }
                        anchorX = x;
                        anchorY = y;
                    }
                    return true;
                case MotionEvent.ACTION_POINTER_UP:
                    if (event.getPointerId(event.getActionIndex()) == finger) finger = -1;
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    finger = -1;
                    return true;
                default:
                    return true;
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            long now = SystemClock.elapsedRealtimeNanos();

            canvas.save();
            int rows = game.rows();
            if (landscape) {
                canvas.translate(getWidth(), 0);
                canvas.rotate(90f);
                canvas.scale(getHeight() / 20f, getWidth() / (rows + 2f));
            } else {
                canvas.scale(getWidth() / 20f, getHeight() / (rows + 2f));
            }
            ArenaMap terrain = game.terrain();
            if (recordedMap != map || recordedTerrain != terrain || recordedRows != rows) {
                drawArena(arenaPicture.beginRecording(20, rows + 2), rows);
                arenaPicture.endRecording();
                recordedMap = map;
                recordedTerrain = terrain;
                recordedRows = rows;
            }
            canvas.drawPicture(arenaPicture);
            if (game.food >= 0) drawFruit(canvas, now);
            float pulse = state == State.PLAYING
                    ? .5f + .5f * (float) Math.sin((now % 850_000_000L) * Math.PI / 425_000_000d)
                    : .5f;
            for (int i = game.length - 1; i >= 0; i--) drawSegment(canvas, i, pulse);
            canvas.restore();

        }

        private void advance(long now) {
            if (now - tick > 250_000_000L) tick = now - interval;
            if (now - tick >= interval) {
                tick += interval;
                int oldScore = game.score;
                if (!game.step()) {
                    progress = 1;
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    endGame(State.LOST);
                    return;
                }
                interval = game.stepDuration();
                if (oldScore != game.score) updateScore();
                if (game.food < 0) {
                    progress = 1;
                    endGame(State.WON);
                    return;
                }
                if (oldScore != game.score) {
                    saveGame();
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
            }
            progress = Math.min(1f, (now - tick) / (float) interval);
        }

        private void drawArena(Canvas canvas, int rows) {
            box(canvas, .06f, .28f, 19.94f, rows + 1.96f, 1.05f, 0xff070d0e);
            box(canvas, .08f, .08f, 19.92f, rows + 1.6f, 1.02f, 0xff385950);
            box(canvas, .16f, .16f, 19.84f, rows + 1.52f, .96f, map.frame);
            box(canvas, .38f, .38f, 19.62f, rows + 1.22f, .78f, 0xff0d1c1b);
            box(canvas, .76f, .55f, 19.24f, rows + .97f, .42f, map.frame);
            box(canvas, 1, .75f, 19, rows + .75f, .12f, map.floor);
            paint.setStrokeWidth(.023f);
            for (int i = 0; i <= SnakeGame.SIZE; i++) {
                paint.setColor((i % 3 == 0 ? 0x30000000 : 0x16000000)
                        | (map.accent & 0x00ffffff));
                canvas.drawLine(1 + i, .75f, 1 + i, rows + .75f, paint);
            }
            for (int i = 0; i <= rows; i++) {
                paint.setColor((i % 3 == 0 ? 0x30000000 : 0x16000000)
                        | (map.accent & 0x00ffffff));
                canvas.drawLine(1, i + .75f, 19, i + .75f, paint);
            }
            for (int side = 0; side < 2; side++) {
                float left = side == 0 ? 1f : 17.8f;
                box(canvas, left, rows + 1.14f, left + 1.2f, rows + 1.23f, .05f, map.accent);
            }
            if (map != ArenaMap.CLASSIC) drawMapDetails(canvas, rows);
            if (game.terrain() != null) drawObstacles(canvas, game.terrain(), rows);
        }

        private void drawObstacles(Canvas canvas, ArenaMap terrain, int rows) {
            for (int cell = 0; cell < SnakeGame.SIZE * rows; cell++) {
                if (!terrain.blocked(cell, rows)) continue;
                float x = 1.5f + cell % SnakeGame.SIZE;
                float y = 1.25f + cell / SnakeGame.SIZE;
                box(canvas, x - .49f, y - .36f, x + .49f, y + .5f, .13f, 0xff080e16);
                box(canvas, x - .46f, y - .49f, x + .46f, y + .36f, .14f, terrain.accent);
                box(canvas, x - .39f, y - .42f, x + .39f, y + .27f, .10f, terrain.frame);
                paint.setColor(terrain.accent);
                paint.setStrokeWidth(.064f);
                switch (terrain) {
                    case CLASSIC:
                        box(canvas, x - .22f, y - .24f, x + .22f, y + .04f, .065f, terrain.accent);
                        box(canvas, x - .15f, y - .17f, x + .15f, y - .04f, .035f, terrain.frame);
                        break;
                    case VOLCANO:
                        canvas.drawLine(x - .33f, y + .13f, x - .08f, y - .10f, paint);
                        canvas.drawLine(x - .08f, y - .10f, x + .09f, y - .02f, paint);
                        canvas.drawLine(x + .09f, y - .02f, x + .30f, y - .31f, paint);
                        canvas.drawCircle(x - .19f, y - .25f, .05f, paint);
                        break;
                    case GLACIER:
                        crystal.rewind();
                        crystal.moveTo(x, y - .37f);
                        crystal.lineTo(x + .30f, y - .08f);
                        crystal.lineTo(x + .10f, y + .20f);
                        crystal.lineTo(x - .27f, y + .05f);
                        crystal.close();
                        canvas.drawPath(crystal, paint);
                        paint.setColor(0xffe8faff);
                        canvas.drawLine(x, y - .37f, x + .10f, y + .20f, paint);
                        break;
                    case GARDEN:
                        canvas.drawCircle(x - .16f, y - .08f, .20f, paint);
                        canvas.drawCircle(x + .12f, y - .16f, .21f, paint);
                        canvas.drawCircle(x + .13f, y + .07f, .15f, paint);
                        paint.setColor(0xff527639);
                        canvas.drawCircle(x + .06f, y - .14f, .086f, paint);
                        break;
                    case CIRCUIT:
                        box(canvas, x - .33f, y - .23f, x + .33f, y + .08f, .065f, 0xff1a1431);
                        canvas.drawLine(x - .28f, y - .04f, x + .28f, y - .04f, paint);
                        canvas.drawCircle(x - .19f, y - .04f, .095f, paint);
                        canvas.drawCircle(x + .19f, y - .04f, .095f, paint);
                        break;
                    case COSMOS:
                        paint.setColor(0xff171628);
                        canvas.drawCircle(x, y - .08f, .28f, paint);
                        sparkle(canvas, x, y - .08f, .17f, terrain.accent);
                        canvas.drawCircle(x + .28f, y - .26f, .05f, paint);
                        break;
                }
            }
        }

        private void drawMapDetails(Canvas canvas, int rows) {
            int color = 0x39000000 | (map.accent & 0x00ffffff);
            for (int i = 0; i < (rows == SnakeGame.ROWS ? 15 : 9); i++) {
                float x = 3.15f + (i % 3) * 6.1f;
                float y = 2.9f + (i / 3) * 6.2f + (i % 2) * .6f;
                paint.setColor(color);
                paint.setStrokeWidth(.047f);
                switch (map) {
                    case VOLCANO:
                        canvas.drawLine(x - .75f, y + .45f, x - .18f, y + .13f, paint);
                        canvas.drawLine(x - .18f, y + .13f, x + .19f, y + .24f, paint);
                        canvas.drawLine(x + .19f, y + .24f, x + .62f, y - .4f, paint);
                        canvas.drawLine(x + .19f, y + .24f, x + .54f, y + .4f, paint);
                        break;
                    case GLACIER:
                        for (int axis = 0; axis < 3; axis++) {
                            canvas.save();
                            canvas.rotate(axis * 60f, x, y);
                            canvas.drawLine(x - .42f, y, x + .42f, y, paint);
                            canvas.restore();
                        }
                        canvas.drawCircle(x + .58f, y + .35f, .047f, paint);
                        break;
                    case GARDEN:
                        canvas.drawLine(x - .22f, y + .42f, x + .25f, y - .38f, paint);
                        canvas.drawOval(x - .33f, y - .14f, x - .05f, y + .08f, paint);
                        canvas.drawOval(x + .02f, y - .23f, x + .35f, y - .02f, paint);
                        canvas.drawCircle(x + .25f, y - .38f, .085f, paint);
                        break;
                    case CIRCUIT:
                        canvas.drawLine(x - .9f, y + .25f, x, y + .25f, paint);
                        canvas.drawLine(x, y + .25f, x + .31f, y - .12f, paint);
                        canvas.drawLine(x + .31f, y - .12f, x + .87f, y - .12f, paint);
                        canvas.drawCircle(x - .9f, y + .25f, .09f, paint);
                        canvas.drawCircle(x + .87f, y - .12f, .09f, paint);
                        break;
                    case COSMOS:
                        sparkle(canvas, x, y, .15f + (i % 3) * .08f, color);
                        canvas.drawCircle(x - .51f, y + .24f, .052f, paint);
                        canvas.drawCircle(x + .78f, y - .41f, .068f, paint);
                        canvas.drawCircle(x + .48f, y + .64f, .035f, paint);
                        break;
                    case CLASSIC:
                        break;
                }
            }
        }

        private void drawFruit(Canvas canvas, long now) {
            float x = 1.5f + game.food % SnakeGame.SIZE;
            float y = 1.25f + game.food / SnakeGame.SIZE;
            float lift = state == State.PLAYING
                    ? .13f + .08f * (float) Math.sin((now % 1_800_000_000L) * Math.PI / 900_000_000d)
                    : .13f;
            paint.setColor(0xff0a1915);
            canvas.drawOval(x - .32f, y + .24f, x + .32f, y + .49f, paint);
            float center = y - lift;
            paint.setColor(0x25ff9761);
            canvas.drawCircle(x, center, .53f, paint);
            box(canvas, x - .31f, center - .16f, x + .31f, center + .43f, .22f, 0xffad4532);
            box(canvas, x - .33f, center - .31f, x + .33f, center + .29f, .22f, 0xffff865b);
            box(canvas, x - .21f, center - .23f, x + .07f, center - .15f, .04f, 0xffffc280);
            box(canvas, x + .02f, center - .39f, x + .26f, center - .29f, .05f, LIME);
        }

        private void drawSegment(Canvas canvas, int index, float pulse) {
            int from = game.previous[index];
            int to = game.cells[index];
            float x = 1.5f + from % SnakeGame.SIZE
                    + (to % SnakeGame.SIZE - from % SnakeGame.SIZE) * progress;
            float y = 1.25f + from / SnakeGame.SIZE
                    + (to / SnakeGame.SIZE - from / SnakeGame.SIZE) * progress;
            boolean head = index == 0;
            float radius = head ? .46f : .43f - .11f * index / game.length;
            int surface = skin.surface(index);

            paint.setColor(0x6505100a);
            canvas.drawOval(x - radius, y + .15f, x + radius + .13f, y + .49f, paint);
            if (skin == SnakeSkin.NEON || skin == SnakeSkin.RAINBOW) {
                float glow = radius + .14f + .08f * pulse;
                int alpha = 28 + (int) (32 * pulse);
                paint.setColor((alpha << 24) | (surface & 0x00ffffff));
                canvas.drawCircle(x, y - .13f, glow, paint);
            }
            box(canvas, x - radius, y - radius + .04f, x + radius, y + radius + .04f,
                    .17f, skin.side);
            box(canvas, x - radius, y - radius - .13f, x + radius, y + radius - .13f,
                    .17f, surface);
            box(canvas, x - radius + .12f, y - radius - .04f,
                    x + radius - .12f, y - radius + .02f, .03f, skin.accent);
            if (!head) drawSkinDetail(canvas, index, x, y - .13f, radius, pulse, surface);
            if (head) {
                canvas.save();
                canvas.translate(x, y - .11f);
                canvas.rotate(game.direction * 90f);
                paint.setColor(0xff1b3429);
                canvas.drawCircle(.21f, -.16f, .070f, paint);
                canvas.drawCircle(.21f, .16f, .070f, paint);
                canvas.restore();
            }
        }

        private void drawSkinDetail(Canvas canvas, int index, float x, float y, float radius,
                                    float pulse, int surface) {
            paint.setColor(skin.accent);
            switch (skin) {
                case FIRE:
                    flame.rewind();
                    flame.moveTo(x - .19f, y + .18f);
                    flame.quadTo(x - .25f, y + .01f, x - .08f, y - .15f);
                    flame.quadTo(x - .05f, y + .04f, x + .07f, y - .18f - .10f * pulse);
                    flame.quadTo(x + .25f, y + .05f, x + .16f, y + .18f);
                    flame.close();
                    canvas.drawPath(flame, paint);
                    break;
                case ICE:
                    sparkle(canvas, x, y, .17f, skin.accent);
                    paint.setStrokeWidth(.035f);
                    canvas.drawLine(x - .10f, y - .10f, x + .10f, y + .10f, paint);
                    canvas.drawLine(x + .10f, y - .10f, x - .10f, y + .10f, paint);
                    canvas.drawCircle(x + .22f, y - .16f, .025f + .025f * pulse, paint);
                    break;
                case DOTS:
                    canvas.drawCircle(x - .16f, y + .06f, .067f, paint);
                    canvas.drawCircle(x + .13f, y - .11f, .083f, paint);
                    paint.setColor(0xffffe2f3);
                    canvas.drawCircle(x + .11f, y - .13f, .028f, paint);
                    canvas.drawCircle(x + .06f, y + .16f, .043f, paint);
                    canvas.drawCircle(x - .22f, y - .13f - .08f * pulse,
                            .020f + .023f * pulse, paint);
                    break;
                case NEON:
                    box(canvas, x - radius + .07f, y - .11f, x + radius - .07f, y + .15f,
                            .08f, skin.accent);
                    box(canvas, x - .19f, y - .012f, x - .05f + .24f * pulse, y + .05f,
                            .025f, surface);
                    sparkle(canvas, x + .27f, y + .18f, .08f, 0xffdefefa);
                    break;
                case RAINBOW:
                    box(canvas, x - .23f, y + .07f, x + .23f, y + .16f, .04f,
                            skin.surface(index + 1));
                    sparkle(canvas, x - .07f, y - .03f, .09f + .07f * pulse, skin.accent);
                    sparkle(canvas, x + .29f, y - .20f, .06f + .06f * (1f - pulse),
                            skin.surface(index + 2));
                    paint.setColor(skin.accent);
                    canvas.drawCircle(x + .2f, y + .19f, .025f + .02f * pulse, paint);
                    break;
                case CLASSIC:
                    break;
            }
        }

        private void sparkle(Canvas canvas, float x, float y, float radius, int color) {
            paint.setColor(color);
            paint.setStrokeWidth(.035f);
            canvas.drawLine(x - radius, y, x + radius, y, paint);
            canvas.drawLine(x, y - radius, x, y + radius, paint);
        }

        private void box(Canvas canvas, float left, float top, float right, float bottom,
                         float radius, int color) {
            paint.setColor(color);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout.LayoutParams row(int top, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);
        return params;
    }

    private TextView addStat(LinearLayout parent, String title, int color, int gap) {
        LinearLayout stat = column();
        stat.setPadding(dp(12), dp(6), dp(12), dp(6));
        stat.setBackground(shape(0xff15211f, dp(12), 0xff273d36));
        TextView caption = label(title, 10, MUTED, true);
        caption.setLetterSpacing(.14f);
        stat.addView(caption);
        TextView value = label("00", 24, color, true);
        value.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        stat.addView(value);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        params.rightMargin = dp(gap);
        parent.addView(stat, params);
        return value;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setIncludeFontPadding(false);
        text.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return text;
    }

    private Button button(String text, boolean primary) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(primary ? 0xff19271a : WHITE);
        button.setPadding(dp(8), 0, dp(8), 0);
        button.setStateListAnimator(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x34789271),
                shape(primary ? LIME : 0xff1a2c27, dp(12), primary ? LIME : 0xff324a41), null));
        return button;
    }

    private GradientDrawable shape(int color, float radius, int border) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        drawable.setStroke(dp(1), border);
        return drawable;
    }
}
