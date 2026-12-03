package com.komobile.merchantmanager;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.regex.Pattern;

public class SimpleActivity extends Activity {
 static Bitmap snapshot;
 static String snapshotPackage="";
 private SharedPreferences prefs;
 private LinearLayout layout;
 private EditText ids,password,prices;
 private TextView gameLabel,status,ready;
 private String pkg="";
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable refresh=new Runnable(){public void run(){refreshStatus();handler.postDelayed(this,1000);}};
 static final String DEFAULT_PLAN="{\n  \"calibrated\": false,\n  \"coordRegex\": \"\",\n  \"metersPerUnit\": 0,\n  \"success\": \"CALIBRATE_SUCCESS_LABEL\",\n  \"login\": [\n    {\n      \"op\": \"tap\",\n      \"text\": \"(?:ID|User ID|Username|Account)\"\n    },\n    {\n      \"op\": \"id\"\n    },\n    {\n      \"op\": \"tap\",\n      \"text\": \"(?:Password|Şifre)\"\n    },\n    {\n      \"op\": \"password\"\n    },\n    {\n      \"op\": \"tap\",\n      \"text\": \"(?:Login|Log In|Giriş)\"\n    },\n    {\n      \"op\": \"expect\",\n      \"text\": \"CALIBRATE_SERVER_LABEL\",\n      \"seconds\": 30\n    },\n    {\n      \"op\": \"tap\",\n      \"text\": \"CALIBRATE_SERVER_LABEL\"\n    },\n    {\n      \"op\": \"tap\",\n      \"text\": \"CALIBRATE_CHARACTER_LABEL\"\n    },\n    {\n      \"op\": \"expect\",\n      \"text\": \"Inventory\",\n      \"seconds\": 40\n    }\n  ],\n  \"renew\": [\n    {\n      \"op\": \"origin\"\n    },\n    {\n      \"op\": \"tap\",\n      \"text\": \"Menu\"\n    },\n    {\n      \"op\": \"point\",\n      \"guard\": \"Private\",\n      \"x\": 0.88,\n      \"y\": 0.19\n    },\n    {\n      \"op\": \"tap\",\n      \"text\": \"Slave Merchant\"\n    },\n    {\n      \"op\": \"if\",\n      \"text\": \"Go To My Merchant\",\n      \"then\": [\n        {\n          \"op\": \"tap\",\n          \"text\": \"Go To My Merchant\"\n        },\n        {\n          \"op\": \"wait\",\n          \"ms\": 1500\n        },\n        {\n          \"op\": \"if\",\n          \"text\": \"Close My Slave Merchant\",\n          \"then\": [],\n          \"else\": [\n            {\n              \"op\": \"tap\",\n              \"text\": \"Slave Merchant\"\n            }\n          ]\n        },\n        {\n          \"op\": \"tap\",\n          \"text\": \"Close My Slave Merchant\"\n        }\n      ],\n      \"else\": [\n        {\n          \"op\": \"expect\",\n          \"text\": \"Cancel\"\n        },\n        {\n          \"op\": \"tap\",\n          \"text\": \"Cancel\"\n        }\n      ]\n    },\n    {\n      \"op\": \"point\",\n      \"guard\": \"Inventory\",\n      \"x\": 0.27,\n      \"y\": 0.04\n    },\n    {\n      \"op\": \"tap\",\n      \"text\": \"Take All Back\"\n    },\n    {\n      \"op\": \"if\",\n      \"text\": \"OK\",\n      \"then\": [\n        {\n          \"op\": \"tap\",\n          \"text\": \"OK\"\n        }\n      ],\n      \"else\": []\n    },\n    {\n      \"op\": \"point\",\n      \"guard\": \"Refresh\",\n      \"x\": 0.35,\n      \"y\": 0.08\n    },\n    {\n      \"op\": \"nearby\",\n      \"open\": \"Cancel\",\n      \"blocked\": \"CALIBRATE_DISTANCE_ERROR\",\n      \"try\": [\n        {\n          \"op\": \"tap\",\n          \"text\": \"Slave Merchant\"\n        }\n      ],\n      \"dismiss\": [\n        {\n          \"op\": \"tap\",\n          \"text\": \"CALIBRATE_DISMISS_LABEL\"\n        }\n      ],\n      \"attempts\": [\n        {\n          \"from\": [\n            0.15,\n            0.72\n          ],\n          \"to\": [\n            0.18,\n            0.72\n          ],\n          \"ms\": 150\n        },\n        {\n          \"from\": [\n            0.15,\n            0.72\n          ],\n          \"to\": [\n            0.15,\n            0.69\n          ],\n          \"ms\": 150\n        }\n      ]\n    },\n    {\n      \"op\": \"items\",\n      \"guard\": \"Cancel\",\n      \"grid\": [\n        0.395,\n        0.45,\n        0.043,\n        0.095,\n        7,\n        4,\n        0.043,\n        0.095\n      ],\n      \"pricePrompt\": \"Please enter the item's price\",\n      \"priceInput\": [],\n      \"priceDone\": [\n        {\n          \"op\": \"tap\",\n          \"text\": \"Tamam\"\n        }\n      ],\n      \"confirm\": [\n        {\n          \"op\": \"tap\",\n          \"text\": \"OK\"\n        }\n      ]\n    },\n    {\n      \"op\": \"tap\",\n      \"text\": \"OK\"\n    }\n  ],\n  \"exit\": []\n}";
 @Override public void onCreate(Bundle b){
  super.onCreate(b);prefs=getSharedPreferences("manager",0);pkg=prefs.getString("autoPackage","");
  ScrollView scroll=new ScrollView(this);layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(dp(20),dp(18),dp(20),dp(24));scroll.addView(layout);setContentView(scroll);
  TextView title=label("KO Merchant");title.setTextSize(29);title.setTextColor(Color.rgb(20,60,92));label("Slave Merchant • 10 m • 9 eşya");
  gameLabel=label("");button("Oyunu seç",()->chooseGame());detectGame();
  ids=field("Hesap ID'leri (her satıra bir ID)",prefs.getString("ids",""),true);ids.setMinLines(3);
  password=field("Ortak şifre","",false);password.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);password.setSaveEnabled(false);
  prices=field("Eşya = birim fiyat",prefs.getString("prices","2000 buff sc=499999\n350 ac sc=499999"),true);
  label("Fiyatları kontrol et. Örnek değerler değiştirilebilir.");
  ready=label("");button("İlk kurulum / oyun ve eşya tanıma",()->setup());
  Button start=button("OTOMATİK BAŞLAT",()->start());start.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(21,128,61)));start.setTextColor(Color.WHITE);
  Button stop=button("DURDUR",()->{if(GameProbe.instance!=null&&GameProbe.instance.auto!=null)GameProbe.instance.auto.stop();});stop.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(185,28,28)));stop.setTextColor(Color.WHITE);
  status=label("");refreshStatus();
 }
 @Override protected void onResume(){super.onResume();handler.removeCallbacks(refresh);handler.post(refresh);}
 @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(16);t.setPadding(0,dp(8),0,dp(4));layout.addView(t);return t;}
 EditText field(String title,String value,boolean multi){label(title);EditText e=new EditText(this);e.setText(value);e.setSingleLine(!multi);if(multi)e.setMinLines(2);layout.addView(e);return e;}
 Button button(String text,Runnable r){Button v=new Button(this);v.setText(text);v.setAllCaps(false);v.setOnClickListener(w->r.run());layout.addView(v);return v;}
 void msg(String s){new AlertDialog.Builder(this).setMessage(s==null?"Bilinmeyen hata":s).setPositiveButton("Tamam",null).show();}
 List<ResolveInfo> games(){
  Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> all=getPackageManager().queryIntentActivities(i,0);List<ResolveInfo> result=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(ResolveInfo r:all){String p=r.activityInfo.packageName;String name=r.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");String pp=p.toLowerCase(Locale.ROOT);if(!p.equals(getPackageName())&&(name.contains("komobile")||name.contains("knightonline")||pp.contains("komobile"))&&seen.add(p))result.add(r);}
  return result;
 }
 void detectGame(){List<ResolveInfo> g=games();boolean valid=false;for(ResolveInfo r:g)if(r.activityInfo.packageName.equals(pkg))valid=true;if(!valid){pkg="";if(g.size()==1)pkg=g.get(0).activityInfo.packageName;}if(!pkg.isEmpty())prefs.edit().putString("autoPackage",pkg).apply();gameLabel.setText(pkg.isEmpty()?"Oyun henüz seçilmedi":"Oyun: "+appName(pkg));}
 String appName(String p){try{return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(p,0)).toString();}catch(Exception e){return p;}}
 void chooseGame(){List<ResolveInfo> list=games();if(list.isEmpty()){msg("KO Mobile cihazda bulunamadı. Oyunun kurulu olduğunu kontrol et.");return;}String[] names=new String[list.size()];for(int i=0;i<names.length;i++)names[i]=list.get(i).loadLabel(getPackageManager()).toString();new AlertDialog.Builder(this).setTitle("KO Mobile").setItems(names,(d,n)->{pkg=list.get(n).activityInfo.packageName;prefs.edit().putString("autoPackage",pkg).apply();gameLabel.setText("Oyun: "+names[n]);refreshStatus();}).show();}
 AutoEngine engine()throws Exception{if(GameProbe.instance==null||GameProbe.instance.auto==null)throw new Exception("İlk kurulumdan erişilebilirlik iznini aç.");if(pkg.isEmpty())throw new Exception("Önce KO Mobile oyununu seç.");return GameProbe.instance.auto;}
 Map<String,String> priceMap()throws Exception{Map<String,String> p=new LinkedHashMap<>();for(String line:prices.getText().toString().split("\\r?\\n")){if(line.trim().isEmpty())continue;String[] a=line.split("=",2);if(a.length!=2||a[0].trim().isEmpty()||p.containsKey(a[0].trim()))throw new Exception("Eşya fiyatı biçimi: eşya=499999");long n=Long.parseLong(a[1].trim());if(n<=0)throw new Exception("Fiyat pozitif olmalı");p.put(a[0].trim(),Long.toString(n));}if(p.isEmpty())throw new Exception("En az bir eşya fiyatı gir.");return p;}
 List<String> accounts(){Set<String> a=new LinkedHashSet<>();for(String s:ids.getText().toString().split("\\r?\\n"))if(!s.trim().isEmpty())a.add(s.trim());return new ArrayList<>(a);}
 void persist(){prefs.edit().putString("ids",ids.getText().toString()).putString("prices",prices.getText().toString()).apply();}
 JSONObject configured()throws Exception{JSONObject j=new JSONObject(prefs.getString("autoPlan",DEFAULT_PLAN));if(!j.optBoolean("calibrated",false)||j.toString().contains("CALIBRATE")||j.optString("coordRegex","").isEmpty()||!(j.optDouble("metersPerUnit",0)>0))throw new Exception("Oyun giriş, pazar onayı ve 10 m ölçümü henüz doğrulanmadı. İlk kurulumdan oyun profilini tamamla.");return j;}
 String iconKey(String n){return "icon:"+n;}
 void refreshStatus(){if(status==null||ready==null)return;status.setText("Durum: "+prefs.getString("autoStatus","Hazır"));try{Map<String,String> p=priceMap();int count=0;for(String n:p.keySet())if(prefs.contains(iconKey(n)))count++;boolean calibrated=false;try{configured();calibrated=true;}catch(Exception ignored){}ready.setText("Kurulum: "+(GameProbe.instance!=null?"İzin açık":"İzin gerekli")+" • "+count+"/"+p.size()+" eşya tanımlı • "+(calibrated?"Oyun profili hazır":"Oyun profili doğrulanmadı"));}catch(Exception e){ready.setText("Fiyat listesini düzenle.");}}
 void setup(){persist();String[] options={"1. Erişilebilirlik iznini aç","2. Satış ekranını yakala (12 saniye)","3. Ekrandan eşyaları seç","4. Oyun profilini düzenle","5. Test / durum"};
 new AlertDialog.Builder(this).setTitle("İlk kurulum").setItems(options,(d,n)->{switch(n){case 0:startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));break;case 1:capture();break;case 2:selectProduct();break;case 3:profile();break;case 4:msg(prefs.getString("autoStatus","Henüz test yapılmadı."));break;}}).show();}
 void capture(){try{AutoEngine e=engine();if(e.running)throw new Exception("Bir işlem devam ediyor.");e.captureForSetup(pkg);msg("Tamam dedikten sonra 12 saniye içinde oyuna geç ve Slave Merchant satış envanterini aç. Şifre ekranını açma. Sonra bu uygulamaya dönüp Ekrandan eşyaları seç seçeneğine bas.");}catch(Exception e){msg(e.getMessage());}}
 static synchronized void replaceSnapshot(Bitmap b,String p){if(snapshot!=null&&!snapshot.isRecycled())snapshot.recycle();snapshot=b;snapshotPackage=p;}
 void selectProduct(){try{if(snapshot==null||snapshot.isRecycled()||!pkg.equals(snapshotPackage))throw new Exception("Önce satış ekranını yakala.");String[] names=priceMap().keySet().toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Hangi eşyayı tanıtacaksın?").setItems(names,(d,n)->crop(names[n])).show();}catch(Exception e){msg(e.getMessage());}}
 void crop(String name){if(snapshot==null||snapshot.isRecycled())return;
  Bitmap shot=snapshot;ImageView view=new ImageView(this);view.setImageBitmap(shot);view.setScaleType(ImageView.ScaleType.FIT_CENTER);view.setAdjustViewBounds(true);
  LinearLayout body=new LinearLayout(this);body.setOrientation(1);TextView hint=new TextView(this);hint.setText("Görüntüde "+name+" simgesinin sol üstünden sağ altına parmağını sürükle. Oyunda dokunma yapmaz.");hint.setPadding(dp(12),dp(12),dp(12),dp(12));body.addView(hint);body.addView(view,new LinearLayout.LayoutParams(-1,dp(330)));
  float[] start=new float[2];AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Eşyayı görüntüden seç").setView(body).setNegativeButton("Vazgeç",null).create();
  view.setOnTouchListener((v,event)->{Matrix inv=new Matrix();if(!view.getImageMatrix().invert(inv))return true;float[] p={event.getX(),event.getY()};inv.mapPoints(p);if(event.getAction()==MotionEvent.ACTION_DOWN){start[0]=p[0];start[1]=p[1];return true;}if(event.getAction()==MotionEvent.ACTION_UP){try{double x=(start[0]+p[0])/2/shot.getWidth(),y=(start[1]+p[1])/2/shot.getHeight(),w=Math.abs(start[0]-p[0])/shot.getWidth(),h=Math.abs(start[1]-p[1])/shot.getHeight();if(w<.004||h<.008||w>.10||h>.20)throw new Exception("Yalnızca tek eşya simgesini çerçevele.");int[] sig=AutoEngine.signature(shot,x,y,w,h);JSONArray a=new JSONArray();for(int pixel:sig)a.put(pixel);prefs.edit().putString(iconKey(name),a.toString()).apply();dialog.dismiss();refreshStatus();Toast.makeText(this,name+" tanıtıldı",Toast.LENGTH_SHORT).show();}catch(Exception ex){Toast.makeText(this,ex.getMessage(),Toast.LENGTH_LONG).show();}return true;}return true;});dialog.show();
 }
 void profile(){try{
  JSONObject j=new JSONObject(prefs.getString("autoPlan",DEFAULT_PLAN));
  // The video shows the merchant menu but not a verified map scale or success label.
  LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(16),0,dp(16),0);
  String[] labels={"Sunucu adı (girişten sonra seçim yoksa boş)","Karakter adı (seçim yoksa boş)","Pazar başarı mesajı (oyundaki tam metin)","Mesafe hatası (oyundaki tam metin)","Koordinat ölçeği: 1 oyun birimi kaç metre?"};
  String[] keys={"setupServer","setupCharacter","setupSuccess","setupBlocked","setupScale"};EditText[] fields=new EditText[labels.length];
  for(int i=0;i<labels.length;i++){TextView t=new TextView(this);t.setText(labels[i]);form.addView(t);fields[i]=new EditText(this);fields[i].setSingleLine(true);fields[i].setText(prefs.getString(keys[i],""));form.addView(fields[i]);}
  TextView note=new TextView(this);note.setText("Koordinatlar X: sayı Y: sayı biçiminde görünmeli. Ölçek veya başarı mesajı bilinmiyorsa otomatik hareketi başlatma. Ayrıntılı oyun akışı henüz cihazda doğrulanmadı.");form.addView(note);CheckBox confirmed=new CheckBox(this);confirmed.setText("Oyun ekranında bu bilgileri doğruladım");form.addView(confirmed);
  ScrollView sc=new ScrollView(this);sc.addView(form);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Oyun profili").setView(sc).setNegativeButton("Kapat",null).setPositiveButton("Kaydet",null).setNeutralButton("Gelişmiş", (a,c)->startActivity(new Intent(this,AutoActivity.class))).create();
  d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{try{
   String server=fields[0].getText().toString().trim(),character=fields[1].getText().toString().trim(),success=fields[2].getText().toString().trim(),blocked=fields[3].getText().toString().trim();double scale=Double.parseDouble(fields[4].getText().toString().trim().replace(',','.'));if(!confirmed.isChecked()||success.isEmpty()||blocked.isEmpty()||!Double.isFinite(scale)||scale<=0)throw new Exception("Önce gerçek oyun bilgileri doğrulanmalı.");
   JSONArray login=new JSONArray();JSONArray oldLogin=new JSONObject(DEFAULT_PLAN).getJSONArray("login");for(int i=0;i<5;i++)login.put(oldLogin.getJSONObject(i));if(!server.isEmpty()){login.put(new JSONObject().put("op","expect").put("text",Pattern.quote(server)).put("seconds",30));login.put(new JSONObject().put("op","tap").put("text",Pattern.quote(server)));}if(!character.isEmpty())login.put(new JSONObject().put("op","tap").put("text",Pattern.quote(character)));login.put(new JSONObject().put("op","expect").put("text","Inventory").put("seconds",40));
   j.put("login",login);j.put("success",Pattern.quote(success));j.put("coordRegex","(?is)X\\s*[:=]\\s*(-?\\d+(?:[.,]\\d+)?)\\s*[,; ]*Y\\s*[:=]\\s*(-?\\d+(?:[.,]\\d+)?)");j.put("metersPerUnit",scale);
   JSONArray renew=j.getJSONArray("renew");for(int i=0;i<renew.length();i++){JSONObject op=renew.getJSONObject(i);if("nearby".equals(op.optString("op"))){op.put("blocked",Pattern.quote(blocked));op.put("dismiss",new JSONArray().put(new JSONObject().put("op","tap").put("text","(?:OK|Tamam)")));}}
   // Still a preview: require the operator to validate the existing screen flow in advanced mode.
   j.put("calibrated",false);SharedPreferences.Editor e=prefs.edit().putString("autoPlan",j.toString());for(int i=0;i<keys.length;i++)e.putString(keys[i],fields[i].getText().toString());e.apply();d.dismiss();refreshStatus();msg("Profil bilgileri kaydedildi. Giriş ve satış akışının gerçek cihazda doğrulanması hâlâ gerekli; otomatik çalışma bu aşamada açılmadı.");
  }catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}}));d.show();
 }catch(Exception e){msg(e.getMessage());}}
 void start(){try{persist();AutoEngine a=engine();if(a.running)throw new Exception("Bir işlem devam ediyor.");List<String> list=accounts();if(list.isEmpty())throw new Exception("Hesap ID'lerini gir.");String pass=password.getText().toString();if(pass.isEmpty())throw new Exception("Ortak şifreyi gir.");Map<String,String> p=priceMap();for(String item:p.keySet())if(!prefs.contains(iconKey(item)))throw new Exception("İlk kurulumdan eşya simgesini tanıt: "+item);JSONObject plan=configured();new AlertDialog.Builder(this).setTitle("İlk deneme").setMessage("Gerçek cihazda doğrulanmamış akış. Önce yalnızca ilk hesabı çalıştır.").setNegativeButton("İptal",null).setPositiveButton("Tek hesapla dene",(d,n)->{a.start(pkg,Collections.singletonList(list.get(0)),pass,p,plan);password.setText("");}).setNeutralButton("Tüm hesaplar",(d,n)->new AlertDialog.Builder(this).setMessage("Tek hesap testini başarıyla yaptığından emin ol. "+list.size()+" hesap çalıştırılacak.").setNegativeButton("İptal",null).setPositiveButton("Başlat",(dd,nn)->{a.start(pkg,list,pass,p,plan);password.setText("");}).show()).show();
 }catch(Exception e){msg(e.getMessage());}}
}
