package br.com.forttilo.hy300.controle;
import android.app.job.*;
import android.content.*;
/** Inicialização persistente via JobScheduler para o firmware que bloqueia broadcasts de boot. */
public class BootJobs extends JobService {
 static final int FIRST=7101,SECOND=7102;
 static void schedule(Context c,int id){
  JobInfo job=new JobInfo.Builder(id,new ComponentName(c,BootJobs.class))
   .setPersisted(true).setMinimumLatency(30000).setOverrideDeadline(60000).build();
  if(c.getSystemService(JobScheduler.class).schedule(job)!=JobScheduler.RESULT_SUCCESS)
   android.util.Log.w("HY300Control","Agendamento de inicialização recusado");
 }
 static void cancel(Context c){JobScheduler j=c.getSystemService(JobScheduler.class);j.cancel(FIRST);j.cancel(SECOND);}
 public boolean onStartJob(JobParameters params){
  if(getSharedPreferences("control",0).getBoolean("enabled",false)){
   try{startForegroundService(new Intent(this,RemoteService.class));}
   catch(Exception e){android.util.Log.w("HY300Control","Tentativa de iniciar serviço: "+e.getClass().getSimpleName());}
   schedule(this,params.getJobId()==FIRST?SECOND:FIRST);
  }
  return false;
 }
 public boolean onStopJob(JobParameters params){return getSharedPreferences("control",0).getBoolean("enabled",false);}
}
