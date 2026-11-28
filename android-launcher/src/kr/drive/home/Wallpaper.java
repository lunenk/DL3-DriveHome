package kr.drive.home;

import android.content.Context;
import android.content.SharedPreferences;

enum Wallpaper {
    HORIZON("horizon", "블루 호라이즌"),
    BRONZE("bronze-silk", "브론즈 실크"),
    MOON("moonlit-ridge", "달빛 산맥"),
    FOREST("forest-glass", "포레스트 글라스");

    final String id, title;

    Wallpaper(String id,String title) { this.id = id; this.title = title; }

    static Wallpaper selected(Context context) {
        String saved = settings(context).getString("wallpaper",HORIZON.id);
        for (Wallpaper wallpaper : values()) if (wallpaper.id.equals(saved)) return wallpaper;
        return HORIZON;
    }

    int drawable(Context context,boolean thumbnail) {
        String name = "wallpaper_" + id.replace('-','_') + (thumbnail ? "_thumb" : "");
        return context.getResources().getIdentifier(name,"drawable",context.getPackageName());
    }

    boolean save(Context context) {
        return settings(context).edit().putString("wallpaper",id).commit();
    }

    private static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("home_ui",Context.MODE_PRIVATE);
    }
}
