package org.telegram.margelet;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RecyclerListView;

/**
 * Жидкое стекло Membren Gram: общий фон и стеклянные карточки для меню.
 *
 * Настоящее размытие в списках стоит дорого и живёт только на Android 13+,
 * поэтому стекло здесь собрано из того, что работает везде: мягкий градиент
 * на фоне, полупрозрачная карточка с подсветкой сверху и тонким светлым
 * контуром. Цвет акцента берётся из темы, так что при смене акцента стекло
 * меняется вместе с остальным приложением.
 */
public class GlassStyle {

    private static final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();
    private static final float[] radii = new float[8];

    public static boolean enabled() {
        return MargeletConfig.liquidGlass();
    }

    /** Акцентный цвет темы; если тема ещё не готова — фирменный синий. */
    public static int accent() {
        try {
            final int color = Theme.getColor(Theme.key_chat_messagePanelSend);
            if (Color.alpha(color) != 0) {
                return color;
            }
        } catch (Throwable ignored) {
        }
        return 0xFF8D78E3;
    }

    /** Вторая краска стекла: холодный голубой, хорошо сочетается с любым акцентом. */
    public static int accent2() {
        return 0xFF22C7E8;
    }

    public static int textPrimary() {
        return Theme.isCurrentThemeDark() ? 0xFFF5F7FF : 0xFF151A2E;
    }

    public static int textSecondary() {
        return Theme.isCurrentThemeDark() ? 0xB3D7DEFF : 0x99151A2E;
    }

    private static void buildPath(RectF rect, float topRadius, float bottomRadius) {
        path.rewind();
        if (Math.abs(topRadius - bottomRadius) < 0.5f) {
            path.addRoundRect(rect, topRadius, topRadius, Path.Direction.CW);
            return;
        }
        radii[0] = radii[1] = radii[2] = radii[3] = topRadius;
        radii[4] = radii[5] = radii[6] = radii[7] = bottomRadius;
        path.addRoundRect(rect, radii, Path.Direction.CW);
    }

    /**
     * Фон секции в UniversalRecyclerView: тот же вызов, что и у стандартного
     * списка, поэтому менять раскладку строк не приходится.
     */
    public static void drawSectionBackground(Canvas canvas, RectF rect, float topRadius,
                                             float bottomRadius, float alpha) {
        if (!enabled()) {
            RecyclerListView.drawBackgroundRect(canvas, rect, topRadius, bottomRadius, alpha, null);
            return;
        }
        buildPath(rect, topRadius, bottomRadius);
        final boolean dark = Theme.isCurrentThemeDark();
        final int a = Math.max(0, Math.min(255, (int) (255 * alpha)));

        final int top = dark
                ? Color.argb((int) (a * 0.34f), 190, 205, 255)
                : Color.argb((int) (a * 0.82f), 255, 255, 255);
        final int bottom = dark
                ? Color.argb((int) (a * 0.16f), 110, 130, 220)
                : Color.argb((int) (a * 0.58f), 232, 241, 255);
        fillPaint.setShader(new LinearGradient(rect.left, rect.top, rect.left, rect.bottom,
                top, bottom, Shader.TileMode.CLAMP));
        fillPaint.setAlpha(a);
        canvas.drawPath(path, fillPaint);

        // Мягкий блик у верхней кромки: без него карточка кажется плоской.
        final int accent = accent();
        final int glow = Color.argb((int) (a * (dark ? 0.16f : 0.10f)),
                Color.red(accent), Color.green(accent), Color.blue(accent));
        fillPaint.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.top + rect.height() * 0.6f,
                glow, 0x00000000, Shader.TileMode.CLAMP));
        canvas.drawPath(path, fillPaint);
        fillPaint.setShader(null);

        final int strokeTop = dark ? Color.argb((int) (a * 0.58f), 255, 255, 255)
                : Color.argb((int) (a * 0.95f), 255, 255, 255);
        final int strokeBottom = dark ? Color.argb((int) (a * 0.10f), 255, 255, 255)
                : Color.argb((int) (a * 0.35f), 120, 140, 190);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(1f));
        strokePaint.setShader(new LinearGradient(rect.left, rect.top, rect.left, rect.bottom,
                strokeTop, strokeBottom, Shader.TileMode.CLAMP));
        canvas.drawPath(path, strokePaint);
        strokePaint.setShader(null);
    }

    /** Стеклянная панель для шапки меню и произвольных карточек. */
    public static void drawCard(Canvas canvas, RectF rect, float radius) {
        if (!enabled()) {
            return;
        }
        drawSectionBackground(canvas, rect, radius, radius, 1f);
    }

    /** Круглая подложка под иконку строки. */
    public static Drawable iconBackground() {
        final int accent = accent();
        final android.graphics.drawable.GradientDrawable d =
                new android.graphics.drawable.GradientDrawable();
        d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        d.setColors(new int[]{
                Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent)),
                Color.argb(18, 255, 255, 255)
        });
        d.setOrientation(android.graphics.drawable.GradientDrawable.Orientation.TL_BR);
        d.setStroke(Math.max(1, dp(1)), Color.argb(80, 255, 255, 255));
        return d;
    }

    /** Фон всех экранов на UniversalFragment. */
    public static class Backdrop extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        @Override
        public void draw(@NonNull Canvas canvas) {
            final Rect b = getBounds();
            if (b.isEmpty()) {
                return;
            }
            if (!enabled()) {
                canvas.drawColor(Theme.getColor(Theme.key_windowBackgroundGray));
                return;
            }
            final boolean dark = Theme.isCurrentThemeDark();
            final int[] colors = dark
                    ? new int[]{0xFF0A1026, 0xFF121A3A, 0xFF181131}
                    : new int[]{0xFFE9F1FF, 0xFFF4F2FF, 0xFFE8F8FB};
            paint.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom, colors,
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);

            final int accent = accent();
            final int second = accent2();
            final float w = b.width(), h = Math.max(1, b.height());
            paint.setShader(new RadialGradient(b.left + w * 0.88f, b.top + h * 0.10f, w * 0.85f,
                    new int[]{Color.argb(dark ? 84 : 62, Color.red(accent), Color.green(accent), Color.blue(accent)), 0x00000000},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
            paint.setShader(new RadialGradient(b.left + w * 0.05f, b.top + h * 0.72f, w * 0.95f,
                    new int[]{Color.argb(dark ? 66 : 52, Color.red(second), Color.green(second), Color.blue(second)), 0x00000000},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);

            // Третье мягкое пятно снизу, чтобы фон не выглядел плоской заливкой.
            paint.setShader(new RadialGradient(b.left + w * 0.55f, b.top + h * 1.02f, w * 0.85f,
                    new int[]{Color.argb(dark ? 52 : 40, Color.red(accent), Color.green(accent), Color.blue(accent)), 0x00000000},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
            paint.setShader(null);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Перерисовать все открытые экраны после смены оформления. */
    public static void notifyChanged() {
        try {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, false, false);
        } catch (Throwable ignored) {
        }
    }
}
