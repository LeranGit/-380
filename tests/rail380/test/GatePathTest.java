package rail380.test;

import java.util.List;
import rail380.app.*;
import rail380.app.Passenger.Place;
import static rail380.app.Circuit.*;

/** Pure geometry tests in the runtime jar, not substitutes for keyboard and server tests. */
public final class GatePathTest {
    private static void need(boolean yes,String reason){
        if(!yes)throw new AssertionError(reason);
    }
    private static void gates(int station,List<FareGates.Lane> lanes){
        for(int i=0;i<lanes.size();i++){
            var gate=lanes.get(i);
            double d=gate.kind()==FareGates.Kind.EXIT?-.2:.2;
            var a=new Place(gate.x()+d,gate.y(),gate.z());
            var b=new Place(gate.x()-d,gate.y(),gate.z());
            need(FareGates.closest(lanes,a)==i && FareGates.closest(lanes,b)==i,"ambiguous reader");
            need(gate.crossed(a,b)&&!gate.crossed(b,a)&&!gate.crossed(a,a),"direction");
            need(!gate.crossed(new Place(gate.x()+d*12,gate.y(),gate.z()),b),"warp");
            need(!gate.crossed(new Place(a.x(),a.y()+3,a.z()),new Place(b.x(),b.y()+3,b.z())),"other floor");
            double edge=Double.POSITIVE_INFINITY;
            for(int j=0;j<=FareGates.TRAVEL;j++){
                double length=gate.extension(j);
                need(length>=0&&length<edge,"non-monotonic motion");edge=length;
                var frame=new FareGates.View(station,i,j,Passenger.PASS);
                need(FareGates.receive(frame.packet())&&frame.equals(FareGates.view()),"network view");
            }
            need(edge==0,"residual barrier");
        }
        FareGates.clear();
    }
    public static void main(String[] args){
        int entries=0,readers=0;
        for(int angle:new int[]{0,90,180,270}){
            var c=new Circuit(Line.shuttle("C",.5,80,.5,angle),427821L,new byte[STOPS]);
            for(int s=0;s<STOPS;s++){
                var lanes=Circuit.main(s)?FareGates.main(s/MID):FareGates.branch(c.layout(s));
                gates(s,lanes);readers+=lanes.size();
            }
            for(int j=0;j<CALLS;j++){
                var t=new Service(c,0);t.sync(Circuit.at(departure(j)-167),true,false);
                need(t.green(),"doors closed");
                int lane=lane(j);
                for(int car=1;car<=8;car++)for(int end:new int[]{-1,1}){
                    double distance=Service.coachOffset(car)+end*Stations.GAP;
                    double center=t.nose()+Service.coachOffset(car);
                    var p=Service.coachPose(t.route,car,center,distance,Service.DOCK+.30);
                    var x=t.threshold(car,p.x(),p.y()+1.11,p.z());
                    need((x!=null)==Stations.gate(8-car,end),"door map");
                    if(x==null)continue;
                    var a=Passenger.local(c.site(station(j)),p.x(),p.y()+1.11,p.z());
                    var b=new Place(a.x()+(lane==0?.12:-.12),a.y(),a.z());
                    need(Service.towardDock(lane,b,a)&&!Service.towardDock(lane,a,a)&&!Service.towardDock(lane,a,b),"direction at dock");
                    t.boardOnFoot(car,x);need(Math.abs(t.side()-x.x())<1e-6&&Math.abs(t.along()-distance)<1e-6,"snap on entry");
                    double outward=t.route.car(center,17.5).yaw()-90;
                    need(!t.exits(1,0,outward),"skipped vestibule");
                    for(int k=0;k<3&&!t.exits(1,0,outward);k++)t.walk(1,0,outward,loaded->true);
                    need(t.exits(1,0,outward)&&!t.exits(0,0,outward)&&!t.exits(-1,0,outward),"exit intent");
                    need(!Service.atDock(t.side())&&Service.eyeAt(t.side())-1.62>=1.11,"release inside platform");
                    t.coach(0);entries++;
                }
                t.sync(Circuit.at(departure(j)-1),true,true);
                need(!t.green()&&t.state()==Service.State.BUFFERING,"hidden obstruction");
            }
        }
        need(entries==4*CALLS*14,"platform sample coverage");
        System.out.println("GatePath PASS: "+readers+" reader layouts, "+entries+" real door transforms, both tracks and 4 headings");
    }
}

