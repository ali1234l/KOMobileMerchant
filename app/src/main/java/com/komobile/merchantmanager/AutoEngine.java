package com.komobile.merchantmanager;

import android.accessibilityservice.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

public class AutoEngine {
 final GameProbe service;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final Handler main=new Handler(Looper.getMainLooper());
 final TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
 volatile boolean running=false;
 volatile String status="Hazır";
 private String pkg,id,secret;
 private JSONObject cfg;
 private Map<String,String> prices;
 private double[] origin;
 private int listed;
 private View stopView;
 AutoEngine(GameProbe s){service=s;}
 void status(String s){status=s;service.getSharedPreferences("manager",0).edit().putString("autoStatus",s).apply();}
 void stop(){running=false;status("Durdurma istendi");}
 void close(){stop();worker.shutdownNow();recognizer.close();}
 void start(String packageName,List<String> ids,String password,Map<String,String> p,JSONObject plan){
  if(running)return;
  pkg=packageName;secret=password;prices=new LinkedHashMap<>(p);cfg=plan;running=true;
  main.post(()->showStop());
  worker.execute(()->{try{
   JSONArray login=cfg.getJSONArray("login"),renew=cfg.getJSONArray("renew"),exit=cfg.getJSONArray("exit");
   for(int i=0;i<ids.size();i++){
    check();id=ids.get(i);origin=null;listed=0;status("Hesap "+(i+1)+"/"+ids.size()+": giriş");
    launch();run(login);status("Hesap "+(i+1)+": pazar yenileme");run(renew);
    if(listed==0)throw new Exception("Hiçbir satış eşyası doğrulanmadı");
    if(!cfg.has("success"))throw new Exception("Pazar başarı etiketi tanımlanmamış");
    waitText(cfg.getString("success"),20);
    service.getSharedPreferences("manager",0).edit().putLong("last:"+id,System.currentTimeMillis()).putString("state:"+id,"Otomasyon doğruladı").apply();
    status("Hesap "+(i+1)+": çıkış");run(exit);
    forceStop();
   }
   if(ids.size()==1)service.getSharedPreferences("manager",0).edit().putString("trialOk",pkg+"|"+cfg.toString()+"|"+prices.toString()).apply();
   status("Tüm hesaplar tamamlandı");
  }catch(Exception e){status(running?"Durdu: "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()):"Durduruldu");}
  finally{running=false;secret=null;id=null;main.post(()->hideStop());}});
 }
 void showStop(){try{
  android.widget.Button b=new android.widget.Button(service);b.setText("KO DURDUR");b.setOnClickListener(v->stop());
  WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
  lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;
  ((WindowManager)service.getSystemService(Context.WINDOW_SERVICE)).addView(b,lp);stopView=b;
 }catch(Exception e){stop();}}
 void hideStop(){if(stopView!=null){try{((WindowManager)service.getSystemService(Context.WINDOW_SERVICE)).removeView(stopView);}catch(Exception ignored){}stopView=null;}}
 void check()throws Exception{if(!running||Thread.currentThread().isInterrupted())throw new Exception("Durduruldu");}
 void pause(long ms)throws Exception{for(long end=SystemClock.elapsedRealtime()+ms;SystemClock.elapsedRealtime()<end;){check();Thread.sleep(Math.min(200,Math.max(1,end-SystemClock.elapsedRealtime())));}}
 <T>T ui(Callable<T> c)throws Exception{FutureTask<T> f=new FutureTask<>(c);main.post(f);return f.get(8,TimeUnit.SECONDS);}
 String foreground()throws Exception{return ui(()->{AccessibilityNodeInfo n=service.getRootInActiveWindow();return n==null?"":String.valueOf(n.getPackageName());});}
 void game()throws Exception{check();String f=foreground();if(!pkg.equals(f))throw new Exception("Oyun ön planda değil: "+f);}
 void launch()throws Exception{check();ui(()->{if(Build.VERSION.SDK_INT>=33){service.getPackageManager().getLaunchIntentSenderForPackage(pkg).sendIntent(service,0,null,null,null);}else{Intent i=service.getPackageManager().getLaunchIntentForPackage(pkg);if(i==null)throw new Exception("Oyun bulunamadı");i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);service.startActivity(i);}return null;});for(int i=0;i<40;i++){pause(500);if(pkg.equals(foreground()))return;}throw new Exception("Oyun açılmadı");}
 Bitmap capture()throws Exception{
  check();CompletableFuture<Bitmap> f=new CompletableFuture<>();
  main.post(()->service.takeScreenshot(Display.DEFAULT_DISPLAY,service.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
   @Override public void onSuccess(AccessibilityService.ScreenshotResult s){try{Bitmap h=Bitmap.wrapHardwareBuffer(s.getHardwareBuffer(),s.getColorSpace());if(h==null)throw new Exception("Ekran okunamadı");Bitmap copy=h.copy(Bitmap.Config.ARGB_8888,false);h.recycle();f.complete(copy);}catch(Exception e){f.completeExceptionally(e);}finally{s.getHardwareBuffer().close();}}
   @Override public void onFailure(int error){f.completeExceptionally(new Exception("Ekran görüntüsü engellendi/hata "+error));}
  }));
  Bitmap b=f.get(10,TimeUnit.SECONDS);check();return b;
 }
 static class Frame implements AutoCloseable{
  final Bitmap bitmap; final Text text;
  Frame(Bitmap b,Text t){bitmap=b;text=t;}
  public void close(){bitmap.recycle();}
  Rect match(String expr)throws Exception{Pattern pat=Pattern.compile(expr,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);Rect result=null;
   for(Text.TextBlock block:text.getTextBlocks())for(Text.Line line:block.getLines()){
    if(pat.matcher(line.getText().trim()).matches()&&line.getBoundingBox()!=null){if(result!=null)throw new Exception("Ekran etiketi birden fazla: "+expr);result=line.getBoundingBox();}
   }return result;
  }
 }
 Frame frame()throws Exception{game();Bitmap b=capture();try{return new Frame(b,Tasks.await(recognizer.process(InputImage.fromBitmap(b,0)),12,TimeUnit.SECONDS));}catch(Exception e){b.recycle();throw e;}}
 boolean exists(String expr)throws Exception{try(Frame f=frame()){return f.match(expr)!=null;}}
 Rect waitText(String expr,int sec)throws Exception{long end=SystemClock.elapsedRealtime()+sec*1000L;while(SystemClock.elapsedRealtime()<end){check();try(Frame f=frame()){Rect r=f.match(expr);if(r!=null)return r;}pause(450);}throw new Exception("Beklenen ekran etiketi yok: "+expr);}
 void gesture(float x,float y,float xx,float yy,long ms)throws Exception{
  game();CompletableFuture<Boolean> f=new CompletableFuture<>();Path path=new Path();path.moveTo(x,y);if(x!=xx||y!=yy)path.lineTo(xx,yy);
  main.post(()->{if(!running){f.complete(false);return;}boolean ok=service.dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,ms)).build(),new AccessibilityService.GestureResultCallback(){@Override public void onCompleted(GestureDescription g){f.complete(true);}@Override public void onCancelled(GestureDescription g){f.complete(false);}},main);if(!ok)f.complete(false);});
  if(!f.get(ms+5000,TimeUnit.MILLISECONDS))throw new Exception("Dokunma başarısız");pause(500);
 }
 void tap(String label)throws Exception{Rect r=waitText(label,12);gesture(r.centerX(),r.centerY(),r.centerX(),r.centerY(),80);}
 void point(JSONObject o)throws Exception{waitText(o.getString("guard"),10);try(Frame f=frame()){float x=(float)(o.getDouble("x")*f.bitmap.getWidth()),y=(float)(o.getDouble("y")*f.bitmap.getHeight());if(x<0||y<0||x>=f.bitmap.getWidth()||y>=f.bitmap.getHeight())throw new Exception("Koordinat sınır dışında");gesture(x,y,x,y,80);}}
 AccessibilityNodeInfo editable(AccessibilityNodeInfo n){if(n==null)return null;if(n.isEditable()&&n.isFocused())return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo a=editable(n.getChild(i));if(a!=null)return a;}return null;}
 void type(String val,boolean password)throws Exception{
  game();boolean ok=ui(()->{AccessibilityNodeInfo n=editable(service.getRootInActiveWindow());if(n==null)return false;
   Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,val);
   if(!n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args))return false;
   if(password)return true;
   n.refresh();return n.getText()!=null&&val.contentEquals(n.getText());});
  if(!ok)throw new Exception("Giriş alanı Android tarafından okunamadı/doğrulanamadı");pause(350);
 }
 double[] pos()throws Exception{String re=cfg.optString("coordRegex","");if(re.isEmpty())throw new Exception("10 m kontrolü için koordinat kalibrasyonu gerekli");
  try(Frame f=frame()){Matcher m=Pattern.compile(re,Pattern.CASE_INSENSITIVE).matcher(f.text.getText());if(!m.find()||m.groupCount()<2)throw new Exception("Oyun koordinatı okunamadı");double a=Double.parseDouble(m.group(1).replace(',','.')),b=Double.parseDouble(m.group(2).replace(',','.'));if(m.find())throw new Exception("Koordinat belirsiz");return new double[]{a,b};}}
 void move(JSONObject o)throws Exception{
  if(origin==null)throw new Exception("Başlangıç koordinatı alınmadı");double scale=cfg.optDouble("metersPerUnit",0);if(!(scale>0))throw new Exception("Metre ölçeği kalibre edilmedi");
  double[] before=pos();if(Math.hypot(before[0]-origin[0],before[1]-origin[1])*scale>7.0)throw new Exception("Arama güvenlik sınırı");
  try(Frame f=frame()){JSONArray a=o.getJSONArray("from"),b=o.getJSONArray("to");long ms=o.optLong("ms",150);if(ms<50||ms>250)throw new Exception("Hareket darbesi sınırı");gesture((float)(a.getDouble(0)*f.bitmap.getWidth()),(float)(a.getDouble(1)*f.bitmap.getHeight()),(float)(b.getDouble(0)*f.bitmap.getWidth()),(float)(b.getDouble(1)*f.bitmap.getHeight()),ms);}
  pause(400);double[] after=pos();if(Math.hypot(after[0]-origin[0],after[1]-origin[1])*scale>10)throw new Exception("10 m sınırı aşıldı; pazar kurulmadı");
 }
 void run(JSONArray steps)throws Exception{for(int i=0;i<steps.length();i++){check();JSONObject o=steps.getJSONObject(i);String op=o.getString("op");switch(op){
  case "wait":pause(Math.min(30000,o.getLong("ms")));break;
  case "tap":tap(o.getString("text"));break;
  case "point":point(o);break;
  case "expect":waitText(o.getString("text"),o.optInt("seconds",15));break;
  case "id":type(id,false);break;
  case "password":type(secret,true);break;
  case "back":game();ui(()->service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK));pause(450);break;
  case "if":run(o.getJSONArray(exists(o.getString("text"))?"then":"else"));break;
  case "origin":origin=pos();break;
  case "move":move(o);break;
  case "items":sell(o);break;
  case "nearby":search(o);break;
  default:throw new Exception("Bilinmeyen işlem: "+op);
 }}}
 void search(JSONObject o)throws Exception{
  if(origin==null)throw new Exception("Başlangıç koordinatı alınmadı");double scale=cfg.optDouble("metersPerUnit",0);if(!(scale>0))throw new Exception("Metre ölçeği kalibre edilmedi");double[] current=pos();if(Math.hypot(current[0]-origin[0],current[1]-origin[1])*scale>10)throw new Exception("Pazar başlangıç konumundan çok uzak");
  JSONArray attempts=o.getJSONArray("attempts");String blocked=o.getString("blocked"),open=o.getString("open");
  for(int i=0;i<=attempts.length();i++){
   run(o.getJSONArray("try"));pause(700);
   if(exists(open))return;
   if(!exists(blocked))throw new Exception("Pazar yeri sonucu belirsiz");
   run(o.getJSONArray("dismiss"));if(i==attempts.length())break;move(attempts.getJSONObject(i));
  }throw new Exception("10 m içerisinde uygun yer bulunamadı");
 }
 // Icon crops are explicitly enrolled by the user. Never list an unknown icon.
 static int[] signature(Bitmap b,double x,double y,double w,double h)throws Exception{
  int l=(int)((x-w*.3)*b.getWidth()),t=(int)((y-h*.3)*b.getHeight()),r=(int)((x+w*.3)*b.getWidth()),d=(int)((y+h*.3)*b.getHeight());
  if(l<0||t<0||r>b.getWidth()||d>b.getHeight()||r<=l||d<=t)throw new Exception("Eşya örneği ekran dışında");
  Bitmap crop=Bitmap.createBitmap(b,l,t,r-l,d-t),small=Bitmap.createScaledBitmap(crop,12,12,true);int[] a=new int[144];small.getPixels(a,0,12,0,0,12,12);if(small!=crop)small.recycle();if(crop!=b)crop.recycle();return a;
 }
 static double diff(int[] a,int[] b){long sum=0;for(int i=0;i<a.length;i++)sum+=Math.abs(Color.red(a[i])-Color.red(b[i]))+Math.abs(Color.green(a[i])-Color.green(b[i]))+Math.abs(Color.blue(a[i])-Color.blue(b[i]));return sum/(a.length*3.0);}
 void captureForSetup(String packageName){
  if(running)return;running=true;pkg=packageName;status("12 saniye içinde satış ekranını aç");
  worker.execute(()->{try{pause(12000);game();try(Frame f=frame()){
    String t=f.text.getText().toLowerCase(Locale.ROOT);
    if(!t.contains("slave merchant")||!t.contains("cancel"))throw new Exception("Slave Merchant satış ekranı doğrulanamadı; tekrar dene");
    Bitmap copy=f.bitmap.copy(Bitmap.Config.ARGB_8888,false);
    if(copy==null)throw new Exception("Görüntü kopyalanamadı");
    SimpleActivity.replaceSnapshot(copy,packageName);status("Satış ekranı yakalandı. Eşyaları seç.");
   }}catch(Exception e){status("Ekran testi: "+e.getMessage());}finally{running=false;}});
 }
 void enroll(String packageName,String name,double x,double y,double w,double h){if(running)return;running=true;pkg=packageName;worker.execute(()->{try{status("8 saniye içinde eşya ekranına geç");pause(8000);game();Bitmap b=capture();try{int[] a=signature(b,x,y,w,h);JSONArray ar=new JSONArray();for(int v:a)ar.put(v);service.getSharedPreferences("manager",0).edit().putString("icon:"+name,ar.toString()).apply();status("Eşya örneği kaydedildi: "+name);}finally{b.recycle();}}catch(Exception e){status("Örnek alınamadı: "+e.getMessage());}finally{running=false;}});}
 void sell(JSONObject o)throws Exception{
  if(origin==null)throw new Exception("Başlangıç konumu yok");double[] now=pos();if(Math.hypot(now[0]-origin[0],now[1]-origin[1])*cfg.getDouble("metersPerUnit")>10)throw new Exception("Satış yeri 10 m dışında");waitText(o.getString("guard"),10);JSONArray g=o.getJSONArray("grid");double x=g.getDouble(0),y=g.getDouble(1),dx=g.getDouble(2),dy=g.getDouble(3),w=g.getDouble(6),h=g.getDouble(7);int cols=g.getInt(4),rows=g.getInt(5);if(cols<1||rows<1||cols*rows>60)throw new Exception("Envanter ızgarası geçersiz");
  Map<String,int[]> samples=new LinkedHashMap<>();for(String key:prices.keySet()){String raw=service.getSharedPreferences("manager",0).getString("icon:"+key,"");if(raw.isEmpty())throw new Exception("Eşya örneği eksik: "+key);JSONArray arr=new JSONArray(raw);if(arr.length()!=144)throw new Exception("Eşya örneği bozuk");int[] a=new int[144];for(int i=0;i<144;i++)a[i]=arr.getInt(i);samples.put(key,a);}
  for(int row=0;row<rows&&listed<9;row++)for(int col=0;col<cols&&listed<9;col++){
   check();double sx=x+col*dx,sy=y+row*dy;String best=null;double first=999,second=999;float px,py;
   try(Frame f=frame()){if(f.match(o.getString("guard"))==null)throw new Exception("Satış ekranı kayboldu");int[] a=signature(f.bitmap,sx,sy,w,h);for(Map.Entry<String,int[]> e:samples.entrySet()){double d=diff(a,e.getValue());if(d<first){second=first;first=d;best=e.getKey();}else if(d<second)second=d;}px=(float)(sx*f.bitmap.getWidth());py=(float)(sy*f.bitmap.getHeight());}
   if(best==null||first>15||second-first<6)continue;
   gesture(px,py,px,py,90);waitText(o.getString("pricePrompt"),10);run(o.getJSONArray("priceInput"));type(prices.get(best),false);run(o.getJSONArray("priceDone"));
   // Require the exact unit price still visible in the game's confirmation UI.
   waitText("(?:"+Pattern.quote(prices.get(best))+"|"+Pattern.quote(grouped(prices.get(best)))+")",8);
   run(o.getJSONArray("confirm"));waitText(o.getString("guard"),10);listed++;
  }
  if(listed==0)throw new Exception("Tanımlı satış eşyası bulunamadı");
 }
 String grouped(String n){return String.format(Locale.US,"%,d",Long.parseLong(n)).replace(',','.');}
 AccessibilityNodeInfo findNode(AccessibilityNodeInfo n,String...labels){if(n==null)return null;String t=String.valueOf(n.getText());for(String a:labels)if(a.equalsIgnoreCase(t))return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo a=findNode(n.getChild(i),labels);if(a!=null)return a;}return null;}
 boolean systemClick(String... labels)throws Exception{return ui(()->{AccessibilityNodeInfo root=service.getRootInActiveWindow();if(root==null||!"com.android.settings".contentEquals(root.getPackageName()))return false;AccessibilityNodeInfo n=findNode(root,labels);while(n!=null){if(n.isClickable())return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);n=n.getParent();}return false;});}
 void forceStop()throws Exception{
  check();String name=ui(()->String.valueOf(service.getPackageManager().getApplicationLabel(service.getPackageManager().getApplicationInfo(pkg,0))));
  ui(()->{Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg));i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);service.startActivity(i);return null;});pause(1200);
  boolean target=ui(()->{AccessibilityNodeInfo r=service.getRootInActiveWindow();return r!=null&&"com.android.settings".contentEquals(r.getPackageName())&&findNode(r,name)!=null;});
  if(!target||!systemClick("Force stop","Zorla durdur"))throw new Exception("Oyun kapatma düğmesi doğrulanamadı");pause(700);
  if(!systemClick("OK","Tamam","Force stop","Zorla durdur"))throw new Exception("Kapatma onayı bulunamadı");pause(1000);
 }
}
