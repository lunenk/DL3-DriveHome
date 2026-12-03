"""Exercise the real CarServices entry calls with controlled OEM responses, without a car."""
import os
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
sdk = os.environ['PLATFORM_JAR']
fixtures = {
'android/content/Context.java': '''package android.content;
public class Context {
 public Intent opened; public boolean serviceMissing;
 public android.content.pm.PackageManager getPackageManager(){return null;}
 public void startActivity(Intent i){opened=i;}
 public ComponentName startService(Intent i){opened=i;return serviceMissing?null:new ComponentName();}
}''',
'android/content/ComponentName.java': '''package android.content;
public class ComponentName { public String value;
 public static ComponentName unflattenFromString(String s){ComponentName c=new ComponentName();c.value=s;return c;}
}''',
'android/content/Intent.java': '''package android.content;
public class Intent {
 public static final String ACTION_MAIN="main",CATEGORY_HOME="home"; public static final int FLAG_ACTIVITY_NEW_TASK=1;
 public String action,pkg,key; public int reason; public ComponentName component;
 public Intent(String a){action=a;} public Intent setPackage(String p){pkg=p;return this;}
 public Intent putExtra(String k,int n){key=k;reason=n;return this;}
 public Intent setComponent(ComponentName c){component=c;return this;}
 public Intent setClassName(String p,String c){return this;} public Intent addCategory(String c){return this;}
 public Intent addFlags(int f){return this;} public String getAction(){return action;}
 public String getStringExtra(String k){return null;}
}''',
'kr/drive/home/PhoneLink.java': '''package kr.drive.home;
class PhoneLink {boolean hasBluetoothPhone(){return false;} String bluetoothName(){return "";}}''',
'com/hkmc/mode/ModeManager.java': '''package com.hkmc.mode;
import android.content.Context;
public class ModeManager {
 public static int launch,change; public static boolean failLaunch,acceptChange;
 public ModeManager(Context c){} public int[] getAvailableMediaModes(){return new int[]{0x74};}
 public void launchMode(int mode,boolean front){if(mode!=0x74||!front)throw new AssertionError();launch++;if(failLaunch)throw new IllegalStateException();}
 public Boolean changeMode(Integer mode){if(mode!=0x74)throw new AssertionError();change++;return acceptChange;}
}''',
'kr/drive/home/ProjectionEntryCheck.java': '''package kr.drive.home;
import android.content.*; import com.hkmc.mode.ModeManager;
public class ProjectionEntryCheck {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  Context c=new Context();CarServices car=new CarServices(c);
  car.startPhone(true);check(ModeManager.launch==1&&ModeManager.change==0&&c.opened==null);
  ModeManager.failLaunch=true;ModeManager.acceptChange=true;
  car.startPhone(true);check(ModeManager.launch==2&&ModeManager.change==1&&c.opened==null);
  ModeManager.acceptChange=false;car.startPhone(true);
  check(c.opened.action.equals("com.hkmc.intent.action.GPM_SHORTCUT")&&c.opened.pkg.equals(PhoneState.ANDROID)
      &&c.opened.key.equals("com.hkmc.mode.EXTRA_SHORTCUT_REASON")&&c.opened.reason==3);
  c.serviceMissing=true;boolean failed=false;try{car.startPhone(true);}catch(IllegalStateException e){failed=true;}check(failed);
  car.carplay=true;car.startPhone(false);check(c.opened.component.value.equals("com.daudio.app.dipo/.ui.DipoActivity"));
  car.carplay=false;car.startPhone(false);check(c.opened.component.value.endsWith("/.settings.ui.DeviceConnectionSettings"));
  check(ModeManager.launch==4&&ModeManager.change==3);
  System.out.println("6 AA/CarPlay entry cases passed (OEM calls simulated)");
 }
}'''}
with tempfile.TemporaryDirectory() as tmp:
    temp = Path(tmp)
    sources = []
    for name, text in fixtures.items():
        path = temp / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding='utf-8')
        sources.append(str(path))
    sources += [str(ROOT / 'android-launcher/src/kr/drive/home' / name) for name in ['CarServices.java','PhoneState.java']]
    subprocess.run(['javac','-encoding','UTF-8','-cp',sdk,'-d',str(temp),*sources],check=True)
    subprocess.run(['java','-cp',str(temp)+os.pathsep+sdk,'kr.drive.home.ProjectionEntryCheck'],check=True)
