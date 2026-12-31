import net.minecraft.nbt.*;import net.minecraft.world.level.chunk.storage.*;import java.io.*;import java.nio.file.*;import java.util.*;
public class Find2 extends Hole{
 static PrintStream out;static int j1,j2,L=250,H=518,fp=36,nameA,name1,nameK;static String J1,J2;static String pad(int bytes){if(bytes==0)return null;int w=Math.min(50,bytes/3);String s="\u2592".repeat(w);int r=bytes-3*w;return s.length()+r<=50?s+"a".repeat(r):null;}
 static List<String> split(String s){List<String> r=new ArrayList<>();for(int i=0;i<s.length();i+=250)r.add(s.substring(i,Math.min(s.length(),i+250)));return r;}
 static String twinText(int side){StringBuilder b=new StringBuilder();for(int i=0;i<PN;i++)b.append("minecraft:").append(P[i][side]);b.append(DEC);while(b.length()<2*L)b.append('.');return b.substring(0,2*L);}
 static int PN=11;static String DEC="minecraft:chest.minecraft:full.minecraft:end_stone.minecraft:air.LastUpdate.structures.starts.isLightOn.block_ticks.fluid_ticks.status.end_barrens.single.lever.";
 static CompoundTag named(CompoundTag c,String n){if(n!=null)c.putString("CustomName",n);return c;}
 static CompoundTag make(){List<String> b=new ArrayList<>(split(J1.substring(0,j1)));for(int i=0;i<fp;i++)b.add(filler);for(int s=1;s>=0;s--){String t=twinText(s);b.add(t.substring(0,L));b.add(t.substring(L));}b.add(key);
  ListTag i1=new ListTag();CompoundTag kb=Sim.book(0,b);if(nameK>0)kb.getCompoundOrEmpty("components").putString("minecraft:custom_name",pad(nameK));i1.add(kb);
  ListTag i2=new ListTag();for(int s=0;s<PN;s++)i2.add(Sim.item(s,P[s][0],1+s%5));i2.add(Sim.book(PN,split(J2.substring(0,j2))));
  ListTag be=new ListTag();be.add(named(chest(1603,i1),pad(name1)));be.add(named(chest(1604,new ListTag()),pad(nameA)));be.add(chest(1605,i2));Sim.R=new Random(5);return Sim.chunk(100,50,be,time);}
 /** bytes between the end of the key page and the five zero bytes of the empty chest */
 static int gap(byte[] raw){int k=Splice.find(raw,ascii(key),0)+ascii(key).length;byte[] e=cat(new byte[]{9,0,5},ascii("Items"),new byte[5]);return Splice.find(raw,e,k)+8-k;}
}
