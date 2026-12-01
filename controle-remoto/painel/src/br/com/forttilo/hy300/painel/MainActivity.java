package br.com.forttilo.hy300.painel;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.widget.*;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.qrcode.*;
public class MainActivity extends Activity {
 TextView status;ImageView qr;Handler handler=new Handler();String previous="";
 Runnable refresh=new Runnable(){public void run(){
  Bundle data=call("status");String url=data.getString("url","Aguardando serviço");boolean enabled=data.getBoolean("enabled",false);
  status.setText((enabled?"Controle ligado":"Controle desligado")+"\n"+url+"\nCódigo: "+data.getString("pin","----")+"\n"+data.getString("state","Serviço não instalado")+"\nCelular no mesmo Wi-Fi. Abra o endereço ou leia o QR.");
  if(!url.equals(previous)&&url.startsWith("http")){try{BitMatrix bits=new QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,320,320);Bitmap bitmap=Bitmap.createBitmap(320,320,Bitmap.Config.RGB_565);for(int y=0;y<320;y++)for(int x=0;x<320;x++)bitmap.setPixel(x,y,bits.get(x,y)?Color.BLACK:Color.WHITE);qr.setImageBitmap(bitmap);previous=url;}catch(Exception ignored){}}
  handler.postDelayed(this,1500);
 }};
 Bundle call(String method){try{Bundle r=getContentResolver().call(android.net.Uri.parse("content://br.com.forttilo.hy300.controle.config"),method,null,null);return r==null?new Bundle():r;}catch(Exception e){Bundle r=new Bundle();r.putString("state","Instale também o Serviço Controle HY300");return r;}}
 public void onCreate(Bundle state){super.onCreate(state);
  LinearLayout row=new LinearLayout(this);row.setPadding(32,24,32,20);row.setOrientation(LinearLayout.HORIZONTAL);row.setBackgroundColor(Color.rgb(18,24,38));
  LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);ScrollView scroll=new ScrollView(this);scroll.addView(col);row.addView(scroll,new LinearLayout.LayoutParams(0,-1,2));
  TextView title=new TextView(this);title.setText("Controle HY300 Forttilo");title.setTextSize(27);col.addView(title);
  status=new TextView(this);status.setTextSize(18);status.setPadding(0,12,16,12);col.addView(status);
  Button start=new Button(this);start.setText("Ligar controle e iniciar com o projetor");col.addView(start);start.setOnClickListener(v->{call("start");});
  Button forget=new Button(this);forget.setText("Esquecer celulares e trocar código");col.addView(forget);forget.setOnClickListener(v->call("forget"));
  Button stop=new Button(this);stop.setText("Desligar controle");col.addView(stop);stop.setOnClickListener(v->{call("stop");});
  TextView note=new TextView(this);note.setText("Voltar retorna ao Projectivy. Nenhum APK é necessário no celular.\nUse apenas em rede local confiável.");note.setTextSize(14);col.addView(note);
  Button licenses=new Button(this);licenses.setText("Licenças e créditos");col.addView(licenses);licenses.setOnClickListener(v->{try{java.io.InputStream in=getResources().openRawResource(R.raw.licencas);java.io.ByteArrayOutputStream b=new java.io.ByteArrayOutputStream();byte[] part=new byte[4096];int n;while((n=in.read(part))!=-1)b.write(part,0,n);in.close();new AlertDialog.Builder(this).setTitle("Licenças e créditos").setMessage(new String(b.toByteArray(),"UTF-8")).setPositiveButton("Fechar",null).show();}catch(Exception ignored){}});
  qr=new ImageView(this);row.addView(qr,new LinearLayout.LayoutParams(320,320));setContentView(row);
  if(call("status").getBoolean("enabled",false))call("start");
 }
 protected void onResume(){super.onResume();handler.post(refresh);}
 protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
}
