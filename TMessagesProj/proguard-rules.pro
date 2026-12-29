-keep public class com.google.android.gms.* { public *; }
-keepnames @com.google.android.gms.common.annotation.KeepName class *
-keepclassmembernames class * {
    @com.google.android.gms.common.annotation.KeepName *;
}

-keep @interface androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * { @androidx.annotation.Keep *; }

-keep class org.webrtc.* { *; }
-keep class org.webrtc.audio.* { *; }
-keep class org.webrtc.voiceengine.* { *; }
-keep class org.telegram.messenger.* { *; }
-keep class org.telegram.messenger.camera.* { *; }
-keep class org.telegram.messenger.secretmedia.* { *; }
-keep class org.telegram.messenger.support.* { *; }
-keep class org.telegram.messenger.support.* { *; }
-keep class org.telegram.messenger.time.* { *; }
-keep class org.telegram.messenger.video.* { *; }
-keep class org.telegram.messenger.voip.* { *; }
-keep class org.telegram.SQLite.** { *; }
-keep class org.telegram.tgnet.ConnectionsManager { *; }
-keep class org.telegram.tgnet.NativeByteBuffer { *; }
-keep class org.telegram.tgnet.RequestTimeDelegate { *; }
-keep class org.telegram.tgnet.RequestDelegate { *; }
-keep class org.telegram.ui.Stories.recorder.FfmpegAudioWaveformLoader { *; }
-keep class androidx.mediarouter.app.MediaRouteButton { *; }
-keepclassmembers class ** {
    @android.webkit.JavascriptInterface <methods>;
}

-keep class org.telegram.utils.code.highlight.PrismaHighlighter {
    private static native <methods>;
}

# https://developers.google.com/ml-kit/known-issues#android_issues
-keep class com.google.mlkit.nl.languageid.internal.LanguageIdentificationJni { *; }

# Huawei Services
-keep class com.huawei.hianalytics.**{ *; }
-keep class com.huawei.updatesdk.**{ *; }
-keep class com.huawei.hms.**{ *; }

# Don't warn about checkerframework and Kotlin annotations
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**

-keep class io.nano.tex.** {*;}

-keep class org.telegram.tgnet.** { *; }

# JLatexMath: macro/atom classes are loaded reflectively by Class.forName
-keep class org.scilab.forge.jlatexmath.** { *; }
-keep class ru.noties.jlatexmath.** { *; }
-dontwarn org.scilab.forge.jlatexmath.**

# Плагины. Эти два класса зовут по имени: MargeletPython — из библиотеки,
# где движка питона нет, а MargeletPluginHost — из самого питона. Для
# сжимателя оба выглядят никому не нужными, и без этого он их выкинет.
-keep class org.telegram.margelet.MargeletPython { *; }
-keep class org.telegram.margelet.MargeletPluginHost { *; }
# Питон зовёт эти методы по имени: сокращатель о таких вызовах не знает и
# переименовал бы их, а узнали бы мы об этом только в собранной сборке.
-keep class org.telegram.margelet.MargeletHooks { *; }
-keep class org.telegram.margelet.MargeletHooks$Button { *; }
# Плагин реализует этот интерфейс из питона, то есть по имени. В этой сборке
# он уцелел и без правила — проверено в собранном APK, — но держаться на
# везении такие вещи не должны.
-keep interface org.telegram.margelet.MargeletHooks$FetchCallback { *; }
# Плагины под Xposed зовут эти классы и методы по имени, из питона. Для
# сокращателя они выглядят никому не нужными — он и переименует, и выкинет.
-keep class de.robv.android.xposed.** { *; }
-keep class top.canyie.pine.** { *; }
-keep class org.telegram.margelet.MargeletHookEngine { *; }
# Интерфейс обработчика хуков: питон подставляет под него свой объект
# по имени. Переименует R8 его методы — плагин соберётся, поставится
# и не сработает, ровно как было с абстрактным классом.
-keep interface org.telegram.margelet.MargeletHookCall { *; }
# Выбор файла: питон подставляет свой объект под этот интерфейс
# по имени, а сам класс зовёт как jclass. Переименует R8 —
# плагин соберётся, поставится и не сработает.
-keep class org.telegram.margelet.MargeletFiles { *; }
-keep interface org.telegram.margelet.MargeletFiles$Picked { *; }
-dontwarn top.canyie.pine.**
# Свой прокси и перевод плагинов экстеры: плагинам полезно видеть их как есть
# (включён ли прокси, на каком порту), а R8 выкинул бы всё, что не зовёт джава.
-keep class org.telegram.margelet.MargeletProxy { *; }
-keep class org.telegram.margelet.MargeletSocket { *; }
-keep class org.telegram.margelet.MargeletObfuscation { *; }
-keep class org.telegram.margelet.MargeletObfuscation$* { *; }
-keep class org.telegram.margelet.MargeletExtera { *; }
-keep class org.telegram.margelet.MargeletExtera$* { *; }
-keep class com.chaquo.python.** { *; }
-dontwarn com.chaquo.python.**

# Use -keep to explicitly keep any other classes shrinking would remove
# Телеграм с 13.1 включил оптимизацию и переименование. Нам их выключать
# обратно: плагины — и наши, и переведённые из exteraGram — достают классы
# телеграма по именам через jclass, и переименованный класс плагин не найдёт,
# а сборка об этом не скажет ни слова.
-dontoptimize
-dontobfuscate

# exteraGram plugins load their own dex against these: nothing in them may be renamed or dropped
-keep class kotlin.** { *; }
-keep class com.exteragram.** { *; }
-dontwarn kotlin.**

# плагины экстеры: MVEL в фильтрах хуков и dexmaker для наследования классов из питона
-keep class org.mvel2.** { *; }
-dontwarn org.mvel2.**
-keep class com.android.dx.** { *; }
-dontwarn com.android.dx.**
-dontwarn java.beans.**
-dontwarn javax.**

# музыка: питон зовут по имени через отражение
-keep class org.telegram.margelet.MargyRomajiPython { *; }
-keep class org.telegram.margelet.MargyMusicPython { *; }

# Плагины exteraGram зовут эти классы телеграма из своего dex и питона.
# Наш код зовёт не всё, и R8 вырезал бы «лишнее», а у плагина был бы краш.
-keep class org.telegram.ui.Components.UItem { *; }
-keep class org.telegram.ui.Components.UItem$* { *; }
-keep class org.telegram.ui.Components.UniversalAdapter { *; }
-keep class org.telegram.ui.Components.UniversalRecyclerView { *; }
-keep class org.telegram.ui.Components.BulletinFactory { *; }
-keep class org.telegram.ui.Components.Bulletin { *; }
-keep class org.telegram.ui.Components.ItemOptions { *; }
-keep class org.telegram.ui.Components.LayoutHelper { *; }
-keep class org.telegram.ui.ActionBar.Theme { *; }
-keep class org.telegram.ui.ActionBar.AlertDialog { *; }
-keep class org.telegram.ui.ActionBar.AlertDialog$* { *; }
-keep class org.telegram.ui.ActionBar.BaseFragment { *; }
-keep class org.telegram.ui.ActionBar.ActionBar { *; }
-keep class org.telegram.ui.Cells.** { *; }
-keepclassmembers class org.telegram.ui.ChatActivity { *; }
-keepclassmembers class org.telegram.ui.ProfileActivity { *; }
-keepclassmembers class org.telegram.ui.LaunchActivity { *; }
