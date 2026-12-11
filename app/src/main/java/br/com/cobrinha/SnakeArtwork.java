package br.com.cobrinha;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

final class SnakeArtwork {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outline = new Path();
    private final Path sheen = new Path();
    private final Path emblem = new Path();
    private final float[] x, y, nx, ny;

    SnakeArtwork(int capacity) {
        x = new float[capacity];
        y = new float[capacity];
        nx = new float[capacity];
        ny = new float[capacity];
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    void place(int index, float centerX, float centerY) {
        x[index] = centerX;
        y[index] = centerY;
    }

    void draw(Canvas canvas, SnakeSkin skin, int length, float pulse) {
        draw(canvas, skin, length, pulse, .42f);
    }

    void draw(Canvas canvas, SnakeSkin skin, int length, float pulse, float phase) {
        updateNormals(length);
        drawAtmosphere(canvas, skin, length, phase);
        drawBody(canvas, skin, length, pulse);
        for (int i = length - 2; i > 0; i--) {
            decorate(canvas, skin, i, i % 2 == 0 ? pulse : 1f - pulse);
        }
        drawHead(canvas, skin);
    }

    private static float radius(int index, int length, float size) {
        if (index == length - 1) return size * .20f;
        if (index == length - 2) return size * .87f;
        return index == 0 ? size * .85f : size;
    }

    private void updateNormals(int length) {
        for (int i = 0; i < length; i++) {
            int ahead = Math.max(0, i - 1);
            int behind = Math.min(length - 1, i + 1);
            float dx = x[ahead] - x[behind], dy = y[ahead] - y[behind];
            float norm = (float) Math.sqrt(dx * dx + dy * dy);
            nx[i] = norm > .001f ? -dy / norm : 0;
            ny[i] = norm > .001f ? dx / norm : 1;
        }
    }

    private void drawAtmosphere(Canvas canvas, SnakeSkin skin, int length, float phase) {
        // Distribute emitters over the entire body while bounding the number drawn per frame.
        int spacing = 1 + length / 22;
        for (int i = 0; i < length; i += spacing) {
            float age = (phase + i * .381966f) % 1f;
            float envelope = 4f * age * (1f - age);
            float side = (i / spacing) % 2 == 0 ? 1f : -1f;
            float drift = .49f + age * .64f;
            float cx = x[i] + nx[i] * side * drift - ny[i] * age * .30f;
            float cy = y[i] + ny[i] * side * drift + nx[i] * age * .30f;
            switch (skin) {
                case CLASSIC:
                    if ((i / spacing) % 3 == 0) {
                        glint(canvas, cx, cy, .08f + .08f * age, fade(0xffc8f285, .66f * envelope));
                    }
                    break;
                case FIRE:
                    fireTrail(canvas, i, side, age, envelope);
                    glowDot(canvas, cx, cy, .105f + .11f * (1f - age), 0xffff9a36, envelope);
                    dot(canvas, cx + ny[i] * .18f, cy - nx[i] * .18f, .055f,
                            fade(0xffffe49a, envelope));
                    break;
                case ICE:
                    diamond(canvas, cx, cy, .18f + .20f * (1f - age), fade(0xff7cdcff, envelope));
                    diamond(canvas, cx - .025f, cy - .04f, .10f, fade(0xffeefcff, envelope));
                    glint(canvas, x[i] - nx[i] * side * .60f, y[i] - ny[i] * side * .60f,
                            .16f + age * .14f, fade(0xffe9ffff, envelope));
                    dot(canvas, cx + .18f, cy - .15f, .049f, fade(0xffb2eaff, envelope));
                    break;
                case DOTS:
                    floatingBubble(canvas, cx, cy, .12f + age * .21f, 0xffff90d2, envelope);
                    floatingBubble(canvas, x[i] - nx[i] * side * (.59f + age * .26f),
                            y[i] - ny[i] * side * (.59f + age * .26f), .11f + age * .10f,
                            0xffae9bff, envelope);
                    if (age > .66f) {
                        glint(canvas, cx, cy, .15f + age * .19f, fade(0xffffd6f4, envelope));
                    }
                    break;
                case NEON:
                    electricArc(canvas, i, side, age, envelope);
                    glowDot(canvas, cx, cy, .12f, 0xff31e3e9, envelope);
                    glint(canvas, cx, cy, .14f + age * .14f, fade(0xffc1fff8, envelope));
                    break;
                case RAINBOW:
                    confetti(canvas, skin, i, side, phase, age, envelope, cx, cy);
                    break;
            }
        }
    }

    private void fireTrail(Canvas canvas, int index, float side, float age, float alpha) {
        canvas.save();
        canvas.translate(x[index], y[index]);
        canvas.rotate((float) Math.toDegrees(Math.atan2(-nx[index], ny[index])));
        float height = side * (.65f + age * .43f);
        emblem.rewind();
        emblem.moveTo(-.39f, side * .27f);
        emblem.quadTo(-.35f, height * .72f, -.38f - age * .15f, height);
        emblem.quadTo(.11f, height * .85f, .27f, side * .30f);
        emblem.close();
        paint.setColor(fade(0xfff45132, alpha * .86f));
        canvas.drawPath(emblem, paint);
        emblem.rewind();
        emblem.moveTo(-.27f, side * .28f);
        emblem.quadTo(-.23f, height * .63f, -.34f, height * .77f);
        emblem.quadTo(-.045f, height * .72f, .13f, side * .32f);
        emblem.close();
        paint.setColor(fade(0xffffd273, alpha));
        canvas.drawPath(emblem, paint);
        canvas.restore();
    }

    private void floatingBubble(Canvas canvas, float x, float y, float radius, int color, float alpha) {
        dot(canvas, x, y, radius, fade(color, alpha * .22f));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.047f);
        paint.setColor(fade(color, alpha));
        canvas.drawCircle(x, y, radius, paint);
        paint.setStyle(Paint.Style.FILL);
        dot(canvas, x - radius * .31f, y - radius * .43f, radius * .25f, fade(0xfffff1fb, alpha));
    }

    private void electricArc(Canvas canvas, int index, float side, float age, float alpha) {
        canvas.save();
        canvas.translate(x[index], y[index]);
        canvas.rotate((float) Math.toDegrees(Math.atan2(-nx[index], ny[index])));
        emblem.rewind();
        emblem.moveTo(-.37f, side * .32f);
        emblem.lineTo(-.18f, side * (.77f + .23f * age));
        emblem.lineTo(.035f, side * (.55f + .09f * age));
        emblem.lineTo(.34f, side * .86f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.20f);
        paint.setColor(fade(0xff20ddeb, alpha * .40f));
        canvas.drawPath(emblem, paint);
        paint.setStrokeWidth(.071f);
        paint.setColor(fade(0xffbffffb, alpha));
        canvas.drawPath(emblem, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.restore();
    }

    private void confetti(Canvas canvas, SnakeSkin skin, int index, float side, float phase, float age,
                          float alpha, float cx, float cy) {
        int color = skin.surface(index + 2);
        glowDot(canvas, cx, cy, .16f + age * .08f, color, alpha);
        glint(canvas, cx, cy, .15f + age * .18f, fade(0xfffffaf0, alpha));
        float orbit = .63f + .20f * (float) Math.sin((phase + index * .17f) * 2 * Math.PI);
        float ox = x[index] - nx[index] * side * orbit;
        float oy = y[index] - ny[index] * side * orbit;
        diamond(canvas, ox, oy, .17f + .08f * age, fade(skin.surface(index + 4), alpha));
        dot(canvas, ox + ny[index] * .23f, oy - nx[index] * .23f, .075f,
                fade(skin.surface(index + 5), alpha));
        dot(canvas, ox - ny[index] * .24f, oy + nx[index] * .24f, .057f,
                fade(skin.surface(index + 6), alpha));
    }

    private void glowDot(Canvas canvas, float x, float y, float radius, int color, float alpha) {
        dot(canvas, x, y, radius * 1.8f, fade(color, alpha * .22f));
        dot(canvas, x, y, radius * 1.25f, fade(color, alpha * .55f));
        dot(canvas, x, y, radius * .63f, fade(color, alpha));
    }

    private static int fade(int color, float opacity) {
        return ((int) (opacity * 255f) << 24) | (color & 0xffffff);
    }

    private void drawBody(Canvas canvas, SnakeSkin skin, int length, float pulse) {
        outline(length, .41f);
        canvas.save();
        canvas.translate(.07f, .16f);
        paint.setColor(0x79050912);
        canvas.drawPath(outline, paint);
        canvas.restore();

        if (skin == SnakeSkin.NEON || skin == SnakeSkin.RAINBOW) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(.42f + .16f * pulse);
            paint.setColor(fade(skin.head, .12f + .09f * pulse));
            canvas.drawPath(outline, paint);
            paint.setStrokeWidth(.21f + .08f * pulse);
            paint.setColor(fade(skin.head, .24f + .14f * pulse));
            canvas.drawPath(outline, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        paint.setColor(skin.side);
        canvas.drawPath(outline, paint);

        outline(length, .345f);
        canvas.save();
        canvas.translate(0, -.047f);
        paint.setColor(skin.body);
        canvas.drawPath(outline, paint);
        if (skin == SnakeSkin.RAINBOW) {
            int clip = canvas.save();
            canvas.clipPath(outline);
            for (int i = length - 1; i > 0; i--) {
                paint.setColor(skin.surface(i));
                paint.setStrokeWidth(.83f);
                canvas.drawLine(x[i], y[i], (x[i] + x[i - 1]) * .5f,
                        (y[i] + y[i - 1]) * .5f, paint);
            }
            canvas.restoreToCount(clip);
        }
        canvas.restore();

        sheen.rewind();
        sheen.moveTo(x[0], y[0] - .14f);
        for (int i = 1; i < length; i++) {
            sheen.quadTo(x[i - 1], y[i - 1] - .14f,
                    (x[i - 1] + x[i]) * .5f, (y[i - 1] + y[i]) * .5f - .14f);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.055f);
        paint.setColor(0x56fffcee);
        canvas.drawPath(sheen, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void outline(int length, float size) {
        outline.rewind();
        outline.moveTo(x[0] + nx[0] * size, y[0] + ny[0] * size);
        edge(0, length - 1, 1, length, size);
        int tip = length - 1;
        float r = radius(tip, length, size);
        outline.quadTo(x[tip] - ny[tip] * r * 1.35f, y[tip] + nx[tip] * r * 1.35f,
                x[tip] - nx[tip] * r, y[tip] - ny[tip] * r);
        edge(tip, 0, -1, length, -size);
        outline.close();
    }

    private void edge(int start, int end, int step, int length, float size) {
        for (int i = start; i != end; i += step) {
            int next = i + step;
            float r = radius(i, length, size), nextR = radius(next, length, size);
            float ax = x[i] + nx[i] * r, ay = y[i] + ny[i] * r;
            float bx = x[next] + nx[next] * nextR, by = y[next] + ny[next] * nextR;
            outline.quadTo(ax, ay, (ax + bx) * .5f, (ay + by) * .5f);
        }
        float r = radius(end, length, size);
        outline.lineTo(x[end] + nx[end] * r, y[end] + ny[end] * r);
    }

    private void decorate(Canvas canvas, SnakeSkin skin, int index, float pulse) {
        float cx = x[index], cy = y[index] - .02f;
        float side = index % 2 == 0 ? 1f : -1f;
        float px = cx + nx[index] * side * (.42f + .18f * pulse);
        float py = cy + ny[index] * side * (.42f + .18f * pulse);
        switch (skin) {
            case CLASSIC:
                canvas.save();
                canvas.translate(cx, cy);
                canvas.rotate((float) Math.toDegrees(Math.atan2(-nx[index], ny[index])));
                emblem.rewind();
                emblem.moveTo(-.39f, 0);
                emblem.lineTo(0, -.28f);
                emblem.lineTo(.39f, 0);
                emblem.lineTo(0, .28f);
                emblem.close();
                paint.setColor(skin.accent);
                canvas.drawPath(emblem, paint);
                diamond(canvas, 0, 0, .13f, 0xffaad65e);
                canvas.restore();
                break;
            case FIRE:
                canvas.save();
                canvas.translate(cx, cy);
                canvas.rotate((float) Math.toDegrees(Math.atan2(-nx[index], ny[index])));
                emblem.rewind();
                emblem.moveTo(-.42f, 0);
                emblem.quadTo(-.27f, -.25f, .26f + .09f * pulse, -.18f);
                emblem.quadTo(.04f, -.06f, .31f, .025f);
                emblem.quadTo(.12f, .29f, -.42f, 0);
                paint.setColor(skin.accent);
                canvas.drawPath(emblem, paint);
                canvas.restore();
                dot(canvas, px, py, .045f + .065f * pulse, 0xffff9c47);
                break;
            case ICE:
                diamond(canvas, cx, cy, .29f, skin.accent);
                diamond(canvas, cx - .066f, cy - .026f, .16f, 0xff79cce6);
                glint(canvas, px, py, .09f + .07f * pulse, 0xffcbf4ff);
                break;
            case DOTS:
                dot(canvas, cx - .15f, cy + .055f, .185f, skin.accent);
                dot(canvas, cx + .15f, cy - .076f, .128f, 0xffffdbef);
                dot(canvas, cx - .198f, cy + .014f, .051f, 0xffffd9f0);
                bubble(canvas, px, py, .09f + .08f * pulse);
                break;
            case NEON:
                paint.setColor(skin.accent);
                paint.setStrokeWidth(.078f + .032f * pulse);
                for (int rail = -1; rail <= 1; rail += 2) {
                    float rx = cx + nx[index] * rail * .16f;
                    float ry = cy + ny[index] * rail * .16f;
                    canvas.drawLine(rx - .28f * ny[index], ry + .28f * nx[index],
                            rx + .28f * ny[index], ry - .28f * nx[index], paint);
                }
                glint(canvas, px, py, .13f + .079f * pulse, 0xff8cfff0);
                dot(canvas, cx - nx[index] * side * .47f, cy - ny[index] * side * .47f,
                        .025f + .03f * pulse, 0xff42dacc);
                break;
            case RAINBOW:
                glint(canvas, cx, cy, .14f + .09f * pulse, 0xfffff8ec);
                glint(canvas, px, py, .11f + .08f * pulse, skin.surface(index + 2));
                dot(canvas, cx - nx[index] * side * .47f, cy - ny[index] * side * .47f,
                        .038f + .03f * pulse, skin.surface(index + 4));
                dot(canvas, px + .12f, py + .10f, .03f, 0xfffff5da);
                break;
        }
    }

    private void dot(Canvas canvas, float cx, float cy, float radius, int color) {
        paint.setColor(color);
        canvas.drawCircle(cx, cy, radius, paint);
    }

    private void bubble(Canvas canvas, float cx, float cy, float radius) {
        paint.setColor(0xaaffaedc);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.034f);
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setStyle(Paint.Style.FILL);
        dot(canvas, cx - radius * .35f, cy - radius * .4f, .024f, 0xfffce8ff);
    }

    private void diamond(Canvas canvas, float cx, float cy, float radius, int color) {
        emblem.rewind();
        emblem.moveTo(cx, cy - radius);
        emblem.lineTo(cx + radius * .74f, cy);
        emblem.lineTo(cx, cy + radius);
        emblem.lineTo(cx - radius * .74f, cy);
        emblem.close();
        paint.setColor(color);
        canvas.drawPath(emblem, paint);
    }

    private void glint(Canvas canvas, float cx, float cy, float radius, int color) {
        paint.setColor(color);
        paint.setStrokeWidth(.039f);
        canvas.drawLine(cx - radius, cy, cx + radius, cy, paint);
        canvas.drawLine(cx, cy - radius, cx, cy + radius, paint);
    }

    private void drawHead(Canvas canvas, SnakeSkin skin) {
        float angle = (float) Math.toDegrees(Math.atan2(y[0] - y[1], x[0] - x[1]));
        canvas.save();
        canvas.translate(x[0], y[0]);
        canvas.rotate(angle);

        emblem.rewind();
        emblem.moveTo(-.50f, -.24f);
        emblem.cubicTo(-.29f, -.27f, -.17f, -.36f, .014f, -.355f);
        emblem.cubicTo(.16f, -.35f, .28f, -.23f, .39f, -.13f);
        emblem.quadTo(.49f, -.065f, .475f, 0);
        emblem.quadTo(.49f, .065f, .39f, .13f);
        emblem.cubicTo(.28f, .23f, .16f, .35f, .014f, .355f);
        emblem.cubicTo(-.17f, .36f, -.29f, .27f, -.50f, .24f);
        emblem.close();
        paint.setColor(skin.side);
        canvas.drawPath(emblem, paint);

        canvas.save();
        canvas.translate(-.009f, -.026f);
        canvas.scale(.96f, .85f);
        paint.setColor(skin.head);
        canvas.drawPath(emblem, paint);
        canvas.restore();

        drawHeadMark(canvas, skin);
        for (int side = -1; side <= 1; side += 2) {
            float eyeY = side * .223f;
            canvas.save();
            canvas.translate(.079f, eyeY);
            canvas.rotate(-side * 25f);
            paint.setColor(0xff192231);
            canvas.drawOval(-.092f, -.061f, .092f, .061f, paint);
            paint.setColor(0xffffcf71);
            canvas.drawOval(-.073f, -.046f, .077f, .046f, paint);
            paint.setColor(0xff192231);
            canvas.drawOval(.008f, -.044f, .039f, .044f, paint);
            dot(canvas, .048f, -.019f, .013f, 0xfffff8e9);
            canvas.restore();
            dot(canvas, .358f, side * .070f, .026f, skin.side);
        }
        canvas.restore();
    }

    private void drawHeadMark(Canvas canvas, SnakeSkin skin) {
        switch (skin) {
            case CLASSIC:
                diamond(canvas, -.19f, 0, .18f, skin.accent);
                diamond(canvas, -.19f, 0, .075f, 0xffc0ec74);
                break;
            case FIRE:
                paint.setColor(0xffffe88c);
                paint.setStrokeWidth(.075f);
                canvas.drawLine(-.34f, -.14f, .23f, 0, paint);
                canvas.drawLine(-.34f, .14f, .23f, 0, paint);
                break;
            case ICE:
                diamond(canvas, -.16f, 0, .21f, 0xfff1fcff);
                diamond(canvas, -.15f, 0, .10f, 0xff468bd2);
                break;
            case DOTS:
                dot(canvas, -.19f, -.12f, .11f, skin.accent);
                dot(canvas, -.19f, .12f, .11f, skin.accent);
                break;
            case NEON:
                paint.setColor(0xff234052);
                paint.setStrokeWidth(.093f);
                canvas.drawLine(-.40f, 0, .32f, 0, paint);
                dot(canvas, .11f, 0, .038f, skin.accent);
                break;
            case RAINBOW:
                paint.setStrokeWidth(.081f);
                for (int i = 1; i <= 4; i++) {
                    paint.setColor(skin.surface(i));
                    float stripe = -.39f + .13f * i;
                    canvas.drawLine(stripe, -.13f, stripe + .09f, .13f, paint);
                }
                break;
        }
    }
}
