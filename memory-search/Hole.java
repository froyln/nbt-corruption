import net.minecraft.nbt.*;import net.minecraft.world.level.chunk.storage.*;import java.io.*;import java.nio.file.*;import java.util.*;
/** Layout search for a chunk that survives losing compressed bytes 7682..8193. */
public class Hole{
 static final int SHIFT=777; static Random R; static String N;
 static final String[][] P={{"green_glazed_terracotta","repeating_command_block"},{"nether_brick_stairs","chain_command_block"},{"jungle_stairs","command_block"},{"dark_oak_stairs","structure_block"},{"redstone_torch","structure_void"},{"lantern","bedrock"},{"hopper","jigsaw"},{"feather","barrier"},{"oak_door","farmland"},{"iron_shovel","debug_stick"},{"smooth_quartz_slab","petrified_oak_slab"}};
 static final String DECOY="minecraft:chest.minecraft:full.minecraft:air.minecraft:end_stone.minecraft:the_end.LastUpdate.structures.starts.References.InhabitedTime.Heightmaps.sections.isLightOn.block_ticks.fluid_ticks.block_states.status.minecraft:lever.minecraft:end_barrens.PostProcessing.DataVersion.";
 static String abc="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!#$%&()*+,-./;<=>?[]^{|}";
 static String junk(int n){StringBuilder b=new StringBuilder();while(b.length()<n)b.append(abc.charAt(R.nextInt(abc.length())));return b.toString();}
 static String wide(int n){StringBuilder b=new StringBuilder();while(b.length()<n)b.append(N.charAt(R.nextInt(N.length())));return b.toString();}
 static List<String> twin(int side){StringBuilder b=new StringBuilder();for(String[] p:P)b.append("minecraft:").append(p[side]);b.append(DECOY);if(b.length()>750)throw new RuntimeException("twin "+b.length());while(b.length()<750)b.append('.');return List.of(b.substring(0,250),b.substring(250,500),b.substring(500));}
 static CompoundTag chest(int x,ListTag items){CompoundTag c=new CompoundTag();c.putInt("x",x);c.putInt("y",64);c.putInt("z",804);c.putString("id","minecraft:chest");c.putBoolean("keepPacked",false);c.put("Items",items);return c;}
 // tunables
 static List<String> pre; static String filler,key; static int fillPages,fillLast; static List<String> post; static List<String> x1,x2; static long time=50000;
 static CompoundTag build(){List<String> b1=new ArrayList<>(pre);for(int i=0;i<fillPages;i++)b1.add(filler);if(fillLast>0)b1.add(filler.substring(0,fillLast));b1.addAll(twin(1));b1.addAll(twin(0));b1.add(key);
  ListTag i1=new ListTag();i1.add(Sim.book(0,b1));i1.add(Sim.book(1,x1));i1.add(Sim.book(2,x2));
  ListTag i2=new ListTag();int s=0;for(String[] p:P)i2.add(Sim.item(s++,p[0],1+s%5));i2.add(Sim.book(s,post));
  ListTag be=new ListTag();be.add(chest(1603,i1));be.add(chest(1604,new ListTag()));be.add(chest(1605,i2));be.add(chest(1606,new ListTag()));Sim.R=new Random(5);return Sim.chunk(100,50,be,time);}
 static byte[] raw(CompoundTag c)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();NbtIo.write(c,new DataOutputStream(o));return o.toByteArray();}
 /** start of the last chunk of data BufferedOutputStream hands to the compressor */
 static int lastFlush(CompoundTag c)throws IOException{int[] n={0,0};OutputStream rec=new OutputStream(){public void write(int b){n[1]=n[0]++;}public void write(byte[] b,int o,int l){if(l>0){n[1]=n[0];n[0]+=l;}}};
  try(DataOutputStream d=new DataOutputStream(new BufferedOutputStream(rec))){NbtIo.write(c,d);}return n[1];}
 static byte[] encode(CompoundTag c,int fails)throws IOException{Oom.Buf b=new Oom.Buf(0,fails);boolean mid=false;try(DataOutputStream d=new DataOutputStream(RegionFileVersion.VERSION_DEFLATE.wrap(b))){try{NbtIo.write(c,d);}catch(OutOfMemoryError e){mid=true;throw e;}}catch(OutOfMemoryError e){}return mid?null:Arrays.copyOfRange(b.toByteArray(),5,b.size());}
 static byte[] ascii(String s){return s.getBytes(java.nio.charset.StandardCharsets.UTF_8);}
 static byte[] cat(byte[]...p){ByteArrayOutputStream o=new ByteArrayOutputStream();for(byte[] x:p)o.writeBytes(x);return o.toByteArray();}
 /** raw output of a damaged stream, checksum ignored */
 static byte[] loose(byte[] z){java.util.zip.Inflater i=new java.util.zip.Inflater(true);i.setInput(z,2,z.length-2);ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[1<<17];try{while(!i.finished()){int n=i.inflate(b);if(n<=0||o.size()>90000)break;o.write(b,0,n);}}catch(Exception e){}i.end();return o.toByteArray();}
}
