package kr.drive.home;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;

/** Receives the same incremental track updates as the Gen5W phone audio widgets. */
final class NowPlayingFeed {
    interface Listener { void onNowPlaying(String line); }

    private static final String CARPLAY = "com.hkmc.dipoaudio.widgetupdate";
    private static final String ANDROID_AUTO = "com.hkmc.gpmaudio.widgetupdate";
    private static final String BLUETOOTH = "com.hkmc.audio.btaudio.widgetupdate";
    private static final String MODE_CHANGED = "com.hkmc.intent.action.MODE_CHANGED";
    private static final String REQUEST = "com.hkmc.request.widgetupdate";
    private final Context context;
    private final Listener listener;
    private boolean started;
    private String phoneMode = "", phoneName = "";
    // Null means we have not received the active audio mode since (re)connecting.
    private String activeAudio;
    private String trackSource = "", title = "", artist = "", shown = "";
    private Boolean playing;

    NowPlayingFeed(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    void setPhone(String mode, String name) {
        if (mode.equals(phoneMode) && name.equals(phoneName)) return;
        phoneMode = mode;
        phoneName = name;
        activeAudio = null;
        clearTrack();
        if (started && !mode.isEmpty()) requestSnapshot();
    }

    void start() {
        if (started) return;
        IntentFilter filter = new IntentFilter(CARPLAY);
        filter.addAction(ANDROID_AUTO);
        filter.addAction(BLUETOOTH);
        filter.addAction(MODE_CHANGED);
        context.registerReceiver(receiver, filter);
        started = true;
        requestSnapshot();
    }

    void stop() {
        if (started) context.unregisterReceiver(receiver);
        started = false;
        activeAudio = null;
        clearTrack();
    }

    private void requestSnapshot() {
        // The stock home uses this broadcast on entry; producers send a widget update in reply.
        try { context.sendBroadcast(new Intent(REQUEST)); }
        catch (SecurityException unavailable) { /* firmware may only allow the stock home to request a refresh */ }
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent intent) {
            if (!started || intent == null) return;
            Bundle fields = intent.getExtras();
            if (fields == null) return;
            String action = intent.getAction();
            if (MODE_CHANGED.equals(action)) {
                Object mode = fields.get("com.hkmc.mode.EXTRA_MODE_TYPE");
                if (mode instanceof Number) changeAudioMode(((Number) mode).intValue());
            } else if (matchesPhone(action) && (activeAudio == null || activeAudio.equals(action))) {
                update(action, fields);
            }
        }
    };

    private boolean matchesPhone(String action) {
        if ("연결 방식 선택".equals(phoneMode)) return CARPLAY.equals(action) || ANDROID_AUTO.equals(action);
        return (CARPLAY.equals(action) && "Apple CarPlay".equals(phoneMode))
            || (ANDROID_AUTO.equals(action) && "Android Auto".equals(phoneMode))
            || (BLUETOOTH.equals(action) && "Bluetooth".equals(phoneMode));
    }

    private void changeAudioMode(int mode) {
        String next;
        switch (mode) {
            case 0x73: next = CARPLAY; break;
            case 0x74: next = ANDROID_AUTO; break;
            case 0x36: next = BLUETOOTH; break;
            default: next = ""; break;
        }
        if (next.equals(activeAudio)) return;
        activeAudio = next;
        if (!next.equals(trackSource)) clearTrack();
        if (matchesPhone(next)) requestSnapshot();
    }

    private void update(String source, Bundle fields) {
        if (Boolean.TRUE.equals(flag(fields.get("invisible"))) || Boolean.FALSE.equals(flag(fields.get("valid_media")))) {
            if (source.equals(trackSource)) clearTrack();
            return;
        }
        if (!fields.containsKey("filename") && !fields.containsKey("artist_name") && !fields.containsKey("playstate")) return;
        if (!source.equals(trackSource)) {
            clearTrack();
            trackSource = source;
        }
        if (fields.containsKey("filename")) {
            String next = label(fields.get("filename"));
            if (!title.isEmpty() && !title.equals(next)) artist = "";
            title = next;
        }
        if (fields.containsKey("artist_name")) artist = label(fields.get("artist_name"));
        Boolean state = flag(fields.get("playstate"));
        if (state != null) playing = state;
        String line = "";
        if (Boolean.TRUE.equals(playing) && !title.isEmpty()) {
            line = "♪ " + title;
            if (!artist.isEmpty()) line += " · " + artist;
        }
        publish(line);
    }

    private void clearTrack() {
        trackSource = title = artist = "";
        playing = null;
        publish("");
    }

    private void publish(String line) {
        if (!line.equals(shown)) {
            shown = line;
            listener.onNowPlaying(line);
        }
    }

    private static String label(Object field) {
        if (!(field instanceof CharSequence)) return "";
        return field.toString().replace('\n', ' ').replace('\r', ' ').trim();
    }

    // Widget payloads can carry Boolean, integer or string flags. -1 means unchanged.
    private static Boolean flag(Object field) {
        if (field == null) return null;
        String value = field.toString();
        if ("1".equals(value) || "true".equalsIgnoreCase(value)) return true;
        if ("0".equals(value) || "false".equalsIgnoreCase(value)) return false;
        return null;
    }
}
