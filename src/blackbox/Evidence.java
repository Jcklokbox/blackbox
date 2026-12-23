package blackbox;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;
import java.util.regex.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/** Never accepts launcher output or exception messages as report content. */
final class Evidence {
    static String safeSymbol(String s){return s!=null&&s.length()<=160&&s.matches("[A-Za-z_$][A-Za-z0-9_.$]*")?s:"<unknown>";}
    static String safeMod(String s){return s!=null&&s.matches("[a-z][a-z0-9_-]{1,63}")?s:"unknown";}
    static String safeVersion(String s){return s!=null&&s.length()<=48&&s.matches("[0-9][A-Za-z0-9.+_-]*")?s:"version-unlisted";}
    static String area(String s){
        String l=s.toLowerCase(Locale.ROOT);
        if(l.startsWith("org.spongepowered.asm.")||l.startsWith("com.llamalad7.mixinextras."))return "mixin / transformation";
        if(l.startsWith("paulscode.sound.")||l.startsWith("org.lwjgl.openal.")||l.contains(".sound."))return "audio";
        if(l.startsWith("org.lwjgl.opengl.")||l.contains(".render."))return "render / graphics";
        if(l.startsWith("org.lwjgl."))return "LWJGL / native boundary";
        if(l.contains(".world.")||l.contains(".chunk."))return "world / chunks";
        if(l.startsWith("net.fabricmc."))return "loader";
        return null;
    }
    static String javaEvent(Throwable error,Function<String,String> owner){
        StringBuilder s=new StringBuilder();Set<Throwable> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        s.append("Java exception observed. Mod ownership of a frame is evidence of participation, NOT proof of fault.\n");
        for(int depth=0;error!=null&&depth<6&&seen.add(error);depth++){
            s.append(depth==0?"exception=":"cause=").append(safeSymbol(error.getClass().getName())).append('\n');
            StackTraceElement[] frames=error.getStackTrace();
            for(int i=0;i<Math.min(14,frames.length);i++){
                StackTraceElement f=frames[i];String c=safeSymbol(f.getClassName()),m=safeSymbol(f.getMethodName());
                String o=owner.apply(c),a=area(c);
                s.append("  ").append(c).append('.').append(m).append(':').append(Math.max(-1,f.getLineNumber()));
                if(o!=null)s.append(" [contains class: ").append(safeMod(o)).append(']');
                if(a!=null)s.append(" [area: ").append(a).append(']');
                s.append('\n');
            }
            error=error.getCause();
        }
        return s.toString();
    }
    static String nativeHeader(Path root,long pid,long startMillis)throws IOException{
        if(pid<1||startMillis<=0)return "";
        Path f=root.resolve("hs_err_pid"+pid+".log");
        if(!Files.isRegularFile(f,NOFOLLOW_LINKS))return "";
        long modified=Files.getLastModifiedTime(f,NOFOLLOW_LINKS).toMillis();
        if(modified<startMillis-1500||modified>System.currentTimeMillis()+1500)return "";
        String header;
        try(InputStream in=Files.newInputStream(f,StandardOpenOption.READ,NOFOLLOW_LINKS)){header=new String(in.readNBytes(8192),StandardCharsets.ISO_8859_1);}
        if(!header.contains("A fatal error has been detected by the Java Runtime Environment")||
           !Pattern.compile("\\bpid\\s*=\\s*"+pid+"\\b").matcher(header).find())return "";
        Matcher m=Pattern.compile("(?m)^#\\s+(SIG(?:SEGV|ABRT|BUS|ILL|FPE|TRAP)|EXCEPTION_ACCESS_VIOLATION)\\b").matcher(header);
        if(!m.find())return "";
        Matcher p=Pattern.compile("(?m)^# Problematic frame:\\s*\\r?\\n#([^\\r\\n]{0,300})").matcher(header);
        String site=p.find()?p.group(1).toLowerCase(Locale.ROOT):"";
        String layer=site.contains("openal")?"OpenAL":site.contains("lwjgl")?"LWJGL":site.contains("libjvm")||site.contains("jvm.dll")?"JVM":
            site.contains("libc.so")?"C runtime":site.contains("mesa")||site.contains("radeonsi")||site.contains("opengl")||site.contains("nvidia")?"graphics driver":"not identified";
        return "matching HotSpot header: "+m.group(1)+"; reported native frame: "+layer+
            "\nThe point of detection is not necessarily the origin of memory corruption.\n";
    }
    static String history(List<Journal.Row> r,int n){
        StringBuilder s=new StringBuilder("Recent game-thread milestones (elapsed ms; not an accusation):\n");
        for(int i=Math.max(0,r.size()-n);i<r.size();i++){
            var row=r.get(i);s.append(row.ms()).append("ms ").append(row.event()>0?"enter ":"leave ")
             .append(Stage.N[Math.abs(row.event())]).append(" -> ").append(Stage.N[row.scope()]).append('\n');
        }
        if(r.isEmpty())s.append("(none recorded)\n");return s.toString();
    }
    private Evidence(){}
}
