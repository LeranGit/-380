package rail380.server;

import java.util.List;
import net.minecraft.class_2350.class_2351;
import net.minecraft.class_238;
import net.minecraft.class_259;
import rail380.app.*;
import rail380.geometry.Route.Pose;

/** Real Minecraft Box/VoxelShape checks. Run via verify/voxel_walk.py. */
public final class TrainContact {
    private static int checks;
    private static long seq;
    private static final class_2351 Y=class_2351.valueOf("Y");
    private static void check(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
        checks++;
    }
    private static void sync(Service t,Service u,Playback playback){
        TrainCollision.server(t,u);
        long now=++seq*50_000_000;
        playback.accept(Protocol.state(t.sample(1,seq,false,false),t.passage(),u.passage(),
                t.tableCode(),u.tableCode()),now);
        TrainCollision.client(playback,now,true);
    }
    private static Pose car(Service t,int index){
        return t.route.car(t.nose()-(t.reverse()?0:204)+(index+.5)*25.5,17.5);
    }
    private static class_238 box(Pose p,double x,double y,double z,double radius,double h){
        double a=Math.toRadians(p.yaw()),s=Math.sin(a),c=Math.cos(a);
        double X=p.x()+x*c-z*s,Y=p.y()+y,Z=p.z()+x*s+z*c;
        return new class_238(X-radius,Y,Z-radius,X+radius,Y+h,Z+radius);
    }
    private static void part(Pose p,double x,double y,double z,boolean solid,String name){
        var probe=box(p,x,y-.004,z,.004,.008);
        for(boolean local:new boolean[]{true,false}){
            var shapes=TrainCollision.shapes(local,probe,List.of());
            check(solid!=shapes.isEmpty(),name+" on "+(local?"client":"server")+" at "+probe);
            check(solid==TrainCollision.supports(local,probe),name+" supports");
            for(var shape:shapes)check(shape.method_1107().method_994(probe),"extraneous shape");
        }
    }
    private static void shell(Service t){
        for(int i=0;i<8;i++){
            Pose c=car(t,i);
            int sign=i<4?-1:1;
            boolean head=i==0||i==7;
            part(c,0,.97,0,true,"floor");
            part(c,0,3.61,0,true,"roof");
            part(c,1.637,2.4,.31,true,"glazing");
            part(c,-1.637,2.4,.31,true,"opposite glazing");
            part(c,.75,.15,sign*(-7.50),true,"wheel");
            part(c,0,.61,0,true,"underfloor machinery");
            part(c,0,2.15,.2,false,"clear aisle");
            part(c,(head?-.7125:-.802)*sign,1.55,(head?.712:.414)*sign,true,"seat pad");
            part(c,(head?-.7125:-.802)*sign,1.92,(head?.49:.29)*sign,true,"seat back");
            part(c,.97*sign,2.93,0,true,"rack");
            part(c,0,5.51,sign*5.3,i==2||i==5,"pantograph");
            if(head){
                part(c,0,2.0,sign*4.4,false,"driver clearance");
                part(c,0,2.43,sign*12.34,false,"tapered tip");
                var nose=box(c,0,.19,sign*12.47,.055,1.3);
                check(!TrainCollision.shapes(false,nose,List.of()).isEmpty(),"nose");
            }
            if(i<7){
                part(c,0,1.07,12.75,true,"connection floor");
                part(c,.83,2,12.75,true,"bellows");
                part(c,0,2,12.75,false,"connection passage");
                part(c,.95,1.5,9.32,true,"water unit");
            }
            for(int end=-1;end<=1;end+=2)if(Stations.gate(i,end)){
                part(c,0,2.1,end*8.37,true,"single saloon door");
                part(c,1.64,2.2,end*11.18,true,"closed side door");
            }
            for(boolean local:new boolean[]{true,false}){
                var body=box(c,0,4.8,0,.3,1.8);
                var shapes=TrainCollision.shapes(local,body.method_1012(0,-6,0),List.of());
                double delta=class_259.method_1085(Y,body,shapes,-6);
                check(Math.abs(delta+4.8-3.711)<1e-6,"roof landing");
                var aisle=box(c,head?0:-.1965*sign,1.36,0,.3,1.8);
                delta=class_259.method_1085(Y,aisle,shapes,-1);
                check(delta+1.36>=1.109&&delta+1.36<=1.126,"aisle floor");
            }
        }
    }
    private static void test(String kind,int yaw){
        Line line=Line.shuttle(kind,18005,64,-27501,yaw);
        Service a=new Service(line),b=new Service(line.opposite());
        Playback view=new Playback();
        view.accept(Protocol.route(line,1),seq*50_000_000);
        for(Service t:new Service[]{a,b})t.restore(false,t.pilot().durationTicks(),1200,true);
        sync(a,b,view);
        shell(a);shell(b);
        Pose c=car(a,4),d=car(b,4);
        // Halfway through the longitudinal slide: this also samples the two
        // physical kit halves, the glass, button and handle at their new offsets.
        for(Service t:new Service[]{a,b})t.restore(false,t.pilot().durationTicks(),1175,true);
        sync(a,b,view);
        double center=Stations.GAP-1.272*(.5-.16)/.84;
        part(c,1.754,2.25,center,true,"moving outer glass");
        part(c,1.774,1.4,center-.4,true,"moving left panel");
        part(c,1.774,1.4,center+.4,true,"moving right panel");
        part(c,1.81,1.855,center+.45,true,"moving button");
        part(c,1.699,1.79,center+.415,true,"moving handle");
        part(c,1.644,2.25,11.18,false,"cleared position after plug");
        for(Service t:new Service[]{a,b})t.restore(false,t.pilot().durationTicks(),100,true);
        sync(a,b,view);
        for(int end=-1;end<=1;end+=2){
            part(c,1.64,2.25,end*11.18,false,"open platform side");
            part(c,1.756,2.25,end*9.908,true,"translated side door");
            part(c,-1.64,2.25,end*11.18,true,"locked non-platform side");
            part(d,1.64,2.25,end*11.18,false,"other train open");
        }
        var passenger=box(c,1.825,1.111,11.18,.3,1.8);
        check(TrainCollision.shapes(false,passenger,List.of()).isEmpty(),"boarding trigger unobstructed");
        var foot=box(c,0,1.119,8.2,0,.01);
        check(TrainCollision.sensors(0,foot.field_1323,foot.field_1322,foot.field_1321)==1<<8,"sensor");
        check(TrainCollision.sensors(1,foot.field_1323,foot.field_1322,foot.field_1321)==0,"other train sensor");
        part(c,-.802,1.821,.94,false,"table clear");
        part(c,-.802,1.965,1.114,true,"stowed table");
        a.coach(4);
        check(a.toggleTable(),"toggle");
        for(int i=0;i<13;i++){
            a.tickTable();
            a.passage().tick(Gangway.at(8));
            if(i==5){
                sync(a,b,view);
                part(c,-.34,2.14,8.37,false,"opening leaf clears negative side");
                part(c,.34,2.14,8.37,true,"opening leaf still covers positive side");
            }
        }
        sync(a,b,view);
        part(c,0,2.1,8.37,false,"opened saloon door");
        check(TrainCollision.shapes(false,box(c,-.14,1.13,8.37,.30,1.50),List.of()).isEmpty(),"open crouched passage");
        part(c,0,2.1,-8.37,true,"other saloon door");
        part(d,0,2.1,8.37,true,"independent saloon doors");
        part(c,-.802,1.821,.94,true,"open table");
        part(c,-.802,1.965,1.114,false,"vacated table space");
        part(d,-.802,1.821,.94,false,"other train table");
        for(boolean reverse:new boolean[]{true,false}){
            for(Service t:new Service[]{a,b})t.restore(reverse,t.pilot().durationTicks()/2,0,true);
            sync(a,b,view);
            part(c,0,3.61,0,false,"no old footprint");
            for(Service t:new Service[]{a,b}){
                var tip=t.route.at(t.nose());
                int dir=reverse?-1:1;
                var ahead=box(tip,0,0,dir*2,.30,1.8);
                check(TrainCollision.shapes(false,ahead,List.of()).isEmpty(),"ahead currently clear");
                check(TrainCollision.blocked(ahead,a,b),"moving nose sweeps player");
                check(TrainCollision.blockingLane(ahead,a,b)==(t==a?0:1),"which lane swept player");
                check(!TrainCollision.blocked(box(tip,2.31,1.11,dir*2,.30,1.8),a,b),"platform clear");
                check(!TrainCollision.blocked(box(tip,0,6,dir*2,.30,1.8),a,b),"overhead clear");
                check(!TrainCollision.blocked(box(tip,0,0,dir*12,.30,1.8),a,b),"no excessive sweep");
            }
        }
        var last=car(a,4);
        part(last,0,3.61,0,true,"new footprint");
        TrainCollision.server(null,null);
        view.clear();TrainCollision.client(view,0,false);
        part(last,0,3.61,0,false,"cleared footprint");
    }
    // Independent oracle: ask the running server's collision query about each
    // one-cell column swept along the entire train in world coordinates.
    private static void profile(String variant,int yaw,double x,double y,double z){
        Line line=Line.shuttle(variant,x,y,z,yaw);
        int[][] profile=TrainCollision.sweptProfile(line);
        var origin=line.points().getFirst();var end=line.points().getLast();
        int dx=(int)Math.signum(end.x()-origin.x()),dz=(int)Math.signum(end.z()-origin.z());
        Service a=new Service(line),b=new Service(line.opposite());
        a.initialStop();b.initialStop();TrainCollision.server(a,b);
        for(int lane=0;lane<2;lane++){
            Service t=lane==0?a:b;
            Pose mid=t.route.at(t.nose()-102);
            int y0=(int)Math.floor(origin.y());
            for(int u=-4;u<=4;u++)for(int h=-1;h<=8;h++){
                int X=(int)Math.floor(mid.x())+u*dz,Z=(int)Math.floor(mid.z())-u*dx;
                int hx=103*Math.abs(dx),hz=103*Math.abs(dz);
                var strip=new class_238(X-hx,y0+h,Z-hz,X+1+hx,y0+h+1,Z+1+hz);
                boolean actual=TrainCollision.supports(false,strip);
                boolean required=(profile[lane][u+4]&(1<<(h+1)))!=0;
                if(actual!=required)throw new AssertionError("sweep mismatch "+variant+" yaw="+yaw
                        +" lane="+lane+" u="+u+" h="+h+" train="+mid+" expected="+actual);
                checks++;
            }
        }
        TrainCollision.server(null,null);
    }
    public static void main(String[] args){
        for(String kind:new String[]{"A","B","C","D"})for(int yaw=0;yaw<360;yaw+=90){
            profile(kind,yaw,40.5,82,40.5);
            profile(kind,yaw,-6.5,63.75,-21.25);
            profile(kind,yaw,-8,71.125,30);
            profile(kind,yaw,100.999,93.999,-67.992);
        }
        System.out.println("Swept profile PASS: "+checks+" block strips vs real vehicle queries");
        for(String kind:new String[]{"A","B","C","D"})for(int yaw=0;yaw<360;yaw+=90)test(kind,yaw);
        System.out.println("Train contact PASS: 4 variants x 4 orientations, both lanes and logical sides, "+checks+" assertions");
    }
}
