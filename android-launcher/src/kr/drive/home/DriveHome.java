package kr.drive.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;

import android.graphics.PixelFormat;

import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.text.TextUtils;

import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class DriveHome extends Activity {
    private final Handler handler = new Handler();
    private CarServices car;
    private WeatherFeed feed;
    private NowPlayingFeed nowPlaying;
    private boolean visible;
    private DriveFace face;
    private PhoneLink links;
    private ProfileName profile;
    private ApStatus ap;
    private long weatherReceived;
    private final Runnable tick = new Runnable() {
        public void run() { showClock(); handler.postDelayed(this, 60000L - System.currentTimeMillis() % 60000L); }
    };
    private final Runnable request = new Runnable() {
        public void run() {
            if (SystemClock.elapsedRealtime() - weatherReceived >= 30 * 60 * 1000L) showWeather(new WeatherFeed.Report());
            feed.request();
            handler.postDelayed(this, 10 * 60 * 1000L);
        }
    };
    private final BroadcastReceiver changes = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { car.status(i); showProjection(); }
    };

    private final BroadcastReceiver managerChanges = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent.getData() != null && CarServices.NEMESIS.equals(intent.getData().getSchemeSpecificPart()))
                face.nemesisIcon(car.nemesisIcon());
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        car = new CarServices(this);
        StartupNotice.sync(this);
        getWindow().setFormat(PixelFormat.RGBA_8888);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        final Runnable nemesis = new Runnable() { public void run() {
            try { car.startNemesis(); }
            catch (ActivityNotFoundException e) { toast("네메시스 매니저를 찾을 수 없습니다."); }
            catch (SecurityException e) { toast("네메시스 매니저를 열 수 없습니다."); }
        }};
        face = new DriveFace(this, new Runnable() { public void run() { showClock(); } },
                new Runnable() { public void run() { enterProjection(); } },
                new Runnable() { public void run() { showApProblems(nemesis); } },
                new Runnable() { public void run() { ap.refresh(); } },
                nemesis,
                new Runnable() { public void run() {
                    try { car.startStock(); } catch (RuntimeException e) { toast("5W 기본 홈을 열 수 없습니다."); }
                }});
        ap = new ApStatus(this, new Runnable() { public void run() { face.apStatus(ap.state()); } });
        face.apStatus(ap.state());
        profile = new ProfileName(this,new Runnable() { public void run() { showClock(); } });
        links = new PhoneLink(this,new Runnable() { public void run() { showProjection(); } });
        nowPlaying = new NowPlayingFeed(this, new NowPlayingFeed.Listener() {
            public void onNowPlaying(String line) { face.nowPlaying(line); }
        });
        showWeather(new WeatherFeed.Report());
        feed = new WeatherFeed(this, new WeatherFeed.Listener() {
            public void onReport(WeatherFeed.Report report) {
                weatherReceived = SystemClock.elapsedRealtime();
                showWeather(report);
            }
        });
    }

    private void showClock() {
        Calendar now = Calendar.getInstance(); Date d = now.getTime();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        boolean use24Hour = ClockFormat.is24Hour(this);
        face.clock(Briefing.greeting(hour, now.get(Calendar.DAY_OF_YEAR)),profile.current(),
                ClockFormat.time(hour,now.get(Calendar.MINUTE),use24Hour),ClockFormat.period(hour,use24Hour),
                new SimpleDateFormat("M월 d일 EEEE",Locale.KOREA).format(d));
    }

    private void showWeather(WeatherFeed.Report r) {
        face.weather(r,Briefing.message(r.condition,r.tempC));
    }

    private void showProjection() {
        PhoneState phone = car.phone(links);
        renderPhone(phone.caption,phone.mode);
        nowPlaying.setPhone(phone.mode, phone.caption);
    }
    void renderPhone(String deviceName, String platform) {
        face.phone(deviceName,platform);
    }
    private void enterProjection() {
        PhoneState phone = car.phone(links);
        if (phone.choose) {
            TextView title = new TextView(this);
            title.setText("폰 프로젝션"); title.setTypeface(face.korean); title.setTextSize(24);
            title.setPadding(20,16,20,12);
            new AlertDialog.Builder(this).setCustomTitle(title).setItems(new String[]{"Apple CarPlay","Android Auto"},
                    new DialogInterface.OnClickListener() { public void onClick(DialogInterface d,int item) { enter(item == 1); } }).show();
        } else enter("Android Auto".equals(phone.mode));
    }
    /** The AP icon's tap: the Wi-Fi status, cut down to what is not right. */
    private void showApProblems(final Runnable nemesis) {
        List<String> lines = ApStatus.problems(ap.report(), ApStatus.carplayLinks());
        TextView title = new TextView(this);
        title.setText(ApStatus.stockSource(this) ? "내장 Wi-Fi 상태" : "무선랜카드 Wi-Fi 상태"); title.setTypeface(face.korean); title.setTextSize(24);
        title.setPadding(20,16,20,12);
        TextView body = new TextView(this);
        body.setText(lines.isEmpty() ? ApStatus.ok(ap.report()) : TextUtils.join("\n", lines));
        body.setTypeface(face.korean); body.setTextSize(20); body.setLineSpacing(0, 1.25f);
        body.setPadding(24,8,24,8);
        AlertDialog.Builder dialog = new AlertDialog.Builder(this).setCustomTitle(title).setView(body)
                .setPositiveButton("닫기", null);
        if (!lines.isEmpty()) dialog.setNeutralButton("네메시스", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int which) { nemesis.run(); }
        });
        dialog.show();
    }
    private void enter(boolean aa) {
        try { car.startPhone(aa); } catch (Exception e) { toast("폰 프로젝션 화면을 열 수 없습니다."); }
    }
    private void toast(String message) {
        Toast t = Toast.makeText(this,message,Toast.LENGTH_SHORT);
        TextView text = (TextView)t.getView().findViewById(android.R.id.message);
        if (text != null) text.setTypeface(face.korean);
        t.show();
    }
    @Override protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter("com.hkmc.intent.action.MEDIA_MODE_AVAILABLE");
        f.addAction(CarServices.STATUS);
        registerReceiver(changes, f);
        IntentFilter packages = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        packages.addAction(Intent.ACTION_PACKAGE_REMOVED);
        packages.addAction(Intent.ACTION_PACKAGE_REPLACED);
        packages.addAction(Intent.ACTION_PACKAGE_CHANGED);
        packages.addDataScheme("package");
        registerReceiver(managerChanges,packages);
        visible = true; face.nemesisIcon(car.nemesisIcon()); links.start();
        ap.start(); profile.start(); tick.run(); showProjection();
        nowPlaying.start();
        if (SystemClock.elapsedRealtime() - weatherReceived >= 30 * 60 * 1000L) showWeather(new WeatherFeed.Report());
        feed.start(); handler.postDelayed(request, 10 * 60 * 1000L);
    }
    @Override protected void onStop() {
        if (visible) {
            unregisterReceiver(changes);
            unregisterReceiver(managerChanges);
        }
        nowPlaying.stop();
        visible = false; ap.stop(); profile.stop(); links.stop(); car.activePackage = "";
        feed.stop(); handler.removeCallbacksAndMessages(null);
        super.onStop();
    }
}
