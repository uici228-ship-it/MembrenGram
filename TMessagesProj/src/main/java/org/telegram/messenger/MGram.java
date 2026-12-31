package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;

import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.io.RandomAccessFile;
import java.util.Iterator;

/** MGram: вид аватарки, баннер профиля и плагины. Всё хранится на телефоне. */
public final class MGram {
    private static Bitmap banner;
    private static long bannerStamp;

    private static Context ctx() { return ApplicationLoader.applicationContext; }

    public static SharedPreferences prefs() { return ctx().getSharedPreferences("mgram", Context.MODE_PRIVATE); }

    public static int avatarRadiusDp() {
        int shape = prefs().getInt("avatar_shape", 0);
        return shape == 1 ? 28 : shape == 2 ? 10 : 50;
    }

    public static File bannerFile() { return new File(ctx().getFilesDir(), "mgram_banner"); }

    public static boolean hasBanner() { return bannerFile().exists(); }

    /** Сбросить закэшированную картинку: файл баннера поменяли или убрали. */
    public static void invalidateBanner() { banner = null; bannerStamp = 0; }

    public static void drawBanner(Canvas canvas, int width, int height) {
        File f = bannerFile();
        if (!f.exists() || width <= 0 || height <= 0) return;
        if (banner == null || bannerStamp != f.lastModified()) {
            bannerStamp = f.lastModified();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getPath(), o);
            o.inSampleSize = Math.max(1, o.outWidth / 1080);
            o.inJustDecodeBounds = false;
            banner = BitmapFactory.decodeFile(f.getPath(), o);
        }
        if (banner == null) return;
        float scale = Math.max(width / (float) banner.getWidth(), height / (float) banner.getHeight());
        Matrix m = new Matrix();
        m.setScale(scale, scale);
        m.postTranslate((width - banner.getWidth() * scale) / 2f, (height - banner.getHeight() * scale) / 2f);
        canvas.save();
        canvas.clipRect(0, 0, width, height);
        canvas.drawBitmap(banner, m, new Paint(Paint.FILTER_BITMAP_FLAG));
        canvas.drawColor(0x22000000);
        canvas.restore();
    }

    /** Обрабатывать исходящие сообщения плагинами MGram. */
    public static boolean pluginsEnabled() {
        return prefs().getBoolean("plugins_enabled", true);
    }

    public static void setPluginsEnabled(boolean on) {
        prefs().edit().putBoolean("plugins_enabled", on).apply();
    }

    public static boolean pluginOn(File f) {
        return prefs().getBoolean("plugin_on_" + f.getName(), true);
    }

    public static void setPluginOn(File f, boolean on) {
        prefs().edit().putBoolean("plugin_on_" + f.getName(), on).apply();
    }

    /** «Остынь»: предупреждать перед отправкой написанного на эмоциях. */
    public static boolean coolDownEnabled() {
        return prefs().getBoolean("cooldown_enabled", true);
    }

    public static void setCoolDownEnabled(boolean on) {
        prefs().edit().putBoolean("cooldown_enabled", on).apply();
    }

    public static File pluginDir() {
        File d = new File(ctx().getFilesDir(), "mgram_plugins");
        d.mkdirs();
        return d;
    }

    /** Плагин: {"name":"...","replace":{"что":"на что"},"suffix":"..."} */
    public static String applyPlugins(String text) {
        if (!pluginsEnabled()) return text;
        File[] files = pluginDir().listFiles();
        if (files == null || text.isEmpty() || text.startsWith("/")) return text;
        java.util.Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        String result = text;
        for (File f : files) {
            if (!pluginOn(f)) continue;
            try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
                byte[] data = new byte[(int) in.length()];
                in.readFully(data);
                JSONObject json = new JSONObject(new String(data, StandardCharsets.UTF_8));
                JSONObject replace = json.optJSONObject("replace");
                if (replace != null) {
                    for (Iterator<String> it = replace.keys(); it.hasNext(); ) {
                        String key = it.next();
                        if (!key.isEmpty()) result = result.replace(key, replace.getString(key));
                    }
                }
                result += json.optString("suffix", "");
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return result;
    }
}
