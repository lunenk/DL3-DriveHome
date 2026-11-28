package kr.drive.home;

/** A projection protocol and an independently observed Bluetooth phone need not share an identity. */
final class PhoneState {
    static final String CARPLAY = "com.daudio.app.dipo", ANDROID = "com.google.android.projection.sink";
    final String caption, mode;
    final boolean choose;
    private PhoneState(String caption, String mode, boolean choose) {
        this.caption = caption; this.mode = mode; this.choose = choose;
    }

    static PhoneState current(boolean known, boolean carplay, boolean androidAuto, String activePackage,
                              boolean bluetooth, String bluetoothName) {
        if (CARPLAY.equals(activePackage) && (!known || carplay)) {
            carplay = true; androidAuto = false;
        } else if (ANDROID.equals(activePackage) && (!known || androidAuto)) {
            carplay = false; androidAuto = true;
        }
        if (carplay && androidAuto) return new PhoneState(bluetooth ? bluetoothName : "", "연결 방식 선택", true);
        if (carplay || androidAuto) {
            String name = bluetooth ? bluetoothName : "";
            return new PhoneState(name, carplay ? "Apple CarPlay" : "Android Auto", false);
        }
        if (bluetooth) return new PhoneState(bluetoothName, "Bluetooth", false);
        return new PhoneState(known ? "" : "연결 정보 없음", "", false);
    }
}
