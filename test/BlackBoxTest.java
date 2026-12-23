package blackbox;
import java.nio.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static java.nio.file.StandardOpenOption.*;
public class BlackBoxTest{
    static final String P="SECRET_PERSON_IN_MSG", W="WORLD_PRIVATE_ID",TOKEN="TOKEN_NOT_FOR_REPORT",HOME="/private/home/PRIVATE";
    static void ok(boolean b,String why){if(!b)throw new AssertionError(why);}
    static Throwable fault(){Throwable c=new IllegalArgumentException(TOKEN+" "+HOME+" "+W);
        c.setStackTrace(new StackTraceElement[]{new StackTraceElement("fake.mod.Draw","draw","private-user.txt",7)});
        return new IllegalStateException(P,c);}
    static Store s(Path p)throws Exception{return Store.open(p,"testmod@1.2");}
    static void writeFile(Path p,String n,String v)throws Exception{Files.writeString(p.resolve(n),v);}
    public static void main(String[] args)throws Exception{
        if(args.length>0&&args[0].equals("halt")){
            Store a=s(Path.of(args[1]));a.journal.add(7,7,213);a.journal.add(8,8,214);
            a.checkpoint(8,55,42,0,null," audioCmd=IDLE audioStream=OPENAL");Runtime.getRuntime().halt(29);
        }
        Path base=Files.createTempDirectory("bb-regression-");Path root=Files.createDirectory(base.resolve("instance"));
        String java=Path.of(System.getProperty("java.home"),"bin","java").toString();
        Process child=new ProcessBuilder(java,"-cp",System.getProperty("java.class.path"),BlackBoxTest.class.getName(),"halt",root.toString()).inheritIO().start();
        ok(child.waitFor()==29,"abrupt fixture");
        Path d=root.resolve("babric-blackbox");String[] meta=Files.readString(d.resolve("process.txt")).split(" ");
        // Synthetic header only; never provoke a native fault in a game or the OS.
        Path hs=root.resolve("hs_err_pid"+meta[0]+".log");
        String header="# A fatal error has been detected by the Java Runtime Environment:\n#  SIGABRT (0x6) at pc=0x1000, pid="+meta[0]+", tid=32\n# Problematic frame:\n# C [libc.so.6+0x40]\n\n"+TOKEN+HOME+W;
        Files.writeString(hs,header);ok(Evidence.nativeHeader(root,child.pid(),Long.parseLong(meta[1])).contains("SIGABRT"),"native correlated");
        Files.writeString(hs,header.replace("pid="+child.pid(),"pid=1"));ok(Evidence.nativeHeader(root,child.pid(),Long.parseLong(meta[1])).isEmpty(),"wrong pid");
        Files.writeString(hs,header);Files.setLastModifiedTime(hs,javaTime(1));ok(Evidence.nativeHeader(root,child.pid(),Long.parseLong(meta[1])).isEmpty(),"stale pid reuse");Files.setLastModifiedTime(hs,javaTime(System.currentTimeMillis()));
        Store b=s(root);String abrupt=Files.readString(d.resolve("last-incident.txt"));
        ok(abrupt.contains("render world")&&abrupt.contains("SIGABRT")&&abrupt.contains("C runtime")&&abrupt.contains("testmod@1.2"),"abrupt survives process death");
        boolean locked=false;try{s(root);}catch(java.io.IOException|java.nio.channels.OverlappingFileLockException e){locked=true;}
        ok(locked,"one instance lock");
        b.failure(false,fault(),c->"testmod");ok(Files.readString(d.resolve("last-background.txt")).contains("not necessarily fatal"),"worker not fatal");
        ok(Files.readString(d.resolve("last-incident.txt")).equals(abrupt),"worker must not overwrite main cause");
        b.failure(true,fault(),c->c.startsWith("fake.mod.")?"testmod":null);String report=Files.readString(d.resolve("last-incident.txt"));
        ok(report.contains("game")||report.contains("GAME JAVA FAILURE"),"java result");ok(report.contains("[contains class: testmod]")&&report.contains("IllegalArgumentException")&&report.contains("fake.mod.Draw.draw:7"),"cause chain");
        b.returned=true;b.shutdown();ok(Files.readString(d.resolve("state.txt")).equals("JAVA_REPORTED"),"crash != normal return");
        Store normal=s(root);normal.returned=true;normal.shutdown();Store next=s(root);ok(Files.readString(d.resolve("last-incident.txt")).equals(report),"clean stop keeps last report");next.returned=true;next.shutdown();
        Store unknown=s(root);unknown.shutdown();
        ok(Files.readString(d.resolve("last-incident.txt")).equals(report),"preserve stronger prior report on ambiguous stop");
        ok(Files.exists(d.resolve("last-unconfirmed.txt")),"separate ambiguous stop");
        Store requested=s(root);requested.stopRequested=true;requested.shutdown();
        ok(Files.readString(d.resolve("state.txt")).equals("STOP_REQUESTED"),"user intent != confirmed success");
        Store exceptional=s(root);exceptional.stopRequested=true;exceptional.exceptionalCleanup=true;exceptional.shutdown();
        ok(Files.readString(d.resolve("state.txt")).equals("CLEANUP_EXCEPTION_REPORTED")&&Files.readString(d.resolve("last-unconfirmed.txt")).contains("EXCEPTIONAL CLEANUP"),"exception path not mislabeled clean");
        Store again=s(root);again.returned=true;again.shutdown();
        ok(Files.readString(d.resolve("last-incident.txt")).equals(report),"previous incident survives requested and exceptional cleanup");
        Path blocker=Files.createDirectory(base.resolve("blocked"));Files.writeString(blocker.resolve("babric-blackbox"),TOKEN+HOME);
        boolean disabled=false;try{s(blocker);}catch(java.io.IOException expected){disabled=true;}
        ok(disabled&&Files.readString(blocker.resolve("babric-blackbox")).equals(TOKEN+HOME),"refuse non-directory without overwrite");
        try(var stream=Files.list(d)){for(Path p:stream.filter(p->p.toString().endsWith(".txt")).toList()){String contents=Files.readString(p);for(String forbidden:new String[]{P,W,TOKEN,HOME,"private-user.txt",base.toString()})ok(!contents.contains(forbidden),"privacy");}}
        Journal j=new Journal(ByteBuffer.allocateDirect(Journal.SIZE));for(int i=1;i<=2000;i++)j.add(3,3,i);var rows=j.rows();
        ok(rows.size()==256 && rows.get(0).ms()==1745,"wrap");int last=(2000&255)*32;Journal.LONG.setRelease(j.b,last+24,0L);
        ok(j.rows().size()==255,"torn slot excluded");
        System.out.println("PASS: abrupt child halt, matching/stale/wrong-pid HotSpot headers, worker vs fatal, clean close, bounded+torn ring, lock, privacy.");
        ok(abrupt.contains("audioCmd=IDLE audioStream=OPENAL"),"audio classification survives");
        ok(AudioWatch.classify(new StackTraceElement[]{new StackTraceElement("org.lwjgl.openal.AL10","call","hidden",1)})==AudioWatch.Phase.OPENAL,"OpenAL classification");
        bench(root);
    }
    static java.nio.file.attribute.FileTime javaTime(long v){return java.nio.file.attribute.FileTime.fromMillis(v);}
    static void bench(Path root)throws Exception{
        Journal j=Journal.create(root.resolve("bench.bin"));final int N=250_000;
        long[] timings=new long[13];
        var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
        for(int k=-4;k<timings.length;k++){long t=System.nanoTime();for(int i=0;i<N;i++){long n=System.nanoTime();j.add(7,7,n/1000000);n=System.nanoTime();j.add(-7,1,n/1000000);}if(k>=0)timings[k]=System.nanoTime()-t;}
        long l=bean.getCurrentThreadAllocatedBytes();for(int i=0;i<100_000;i++){j.add(7,7,i);j.add(-7,1,i);}long alloc=bean.getCurrentThreadAllocatedBytes()-l;
        Arrays.sort(timings);System.out.printf(Locale.ROOT,"mapped journal+2 clocks pair median=%.1f ns p95=%.1f ns allocated=%d bytes per 100000 pairs (not end-to-end FPS)\n",timings[6]/(double)N,timings[12]/(double)N,alloc);
    }
}
