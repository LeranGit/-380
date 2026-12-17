package rail380.test;

import rail380.app.LocalStation;
import rail380.app.LocalStation.*;
import java.util.*;

public final class LocalStationTest {
    private static final double HALF=.30, HEIGHT=1.80, STEP=.50, EPS=.0001;
    private static int samples;
    private static final List<String> LINK_ERRORS=new ArrayList<>();
    private static void need(boolean condition,String message){
        if(!condition)throw new AssertionError(message);
    }
    private static boolean overlaps(double ax,double az,Box b){
        return ax-HALF < b.x1()-EPS && ax+HALF > b.x0()+EPS
            && az-HALF < b.z1()-EPS && az+HALF > b.z0()+EPS;
    }
    private static double move(List<Box> boxes,double x,double prev,double z,String key){
        double top=-99;
        // AABB stepping: only a surface within one normal step can become the new foot plane.
        for(Box b:boxes)
            if(b.y1()<=prev+STEP+EPS && overlaps(x,z,b))top=Math.max(top,b.y1());
        need(top>-90 && top>=prev-STEP-EPS,key+" drop/no footing at "+x+","+prev+","+z+" -> "+top);
        for(Box b:boxes)
            if(b.y1()>top+EPS && b.y0()<top+HEIGHT-EPS && overlaps(x,z,b))
                throw new AssertionError(key+" intersect at "+x+","+top+","+z+" with "+b);
        samples++;
        return top;
    }
    private static void walk(List<Box> solid,List<Point> ps,String key){
        Point prev=ps.getFirst(); double top=move(solid,prev.x(),prev.y(),prev.z(),key);
        need(Math.abs(top-prev.y())<EPS,key+" start level mismatch");
        for(Point next:ps.subList(1,ps.size())){
            int n=(int)Math.ceil(Math.hypot(next.x()-prev.x(),next.z()-prev.z())/.075);
            for(int i=1;i<=n;i++){
                double s=(double)i/n;
                top=move(solid,prev.x()+(next.x()-prev.x())*s,top,prev.z()+(next.z()-prev.z())*s,key);
            }
            need(Math.abs(top-next.y())<.004,key+" waypoint level "+next+" actually "+top);
            prev=next;
        }
    }
    private static void roomNetwork(Layout l,String key){
        // Rasterize the union of the actual support and occupied footprints
        // at platform height. Test every hall, not only the hero camera route.
        // 0.9.2 checked only external district buildings (x>=55.7). Rooms in
        // the actual concourse lie farther west; a negative x used to alias the
        // previous row of the flattened array. Include the hall and its level.
        final double G=.34, ox=8.5, oz=Math.floor(l.bounds().z0()), height=l.anchor(Spot.SECURITY).y();
        int nx=(int)Math.ceil((l.design().approachX()+.5-ox)/G),nz=(int)Math.ceil((l.bounds().z1()-oz+1)/G);
        boolean[] ground=new boolean[nx*nz],wall=new boolean[ground.length];
        for(var b:l.boxes()){
            if(!b.solid()||b.x1()<ox-.31||b.y0()>=height+HEIGHT-EPS||b.y1()<height-.005)continue;
            boolean floor=Math.abs(b.y1()-height)<.002;
            if(!floor&&b.y1()<height+EPS)continue;
            int a=Math.max(0,(int)Math.floor((b.x0()-HALF-ox)/G)),A=Math.min(nx-1,(int)Math.ceil((b.x1()+HALF-ox)/G));
            int c=Math.max(0,(int)Math.floor((b.z0()-HALF-oz)/G)),C=Math.min(nz-1,(int)Math.ceil((b.z1()+HALF-oz)/G));
            for(int x=a;x<=A;x++)for(int z=c;z<=C;z++)if(overlaps(ox+G*x,oz+G*z,b))
                (floor?ground:wall)[z*nx+x]=true;
        }
        int[] visit=new int[ground.length];int head=0,tail=0;
        boolean[] seen=new boolean[ground.length];
        var anchor=l.anchor(height<0?Spot.ENTRY:Spot.FORECOURT);
        int sx=(int)Math.round((anchor.x()-ox)/G),sz=(int)Math.round((anchor.z()-oz)/G);
        int start=sz*nx+sx; need(ground[start]&&!wall[start],key+" room network start");
        visit[tail++]=start;seen[start]=true;
        for(;head<tail;head++){
            int cell=visit[head],x=cell%nx,z=cell/nx;
            for(int d:new int[]{-1,1,-nx,nx}){
                if(d==-1&&x==0||d==1&&x==nx-1||d==-nx&&z==0||d==nx&&z==nz-1)continue;
                int n=cell+d;
                if(ground[n]&&!wall[n]&&!seen[n]){seen[n]=true;visit[tail++]=n;}
            }
        }
        for(Room r:l.rooms()){
            Point p=r.inside();int x=(int)Math.round((p.x()-ox)/G),z=(int)Math.round((p.z()-oz)/G);
            need(x>=0&&x<nx&&z>=0&&z<nz&&Math.abs(p.y()-height)<.015,key+" room outside grid "+r);
            if(!seen[z*nx+x])LINK_ERRORS.add(key+" disconnected actual room "+r);
        }
    }
    static List<List<Point>> visits(int station){
        return switch(station){
            case 6->List.of(List.of(new Point(112.99,-7,0),new Point(112.99,-7,22.54)));
            case 13->List.of(List.of(town(145,0),town(145,-11.45)));
            case 14->List.of(List.of(town(126.5,0),town(126.5,-7.33)));
            case 15->List.of(List.of(town(63.9,0),town(63.9,8),town(66.63,8)));
            case 17->List.of(List.of(town(64,0),town(83.41,0),town(83.41,5.31)));
            case 18->List.of(List.of(town(111.22,14.3),town(99,14.3),town(99,16.88)));
            case 20->List.of(List.of(town(111.39,0),town(119.42,0),town(119.42,-7.81)));
            case 21->List.of(List.of(town(104,1.24),town(114,1.24),town(114,5.12)), List.of(town(111,-14),town(111,-23.61)));
            case 22->List.of(List.of(town(177.3,0),town(177.3,8.42)));
            default->List.of();
        };
    }
    private static Point town(double x,double z){return new Point(x,1.11,z);}
    private static void validate(Layout layout) {
        String key=layout.index()+"/"+layout.terrain();
        var boxes=layout.boxes();
        var solid=boxes.stream().filter(Box::solid).toList();
        // Keep an explicit 6,200 cap for the station shape/light cache.
        // The 40 new fixtures and exit booths bring the measured peak to 6,074;
        // this budget leaves 126 boxes of headroom, not an unbounded override.
        need(boxes.size()>350 && boxes.size()<=6200,key+" parts "+boxes.size());
        for(Box b:boxes){
            need(b.x0()<b.x1() && b.y0()<b.y1() && b.z0()<b.z1(),key+" degenerate "+b);
            need(b.x0()>=-30 && b.x1()<=300 && b.y0()>=-80 && b.y1()<=85 &&
                 b.z0()>=-150 && b.z1()<=150,key+" bounds "+b);
            // Swept train/track/catenary volume below 8.18.
            for(double x:new double[]{0,-15})
                need(!b.intersects(x-1.83,-3,-102,x+1.83,7.99,102),key+" train clearance "+b);
        }
        Bounds envelope=layout.bounds();
        need(envelope.x1()>=layout.design().approachX()+19.48,key+" access bounds");
        for(var box:boxes)need(box.x0()>=envelope.x0()&&box.x1()<=envelope.x1()&&
                                 box.z0()>=envelope.z0()&&box.z1()<=envelope.z1()&&
                                 box.y0()>=envelope.y0()&&box.y1()<=envelope.y1(),key+" bounds stale");
        need(!layout.clearances().isEmpty()&&!layout.design().title().isBlank(),key+" build metadata absent");
        for(var cut:layout.clearances())need(cut.x0()<cut.x1()&&cut.z0()<cut.z1()&&cut.floor()<cut.top(),
                                                 key+" invalid excavation envelope "+cut);
        // Verify that every waypoint has its own excavation support volume
        // and each staircase landing remains traversable in both directions.
        for(var route:Walk.values()){
            walk(solid,layout.walk(route),key+" "+route);
            if(route==Walk.ACCESS||route==Walk.PUBLIC_GALLERY||route==Walk.STREET_TERRACE)
                walk(solid,layout.walk(route).reversed(),key+" return "+route);
            for(Point point:layout.walk(route)){
                boolean inside=false;
                for(Clearance c:layout.clearances())
                    if(point.x()>=c.x0()&&point.x()<=c.x1()&&point.z()>=c.z0()&&point.z()<=c.z1()&&
                       point.y()>=c.floor()-.025&&point.y()+1.80<=c.top()+.025){inside=true;break;}
                need(inside,key+" no mapped excavation headroom "+route+" "+point);
            }
        }
        for(var tour:visits(layout.index()+1)){
            walk(solid,tour,key+" detached lounge");
            walk(solid,tour.reversed(),key+" return detached lounge");
        }
        // These are places inside the building, not vantage points obtained
        // by flying. Each witness belongs to a path walked both ways above.
        var side=layout.walk(Walk.PUBLIC_GALLERY);
        switch(layout.index()+1){
            case 2 -> need(side.getLast().y()>7,key+" observatory");
            case 3 -> need(side.getLast().y()>9,key+" peach balcony");
            case 4 -> need(side.stream().anyMatch(q->q.y()>9),key+" gate tower");
            case 5 -> need(side.getLast().y()< -3.5&&side.getLast().x()<45,key+" quay beyond the stair");
            case 7 -> need(side.stream().anyMatch(q->q.x()< -16&&q.y()>13),key+" skybridge over both lines");
            case 8 -> need(side.getLast().y()>5,key+" orchid loft");
            case 10 -> need(side.stream().anyMatch(q->q.z()>20&&q.y()>2.3&&q.y()<3)&&side.getLast().y()>7,key+" stage and boxes");
            case 11 -> need(side.getLast().y()>6,key+" granary");
        }
        Point landing=layout.walk(Walk.STREET_TERRACE).getLast();
        boolean deep=layout.anchor(Spot.SECURITY).y()<-7;
        need(landing.y()>=-7 && landing.y()<1.11 && Math.abs(landing.z())>10,
             key+" halfway street terrace is not genuinely at a different elevation");
        roomNetwork(layout,key);
        for(Spot s:new Spot[]{Spot.ENTRY,Spot.SECURITY,Spot.TICKET,Spot.WAITING,Spot.VALIDATE,
                Spot.EXIT,Spot.SERVICE_DESK,Spot.TOILET,Spot.PLATFORM_0,Spot.PLATFORM_1}){
            Point p=layout.anchor(s);
            need(Math.abs(move(solid,p.x(),p.y(),p.z(),key+" "+s)-p.y())<EPS,key+" obstruction at "+s);
        }
        for(int platform=0;platform<2;platform++){
            final int which=platform;
            var row=layout.screenGaps().stream().filter(g->g.platform()==which).toList();
            need(row.size()==14,key+" screen row count");
            double last=-102;
            var identities=new HashSet<String>();
            for(Gap g:row){
                need(g.z()>last && g.z()>-102 && g.z()<102,key+" gate order");
                need(identities.add(g.car()+"/"+g.side()),key+" duplicate door id");
                need((g.car()!=0||g.side()==1)&&(g.car()!=7||g.side()==-1),key+" end gate");
                need(Math.abs(g.z()-((g.car()-3.5)*LocalStation.PITCH+g.side()*LocalStation.GAP))<EPS,key+" axial gate alignment");
                double x1=platform==0?g.x()-.08:g.x()+.08,x2=platform==0?g.x()+.08:g.x()-.08;
                double z=g.z(),w=g.width()*.5;
                boolean frame=false;
                for(Box b:solid){
                    need(!b.intersects(Math.min(x1,x2),1.11+EPS,z-w+EPS,Math.max(x1,x2),3.49,z+w-EPS),
                         key+" obstructed screen gap "+g+" "+b);
                    if(b.part()==Part.SCREEN && b.intersects(Math.min(x1,x2),3.51,z-w+.1,Math.max(x1,x2),3.6,z+w-.1))
                        frame=true;
                }
                need(frame,key+" gate has no lintel");
                last=z;
            }
        }
        for(Spot s:new Spot[]{Spot.NAME_SIGN,Spot.DEPARTURES}){
            Sign p=layout.signs().stream().filter(q->q.spot()==s).findFirst().orElseThrow();
            need(p.normalX()==1 && p.normalZ()==0 && p.height()>=1 && p.width()>=8,key+" front facing sign "+p);
            Point c=p.center();
            for(Box b:solid) need(!b.intersects(c.x()+.058,c.y()-p.height()/2+.001,c.z()-p.width()/2+.001,
                c.x()+.10,c.y()+p.height()/2-.001,c.z()+p.width()/2-.001),key+" blocked sign face "+b);
        }
    }
    public static void main(String[] args){
        if(args.length!=0){
            for(String arg:args)validate(LocalStation.build(Integer.parseInt(arg)-1,Terrain.PLAIN));
            System.out.println("Selected spatial geometry passed: "+String.join(",",args));
            return;
        }
        var unique=new HashSet<List<Box>>();
        var districts=new HashSet<String>();
        var mainHallRoofs=new HashSet<List<Box>>();
        int min=Integer.MAX_VALUE,max=0;
        for(int i=1;i<22;i++)if(i!=11)for(Terrain t:Terrain.values()){
            Layout l=LocalStation.build(i,t); districts.add(l.design().title());
            validate(l); need(l.equals(LocalStation.build(i,t)),"unstable generated layout");
            // Strip paint from the signature; styles must not be the same shape with recolored tiles.
            need(unique.add(l.boxes().stream().map(b->new Box(b.x0(),b.y0(),b.z0(),b.x1(),b.y1(),b.z1(),0,b.solid(),b.part())).toList()),
                 "geometry repeats "+i+"/"+t);
            if(t==Terrain.PLAIN)need(mainHallRoofs.add(l.boxes().stream()
                .filter(p->(p.part()==Part.ROOF||p.part()==Part.WALKABLE) && p.x0()>8 && p.x1()<53 && p.y0()>6)
                .map(p->new Box(p.x0(),p.y0(),p.z0(),p.x1(),p.y1(),p.z1(),0,p.solid(),p.part())).toList()),
                "the working exchange hall repeats its load-bearing roof footprint on "+i);
            min=Math.min(min,l.boxes().size());max=Math.max(max,l.boxes().size());
        }
        need(LINK_ERRORS.isEmpty(),String.join("\n",LINK_ERRORS));
        need(districts.size()==20&&mainHallRoofs.size()==20,"expected 20 authored operating exchange volumes");
        System.out.printf("LocalStation: %d distinct original layouts, %d–%d parts, %d collision samples; train clearance and 28 gates checked in each.%n",unique.size(),min,max,samples);
    }
}
