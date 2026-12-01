package br.com.forttilo.hy300.controle;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.*;
/** Ferramenta de teste: encaminha stdin/stdout ao socket Unix do adbd, sem abrir TCP no Android. */
public class AndroidSocketBridge {
 public static void main(String[] args)throws Exception{
  try(LocalSocket socket=new LocalSocket()){
   socket.connect(new LocalSocketAddress("hy300_forttilo_adb",LocalSocketAddress.Namespace.ABSTRACT));
   Thread send=new Thread(()->{try{copy(System.in,socket.getOutputStream());socket.shutdownOutput();}catch(Exception ignored){}});send.setDaemon(true);send.start();
   copy(socket.getInputStream(),System.out);
  }
 }
 static void copy(InputStream in,OutputStream out)throws IOException{byte[]buf=new byte[32768];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);out.flush();}}
}
