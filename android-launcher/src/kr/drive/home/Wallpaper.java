package kr.drive.home;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Wallpaper {
    final String id, title, image;
    final List<Wallpaper> children = new ArrayList<Wallpaper>();
    final boolean folder;

    private Wallpaper(String id, String title, String image, boolean folder) {
        this.id = id;
        this.title = title;
        this.image = image;
        this.folder = folder;
    }

    private static final class Catalog {
        final Map<String, Wallpaper> entries = new LinkedHashMap<String, Wallpaper>();
        final Wallpaper defaults;
        final Wallpaper root = new Wallpaper("root", "배경화면 변경", "", true);
        String first = "horizon";

        Catalog(Context context) throws IOException, JSONException {
            StringBuilder json = new StringBuilder();
            BufferedReader reader = new BufferedReader(new InputStreamReader(context.getAssets().open("wallpapers.json"), "UTF-8"));
            try {
                String line;
                while ((line = reader.readLine()) != null) json.append(line);
            } finally { reader.close(); }
            JSONObject data = new JSONObject(json.toString());
            defaults = read(data.getJSONObject("defaults"));
            root.children.add(defaults);
            JSONArray brands = data.getJSONArray("brands");
            List<Wallpaper> brandFolders = new ArrayList<Wallpaper>();
            for (int i = 0; i < brands.length(); i++) brandFolders.add(read(brands.getJSONObject(i)));
            String[] seed = vehicleSelection(data);
            Wallpaper model = entries.get(seed[0]);
            Wallpaper mine = new Wallpaper("mine", "내 차량", model == null ? "" : model.image, true);
            if (model != null) {
                mine.children.addAll(model.children);
                if (entries.containsKey(seed[1])) first = seed[1];
            }
            root.children.add(mine);
            if (data.getBoolean("showBrands")) root.children.addAll(brandFolders);
        }

        private Wallpaper read(JSONObject data) throws JSONException {
            JSONArray options = data.optJSONArray("children");
            Wallpaper node = new Wallpaper(data.getString("id"), data.getString("title"),
                    data.optString("image", ""), options != null);
            if (entries.put(node.id, node) != null) throw new JSONException("Duplicate wallpaper ID " + node.id);
            if (options != null) for (int i = 0; i < options.length(); i++) node.children.add(read(options.getJSONObject(i)));
            return node;
        }
    }

    private static Catalog catalog;
    private static Catalog catalog(Context context) {
        if (catalog == null) {
            try { catalog = new Catalog(context); }
            catch (Exception invalid) { throw new IllegalStateException("Invalid wallpaper catalog", invalid); }
        }
        return catalog;
    }

    static Wallpaper root(Context context) { return catalog(context).root; }

    static Wallpaper selected(Context context) {
        Catalog data = catalog(context);
        Wallpaper saved = data.entries.get(settings(context).getString("wallpaper", data.first));
        return saved != null && !saved.folder ? saved : data.entries.get("horizon");
    }

    int drawable(Context context, boolean thumbnail) {
        if (image.length() == 0) return 0;
        return context.getResources().getIdentifier("wallpaper_" + image.replace('-', '_') +
                (thumbnail ? "_thumb" : ""), "drawable", context.getPackageName());
    }

    boolean save(Context context) {
        return !folder && settings(context).edit().putString("wallpaper", id).commit();
    }
    private static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("home_ui", Context.MODE_PRIVATE);
    }
    private static String[] vehicleSelection(JSONObject data) {
        return new String[]{"k5_dl3", "horizon"};
    }
}
