package org.telegram.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;
import org.telegram.margelet.GlassStyle;
import org.telegram.margelet.MargeletBanner;
import org.telegram.margelet.MargeletConfig;
import org.telegram.margelet.MargeletPlane3D;
import org.telegram.margelet.MargeletTheme;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MGram;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Switch;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * MGram: профиль, оформление, фишки и плагины.
 *
 * Экран собран на том же жидком стекле, что и остальные меню форка:
 * полупрозрачный градиентный фон, стеклянные карточки, круглые подложки под
 * значками и объёмная иконка сверху. Всё, что меняется, применяется сразу и
 * сохраняется на телефоне.
 */
public class MGramActivity extends Activity {
    private static final int REQ_BANNER = 1;
    private static final int REQ_PLUGIN = 2;

    private LinearLayout list;
    private MargeletPlane3D heroPlane;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getWindow() != null) {
            getWindow().setStatusBarColor(Color.TRANSPARENT);
        }
        final FrameLayout root = new FrameLayout(this);
        root.setBackground(new GlassStyle.Backdrop());

        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        final int pad = dp(16);
        list.setPadding(pad, dp(10) + Math.max(0, AndroidUtilities.statusBarHeight), pad, dp(28));
        scroll.addView(list, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        build();
    }

    private static int dp(int value) {
        return AndroidUtilities.dp(value);
    }

    private static String s(int res) {
        return LocaleController.getString(res);
    }

    private void rebuild() {
        build();
    }

    private void build() {
        if (list == null) {
            return;
        }
        list.removeAllViews();
        heroPlane = null;

        // Верхняя строка: круглая стеклянная кнопка «назад» и название.
        final LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        final ImageView back = new ImageView(this);
        back.setImageResource(R.drawable.margy_ic_arrow_back);
        back.setScaleType(ImageView.ScaleType.CENTER);
        back.setPadding(dp(10), dp(10), dp(10), dp(10));
        back.setBackground(GlassStyle.iconBackground());
        back.setColorFilter(new PorterDuffColorFilter(GlassStyle.textPrimary(), PorterDuff.Mode.SRC_IN));
        back.setOnClickListener(v -> finish());
        top.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));

        final TextView screenTitle = new TextView(this);
        screenTitle.setText("MGram");
        screenTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        screenTitle.setTypeface(AndroidUtilities.bold());
        screenTitle.setTextColor(GlassStyle.textPrimary());
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stlp.leftMargin = dp(12);
        top.addView(screenTitle, stlp);

        LinearLayout.LayoutParams toplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        toplp.bottomMargin = dp(12);
        list.addView(top, toplp);

        // Стеклянная шапка с вращающейся 3D-иконкой.
        list.addView(buildHero(), rowParams(dp(4)));

        // --- Профиль -----------------------------------------------------
        addSection(s(R.string.MGramProfileSection));

        final int[] shapeNames = {
                R.string.MGramAvatarCircle,
                R.string.MGramAvatarRounded,
                R.string.MGramAvatarSquare
        };
        final int shape = MGram.prefs().getInt("avatar_shape", 0);
        addRow(R.drawable.margy_ic_account_circle,
                s(R.string.MGramAvatarShape),
                s(shapeNames[Math.max(0, Math.min(2, shape))]),
                false, false, null, 0, null,
                v -> showAvatarShapeDialog());

        final boolean hasBanner = MGram.hasBanner();
        addRow(R.drawable.margy_ic_image,
                s(R.string.MGramBannerTitle),
                hasBanner ? s(R.string.MGramBannerSetShort) : s(R.string.MGramBannerNoneShort),
                false, false, null, 0, null,
                v -> pick("image/*", REQ_BANNER));

        addRow(R.drawable.margy_ic_delete,
                s(R.string.MargeletBannerRemove),
                s(R.string.MargeletBannerAbout),
                false, false, null, 0, null,
                v -> removeBanner());

        // --- Оформление --------------------------------------------------
        addSection(s(R.string.MargyGroupStyle));

        addRow(R.drawable.margy_ic_blur_on,
                s(R.string.MargyGlass),
                s(R.string.MargyGlassShort),
                true, MargeletConfig.liquidGlass(),
                (view, checked) -> {
                    MargeletConfig.setLiquidGlass(checked);
                    GlassStyle.notifyChanged();
                    rebuild();
                }, 0, null, null);

        addRow(R.drawable.margy_ic_restart_alt,
                s(R.string.MargySpin3d),
                s(R.string.MargySpin3dShort),
                true, MargeletConfig.spin3d(),
                (view, checked) -> {
                    MargeletConfig.setSpin3d(checked);
                    if (heroPlane != null) {
                        heroPlane.setAutoSpin(checked);
                    }
                }, 0, null, null);

        addRow(R.drawable.margy_ic_palette,
                s(R.string.MargyAccent),
                MargeletTheme.accentName(MargeletConfig.accentId()),
                false, false, null, 0, null,
                v -> showAccentPicker());

        // --- Возможности -------------------------------------------------
        addSection(s(R.string.MargyGroupFeatures));

        addRow(R.drawable.margy_ic_local_fire_department,
                s(R.string.MGramCoolDown),
                s(R.string.MGramCoolDownShort),
                true, MGram.coolDownEnabled(),
                (view, checked) -> MGram.setCoolDownEnabled(checked),
                0, null, null);

        addRow(R.drawable.margy_ic_extension,
                s(R.string.MGramPluginsEnabled),
                s(R.string.MGramPluginsEnabledShort),
                true, MGram.pluginsEnabled(),
                (view, checked) -> MGram.setPluginsEnabled(checked),
                0, null, null);

        addRow(R.drawable.margy_ic_egg,
                s(R.string.MargeletFreeEmoji),
                s(R.string.MargeletFreeEmojiAbout),
                true, MargeletConfig.freeEmoji(),
                (view, checked) -> MargeletConfig.setFreeEmoji(checked),
                0, null, null);

        addRow(R.drawable.margy_ic_visibility,
                s(R.string.MargyAnyScreenshots),
                s(R.string.MargyAnyScreenshotsInfo),
                true, MargeletConfig.anyScreenshots(),
                (view, checked) -> MargeletConfig.setAnyScreenshots(checked),
                0, null, null);

        addRow(R.drawable.margy_ic_delete,
                s(R.string.MargyBannerCache),
                s(R.string.MargyBannerCacheShort),
                false, false, null, 0, null,
                v -> {
                    MargeletBanner.clearCache();
                    MGram.invalidateBanner();
                    toast(s(R.string.MargyCacheCleared));
                });

        // --- Плагины -----------------------------------------------------
        addSection(s(R.string.MGramPluginsSection));

        addRow(R.drawable.margy_ic_extension,
                s(R.string.MGramAddPlugin),
                s(R.string.MGramAddPluginShort),
                false, false, null, 0, null,
                v -> pick("*/*", REQ_PLUGIN));

        final File[] files = MGram.pluginDir().listFiles();
        final List<File> plugins = new ArrayList<>();
        if (files != null) {
            for (File f : files) {
                if (f.isFile() && f.getName().endsWith(".json")) {
                    plugins.add(f);
                }
            }
        }
        plugins.sort(Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        if (plugins.isEmpty()) {
            final TextView empty = new TextView(this);
            empty.setText(s(R.string.MGramPluginsEmpty));
            empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            empty.setTextColor(GlassStyle.textSecondary());
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            elp.bottomMargin = dp(8);
            list.addView(empty, elp);
        } else {
            for (final File plugin : plugins) {
                final String readable = pluginName(plugin);
                addRow(R.drawable.margy_ic_extension,
                        readable,
                        plugin.getName(),
                        true, MGram.pluginOn(plugin),
                        (view, checked) -> MGram.setPluginOn(plugin, checked),
                        R.drawable.margy_ic_delete,
                        v -> confirmDeletePlugin(plugin, readable),
                        null);
            }
        }
    }

    private View buildHero() {
        final HeroView hero = new HeroView(this);
        hero.setWillNotDraw(false);

        heroPlane = new MargeletPlane3D(this, GlassStyle.accent());
        heroPlane.setAutoSpin(MargeletConfig.spin3d());
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(dp(132), dp(132));
        plp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        plp.topMargin = dp(12);
        hero.addView(heroPlane, plp);

        final TextView title = new TextView(this);
        title.setText("MGram");
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 24);
        title.setTypeface(AndroidUtilities.bold());
        title.setGravity(Gravity.CENTER);
        title.setTextColor(GlassStyle.textPrimary());
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        tlp.topMargin = dp(148);
        tlp.leftMargin = dp(16);
        tlp.rightMargin = dp(16);
        hero.addView(title, tlp);

        final TextView sub = new TextView(this);
        sub.setText(LocaleController.formatString(R.string.MargyHeroSub, MargeletConfig.shownVersion()));
        sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        sub.setGravity(Gravity.CENTER);
        sub.setTextColor(GlassStyle.textSecondary());
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        slp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        slp.topMargin = dp(182);
        slp.leftMargin = dp(16);
        slp.rightMargin = dp(16);
        hero.addView(sub, slp);

        final TextView tag = new TextView(this);
        tag.setText(s(R.string.MGramTagline));
        tag.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        tag.setGravity(Gravity.CENTER);
        tag.setTextColor(GlassStyle.accent());
        FrameLayout.LayoutParams glp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        glp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        glp.topMargin = dp(206);
        glp.leftMargin = dp(16);
        glp.rightMargin = dp(16);
        hero.addView(tag, glp);

        hero.setLayoutParams(rowParams(dp(4)));
        return hero;
    }

    private LinearLayout.LayoutParams rowParams(int bottomMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = bottomMargin;
        return lp;
    }

    private void addSection(String title) {
        final TextView tv = new TextView(this);
        tv.setText(title.toUpperCase());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setLetterSpacing(0.08f);
        tv.setTextColor(GlassStyle.accent());
        tv.setPadding(dp(8), dp(14), dp(8), dp(8));
        list.addView(tv);
    }

    private void addRow(int icon, CharSequence title, CharSequence subtitle,
                        boolean hasSwitch, boolean checked,
                        Switch.OnCheckedChangeListener listener,
                        int actionIcon, View.OnClickListener actionClick,
                        View.OnClickListener click) {
        final GlassRow row = new GlassRow(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(62));
        row.setPadding(dp(12), dp(10), dp(8), dp(10));

        final ImageView iconView = new ImageView(this);
        iconView.setScaleType(ImageView.ScaleType.CENTER);
        iconView.setPadding(dp(8), dp(8), dp(8), dp(8));
        iconView.setBackground(GlassStyle.iconBackground());
        iconView.setImageResource(icon);
        iconView.setColorFilter(new PorterDuffColorFilter(GlassStyle.accent(), PorterDuff.Mode.SRC_IN));
        row.addView(iconView, new LinearLayout.LayoutParams(dp(38), dp(38)));

        final LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = dp(12);
        tlp.rightMargin = dp(8);
        row.addView(texts, tlp);

        final TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
        titleView.setTypeface(AndroidUtilities.bold());
        titleView.setTextColor(GlassStyle.textPrimary());
        titleView.setSingleLine();
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(titleView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final TextView subtitleView = new TextView(this);
        subtitleView.setText(subtitle);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subtitleView.setTextColor(GlassStyle.textSecondary());
        subtitleView.setMaxLines(2);
        subtitleView.setEllipsize(TextUtils.TruncateAt.END);
        subtitleView.setLineSpacing(dp(1), 1f);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stlp.topMargin = dp(2);
        texts.addView(subtitleView, stlp);

        if (hasSwitch) {
            final Switch sw = new Switch(this);
            sw.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked,
                    Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
            sw.setFocusable(false);
            sw.setChecked(checked, false);
            if (listener != null) {
                sw.setOnCheckedChangeListener(listener);
            }
            row.addView(sw, new LinearLayout.LayoutParams(dp(50), dp(30)));
        }

        if (actionIcon != 0) {
            final ImageView action = new ImageView(this);
            action.setScaleType(ImageView.ScaleType.CENTER);
            action.setPadding(dp(8), dp(8), dp(8), dp(8));
            action.setBackground(GlassStyle.iconBackground());
            action.setImageResource(actionIcon);
            action.setColorFilter(new PorterDuffColorFilter(
                    Theme.getColor(Theme.key_text_RedBold), PorterDuff.Mode.SRC_IN));
            action.setOnClickListener(actionClick);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(36), dp(36));
            alp.leftMargin = dp(4);
            alp.rightMargin = dp(2);
            row.addView(action, alp);
        }

        if (click != null) {
            row.setOnClickListener(click);
            row.setClickable(true);
        }
        list.addView(row, rowParams(dp(8)));
    }

    private String pluginName(File f) {
        String fallback = f.getName().endsWith(".json")
                ? f.getName().substring(0, f.getName().length() - 5) : f.getName();
        try (java.io.RandomAccessFile in = new java.io.RandomAccessFile(f, "r")) {
            byte[] data = new byte[(int) Math.min(in.length(), 64 * 1024)];
            in.readFully(data);
            JSONObject json = new JSONObject(new String(data, java.nio.charset.StandardCharsets.UTF_8));
            String name = json.optString("name", "").trim();
            return name.isEmpty() ? fallback : name;
        } catch (Exception e) {
            return fallback;
        }
    }

    private void showAvatarShapeDialog() {
        final int[] names = {
                R.string.MGramAvatarCircle,
                R.string.MGramAvatarRounded,
                R.string.MGramAvatarSquare
        };
        final CharSequence[] items = new CharSequence[names.length];
        for (int i = 0; i < names.length; i++) {
            items[i] = s(names[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle(s(R.string.MGramAvatarShape))
                .setSingleChoiceItems(items, MGram.prefs().getInt("avatar_shape", 0), (d, which) -> {
                    MGram.prefs().edit().putInt("avatar_shape", which).apply();
                    d.dismiss();
                    toast(s(R.string.MGramShapePicked));
                    rebuild();
                })
                .setNegativeButton(s(R.string.Cancel), null)
                .show();
    }

    private void showAccentPicker() {
        final CharSequence[] names = new CharSequence[MargeletTheme.ACCENT_NAMES.length];
        int checked = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = s(MargeletTheme.ACCENT_NAMES[i]);
            if (MargeletTheme.ACCENT_IDS[i] == MargeletConfig.accentId()) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(s(R.string.MargyAccent))
                .setSingleChoiceItems(names, checked, (d, which) -> {
                    d.dismiss();
                    MargeletTheme.setAccent(MargeletTheme.ACCENT_IDS[which]);
                    GlassStyle.notifyChanged();
                    toast(s(R.string.MGramAccentChanged));
                    rebuild();
                })
                .setNegativeButton(s(R.string.Cancel), null)
                .show();
    }

    private void removeBanner() {
        if (!MGram.hasBanner()) {
            toast(s(R.string.MGramBannerEmpty));
            return;
        }
        if (MGram.bannerFile().delete()) {
            MGram.invalidateBanner();
            toast(s(R.string.MGramBannerGone));
            rebuild();
        }
    }

    private void confirmDeletePlugin(final File file, String name) {
        new AlertDialog.Builder(this)
                .setTitle(LocaleController.formatString(R.string.MGramPluginDelete, name))
                .setPositiveButton(s(R.string.Delete), (d, w) -> {
                    if (file.delete()) {
                        MGram.prefs().edit().remove("plugin_on_" + file.getName()).apply();
                        toast(s(R.string.MGramPluginDeleted));
                        rebuild();
                    }
                })
                .setNegativeButton(s(R.string.Cancel), null)
                .show();
    }

    private void pick(String type, int code) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(type);
        if ("image/*".equals(type)) {
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain"});
        }
        try {
            startActivityForResult(intent, code);
        } catch (Exception e) {
            toast(s(R.string.MGramBannerError));
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        try (InputStream in = getContentResolver().openInputStream(data.getData())) {
            if (in == null) {
                throw new IllegalStateException("no stream");
            }
            final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            final byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) {
                bytes.write(buffer, 0, n);
                if (bytes.size() > 20_000_000) {
                    throw new IllegalStateException("too big");
                }
            }
            if (code == REQ_PLUGIN) {
                final JSONObject json = new JSONObject(bytes.toString("UTF-8"));
                String name = json.optString("name", "").trim();
                name = name.replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
                if (name.isEmpty()) {
                    name = "plugin_" + System.currentTimeMillis();
                }
                final File target = new File(MGram.pluginDir(), name + ".json");
                try (FileOutputStream out = new FileOutputStream(target)) {
                    bytes.writeTo(out);
                }
                MGram.setPluginOn(target, true);
                toast(s(R.string.MGramPluginAdded));
            } else {
                final File target = MGram.bannerFile();
                final File tmp = new File(target.getParentFile(), "mgram_banner.tmp");
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    bytes.writeTo(out);
                }
                if (!tmp.renameTo(target)) {
                    try (FileOutputStream out = new FileOutputStream(target)) {
                        bytes.writeTo(out);
                    }
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                }
                MGram.invalidateBanner();
                toast(s(R.string.MGramBannerPicked));
            }
            rebuild();
        } catch (Exception e) {
            toast(s(code == REQ_PLUGIN ? R.string.MGramPluginBad : R.string.MGramBannerError));
        }
    }

    /** Стеклянная карточка произвольной высоты. */
    private final class GlassRow extends LinearLayout {
        private final RectF rect = new RectF();

        GlassRow(Activity context) {
            super(context);
            setWillNotDraw(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            rect.set(0, 0, getWidth(), getHeight());
            GlassStyle.drawSectionBackground(canvas, rect, dp(20), dp(20), 1f);
            super.onDraw(canvas);
        }
    }

    /** Шапка экрана: стеклянная карточка под 3D-иконкой и подписями. */
    private final class HeroView extends FrameLayout {
        private final RectF rect = new RectF();

        HeroView(Activity context) {
            super(context);
            setWillNotDraw(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            rect.set(0, 0, getWidth(), getHeight());
            GlassStyle.drawSectionBackground(canvas, rect, dp(26), dp(26), 1f);
            super.onDraw(canvas);
        }
    }
}
