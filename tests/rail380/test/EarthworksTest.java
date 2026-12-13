package rail380.test;

import java.util.*;
import rail380.app.Earthworks;
import rail380.app.Line;
import rail380.app.Service;
import rail380.app.Protocol;
import rail380.app.Earthworks.Kind;
import static rail380.app.Earthworks.Kind.*;

/** Cross-sections are inspected in world coordinates, independently of the construction transform. */
public final class EarthworksTest {
    static void check(boolean passed,String reason){if(!passed)throw new AssertionError(reason);}
    record Block(int x,int y,int z){}
    static final class Terrain implements Earthworks.World {
        final Line line;
        final int x0,y0,z0,dx,dz;
        final Map<Block,Kind> edited=new HashMap<>();
        final Kind material;
        final int top;
        boolean westLoaded=true,failWrite;
        public boolean inPath(int lane,int u,int h){return Math.abs(u)<=2&&h>=0&&h<=5;}
        public String blockId(int x,int y,int z){return "test:protected";}
        int reads,writes;
        Terrain(int yaw,Kind material,int top){
            line=Line.shuttle("A",-6.5,63.75,-21.25,yaw);
            var start=line.points().getFirst();var end=line.points().getLast();
            x0=(int)Math.floor(start.x());y0=(int)Math.floor(start.y());z0=(int)Math.floor(start.z());
            dx=(int)Math.signum(end.x()-start.x());dz=(int)Math.signum(end.z()-start.z());
            this.material=material;this.top=top;
        }
        Block at(int lane,int s,int u,int h){
            int across=u-15*lane;
            return new Block(x0+s*dx+across*dz,y0+h,z0+s*dz-across*dx);
        }
        public boolean loaded(int x,int z){return westLoaded||x>=0;}
        public Kind get(int x,int y,int z){
            reads++;check(loaded(x,z),"read an unloaded chunk");
            return edited.getOrDefault(new Block(x,y,z),y<=y0+top?material:AIR);
        }
        public boolean set(int x,int y,int z,Kind k){
            check(loaded(x,z)&&edited.get(new Block(x,y,z))!=PROTECTED,"unsafe write");
            if(failWrite)return false;
            edited.put(new Block(x,y,z),k);writes++;return true;
        }
        Kind read(Block b){return get(b.x,b.y,b.z);}
        void expect(Block b,Kind k){if(read(b)!=k)throw new AssertionError(b+" expected "+k+", got "+read(b));}
        boolean work(Earthworks e,int lane,int s){e.beginTick();return e.section(lane,s);}
        void bore(int lane,int s){
            boolean lit=false;
            for(int u=-5;u<=5;u++){
                int roof=Math.clamp(11-Math.abs(u),7,9);
                for(int y=-2;y<=roof;y++){
                    Block b=at(lane,s,u,y);
                    if(y==-2||Math.abs(u)==5||y==roof){
                        Kind k=read(b);
                        check(k==WALL||k==RIB||k==LIGHT||k==BASE,"unsealed bore");
                        lit|=k==LIGHT;
                    }else expect(b,AIR);
                }
            }
            check(s%8!=0||lit,"missing lamp");
        }
    }
    static void mountain(int yaw){
        Terrain t=new Terrain(yaw,ROCK,20);
        var e=new Earthworks(t.line,t);
        for(int lane=0;lane<2;lane++)for(int s=1000;s<1032;s++){
            check(t.work(e,lane,s),"mountain "+e.status());
            var c=t.at(lane,s,0,0);
            check(e.chainage(c.x+.5,c.z+.5)==s && e.lateral(c.x+.5,c.z+.5)==-15*lane,"world projection");
            t.bore(lane,s);
            t.expect(t.at(lane,s,0,10),ROCK);
            t.expect(t.at(lane,s,6,2),ROCK);
            if(lane==0)t.expect(t.at(1,s,0,2),ROCK);
        }
        int writes=t.writes;
        for(Earthworks pass:List.of(e,new Earthworks(t.line,t)))
            for(int lane=0;lane<2;lane++)for(int s=1031;s>=1000;s--){
                check(t.work(pass,lane,s),"blocked on return "+pass.status());
                t.bore(lane,s);
            }
        check(writes==t.writes,"rewrote finished tunnel");
        for(int s:new int[]{102,70102,140102})for(int lane=0;lane<2;lane++){
            check(t.work(e,lane,s),"blocked station");
            for(int u=-2;u<=2;u++)for(int y=0;y<=5;y++)t.expect(t.at(lane,s,u,y),AIR);
        }
    }
    static void station(){
        Terrain t=new Terrain(270,ROCK,30);
        var e=new Earthworks(t.line,t);
        int s=70102;
        t.edited.put(t.at(0,s,77,1),PROTECTED);
        e.beginTick();e.station(1,76,0);
        check(t.reads<=36000&&t.writes<=2048,"station tick budget");
        for(int h=-5;h<=26;h++)t.expect(t.at(0,s,76,h),AIR);
        t.expect(t.at(0,s,76,-6),ROCK);
        t.expect(t.at(0,s,77,1),PROTECTED);
        t.expect(t.at(0,s,77,2),ROCK);
    }
    static void approach(int yaw,int lane,int dir){
        Terrain t=new Terrain(yaw,AIR,30);
        var e=new Earthworks(t.line,t);
        int start=72000,far=start+dir*224;
        // A static observer off the side of the railway must trigger excavation
        // over the entire 288 m render range, without a seat or a moving train.
        for(int i:new int[]{0,1})for(int u=-5;u<=5;u++)for(int h=-2;h<=10;h++)
            t.edited.put(t.at(i,far,u,h),ROCK);
        for(int k=0;k<20;k++){
            t.reads=t.writes=0;e.beginTick();e.around(start,190,0);
            check(t.reads<=36000&&t.writes<=2048,"view budget");
        }
        t.bore(0,far);t.bore(1,far);
        // Block swaps made after initial construction are invisible to the
        // completion bitmap. Re-read high and wide edges, not just the seat.
        int at=start+dir*24;
        for(int u=-4;u<=4;u++)for(int h=-1;h<9-Math.max(0,Math.abs(u)-2);h++)
            t.edited.put(t.at(lane,at,u,h),ROCK);
        int oak=start+dir*19;
        for(int h=-7;h<=18;h++)t.edited.put(t.at(lane,oak,1,h),TRUNK);
        for(int h=19;h<=21;h++)t.edited.put(t.at(lane,oak,1,h),LEAVES);
        var crown=t.at(lane,oak+2,3,18);
        t.edited.put(crown,LEAVES);
        var guard=t.at(lane,oak+2,2,18);
        t.edited.put(guard,PROTECTED);
        e.beginTick();check(e.front(lane,start,dir),"head held on clearable ground");
        for(int u=-4;u<=4;u++)for(int h=-1;h<9-Math.max(0,Math.abs(u)-2);h++)
            t.expect(t.at(lane,at,u,h),AIR);
        for(int h=-7;h<=21;h++)t.expect(t.at(lane,oak,1,h),AIR);
        e.beginTick();t.expect(crown,AIR);t.expect(guard,PROTECTED);
        // A freshly spawned natural obstacle farther than the reservation is
        // swept without an observer. Ignore a matching one behind the train.
        var ahead=t.at(lane,start+dir*310,2,6);
        var behind=t.at(lane,start-dir*310,2,6);
        t.edited.put(ahead,ROCK);t.edited.put(behind,ROCK);
        for(int k=0;k<22;k++){e.beginTick();e.advance(lane,start,dir);}
        t.expect(ahead,AIR);t.expect(behind,ROCK);
        var chest=t.at(lane,start+dir*6,-1,2);
        t.edited.put(chest,PROTECTED);
        e.beginTick();check(!e.front(lane,start,dir),"head passed protected block");
        t.expect(chest,PROTECTED);
        t.edited.put(chest,ROCK);
        check(e.holdReason().startsWith("C380"+(lane+1)+" 车头前约 6 格"),"wrong train or distance");
        e.beginTick();check(e.front(lane,start,dir),"head did not resume on first clear tick");t.expect(chest,AIR);
        check(e.holdReason().isEmpty()&&e.warning().isEmpty(),"stale obstruction");
    }
    static void diagnoses(){
        Terrain t=new Terrain(0,AIR,12);
        var e=new Earthworks(t.line,t);
        int start=72000;
        var side=t.at(0,start+10,4,2);var overhead=t.at(1,start-7,0,8);
        var threat=t.at(1,start-15,1,3);var site=t.at(0,70102,76,3);
        t.edited.put(side,PROTECTED);t.edited.put(overhead,PROTECTED);
        e.beginTick();check(e.front(0,start,1)&&e.front(1,start,-1),"outside occupied profile");
        e.beginTick();check(e.front(0,start,1)&&e.front(1,start,-1),"cached margin blocked");
        t.expect(side,PROTECTED);t.expect(overhead,PROTECTED);
        t.edited.put(threat,PROTECTED);t.edited.put(site,PROTECTED);
        e.beginTick();check(e.front(0,start,1)&&!e.front(1,start,-1),"other track not checked");
        String causal=e.holdReason();
        check(causal.contains("C3802 车头前约 15 格")&&causal.contains(threat.x+" "+threat.y+" "+threat.z),"wrong location");
        e.station(1,76,0);
        check(e.holdReason().equals(causal)&&e.warning().isEmpty(),"station warning overwrote active cause");
        t.edited.put(threat,AIR);e.beginTick();
        check(e.front(0,start,1)&&e.front(1,start,-1)&&e.holdReason().isEmpty(),"unexpected retry delay");
        t.edited.put(threat,ROCK);t.failWrite=true;e.beginTick();
        check(!e.guard(1,start-15,1,true)&&e.holdReason().contains("载客车厢")
                &&e.holdReason().contains("方块更新未完成"),"failed write attributed to protected block");
        t.failWrite=false;e.beginTick();check(e.guard(1,start-15,1,true),"failed write never retried");
        t.westLoaded=false;e.beginTick();
        check(!e.front(1,start,-1)&&e.holdReason().contains("等待区块加载"),"mislabeled unloaded chunk");
        t.westLoaded=true;e.beginTick();
        for(int i=0;i<2000&&e.space();i++)e.section(0,18000+i);
        check(!e.guard(0,start,0,false)&&e.holdReason().contains("分段施工中"),"mislabeled budget");
        check(t.reads>0,"no reads");
        e.beginTick();check(e.front(0,start,1)&&e.holdReason().isEmpty(),"budget never recovered");
        System.out.println("Cause isolation PASS: opposing train, margins, competing station, write, unloaded, budget, occupied and retry");
    }
    public static void main(String[] args){
        diagnoses();
        for(int yaw=0;yaw<360;yaw+=90)for(int lane=0;lane<2;lane++)
            for(int dir:new int[]{1,-1})approach(yaw,lane,dir);
        System.out.println("Approach PASS: 16 lane/direction/heading cases, 224 m mountain, 310 m refill, wide and high edges, trunks and crowns, protected blocks");
        station();
        var flat=Line.shuttle("A",7,-60,5,90);
        check(flat.points().getFirst().y()==-53,"superflat track elevation");
        var shuttle=new Service(flat);
        shuttle.initialStop();
        byte[] old=Protocol.save(shuttle),on=Protocol.save(shuttle,true);
        check(!Protocol.earthworks(old)&&Protocol.earthworks(on),"save opt-in");
        check(Arrays.equals(old,Protocol.save(Protocol.load(on),false)),"legacy roundtrip");
        for(int yaw=0;yaw<360;yaw+=90)mountain(yaw);
        Terrain t=new Terrain(0,ROCK,2);
        var e=new Earthworks(t.line,t);
        t.westLoaded=false; // Track centre is in chunk 0, west wall in chunk -1.
        check(!t.work(e,0,1000)&&t.writes==0,"partially built across unloaded seam");
        t.westLoaded=true;
        t.edited.put(t.at(0,1000,2,4),PLANT);
        check(t.work(e,0,1000),"loaded seam still blocked");
        for(int u=-4;u<=4;u++)for(int y=-1;y<=9;y++)t.expect(t.at(0,1000,u,y),AIR);
        var box=t.at(0,1024,1,2);
        t.edited.put(box,PROTECTED);
        check(!t.work(e,0,1024),"protected obstruction treated as clear");
        t.expect(box,PROTECTED);
        check(e.warning().contains(box.x+" "+box.y+" "+box.z),"missing obstruction location");
        t.expect(t.at(0,1024,0,0),ROCK);
        t.edited.put(box,AIR);
        for(int n=0;n<40;n++)e.beginTick();
        check(e.section(0,1024),"did not retry cleared obstruction");
        t.expect(t.at(0,1024,0,0),AIR);
        var newBox=t.at(0,1024,-1,3);
        t.edited.put(newBox,PROTECTED);
        e.beginTick();check(!e.passable(0,1024),"new obstruction on a finished row");
        t.expect(newBox,PROTECTED);
        Terrain wet=new Terrain(180,FLUID,3);
        check(wet.work(new Earthworks(wet.line,wet),1,88000),"water crossing blocked");
        wet.bore(1,88000);
        for(int yaw=0;yaw<360;yaw+=90){
            Terrain pre=new Terrain(yaw,ROCK,12);
            Earthworks works=new Earthworks(pre.line,pre);
            var start=pre.at(0,4001,0,0);
            int cx=start.x>>4,cz=start.z>>4;
            boolean complete=false;
            for(int tix=0;tix<10&&!complete;tix++){
                works.beginTick();complete=works.prepare(cx,cz);
            }
            check(complete,"preparation failed");pre.bore(0,4001);pre.bore(1,4001);
        }
        Terrain sky=new Terrain(90,AIR,30);
        check(sky.work(new Earthworks(sky.line,sky),0,90320)&&sky.writes==0,"built a tunnel in air");
        System.out.println("Earthworks PASS: 256 mountain sections, 4 headings, both tracks, 3 stations, reload, cut, water, unloaded seam and protected blocks");
    }
}
