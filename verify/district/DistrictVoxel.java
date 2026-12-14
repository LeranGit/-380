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
    private static int routes,open,closed;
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
    private static void test(Circuit c,int st){
        Platform.syncFleet(VoxelWalk.local,c,(a,b)->0);
        for(Walk k:Walk.values())walk(c,st,k,false);
        walk(c,st,Walk.ACCESS,true);
        walk(c,st,Walk.PUBLIC_GALLERY,true);
        for(int lane=0;lane<2;lane++)for(boolean state:new boolean[]{false,true})
            aperture(c,st,lane,state);
    }
    public static void main(String[] args){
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
        System.out.printf(Locale.ROOT,"VOXEL DISTRICT PASS: %d production-layer walks, %d closed rejected + %d open passed, %d Mojang VoxelShape moves, maximum rise/drop %.6f m%n",
            routes,closed,open,VoxelWalk.count,VoxelWalk.maxRise);
    }
}
