package blackbox;
import java.io.IOException;
import java.lang.invoke.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import static java.nio.file.StandardOpenOption.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/** Fixed, single-game-thread writer. Zero allocation and no fsync on the render path.
 * One slot has start/end sequence stamps: a half-written slot is never evidence. */
final class Journal {
    static final int COUNT=256, STRIDE=32, SIZE=COUNT*STRIDE;
    static final VarHandle LONG=MethodHandles.byteBufferViewVarHandle(long[].class,ByteOrder.LITTLE_ENDIAN);
    final ByteBuffer b;
    long seq;
    Journal(ByteBuffer b){ this.b=b.order(ByteOrder.LITTLE_ENDIAN); }
    static Journal create(Path path)throws IOException {
        try(FileChannel c=FileChannel.open(path,READ,WRITE,CREATE,TRUNCATE_EXISTING,NOFOLLOW_LINKS)){
            // Reserve real disk space before publishing the mapping: unsupported or
            // full report storage disables diagnostics rather than touching a hole in a game tick.
            ByteBuffer zero=ByteBuffer.allocate(SIZE);
            while(zero.hasRemaining())c.write(zero);
            c.force(false);
            return new Journal(c.map(FileChannel.MapMode.READ_WRITE,0,SIZE));
        }
    }
    void add(int event,int scope,long elapsedMs){
        long n=++seq;int off=((int)n&(COUNT-1))*STRIDE;
        LONG.setVolatile(b,off,0L);
        b.putInt(off+8,event);b.putInt(off+12,scope);b.putLong(off+16,elapsedMs);
        LONG.setRelease(b,off+24,n);LONG.setRelease(b,off,n);
    }
    List<Row> rows(){
        List<Row> out=new ArrayList<>(COUNT);
        for(int p=0;p<SIZE;p+=STRIDE){
            long n=(long)LONG.getAcquire(b,p);if(n<=0)continue;
            int event=b.getInt(p+8),scope=b.getInt(p+12);long ms=b.getLong(p+16);
            if((long)LONG.getAcquire(b,p+24)!=n||(long)LONG.getAcquire(b,p)!=n)continue;
            if(event==0||Math.abs((long)event)>=Stage.N.length||scope<0||scope>=Stage.N.length||ms<0)continue;
            out.add(new Row(n,event,scope,ms));
        }
        out.sort(Comparator.comparingLong(Row::n));return out;
    }
    static List<Row> previous(Path p)throws IOException{
        if(!Files.isRegularFile(p,NOFOLLOW_LINKS)||Files.size(p)!=SIZE)return List.of();
        try(FileChannel c=FileChannel.open(p,READ,NOFOLLOW_LINKS)){
            ByteBuffer b=ByteBuffer.allocate(SIZE);while(b.hasRemaining()&&c.read(b)>0){}
            return b.hasRemaining()?List.of():new Journal(b).rows();
        }
    }
    record Row(long n,int event,int scope,long ms){}
}
final class Stage{
    static final int START=1,INIT=2,TICK=3,SIM=4,WORLD_SWAP=5,SAVE=6,FRAME=7,TERRAIN=8,
        RAIN=9,SNOW=10,HAND=11,AUDIO=12,RESOURCES=13,STOP=14,MEM_RECORD=15,MEM_REPLAY=16,WEATHER=17;
    static final String[] N={"between hooks","game loop","client startup","client tick","world simulation",
        "world transition","world save","render frame","render world","rain","snow","first-person hand",
        "audio dispatch (game thread)","reload resources","client teardown","Memento record","Memento replay","Weather visuals"};
}
