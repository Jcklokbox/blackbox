package blackbox;
import net.fabricmc.loader.api.*;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

/** One hard boundary: all disk and stack examination outside the game loop, apart
 * from a real Java exception. Never writes to a save and never handles gameplay. */
public final class BB implements PreLaunchEntrypoint {
    private static volatile Store store;
    private static volatile Thread game;
    private static volatile int scope;
    private static volatile long ticks,frames,last;
    private static int depth;
    private static final int[] stack=new int[32];
    private static List<ModContainer> mods=List.of();
    private static final AtomicBoolean installed=new AtomicBoolean();
    private static void warn(){System.err.println("[Babric BlackBox] Diagnostics unavailable; game retains its normal crash handling.");}
    @Override public void onPreLaunch(){
        if("false".equalsIgnoreCase(System.getProperty("babric.blackbox.enabled"))||!installed.compareAndSet(false,true))return;
        try{
            FabricLoader loader=FabricLoader.getInstance();
            mods=loader.getAllMods().stream().limit(256).toList();
            String inventory=mods.stream().map(m->Evidence.safeMod(m.getMetadata().getId())+"@"+Evidence.safeVersion(m.getMetadata().getVersion().getFriendlyString())).sorted().reduce((a,b)->a+" "+b).orElse("");
            Store s=Store.open(loader.getGameDir(),inventory);store=s;
            Runtime.getRuntime().addShutdownHook(new Thread(()->{try{s.shutdown();}catch(Throwable ignored){warn();}},"Babric BlackBox exit"));
            if(!"false".equalsIgnoreCase(System.getProperty("babric.blackbox.uncaught"))){
                Thread.UncaughtExceptionHandler old=Thread.getDefaultUncaughtExceptionHandler();
                Thread.setDefaultUncaughtExceptionHandler((t,e)->{
                    try{capture(t==game,e);}finally{
                        if(old!=null)old.uncaughtException(t,e);
                        else if(!(e instanceof ThreadDeath)){System.err.print("Exception in thread \""+t.getName()+"\" ");e.printStackTrace(System.err);}
                    }
                });
            }
            Thread heartbeat=new Thread(()->pulse(s),"Babric BlackBox pulse");heartbeat.setDaemon(true);heartbeat.setPriority(Thread.MIN_PRIORITY);heartbeat.start();
            System.out.println("[Babric BlackBox] Local crash recorder armed. No upload. Reports: babric-blackbox/");
        }catch(Throwable ignored){warn();}
    }
    private static void pulse(Store s){
        AudioWatch audio=new AudioWatch();
        while(!s.closed){
            try{
                Thread.sleep(2000L);
                long age=last==0?0:Math.max(0,System.nanoTime()-last)/1_000_000;
                String trace=null;Thread t=game;
                if(t!=null&&age>=5000&&t.isAlive()){
                    // Not a hang proof: paused, loading and debugger-stopped threads can all be slow.
                    StringBuilder b=new StringBuilder("Slow/no game marker for >=5s; sampled main thread, not proof of deadlock:\n");
                    StackTraceElement[] frames=t.getStackTrace();for(int i=0;i<Math.min(8,frames.length);i++)
                        b.append(Evidence.safeSymbol(frames[i].getClassName())).append('.').append(Evidence.safeSymbol(frames[i].getMethodName())).append('\n');
                    trace=b.toString();
                }
                s.checkpoint(scope,ticks,frames,age,trace,audio.sample());
            }catch(InterruptedException stopped){Thread.currentThread().interrupt();return;}
             catch(Throwable ignored){warn();return;}
        }
    }
    public static void gameStart(){if(store==null)return;game=Thread.currentThread();enter(Stage.START);}
    public static void requestStop(){Store s=store;if(s!=null)s.stopRequested=true;}
    public static void exceptionalCleanup(){Store s=store;if(s!=null)s.exceptionalCleanup=true;}
    public static void orderly(){Store s=store;if(s!=null&&Thread.currentThread()==game)s.returned=true;}
    public static void gameReturn(){Store s=store;if(s==null)return;leave(Stage.START);s.returned=true;}
    public static void enter(int id){Store s=store;if(s==null||Thread.currentThread()!=game)return;
        // A cancelled or exceptionally unwound subcall may omit a RETURN hook.
        // Each top-level tick/frame starts a new, independent scope.
        if(id==Stage.TICK||id==Stage.FRAME){depth=1;stack[0]=Stage.START;}
        if(depth<stack.length)stack[depth++]=id;scope=id;
        if(id==Stage.TICK)ticks++;if(id==Stage.FRAME)frames++;long n=System.nanoTime();last=n;
        s.journal.add(id,scope,(n-s.started)/1_000_000L);
    }
    public static void leave(int id){Store s=store;if(s==null||Thread.currentThread()!=game)return;
        for(int i=depth-1;i>=0;i--)if(stack[i]==id){depth=i;break;}
        scope=depth==0?0:stack[depth-1];long n=System.nanoTime();last=n;
        s.journal.add(-id,scope,(n-s.started)/1_000_000L);
    }
    private static final class Owners implements Function<String,String>{
        final Map<String,String> seen=new HashMap<>();
        public String apply(String c){
            if(seen.containsKey(c))return seen.get(c);
            if(seen.size()>=30||c.startsWith("java.")||c.startsWith("javax.")||c.startsWith("jdk.")||c.startsWith("net.minecraft.")||c.startsWith("<"))return null;
            String name=c.replace('.','/')+".class",owner=null;for(ModContainer m:mods){
                try{if(m.findPath(name).isPresent()){
                    if(owner!=null){owner=null;break;}owner=m.getMetadata().getId();
                }}catch(RuntimeException ignored){}
            }
            seen.put(c,owner);return owner;
        }
    }
    public static void capture(boolean fatalToGame,Throwable e){
        Store s=store;if(s==null||e==null)return;
        try{s.failure(fatalToGame,e,new Owners());}catch(Throwable ignored){warn();}
    }
}
