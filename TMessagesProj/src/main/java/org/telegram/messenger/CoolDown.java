package org.telegram.messenger;

/** Membren Gram «Остынь»: замечает сообщения, отправляемые на эмоциях. Всё считается на телефоне. */
public final class CoolDown {
    public static boolean looksHeated(CharSequence text) {
        if (text == null) return false;
        String s = text.toString().trim();
        if (s.contains("!!!") || s.contains("???")) return true;
        int letters = 0, upper = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetter(c)) {
                letters++;
                if (Character.isUpperCase(c)) upper++;
            }
        }
        return letters >= 8 && upper * 10 >= letters * 7;
    }
}
