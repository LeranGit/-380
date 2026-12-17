import java.util.*;
import rail380.app.*;
import rail380.app.LocalStation.*;
import rail380.geometry.Route;
import rail380.server.Platform;

/**
 * Uses the shipping Platform collision layer and Mojang's VoxelShape step solver.
 * No world, command, game process, key input or GameTest plug-in is involved.
 */
final class DistrictVoxel {
    private static int routes,open,closed,interiors,negative,booths;
    private static void need(boolean val,String m){if(!val)throw new AssertionError(m);}
    private static double[] world(Route.Pose p,Point q){
        double a=Math.toRadians(p.yaw()),c=Math.rint(Math.cos(a)),s=Math.rint(Math.sin(a));
        return new double[]{p.x()+q.x()*c-q.z()*s,p.y()+q.y(),p.z()+q.x()*s+q.z()*c};
    }
    private static boolean follow(Route.Pose p,Point q){
        double[] to=world(p,q);
        int n=Math.max(1,(int)Math.ceil(Math.hypot(to[0]-VoxelWalk.x,to[2]-VoxelWalk.z)/.145));
        for(int k=n;k>0;k--)
            if(!VoxelWalk.move((to[0]-VoxelWalk.x)/k,(to[2]-VoxelWalk.z)/k,.50))return false;
        return true;
    }
    private static void begin(Route.Pose p,Point start){
        double[] xyz=world(p,start);
        VoxelWalk.x=xyz[0];VoxelWalk.y=xyz[1]+.00001;VoxelWalk.z=xyz[2];
        need(VoxelWalk.move(0,0,.50),"no support at "+start);
    }
    private static void walk(Circuit c,int st,Walk kind,boolean reverse){
        Layout l=c.layout(st);var p=c.site(st);
        List<Point> ps=l.walk(kind);
        if(reverse)ps=ps.reversed();
        begin(p,ps.getFirst());
        for(Point q:ps.subList(1,ps.size())){
            need(follow(p,q),c.name(st)+" blocked "+kind+" after "+Math.round((VoxelWalk.x-p.x())*100)/100.0+
                              ","+Math.round((VoxelWalk.z-p.z())*100)/100.0+
                              " on "+(VoxelWalk.local?"client":"server")+" yaw="+p.yaw()+" to "+q);
            need(Math.abs(VoxelWalk.y-world(p,q)[1])<.002,"wrong floor level "+c.name(st)+" "+kind+" "+q);
        }
        routes++;
    }
    private static void aperture(Circuit c,int st,int lane,boolean openDoor){
        Layout l=c.layout(st);var p=c.site(st);
        Gap g=l.screenGaps().stream().filter(v->v.platform()==lane&&v.car()==3&&v.side()==1).findFirst().orElseThrow();
        Platform.syncFleet(VoxelWalk.local,c,(s,d)->s==st&&d==lane&&openDoor?200:0);
        begin(p,new Point(lane==0?4.6:-19.4,LocalStation.PLATFORM_Y,g.z()));
        boolean go=follow(p,new Point(lane==0?1.86:-16.86,LocalStation.PLATFORM_Y,g.z()));
        need(go==openDoor,"screen expected "+openDoor+" lane="+lane+" station="+st+" yaw="+p.yaw()+" pos="+VoxelWalk.x+","+VoxelWalk.z);
        if(go)open++;else closed++;
    }
    private static void interiors(Circuit c,int st){
        Layout l=c.layout(st);var p=c.site(st);
        need(l.boxes().stream().noneMatch(q->!(q.x0()<q.x1()&&q.y0()<q.y1()&&q.z0()<q.z1())),
             "degenerate/inverted part (renderer would crash) "+st);
        var g=ExitGate.small(l);
        var approach=new Point(g.x()-1.6,g.y(),g.z());
        var finish=new Point(g.x()+1.6,g.y(),g.z());
        begin(p,approach);
        need(follow(p,finish),"blocked exit booth "+st+" "+g);
        need(Math.abs(VoxelWalk.y-world(p,finish)[1])<.002,"exit booth level "+st);
        booths++;
        for(int s:new int[]{-1,1}){
            double z=g.z()+s*(g.width()+.21);
            begin(p,new Point(g.x()-(StationAccess.below(l)?3.8:1.6),g.y(),z));
            need(!follow(p,new Point(g.x(),g.y(),z)),"no solid booth side "+st+" "+s);
            negative++;
        }
        for(var d:StationInteriors.devices(l)){
            var room=l.rooms().get(d.wing());
            Point start=d.wing()==0?l.anchor(Spot.WAITING):StationAccess.below(l)?l.anchor(Spot.EXIT):new Point(21,1.11,-11.1);
            begin(p,start);
            for(var q:List.of(room.threshold(),room.inside())){
                need(follow(p,q),"room blocked "+st+" "+d.service().label()+" "+q);
                need(Math.abs(VoxelWalk.y-world(p,q)[1])<.002,"wrong room floor "+st+" "+q);
            }
            var a=d.approach();var t=d.center();var feet=new Passenger.Place(a.x(),a.y(),a.z());
            double y=a.y()+1.62,dx=t.x()-a.x(),dy=t.y()-y,dz=t.z()-a.z();
            var picked=StationInteriors.pick(l,feet,y,dx,dy,dz);
            need(picked!=null&&picked.device().equals(d),"device ray failed "+st+" "+d);
            need(StationInteriors.pick(l,feet,y,dx,dy,-dz)==null,"wrong-facing accepted "+st+" "+d);
            var other=new Passenger.Place(a.x(),a.y()+3,a.z());
            need(StationInteriors.pick(l,other,y+3,dx,dy,dz)==null,"wrong floor accepted "+st+" "+d);
            var far=new Passenger.Place(a.x(),a.y(),a.z()-d.side()*2.1);
            need(StationInteriors.pick(l,far,y,dx,dy,dz)==null,"far ray accepted "+st+" "+d);
            var back=new Passenger.Place(a.x(),a.y(),t.z()+d.side()*.55);
            need(StationInteriors.pick(l,back,y,dx,dy,-dz)==null,"backside ray accepted "+st+" "+d);
            need(follow(p,room.threshold()),"room threshold return blocked "+st+" "+d);
            Point worker=StationInteriors.staff(l,d.wing());
            need(Math.abs(worker.x()-a.x())>.90&&Math.hypot(worker.x()-room.threshold().x(),worker.z()-room.threshold().z())<3.0,
                 "employee can mask the device or doorway "+st+" "+d+" "+worker);
            need(follow(p,worker)&&Math.abs(VoxelWalk.y-world(p,worker)[1])<.002,
                 "employee position not reachable "+st+" "+d+" "+worker);
            need(follow(p,room.threshold())&&follow(p,start),"employee position return blocked "+st+" "+d);
            interiors++;negative+=4;
        }
    }
    private static void test(Circuit c,int st){
        Platform.syncFleet(VoxelWalk.local,c,(a,b)->0);
        for(Walk k:Walk.values())walk(c,st,k,false);
        walk(c,st,Walk.ACCESS,true);
        walk(c,st,Walk.PUBLIC_GALLERY,true);
        interiors(c,st);
        for(int lane=0;lane<2;lane++)for(boolean state:new boolean[]{false,true})
            aperture(c,st,lane,state);
    }
    public static void main(String[] args){
        if(args.length>0&&args[0].equals("compact")){compact();return;}
        byte[] types=new byte[Circuit.STOPS];
        for(int landscape=0;landscape<4;landscape++)for(int yaw:new int[]{0,90,180,270}){
            for(int i=0;i<types.length;i++)types[i]=(byte)((i+landscape)%4);
            var line=Line.shuttle("B",-132.63,80.62,11.18,yaw);
            var c=new Circuit(line,819903,types);
            for(boolean client:new boolean[]{false,true}){
                VoxelWalk.local=client;
                for(int st=1;st<Circuit.STOPS-1;st++)if(!Circuit.main(st))test(c,st);
            }
        }
        int combinations=20*4*4*2;
        need(routes==combinations*(Walk.values().length+2)&&closed==combinations*2&&open==closed,"coverage");
        need(interiors==2*combinations&&booths==combinations&&negative==10*combinations,"interior coverage");
        System.out.printf(Locale.ROOT,"BRANCH INTERIORS PASS: %d approaches + actual interaction ray and reverse traversal; %d physical exit booth traversals; %d wall, wrong-floor, rear, far and wrong-facing negatives%n",interiors,booths,negative);
        System.out.printf(Locale.ROOT,"VOXEL DISTRICT PASS: %d production-layer walks, %d closed rejected + %d open passed, %d Mojang VoxelShape moves, maximum rise/drop %.6f m%n",
            routes,closed,open,VoxelWalk.count,VoxelWalk.maxRise);
        compact();
    }
    private static void compact(){
        int fixtures=interiors,gates=booths;
        var types=new byte[Circuit.STOPS];
        try{
            var key=Circuit.class.getDeclaredField("layouts");key.setAccessible(true);
            for(double y:new double[]{-61,277})for(int land=0;land<4;land++){
                Arrays.fill(types,(byte)land);
                var c=new Circuit(Line.shuttle("A",2.25,y,7.3,0),12345L,types);
                var layouts=(Layout[])key.get(c);
                for(int st=1;st<Circuit.STOPS-1;st++)if(!Circuit.main(st))
                    layouts[st]=LocalStation.build(st,LocalStation.Terrain.values()[land],false);
                VoxelWalk.local=false;
                Platform.syncFleet(false,c,(st,lane)->0);
                for(int st=1;st<Circuit.STOPS-1;st++)if(!Circuit.main(st)){
                    walk(c,st,Walk.ENTRY_TO_HALL,false);
                    walk(c,st,Walk.WEST_TO_EXIT,false);
                    interiors(c,st);
                }
            }
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
        need(interiors-fixtures==320&&booths-gates==160,"compact coverage");
        System.out.printf(Locale.ROOT,"COMPACT DISTRICTS PASS: %d reachable devices, %d exit booths at altitude limits, four terrain palettes%n",
                           interiors-fixtures,booths-gates);
    }
}
