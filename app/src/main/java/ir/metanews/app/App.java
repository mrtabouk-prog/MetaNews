package ir.metanews.app;

import android.app.Application;
import com.adivery.sdk.Adivery;

public class App extends Application {
    // این دو شناسه را از پنل ادیوری بگیرید. تا وقتی خالی باشند تبلیغی نمایش داده نمی‌شود.
    static final String APP_ID = "4a156198-27f9-4c3a-96d0-a784252128b3";
    static final String BANNER_ID = "";

    static boolean adsEnabled() { return !APP_ID.isEmpty() && !BANNER_ID.isEmpty(); }

    @Override
    public void onCreate() {
        super.onCreate();
        if (adsEnabled()) Adivery.configure(this, APP_ID);
    }
}
