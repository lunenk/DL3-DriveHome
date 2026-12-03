package kr.drive.home;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.text.Layout;
import android.text.StaticLayout;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.KeyEvent;
import android.view.ViewConfiguration;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

/** Live, accessible native controls on the shared landscape exported by render_chrome.py. */
final class DriveFace {
    private final Activity activity;
    private final FrameLayout canvas;
    private final float scale;
    private final FaceLayout design;
    final Typeface korean;
    private final Typeface semibold, digits;
    private final TextView greeting, profile, clock, period, date;
    private final TextView projectionTitle, device, protocol, temperature, weather, narration;
    private final TextView media;
    private String projectionDescription = "폰 프로젝션";
    private final View dot, projectionButton, clockTarget;
    private final ImageView weatherIcon, apGlyph, managerGlyph, wallpaperImage;
    private final WallpaperMenu menu;
    private Wallpaper selectedWallpaper;
    private final FaceLayout.Box deviceBox, modeBox, nameBox, narrativeBox, weatherBox, tempBox;
    private Boolean profileVisible;

    DriveFace(Activity activity, final Runnable refreshClock, Runnable projection, Runnable apDetails, final Runnable refreshAp, Runnable nemesis, Runnable home) {
        this.activity = activity;
        design = new FaceLayout(activity);
        korean = font("Pretendard-Regular.otf");
        semibold = font("Pretendard-SemiBold.otf");
        digits = font("Barlow-Light.ttf");
        Point size = new Point();
        activity.getWindowManager().getDefaultDisplay().getRealSize(size);
        scale = Math.min(size.x / 1280f, size.y / 456f);
        FrameLayout root = new FrameLayout(activity);
        root.setBackgroundColor(Color.rgb(10,16,32));
        selectedWallpaper = Wallpaper.selected(activity);
        wallpaperImage = new ImageView(activity);
        wallpaperImage.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        wallpaperImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        wallpaperImage.setImageResource(selectedWallpaper.drawable(activity,false));
        final int fill = FrameLayout.LayoutParams.MATCH_PARENT;
        root.addView(wallpaperImage, new FrameLayout.LayoutParams(fill, fill));
        ImageView shade = image("wallpaper_shade");
        shade.setScaleType(ImageView.ScaleType.FIT_XY);
        root.addView(shade, new FrameLayout.LayoutParams(fill, fill));

        // The wallpaper follows the measured content window. Keep interaction geometry at its design aspect.
        canvas = new FrameLayout(activity);
        canvas.setClipChildren(false);
        root.addView(canvas,new FrameLayout.LayoutParams(px(1280),px(456),Gravity.CENTER));
        activity.setContentView(root);
        ImageView scene = image("home_chrome");
        scene.setScaleType(ImageView.ScaleType.FIT_XY); place(scene,0,0,1280,456);

        greeting = label("#greeting","");
        profile = label("#profile-name","");
        clock = new DigitClock(); style(clock,box("#clock"),digits);
        clock.setSingleLine(true); place(clock,box("#clock"));
        period = label("#period",""); date = label("#date","");

        menu = new WallpaperMenu(activity,korean,semibold,scale,new WallpaperMenu.Listener() {
            public void applyClock(boolean use24Hour) {
                if (ClockFormat.save(DriveFace.this.activity,use24Hour)) {
                    refreshClock.run();
                } else {
                    Toast.makeText(DriveFace.this.activity,"시계 설정을 저장할 수 없습니다.",Toast.LENGTH_SHORT).show();
                }
            }
            public void chooseHome() { HomeChooser.ask(DriveFace.this.activity); }
            public void applyApSource(boolean stock) {
                if (ApStatus.saveStockSource(DriveFace.this.activity,stock)) {
                    refreshAp.run();
                } else {
                    Toast.makeText(DriveFace.this.activity,"Wi-Fi 표시 설정을 저장할 수 없습니다.",Toast.LENGTH_SHORT).show();
                }
            }
            public void applySafetyNotice(boolean on) {
                if (!StartupNotice.save(DriveFace.this.activity,on))
                    Toast.makeText(DriveFace.this.activity,"안전 안내 설정을 저장할 수 없습니다.",Toast.LENGTH_SHORT).show();
            }
            public void openSplitScreen(final android.app.Dialog menuDialog) {
                SplitScreen.read(DriveFace.this.activity, new SplitScreen.Callback() {
                    public void state(SplitScreen.State state, String hmgapiVersion) {
                        DriveFace.this.menu.chooseSplitScreen(state, hmgapiVersion, menuDialog);
                    }
                });
            }
            public void applySplitScreen(boolean hide) { SplitScreen.apply(DriveFace.this.activity, hide); }
            public void apply(Wallpaper chosen) {
                if (chosen.save(DriveFace.this.activity)) {
                    selectedWallpaper = chosen;
                    wallpaperImage.setImageResource(chosen.drawable(DriveFace.this.activity,false));
                } else {
                    Toast.makeText(DriveFace.this.activity,"배경화면을 저장할 수 없습니다.",Toast.LENGTH_SHORT).show();
                }
            }
        });
        clock.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        period.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        clockTarget = new ClockHoldTarget();
        clockTarget.setFocusable(true);
        clockTarget.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        clockTarget.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                menu.show(selectedWallpaper,ClockFormat.is24Hour(DriveFace.this.activity),ApStatus.stockSource(DriveFace.this.activity),
                        StartupNotice.enabled(DriveFace.this.activity));
                return true;
            }
        });
        StateListDrawable clockFocus = new StateListDrawable();
        clockFocus.addState(new int[]{android.R.attr.state_focused},highlight(0x107fa4de));
        clockTarget.setBackground(clockFocus);
        place(clockTarget,box("#clock-menu-trigger"));

        projectionTitle = label(".projection .title","폰 프로젝션");
        nameBox = box("#device-name"); modeBox = box("#connection-mode");
        deviceBox = box(".projection .action-copy");
        device = label("#device-name","");
        positionLabel(device,nameBox,nameBox.x,deviceBox.right() - nameBox.x);
        protocol = label("#connection-mode","");
        media = label("#now-playing","");
        media.setVisibility(View.GONE);
        media.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        dot = new View(activity); GradientDrawable indicator = new GradientDrawable();
        indicator.setShape(GradientDrawable.OVAL); indicator.setColor(Color.rgb(140,205,196));
        dot.setBackground(indicator);
        place(dot,modeBox.x,modeBox.centerY()-2.5f,5,5);

        tempBox = box("#temperature"); narrativeBox = box("#narration"); weatherBox = box(".weather");
        weatherIcon = image("weather_unknown"); place(weatherIcon,box("#weather-icon"));
        temperature = label("#temperature",""); temperature.setTypeface(digits);
        weather = label("#weather-label","");
        narration = label("#narration","");
        narration.setSingleLine(false); narration.setMaxLines(3); narration.setGravity(Gravity.CENTER_VERTICAL);
        narration.setEllipsize(TextUtils.TruncateAt.END);
        int lineHeight = narration.getPaint().getFontMetricsInt(null);
        narration.setLineSpacing(Math.max(0,px(narrativeBox.lineHeight)-lineHeight),1);
        projectionButton = action("폰 프로젝션 열기","#projection-button",projection);
        apGlyph = image("ap_status_glyph"); placeToolbarGlyph(apGlyph,box("#ap-glyph"));
        apGlyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        apGlyph.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        // The AP slot's 72 px column, as tall as the two buttons beside it
        FaceLayout.Box apSlot = box("#ap-status"), row = box("#nemesis-button");
        place(target("네메시스 AP 문제 보기",apDetails),apSlot.x,row.y,apSlot.w,row.h);
        managerGlyph = image("nemesis_tools"); managerGlyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int inset = px(design.shortcutInset());
        managerGlyph.setPadding(inset, inset, inset, inset);
        managerGlyph.setColorFilter(design.shortcutInk(), PorterDuff.Mode.SRC_IN);
        placeToolbarGlyph(managerGlyph,box("#nemesis-glyph"));
        action("네메시스 매니저 열기","#nemesis-button",nemesis);
        action("기본 홈 돌아가기","#home-button",home);
    }

    void apStatus(ApStatus.State state) {
        String tone;
        switch (state) {
            case READY: tone = "healthy"; break;
            case REPLUG: tone = "pending"; break;
            case WAITING: case UNKNOWN: tone = "unknown"; break;
            default: tone = "error";
        }
        int color = design.apColor(tone);
        apGlyph.setColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN);
        apGlyph.setContentDescription("Wi-Fi 상태. " + state.label() + ". " + state.description());
    }

    void nemesisIcon(Drawable installed) {
        if (installed == null) managerGlyph.setImageResource(id("nemesis_tools"));
        else managerGlyph.setImageBitmap(shortcutMask(installed));
    }

    // Android's SRC_IN alone flattens internal detail. Retain the installed logo's luminance as alpha.
    private static Bitmap shortcutMask(Drawable icon) {
        int width = Math.max(1, icon.getIntrinsicWidth());
        int height = Math.max(1, icon.getIntrinsicHeight());
        float scale = 128f / Math.max(width, height);
        width = Math.max(1, Math.round(width * scale));
        height = Math.max(1, Math.round(height * scale));
        Bitmap mask = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Rect previousBounds = new Rect(icon.getBounds());
        icon.setBounds(0, 0, width, height);
        try {
            icon.draw(new Canvas(mask));
        } finally {
            icon.setBounds(previousBounds);
        }
        int[] pixels = new int[width * height];
        mask.getPixels(pixels, 0, width, 0, 0, width, height);
        for (int i = 0; i < pixels.length; i++) {
            int source = pixels[i];
            float luma = (0.2126f * Color.red(source) + 0.7152f * Color.green(source)
                    + 0.0722f * Color.blue(source)) / 255f;
            int alpha = Math.round(Color.alpha(source) * (0.08f + 0.92f * luma * luma));
            pixels[i] = Color.argb(alpha, 255, 255, 255);
        }
        mask.setPixels(pixels, 0, width, 0, 0, width, height);
        return mask;
    }

    private FaceLayout.Box box(String key) { return design.box(key); }
    private Typeface font(String path) { return Typeface.createFromAsset(activity.getAssets(),path); }

    void clock(String hello, String driver, String hhmm, String ampm, String day) {
        String title = driverTitle(driver);
        boolean show = !title.isEmpty();
        if (profileVisible == null || profileVisible.booleanValue() != show) {
            profile.setVisibility(show ? View.VISIBLE : View.GONE);
            heroLabel(greeting,"#greeting",show); heroLabel(clock,"#clock",show);
            heroLabel(period,"#period",show); heroLabel(date,"#date",show);
            place(clockTarget,show ? box("#clock-menu-trigger") : design.withoutProfile("#clock-menu-trigger"));
            profileVisible = show;
        }
        profile.setText(title); greeting.setText(hello); clock.setText(hhmm); period.setText(ampm); date.setText(day);
        period.setVisibility(ampm.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        String clockDescription = ampm.isEmpty() ? hhmm : ampm + " " + hhmm;
        clockTarget.setContentDescription(clockDescription + ". 길게 눌러 런처 메뉴 열기");
    }

    static String driverTitle(String name) {
        if (name == null) return "";
        String base = name.trim().replaceAll("(?:\\s*님)+$","").trim();
        return base.isEmpty() ? "" : base + " 님";
    }

    private void heroLabel(TextView view, String key, boolean showProfile) {
        FaceLayout.Box reference = showProfile ? box(key) : design.withoutProfile(key);
        if (view == clock) place(view, reference);
        else positionLabel(view,reference,reference.x,reference.w+3);
    }

    void phone(String name, String mode) {
        boolean hasMode = !mode.isEmpty();
        String caption = !name.isEmpty() ? name : hasMode ? "연결된 휴대폰" : "연결된 기기 없음";
        float offset = hasMode ? 0 : (modeBox.y + modeBox.h - nameBox.y - nameBox.h)/2;
        projectionTitle.setTranslationY(px(offset)); device.setTranslationY(px(offset));
        media.setTranslationY(-px(offset));
        device.setText(caption); protocol.setText(mode);
        boolean connected = hasMode && !"연결 방식 선택".equals(mode);
        dot.setVisibility(connected ? View.VISIBLE : View.GONE);
        float labelX = modeBox.x + (connected ? 12 : 0);
        positionLabel(protocol,modeBox,labelX,deviceBox.right()-labelX);
        protocol.setVisibility(hasMode ? View.VISIBLE : View.GONE);
        String description = "폰 프로젝션. " + caption + (hasMode ? ". " + mode : "");
        if (("Apple CarPlay".equals(mode) || "Android Auto".equals(mode)) && !name.isEmpty())
            description = "Bluetooth로 확인한 연결 기기 " + name + ". 현재 프로젝션 " + mode;
        projectionDescription = description;
        describeProjection();
    }

    void nowPlaying(String text) {
        if (TextUtils.equals(media.getText(),text)) return;
        media.setText(text);
        media.setVisibility(TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
        describeProjection();
    }

    private void describeProjection() {
        CharSequence track = media.getText();
        String description = projectionDescription;
        if (!TextUtils.isEmpty(track)) description += ". 현재 재생 중 " + track;
        projectionButton.setContentDescription(description + ". 열기");
    }

    void weather(WeatherFeed.Report r, String message) {
        String caption = r.condition.isEmpty() ? "날씨 정보 없음" : r.condition;
        String reading = Double.isNaN(r.tempC) ? "—" : Math.round(r.tempC) + "°";
        temperature.setText(reading); weather.setText(caption);
        weatherIcon.setImageResource(id("weather_" + Briefing.weatherKey(r.condition)));
        String brief = message.isEmpty() ? "차량 날씨 정보 수신 대기 중" : message;
        narration.setText(brief);
        float currentWidth = temperature.getPaint().measureText(reading)/scale;
        FaceLayout.Box condition = box("#weather-label");
        float gap = condition.x - tempBox.right();
        float conditionX = tempBox.x + currentWidth + gap;
        positionLabel(temperature,tempBox,tempBox.x,currentWidth+3);
        positionLabel(weather,condition,conditionX,weatherBox.right()-conditionX-8);
        StaticLayout lines = new StaticLayout(brief,narration.getPaint(),Math.max(1,px(narrativeBox.w)),
                Layout.Alignment.ALIGN_NORMAL,1f,0,false);
        float h = Math.min(3,lines.getLineCount()) * narrativeBox.lineHeight;
        float dy = Math.max(weatherBox.y-tempBox.y,(narrativeBox.h-h)/2);
        temperature.setTranslationY(px(dy)); weather.setTranslationY(px(dy));
        place(narration,narrativeBox.x,narrativeBox.y+dy,narrativeBox.w,h);
        narration.setContentDescription((r.place.isEmpty() ? "" : r.place + ". ") + brief);
    }

    private int id(String name) { return activity.getResources().getIdentifier(name,"drawable",activity.getPackageName()); }
    private int px(float value) { return Math.round(value*scale); }
    private void place(View view, FaceLayout.Box slot) { place(view,slot.x,slot.y,slot.w,slot.h); }
    // Match the center of the exported Home icon even when a scaled glyph has a fractional pixel origin.
    private void placeToolbarGlyph(ImageView glyph, FaceLayout.Box slot) {
        place(glyph, slot);
        glyph.setTranslationX((slot.x + slot.w / 2f) * scale - px(slot.x) - px(slot.w) / 2f);
        glyph.setTranslationY(slot.centerY() * scale - px(slot.y) - px(slot.h) / 2f);
    }
    private void place(View view,float x,float y,float w,float h) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(Math.max(1,px(w)),Math.max(1,px(h)));
        p.leftMargin = px(x); p.topMargin = px(y);
        if (view.getParent() == canvas) view.setLayoutParams(p); else canvas.addView(view,p);
    }
    private ImageView image(String resource) {
        ImageView v = new ImageView(activity); v.setImageResource(id(resource));
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); return v;
    }
    private void positionLabel(TextView v,FaceLayout.Box slot,float x,float w) {
        float h = Math.max(slot.h,slot.fontSize*1.4f);
        place(v,x,slot.centerY()-h/2,w,h);
    }
    private void style(TextView v, FaceLayout.Box b, Typeface font) {
        v.setTypeface(font); v.setIncludeFontPadding(false); v.setGravity(Gravity.CENTER_VERTICAL);
        v.setTextColor(Color.WHITE); v.setTextSize(TypedValue.COMPLEX_UNIT_PX,b.fontSize*scale);
        // KitKat's TextView predates setLetterSpacing. Scale to the exported tracking.
        v.setTextScaleX(1+b.spacing/b.fontSize);
    }
    private TextView label(String key,String text) {
        FaceLayout.Box b = box(key);
        TextView t = new OutlinedLabel(); t.setText(text); t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END); style(t,b,b.weight >= 600 ? semibold : korean);
        // Static action labels occupy the web-measured slot before its chevron.
        // KitKat rounds glyph advances differently from the desktop renderer.
        float width = t.getPaint().measureText(text);
        float limit = px(b.w+2);
        if (width > limit && limit > 0) t.setTextScaleX(t.getTextScaleX()*limit/width);
        positionLabel(t,b,b.x,b.w+4); return t;
    }
    private View action(String text,String slot,final Runnable onClick) {
        View v = target(text,onClick); place(v,box(slot)); return v;
    }
    private View target(String text,final Runnable onClick) {
        View v = new View(activity); StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},highlight(0x237fa4de));
        states.addState(new int[]{android.R.attr.state_focused},highlight(0x157fa4de));
        v.setBackground(states); v.setFocusable(true); v.setContentDescription(text);
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
        return v;
    }
    private GradientDrawable highlight(int fill) {
        GradientDrawable d = new GradientDrawable(); d.setColor(fill); d.setCornerRadius(px(4));
        d.setStroke(Math.max(1,px(2)),Color.rgb(189,222,255)); return d;
    }

    /** A hold anywhere on the time/period opens the menu. Drags and extra pointers cancel it. */
    private final class ClockHoldTarget extends View {
        private float startX, startY;
        private boolean moved;
        private final int slop;

        ClockHoldTarget() {
            super(activity);
            slop = ViewConfiguration.get(activity).getScaledTouchSlop();
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                startX = event.getX(); startY = event.getY(); moved = false;
            } else if (!moved && (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_POINTER_DOWN)) {
                float dx = event.getX() - startX, dy = event.getY() - startY;
                if (action == MotionEvent.ACTION_POINTER_DOWN || dx*dx + dy*dy > slop*slop) {
                    moved = true; cancelLongPress(); setPressed(false);
                }
            }
            return moved || super.onTouchEvent(event);
        }

        @Override public boolean onKeyDown(int key,KeyEvent event) {
            if (isActivationKey(key)) return true;
            return super.onKeyDown(key,event);
        }

        @Override public boolean onKeyUp(int key,KeyEvent event) {
            if (isActivationKey(key)) {
                if (!event.isCanceled()) performLongClick();
                return true;
            }
            return super.onKeyUp(key,event);
        }

        private boolean isActivationKey(int key) {
            return key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_SPACE;
        }
    }

    private final class OutlinedLabel extends TextView {
        OutlinedLabel() { super(activity); }
        @Override protected void onDraw(Canvas c) {
            Layout layout = getLayout();
            if (layout != null) {
                Paint p = getPaint();
                int color = p.getColor();
                Paint.Style style = p.getStyle();
                float width = p.getStrokeWidth();
                int save = c.save();
                try {
                    p.setColor(Color.BLACK); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f*scale);
                    c.translate(getCompoundPaddingLeft(),getBaseline()-layout.getLineBaseline(0));
                    layout.draw(c);
                } finally {
                    p.setColor(color); p.setStyle(style); p.setStrokeWidth(width);
                    c.restoreToCount(save);
                }
            }
            super.onDraw(c);
        }
    }

    /** KitKat has no tabular-nums font feature setting; keep the four digit cells at equal advances. */
    private final class DigitClock extends TextView {
        DigitClock() { super(activity); }
        @Override protected void onDraw(Canvas c) {
            String s = getText().toString();
            if (s.length() != 5) return;
            Paint p = getPaint(); p.setColor(getCurrentTextColor());
            float colon = p.measureText(":");
            float digit = (getWidth()-colon)/4f;
            float baseline = (getHeight()-p.ascent()-p.descent())/2f;
            float strokeWidth = p.getStrokeWidth();
            float x = 0;
            for (int i=0;i<s.length();i++) {
                float advance = i == 2 ? colon : digit;
                float centered = (advance-p.measureText(s,i,i+1))/2;
                p.setColor(Color.BLACK); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f*scale);
                c.drawText(s,i,i+1,x+centered,baseline,p);
                p.setColor(getCurrentTextColor()); p.setStyle(Paint.Style.FILL); p.setStrokeWidth(strokeWidth);
                c.drawText(s,i,i+1,x+centered,baseline,p);
                x += advance;
            }
        }
    }
}
