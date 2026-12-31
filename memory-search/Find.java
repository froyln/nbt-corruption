import net.minecraft.nbt.*;import java.io.*;import java.nio.file.*;import java.util.*;
public class Find extends Hole{
 static PrintStream out; static int j1,j2; static String J1,J2;
 static List<String> split(String s){List<String> r=new ArrayList<>();for(int i=0;i<s.length();i+=250)r.add(s.substring(i,Math.min(s.length(),i+250)));return r;}
 static void set(){pre=split(J1.substring(0,j1));post=split(J2.substring(0,j2));}
 static int cStart(byte[] raw){byte[] m=cat(ascii("minecraft:chest"),new byte[1]);int last=0,p=0;while((p=Splice.find(raw,m,p))>=0){last=p;p++;} // C is the last chest; step back to its first tag
  int[] all=new int[5];int n=0;p=0;while((p=Splice.find(raw,m,p))>=0){if(n<5)all[n++]=p+m.length;p++;}return all[n-2];}
 static List<Integer> flushes(CompoundTag c)throws IOException{List<Integer> l=new ArrayList<>();int[] n={0};OutputStream rec=new OutputStream(){public void write(int b){l.add(n[0]++);}public void write(byte[] b,int o,int k){if(k>0){l.add(n[0]);n[0]+=k;}}};try(DataOutputStream d=new DataOutputStream(new BufferedOutputStream(rec))){NbtIo.write(c,d);}return l;}
 static int rawAt(byte[] z,int[] len,int bit){int lo=0,hi=70000;while(lo<hi){int m=(lo+hi)/2;if(Splice.walk(z,len,m)[0]<bit&&Splice.walk(z,len,m)[1]>=m)lo=m+1;else hi=m;}return lo;}
 static boolean tune(boolean log)throws IOException{
  for(int it=0;it<30;it++){set();CompoundTag c=build();byte[] raw=raw(c),z=encode(c,0);int[] len=Splice.codeLengths(z);int ks=Splice.find(raw,ascii(key),0),cs=cStart(raw);
   int hole=rawAt(z,len,7682*8)-ks,be=Splice.walk(z,len,1<<30)[1]-cs;
   List<Integer> f=flushes(c);int last=f.get(f.size()-1),near=0;for(int s:f)if(Math.abs(cs-8192-s)<Math.abs(cs-8192-near))near=s;int d=cs-near-8192;
   int iso=Splice.find(raw,ascii(x1.get(0)),0)-Splice.find(raw,ascii(J1.substring(0,40)),0);
   if(log)out.println("hole starts "+hole+" into key, block ends "+be+" after C ("+(raw.length-cs)+" left), last flush "+(last-cs)+", off by "+d+", isolation "+iso+", raw "+raw.length+" fill "+fillPages+"/"+fillLast);
   if(iso<32900){fillPages++;continue;}
   if(hole<15||hole>105){j1+=Math.max(-900,Math.min(900,hole-50))*3/4+(hole>50?1:-1);continue;}
   if(be<150||be>raw.length-cs-150){j2+=be-(raw.length-cs)/2;continue;}
   if(last==cs&&raw.length-cs<=8192)return true;
   if(Math.abs(d)>150){int bd=1<<30,bp=fillPages,bl=fillLast,p0=fillPages;for(int p=p0;p<p0+9;p++)for(int l=0;l<308;l+=11){fillPages=p;fillLast=l;CompoundTag e=build();byte[] r=raw(e);int q=cStart(r);for(int s:flushes(e))if(Math.abs(q-8192-s)<bd){bd=Math.abs(q-8192-s);bp=p;bl=l;}}fillPages=bp;fillLast=bl;continue;}
   j2-=d;}
  return false;}
 public static void main(String[] a)throws Exception{net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();out=new PrintStream(new FileOutputStream(FileDescriptor.out),true);
  R=new Random(Long.parseLong(a[0]));long stop=System.nanoTime()+Long.parseLong(a[1])*1_000_000_000L;
  StringBuilder n=new StringBuilder(Files.readString(Path.of("narrow.txt")));for(int i=0x2801;i<0x28ff;i++)n.append((char)i);N=n.toString();
  J1=junk(24000);J2=junk(24000);j1=8300;j2=5000;filler="\u28ff".repeat(308);fillPages=22;fillLast=0;key=wide(308);x1=new ArrayList<>();for(int l:new int[]{122,122,122,121,121})x1.add(junk(l));x2=List.of(junk(70),junk(70));
  boolean ok=tune(true);out.println("tuned "+ok+" pages "+(pre.size()+fillPages+1+7)+" post "+post.size());if(!ok)return;
  Tr.trace(build(),out);{CompoundTag c=build();byte[] g=encode(c,0),z=encode(c,1),o=loose(z),og=loose(g),raw=raw(c);int q=0;while(q<z.length&&z[q]==g[q])q++;int m=0;while(m<o.length&&o[m]==raw[m])m++;
   out.println("good "+g.length+" bad "+z.length+" same until "+q+"; decoded "+o.length+" good decoded "+og.length+" raw "+raw.length+" same until "+m+" key at "+Splice.find(raw,ascii(key),0));
   for(int h:new int[]{512,1024}){int e=q;while(e<z.length&&e+h<g.length&&z[e]==g[e+h])e++;out.println("hole "+h+" matches until "+e);}
   java.util.zip.Inflater i=new java.util.zip.Inflater(true);i.setInput(z,2,z.length-2);try{byte[] b=new byte[1];while(!i.finished()&&i.inflate(b)>0);out.println("finished "+i.finished());}catch(Exception e){out.println("error "+e.getMessage()+" at in "+i.getBytesRead());}}
  TreeMap<Integer,Integer> hist=new TreeMap<>();Map<String,Integer> res=new TreeMap<>();int tries=0;
  while(System.nanoTime()<stop){tries++;key=wide(308);CompoundTag c=build();byte[] z=encode(c,1);if(z==null){res.merge("failed mid-write",1,Integer::sum);continue;}
   byte[] raw=raw(c),o=loose(z);int cs=cStart(raw),H=2*raw.length-cs-o.length;hist.merge(H,1,Integer::sum);if(H!=SHIFT)continue;
   String s;try{CompoundTag t=NbtIo.read(new DataInputStream(new ByteArrayInputStream(o)));s="PARSED "+t.keySet().size()+" keys, block entities "+t.getListOrEmpty("block_entities").size();Files.write(Path.of("hit"+a[0]+".raw"),raw);Files.write(Path.of("hit"+a[0]+".z"),z);
     StringBuilder q=new StringBuilder();for(Tag b:t.getListOrEmpty("block_entities")){CompoundTag e=(CompoundTag)b;q.append("{x="+e.getIntOr("x",-1)+" "+e.getStringOr("id","?")+":");for(Tag i:e.getListOrEmpty("Items"))q.append(((CompoundTag)i).getStringOr("id","?").replace("minecraft:","")+",");q.append("} ");}
     if(!res.containsKey(s))out.println(s+" "+q+" status "+t.getStringOr("status","none")+" keys "+t.keySet());}catch(Throwable e){Throwable x=e;while(x.getCause()!=null)x=x.getCause();s="length right, but "+x.getClass().getSimpleName()+": "+String.valueOf(x.getMessage()).replaceAll("[^ -~]","?");s=s.substring(0,Math.min(110,s.length()));}
   res.merge(s,1,Integer::sum);}
  out.println("tries "+tries+" shifts near target "+hist.subMap(740,true,815,true));out.println("range "+(hist.isEmpty()?"":hist.firstKey()+".."+hist.lastKey()));res.forEach((k,v)->out.println(v+"  "+k));}}
