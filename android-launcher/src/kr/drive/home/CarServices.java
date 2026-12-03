package kr.drive.home;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

// Mode IDs, entry points and weather protocol follow ccnc-gen5w. See LICENSE-upstream.txt.
final class CarServices {
    static final String NEMESIS = "com.nemesis.manager";
    static final String STOCK = "com.android.launcher3";
    static final String STATUS = "com_phoneprojection_status_change";
    final Context context;
    String activePackage = "";
    boolean known, carplay, androidAuto;
    CarServices(Context context) { this.context = context; }

    private Object modeManager() throws Exception {
        return Class.forName("com.hkmc.mode.ModeManager").getConstructor(Context.class).newInstance(context);
    }

    void readProjection() {
        known = carplay = androidAuto = false;
        try {
            Object service = modeManager();
            int[] modes = (int[]) service.getClass().getMethod("getAvailableMediaModes").invoke(service);
            if (modes == null) return;
            for (int mode : modes) {
                if (mode == 0x73) carplay = true;
                if (mode == 0x74) androidAuto = true;
            }
            known = true;
        } catch (Exception ignored) { /* non-Gen5W hardware or incompatible firmware */ }
    }

    void status(Intent update) {
        if (!STATUS.equals(update.getAction())) return;
        String value = update.getStringExtra("PhoneProjection_PackageName");
        activePackage = value == null ? "" : value;
    }
    PhoneState phone(PhoneLink links) {
        readProjection();
        if (known && (!carplay && PhoneState.CARPLAY.equals(activePackage)
                || !androidAuto && PhoneState.ANDROID.equals(activePackage))) activePackage = "";
        return PhoneState.current(known,carplay,androidAuto,activePackage,links.hasBluetoothPhone(),
                links.bluetoothName());
    }

    Drawable nemesisIcon() {
        PackageManager pm = context.getPackageManager();
        try {
            ApplicationInfo info = pm.getApplicationInfo(NEMESIS,0);
            if (info.icon == 0 || info.icon == android.R.drawable.sym_def_app_icon) return null;
            Drawable icon = pm.getDrawable(info.packageName,info.icon,info);
            if (icon == null) return null;
            Drawable generic = pm.getDefaultActivityIcon();
            if (generic != null && icon.getConstantState() != null
                    && icon.getConstantState() == generic.getConstantState()) return null;
            // Some KitKat variants return a fresh BitmapDrawable for the same fallback image.
            if (generic instanceof BitmapDrawable && icon instanceof BitmapDrawable
                    && ((BitmapDrawable)icon).getBitmap().sameAs(((BitmapDrawable)generic).getBitmap())) return null;
            return icon;
        } catch (PackageManager.NameNotFoundException | RuntimeException unavailable) {
            return null;
        }
    }

    void startNemesis() {
        // Official NEMESIS Manager exports its MAIN activity without a LAUNCHER category.
        Intent open = new Intent(Intent.ACTION_MAIN)
                .setClassName(NEMESIS,"com.nemesis.manager.MainActivity");
        context.startActivity(open);
    }

    void startStock() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(STOCK);
        ResolveInfo activity = context.getPackageManager().resolveActivity(home, 0);
        if (activity == null || activity.activityInfo == null || !STOCK.equals(activity.activityInfo.packageName))
            throw new android.content.ActivityNotFoundException();
        home.setClassName(STOCK, activity.activityInfo.name);
        context.startActivity(home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    void startPhone(boolean useAndroidAuto) throws Exception {
        if (useAndroidAuto) {
            try {
                Object mm = modeManager();
                Object result = mm.getClass().getMethod("launchMode", int.class, boolean.class)
                        .invoke(mm, 0x74, true);
                if (!Boolean.FALSE.equals(result)) return; // The stock launchMode returns void.
            } catch (Exception unavailable) {
                // Try the alternate mode-manager entry point.
            }
            try {
                Object mm = modeManager();
                if (Boolean.TRUE.equals(mm.getClass().getMethod("changeMode", Integer.class)
                        .invoke(mm, Integer.valueOf(0x74)))) return;
            } catch (Exception unavailable) {
                // The stock shortcut service can also handle the request directly.
            }
            Intent shortcut = new Intent("com.hkmc.intent.action.GPM_SHORTCUT")
                    .setPackage(PhoneState.ANDROID).putExtra("com.hkmc.mode.EXTRA_SHORTCUT_REASON", 3);
            if (context.startService(shortcut) == null) throw new IllegalStateException();
            return;
        }
        String target = carplay || PhoneState.CARPLAY.equals(activePackage) ? "com.daudio.app.dipo/.ui.DipoActivity" :
            "com.daudio.app.phoneprojection/.settings.ui.DeviceConnectionSettings";
        context.startActivity(new Intent(Intent.ACTION_MAIN).setComponent(ComponentName.unflattenFromString(target)));
    }
}
