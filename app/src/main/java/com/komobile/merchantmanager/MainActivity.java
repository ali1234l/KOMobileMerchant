package com.komobile.merchantmanager;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.graphics.Color;
import android.widget.*;
import android.view.View;
import android.text.InputType;
import java.util.*;
import java.text.DateFormat;

public class MainActivity extends Activity {
 private SharedPreferences prefs;
 private LinearLayout layout;
 private EditText ids,prices,hours;
 private TextView status,step,report;
 private int phase=0,index=0;
 private List<String> accounts=new ArrayList<>();
 private final String[] active={"Oyuna ilgili ID ile giriş yap.","Slave Merchant'a bas.","Go To My Merchant'a bas.","Close My Slave Merchant'a bas.","L > Take All Back ile satış eşyalarını geri al.","Başlangıçtan 10 metre içinde uygun konum bul; diğer pazarlara 2 metre yakın olmamalı.","Slave Merchant aç; yalnızca tanımlı eşyaları birim fiyatlarıyla ekle (genellikle 9).","Fiyatları ve pazarın açık olduğunu kontrol et.","Oyunu kapat; sonraki ID için yeniden aç."};
 private final String[] expired={"Oyuna ilgili ID ile giriş yap.","L > Take All Back ile satış eşyalarını geri al.","Başlangıçtan 10 metre içinde uygun konum bul; diğer pazarlara 2 metre yakın olmamalı.","Slave Merchant aç; yalnızca tanımlı eşyaları birim fiyatlarıyla ekle (genellikle 9).","Fiyatları ve pazarın açık olduğunu kontrol et.","Oyunu kapat; sonraki ID için yeniden aç."};
 private String[] flow=active;
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("manager",MODE_PRIVATE);
  ScrollView scroll=new ScrollView(this);layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(32,24,32,40);scroll.addView(layout);setContentView(scroll);
  title("KO Merchant Manager"); label("0.1 TEST • Manuel işlem takibi ve ekran uyumluluğu. Otomatik oyun kontrolü henüz etkin değil.");
  label("Hesap ID'leri (her satıra bir tane)");ids=edit("ID001\nID002",prefs.getString("ids",""),true);
  label("Eşya ve birim fiyat (her satır: eşya=fiyat)");prices=edit("Örnek eşya=1000000",prefs.getString("prices",""),true);
  label("Süre bilinmiyorsa kontrol aralığı (saat)");hours=edit("10",prefs.getString("hours","10"),false);hours.setInputType(InputType.TYPE_CLASS_NUMBER);
  button("Ayarları kaydet",()->{if(save())show("Kaydedildi.");});
  button("OTOMATİK MOD / kalibrasyon",()->startActivity(new Intent(this,AutoActivity.class)));
  title("Hesap sırası");status=label("");step=label("");render();
  button("Aktif pazar akışını başlat",()->start(true));
  button("Süresi dolmuş pazar akışını başlat",()->start(false));
  button("Adımı tamamladım",()->{if(accounts.isEmpty()||index>=accounts.size())return;if(phase<flow.length-1){phase++;render();}else show("Pazar doğrulandıysa aşağıdaki onayı kullan.");});
  button("Pazar açık: onayla ve sonraki hesaba geç",()->finishAccount(true));
  button("Başarısız: sonraki hesaba geç",()->finishAccount(false));
  button("Durdur / sırayı sıfırla",()->{phase=0;index=0;render();});
  title("Android ekran testi");label("İzni aç, ardından testi başlat ve 8 saniye içinde oyuna geç. Test sadece bilinen etiketleri arar ve ekran görüntüsü iznini sınar; görüntü kaydetmez. Şifre girerken kullanma.");
  button("Erişilebilirlik ayarları",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
  button("8 saniye sonra ekranı test et",()->{if(GameProbe.instance==null){show("Önce erişilebilirlik servisini etkinleştir.");return;}prefs.edit().putString("probe","Test başlatıldı").apply();GameProbe.instance.probe();show("Şimdi oyuna geç.");});
  report=label(prefs.getString("probe","Henüz test yok."));
  button("Test sonucunu yenile",()->report.setText(prefs.getString("probe","Henüz test yok.")));
 }
 @Override protected void onResume(){super.onResume();if(report!=null)report.setText(prefs.getString("probe","Henüz test yok."));}
 private void title(String s){TextView t=label(s);t.setTextSize(23);t.setTextColor(Color.rgb(20,45,75));t.setPadding(0,18,0,8);}
 private TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(16);t.setPadding(0,8,0,8);layout.addView(t);return t;}
 private EditText edit(String hint,String value,boolean multi){EditText e=new EditText(this);e.setHint(hint);e.setText(value);e.setSingleLine(!multi);if(multi)e.setMinLines(3);layout.addView(e);return e;}
 private void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());layout.addView(b);}
 private void show(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 private boolean save(){
  LinkedHashSet<String> unique=new LinkedHashSet<>();for(String x:ids.getText().toString().split("\\r?\\n"))if(!x.trim().isEmpty())unique.add(x.trim());
  if(unique.isEmpty()){show("En az bir ID ekle.");return false;}
  HashSet<String> names=new HashSet<>();for(String line:prices.getText().toString().split("\\r?\\n")){if(line.trim().isEmpty())continue;String[] pair=line.split("=",2);try{if(pair.length!=2||pair[0].trim().isEmpty()||!names.add(pair[0].trim())||Long.parseLong(pair[1].trim())<=0)throw new Exception();}catch(Exception e){show("Geçersiz/tekrarlanan birim fiyat: "+line);return false;}}
  if(names.isEmpty()){show("En az bir eşya fiyatı ekle.");return false;}
  try{int h=Integer.parseInt(hours.getText().toString());if(h<1||h>48)throw new Exception();}catch(Exception e){show("Kontrol aralığı 1–48 saat olmalı.");return false;}
  prefs.edit().putString("ids",ids.getText().toString()).putString("prices",prices.getText().toString()).putString("hours",hours.getText().toString()).apply();accounts=new ArrayList<>(unique);index=0;phase=0;render();return true;
 }
 private void start(boolean isActive){if(accounts.isEmpty()&&!save())return;flow=isActive?active:expired;phase=0;render();}
 private void render(){if(status==null||step==null)return;if(accounts.isEmpty()){for(String x:prefs.getString("ids","").split("\\r?\\n"))if(!x.trim().isEmpty()&&!accounts.contains(x.trim()))accounts.add(x.trim());}if(index>=accounts.size()){status.setText(accounts.isEmpty()?"Henüz hesap eklenmedi.":"Hesap sırası bitti.");step.setText("");return;}String id=accounts.get(index);long last=prefs.getLong("last:"+id,0);String check=last==0?"—":DateFormat.getDateTimeInstance().format(new Date(last+Long.parseLong(prefs.getString("hours","10"))*3600000L));status.setText((index+1)+" / "+accounts.size()+"  •  "+id+"\nSonuç: "+prefs.getString("state:"+id,"Bekliyor")+"\nTahmini sonraki kontrol: "+check);step.setText("Adım "+(phase+1)+"/"+flow.length+": "+flow[phase]);}
 private void finishAccount(boolean ok){if(index>=accounts.size())return; if(ok&&phase<flow.length-1){show("Önce bütün adımları tamamla.");return;}String id=accounts.get(index);SharedPreferences.Editor e=prefs.edit().putString("state:"+id,ok?"Kullanıcı doğruladı":"Başarısız");if(ok)e.putLong("last:"+id,System.currentTimeMillis());e.apply();index++;phase=0;render();}
}
