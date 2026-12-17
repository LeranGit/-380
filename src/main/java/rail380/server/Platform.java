package rail380.server;

import java.util.*;
import net.minecraft.*;
import rail380.app.Stations;
import rail380.app.Service;
import rail380.app.Circuit;
import rail380.app.Passenger;
import rail380.app.LocalStation;
import rail380.app.StationAccess;
import rail380.app.LiftMotion;
import rail380.app.FareGates;
import rail380.geometry.Route;
import rail380.geometry.Route.Pose;

/** A temporary collision layer. Stored blocks and neighbouring chunks stay untouched. */
public final class Platform {
    private static final Platform client=new Platform(),server=new Platform();
    private Route route;
    private RingDeck ring;
    public static void syncFleet(boolean local,Circuit circuit,java.util.function.IntBinaryOperator dwell){
        var p=local?client:server;
        if(p.ring==null||p.ring.circuit!=circuit){
            sync(local,circuit.axis,circuit.parallel,true,0,false);
            p.deck=new Deck(circuit.axis,true);
            p.spans=new StationCollision.Spans[]{new StationCollision.Spans(circuit.axis,true),new StationCollision.Spans(circuit.parallel,true)};
            p.ring=new RingDeck(circuit);
        }
        for(int s=0;s<Circuit.STOPS;s++)for(int lane=0;lane<2;lane++)
            p.ring.doors[2*s+lane]=dwell.applyAsInt(s,lane);
    }
    private Bay[] bays;
    private Deck deck;
    private StationCollision.Spans[] spans;
    private double slide;
    private int active=-1,opposite=-1;
    private static final LiftMotion.Frame[] lifts=new LiftMotion.Frame[LiftMotion.CAR_COUNT];
    static void lift(LiftMotion.Frame f){lifts[f.car()]=f;}
    private int open=-1,other=-1;
    private static int key(int station,int lane){return station+lane*3;}
    public static void sync(boolean local,Route r,boolean rev,int dwell){
        sync(local,r,null,rev,dwell,false);
    }
    public static void sync(boolean local,Route r,Route mate,boolean reverse,int dwell,boolean leg2){
        Platform p=local?client:server;
        p.ring=null;
        if(r!=p.route){
            p.route=r;p.bays=null;p.deck=null;p.spans=null;
            if(!local)Arrays.fill(lifts,null);
            if(r!=null && Stations.valid(r)){
                if(r.shuttle){
                    p.deck=new Deck(r);
                    p.spans=new StationCollision.Spans[]{new StationCollision.Spans(r),new StationCollision.Spans(mate)};
                    p.bays=new Bay[51];
                    for(int st=0;st<3;st++){
                        p.bays[48+st]=new Bay(Stations.site(r,st),-1,st,true);
                        for(int i=0;i<8;i++){
                            p.bays[8*st+i]=new Bay(Stations.bay(r,st,i),i,st,true);
                            p.bays[8*(3+st)+i]=new Bay(Stations.bay(mate,2-st,i),i,st+3,true);
                        }
                    }
                }else{
                    p.bays=new Bay[17];
                    p.bays[16]=new Bay(r.at(102),-1,0);
                    for(int i=0;i<16;i++)p.bays[i]=new Bay(Stations.bay(r,i>=8,i%8),i%8,i>=8?1:0);
                }
            }
        }
        boolean board=Stations.boarding(dwell),dual=r!=null&&r.shuttle;
        p.active=dual?Stations.stop(leg2,reverse,0):reverse?0:1;
        p.opposite=dual?3+Stations.stop(leg2,reverse,1):-1;
        p.slide=Stations.opening(dwell);
        p.open=board?p.active:-1;
        p.other=board?p.opposite:-1;
    }
    private boolean opened(Bay bay){
        return bay.index>=0&&(ring!=null?Stations.boarding(ring.main(bay.end)):bay.end==open||bay.end==other);
    }
    public static List<class_265> shapes(boolean local,class_238 swept,List<class_265> base){
        var layer=local?client:server;
        List<class_265> found=base;
        if(layer.ring!=null)found=layer.ring.collect(swept,base,found);
        if(layer.deck!=null)found=layer.deck.collect(swept,base,found);
        if(layer.spans!=null)for(var spans:layer.spans)found=spans.collect(swept,base,found);
        if(layer.bays!=null)for(var bay:layer.bays)if(swept.method_994(bay.bounds)){
            found=bay.collect(swept,base,found);
            double slide=layer.ring!=null?Stations.opening(layer.ring.main(bay.end)):bay.end==layer.active||bay.end==layer.opposite?layer.slide:0;
            found=bay.moving(local,slide,layer.opened(bay),swept,base,found);
        }
        return TrainCollision.shapes(local,swept,found);
    }
    private static final Map<UUID,FareGates.View> readers=new HashMap<>();
    static FareGates.View fare(UUID id){return readers.getOrDefault(id,FareGates.IDLE_VIEW);}
    static boolean setFare(UUID id,FareGates.View frame){
        if(frame.equals(fare(id)))return false;
        if(frame.station()<0)readers.remove(id);else readers.put(id,frame);
        return true;
    }
    static void clearFare(){readers.clear();}
    static void trimFare(Set<UUID> live){readers.keySet().retainAll(live);}
    /** Reader leaves react to this traveller alone. Other players and mobs cannot
     * hold a validation open. The exit gate is always open while walking outward,
     * but other players' emergency egress cannot open the paid side from the street. */
    public static List<class_265> fareShapes(class_1297 entity,boolean local,class_238 swept,List<class_265> base){
        var layer=local?client:server;
        if(!(entity instanceof class_1657 player)||player.method_31549().field_7479||
            layer.route==null||!layer.route.shuttle||layer.bays==null)return base;
        var ring=layer.ring;
        double x=entity.method_23317(),y=entity.method_23318(),z=entity.method_23321();
        int st=ring==null?Stations.nearest(layer.route,x,z)*Circuit.MID:ring.circuit.nearest(x,z);
        var site=ring==null?Stations.site(layer.route,st/Circuit.MID):ring.circuit.site(st);
        if(Math.abs(site.x()-x)>130||Math.abs(site.z()-z)>130||Math.abs(site.y()-y)>24)return base;
        var here=Passenger.local(site,x,y,z);
        var gates=Circuit.main(st)?FareGates.main(st/Circuit.MID):FareGates.branch(ring.circuit.layout(st));
        var view=local?FareGates.view():fare(entity.method_5667());
        var body=entity.method_5829();
        double halfDepth=.5*Math.max(body.field_1320-body.field_1323,body.field_1324-body.field_1321);
        Pieces moving=null;
        for(int i=0;i<gates.size();i++){
            var g=gates.get(i);
            if(Math.abs(g.x()-here.x())>3||Math.abs(g.z()-here.z())>g.radius()+2||Math.abs(g.y()-here.y())>3)continue;
            if(moving==null)moving=new Pieces(site);
            int phase=view.at(st,i)?view.phase():0;
            if(g.kind()==FareGates.Kind.EXIT&&!g.outsideExit(here.x(),halfDepth))phase=FareGates.TRAVEL;
            double length=g.extension(phase);
            for(int sign:new int[]{-1,1}){
                double edge=g.z()+sign*g.radius(),tip=edge-sign*length;
                if(g.newPosts())moving.add(g.x()-.53,g.y(),edge-.1,g.x()+.53,g.y()+1.05,edge+.1);
                if(length>.001)
                    moving.add(g.x()-FareGates.LEAF_HALF_THICKNESS,g.y(),Math.min(edge,tip),
                               g.x()+FareGates.LEAF_HALF_THICKNESS,g.y()+g.height(),Math.max(edge,tip));
            }
        }
        return moving==null?base:moving.collect(swept,base,base);
    }
    private static final class Block {
        final class_238 box;
        private class_265 shape;
        Block(class_238 b){box=b;}
        class_265 shape(){
            if(shape==null)shape=class_259.method_1078(box);
            return shape;
        }
    }
    /** Static station sectors. In a multi-cell query each colliding part is
     * returned only in the first cell of its overlap with the swept box. */
    private static final class Grid {
        static final int SIZE=8;
        private static int cell(double x){return (int)Math.floor(x/SIZE);}
        final int x,z,X,Z,width;
        final List<List<Block>> cells;
        Grid(class_238 bounds,List<Block> blocks){
            x=cell(bounds.field_1323);z=cell(bounds.field_1321);
            X=cell(bounds.field_1320);Z=cell(bounds.field_1324);
            width=X-x+1;
            cells=new ArrayList<>(width*(Z-z+1));
            for(int i=0;i<width*(Z-z+1);i++)cells.add(new ArrayList<>());
            for(Block b:blocks){
                var q=b.box;
                for(int i=cell(q.field_1323);i<=cell(q.field_1320);i++)
                    for(int j=cell(q.field_1321);j<=cell(q.field_1324);j++)at(i,j).add(b);
            }
        }
        List<Block> at(int i,int j){return cells.get((i-x)+width*(j-z));}
        List<class_265> collect(class_238 q,List<class_265> base,List<class_265> found){
            int x0=Math.max(x,cell(q.field_1323)),z0=Math.max(z,cell(q.field_1321));
            int x1=Math.min(X,cell(q.field_1320)),z1=Math.min(Z,cell(q.field_1324));
            for(int i=x0;i<=x1;i++)for(int j=z0;j<=z1;j++)for(Block b:at(i,j)){
                if(!b.box.method_994(q)||i>x0&&cell(b.box.field_1323)<i||j>z0&&cell(b.box.field_1321)<j)continue;
                if(found==base)found=new ArrayList<>(base);
                found.add(b.shape());
            }
            return found;
        }
    }
    static class Pieces{
        final Pose p;
        final double c,s;
        final List<Block> blocks=new ArrayList<>();
        Grid grid;
        Pieces(Pose p){
            this.p=p;
            c=Math.cos(Math.toRadians(p.yaw()));s=Math.sin(Math.toRadians(p.yaw()));
        }
        List<class_265> collect(class_238 swept,List<class_265> base,List<class_265> found){
            if(grid!=null)return grid.collect(swept,base,found);
            for(Block b:blocks){
                if(!swept.method_994(b.box))continue;
                if(found==base)found=new ArrayList<>(base);
                found.add(b.shape());
            }
            return found;
        }
        boolean supports(class_238 q){
            List<class_265> empty=List.of();
            return !collect(q,empty,empty).isEmpty();
        }
        class_238 box(double x,double y,double z,double X,double Y,double Z){
            double cx=p.x()+c*(x+X)*.5-s*(z+Z)*.5,cz=p.z()+s*(x+X)*.5+c*(z+Z)*.5;
            double dx=(Math.abs(c*(X-x))+Math.abs(s*(Z-z)))*.5;
            double dz=(Math.abs(s*(X-x))+Math.abs(c*(Z-z)))*.5;
            return new class_238(cx-dx,p.y()+y,cz-dz,cx+dx,p.y()+Y,cz+dz);
        }
        void add(double x,double y,double z,double X,double Y,double Z){
            var b=box(x,y,z,X,Y,Z);
            blocks.add(new Block(b));
        }
    }
    /** Line.shuttle guarantees a level, axis-aligned pair. Each strip spans
     * an entire interval, so collision is independent of chunk and train range.
     * Dimensions match RailScene.Section, art/track.py and Terminal.tracks. */
    private static final class Deck extends Pieces{
        Deck(Route r){this(r,false);}
        Deck(Route r,boolean loop){
            super(r.at(0));
            double end=r.length(),mid=end*.5;
            for(int station=0;station<3;station++){
                double center=Stations.center(r,station);
                // Only at stations is there a shared deck between the two lines.
                add(-18.46,-.91,center-102,1.83,-.70,center+102);
            }
            for(double lane:new double[]{0,-15}){
                add(lane-2.70,-1.35,0,lane+2.70,-.725,end);
                add(lane-1.54,-.725,0,lane+1.54,-.55,end);
                add(lane-1.25,-.55,0,lane+1.25,-.315,end);
                for(int side:new int[]{-1,1}){
                    double rail=lane+side*.754;
                    add(rail-.0365,-.315,0,rail+.0365,0,end);
                }
                if(loop){
                    for(int i=1;i<Circuit.STOPS;i++)span(lane,Circuit.center(i-1)+102,Circuit.center(i)-102);
                }else{
                    span(lane,204,mid-102);
                    span(lane,mid+102,end-204);
                }
            }
        }
        private void span(double lane,double from,double to){
            add(lane-2.70,-.725,from,lane+2.70,-.70,to);
            for(int side:new int[]{-1,1}){
                double path=lane+side*2.07,wall=lane+side*2.564;
                add(path-.356,-.70,from,path+.356,-.524,to);
                add(wall-.095,-.70,from,wall+.095,.53,to);
            }
        }
    }
    private static final class Bay extends Pieces{
        final int index,end;
        final class_238 bounds;
        Bay(Pose p,int index,int end){this(p,index,end,false);}
        Bay(Pose p,int index,int end,boolean dual){
            super(p);this.index=index;this.end=end;
            if(index<0){
                bounds=box(-27,-5.2,-113,178,28,113);
                StationCollision.terminal(this,dual,end);
                grid=new Grid(bounds,blocks);
                liftRooms=new Pieces[4];liftAt=new class_238[4];lastLift=new LiftMotion.Frame[4];models=new Pieces[4];
                for(int j=0;j<4;j++){
                    int id=LiftMotion.car(end,j);
                    var frame=new Pieces(LiftMotion.room(p,id));
                    double z=LiftMotion.side(id);
                    liftRooms[j]=frame;
                    liftAt[j]=frame.box(41.40,LiftMotion.storey(id,0)-.20,z-1.59,
                            44.75,LiftMotion.storey(id,1)+2.84,z+1.59);
                }
                return;
            }
            bounds=box(1,-8.61,-13,8.5,7,13);
            StationCollision.platform(this,index,end,dual);
            if(dual&&end>=3){
                // Platform 2 already has a slab, stairs and canopy in Terminal.
                // Only the facing, thresholds and movable leaves belong here.
                add(1.70,.8,-12.77,1.86,1.11,12.77);
                add(1.91,1.11,-10.45,2.04,3.34,10.45);
                for(int d:new int[]{-1,1}){
                    double pos=d*Stations.GAP;
                    if(!Stations.gate(index,d)){
                        add(1.91,1.11,d*10.40,2.04,3.34,d*12.76);
                    }else{
                        add(1.91,1.11,d*11.90,2.04,3.34,d*12.76);
                        add(Service.DOCK-.10,1.11,pos-.81,Service.DOCK,3.34,pos+.81);
                    }
                }
                return;
            }
            add(1.68,.34,-12.77,7.95,1.11,12.77);
            add(7.78,1.11,(dual||end==0)&&index==4?-8.75:-12.77,7.95,2.30,(dual||end==0)&&index==3?8.75:12.77);
            add(1.83,5.31,-12.77,8.24,5.61,12.77);
            add(1.91,1.11,-10.45,2.04,3.34,10.45);
            for(int dir:new int[]{-1,1}){
                double a=dir*11.18;
                add(5.82,1.11,dir*6.375-.27,6.36,5.3,dir*6.375+.27);
                add(6.28,1.11,dir*3.512-1,6.91,2.13,dir*3.512+1);
                add(6.29,1.11,dir*8.41-.43,6.89,2.04,dir*8.41+.43);
                if(!Stations.gate(index,dir)){
                    add(1.91,1.11,dir*10.40,2.04,3.34,dir*12.76);
                    add(1.98,1.11,dir*12.62,7.9,2.33,dir*12.75);
                }else{
                    add(1.91,1.11,dir*11.90,2.04,3.34,dir*12.76);
                    // Stop the player at the boarding trigger even if the only seat is occupied.
                    add(Service.DOCK-.10,1.11,a-.81,Service.DOCK,3.34,a+.81);
                }
            }
        }
        private class_238[] liftAt;
        private Pieces[] liftRooms,models;
        private LiftMotion.Frame[] lastLift;
        private Pieces motion;
        private double stroke=-1;
        private boolean green;
        List<class_265> moving(boolean local,double slide,boolean canBoard,class_238 q,List<class_265> base,List<class_265> found){
            if(index<0){
                for(int j=0;j<4;j++)if(liftAt[j].method_994(q)){
                    int id=LiftMotion.car(end,j);
                    var next=local?LiftMotion.view(id):lifts[id];
                    if(models[j]==null||!Objects.equals(lastLift[j],next)){
                        lastLift[j]=next;
                        models[j]=new Pieces(liftRooms[j].p);
                        StationCollision.lift(models[j],next!=null?next:LiftMotion.idle(id));
                    }
                    found=models[j].collect(q,base,found);
                }
                return found;
            }else if(stroke!=slide||green!=canBoard){
                stroke=slide;green=canBoard;motion=new Pieces(p);
                StationCollision.gates(motion,index,slide);
                if(!green)for(int d:new int[]{-1,1})if(Stations.gate(index,d)){
                    double z=d*Stations.GAP;
                    motion.add(1.91,1.11,z-.81,2.04,3.34,z+.81);
                }
            }
            return motion.collect(q,base,found);
        }
    }
    static int entrance(class_3222 rider){
        if(server.bays==null || server.open<0&&server.ring==null || rider.method_5854()!=null || rider.method_7325())return 0;
        if(server.ring!=null){
            int st=server.ring.closest(rider);
            if(!Circuit.main(st))return server.ring.branch(st).entrance(rider,server.ring.doors);
        }
        for(Bay bay:server.bays)if(server.opened(bay)){
            double x=rider.method_23317()-bay.p.x(),z=rider.method_23321()-bay.p.z();
            double offset=bay.c*x+bay.s*z, pos=-bay.s*x+bay.c*z;
            if(Service.atDock(offset) && Math.abs(rider.method_23318()-bay.p.y()-1.11)<.18
                    && Math.abs(Math.abs(pos)-11.18)<.52 && Stations.gate(bay.index,pos>0?1:-1))return 8-bay.index;
        }
        return 0;
    }
    static boolean standing(class_3222 player){
        if(server.bays==null)return false;
        var feet=player.method_5829();
        var touch=new class_238(feet.field_1323,feet.field_1322-.10,feet.field_1321,
                feet.field_1320,feet.field_1322+.10,feet.field_1324);
        if(TrainCollision.supports(false,touch))return true;
        if(server.ring!=null){
            List<class_265> empty=List.of();
            if(!server.ring.collect(touch,empty,empty).isEmpty())return true;
        }
        if(server.deck!=null&&server.deck.supports(touch))return true;
        if(server.spans!=null)for(var spans:server.spans)
            if(spans.supports(touch))return true;
        for(Bay b:server.bays)if(b.bounds.method_994(feet)){
            if(b.index>=0)return true;
            List<class_265> empty=List.of();
            if(b.supports(touch)||b.supports(feet)||!b.moving(false,0,false,touch,empty,empty).isEmpty())return true;
        }
        return false;
    }
    static boolean exit(class_3222 player,class_3218 world){
        if(!standing(player) || player.method_5854()!=null)return false;
        int px=(int)Math.floor(player.method_23317()),pz=(int)Math.floor(player.method_23321());
        for(int r=0;r<=24;r++)for(int i=-r;i<=r;i++)for(int j=0;j<(r==0?1:4);j++){
            if(r>0 && i==r)continue;
            int X=px+(j==0?i:j==1?r:j==2?-i:-r), Z=pz+(j==0?-r:j==1?i:j==2?r:-i);
            if(!world.method_37116(class_1923.method_8331(X>>4,Z>>4)))continue;
            int y=world.method_8624(class_2902.class_2903.field_13202,X,Z);
            if(y<-63 || y>player.method_23318()-3)continue;
            var floor=new class_2338(X,y-1,Z);
            if(!world.method_8320(floor).method_26216(world,floor))continue;
            if(!world.method_8320(new class_2338(X,y,Z)).method_26215()
                ||!world.method_8320(new class_2338(X,y+1,Z)).method_26215())continue;
            player.field_6017=0;player.method_14251(world,X+.5,y,Z+.5,player.method_36454(),0);return true;
        }
        return false;
    }
    /** Check the entire standing envelope, never just the centre column. */
    static boolean worldClear(class_3218 w,double x,double y,double z){
        if(y< -64||y+1.80>=320)return false;
        for(int i=(int)Math.floor(x-.30);i<x+.30;i++)for(int k=(int)Math.floor(z-.30);k<z+.30;k++){
            if(!w.method_37116(class_1923.method_8331(i>>4,k>>4)))return false;
            for(int j=(int)Math.floor(y);j<y+1.8;j++){
                var state=w.method_8320(new class_2338(i,j,k));
                if(state.method_26215())continue;
                // No collision does not imply a safe dismount: don't put the
                // passenger into fluid, contact damage, a web or a portal.
                if(!state.method_26227().method_15769())return false;
                switch(class_7923.field_41175.method_10221(state.method_26204()).toString()){
                    case "minecraft:fire","minecraft:soul_fire","minecraft:wither_rose",
                        "minecraft:sweet_berry_bush","minecraft:powder_snow","minecraft:cobweb",
                        "minecraft:nether_portal","minecraft:end_portal","minecraft:end_gateway" -> {return false;}
                }
            }
        }
        // Vanilla shape intersection, not !isAir(): e.g. an invisible light
        // has no body, whereas a barrier is invisible but physically solid.
        class_238 envelope=new class_238(x-.30,y,z-.30,x+.30,y+1.80,z+.30);
        return w.method_18026(envelope);
    }
    static boolean passable(class_3218 w,double x,double y,double z){
        // The platform has its own modelled support. Restoring an existing
        // interior place, on the other hand, uses the train's local mesh.
        class_238 envelope=new class_238(x-.30,y,z-.30,x+.30,y+1.80,z+.30);
        return worldClear(w,x,y,z)&&shapes(false,envelope,List.of()).isEmpty()
            &&!shapes(false,new class_238(x-.29,y-.024,z-.29,x+.29,y,z+.29),List.of()).isEmpty();
    }

    /** Side doors and vestibules have the same physical frame on either lane.
     * Leave exactly through the door just traversed; don't use the fallback
     * landing meant for a damaged mount or an explicit leave command. */
    static boolean stepOff(Ride seat,class_3218 world,Service train){
        if(!seat.valid(world)||!train.walking())return false;
        Pose to=Service.coachPose(train.route,train.coach(),train.seatS(false),train.along(),train.side());
        double y=to.y()+1.112;
        if(!train.green()||train.side()<Service.SILL-1e-6||!Service.atPortal(train.coach(),train.along())
                ||!passable(world,to.x(),y,to.z()))return false;
        return seat.releaseAt(to.x(),y,to.z());
    }

    static boolean terminal(class_3222 player,class_3218 world,boolean outside,int back){
        if(server.bays==null || player.method_5854()!=null)return false;
        Route r=server.route;
        if(server.ring!=null){
            int st=back>=0&&back<Circuit.STOPS?back:server.ring.closest(player);
            if(!Circuit.main(st)){
                var local=server.ring.branch(st);
                var mark=local.layout.anchor(outside?LocalStation.Spot.FORECOURT:LocalStation.Spot.ENTRY);
                return local.land(player,world,mark,back>=0?Double.POSITIVE_INFINITY:StationAccess.RECALL);
            }
            back=back<0?-1:st/Circuit.MID;
        }
        boolean restore=r.shuttle&&back>=0&&back<=2;
        Bay center=server.bays[r.shuttle?48+(restore?back:Stations.nearest(r,player.method_23317(),player.method_23321())):16];
        double dx=outside?167:76,z0=outside?6:0;
        double x=center.p.x()+center.c*dx-center.s*z0,z=center.p.z()+center.s*dx+center.c*z0;
        double y=center.p.y()+(outside?-4.388:1.112);
        int X=(int)Math.floor(x),Z=(int)Math.floor(z);
        if(!restore&&Math.hypot(player.method_23317()-x,player.method_23321()-z)>264)return false;
        if(!restore&&!world.method_37116(class_1923.method_8331(X>>4,Z>>4))&&!player.method_7337())return false;
        for(int j=0;j<3;j++)if(!world.method_8320(new class_2338(X,(int)Math.floor(y)+j,Z)).method_26215())return false;
        player.field_6017=0;
        player.method_14251(world,x,y,z,(float)center.p.yaw()+90,0);
        return true;
    }
    static boolean visit(class_3222 player,class_3218 world,boolean end,int index){
        return visit(player,world,end?1:0,0,index);
    }
    static boolean visit(class_3222 player,class_3218 world,int station,int lane,int index){
        if(server.bays==null)return false;
        if(server.ring!=null){
            if(station<0||station>=Circuit.STOPS||lane<0||lane>1||index<0||index>=8)return false;
            if(!Circuit.main(station)){
                var local=server.ring.branch(station);
                double z=((index-3.5)*Stations.PITCH+(index==7?-5:5))*(lane==0?1:-1);
                var level=local.layout.anchor(lane==0?LocalStation.Spot.PLATFORM_0:LocalStation.Spot.PLATFORM_1);
                return local.land(player,world,new LocalStation.Point(lane==0?3.32:-18.32,level.y(),z),58);
            }
            station/=Circuit.MID;
        }
        Bay bay=server.bays[index+key(station,lane)*8];
        Pose p=bay.p;
        double lateral=lane==1?2.79:4.55;
        double x=p.x()+bay.c*lateral-bay.s*(index==7?-5:5),y=p.y()+1.112;
        double z=p.z()+bay.s*lateral+bay.c*(index==7?-5:5);
        if(Math.hypot(Math.hypot(player.method_23317()-x,player.method_23321()-z),player.method_23318()-y)>58)return false;
        int X=(int)Math.floor(x),Y=(int)Math.floor(y),Z=(int)Math.floor(z);
        if(!world.method_37116(class_1923.method_8331(X>>4,Z>>4)))return false;
        for(int dy=0;dy<3;dy++)if(!world.method_8320(new class_2338(X,Y+dy,Z)).method_26215())return false;
        player.field_6017=0;
        player.method_14251(world,x,y,z,(float)p.yaw()+(index==7?157:23),1);
        return true;
    }

    static boolean localEntry(class_3222 p,class_3218 world,int st){
        if(server.ring==null||Circuit.main(st))return false;
        var b=server.ring.branch(st);
        var gate=b.layout.anchor(LocalStation.Spot.SECURITY);
        return b.land(p,world,new LocalStation.Point(gate.x()+2,gate.y(),gate.z()),160);
    }
    private static final class Local extends Pieces {
        final LocalStation.Layout layout;
        final class_238 bounds;
        final Pieces[] gates=new Pieces[2];
        final int[] prior={-1,-1};
        Local(Circuit route,int st){
            super(route.site(st));layout=route.layout(st);
            var b=layout.bounds();
            bounds=box(b.x0()-.01,b.y0()-.01,b.z0()-.01,b.x1()+.01,b.y1()+.01,b.z1()+.01);
            for(var part:layout.boxes())if(part.solid())add(part.x0(),part.y0(),part.z0(),part.x1(),part.y1(),part.z1());
            for(var gap:layout.screenGaps()){
                double x=gap.platform()==0?Service.DOCK-.05:-15-Service.DOCK+.05;
                add(x-.05,1.11,gap.z()-.81,x+.05,3.34,gap.z()+.81);
            }
            grid=new Grid(bounds,blocks);
        }
        List<class_265> gates(int[] doors,class_238 q,List<class_265> base,List<class_265> found){
            for(int side=0;side<2;side++){
                int time=doors[2*layout.index()+side];
                double slide=Stations.opening(time);
                boolean green=Stations.boarding(time);
                int stamp=(int)Math.round(100000*slide)+(green?200000:0);
                if(prior[side]!=stamp){
                    prior[side]=stamp;
                    Pieces panels=gates[side]=new Pieces(p);
                    for(var g:layout.screenGaps())if(g.platform()==side){
                        if(!green){
                            double x=side==0?1.975:-16.975;
                            panels.add(x-.065,1.11,g.z()-.81,x+.065,3.34,g.z()+.81);
                        }
                        for(int d:new int[]{-1,1}){
                            double w=g.width()*.25,z=g.z()+d*w*(1+2*slide);
                            panels.add(g.x()-.06,1.11,z-w,g.x()+.06,3.50,z+w);
                        }
                    }
                }
                found=gates[side].collect(q,base,found);
            }
            return found;
        }
        int entrance(class_3222 player,int[] doors){
            var here=Passenger.local(p,player.method_23317(),player.method_23318(),player.method_23321());
            if(Math.abs(here.y()-1.11)>.18)return 0;
            for(var g:layout.screenGaps()){
                if(!Stations.boarding(doors[2*layout.index()+g.platform()]))continue;
                double x=g.platform()==0?here.x():-15-here.x();
                if(Service.atDock(x)&&Math.abs(here.z()-g.z())<.52)return g.platform()==0?8-g.car():1+g.car();
            }
            return 0;
        }
        boolean land(class_3222 player,class_3218 world,LocalStation.Point mark,double max){
            double u=mark.x(),v=mark.z();
            double x=p.x()+c*u-s*v,y=p.y()+mark.y()+.002,z=p.z()+s*u+c*v;
            if(Math.hypot(player.method_23317()-x,player.method_23321()-z)>max)return false;
            if(y< -64||y+1.8>=320)return false;
            var body=new class_238(x-.30,y,z-.30,x+.30,y+1.80,z+.30);
            var floor=new class_238(x-.29,y-.024,z-.29,x+.29,y,z+.29);
            if(supports(body)||!supports(floor))return false;
            // A fractional spawn can straddle four columns. Never validate
            // headroom using just the column under the centre of the player.
            for(int X=(int)Math.floor(x-.30);X<x+.30;X++)for(int Z=(int)Math.floor(z-.30);Z<z+.30;Z++){
                if(!Double.isInfinite(max)&&!world.method_37116(class_1923.method_8331(X>>4,Z>>4)))return false;
                for(int Y=(int)Math.floor(y);Y<y+1.8;Y++)
                    if(!world.method_8320(new class_2338(X,Y,Z)).method_26215())return false;
            }
            player.field_6017=0;
            player.method_14251(world,x,y,z,(float)p.yaw()+(u<0?-90:90),0);return true;
        }
    }

    /** Only instantiate touched station grids and a small moving cache of
     * curved slabs. Contact positions and the render mesh share chainage. */
    private static final class RingDeck {
        final Circuit circuit;
        final int[] doors=new int[2*Circuit.STOPS];
        final Local[] stations=new Local[Circuit.STOPS];
        final Curve[] curves=new Curve[16];
        RingDeck(Circuit c){circuit=c;}
        int main(int key){return doors[2*(key%3)*Circuit.MID+key/3];}
        int closest(class_3222 p){return circuit.nearest(p.method_23317(),p.method_23321());}
        Local branch(int st){
            if(stations[st]==null)stations[st]=new Local(circuit,st);
            return stations[st];
        }
        Curve curve(Circuit.Span span){
            int slot=span.index()%curves.length;
            if(curves[slot]==null||curves[slot].tag!=span.index())curves[slot]=new Curve(circuit,span);
            return curves[slot];
        }
        List<class_265> collect(class_238 q,List<class_265> base,List<class_265> found){
            double x=(q.field_1323+q.field_1320)*.5,z=(q.field_1321+q.field_1324)*.5;
            int i=circuit.nearest(x,z);
            double da=circuit.path.along(x,z),du=circuit.path.across(x,z);
            // Include the swept volume, not just its centre. The exact shape
            // comes from the same district model used for drawing.
            double reach=.5*Math.max(q.field_1320-q.field_1323,q.field_1324-q.field_1321);
            if(!Circuit.main(i)&&StationAccess.vicinity(du,da-Circuit.center(i),reach)){
                var l=branch(i);
                if(l.bounds.method_994(q)){
                    found=l.collect(q,base,found);
                    found=l.gates(doors,q,base,found);
                }
            }
            if(da>24&&da<Circuit.L-24)return found;
            double radius=20+Math.min(400,.5*Math.max(q.field_1320-q.field_1323,q.field_1324-q.field_1321));
            var spans=new ArrayList<Circuit.Span>(2);
            circuit.nearby(x,z,radius,spans::add);
            for(var span:spans){
                var b=curve(span);
                if(b.bounds.method_994(q))found=b.collect(q,base,found);
            }
            return found;
        }
    }
    private static final class Curve extends Pieces {
        final class_238 bounds;
        final int tag;
        Curve(Circuit route,Circuit.Span span){
            super(span.pos());tag=span.index();
            bounds=box(-4,-81,-19,4,8,19);
            add(-1.88,-2.08,-1.43,1.88,-1.22,1.43);
            add(-1.19,-80,-1.10,1.19,-2.08,1.10);
            add(-2.449,-.70,-.156,-2.158,6.82,.156);
            add(-2.31,6.18,-.09,.39,6.34,.09);
            add(-.07,5.61,-.08,.07,6.19,.08);
            for(double g=span.a();g<span.b();g+=.5){
                Pieces t=new Pieces(route.path.at(g+.25));
                double a=.251;
                for(int d:new int[]{-1,1}){
                    double rail=.754*d,wall=d*2.564;
                    t.add(rail-.0365,-.315,-a,rail+.0365,0,a);
                    t.add(wall-.095,-.70,-a,wall+.095,.53,a);
                    double foot=d*2.07;
                    t.add(foot-.356,-.70,-a,foot+.356,-.524,a);
                }
                t.add(-2.70,-1.35,-a,2.70,-.70,a);
                t.add(-1.54,-.725,-a,1.54,-.55,a);
                t.add(-1.25,-.55,-a,1.25,-.315,a);
                t.add(-.018,5.582,-a,.018,5.621,a);
                blocks.addAll(t.blocks);
            }
            grid=new Grid(bounds,blocks);
        }
    }
}
