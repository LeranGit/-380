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
            double at=Gangway.at(i),entry=at-dir*(Gangway.REACH-.01);
            check(!g.tick(at-dir*(Gangway.REACH+.01)),"false trigger");
            close(g.move(at-dir,at+dir),at-.38*dir);
            for(int t=1;t<=13;t++){
                check(g.tick(entry),"slow door");
                check(g.progress(i)==(t*36+6)/13,"opening duration");
                if(t<13)close(g.move(at-dir,at+dir),at-.38*dir);
            }
            for(int j=0;j<Gangway.COUNT;j++)if(i!=j)check(g.progress(j)==0,"unrelated door");
            close(g.move(at-dir,at+dir),at+dir);
            for(int t=0;t<100;t++)check(!g.tick(at)&&g.progress(i)==36,"standing obstruction");
            for(int t=1;t<=24;t++)check(!g.tick(at+dir*(Gangway.REACH+.01))&&g.progress(i)==36,"premature close");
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
            check(s.walk(1,facing+90,p->true),"turn and walk sideways");
            close(s.side(),-.28);
            s.coach(8);
            check(!s.walk(Double.NaN,facing,p->true),"bad input");
            check(!s.walking(),"seat motion");
            for(int dir:new int[]{1,-1}){
                int crossings=0,taps=0;
                boolean end=false;
                for(int n=0;n<1900;n++){
                    double last=s.along();
                    boolean moved=s.walk(dir,facing,p->true);
                    s.passage().tickPassenger(s,0);
                    if(!moved){end=true;break;}
                    check((s.along()-last)*dir>0&&Math.abs(s.along()-last)<=Gangway.STEP+1e-8,"walk speed");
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
        for(int i=0;i<35;i++){
            s.walk(-1,0,p->true);
            s.passage().tickPassenger(s,0);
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
    private static void rejected(Runnable run){
        try{run.run();throw new AssertionError("invalid passenger state");}
        catch(IllegalArgumentException expected){}
    }
    private static void checkPlace(Service s){
        var pose=s.seatPose(false,s.seatS(false));
        var local=Passenger.local(s.route.at(s.nose()-(s.reverse()?0:Line.LENGTH)),pose.x(),pose.y(),pose.z());
        close(local.x(),s.side());close(local.z(),s.along());
        var snapshot=s.sample(4,100,489,false);
        var copy=Protocol.readState(Protocol.state(snapshot));
        check(snapshot.equals(copy),"seat or transverse coordinate lost on wire");
        close(copy.along(),s.along());
    }
    private static void selection(){
        int total=0;
        for(int yaw=0;yaw<360;yaw+=90)for(int track=0;track<=1;track++){
            var line=Line.shuttle("A",-.83,72,1.5,yaw);
            var s=new Service(track==0?line:line.opposite());
            s.restore(yaw>=180,8400,0,true,track==1);
            for(int car=1;car<=8;car++){
                int c=car,face=c<=4?1:-1;
                boolean end=c==1||c==8;
                int count=end?9:16;
                double facing=yaw+180*track;
                for(String bad:new String[]{"00A","01E","17F","-1D","99C","AB","","010A"})
                    rejected(()->Seating.code(c,bad));
                if(end){rejected(()->Seating.code(c,"10A"));rejected(()->Seating.code(c,"01B"));}
                for(int dir:new int[]{-1,1}){
                    double expected=c==1?-1:c==8?1:dir;
                    var p=s.route.car(s.nose()-(s.reverse()?0:Line.LENGTH)+Service.coachOffset(c),17.5);
                    double x=p.x()-11*dir*Math.sin(Math.toRadians(facing));
                    double z=p.z()+11*dir*Math.cos(Math.toRadians(facing));
                    var target=s.doorPose(c,x,z);
                    s.boardAtDoor(c,x,z);
                    check(s.walking()&&s.coach()==c,"boarding assigned a seat");
                    close(Math.cos(Math.toRadians(target.yaw()-facing)),-expected);
                    close(s.along(),Service.coachOffset(c)+expected*11.18);
                    close(s.side(),0);checkPlace(s);
                    check(s.walk(1,1,target.yaw(),p0->true),"diagonal at entry");
                    close(Math.hypot(s.along()-Service.coachOffset(c)-expected*11.18,s.side()),Gangway.STEP);
                    checkPlace(s);
                }
                for(int row=1;row<=count;row++)for(char letter:(end?"ACDF":"ABCDF").toCharArray()){
                    String label=(row<10?"0":"")+row+letter;
                    int code=Seating.code(c,label);
                    check(Seating.label(c,code).equals(label),"selection changed label");
                    double seatX=switch(letter){
                        case 'A' -> end?1.2175:1.26383333333333;
                        case 'B' -> .8315;
                        case 'C' -> end?.7125:.39916666666667;
                        case 'D' -> end?-.7125:-.802;
                        default -> end?-1.2175:-1.254;
                    };
                    // Calculate from the full row count and usable length, independent of the model helper.
                    int ahead=s.reverse()?-1:1;
                    double rowZ=-8.26+(row-1)*(end?10.99:16.5)/count+.424
                        +(face*ahead<0?(end?.23:.14):0)+face*ahead*.05;
                    var proposed=s.selectedPose(code);
                    s.sit(code);
                    check(s.seat()==code&&!s.walking(),"not seated");
                    close(s.side(),face*seatX);
                    close(s.along(),Service.coachOffset(c)+face*rowZ);
                    close(proposed.x(),s.seatPose(false,s.seatS(false)).x());
                    checkPlace(s);
                    check(s.toggleTable()&&s.tickTable(),"unavailable tray");
                    check((s.tableCode()>>>8)==code,"tray did not follow selection");
                    check(!s.stand(p->false)&&s.seat()==code,"stood in unloaded aisle");
                    check(s.stand(p->true)&&s.walking(),"stand failed");
                    check(s.tickTable()&&s.tableCode()==0,"tray remained open");
                    double aisle=s.side();
                    for(int t=0;t<13;t++)s.passage().tickPassenger(s,0);
                    check(s.walk(0,1,facing,p->true)&&s.side()>aisle,"A did not sidestep");
                    check(s.walk(0,-1,facing,p->true),"D did not sidestep");
                    check(Math.abs(s.side()-aisle)<.15,"aisle");
                    // A sprint tick is longer than a footwell. Follow a shallow
                    // diagonal to enter the cutout rather than teleporting.
                    for(int j=0;j<2;j++)check(s.walk(ahead,.8,facing,p->true),"could not enter footwell");
                    double delta=face*seatX-s.side();
                    for(int j=0;j<Math.round(Math.abs(delta)/Gangway.STEP);j++)
                        check(s.walk(0,Math.signum(delta),facing,p->true),"side step obstructed: "+c+" "+label+" "+s.along()+" "+s.side()+" "+j);
                    check(Math.abs(face*seatX-s.side())<.16,"walk did not reach correct column");
                    double savedZ=s.along(),savedX=s.side();
                    for(int q=0;q<5;q++)s.walk(-ahead,0,facing,p->true);
                    check(Math.abs(s.along()-savedZ)<.2,"walked through seatback");
                    s.coach(0);s.tick(true);
                    s.restorePlace(c,savedZ,savedX,0);
                    close(s.along(),savedZ);close(s.side(),savedX);checkPlace(s);
                    s.sit();
                    check(s.seat()==code,"wrong nearest seat: "+c+" "+label+" -> "+Seating.label(c,s.seat()));
                    s.coach(0);s.tick(true);s.restorePlace(c,-1,0,code);
                    check(!s.walking()&&s.seat()==code,"lost seat on return");checkPlace(s);
                    total++;
                }
            }
            rejected(()->s.restorePlace(3,Double.NaN,0,0));
            rejected(()->s.restorePlace(3,Service.coachOffset(3),2,0));
            rejected(()->s.restorePlace(3,Service.coachOffset(7),0,0));
            rejected(()->s.restorePlace(1,-1,0,2));
        }
        check(total==552*8,"seat count");
        for(double yaw:new double[]{-12,-6,-1,-.1,.1,1,6,12}){
            var s=new Service(Line.shuttle("A",.25,70,14.25,0));
            s.boardAtDoor(8);
            for(int k=0;k<1900;k++){
                s.walk(1,0,yaw,p->true);
                s.passage().tickPassenger(s,0);
            }
            check(s.coach()==1,"mouse drift caught on a seat or door");
        }
        System.out.println("Seating PASS: 552 positions x 8 track orientations, boarding, diagonal input, footwells, trays, sit, stand and return");
    }
    public static void main(String[] args){
        sensors();walk();water();packets();selection();
        System.out.println("Gangway PASS: 14 doors both sides, obstruction and recovery, 224 crossings, 112 dispenser visits, bottle exchange, two-lane sync, versioned saves");
    }
}
