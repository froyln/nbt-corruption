import net.minecraft.nbt.*;import net.minecraft.world.level.*;import net.minecraft.world.level.chunk.storage.*;
import java.io.*;import java.nio.file.*;import java.util.*;
/** inject: real wrap + real NbtIo, buffer refuses to grow `fails` times at growth number g. real: genuine heap exhaustion. */
public class Oom{
 static PrintStream out;
 static class Buf extends ByteArrayOutputStream{int cap=8096,g=0,target,fails;boolean committed;
  Buf(int t,int f){super(1<<20);target=t;fails=f;for(int i=0;i<5;i++)super.write(0);}
  void need(int l){while(count+l>cap){if(g==target&&fails>0){fails--;throw new OutOfMemoryError("injected");}cap*=2;g++;}}
  public void write(byte[] b,int o,int l){need(l);super.write(b,o,l);} public void write(int b){need(1);super.write(b);}
  public void close(){committed=true;}}
 static String classify(byte[] z,CompoundTag want){try{CompoundTag t=NbtIo.read(new DataInputStream(RegionFileVersion.VERSION_DEFLATE.wrap(new ByteArrayInputStream(z))));return t.equals(want)?"identical":"READABLE BUT DIFFERENT";}catch(Throwable e){Throwable c=e;while(c.getCause()!=null)c=c.getCause();return "unreadable ("+c.getClass().getSimpleName()+")";}}
 static CompoundTag make(List<String> t,int pad,long time){CompoundTag c=Sim.chunk(100,50,Sim.chest(t),time);long[] l=new long[pad];Random r=new Random(pad);for(int i=0;i<pad;i++)l[i]=r.nextLong();c.putLongArray("structures",l);return c;}
 public static void main(String[] a)throws Exception{net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();out=new PrintStream(new FileOutputStream(FileDescriptor.out),true);
  List<String> t=Files.readAllLines(Path.of("we2/t0"));
  if(a[0].equals("inject")){TreeMap<String,Integer> m=new TreeMap<>();Map<String,String> ex=new HashMap<>();
   long stop=System.nanoTime()+45_000_000_000L;int part=Integer.parseInt(a[1]),n=0;for(int pad=part*9;pad<4200&&System.nanoTime()<stop;pad+=36,n++){CompoundTag c=make(t,pad,1000);for(int g=0;g<4;g++)for(int f=1;f<=3;f++){Buf b=new Buf(g,f);boolean inNbt=false,threw=false;
     try(DataOutputStream d=new DataOutputStream(RegionFileVersion.VERSION_DEFLATE.wrap(b))){try{NbtIo.write(c,d);}catch(OutOfMemoryError e){inNbt=true;throw e;}}catch(OutOfMemoryError e){threw=true;}
     if(!threw)continue; String k="fails="+f+(inNbt?" during write":" during final flush")+": "+(b.committed?"SAVED, "+classify(Arrays.copyOfRange(b.toByteArray(),5,b.size()),c):"not saved, old chunk kept");
     m.merge(k,1,Integer::sum);ex.putIfAbsent(k,"pad "+pad+" growth "+g);}}
   out.println("sizes "+n);m.forEach((k,v)->out.println(v+"  "+k+"   first: "+ex.get(k)));return;}
  Path d=Files.createTempDirectory(Path.of("."),"oom");var info=new RegionStorageInfo("t",Level.END,"chunk");var pos=new ChunkPos(100,50);TreeMap<String,Integer> m=new TreeMap<>();
  long end=System.nanoTime()+Long.parseLong(a[1])*1_000_000_000L;CompoundTag[] cs=new CompoundTag[4];for(int i=0;i<4;i++)cs[i]=make(t,Integer.parseInt(a[2])+i*170,1000+i);
  Thread hog=new Thread(()->{Object[] h=new Object[1<<20];Random r=new Random();while(true){int n=0;try{while(n<h.length)h[n++]=new byte[a[3].equals("big")?100000:256+r.nextInt(3000)];}catch(OutOfMemoryError e){}long s=System.nanoTime()+r.nextInt(a[3].equals("big")?60000000:3000000);while(System.nanoTime()<s)Thread.onSpinWait();try{Arrays.fill(h,0,n/(1+r.nextInt(20)),null);Thread.sleep(r.nextInt(a[3].equals("big")?60:3));Arrays.fill(h,null);}catch(Throwable e){}}});hog.setDaemon(true);hog.start();
  CompoundTag last=null;int saves=0;var st=new RegionFileStorage(info,d,false);
  while(System.nanoTime()<end){CompoundTag c=cs[saves%4];String k;try{saves++;try{st.write(pos,c);k="no error";}catch(Throwable e){k=e.getClass().getSimpleName();}
    String s=null;for(int i=0;i<200&&s==null;i++)try{CompoundTag r=st.read(pos);s=r==null?"missing":r.equals(c)?"new chunk intact":last!=null&&r.equals(last)?"old chunk kept":"READABLE BUT DIFFERENT";}catch(OutOfMemoryError e){Thread.sleep(1);}catch(Exception e){Throwable q=e;while(q.getCause()!=null)q=q.getCause();s=q instanceof OutOfMemoryError?null:"unreadable ("+q.getClass().getSimpleName()+")";}catch(Throwable e){}
    if(s==null)s="could not check";m.merge(k+" -> "+s,1,Integer::sum);if(s.startsWith("new"))last=c;else if(!s.startsWith("old"))last=null;}catch(Throwable e){}}
  out.println("saves "+saves);m.forEach((k,v)->out.println(v+"  "+k));}}
