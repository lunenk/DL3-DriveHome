package kr.drive.home;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

final class WallpaperMenu {
    interface Listener {
        void apply(Wallpaper wallpaper);
        void applyClock(boolean use24Hour);
        void chooseHome();
        void applyApSource(boolean stock);
        void applySafetyNotice(boolean on);
        void openSplitScreen(Dialog menu);
        void applySplitScreen(boolean hide);
    }

    private static final int PANEL = 0xff18222e;
    private static final int SURFACE = 0xff273543;
    private static final int EDGE = 0xff4c5b69;
    private static final int ACCENT = 0xffb8ddd9;
    private static final int TEXT = 0xfff1f5f7;
    private static final int MATCH = LinearLayout.LayoutParams.MATCH_PARENT;
    private static final int WRAP = LinearLayout.LayoutParams.WRAP_CONTENT;

    private final Activity context;
    private final Typeface regular, semibold;
    private final Listener listener;
    private final float scale;

    WallpaperMenu(Activity context, Typeface regular, Typeface semibold, float scale, Listener listener) {
        this.context = context;
        this.regular = regular;
        this.semibold = semibold;
        this.listener = listener;
        Point size = new Point();
        context.getWindowManager().getDefaultDisplay().getRealSize(size);
        // The menu's rows: 459 px at scale 1 with five (1.1.0-beta.3), 523 px with six (1.1.0-beta.4).
        // Keep the same margin so it still fits a 456 px high screen.
        this.scale = Math.min(Math.max(0.85f, scale), Math.min(size.x / 730f, size.y / 546f));
    }

    void show(final Wallpaper selected, final boolean use24Hour, final boolean stockAp, final boolean safetyAuto) {
        final Dialog dialog = newDialog("런처 메뉴");
        LinearLayout panel = panel(dialog, "런처 메뉴");
        TextView wallpapers = button("배경화면 변경", false);
        wallpapers.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        wallpapers.setPadding(px(18), 0, px(18), 0);
        panel.addView(wallpapers, new LinearLayout.LayoutParams(MATCH, px(56)));
        wallpapers.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                choose(selected, dialog);
            }
        });
        TextView clock = button("시계 설정", false);
        clock.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        clock.setPadding(px(18), 0, px(18), 0);
        LinearLayout.LayoutParams clockRow = new LinearLayout.LayoutParams(MATCH, px(56));
        clockRow.topMargin = px(8);
        panel.addView(clock, clockRow);
        clock.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { chooseClock(use24Hour, dialog); }
        });
        // 1.1.0-beta1 (Claude, 2026-11-29): which Wi-Fi the AP icon reports, the USB dongle's or the built-in one.
        TextView wifi = button("Wi-Fi 표시", false);
        wifi.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        wifi.setPadding(px(18), 0, px(18), 0);
        LinearLayout.LayoutParams wifiRow = new LinearLayout.LayoutParams(MATCH, px(56));
        wifiRow.topMargin = px(8);
        panel.addView(wifi, wifiRow);
        wifi.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { chooseApSource(stockAp, dialog); }
        });
        // 1.1.0-beta.3 (Claude, 2026-12-01): close the stock safety screen ("동의함") at each start, like factory82.
        TextView safety = button("시동 안전 안내", false);
        safety.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        safety.setPadding(px(18), 0, px(18), 0);
        LinearLayout.LayoutParams safetyRow = new LinearLayout.LayoutParams(MATCH, px(56));
        safetyRow.topMargin = px(8);
        panel.addView(safety, safetyRow);
        safety.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { chooseSafetyNotice(safetyAuto, dialog); }
        });
        // 1.1.0-beta.4 (Claude, 2026-12-01): hide the right-hand split screen (DeFlight's Split Screen Blocker; beta.6: its HMG-API version).
        TextView split = button("우측 분할 화면", false);
        split.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        split.setPadding(px(18), 0, px(18), 0);
        LinearLayout.LayoutParams splitRow = new LinearLayout.LayoutParams(MATCH, px(56));
        splitRow.topMargin = px(8);
        panel.addView(split, splitRow);
        split.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { listener.openSplitScreen(dialog); }
        });
        // 1.0.4 (Claude, 2026-11-28): ask again which app the home button opens.
        TextView home = button("기본 홈 다시 선택", false);
        home.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        home.setPadding(px(18), 0, px(18), 0);
        LinearLayout.LayoutParams homeRow = new LinearLayout.LayoutParams(MATCH, px(56));
        homeRow.topMargin = px(8);
        panel.addView(home, homeRow);
        home.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                dialog.dismiss();
                listener.chooseHome();
            }
        });
        TextView close = button("닫기", false);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(px(104), px(48));
        cp.topMargin = px(14);
        cp.gravity = Gravity.RIGHT;
        panel.addView(close, cp);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { dialog.dismiss(); }
        });
        present(dialog, 384);
    }

    private void chooseClock(boolean use24Hour, final Dialog menu) {
        final Dialog dialog = newDialog("시계 설정");
        LinearLayout panel = panel(dialog, "시계 설정");
        final RadioGroup formats = new RadioGroup(context);
        panel.addView(formats, new LinearLayout.LayoutParams(MATCH, WRAP));
        RadioButton twelve = clockOption("12시간제 (오전·오후)");
        final RadioButton twentyFour = clockOption("24시간제");
        formats.addView(twelve, new RadioGroup.LayoutParams(MATCH, px(54)));
        RadioGroup.LayoutParams row = new RadioGroup.LayoutParams(MATCH, px(54));
        row.topMargin = px(8);
        formats.addView(twentyFour, row);
        formats.check(use24Hour ? twentyFour.getId() : twelve.getId());
        actions(panel, dialog, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dialog.dismiss();
                menu.dismiss();
                listener.applyClock(twentyFour.isChecked());
            }
        });
        present(dialog, 412);
    }

    private void chooseApSource(boolean stockAp, final Dialog menu) {
        final Dialog dialog = newDialog("Wi-Fi 표시");
        LinearLayout panel = panel(dialog, "Wi-Fi 표시");
        final RadioGroup sources = new RadioGroup(context);
        panel.addView(sources, new LinearLayout.LayoutParams(MATCH, WRAP));
        RadioButton dongle = clockOption("동글 AP (무선랜카드)");
        final RadioButton stock = clockOption("순정 AP (차량 내장 Wi-Fi)");
        sources.addView(dongle, new RadioGroup.LayoutParams(MATCH, px(54)));
        RadioGroup.LayoutParams row = new RadioGroup.LayoutParams(MATCH, px(54));
        row.topMargin = px(8);
        sources.addView(stock, row);
        sources.check(stockAp ? stock.getId() : dongle.getId());
        actions(panel, dialog, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dialog.dismiss();
                menu.dismiss();
                listener.applyApSource(stock.isChecked());
            }
        });
        present(dialog, 412);
    }

    private void chooseSafetyNotice(boolean on, final Dialog menu) {
        final Dialog dialog = newDialog("시동 안전 안내");
        LinearLayout panel = panel(dialog, "시동 안전 안내");
        final RadioGroup choices = new RadioGroup(context);
        panel.addView(choices, new LinearLayout.LayoutParams(MATCH, WRAP));
        RadioButton manual = clockOption("직접 ‘동의함’ 누르기 (순정)");
        final RadioButton auto = clockOption("자동으로 닫기");
        choices.addView(manual, new RadioGroup.LayoutParams(MATCH, px(54)));
        RadioGroup.LayoutParams row = new RadioGroup.LayoutParams(MATCH, px(54));
        row.topMargin = px(8);
        choices.addView(auto, row);
        choices.check(on ? auto.getId() : manual.getId());
        actions(panel, dialog, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dialog.dismiss();
                menu.dismiss();
                listener.applySafetyNotice(auto.isChecked());
            }
        });
        present(dialog, 412);
    }

    /** Opened once the installed state is read: installing or removing the package is the switch. */
    void chooseSplitScreen(final SplitScreen.State state, String hmgapiVersion, final Dialog menu) {
        final Dialog dialog = newDialog("우측 분할 화면");
        LinearLayout panel = panel(dialog, "우측 분할 화면");
        final RadioGroup choices = new RadioGroup(context);
        panel.addView(choices, new LinearLayout.LayoutParams(MATCH, WRAP));
        RadioButton stock = clockOption("순정대로 표시");
        final RadioButton hide = clockOption("분할 화면·탭·팝업 숨기기");
        choices.addView(stock, new RadioGroup.LayoutParams(MATCH, px(54)));
        RadioGroup.LayoutParams row = new RadioGroup.LayoutParams(MATCH, px(54));
        row.topMargin = px(8);
        choices.addView(hide, row);
        choices.check(state == SplitScreen.State.HIDDEN ? hide.getId() : stock.getId());
        String note = state == SplitScreen.State.HMGAPI ? "HMG-API 앱에서 설치한 Split Screen Blocker가 있습니다. HMG-API 앱의 Mods에서 켜고 끄세요."
                : state == SplitScreen.State.NEMESIS_ONLY ? "NEMESIS 전용판 Split Screen Blocker가 설치되어 있습니다. NEMESIS 매니저에서 먼저 제거하세요."
                : state == SplitScreen.State.NO_HMGAPI ? "켤 수 없습니다. HMG-API가 설치되어 있지 않습니다. 분할 화면 숨기기는 HMG-API "
                        + SplitScreen.HMGAPI_NAME + " 이상에서 동작하는 모드입니다. HMG-API " + SplitScreen.HMGAPI_NAME + "을 먼저 설치하세요."
                : state == SplitScreen.State.OLD_HMGAPI ? "켤 수 없습니다. 설치된 HMG-API가 "
                        + (hmgapiVersion == null || hmgapiVersion.isEmpty() ? "버전을 알 수 없는 판" : hmgapiVersion)
                        + "입니다. 분할 화면 숨기기는 HMG-API " + SplitScreen.HMGAPI_NAME + " 이상에서만 확인했습니다. HMG-API를 "
                        + SplitScreen.HMGAPI_NAME + "으로 업데이트하세요."
                : state == SplitScreen.State.OLD_NEMESIS ? "NEMESIS " + SplitScreen.NEMESIS_MIN + " 이상에서만 쓸 수 있습니다. NEMESIS 매니저 Settings에서 Check for updates로 업데이트하세요."
                : state == SplitScreen.State.UNKNOWN ? "NEMESIS 패키지 목록을 읽지 못했습니다."
                : "HMG-API판을 NEMESIS로 설치·제거합니다. 바꾼 뒤 다시 시작해야 적용됩니다.";
        TextView hint = text(note, 17, regular);
        hint.setSingleLine(false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(MATCH, WRAP);
        hp.topMargin = px(10);
        panel.addView(hint, hp);
        final boolean usable = state == SplitScreen.State.STOCK || state == SplitScreen.State.HIDDEN;
        stock.setEnabled(usable);
        hide.setEnabled(usable);
        actions(panel, dialog, new View.OnClickListener() {
            @Override public void onClick(View v) {
                dialog.dismiss();
                menu.dismiss();
                boolean wanted = hide.isChecked();
                if (usable && wanted != (state == SplitScreen.State.HIDDEN)) listener.applySplitScreen(wanted);
            }
        });
        present(dialog, 560);   // beta.6: room for the HMG-API reason in three lines
    }

    private RadioButton clockOption(String label) {
        RadioButton option = new RadioButton(context);
        option.setId(View.generateViewId());
        option.setText(label);
        option.setSingleLine(true);
        option.setTypeface(regular);
        option.setTextColor(TEXT);
        option.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(20));
        option.setPadding(px(12), 0, px(12), 0);
        option.setBackground(control(SURFACE, EDGE, 7));
        return option;
    }

    private void choose(final Wallpaper initial, final Dialog menu) {
        final Dialog dialog = newDialog("배경화면 변경");
        final java.util.ArrayList<Wallpaper> path = new java.util.ArrayList<Wallpaper>();
        path.add(Wallpaper.root(context));
        final LinearLayout body = panel(dialog, "");
        body.removeAllViews();
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        final TextView title = text("", 23, semibold);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        header.addView(title, new LinearLayout.LayoutParams(0, MATCH, 1f));
        TextView back = button("‹ 뒤로", false);
        back.setBackground(control(0xff443d30, 0xffb09a6f, 22));
        header.addView(back, new LinearLayout.LayoutParams(px(86), px(44)));
        TextView close = button("× 닫기", false);
        close.setBackground(control(0xff483338, 0xffbb8587, 22));
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(px(86), px(44));
        closeParams.leftMargin = px(8);
        header.addView(close, closeParams);
        body.addView(header, new LinearLayout.LayoutParams(MATCH, px(48)));
        final android.widget.GridView grid = new android.widget.GridView(context);
        grid.setNumColumns(2);
        grid.setHorizontalSpacing(px(10));
        grid.setVerticalSpacing(px(10));
        LinearLayout.LayoutParams viewport = new LinearLayout.LayoutParams(MATCH, px(218));
        viewport.topMargin = px(10);
        body.addView(grid, viewport);
        final TextView empty = text("차량 미확인", 20, regular);
        empty.setGravity(Gravity.CENTER);
        body.addView(empty, new LinearLayout.LayoutParams(MATCH, px(100)));
        final TextView apply = button("적용", true);
        LinearLayout.LayoutParams footer = new LinearLayout.LayoutParams(px(118), px(44));
        footer.gravity = Gravity.RIGHT;
        footer.topMargin = px(8);
        body.addView(apply, footer);
        class Directory extends android.widget.BaseAdapter {
            Wallpaper folder, pending;
            void refresh() {
                folder = path.get(path.size() - 1);
                title.setText(folder.title);
                pending = folder.children.contains(initial) ? initial : null;
                boolean hasImages = !folder.children.isEmpty() && !folder.children.get(0).folder;
                apply.setVisibility(hasImages ? View.VISIBLE : View.INVISIBLE);
                apply.setEnabled(pending != null);
                empty.setVisibility(folder.children.isEmpty() ? View.VISIBLE : View.GONE);
                grid.setVisibility(folder.children.isEmpty() ? View.GONE : View.VISIBLE);
                notifyDataSetChanged();
                grid.setSelection(0);
            }
            public int getCount() { return folder.children.size(); }
            public Wallpaper getItem(int i) { return folder.children.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View recycled, android.view.ViewGroup parent) {
                FrameLayout tile = (FrameLayout)recycled;
                if (tile == null) {
                    tile = new FrameLayout(context);
                    tile.setLayoutParams(new android.widget.AbsListView.LayoutParams(MATCH, px(104)));
                    tile.setPadding(px(3), px(3), px(3), px(3));
                    ImageView photo = new ImageView(context);
                    photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    tile.addView(photo, new FrameLayout.LayoutParams(MATCH, MATCH));
                    TextView caption = text("", 19, semibold);
                    caption.setGravity(Gravity.BOTTOM | Gravity.LEFT);
                    caption.setPadding(px(13), 0, px(12), px(7));
                    caption.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{0x00101924, 0xe50a1119}));
                    tile.addView(caption, new FrameLayout.LayoutParams(MATCH, px(43), Gravity.BOTTOM));
                }
                Wallpaper item = getItem(i);
                Wallpaper cover = item.id.equals("defaults") ? initial : item;
                ((ImageView)tile.getChildAt(0)).setImageResource(cover.drawable(context, true));
                boolean selected = !item.folder && item == pending;
                ((TextView)tile.getChildAt(1)).setText(item.title + (selected ? "  ✓" : ""));
                tile.setBackground(control(SURFACE, selected ? ACCENT : EDGE, 6));
                tile.setContentDescription(item.title + (selected ? ", 선택됨" : ""));
                return tile;
            }
            void up() {
                if (path.size() == 1) dialog.dismiss();
                else { path.remove(path.size() - 1); refresh(); }
            }
        }
        final Directory directory = new Directory();
        directory.refresh();
        grid.setAdapter(directory);
        grid.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            public void onItemClick(android.widget.AdapterView<?> parent, View tile, int index, long id) {
                Wallpaper item = directory.getItem(index);
                if (item.folder) { path.add(item); directory.refresh(); }
                else { directory.pending = item; apply.setEnabled(true); directory.notifyDataSetChanged(); }
            }
        });
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { directory.up(); } });
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialog.dismiss(); menu.dismiss(); }
        });
        dialog.setOnKeyListener(new android.content.DialogInterface.OnKeyListener() {
            public boolean onKey(android.content.DialogInterface d, int key, android.view.KeyEvent event) {
                if (key != android.view.KeyEvent.KEYCODE_BACK) return false;
                if (event.getAction() == android.view.KeyEvent.ACTION_UP) directory.up();
                return true;
            }
        });
        apply.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (directory.pending != null) {
                    listener.apply(directory.pending);
                    dialog.dismiss(); menu.dismiss();
                }
            }
        });
        present(dialog, 678);
    }

    private void actions(LinearLayout panel, final Dialog dialog, View.OnClickListener confirm) {
        LinearLayout footer = new LinearLayout(context);
        footer.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(MATCH, px(48));
        fp.topMargin = px(14);
        panel.addView(footer, fp);
        TextView cancel = button("취소", false);
        footer.addView(cancel, new LinearLayout.LayoutParams(px(104), MATCH));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dialog.dismiss(); }
        });
        TextView apply = button("적용", true);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(px(118), MATCH);
        ap.leftMargin = px(9);
        footer.addView(apply, ap);
        apply.setOnClickListener(confirm);
    }

    private Dialog newDialog(String title) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setTitle(title);
        dialog.setCanceledOnTouchOutside(true);
        return dialog;
    }

    private LinearLayout panel(Dialog dialog, String title) {
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(px(22), px(17), px(22), px(18));
        body.setBackground(shape(PANEL, EDGE, 13));
        TextView heading = text(title, 27, semibold);
        heading.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(MATCH, px(38));
        hp.bottomMargin = px(12);
        body.addView(heading, hp);
        dialog.setContentView(body);
        return body;
    }

    private void present(Dialog dialog, int width) {
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.dimAmount = 0.68f;
        lp.width = px(width);
        lp.height = WRAP;
        lp.gravity = Gravity.CENTER;
        window.setAttributes(lp);
        dialog.show();
    }

    private TextView text(String label, int size, Typeface typeface) {
        TextView view = new TextView(context);
        view.setText(label);
        view.setTypeface(typeface);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        view.setTextColor(TEXT);
        view.setSingleLine(true);
        view.setIncludeFontPadding(false);
        return view;
    }

    private TextView button(String label, boolean primary) {
        TextView view = text(label, 20, primary ? semibold : regular);
        view.setGravity(Gravity.CENTER);
        view.setFocusable(true);
        view.setClickable(true);
        view.setTextColor(primary ? PANEL : TEXT);
        view.setBackground(control(primary ? ACCENT : SURFACE, primary ? ACCENT : EDGE, 7));
        return view;
    }

    private StateListDrawable control(int fill, int edge, int radius) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, shape(0xff769c9e, Color.WHITE, radius));
        states.addState(new int[] {android.R.attr.state_focused}, shape(fill, Color.WHITE, radius));
        states.addState(new int[0], shape(fill, edge, radius));
        return states;
    }

    private GradientDrawable shape(int fill, int edge, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fill);
        bg.setCornerRadius(px(radius));
        bg.setStroke(px(2), edge);
        return bg;
    }

    private int px(float value) { return Math.round(value * scale); }
}
