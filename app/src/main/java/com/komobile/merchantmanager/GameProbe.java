package com.komobile.merchantmanager;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.content.SharedPreferences;

public class GameProbe extends AccessibilityService {
 static volatile GameProbe instance;
 AutoEngine auto;
 private final Handler h = new Handler(Looper.getMainLooper());
 private static final String[] LABELS={"Slave Merchant","Go To My Merchant","Close My Slave Merchant","Take All Back"};
 @Override protected void onServiceConnected(){instance=this;auto=new AutoEngine(this);}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){}
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){instance=null;if(auto!=null)auto.close(); h.removeCallbacksAndMessages(null); super.onDestroy();}
 public void probe(){
  h.postDelayed(()->{
   SharedPreferences p=getSharedPreferences("manager",MODE_PRIVATE);
   AccessibilityNodeInfo root=getRootInActiveWindow();
   String pkg=root==null?"Okunamadı":String.valueOf(root.getPackageName());
   if(pkg.equals(getPackageName())) {p.edit().putString("probe","Oyun ön planda değildi; tekrar dene.").apply();return;}
   StringBuilder result=new StringBuilder("Ön plan paketi: "+pkg);
   for(String label:LABELS){boolean found=hasLabel(root,label,0);result.append("\n").append(label).append(": ").append(found?"okundu":"okunamadı");}
   final String base=result.toString();
   takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
    @Override public void onSuccess(ScreenshotResult s){s.getHardwareBuffer().close();p.edit().putString("probe",base+"\nEkran görüntüsü API: başarılı (görüntü saklanmadı)").apply();}
    @Override public void onFailure(int error){p.edit().putString("probe",base+"\nEkran görüntüsü API hata: "+error).apply();}
   });
  },8000);
 }
 private boolean hasLabel(AccessibilityNodeInfo n,String label,int depth){
  if(n==null||depth>35)return false;
  if(label.contentEquals(n.getText()==null?"":n.getText())||label.contentEquals(n.getContentDescription()==null?"":n.getContentDescription()))return true;
  for(int i=0;i<n.getChildCount();i++)if(hasLabel(n.getChild(i),label,depth+1))return true;
  return false;
 }
}
