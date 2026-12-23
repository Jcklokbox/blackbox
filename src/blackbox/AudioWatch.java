package blackbox;

/** Background samples of *known* old Paulscode audio threads, never name-enumeration
 * in the report, never a native hook. Missing threads and idle states are normal. */
final class AudioWatch {
    enum Phase { ABSENT, IDLE, JAVA, OPENAL, OTHER, UNAVAILABLE }
    private final Thread[] scan = new Thread[192];
    private Thread command, stream;
    private int countdown;
    String sample() {
        try {
            if(countdown-- <= 0) {
                countdown=4;
                ThreadGroup g=Thread.currentThread().getThreadGroup();
                while(g.getParent()!=null)g=g.getParent();
                int n=g.enumerate(scan,true); // bounded; no raw names or unknown stacks retained
                command=stream=null;
                for(int i=0;i<n;i++){
                    Thread t=scan[i];scan[i]=null;
                    String type=t.getClass().getName();
                    if("paulscode.sound.CommandThread".equals(type))command=t;
                    if("paulscode.sound.StreamThread".equals(type))stream=t;
                }
            }
            return " audioCmd="+phase(command)+" audioStream="+phase(stream);
        }catch(SecurityException|UnsupportedOperationException ex){
            return " audioCmd=UNAVAILABLE audioStream=UNAVAILABLE";
        }
    }
    private static Phase phase(Thread t){
        if(t==null||!t.isAlive())return Phase.ABSENT;
        Thread.State state=t.getState();
        if(state==Thread.State.TIMED_WAITING||state==Thread.State.WAITING)return Phase.IDLE;
        return classify(t.getStackTrace());
    }
    static Phase classify(StackTraceElement[] frames){
        boolean audio=false;
        for(int i=0;i<Math.min(12,frames.length);i++){
            String c=frames[i].getClassName();
            if(c.startsWith("org.lwjgl.openal."))return Phase.OPENAL;
            if(c.startsWith("paulscode.sound."))audio=true;
        }
        return audio?Phase.JAVA:Phase.OTHER;
    }
}
