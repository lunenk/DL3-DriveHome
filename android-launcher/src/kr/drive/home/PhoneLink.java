package kr.drive.home;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Bluetooth peer observations. DiPO's session name and address are private to its process. */
final class PhoneLink {
    private static final String HANDSFREE = "com.broadcom.bt.hfdevice.BluetoothHfDevice";
    private static final int OEM = 0, HEADSET = 1, AUDIO = 2;
    private final Context app;
    private final Runnable changed;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
    private final BluetoothProfile[] profiles = new BluetoothProfile[3];
    private final Set<BluetoothDevice> aclPhones = new HashSet<BluetoothDevice>();
    private final Set<BluetoothDevice> connected = new HashSet<BluetoothDevice>();
    private boolean started;
    private int generation;
    private String uniqueName = "";

    PhoneLink(Context context, Runnable changed) {
        app = context.getApplicationContext();
        this.changed = changed;
    }

    String bluetoothName() { return uniqueName; }

    boolean hasBluetoothPhone() { return !connected.isEmpty(); }

    private final BroadcastReceiver updates = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action) && isPhone(device)) aclPhones.add(device);
            if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) aclPhones.remove(device);
            refresh();
        }
    };

    void start() {
        if (started || adapter == null) return;
        started = true;
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED);
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        filter.addAction(BluetoothDevice.ACTION_NAME_CHANGED);
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED");
        filter.addAction("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED");
        filter.addAction("com.broadcom.bt.hfdevice.profile.action.CONNECTION_STATE_CHANGED");
        filter.addAction("com.broadcom.bt.hfdevice.hfbtcm.action.BTCM_CONNECTION_STATE_CHANGED");
        app.registerReceiver(updates, filter);
        bind(OEM);
        bind(HEADSET);
        bind(AUDIO);
        refresh();
    }

    void stop() {
        if (!started) return;
        started = false;
        generation++;
        app.unregisterReceiver(updates);
        for (int i = 0; i < profiles.length; i++) {
            close(i, profiles[i]);
            profiles[i] = null;
        }
        aclPhones.clear();
        connected.clear();
        uniqueName = "";
    }

    private void bind(final int kind) {
        final int session = generation;
        BluetoothProfile.ServiceListener listener = new BluetoothProfile.ServiceListener() {
            @Override public void onServiceConnected(int id, final BluetoothProfile proxy) {
                main.post(new Runnable() { public void run() {
                    if (!started || generation != session) {
                        close(kind, proxy);
                        return;
                    }
                    if (profiles[kind] != proxy) close(kind, profiles[kind]);
                    profiles[kind] = proxy;
                    refresh();
                }});
            }
            @Override public void onServiceDisconnected(int id) {
                main.post(new Runnable() { public void run() {
                    if (!started || generation != session) return;
                    profiles[kind] = null;
                    refresh();
                }});
            }
        };
        try {
            if (kind == OEM) {
                Class.forName(HANDSFREE).getMethod("getProxy", Context.class, BluetoothProfile.ServiceListener.class)
                        .invoke(null, app, listener);
            } else {
                adapter.getProfileProxy(app, listener, kind == HEADSET ? BluetoothProfile.HEADSET : BluetoothProfile.A2DP);
            }
        } catch (Exception ignored) { /* optional Bluetooth stack */ }
        catch (LinkageError ignored) { /* vendor API absent */ }
    }

    private void close(int kind, BluetoothProfile profile) {
        if (profile == null) return;
        try {
            if (kind == OEM) profile.getClass().getMethod("closeProxy").invoke(profile);
            else adapter.closeProfileProxy(kind == HEADSET ? BluetoothProfile.HEADSET : BluetoothProfile.A2DP, profile);
        } catch (Exception ignored) {}
        catch (LinkageError ignored) {}
    }

    private static boolean isPhone(BluetoothDevice device) {
        if (device == null) return false;
        try {
            BluetoothClass type = device.getBluetoothClass();
            return type != null && type.getMajorDeviceClass() == BluetoothClass.Device.Major.PHONE;
        } catch (RuntimeException ignored) { return false; }
    }

    private void refresh() {
        if (!started) return;
        connected.clear();
        uniqueName = "";
        try {
            if (adapter.isEnabled()) {
                connected.addAll(aclPhones);
                for (int i = 0; i < profiles.length; i++) {
                    if (profiles[i] == null) continue;
                    try {
                        List<BluetoothDevice> devices = profiles[i].getConnectedDevices();
                        if (devices == null) continue;
                        for (BluetoothDevice d : devices) {
                            // The Broadcom hands-free client reports its connected phone gateways.
                            if (d != null && (i == OEM || isPhone(d))) connected.add(d);
                        }
                    } catch (RuntimeException ignored) {}
                }
                addConnectedBondedPhones();
                if (connected.size() == 1) {
                    String name = connected.iterator().next().getName();
                    if (name != null) uniqueName = name.replaceAll("[\\p{Cc}\\p{Cf}]", "").trim();
                }
            } else aclPhones.clear();
        } catch (SecurityException ignored) {
            connected.clear();
        }
        changed.run();
    }

    private void addConnectedBondedPhones() {
        try {
            Method live = BluetoothDevice.class.getMethod("isConnected");
            Set<BluetoothDevice> bonded = adapter.getBondedDevices();
            if (bonded == null) return;
            for (BluetoothDevice d : bonded) {
                if (isPhone(d) && Boolean.TRUE.equals(live.invoke(d))) connected.add(d);
            }
        } catch (Exception ignored) { /* method unavailable on some KitKat stacks */ }
    }
}
