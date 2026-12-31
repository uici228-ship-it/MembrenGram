package org.telegram.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MGram;
import org.telegram.ui.ActionBar.Theme;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Настройки MGram в виде карточек, как на iPhone. */
public class MGramActivity extends Activity {
    private static final int BANNER = 1, PLUGIN = 2;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int p = AndroidUtilities.dp(16);
        list.setPadding(p, p, p, p);
        scroll.addView(list);
        setContentView(scroll);
        build();
    }

    private void build() {
        list.removeAllViews();
        row("Форма аватарки в профиле", v -> new AlertDialog.Builder(this)
                .setItems(new String[]{"Круг", "Скруглённый квадрат", "Квадрат"}, (d, i) -> MGram.prefs().edit().putInt("avatar_shape", i).apply())
                .show());
        row("Выбрать баннер профиля", v -> pick("image/*", BANNER));
        row("Убрать баннер", v -> {
            MGram.bannerFile().delete();
            toast("Баннер убран");
        });
        row("Добавить плагин (.json)", v -> pick("*/*", PLUGIN));
        File[] plugins = MGram.pluginDir().listFiles();
        if (plugins != null) {
            for (File f : plugins) {
                row("Удалить плагин: " + f.getName(), v -> {
                    f.delete();
                    build();
                });
            }
        }
    }

    private void row(String title, View.OnClickListener click) {
        TextView view = new TextView(this);
        view.setText(title);
        view.setTextSize(17);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        view.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(14));
        GradientDrawable card = new GradientDrawable();
        card.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        card.setCornerRadius(AndroidUtilities.dp(14));
        view.setBackground(card);
        view.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = AndroidUtilities.dp(10);
        list.addView(view, lp);
    }

    private void pick(String type, int code) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(type);
        startActivityForResult(intent, code);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        try (InputStream in = getContentResolver().openInputStream(data.getData())) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) {
                bytes.write(buffer, 0, n);
                if (bytes.size() > 15_000_000) throw new IllegalStateException("too big");
            }
            File target = MGram.bannerFile();
            if (code == PLUGIN) {
                JSONObject json = new JSONObject(bytes.toString("UTF-8"));
                String name = json.getString("name").replaceAll("[^\\p{L}\\p{N} _-]", "");
                target = new File(MGram.pluginDir(), name + ".json");
            }
            try (FileOutputStream out = new FileOutputStream(target)) {
                bytes.writeTo(out);
            }
            toast("Готово");
            build();
        } catch (Exception e) {
            toast("Не получилось прочитать файл");
        }
    }
}
