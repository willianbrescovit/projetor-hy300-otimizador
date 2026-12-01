package br.com.forttilo.hy300.controle;
import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
/** Protocolo ADB local. Não implementa autenticação RSA; nunca desativa autenticação do aparelho. */
final class LocalAdb {
 static final int CNXN=0x4e584e43,OPEN=0x4e45504f,WRTE=0x45545257,OKAY=0x59414b4f,CLSE=0x45534c43,AUTH=0x48545541;
 static byte[] run(String command,boolean binary)throws IOException {
  try(Socket socket=new Socket()) {
   socket.connect(new InetSocketAddress("127.0.0.1",5555),1500);socket.setSoTimeout(12000);
   DataInputStream in=new DataInputStream(socket.getInputStream());OutputStream out=socket.getOutputStream();
   return exchange(in,out,command,binary);
  }
 }
 static byte[] exchange(DataInputStream in,OutputStream out,String command,boolean binary)throws IOException {
   send(out,CNXN,0x01000001,262144,"host::\0".getBytes(StandardCharsets.UTF_8));
   Packet p=read(in);if(p.type==AUTH)throw new IOException("ADB exige autorização RSA; modo local não compatível");
   if(p.type!=CNXN)throw new IOException("Resposta ADB inválida");
   send(out,OPEN,1,0,((binary?"exec:":"shell:")+command+"\0").getBytes(StandardCharsets.UTF_8));
   ByteArrayOutputStream result=new ByteArrayOutputStream();
   while(true){p=read(in);if(p.type==CLSE)break;if(p.type==WRTE){if(result.size()+p.data.length>8388608)throw new IOException("Saída muito grande");result.write(p.data);send(out,OKAY,1,p.a,new byte[0]);}}
   return result.toByteArray();
 }
 static String shell(String command)throws IOException{return new String(run(command,false),StandardCharsets.UTF_8).trim();}
 static String quote(String text){return "'"+text.replace("'","'\\''")+"'";}
 static void send(OutputStream out,int type,int a,int b,byte[]data)throws IOException{
  int sum=0;for(byte v:data)sum+=v&255;
  ByteBuffer h=ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);h.putInt(type).putInt(a).putInt(b).putInt(data.length).putInt(sum).putInt(~type);out.write(h.array());out.write(data);out.flush();
 }
 static Packet read(DataInputStream in)throws IOException{
  byte[]header=new byte[24];in.readFully(header);ByteBuffer h=ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
  Packet p=new Packet();p.type=h.getInt();p.a=h.getInt();h.getInt();int length=h.getInt();h.getInt();int magic=h.getInt();
  if(length<0||length>1048576||magic!=~p.type)throw new IOException("Pacote ADB inválido");p.data=new byte[length];in.readFully(p.data);return p;
 }
 static class Packet{int type,a;byte[]data;}
}
