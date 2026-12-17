package rail380.test;
import java.util.*;
import rail380.app.*;
import rail380.geometry.Route;
import static rail380.app.Earthworks.Kind.*;

public final class LoopWorksTest {
    private record Voxel(int x,int y,int z){}
    private record Cell(int x,int z){}
    private static void require(boolean okay,String message){if(!okay)throw new AssertionError(message);}
    private static final class Terrain implements Earthworks.World {
        final Map<Voxel,Earthworks.Kind> map=new HashMap<>();
        final Set<Cell> missing=new HashSet<>();
        int reads,writes;
        boolean failure;
        @Override public boolean inPath(int lane,int u,int h){return Math.abs(u)<=1&&h>=0&&h<=4;}
        @Override public double curveLeft(int h){return h>=0&&h<=4?-1.7:Double.POSITIVE_INFINITY;}
        @Override public double curveRight(int h){return h>=0&&h<=4?1.7:Double.NEGATIVE_INFINITY;}
        public String blockId(int x,int y,int z){require(loaded(x,z),"metadata on unloaded");return "test:placed";}
        public boolean loaded(int x,int z){return !missing.contains(new Cell(x>>4,z>>4));}
        public Earthworks.Kind get(int x,int y,int z){require(loaded(x,z),"read unloaded");reads++;return at(new Voxel(x,y,z));}
        public boolean set(int x,int y,int z,Earthworks.Kind k){
            require(loaded(x,z),"write unloaded");
            Voxel q=new Voxel(x,y,z);
            require(at(q)==AIR||Earthworks.natural(at(q)),"modified protected existing voxel "+q);
            if(failure)return false;
            writes++;map.put(q,k);return true;
        }
        Earthworks.Kind at(Voxel b){return map.getOrDefault(b,AIR);}
        void put(Voxel b,Earthworks.Kind k){map.put(b,k);}
        void tick(LoopWorks e){
            require(reads<=36000&&writes<=2048,"tick budget "+reads+"/"+writes);
            reads=writes=0;e.beginTick();
        }
    }
    private static final class Tickets implements Corridor.Chunks {
        final Set<Cell> held=new HashSet<>();
        int issued;
        public boolean ready(int x,int z){
            for(Cell h:held)if(Math.max(Math.abs(h.x-x),Math.abs(h.z-z))<=LeadChunks.RADIUS)return true;
            return false;
        }
        public void acquire(int x,int z){require(held.add(new Cell(x,z)),"duplicate");issued++;}
        public void release(int x,int z){require(held.remove(new Cell(x,z)),"leaked/unbalanced release");}
    }
    private static final class Rig {
        final Circuit c;
        final Service t;
        final Terrain w=new Terrain();
        final LoopWorks e;
        final Earthworks works;
        Rig(int yaw,double fraction){
            Line line=Line.shuttle("A",-1027+fraction,66.31,-326.69,yaw);
            c=new Circuit(line,2013L,new byte[Circuit.STOPS]); t=new Service(c,4);
            works=new Earthworks(line,w);e=new LoopWorks(c,works,w);
        }
        void nose(double g){t.sync(new Circuit.Motion(0,0,0,0,Circuit.wrap(g)),true,false);}
        Voxel block(double g,double lateral,int h){return block(c.path.at(g),lateral,h);}
        Voxel block(Route.Pose p,double lateral,int h){
            double a=Math.toRadians(p.yaw());
            return new Voxel((int)Math.floor(p.x()+Math.cos(a)*lateral),(int)Math.floor(p.y())+h,
                             (int)Math.floor(p.z()+Math.sin(a)*lateral));
        }
        boolean tick(boolean occupied){
            w.tick(e);
            return e.front(t,4,occupied);
        }
        void warm(){
            boolean ok=false;
            for(int i=0;i<14&&!ok;i++)ok=tick(false);
            require(ok,"couldn't warm full train: "+e.reason());
        }
    }
    private static double diagonal(Circuit c){
        for(int d=40;d<Circuit.TURN/2;d++){
            double a=Math.abs(Math.IEEEremainder(c.path.at(Circuit.L+d).yaw(),90));
            if(a>34&&a<42)return Circuit.L+d+.125;
        }
        throw new AssertionError("diagonal not found");
    }
    private static void stationary(int yaw,double frac){
        Rig r=new Rig(yaw,frac);
        r.nose(93152.32);
        Voxel back=r.block(93152+196,0,2);
        r.w.put(back,ROCK);r.w.tick(r.e);
        require(!r.e.front(r.t,4,true),"first sight must budget full train");
        r.warm();require(r.w.at(back)==AIR,"initial furthest coach not clear");
        Voxel edge=r.block(93152-17,3.6,2),hazard=r.block(93152-15,0,2);
        r.w.put(edge,PROTECTED);r.w.put(hazard,PROTECTED);
        require(!r.tick(false)&&r.e.reason().contains("C3805")&&r.e.reason().contains("test:placed"),"train-specific hard hold");
        r.w.put(hazard,AIR);
        require(r.tick(false)&&r.e.reason().isEmpty(),"straight track edge falsely stopped train");
        require(r.w.at(edge)==PROTECTED,"straight edge altered");
        r.w.put(hazard,ROCK);r.w.failure=true;
        require(!r.tick(false)&&r.e.reason().contains("更新未完成"),"failed write confused with protected");
        r.w.failure=false;
        require(r.tick(false)&&r.w.at(hazard)==AIR,"first repaired tick must resume");
    }
    private static void passenger(int yaw){
        Rig r=new Rig(yaw,.24);
        r.nose(73616.73);
        r.warm();
        r.t.boardAtDoor(3);  // At the vestibule, well outside the previous coach-centre check.
        double place=r.t.seatS(false)+r.t.along()-Service.coachOffset(r.t.coach());
        Voxel ob=r.block(place,0,2);
        r.w.put(ob,PROTECTED);
        require(!r.tick(true)&&r.e.reason().contains("载客车厢附近"),"actual passenger position was missed");
        r.w.put(ob,AIR);require(r.tick(true),"repaired occupied vestibule did not resume");
        r.t.coach(0);
        ob=r.block(r.t.seatS(true),0,2);r.w.put(ob,PROTECTED);
        require(!r.tick(true)&&r.e.reason().contains("载客车厢附近"),"rear driving cabin was missed");
        r.w.put(ob,AIR);require(r.tick(true),"repaired rear driving cabin did not resume");
    }
    private static void curved(int yaw,double frac){
        Rig r=new Rig(yaw,frac);
        double g=diagonal(r.c);
        r.nose(g+15.6);
        Voxel centre=r.block(g,0,2),edge=r.block(g,-3.5,2),plant=r.block(g-5,1.7,2);
        r.w.put(edge,PROTECTED);r.w.put(plant,PLANT);r.w.put(centre,ROCK);
        r.warm();
        require(r.w.at(centre)==AIR&&r.w.at(plant)==AIR&&r.w.at(edge)==PROTECTED,"diagonal geometry excavation");
        for(double d=-.49;d<.51;d+=.01){
            var p=r.c.path.at(g+d);
            require(!LoopWorks.intersects(p,edge.x,edge.z,.501,-1.70,1.70),"edge fixture intersects actual car");
        }
        var client=new Playback();client.accept(Fleet.map(r.c,3),0);
        byte[] view=TrackWindow.packet(3,r.works,0,r.e,centre.x+.5,centre.z+.5);
        client.accept(view,1);
        require(client.window()!=TrackWindow.OPEN&&client.window().turnReady(Math.floor(g),Math.floor(g)+1),"arc clearance window");
        require(!client.window().turnReady(Math.floor(g)+600,Math.floor(g)+601),"arc outside window");
        r.w.put(centre,PROTECTED);
        require(!r.tick(false)&&r.e.reason().contains("保护方块"),"curve obstruction unrecognized");
        client.accept(TrackWindow.packet(3,r.works,0,r.e,centre.x+.5,centre.z+.5),2);
        require(client.window().turnReady(Math.floor(g),Math.floor(g)+1),"built rail vanished under a guard obstruction");
        var prior=client.window();
        client.accept(TrackWindow.packet(2,r.works,0),3);
        require(client.window()==prior,"stale revision replaced the accepted window");
        r.w.put(centre,AIR);
        require(r.tick(false),"curve did not resume");
        Cell missing=new Cell(centre.x>>4,centre.z>>4);
        r.w.missing.add(missing);
        require(!r.tick(false)&&r.e.reason().contains("等待区块"),"unloaded hard-hold labeling");
        client.accept(TrackWindow.packet(3,r.works,0,r.e,centre.x+.5,centre.z+.5),4);
        require(client.window().turnReady(Math.floor(g),Math.floor(g)+1),"built rail vanished in an unread chunk");
        r.e.advance(r.t,4);r.e.around(centre.x,centre.z,1);
        require(r.e.reason().contains("等待区块"),"background replaced current hold");
        r.w.missing.clear();
        require(r.tick(false),"curve did not observe loaded chunk immediately");
    }
    private static void seamsAndTickets(int yaw,double frac){
        Rig r=new Rig(yaw,frac);
        Tickets tickets=new Tickets();
        LeadChunks l=new LeadChunks(tickets);
        for(double initial:new double[]{5.1,Circuit.L+2.3,Circuit.HALF+4.8,Circuit.HALF+Circuit.L+8.3,diagonal(r.c)+12.8}){
            r.nose(initial);
            l.clear();r.warm();
            for(int i=0;i<35;i++)l.update(r.t);
            int steady=tickets.issued;
            l.update(r.t);require(steady==tickets.issued,"stationary ticket churn");
            for(int t=0;t<55;t++){
                r.nose(initial-t*4.8);
                int before=tickets.issued;l.update(r.t);
                require(tickets.issued-before<=2&&l.count()<=LeadChunks.RING_LIMIT,"ring ticket bound");
                for(double d=-126;d<=202;d+=.7){
                    var p=r.c.path.at(r.t.nose()+d);
                    for(double sideways:new double[]{-4.5,0,4.5}){
                        Voxel b=r.block(p,sideways,0);
                        require(tickets.ready(b.x>>4,b.z>>4),"gap at arc or track seam d="+d+" nose="+r.t.nose());
                    }
                }
            }
        }
        l.clear();require(tickets.held.isEmpty(),"leaked ring tickets");
    }
    private static void station(int yaw){
        Rig r=new Rig(yaw,.19);
        var p=r.c.site(4);
        Voxel hall=r.block(p,29,3),platform=r.block(p,-19,2),edge=r.block(p,59,2);
        r.w.put(hall,ROCK);r.w.put(platform,TRUNK);r.w.put(edge,PROTECTED);
        double end=r.c.layout(4).design().approachX();
        Voxel stair=r.block(p,end+9,1-5),foundation=r.block(p,end+9,-9),far=r.block(p,end+23,-4);
        r.w.put(stair,ROCK);r.w.put(foundation,ROCK);r.w.put(far,ROCK);
        for(int i=0;i<4;i++){
            r.w.tick(r.e);r.e.around(hall.x+.5,hall.z+.5,0);
            require(r.e.reason().isEmpty(),"station background is not train reason");
            r.e.around(platform.x+.5,platform.z+.5,0);
        }
        r.w.tick(r.e);r.e.around(stair.x+.5,stair.z+.5,0);
        require(r.w.at(stair)==AIR&&r.w.at(foundation)==ROCK&&r.w.at(far)==ROCK,"stair headroom or unrelated terrain "+yaw);
        require(r.w.at(hall)==AIR&&r.w.at(platform)==AIR&&r.w.at(edge)==PROTECTED,"small station construction");
    }
    private static void districts(){
        // Negative coordinates, four route axes, four landscapes. World voxels,
        // not integer offsets from a nominal station centre, define the test.
        int samples=0;
        for(int heading=0;heading<360;heading+=90)for(int biome=0;biome<4;biome++){
            byte[] terrain=new byte[Circuit.STOPS];
            Arrays.fill(terrain,(byte)biome);
            var line=Line.shuttle("D",-134.137+biome*.173,67.724,-1003.621+biome*.067,heading);
            var c=new Circuit(line,51L,terrain);
            var w=new Terrain();
            var works=new Earthworks(line,w);
            var loop=new LoopWorks(c,works,w);
            for(int st=1;st<Circuit.STOPS-1;st++){
                if(Circuit.main(st))continue;
                var site=c.site(st); var layout=c.layout(st);
                double theta=Math.toRadians(site.yaw()),co=Math.cos(theta),si=Math.sin(theta);
                // Farthest public stairs: headroom is clearable; material just
                // under the treads, or past the outer landing, is not.
                double edge=layout.design().approachX();
                double u=layout.anchor(LocalStation.Spot.SECURITY).y() < -2?96:edge+16;
                int x=(int)Math.floor(site.x()+co*u),y=(int)Math.floor(site.y()-6.2);
                int z=(int)Math.floor(site.z()+si*u);
                var sky=new Voxel(x,y,z);
                var base=new Voxel(x,y-4,z);
                double past=layout.bounds().x1()+9;
                var side=new Voxel((int)Math.floor(site.x()+co*past),y,(int)Math.floor(site.z()+si*past));
                var protect=new Voxel(x-(int)Math.rint(si),y,z+(int)Math.rint(co));
                var ec=new Cell(x>>4,z>>4);
                w.put(sky,ROCK);w.put(base,ROCK);w.put(side,ROCK);w.put(protect,PROTECTED);
                w.missing.add(ec);
                w.tick(loop);loop.around(x+.5,z+.5,0);
                require(w.at(sky)==ROCK,"unloaded staircase");
                w.missing.clear(); w.failure=true;
                w.tick(loop);loop.around(x+.5,z+.5,0);
                require(w.at(sky)==ROCK,"injected write failure"); w.failure=false;
                w.tick(loop);loop.around(x+.5,z+.5,0);
                require(w.at(sky)==AIR&&w.at(base)==ROCK&&w.at(side)==ROCK&&w.at(protect)==PROTECTED,
                    "unrelated work, lost retry, or stair coordinate drift "+st+"/"+heading+"/"+biome);
                var peak=layout.clearances().stream().max(Comparator.comparingDouble(LocalStation.Clearance::top)).orElseThrow();
                double px=(peak.x0()+peak.x1())*.5,pz=(peak.z0()+peak.z1())*.5;
                int a=(int)Math.floor(site.x()+co*px-si*pz);
                int b=(int)Math.floor(site.z()+si*px+co*pz);
                var roof=new Voxel(a,(int)Math.ceil(site.y()+peak.top()-1e-7)-1,b);
                var above=new Voxel(a,roof.y+1,b);
                // The nearest work may already have swept this location.
                w.put(roof,ROCK);w.put(above,ROCK);
                var fresh=new LoopWorks(c,works,w);
                w.tick(fresh);fresh.around(a+.5,b+.5,0);
                require(w.at(roof)==AIR&&w.at(above)==ROCK,"roof/top clipping "+st+"/"+heading+"/"+biome);
                samples++;
            }
        }
        System.out.println("District terrain PASS: "+samples+" rotated fractional sites; unloaded and failed-write retries, stair and roof, protected and outside controls.");
    }
    private static void necks(int yaw){
        for(int end:new int[]{Circuit.L,Circuit.L+Circuit.HALF}){
            Rig r=new Rig(yaw,.19);
            int a=end+32,b=end+Circuit.TURN-32;
            var client=new Playback();client.accept(Fleet.map(r.c,3),0);
            var blocked=r.block(a,0,2);
            int seq=0;
            // First observer is still on the platform, not over the curve.
            for(int g:new int[]{end-100,a,b,a+68,b-68}){
                var p=r.c.path.at(g);
                for(int k=0;k<24;k++){r.w.tick(r.e);r.e.around(p.x(),p.z(),0);}
                var packet=TrackWindow.packet(3,r.works,0,r.e,p.x(),p.z());
                client.accept(packet,++seq);
                require(client.window()!=TrackWindow.OPEN&&client.window().turnReady(a,a+2)&&client.window().turnReady(b,b+2),"split mouth not continuously available: "+end+" / "+g);
                client.accept(java.util.Arrays.copyOf(packet,packet.length-1),++seq);
                require(client.window().turnReady(a,a+2)&&client.window().turnReady(b,b+2),"truncated update removed good state");
            }
            r.w.put(blocked,PROTECTED);r.nose(a+3.4);
            require(!r.tick(false)&&r.e.reason().contains("保护方块"),"protected block should stop approach");
            var eye=r.c.path.at(b);
            client.accept(TrackWindow.packet(3,r.works,0,r.e,eye.x(),eye.z()),++seq);
            require(client.window().turnReady(a,a+1)&&client.window().turnReady(b,b+1),"either built branch vanished under guard obstruction");
        }
    }
    public static void main(String[] args){
        districts();
        for(int yaw=0;yaw<360;yaw+=90){
            necks(yaw);stationary(yaw,.17);passenger(yaw);curved(yaw,.17);seamsAndTickets(yaw,.74);station(yaw);
        }
        System.out.println("LoopWorks PASS: initial 204 m, natural/protected/error states, diagonal curve, all four seams and yaw rotations, live chunk caps, station observer.");
    }
}
