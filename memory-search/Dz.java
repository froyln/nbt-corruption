import java.lang.foreign.*;import java.lang.invoke.*;import java.util.*;import java.io.*;import net.minecraft.nbt.*;
/** Java side of dz.c */
public class Dz{static final Linker K=Linker.nativeLinker();static final SymbolLookup L=SymbolLookup.libraryLookup(java.nio.file.Path.of("libdz.so").toAbsolutePath(),Arena.global());static final AddressLayout P=ValueLayout.ADDRESS;static final ValueLayout.OfInt I=ValueLayout.JAVA_INT;static final ValueLayout.OfLong J=ValueLayout.JAVA_LONG;
 static MethodHandle h(String n,FunctionDescriptor d){return K.downcallHandle(L.find(n).get(),d);}
 static final MethodHandle NEW=h("dz_new",FunctionDescriptor.of(P)),COPY=h("dz_copy",FunctionDescriptor.of(P,P)),FREE=h("dz_free",FunctionDescriptor.ofVoid(P)),RUN=h("dz_run",FunctionDescriptor.of(J,P,P,P,I,I,J,I,P,P,I));
 static final Arena A=Arena.global();static MemorySegment D=A.allocate(1),O=A.allocate(1),F=A.allocate(4),INF=A.allocate(8*8+16*4096,8);
 static long total;static long[] blocks;static long lostAt,lostLen;
 static MemorySegment fresh(){try{return (MemorySegment)NEW.invokeExact();}catch(Throwable t){throw new RuntimeException(t);}}
 static MemorySegment copy(MemorySegment s){try{return (MemorySegment)COPY.invokeExact(s);}catch(Throwable t){throw new RuntimeException(t);}}
 static void free(MemorySegment s){try{FREE.invokeExact(s);}catch(Throwable t){throw new RuntimeException(t);}}
 /** feeds data cut at off[0..n]; returns the output or null when the loss happened too early */
 static byte[] run(MemorySegment s,byte[] data,int[] off,boolean fin,long cap,int fails){if(D.byteSize()<data.length)D=A.allocate(data.length*2L);if(O.byteSize()<data.length*2L+100000)O=A.allocate(data.length*4L+200000);if(F.byteSize()<off.length*4L)F=A.allocate(off.length*8L,4);
  MemorySegment.copy(data,0,D,ValueLayout.JAVA_BYTE,0,data.length);MemorySegment.copy(off,0,F,I,0,off.length);long n;try{n=(long)RUN.invokeExact(s,D,F,off.length-1,fin?1:0,cap,fails,O,INF,4096);}catch(Throwable t){throw new RuntimeException(t);}
  lostAt=INF.getAtIndex(J,2);lostLen=INF.getAtIndex(J,3);if(n<0)return null;total=INF.getAtIndex(J,0);blocks=new long[2*(int)INF.getAtIndex(J,1)];for(int i=0;i<blocks.length;i++)blocks[i]=INF.getAtIndex(J,8+i);return O.asSlice(0,n).toArray(ValueLayout.JAVA_BYTE);}
 /** the pieces BufferedOutputStream hands on, starting at raw offset from (a flush position) */
 static int[] cuts(CompoundTag c,int from)throws IOException{ArrayList<Integer> l=new ArrayList<>();int[] n={0};OutputStream rec=new OutputStream(){public void write(int b){l.add(n[0]++);}public void write(byte[] b,int o,int k){if(k>0){l.add(n[0]);n[0]+=k;}}};BufferedOutputStream bo=new BufferedOutputStream(rec);int[] sk={from};
  OutputStream w=new OutputStream(){public void write(int b)throws IOException{if(sk[0]>0){sk[0]--;return;}bo.write(b);}public void write(byte[] b,int o,int k)throws IOException{if(sk[0]>0){int m=Math.min(sk[0],k);sk[0]-=m;o+=m;k-=m;if(k==0)return;}bo.write(b,o,k);}};
  DataOutputStream d=new DataOutputStream(w);NbtIo.write(c,d);bo.flush();l.add(n[0]);int[] r=new int[l.size()];for(int i=0;i<r.length;i++)r[i]=l.get(i)+from;return r;}
 public static void main(String[] a)throws Exception{PrintStream out=System.out;net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();CompoundTag c=NbtIo.read(java.nio.file.Path.of(a[0]));byte[] raw=Hole.raw(c);for(int f=0;f<2;f++){MemorySegment s=fresh();byte[] z=run(s,raw,cuts(c,0),true,8096,f);out.println("fails "+f+" same as Java "+Arrays.equals(z,Hole.encode(c,f))+" blocks "+Arrays.toString(blocks)+" lost "+lostAt+"+"+lostLen);}
  int[] q=cuts(c,0);int m=q.length/2;int[] b=Arrays.copyOfRange(q,m,q.length);out.println("cuts from the middle agree "+Arrays.equals(b,cuts(c,q[m])));MemorySegment s=fresh();run(s,raw,Arrays.copyOf(q,m+1),false,8096,0);byte[] t=run(copy(s),raw,b,true,8096,0);byte[] g=Hole.encode(c,0);out.println("copied state agrees "+Arrays.equals(t,Arrays.copyOfRange(g,g.length-t.length,g.length)));}
}
