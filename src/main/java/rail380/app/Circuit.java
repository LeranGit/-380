package rail380.app;

import java.util.*;
import rail380.geometry.Route;
import rail380.sim.Pilot;

/**
 * One anticlockwise route, two straight running tracks and two balloon loops.
 * Chainage g follows the body kit, increasing clockwise; every cab moves towards
 * decreasing g. Local +x consequently stays on the outside platform throughout.
 * There is no second route switch, train respawn or teleport at a terminus.
 */
public final class Circuit {
    public static final int STOPS=23, CALLS=2*STOPS, MID=11;
    public static final int L=Earthworks.LENGTH, TURN=33140, HALF=L+TURN, LENGTH=2*HALF;
    public static final int INTERVAL=2400, PER_PLATFORM=2*INTERVAL, BALLOON_SLOTS=5;
    public static final int PERIOD=(CALLS-2+2*BALLOON_SLOTS)*INTERVAL, TRAINS=PERIOD/PER_PLATFORM;
    public static final int START=11*INTERVAL-640;
    public static final double RADIUS=radius(),THETA=Math.acos(.5+15/(4*RADIUS));
    private static final double BRANCH=RADIUS*THETA;
    private static final String[] PREFIX={"舒城","晓","桃溪","白马","石桥","清","龙眠","疏","文","孔城","青石","桐城","双港","练潭","桐","朱桥","宜","红","新","临","长","大","安庆"};
    private static final String[][] END={
        {"畈","田","原","庄","圩"},{"岭","岫","岗","麓","峰"},{"洲","湾","渡","浦","潭"},{"坞","林","松","溪","竹"}
    };
    private static final int[] STARTS=new int[CALLS+1];
    private static final Pilot[] LEGS=new Pilot[CALLS];
    private static double radius(){
        // R(π+4θ) = prescribed arc length and 4R cos θ - 2R = 15 m.
        double lo=4096,hi=5200;
        for(int i=0;i<64;i++){
            double mid=(lo+hi)*.5;
            if(mid*(Math.PI+4*Math.acos(.5+15/(4*mid)))<TURN)lo=mid;else hi=mid;
        }
        return (lo+hi)*.5;
    }
    public static int station(int call){return call<STOPS?STOPS-1-call:call-STOPS;}
    public static int lane(int call){return call<STOPS?0:1;}
    public static int call(int station,int lane){return lane==0?STOPS-1-station:STOPS+station;}
    public static int center(int index){return 102+(int)Math.round(index*140000.0/(STOPS-1));}
    public static int departure(int call){return STARTS[call];}
    public static int origin(int call){
        int s=center(station(call));return (lane(call)==0?s:HALF+L-s)-102;
    }
    public static boolean balloon(int from){return from==STOPS-1||from==CALLS-1;}
    public static int duration(int from){return (int)LEGS[from].durationTicks();}
    public static int standing(int from){return STARTS[from+1]-STARTS[from]-duration(from);}
    static {
        var plans=new HashMap<Integer,Pilot>();
        for(int i=0;i<CALLS;i++){
            int distance=Math.floorMod(origin(i)-origin((i+1)%CALLS),LENGTH);
            int cap=balloon(i)?225:350;
            LEGS[i]=plans.computeIfAbsent(distance,d->new Pilot(d,cap,new double[]{0},new double[]{cap},6));
            STARTS[i+1]=STARTS[i]+INTERVAL*(balloon(i)?BALLOON_SLOTS:1);
            if(standing(i)<300||standing(i)>Service.LONG_DWELL)throw new IllegalStateException("dwell "+i+" = "+standing(i));
        }
        if(STARTS[CALLS]!=PERIOD)throw new IllegalStateException("period");
    }
    public static double wrap(double s){return s-LENGTH*Math.floor(s/LENGTH);}
    public static int phase(long t){return Math.floorMod(t,PERIOD);}
    public static int from(int phase){
        int k=Arrays.binarySearch(STARTS,phase);
        return k>=0?k:-k-2;
    }
    public static double speed(int from,double elapsed){
        return (LEGS[from].positionAt(elapsed+.5)-LEGS[from].positionAt(elapsed-.5))*72;
    }
    public static double nose(int from,double elapsed){
        return wrap(origin(from)-LEGS[from].positionAt(elapsed));
    }
    public record Motion(int phase,int from,int tick,int waiting,double nose){
        public int to(){return (from+1)%CALLS;}
        public int station(){return Circuit.station(to());}
        public int lane(){return Circuit.lane(to());}
        public int left(){return STARTS[from+1]-phase;}
        public double remaining(){return Math.max(0,Math.floorMod(origin(from)-origin(to()),LENGTH)-LEGS[from].positionAt(tick));}
        public double kmh(){return waiting==0?speed(from,tick):0;}
        public double step(){return waiting>0?0:LEGS[from].positionAt(tick+1)-LEGS[from].positionAt(tick);}
        /** Preserve actual seconds until departure, only remap the door stroke. */
        public int door(){return waiting==0?0:Math.min(waiting,Math.max(100,waiting-standing(from)+Service.DWELL));}
    }
    public static Motion at(long tick){
        int phase=phase(tick),i=from(phase),elapsed=phase-STARTS[i],n=duration(i);
        int wait=elapsed<n?0:STARTS[i+1]-phase;
        return new Motion(phase,i,Math.min(n,elapsed),wait,nose(i,elapsed));
    }

    public final Line line;
    public final Route axis,parallel;
    public final Path path;
    public final long seed;
    private final byte[] terrain;
    private final String[] types=new String[TRAINS];
    private final LocalStation.Layout[] layouts=new LocalStation.Layout[STOPS];
    private final Map<Long,List<Span>> spans=new HashMap<>();
    public record Span(int index,double a,double b,Route.Pose pos) {}
    private static long cell(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
    private static int grid(double x){return (int)Math.floor(x/128.0);}
    /** Curved spans, addressed by the camera or player's 128 m neighbourhood.
     * The full straight lines are rendered through their own station axes. */
    public void nearby(double x,double z,double range,java.util.function.Consumer<Span> visit){
        for(int u=grid(x-range);u<=grid(x+range);u++)for(int v=grid(z-range);v<=grid(z+range);v++){
            var list=spans.get(cell(u,v));
            if(list!=null)for(var p:list)if(Math.abs(p.pos.x()-x)<=range&&Math.abs(p.pos.z()-z)<=range)visit.accept(p);
        }
    }
    public LocalStation.Layout layout(int i){
        if(main(i))throw new IllegalArgumentException("main station");
        if(layouts[i]==null){
            var landscape=LocalStation.Terrain.values()[terrain[i]];
            var l=LocalStation.build(i,landscape);
            // Old worlds may have been made very close to the dimension limits.
            // Keep their tracks and saved names untouched. Choose the compact
            // equivalent only when this district's usable storeys would clip.
            double grade=site(i).y();
            if(l.clearances().stream().anyMatch(v->grade+v.floor()< -64||grade+v.top()>320))
                l=LocalStation.build(i,landscape,false);
            layouts[i]=l;
        }
        return layouts[i];
    }
    public Circuit(Line line,long seed,byte[] terrain){
        if(!line.shuttle()||terrain.length!=STOPS)throw new IllegalArgumentException("invalid loop");
        this.line=line;this.seed=seed;this.terrain=terrain.clone();
        for(byte b:terrain)if(b<0||b>3)throw new IllegalArgumentException("invalid terrain");
        axis=line.route();parallel=line.opposite().route();path=new Path(line);
        int index=0;
        for(int origin:new int[]{L,HALF+L})for(int offset=0;offset<TURN;offset+=32){
            int begin=origin+offset,end=Math.min(begin+32,origin+TURN);
            Route.Pose pos=path.at((begin+end)*.5);
            spans.computeIfAbsent(cell(grid(pos.x()),grid(pos.z())),k->new ArrayList<>()).add(new Span(index++,begin,end,pos));
        }
        var random=new SplittableRandom(seed);
        // Stable shuffled decks: no long streak of a single type, no reroll
        // on chunk re-entry or load. The requested class leads the first deck.
        for(int base=0;base<TRAINS;base+=4){
            String[] deck={"A","B","C","D"};
            for(int j=3;j>0;j--)Collections.swap(Arrays.asList(deck),j,random.nextInt(j+1));
            if(base==0)Collections.swap(Arrays.asList(deck),0,Arrays.asList(deck).indexOf(line.variant()));
            else if(types[base-1].equals(deck[0]))Collections.swap(Arrays.asList(deck),0,1);
            System.arraycopy(deck,0,types,base,Math.min(4,TRAINS-base));
        }
    }
    public byte[] terrain(){return terrain.clone();}
    public int landscape(int i){return terrain[i];}
    public String variant(int train){return types[train];}
    public static String number(int train){return "C"+(3801+train);}
    private int suffix(int i){return (int)Math.floorMod((seed>>>10)+i*17,5);}
    public String name(int i){
        if(main(i))return Stations.name(i/MID);
        return PREFIX[i]+END[terrain[i]][suffix(i)];
    }
    /** Stable 3 established names + 20 districts × 4 landscapes × 5 suffixes.
     * Existing seeds and save format keep their original display names. */
    public int nameIndex(int i){
        if(main(i))return i/MID;
        return 3+(i<MID?i-1:i-2)*20+terrain[i]*5+suffix(i);
    }
    public static boolean main(int i){return i==0||i==MID||i==STOPS-1;}
    public Route.Pose site(int i){return axis.at(center(i));}
    public int nearest(double x,double z){
        return Math.clamp(Math.round((path.along(x,z)-102)*(STOPS-1)/140000.0),0,STOPS-1);
    }
    public static boolean yard(double g){
        int i=Math.clamp(Math.round((g-102)*(STOPS-1)/140000.0),0,STOPS-1);
        return Math.abs(g-center(i))<=102;
    }
    public static int axisLane(double g){g=wrap(g);return g<L?0:g<HALF?-1:g<HALF+L?1:-1;}
    public static double chain(double g){return g<L?g:HALF+L-g;}
    public final class Path extends Route {
        final double x,y,z,dx,dz;
        private Path(Line line){
            super(line.points());
            var a=line.points().getFirst();var b=line.points().getLast();
            x=a.x();y=a.y();z=a.z();
            dx=Math.signum(b.x()-x);dz=Math.signum(b.z()-z);
            for(double s=0;s<LENGTH;s+=256){
                Pose p=at(s);
                if(Math.abs(p.x())>29989000||Math.abs(p.z())>29989000)throw new IllegalArgumentException("环线大弯超出世界边界");
            }
        }
        public Circuit circuit(){return Circuit.this;}
        public double along(double X,double Z){return dx*(X-x)+dz*(Z-z);}
        public double across(double X,double Z){return dz*(X-x)-dx*(Z-z);}
        @Override public double length(){return LENGTH;}
        @Override public double minRadius(){return RADIUS;}
        @Override public Pose at(double g){
            if(!Double.isFinite(g))throw new IllegalArgumentException("non-finite orbit");
            double p=wrap(g),u,v,du,dv,k;
            boolean far=p>=HALF;
            if(far)p-=HALF;
            if(p<L){u=0;v=p;du=0;dv=1;k=0;}
            else{
                double d=p-L;
                boolean returning=d>TURN*.5;
                if(returning)d=TURN-d;
                double a=d<=BRANCH?d/RADIUS:2*THETA-d/RADIUS;
                double sn=Math.sin(a),cs=Math.cos(a);
                if(d<=BRANCH){u=RADIUS*(1-cs);v=L+RADIUS*sn;}
                else {u=RADIUS*(1-2*Math.cos(THETA)+cs);v=L+RADIUS*(2*Math.sin(THETA)-sn);}
                du=sn;dv=cs;k=1/RADIUS;
                if(returning){u=-15-u;dv=-dv;}
            }
            if(far){u=-15-u;v=L-v;du=-du;dv=-dv;}
            double fx=dz*du+dx*dv,fz=-dx*du+dz*dv;
            return new Pose(x+dz*u+dx*v,y,z-dx*u+dz*v,Math.toDegrees(Math.atan2(-fx,fz)),0,k);
        }
        @Override public double[][] speedLimits(double cap,boolean rev){
            // The actual schedule uses separate stop-to-stop plans. Any
            // generic caller gets a conservative whole-circuit curve cap.
            return new double[][]{{0},{Math.min(225,cap)}};
        }
    }
}
