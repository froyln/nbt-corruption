import net.minecraft.nbt.*;import net.minecraft.world.level.*;import net.minecraft.world.level.chunk.storage.*;import java.io.*;import java.nio.file.*;import java.util.*;
/** Steady shortage, one big growth. Big dir growth(10 = 8 to 16 MB) freeMB seconds alone|pair */
public class Big extends Oom{
 static CompoundTag mk(int n,int seed){byte[] b=new byte[n];Random r=new Random(seed);r.nextBytes(b);for(int i=0;i<n;i++)b[i]&=63;CompoundTag c=new CompoundTag();c.putString("Status","minecraft:full");c.putByteArray("d",b);return c;}
 static byte[] enc(CompoundTag c,int g,int f){Buf b=new Buf(g,f);try(DataOutputStream d=new DataOutputStream(RegionFileVersion.VERSION_DEFLATE.wrap(b))){try{NbtIo.write(c,d);}catch(OutOfMemoryError e){return null;}}catch(Throwable e){}return b.committed?Arrays.copyOfRange(b.toByteArray(),5,b.size()):null;}
 static volatile boolean go=true;static volatile Object sink;
 static byte[] rd(Path d)throws IOException{return Files.readAllBytes(d.resolve("c.100.50.mcc"));}
 public static void main(String[] a)throws Exception{net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();out=new PrintStream(new FileOutputStream(FileDescriptor.out),true);
  int g=Integer.parseInt(a[1]);long cap=8096L<<g;Path dir=Path.of(a[0]);Files.createDirectories(dir);
  // size whose crossing lands in the last flush with input pending
  int n=(int)(cap*8/6.02)-2000;byte[] full=null,hole=null,cut=null;for(int t=0;t<60;t++,n+=700){CompoundTag c=mk(n,1);byte[] h=enc(c,g,1),u=enc(c,g,0);if(h!=null&&h.length>cap-5&&u.length-h.length>400){full=u;hole=h;cut=enc(c,g,9);break;}}
  if(hole==null){out.println("no size found");Runtime.getRuntime().halt(1);}
  int fl=full.length,hl=hole.length,cl=cut==null?-1:cut.length;int fh=Arrays.hashCode(full),hh=Arrays.hashCode(hole),ch=Arrays.hashCode(cut);full=hole=cut=null;
  CompoundTag c=mk(n,1),small=mk(2000000,7);var pos=new ChunkPos(100,50);
  var st=new RegionFileStorage(new RegionStorageInfo("t",Level.NETHER,"chunk"),dir,false);Path d2=dir.resolve("b");Files.createDirectories(d2);var st2=new RegionFileStorage(new RegionStorageInfo("t",Level.END,"chunk"),d2,false);st.write(pos,small);
  long max=Runtime.getRuntime().maxMemory();List<byte[]> hold=new ArrayList<>(40000);long want=Long.parseLong(a[2])<<20;
  while(true){System.gc();long fr=max-Runtime.getRuntime().totalMemory()+Runtime.getRuntime().freeMemory();if(fr-want<1<<20)break;for(long k=(fr-want)/65536*9/10+1;k>0;k--)hold.add(new byte[65500]);}
  int[] churnFail={0};Thread h=new Thread(()->{Random r=new Random();while(go){try{for(int i=0;i<20;i++)sink=new byte[2000+r.nextInt(6000)];Thread.sleep(1);}catch(OutOfMemoryError e){churnFail[0]++;}catch(Exception e){}}});h.setDaemon(true);h.start();
  if(a[4].equals("pair")){Thread p=new Thread(()->{Random r=new Random();while(go)try{st2.write(pos,c);Thread.sleep(r.nextInt(30));}catch(Throwable e){}});p.setDaemon(true);p.start();}
  Map<String,Integer> m=new TreeMap<>();long end=System.nanoTime()+Long.parseLong(a[3])*1_000_000_000L;int s=0;
  while(System.nanoTime()<end){boolean f=false;try{st.write(pos,small);}catch(Throwable e){continue;}
   try{s++;st.write(pos,c);}catch(Throwable e){f=true;}
   String k=null;for(int t=0;t<100&&k==null;t++)try{long L=Files.size(dir.resolve("c.100.50.mcc"));int x=hash(dir.resolve("c.100.50.mcc"));k=x==fh?"full":x==hh?"HOLE (one piece lost, rest saved)":x==ch?"cut off (all retries failed)":L<cap/2?"old save kept":"other, length "+(L-cap);}catch(Throwable e){Thread.sleep(5);}
   m.merge((f?"failed: ":"ok: ")+k,1,Integer::sum);}
  go=false;out.println("["+a[4]+" free "+a[2]+"MB] saves "+s+" small-allocation failures "+churnFail[0]+" "+m+"  lengths full-cap "+(fl-cap)+" hole-cap "+(hl-cap)+" cut-cap "+(cl-cap));Runtime.getRuntime().halt(0);}
 static byte[] io=new byte[8192];static int hash(Path p)throws IOException{int x=1;try(RandomAccessFile r=new RandomAccessFile(p.toFile(),"r")){int k;while((k=r.read(io))>0)for(int i=0;i<k;i++)x=31*x+io[i];}return x;}
}
