import net.minecraft.nbt.*; import net.minecraft.world.level.*; import net.minecraft.world.level.chunk.storage.*;
import net.minecraft.core.registries.*; import java.nio.file.*; import java.util.*;
/** Real 26.4.1 RegionFileStorage + NbtIo. args: dir; reads commands from stdin-like args */
public class Sim{
 static Random R=new Random(5);
 static CompoundTag book(int slot,List<String> pages){ CompoundTag i=item(slot,"writable_book",1); ListTag l=new ListTag();
  for(String p:pages){CompoundTag c=new CompoundTag();c.putString("raw",p);l.add(c);} CompoundTag b=new CompoundTag();b.put("pages",l);
  CompoundTag co=new CompoundTag();co.put("minecraft:writable_book_content",b);i.put("components",co);return i;}
 static CompoundTag item(int s,String id,int n){CompoundTag t=new CompoundTag();t.putByte("Slot",(byte)s);t.putString("id","minecraft:"+id);t.putInt("count",n);return t;}
 static CompoundTag chunk(int x,int z,ListTag be,long time){CompoundTag t=NbtUtils.addCurrentDataVersion(new CompoundTag());
  t.putInt("xPos",x);t.putInt("yPos",0);t.putInt("zPos",z);t.putLong("LastUpdate",time);t.putLong("InhabitedTime",time/3);t.putString("status","minecraft:full");
  ListTag s=new ListTag();for(int y=0;y<16;y++){CompoundTag c=new CompoundTag();c.putByte("Y",(byte)y);
   CompoundTag bs=new CompoundTag();ListTag pal=new ListTag();for(String n:y==4?new String[]{"air","end_stone","chest","lever"}:new String[]{"air"}){CompoundTag q=new CompoundTag();q.putString("Name","minecraft:"+n);if(n.equals("lever")){CompoundTag pr=new CompoundTag();pr.putString("face","floor");pr.putString("facing","north");pr.putString("powered",time%2==0?"true":"false");q.put("Properties",pr);}if(n.equals("chest")){CompoundTag pr=new CompoundTag();pr.putString("type","single");pr.putString("facing","west");pr.putString("waterlogged","false");q.put("Properties",pr);}pal.add(q);}bs.put("palette",pal);c.put("block_states",bs);
   CompoundTag bi=new CompoundTag();ListTag bp=new ListTag();bp.add(StringTag.valueOf("minecraft:end_barrens"));bi.put("palette",bp);c.put("biomes",bi);c.put("noise_biomes",bi.copy());if(y==4){long[] d=new long[256];for(int i=0;i<40;i++)d[i]=R.nextLong();c.putLongArray("data",d);}s.add(c);}
  t.put("sections",s);t.putBoolean("isLightOn",true);t.put("block_entities",be);t.put("block_ticks",new ListTag());t.put("fluid_ticks",new ListTag());t.put("PostProcessing",new ListTag());
  CompoundTag h=new CompoundTag();for(String k:new String[]{"MOTION_BLOCKING","WORLD_SURFACE","OCEAN_FLOOR","MOTION_BLOCKING_NO_LEAVES"})h.putLongArray(k,new long[37]);t.put("Heightmaps",h);CompoundTag su=new CompoundTag();su.put("starts",new CompoundTag());su.put("References",new CompoundTag());t.put("structures",su);return t;}
 static ListTag chest(List<String> t){ListTag items=new ListTag();int f=Splice.decoyPages().size()+Splice.pageLengths().size();items.add(book(0,t.subList(0,f)));items.add(book(1,t.subList(f,t.size())));int s=2;
  for(String[] p:Splice.PAIRS)items.add(item(s++,p[0],1+s%5));
  CompoundTag c=new CompoundTag();c.putInt("x",100*16+3);c.putInt("y",64);c.putInt("z",50*16+4);c.putString("id","minecraft:chest");c.putBoolean("keepPacked",false);c.put("Items",items);ListTag b=new ListTag();b.add(c);return b;}
 static void limit(String v)throws Exception{int e=new ProcessBuilder("prlimit","--pid",""+ProcessHandle.current().pid(),"--fsize="+v).inheritIO().start().waitFor();if(e!=0)throw new Exception("prlimit "+e);}
 public static void main(String[] a)throws Exception{
  net.minecraft.SharedConstants.tryDetectVersion(); net.minecraft.server.Bootstrap.bootStrap(); var out=new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out),true);
  Path dir=Path.of(a[1]); var info=new RegionStorageInfo("test",Level.END,"chunk"); var pos=new ChunkPos(100,50);
  List<String> texts=Files.readAllLines(Path.of(a[2])); 
  try(var st=new RegionFileStorage(info,dir,false)){
   if(a[0].equals("setup")){ for(int i=0;i<Integer.parseInt(a[3]);i++)st.write(new ChunkPos(96+i%32,32+i/32),chunk(96+i%32,32+i/32,new ListTag(),1000+i));
     for(int i=0;i<3;i++)st.write(pos,chunk(100,50,chest(texts),50000+i*777)); }
   else if(a[0].equals("swap")){ 
     limit(a[3]+":");
     try{st.write(pos,chunk(100,50,chest(texts),90000+R.nextInt(1000)));out.println("write returned normally, no exception");}catch(Exception e){out.println("write threw "+e);}
     if(a.length>4)try{st.write(pos,chunk(100,50,chest(texts),95000));out.println("2nd write ok");}catch(Exception e){out.println("2nd write threw "+e);}
     limit("unlimited:");
   } else { CompoundTag t=st.read(pos); if(t==null){out.println("chunk unreadable");return;}
     var access=net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
     for(Tag x:t.getListOrEmpty("block_entities").getCompoundOrEmpty(0).getListOrEmpty("Items")){CompoundTag c=(CompoundTag)x;String id=c.getStringOr("id","?");
      out.println(c.getByteOr("Slot",(byte)-1)+" "+id+" x"+c.getIntOr("count",0)+" registered="+BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse(id)));}
     CompoundTag cl=t.copy();cl.remove("block_entities");out.println(cl.toString().replaceAll("\\[L;[^]]*\\]","[L]").replaceAll("minecraft:end_barrens.*(?=status)","..."));out.println("LastUpdate "+t.getLongOr("LastUpdate",-1)+" status "+t.getStringOr("status","?"));}
  }}}
