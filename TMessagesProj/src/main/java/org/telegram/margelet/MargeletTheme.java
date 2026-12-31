package org.telegram.margelet;

import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.Theme;

/**
 * Тема по умолчанию — тёмная с зелёным акцентом.
 *
 * Своей темы не рисую: такая уже есть в самом телеграме. «Night» — чёрная
 * основа, а зелёный берётся её же готовым акцентом (0xff4ab841). Из
 * четырнадцати акцентов ночной темы зелёных два; второй, кроме зелёного,
 * красит сообщения в фиолетовый, поэтому взят этот.
 *
 * Ставится ровно один раз, при первом запуске. Если человек потом выберет
 * другую тему, форк в этот выбор больше не лезет.
 */
public class MargeletTheme {

    /**
     * Новый акцент Membren Gram — лавандовый (id 10 в ночной теме). Раньше
     * здесь был зелёный; id 10 меняет и переключатели, и кнопки, и пузыри.
     */
    public static final int DEFAULT_ACCENT_ID = 10;

    /** Набор акцентов для меню Membren Gram: id в теме и название. */
    public static final int[] ACCENT_IDS = {10, 0, 2, 11};
    public static final int[] ACCENT_NAMES = {
            org.telegram.messenger.R.string.MargyAccentLavender,
            org.telegram.messenger.R.string.MargyAccentOcean,
            org.telegram.messenger.R.string.MargyAccentMint,
            org.telegram.messenger.R.string.MargyAccentRose
    };

    public static String accentName(int accentId) {
        for (int i = 0; i < ACCENT_IDS.length; i++) {
            if (ACCENT_IDS[i] == accentId) {
                return org.telegram.messenger.LocaleController.getString(ACCENT_NAMES[i]);
            }
        }
        return org.telegram.messenger.LocaleController.getString(ACCENT_NAMES[0]);
    }

    /** Применить выбранный акцент сразу, не дожидаясь перезапуска. */
    public static void setAccent(int accentId) {
        try {
            MargeletConfig.setAccentId(accentId);
            Theme.ThemeInfo theme = Theme.getCurrentTheme();
            if (theme == null) {
                theme = Theme.getTheme("Night");
            }
            if (theme == null) {
                return;
            }
            theme.setCurrentAccentId(accentId);
            Theme.saveThemeAccents(theme, true, false, true, false);
            Theme.applyTheme(theme);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public static void applyOnFirstLaunch() {
        try {
            if (!MargeletConfig.claimFirstLaunch()) {
                return;
            }
            Theme.ThemeInfo night = Theme.getTheme("Night");
            if (night == null) {
                return;
            }
            night.setCurrentAccentId(MargeletConfig.accentId());
            Theme.saveThemeAccents(night, true, false, true, false);
            Theme.applyTheme(night);
        } catch (Exception e) {
            // Тема — не то, ради чего стоит ронять запуск.
            FileLog.e(e);
        }
    }

    /**
     * Material You светлый днём и тёмный ночью, как телефон: дневная тема
     * светлая, ночная тёмная, переключение по системе. Делается один раз при
     * первом запуске с Material You (или когда его включают руками), дальше
     * выбор человека не трогаем.
     */
    public static void followSystemDayNight(boolean force) {
        try {
            if (!MargyYou.enabled()) {
                return;
            }
            android.content.SharedPreferences prefs = MargeletConfig.prefs();
            if (!force && prefs.getBoolean("md3_day_night", false)) {
                return;
            }
            prefs.edit().putBoolean("md3_day_night", true).apply();
            Theme.ThemeInfo night = Theme.getCurrentNightTheme();
            if (night == null || !night.isDark()) {
                night = Theme.getTheme("Night");
            }
            if (night != null) {
                Theme.setCurrentNightTheme(night);
            }
            Theme.ThemeInfo day = Theme.getCurrentTheme();
            if (day == null || day.isDark()) {
                Theme.ThemeInfo blue = Theme.getTheme("Blue");
                if (blue != null) {
                    Theme.applyTheme(blue, false);
                }
            }
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_SYSTEM;
            Theme.saveAutoNightThemeConfig();
            Theme.checkAutoNightThemeConditions(true);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
