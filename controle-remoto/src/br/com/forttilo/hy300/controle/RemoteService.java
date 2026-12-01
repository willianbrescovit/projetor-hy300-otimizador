package br.com.forttilo.hy300.controle;
import android.app.*;
import android.content.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;

public class RemoteService extends Service {
 static volatile String state="Abra Ligar controle para começar",pin="----";
 static final SecureRandom random=new SecureRandom();
 static final String PROFILE="rockchip/rk3326_rgo/rk3326_rgo:11/RD2A.211001.002/eng.penggw.20251118.103857:userdebug/release-keys";
 static final Object commands=new Object();
 static RemoteService instance;
 ServerSocket server;
 ThreadPoolExecutor clients=new ThreadPoolExecutor(2,4,20,TimeUnit.SECONDS,new ArrayBlockingQueue<Runnable>(16));
 Set<String> tokens=new HashSet<>();int failures;long blockedUntil;volatile boolean ready=false,running=false;
 static String address(){try{for(Enumeration<NetworkInterface> e=NetworkInterface.getNetworkInterfaces();e.hasMoreElements();){NetworkInterface n=e.nextElement();if(!n.isUp()||n.isLoopback()||!(n.getName().startsWith("wlan")||n.getName().startsWith("eth")))continue;for(Enumeration<InetAddress>a=n.getInetAddresses();a.hasMoreElements();){InetAddress ip=a.nextElement();if(ip instanceof Inet4Address&&!ip.isLoopbackAddress())return "http://"+ip.getHostAddress()+":8080";}}}catch(Exception ignored){}return "Aguardando rede local";}
 static synchronized void forget(Context c){c.getSharedPreferences("control",0).edit().remove("tokens").apply();if(instance!=null){synchronized(instance){instance.tokens.clear();instance.rotatePin();}}}
 synchronized void rotatePin(){pin=String.format(Locale.US,"%04d",random.nextInt(10000));failures=0;}
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){super.onCreate();instance=this;rotatePin();tokens.addAll(getSharedPreferences("control",0).getStringSet("tokens",Collections.emptySet()));
  NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("remote","Controle HY300",NotificationManager.IMPORTANCE_LOW));
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent().setClassName("br.com.forttilo.hy300.painel","br.com.forttilo.hy300.painel.MainActivity"),PendingIntent.FLAG_IMMUTABLE);
  startForeground(1,new Notification.Builder(this,"remote").setSmallIcon(R.drawable.icone).setContentTitle("Controle HY300 ativo").setContentText("Abra para ver o endereço e o código").setContentIntent(open).setOngoing(true).build());
 }
 public int onStartCommand(Intent i,int flags,int id){if(!running){running=true;new Thread(this::serve,"hy300-http").start();}return START_STICKY;}
 void prepare(){
  if(!PROFILE.equals(Build.FINGERPRINT)){state="Firmware diferente do validado; comandos bloqueados";return;}
  try{
   // Este firmware permite setprop em SELinux permissivo. Somente socket Unix local.
   property("service.adb.listen_addrs","localabstract:"+AndroidAdb.NAME);
   property("service.adb.tcp.port","0");
   property("ctl.restart","adbd");
   for(int n=0;n<8&&running;n++){try{if(AndroidAdb.shell("echo forttilo_ok").equals("forttilo_ok")){ready=true;state="Pronto para controlar pelo celular";return;}}catch(IOException ignored){}Thread.sleep(700);}
   state="ADB interno não respondeu; comandos bloqueados";
  }catch(Exception e){state="Não foi possível preparar ADB protegido: "+e.getMessage();}
 }
 static void property(String key,String value)throws Exception{
  java.lang.Process p=new ProcessBuilder("/system/bin/setprop",key,value).redirectErrorStream(true).start();
  if(!p.waitFor(8,TimeUnit.SECONDS)){p.destroy();throw new IOException("tempo limite ao configurar o canal interno");}
  if(p.exitValue()!=0)throw new IOException("firmware não permite configurar canal interno");
 }
 void serve(){try{prepare();server=new ServerSocket(8080);server.setSoTimeout(3000);
  while(running){try{Socket s=server.accept();try{clients.execute(()->handle(s));}catch(RejectedExecutionException e){s.close();}}catch(SocketTimeoutException ignored){}}
 }catch(Exception e){state="Controle indisponível: "+e.getMessage();}finally{running=false;}}
 public void onDestroy(){running=false;ready=false;try{if(server!=null)server.close();}catch(Exception ignored){}clients.shutdownNow();instance=null;pin="----";state="Controle desligado";super.onDestroy();}
 static String line(InputStream in)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();for(int n=0;n<8192;n++){int ch=in.read();if(ch<0)throw new EOFException();if(ch==10)return b.toString("UTF-8").replace("\r","");b.write(ch);}throw new IOException("Linha HTTP grande");}
 static Map<String,String> form(String body)throws Exception{Map<String,String> f=new HashMap<>();for(String part:body.split("&")){String[]kv=part.split("=",2);if(kv.length==2)f.put(URLDecoder.decode(kv[0],"UTF-8"),URLDecoder.decode(kv[1],"UTF-8"));}return f;}
 synchronized boolean authorized(String cookie){if(cookie==null)return false;for(String c:cookie.split(";")){String[]s=c.trim().split("=",2);if(s.length==2&&s[0].equals("hy300")&&tokens.contains(s[1]))return true;}return false;}
 byte[] resource()throws IOException{try(InputStream in=getResources().openRawResource(R.raw.controle)){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[]p=new byte[4096];int n;while((n=in.read(p))!=-1)b.write(p,0,n);return b.toByteArray();}}
 void handle(Socket socket){try(Socket s=socket){if(!s.getInetAddress().isSiteLocalAddress()&&!s.getInetAddress().isLoopbackAddress())return;s.setSoTimeout(5000);InputStream in=new BufferedInputStream(s.getInputStream());OutputStream out=s.getOutputStream();String[] request=line(in).split(" ");if(request.length!=3)return;String method=request[0],path=request[1].split("\\?",2)[0];Map<String,String> h=new HashMap<>();int bytes=0;for(int n=0;n<40;n++){String l=line(in);bytes+=l.length();if(bytes>16384)return;if(l.isEmpty())break;int colon=l.indexOf(':');if(colon>0)h.put(l.substring(0,colon).trim().toLowerCase(Locale.ROOT),l.substring(colon+1).trim());}
  String host=h.get("host"),origin=h.get("origin");if(host==null||host.contains("\r")||host.contains("\n"))return;
  if(origin!=null&&!origin.equals("http://"+host)){reply(out,403,"text/plain","Origem bloqueada",null);return;}
  if("GET".equals(method)&&"/".equals(path)){reply(out,200,"text/html; charset=utf-8",resource(),null);return;}
  if("POST".equals(method)){
   if(h.containsKey("transfer-encoding")){reply(out,400,"text/plain","Requisição inválida",null);return;}
   int size=Integer.parseInt(h.getOrDefault("content-length","0"));if(size<0||size>4096){reply(out,413,"text/plain","Texto muito grande",null);return;}
   byte[]body=new byte[size];new DataInputStream(in).readFully(body);Map<String,String> f=form(new String(body,StandardCharsets.UTF_8));
   if("/pair".equals(path)){synchronized(this){if(System.currentTimeMillis()<blockedUntil){reply(out,429,"text/plain","Aguarde 30 segundos",null);return;}if(!pin.equals(f.get("code"))){if(++failures>=5){rotatePin();blockedUntil=System.currentTimeMillis()+30000;}reply(out,401,"text/plain","Código incorreto. Confira a tela do projetor.",null);return;}byte[]rand=new byte[24];random.nextBytes(rand);StringBuilder token=new StringBuilder();for(byte v:rand)token.append(String.format("%02x",v&255));if(tokens.size()>=10)tokens.clear();tokens.add(token.toString());getSharedPreferences("control",0).edit().putStringSet("tokens",new HashSet<>(tokens)).apply();failures=0;reply(out,200,"text/plain","Conectado","Set-Cookie: hy300="+token+"; HttpOnly; SameSite=Strict; Path=/; Max-Age=2592000\r\n");}return;}
   if(!authorized(h.get("cookie"))){reply(out,401,"text/plain","Digite o código novamente",null);return;}
   if(!ready){reply(out,503,"text/plain",state,null);return;}
   String cmd=null;
   if("/key".equals(path)){String key=f.get("key");Map<String,Integer> keys=new HashMap<>();String[]names={"up","down","left","right","ok","back","home","play","volup","voldown","delete","enter","search"};int[]codes={19,20,21,22,23,4,3,85,24,25,67,66,84};for(int n=0;n<names.length;n++)keys.put(names[n],codes[n]);if(keys.containsKey(key))cmd="input keyevent "+keys.get(key);}
   else if("/text".equals(path)){String text=f.getOrDefault("text","");if(text.length()>300||!text.matches("[\\x20-\\x7E]*")||text.contains("%")){reply(out,400,"text/plain","Use até 300 caracteres sem acentos, emojis ou %",null);return;}cmd="input text "+LocalAdb.quote(text.replace(" ","%s"));}
   else if("/tap".equals(path)){int[]d=size();cmd="input tap "+coord(f,"x",d[0])+" "+coord(f,"y",d[1]);}
   else if("/swipe".equals(path)){int[]d=size();cmd="input swipe "+coord(f,"x",d[0])+" "+coord(f,"y",d[1])+" "+coord(f,"x2",d[0])+" "+coord(f,"y2",d[1])+" 300";}
   if(cmd==null){reply(out,400,"text/plain","Comando inválido",null);return;}
   synchronized(commands){String result=AndroidAdb.shell(cmd);if(result.contains("Exception")||result.startsWith("Error"))throw new IOException("Android recusou o comando");}
   reply(out,200,"text/plain","OK",null);return;
  }
  if(!authorized(h.get("cookie"))){reply(out,401,"text/plain","Código necessário",null);return;}
  if("GET".equals(method)&&"/status".equals(path)){reply(out,200,"text/plain",state,null);return;}
  if("GET".equals(method)&&"/screen".equals(path)&&ready){reply(out,200,"image/png",AndroidAdb.run("screencap -p",true),null);return;}
  reply(out,404,"text/plain","Não encontrado",null);
 }catch(Exception e){android.util.Log.w("HY300Control","Requisição interrompida: "+e.getClass().getSimpleName());}}
 int[] size()throws IOException{String output=AndroidAdb.shell("wm size");java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d+)x(\\d+)").matcher(output);int w=1280,h=720;while(m.find()){w=Integer.parseInt(m.group(1));h=Integer.parseInt(m.group(2));}return new int[]{w,h};}
 static int coord(Map<String,String>f,String key,int dimension){double n=Double.parseDouble(f.getOrDefault(key,"-1"));if(!Double.isFinite(n)||n<0||n>1)throw new IllegalArgumentException();return Math.min(dimension-1,(int)(n*dimension));}
 static void reply(OutputStream out,int status,String type,String text,String extra)throws IOException{reply(out,status,type,text.getBytes(StandardCharsets.UTF_8),extra);}
 static void reply(OutputStream out,int status,String type,byte[]body,String extra)throws IOException{String headers="HTTP/1.1 "+status+" Result\r\nContent-Type: "+type+"\r\nContent-Length: "+body.length+"\r\nConnection: close\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nX-Frame-Options: DENY\r\n"+(extra==null?"":extra)+"\r\n";out.write(headers.getBytes(StandardCharsets.UTF_8));out.write(body);out.flush();}
}
