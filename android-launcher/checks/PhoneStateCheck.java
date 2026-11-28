package kr.drive.home;

/** Protocol availability and confirmed Bluetooth identity are independent signals. */
public final class PhoneStateCheck {
    private static int count;
    private static void check(boolean known, boolean cp, boolean aa, String active, boolean bt, String btName,
                              String expectedName, String expectedMode, boolean chooser) {
        PhoneState s = PhoneState.current(known,cp,aa,active,bt,btName);
        if (!s.caption.equals(expectedName) || !s.mode.equals(expectedMode) || s.choose != chooser)
            throw new AssertionError("Unexpected phone state " + s.caption + " " + s.mode);
        count++;
    }
    public static void main(String[] args) {
        check(true,false,false,"",false,"","","",false);
        check(false,false,false,"",false,"","연결 정보 없음","",false);
        check(true,false,false,"",true,"내 휴대폰","내 휴대폰","Bluetooth",false);
        check(true,false,false,"",true,"","","Bluetooth",false);
        check(true,true,false,"",false,"","","Apple CarPlay",false);
        check(true,true,false,"",true,"내 휴대폰","내 휴대폰","Apple CarPlay",false);
        check(true,false,true,"",true,"운전자 폰","운전자 폰","Android Auto",false);
        check(true,true,true,"",true,"내 휴대폰","내 휴대폰","연결 방식 선택",true);
        check(true,true,true,PhoneState.ANDROID,true,"업무 폰","업무 폰","Android Auto",false);
        check(true,true,true,PhoneState.CARPLAY,false,"","","Apple CarPlay",false);
        check(true,false,true,PhoneState.CARPLAY,false,"","","Android Auto",false);
        check(false,false,false,PhoneState.CARPLAY,false,"","","Apple CarPlay",false);
        check(false,false,false,PhoneState.ANDROID,true,"내 휴대폰","내 휴대폰","Android Auto",false);
        check(true,false,false,PhoneState.ANDROID,false,"","","",false);
        check(false,false,false,"",true,"휴대폰","휴대폰","Bluetooth",false);
        System.out.println(count + " connection checks passed");
    }
}
