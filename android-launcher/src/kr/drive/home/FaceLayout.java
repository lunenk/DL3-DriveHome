package kr.drive.home;

import android.content.Context;
import android.graphics.Color;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Reference coordinates and text styles exported alongside the shared landscape at 1280 × 456. */
final class FaceLayout {
    static final class Box {
        final float x, y, w, h, fontSize, spacing, lineHeight;
        final int color, weight;
        Box(JSONObject spec) throws JSONException {
            x = (float)spec.getDouble("x"); y = (float)spec.getDouble("y");
            w = (float)spec.getDouble("w"); h = (float)spec.getDouble("h");
            fontSize = pixels(spec.optString("size","16px"));
            lineHeight = pixels(spec.optString("lineHeight","normal"));
            spacing = pixels(spec.optString("letterSpacing","normal"));
            weight = spec.optInt("weight",400);
            color = cssColor(spec.optString("color","rgb(243,245,248)"));
        }
        private static float pixels(String value) {
            return value.endsWith("px") ? Float.parseFloat(value.substring(0,value.length()-2)) : 0f;
        }
        float right() { return x + w; }
        float centerY() { return y + h / 2; }
    }

    private final JSONObject specs;

    FaceLayout(Context context) {
        int id = context.getResources().getIdentifier("face_layout","raw",context.getPackageName());
        try (InputStream in = context.getResources().openRawResource(id)) {
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = in.read(chunk)) >= 0) data.write(chunk,0,n);
            specs = new JSONObject(data.toString("UTF-8"));
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("Invalid packaged face_layout.json",e);
        }
    }

    private static int cssColor(String css) {
        String[] rgb = css.substring(css.indexOf('(') + 1,css.indexOf(')')).split(",");
        return Color.rgb(Integer.parseInt(rgb[0].trim()),Integer.parseInt(rgb[1].trim()),
                Integer.parseInt(rgb[2].trim()));
    }

    int apColor(String tone) {
        try { return cssColor(specs.getJSONObject("apPalette").getString(tone)); }
        catch (JSONException e) { throw new IllegalStateException("Missing AP color " + tone,e); }
    }

    int shortcutInk() {
        try {
            JSONObject ink = specs.getJSONObject("shortcutInk");
            int rgb = cssColor(ink.getString("color"));
            int alpha = Math.round(255f * (float) ink.getDouble("opacity"));
            return Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb));
        } catch (JSONException e) { throw new IllegalStateException("Missing shortcut ink", e); }
    }

    float shortcutInset() {
        try { return (float) specs.getJSONObject("shortcutInk").getDouble("inset"); }
        catch (JSONException e) { throw new IllegalStateException("Missing shortcut inset", e); }
    }

    Box withoutProfile(String key) {
        try { return new Box(specs.getJSONObject("emptyProfile").getJSONObject(key)); }
        catch (JSONException e) { throw new IllegalStateException("Missing empty profile layout " + key,e); }
    }

    Box box(String key) {
        try { return new Box(specs.getJSONObject(key)); }
        catch (JSONException e) { throw new IllegalStateException("Missing layout entry " + key,e); }
    }
}
