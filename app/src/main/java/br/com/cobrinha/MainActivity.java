package br.com.cobrinha;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Paint;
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
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = 0xff0c1315;
    private static final int WHITE = 0xffedf7ee;
    private static final int MUTED = 0xffa5bdb2;
    private static final int LIME = 0xffc7fa77;

    private static final String SAVED_GAME = "saved_game";

    private enum State { MENU, PLAYING, PAUSED, LOST, WON }

    private final SnakeGame game = new SnakeGame();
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

    @Override
    public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        storage = getSharedPreferences("game", MODE_PRIVATE);
        best = storage.getInt("best", 0);
        game.reset();
        canContinue = game.restore(storage.getString(SAVED_GAME, null));
        if (canContinue) progress = 0;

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
            else if (state == State.PAUSED) start(false);
        });
        header.addView(pauseButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        content.addView(header, row(0, 6));

        arena = new Square(this);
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
        newGameButton.setOnClickListener(view -> start(true));
        card.addView(newGameButton, new LinearLayout.LayoutParams(-1, dp(48)));
        continueButton = button("Continuar", false);
        continueButton.setOnClickListener(view -> start(false));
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
        enterFullscreen();
    }

    private void arrange(Configuration configuration) {
        boolean landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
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
        storage.edit().putString(SAVED_GAME, game.snapshot()).apply();
    }

    private void endGame(State next) {
        canContinue = false;
        storage.edit().remove(SAVED_GAME).apply();
        changeState(next);
    }

    private void start(boolean newGame) {
        if (!newGame && !canContinue) return;
        if (newGame) {
            game.reset();
            progress = 0;
            updateScore();
            saveGame();
        }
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
                case KeyEvent.KEYCODE_DPAD_RIGHT: game.turn(SnakeGame.RIGHT); return true;
                case KeyEvent.KEYCODE_DPAD_DOWN: game.turn(SnakeGame.DOWN); return true;
                case KeyEvent.KEYCODE_DPAD_LEFT: game.turn(SnakeGame.LEFT); return true;
                case KeyEvent.KEYCODE_DPAD_UP: game.turn(SnakeGame.UP); return true;
                default: break;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private final class Square extends FrameLayout {
        Square(Context context) { super(context); }
        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int side = MeasureSpec.getSize(widthSpec);
            if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED) {
                side = Math.min(side, MeasureSpec.getSize(heightSpec));
            }
            int exact = MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY);
            int panelWidth = Math.min(dp(230), Math.max(0, side - dp(12)));
            if (card.getLayoutParams().width != panelWidth) card.getLayoutParams().width = panelWidth;
            super.onMeasure(exact, exact);
        }
    }

    private final class Board extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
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
                            game.turn(dx > 0 ? SnakeGame.RIGHT : SnakeGame.LEFT);
                        } else {
                            game.turn(dy > 0 ? SnakeGame.DOWN : SnakeGame.UP);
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
            canvas.scale(getWidth() / 20f, getHeight() / 20f);
            drawArena(canvas);
            if (game.food >= 0) drawFruit(canvas, now);
            for (int i = game.length - 1; i >= 0; i--) drawSegment(canvas, i);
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

        private void drawArena(Canvas canvas) {
            box(canvas, .06f, .28f, 19.94f, 19.96f, 1.05f, 0xff070d0e);
            box(canvas, .08f, .08f, 19.92f, 19.6f, 1.02f, 0xff385950);
            box(canvas, .16f, .16f, 19.84f, 19.52f, .96f, 0xff223a33);
            box(canvas, .38f, .38f, 19.62f, 19.22f, .78f, 0xff0d1c1b);
            box(canvas, .76f, .55f, 19.24f, 18.97f, .42f, 0xff162b26);
            box(canvas, 1, .75f, 19, 18.75f, .12f, 0xff132520);
            paint.setStrokeWidth(.023f);
            for (int i = 0; i <= SnakeGame.SIZE; i++) {
                paint.setColor(i % 3 == 0 ? 0xff28443a : 0xff1d352e);
                canvas.drawLine(1 + i, .75f, 1 + i, 18.75f, paint);
                canvas.drawLine(1, i + .75f, 19, i + .75f, paint);
            }
            for (int side = 0; side < 2; side++) {
                float left = side == 0 ? 1f : 17.8f;
                box(canvas, left, 19.14f, left + 1.2f, 19.23f, .05f, 0xff78a991);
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

        private void drawSegment(Canvas canvas, int index) {
            int from = game.previous[index];
            int to = game.cells[index];
            float x = 1.5f + from % SnakeGame.SIZE
                    + (to % SnakeGame.SIZE - from % SnakeGame.SIZE) * progress;
            float y = 1.25f + from / SnakeGame.SIZE
                    + (to / SnakeGame.SIZE - from / SnakeGame.SIZE) * progress;
            boolean head = index == 0;
            float radius = head ? .46f : .43f - .11f * index / game.length;

            paint.setColor(0x6505100a);
            canvas.drawOval(x - radius, y + .15f, x + radius + .13f, y + .49f, paint);
            box(canvas, x - radius, y - radius + .04f, x + radius, y + radius + .04f,
                    .17f, head ? 0xff679139 : 0xff426b37);
            box(canvas, x - radius, y - radius - .13f, x + radius, y + radius - .13f,
                    .17f, head ? LIME : 0xff8ac458);
            box(canvas, x - radius + .12f, y - radius - .04f,
                    x + radius - .12f, y - radius + .02f, .03f, head ? 0xffe8ffb3 : 0xffb5e581);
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
