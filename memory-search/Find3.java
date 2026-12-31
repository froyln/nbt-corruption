import net.minecraft.nbt.*;import net.minecraft.world.level.chunk.storage.*;import java.io.*;import java.nio.file.*;import java.util.*;
/** Whole block must be emitted while input is still pending: block end between last flush and raw 65274. */
public class Find3 extends Find2{
 static String[] rec={"minecraft:stone","minecraft:glass"};static int kc=308;static int[] nx={};
 static int zeros(byte[] raw){int k=Splice.find(raw,ascii(key),0)+ascii(key).length;byte[] e=cat(new byte[]{11,0,12},ascii("CookingTimes"),new byte[]{0,0,0,4});return Splice.find(raw,e,k)+e.length-k;}

 static CompoundTag make3(){List<String> b=new ArrayList<>();for(int i=0;i<j1;i+=L)b.add(J1.substring(i,Math.min(j1,i+L)));for(int i=0;i<fp;i++)b.add(filler);if(fillLast>0)b.add(filler.substring(0,fillLast));
  for(int s=1;s>=0;s--){String t=twinText(s);b.add(t.substring(0,L));b.add(t.substring(L));}b.add(key);if(b.size()>100)throw new RuntimeException("pages "+b.size());
  ListTag i1=new ListTag();i1.add(Sim.book(0,b));ListTag i2=new ListTag();for(int s=0;s<PN;s++)i2.add(Sim.item(s,P[s][0],1+s%5));List<String> q=new ArrayList<>();for(int i=0;i<j2;i+=L)q.add(J2.substring(i,Math.min(j2,i+L)));i2.add(Sim.book(PN,q));
  CompoundTag f=new CompoundTag();f.putInt("x",1610);f.putInt("y",64);f.putInt("z",804);f.putString("id","minecraft:campfire");f.putBoolean("keepPacked",false);f.put("Items",new ListTag());f.putIntArray("CookingTimes",new int[4]);f.putIntArray("CookingTotalTimes",new int[4]);
  ListTag be=new ListTag();be.add(chest(1603,i1));for(int i=0;i<nx.length;i++)be.add(named(chest(1606+i,new ListTag()),nx[i]>0?pad(nx[i]):null));be.add(f);be.add(chest(1605,i2));Sim.R=new Random(5);return Sim.chunk(100,50,be,time);}
 static String describe(CompoundTag t){StringBuilder q=new StringBuilder();for(Tag b:t.getListOrEmpty("block_entities")){CompoundTag e=(CompoundTag)b;q.append("{x="+e.getIntOr("x",-1)+" "+e.getStringOr("id","?")+":");for(Tag i:e.getListOrEmpty("Items"))q.append(((CompoundTag)i).getStringOr("id","?").replace("minecraft:","")+",");q.append("} ");}return q+"status "+t.getStringOr("status","none")+" keys "+t.keySet();}
 public static void main(String[] a)throws Exception{net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();out=new PrintStream(new FileOutputStream(FileDescriptor.out),true);
  R=new Random(Long.parseLong(a[0]));long stop=System.nanoTime()+Long.parseLong(a[1])*1_000_000_000L;L=249;H=516;N=Files.readString(Path.of("narrow.txt"));filler="\u28ff".repeat(308);
  J1=junk(24000);J2=junk(24000);j1=8300;j2=6500;fp=38;fillLast=0;key=wide(kc);while(true){try{int n=DEC.length();for(int i=0;i<PN;i++)n+=10+P[i][0].length();if(n<=2*L)break;}finally{}PN--;}
  int want=-1;for(int k=1;k<=4&&want<0;k++){nx=new int[k];int z=zeros(raw(make3()))+11-k,d=H-z;if(d==0)want=0;else for(int m=1;m<=k;m++)if(d-15*m>=3*m&&d-15*m<=126*m){int left=d-15*m;for(int i=0;i<m;i++){int v=i==m-1?left:Math.min(126,left-3*(m-1-i));nx[i]=v;left-=v;}want=0;break;}out.println("swallowed chests "+k+" base gap "+z+" need "+H+" names "+Arrays.toString(nx));}
  if(want<0)return;out.println("campfire order "+((CompoundTag)make3().getListOrEmpty("block_entities").get(1+nx.length)).keySet()+" gap now "+(zeros(raw(make3()))+11-nx.length));
  boolean ok=false;for(int it=0;it<25&&!ok;it++){CompoundTag c=make3();byte[] raw=raw(c),z=encode(c,0);int[] len=Splice.codeLengths(z);int k=Splice.find(raw,ascii(key),0),h=Find.rawAt(z,len,7682*8)-k,h2=Find.rawAt(z,len,8194*8)-k,be=Splice.walk(z,len,1<<30)[1];List<Integer> f=Find.flushes(c);int s=f.get(f.size()-1);
   out.println("hole "+h+".."+h2+" raw "+raw.length+" flush "+s+" block end "+be+" j1 "+j1+" j2 "+j2+" fp "+fp+"/"+fillLast);
   if(be<raw.length&&h>=20&&h<=110&&be>s+20&&be<65200&&raw.length>65600){ok=true;break;}
   if(h<20||h>110){j1+=Math.max(-300,Math.min(300,h-60));if(it%3!=2)continue;}
   if(be>=raw.length){j2+=300;continue;}
   int bs=-1,bf=fp,bl=fillLast;for(int p=44;p<53;p++)for(int l=0;l<308;l+=20){fp=p;fillLast=l;try{CompoundTag e=make3();byte[] r=raw(e);List<Integer> g=Find.flushes(e);int s2=g.get(g.size()-1),b2=be+r.length-raw.length,sc=Math.min(b2-s2,Math.min(65200-b2,r.length-65600));if(sc>bs){bs=sc;bf=p;bl=l;}}catch(RuntimeException e){}}
   fp=bf;fillLast=bl;if(bs<0)j2-=100;}
  out.println("tuned "+ok);if(!ok)return;Tr.trace(make3(),out);
  TreeMap<Integer,Integer> hist=new TreeMap<>();Map<String,Integer> res=new TreeMap<>();int tries=0;
  while(System.nanoTime()<stop){tries++;key=wide(kc);CompoundTag c=make3();byte[] z=encode(c,1);if(z==null){res.merge("failed mid-write",1,Integer::sum);continue;}
   byte[] raw=raw(c),o=loose(z);List<Integer> f=Find.flushes(c);int s=f.get(f.size()-1),lost=2*raw.length-s-o.length;hist.merge(lost,1,Integer::sum);if(lost!=H)continue;
   String m;try{CompoundTag t=NbtIo.read(new DataInputStream(new ByteArrayInputStream(o)));m="PARSED "+describe(t);
     String real;try(DataInputStream di=new DataInputStream(RegionFileVersion.VERSION_DEFLATE.wrap(new ByteArrayInputStream(z)))){NbtIo.read(di);real="GAME-STREAM OK";}catch(Throwable e){real="game stream "+e;}m=real+" "+m;
     Files.write(Path.of("hit"+a[0]+".z"),z);NbtIo.write(c,Path.of("hit"+a[0]+".nbt"));}
   catch(Throwable e){Throwable x=e;while(x.getCause()!=null)x=x.getCause();m="length right, but "+x.getClass().getSimpleName()+": "+String.valueOf(x.getMessage()).replaceAll("[^ -~]","?").replaceAll("\\d+","#");m=m.substring(0,Math.min(110,m.length()));}
   res.merge(m,1,Integer::sum);}
  out.println("tries "+tries+" near target "+hist.subMap(H-12,true,H+12,true)+" range "+(hist.isEmpty()?"":hist.firstKey()+".."+hist.lastKey()));res.forEach((k,v)->out.println(v+"  "+k));}}
