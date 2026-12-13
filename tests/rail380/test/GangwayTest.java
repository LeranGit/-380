package rail380.test;

import java.nio.ByteBuffer;
import java.util.Arrays;
import rail380.app.*;

/** Passenger, interlock and packet regressions on a plain JVM. */
public final class GangwayTest {
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    private static void close(double x,double y){check(Math.abs(x-y)<1e-7,"actual "+x+" expected "+y);}
    private static void sensors(){
        var multi=new Gangway();
        int near1=Gangway.sensors(0,0,1.118,8.36),near2=Gangway.sensors(7,.23,1.12,-8.36);
        check(near1==1 && near2==(1<<13),"end car sensors");
        check(Gangway.sensors(0,0,4.1,8.36)==0 && Gangway.sensors(0,2.5,1.118,8.36)==0,
            "platform or roof trigger");
        for(int k=0;k<13;k++)multi.tick(Gangway.at(4),near1|near2);
        for(int i=0;i<14;i++)check(multi.progress(i)==(i==0||i==4||i==13?36:0),"concurrent sensors");
        for(int i=0;i<Gangway.COUNT;i++)for(int dir:new int[]{-1,1}){
            var g=new Gangway();
            double at=Gangway.at(i),entry=at-dir*2.19;
            check(!g.tick(at-dir*2.21),"false trigger");
            close(g.move(at-dir,at+dir),at-.38*dir);
            for(int t=1;t<=13;t++){
                check(g.tick(entry),"slow door");
                check(g.progress(i)==(t*36+6)/13,"opening duration");
                if(t<13)close(g.move(at-dir,at+dir),at-.38*dir);
            }
            for(int j=0;j<Gangway.COUNT;j++)if(i!=j)check(g.progress(j)==0,"unrelated door");
            close(g.move(at-dir,at+dir),at+dir);
            for(int t=0;t<100;t++)check(!g.tick(at)&&g.progress(i)==36,"standing obstruction");
            for(int t=1;t<=24;t++)check(!g.tick(at+dir*2.21)&&g.progress(i)==36,"premature close");
            for(int t=1;t<=6;t++){g.tick(-1);check(g.progress(i)==((13-t)*36+6)/13,"closing duration");}
            g.tick(at+dir);
            check(g.progress(i)==22,"closing did not reverse");
            for(int t=0;t<5;t++)g.tick(at);
            check(g.progress(i)==36,"failed to reopen");
            for(int t=0;t<37;t++)g.tick(-1);
            check(!g.active(),"door still open after departure");
        }
    }
    private static void walk(){
        for(int yaw=0;yaw<360;yaw+=90)for(int lane=0;lane<2;lane++){
            var line=Line.shuttle("A",.25,70,14.25,yaw);
            var s=new Service(lane==0?line:line.opposite());
            double facing=yaw+180*lane;
            check(!s.walk(1,facing,p->true),"cab walking");
            s.coach(8);
            check(!s.walk(1,facing,p->false),"walk into unloaded chunk");
            check(!s.walk(1,facing+90,p->true),"sideways walking");
            check(!s.walk(Double.NaN,facing,p->true),"bad input");
            check(!s.walking(),"seat motion");
            for(int dir:new int[]{1,-1}){
                int crossings=0,taps=0;
                boolean end=false;
                for(int n=0;n<1900;n++){
                    double last=s.along();
                    boolean moved=s.walk(dir,facing,p->true);
                    s.passage().tick(s.along());
                    if(!moved){end=true;break;}
                    check((s.along()-last)*dir>0&&Math.abs(s.along()-last)<=.10000001,"walk speed");
                    for(int i=0;i<Gangway.COUNT;i++){
                        double at=Gangway.at(i);
                        if((last-at)*dir<0&&(s.along()-at)*dir>=0){
                            check(s.passage().progress(i)==36,"crossed a closed door");
                            crossings++;
                        }
                    }
                    if(!Dispenser.near(last)&&Dispenser.near(s.along()))taps++;
                    var pose=s.seatPose(false,s.seatS(false));
                    var loc=Passenger.local(s.route.at(0),pose.x(),pose.y(),pose.z());
                    close(loc.z(),s.along());
                    check(Math.abs(loc.x())<.2,"off aisle");
                    double d=Math.abs(s.along()-Service.coachOffset(s.coach()));
                    if(d>=9.45)close(loc.x(),0);
                    if(d>=7.96&&d<=8.56&&s.coach()>1&&s.coach()<8)close(Math.abs(loc.x()),.149);
                }
                check(taps==7,"missing dispenser");
                check(crossings==14&&end,"missed door or entered driver's cab");
                close(s.along(),dir>0?Line.LENGTH-Gangway.END:Gangway.END);
            }
            s.sit();
            check(!s.walking()&&s.coach()==8,"return seat");
            check(!s.walk(1,facing,p->true),"held movement key cancelled sit");
            s.walk(0,facing,p->true);
            check(s.walk(-1,facing+180,p->true),"walk after sitting");
            s.coach(0);
            close(s.along(),-1);
        }
    }
    private static void refuse(Dispenser tap,long tick,double walk,int held,int empty){
        try{
            tap.fill(tick,walk,held,4,empty,(slot,drink)->{throw new AssertionError("rejected exchange wrote slot");});
            throw new AssertionError("accepted invalid exchange");
        }catch(IllegalArgumentException expected){}
    }
    private static void water(){
        for(int n=1;n<=7;n++)for(int dir:new int[]{-1,1}){
            double here=25.5*n-3.32;
            check(Dispenser.near(here+dir*.86),"missed edge of tap");
            check(!Dispenser.near(here+dir*.861),"exceeded tap reach");
        }
        var tap=new Dispenser();
        for(double x:new double[]{-1,0,12.75,204,Double.NaN,Double.POSITIVE_INFINITY})
            refuse(tap,0,x,1,2);
        double at=98.68;
        check(tap.hint(0,-1)==null&&tap.hint(0,at)!=null,"tap hint");
        refuse(tap,0,at,0,3);
        refuse(tap,0,at,2,-1);
        var writes=new java.util.ArrayList<Integer>();
        tap.fill(0,at,1,4,-1,(slot,drink)->writes.add(slot));
        check(tap.hint(0,at).contains("药水"),"missing confirmation");
        refuse(tap,0,at,3,2);
        refuse(tap,19,at,3,2);
        tap.fill(20,at,3,4,2,(slot,drink)->writes.add(slot));
        check(writes.equals(java.util.List.of(4,2)),"wrong destination or duplicate write");
        check(tap.hint(51,at+2)==null,"stale confirmation");
    }
    private static void reject(byte[] packet){
        try{Protocol.readState(packet);throw new AssertionError("accepted corrupted aisle packet");}
        catch(IllegalArgumentException expected){}
    }
    private static void packets(){
        var line=Line.shuttle("B",0,70,0,0);
        var s=new Service(line);
        var old=Protocol.save(s);
        var other=new Gangway();
        var client=new Playback();
        client.accept(Protocol.route(line,1),0);
        s.coach(4);
        for(int i=0;i<100;i++){
            s.walk(-1,0,p->true);
            s.passage().tick(s.along());
            other.tick(Gangway.at(11));
        }
        check(Arrays.equals(old,Protocol.save(s)),"temporary walking state polluted save");
        var saved=Protocol.load(old);
        check(!saved.walking()&&!saved.passage().active(),"phantom rider on reload");
        var sample=s.sample(1,10,55,true);
        var wire=Protocol.state(sample,s.passage(),other);
        client.accept(wire,500_000_000L);
        check(client.sample().equals(sample),"walking packet round trip");
        for(int lane=0;lane<2;lane++)for(int i=0;i<Gangway.COUNT;i++)
            close(client.passage(lane)[i],i==(lane==0?7:11)?1:0);
        var empty=Protocol.state(s.sample(1,9,false,false));
        check(empty.length==25,"idle packet compatibility");
        client.accept(empty,600_000_000L);
        close(client.passage(0)[7],1);
        reject(Arrays.copyOf(wire,wire.length-1));
        reject(ByteBuffer.wrap(wire.clone()).putDouble(25,Double.NaN).array());
        reject(ByteBuffer.wrap(wire.clone()).putDouble(25,51.0).array());
        var bad=wire.clone();bad[bad.length-1]=(byte)37;reject(bad);
        client.accept(Protocol.state(s.sample(1,11,false,false)),700_000_000L);
        close(client.passage(0)[7],0);
        close(client.passage(1)[11],0);
    }
    public static void main(String[] args){
        sensors();walk();water();packets();
        System.out.println("Gangway PASS: 14 doors both sides, obstruction and recovery, 224 crossings, 112 dispenser visits, bottle exchange, two-lane sync, versioned saves");
    }
}
