import java.io.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;
/** Watch2 seconds pid file... : classify every distinct save of the big files */
public class Watch2{public static void main(String[] a)throws Exception{long cap=8096L<<Integer.getInteger("g",10),end=System.nanoTime()+Long.parseLong(a[0])*1_000_000_000L;long pid=Long.parseLong(a[1]);Map<String,Integer> m=new TreeMap<>();Map<String,Object> seen=new HashMap<>();long dead=0;
 while(System.nanoTime()<end){Thread.sleep(15);if(ProcessHandle.of(pid).isEmpty()){if(dead==0)dead=System.nanoTime();if(System.nanoTime()-dead>2_000_000_000L)break;}
  for(int i=2;i<a.length;i++){Path p=Path.of(a[i]);try{Object k=Files.readAttributes(p,"unix:ino,lastModifiedTime").toString();if(k.equals(seen.get(a[i])))continue;byte[] z=Files.readAllBytes(p);seen.put(a[i],k);String s;boolean ok=true;Inflater f=new Inflater();f.setInput(z);byte[] o=new byte[1<<16];try{while(!f.finished()){if(f.inflate(o)==0&&f.needsInput()){ok=false;break;}}}catch(DataFormatException e){ok=false;}f.end();
   s=(a[i].contains("entities")?"entities ":"chunk ")+(ok?"normal":z.length<=cap?"cut off":"HOLE");m.merge(s,1,Integer::sum);if(!ok)Files.copy(p,p.resolveSibling("bad-"+System.nanoTime()),StandardCopyOption.REPLACE_EXISTING);}catch(IOException e){}}}
 System.out.println("saves "+m);}}
