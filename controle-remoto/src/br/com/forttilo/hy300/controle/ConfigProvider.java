package br.com.forttilo.hy300.controle;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
/** Configuração entre os dois APKs, protegida pela assinatura de instalação. */
public class ConfigProvider extends ContentProvider {
 public boolean onCreate(){return true;}
 public Bundle call(String method,String arg,Bundle extras){
  getContext().enforceCallingOrSelfPermission("br.com.forttilo.hy300.controle.ACCESS_CONTROL","Painel sem assinatura autorizada");
  Context c=getContext();
  if("start".equals(method)){c.getSharedPreferences("control",0).edit().putBoolean("enabled",true).apply();BootJobs.schedule(c,BootJobs.FIRST);c.startForegroundService(new Intent(c,RemoteService.class));}
  else if("stop".equals(method)){c.getSharedPreferences("control",0).edit().putBoolean("enabled",false).apply();BootJobs.cancel(c);c.stopService(new Intent(c,RemoteService.class));}
  else if("forget".equals(method))RemoteService.forget(c);
  else if(!"status".equals(method))throw new IllegalArgumentException("Método desconhecido");
  Bundle r=new Bundle();r.putBoolean("enabled",c.getSharedPreferences("control",0).getBoolean("enabled",false));r.putString("url",RemoteService.address());r.putString("pin",RemoteService.pin);r.putString("state",RemoteService.state);return r;
 }
 public String getType(Uri uri){return null;}
 public Cursor query(Uri uri,String[]p,String s,String[]a,String order){throw new UnsupportedOperationException();}
 public Uri insert(Uri uri,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri uri,String s,String[]a){throw new UnsupportedOperationException();}
 public int update(Uri uri,ContentValues v,String s,String[]a){throw new UnsupportedOperationException();}
}
