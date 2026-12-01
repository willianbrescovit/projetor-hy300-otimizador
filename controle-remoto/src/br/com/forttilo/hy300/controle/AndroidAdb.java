package br.com.forttilo.hy300.controle;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.*;
import java.nio.charset.StandardCharsets;
/** Canal Unix abstrato do adbd: não abre nenhuma porta TCP administrativa. */
final class AndroidAdb {
 static final String NAME="hy300_forttilo_adb";
 static byte[] run(String command,boolean binary)throws IOException {
  try(LocalSocket socket=new LocalSocket()){
   socket.connect(new LocalSocketAddress(NAME,LocalSocketAddress.Namespace.ABSTRACT));
   socket.setSoTimeout(12000);
   return LocalAdb.exchange(new DataInputStream(socket.getInputStream()),socket.getOutputStream(),command,binary);
  }
 }
 static String shell(String command)throws IOException{return new String(run(command,false),StandardCharsets.UTF_8).trim();}
}
