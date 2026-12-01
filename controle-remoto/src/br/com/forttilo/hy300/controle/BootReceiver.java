package br.com.forttilo.hy300.controle;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())&&!Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()))return;if(c.getSharedPreferences("control",0).getBoolean("enabled",false)){BootJobs.schedule(c,BootJobs.FIRST);c.startForegroundService(new Intent(c,RemoteService.class));}}
}
