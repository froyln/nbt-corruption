#include <zlib.h>
#include <stdlib.h>
#include <string.h>
/* compressor + matching decompressor state that can be copied, fed the way java.util.zip does it (512 byte pieces) */
typedef struct {z_stream d,i;long tot;long raw;} S;
static unsigned char scratch[1<<17];
S* dz_new(){S*s=calloc(1,sizeof(S));deflateInit2(&s->d,-1,Z_DEFLATED,15,8,0);inflateInit(&s->i);return s;}
S* dz_copy(S*o){S*s=calloc(1,sizeof(S));deflateCopy(&s->d,&o->d);inflateCopy(&s->i,&o->i);s->tot=o->tot;s->raw=o->raw;return s;}
void dz_free(S*s){deflateEnd(&s->d);inflateEnd(&s->i);free(s);}
/* follow the output with an inflater; report block starts as (bit position, raw position) */
static void follow(S*s,unsigned char*p,int n,long*bl,int*nb,int max){s->i.next_in=p;s->i.avail_in=n;for(;;){s->i.next_out=scratch;s->i.avail_out=sizeof scratch;int r=inflate(&s->i,Z_BLOCK);if((s->i.data_type&128)&&bl&&*nb<max){bl[2* *nb]=8*(long)s->i.total_in-(s->i.data_type&63);bl[2* *nb+1]=s->i.total_out;++*nb;}if(r!=Z_OK||(s->i.avail_in==0&&s->i.avail_out))break;}}
/* returns bytes written to out, -1 when a loss happens before the last chunk. info: 0 total 1 blocks 2 lost piece start 3 lost piece length; bl from info+8 */
long dz_run(S*s,unsigned char*data,int*off,int n,int fin,long cap,int fails,unsigned char*out,long*info,int max){unsigned char b[512];long w=0;int nb=0,lost=0;info[2]=-1;
 for(int c=0;c<n;c++){int again=0;s->d.next_in=data+off[c];s->d.avail_in=off[c+1]-off[c];
  while(s->d.avail_in){s->d.next_out=b;s->d.avail_out=512;deflate(&s->d,Z_NO_FLUSH);int k=512-s->d.avail_out;if(!k)continue;
   if(fails>0&&5+s->tot+k>cap){fails--;info[2]=s->tot;info[3]=k;lost=1;if(c<n-1||again)return -1;again=1;s->d.next_in=data+off[c];s->d.avail_in=off[c+1]-off[c];continue;}
   if(out)memcpy(out+w,b,k);w+=k;s->tot+=k;if(!lost)follow(s,b,k,info+8,&nb,max);}
  s->raw+=off[c+1]-off[c];}
 if(fin){int r;do{s->d.next_out=b;s->d.avail_out=512;r=deflate(&s->d,Z_FINISH);int k=512-s->d.avail_out;if(fails>0&&k&&5+s->tot+k>cap)return -1;if(out)memcpy(out+w,b,k);w+=k;s->tot+=k;if(!lost)follow(s,b,k,info+8,&nb,max);}while(r!=Z_STREAM_END);}
 info[0]=s->tot;info[1]=nb;return w;}
