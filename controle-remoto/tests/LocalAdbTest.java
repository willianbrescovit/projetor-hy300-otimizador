package br.com.forttilo.hy300.controle;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
/** Servidor ADB simulado: valida protocolo, erro AUTH e isolamento em loopback. */
public class LocalAdbTest {
 static void require(boolean v,String s){if(!v)throw new AssertionError(s);}
 static Thread daemon(ServerSocket ss,boolean auth){Thread t=new Thread(()->{try(Socket s=ss.accept()){
  DataInputStream in=new DataInputStream(s.getInputStream());OutputStream out=s.getOutputStream();
  LocalAdb.Packet p=LocalAdb.read(in);require(p.type==LocalAdb.CNXN,"handshake");
  if(auth){LocalAdb.send(out,LocalAdb.AUTH,1,0,new byte[20]);return;}
  LocalAdb.send(out,LocalAdb.CNXN,0x01000001,262144,"device::\0".getBytes(StandardCharsets.UTF_8));
  p=LocalAdb.read(in);require(new String(p.data,StandardCharsets.UTF_8).equals("shell:echo teste\0"),"comando esperado");
  LocalAdb.send(out,LocalAdb.OKAY,2,1,new byte[0]);LocalAdb.send(out,LocalAdb.WRTE,2,1,"ok\n".getBytes(StandardCharsets.UTF_8));
  require(LocalAdb.read(in).type==LocalAdb.OKAY,"ack");LocalAdb.send(out,LocalAdb.CLSE,2,1,new byte[0]);
 }catch(Exception e){throw new RuntimeException(e);}});t.start();return t;}
 public static void main(String[] args)throws Exception {
  try(ServerSocket ss=new ServerSocket(5555,1,InetAddress.getByName("127.0.0.1"))){Thread t=daemon(ss,false);require(LocalAdb.shell("echo teste").equals("ok"),"saída");t.join();}
  try(ServerSocket ss=new ServerSocket(5555,1,InetAddress.getByName("127.0.0.1"))){Thread t=daemon(ss,true);boolean rejected=false;try{LocalAdb.shell("echo teste");}catch(IOException e){rejected=e.getMessage().contains("RSA");}require(rejected,"AUTH deve recusar");t.join();}
  require(LocalAdb.quote("a'b").equals("'a'\\''b'"),"escape shell");
  System.out.println("OK: handshake, comando, ACK, resposta, AUTH recusado e aspas shell");
 }
}
