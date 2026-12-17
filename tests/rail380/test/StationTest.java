package rail380.test;
import rail380.app.*;
import rail380.geometry.Route;
import java.util.*;

public final class StationTest{
    private static void check(boolean pass,String text){if(!pass)throw new AssertionError(text);}
    public static void main(String[] args){
        int gates=0,coaches=0;
        double worst=0;
        for(String v:List.of("A","B","C","D"))for(int yaw=0;yaw<360;yaw+=90)
            for(int type=0;type<3;type++){
                var s=new Service(Line.demo(v,-144.1,127.012,16.82,yaw,type==2,type==1));
                check(Stations.valid(s.route),"platform on preset");
                s.initialStop();
                check(!s.enabled() && s.dwell()==65 && Stations.boarding(65),"doors at start");
                s=Protocol.load(Protocol.save(s));
                check(!s.enabled()&&s.reverse()&&s.dwell()==65,"start state round trip");
                s.run(true);
                for(int i=65;i>0;i--){
                    check(s.nose()==0 && s.speed()==0,"initial close");
                    s.tick(true);
                }
                check(!s.reverse()&&s.nose()==204&&s.speed()==0,"clear to start");
                for(boolean end:new boolean[]{false,true}){
                    s.restore(!end,s.line.plan(s.route,!end).durationTicks(),300,true);
                    int n=0;
                    for(int i=0;i<8;i++){
                        double mile=s.nose()-(s.reverse()?0:204)+(i+.5)*25.5;
                        var actual=s.route.car(mile,17.5);
                        var platform=Stations.bay(s.route,end,i);
                        for(int sign:new int[]{-1,1}){
                            if(!Stations.gate(i,sign))continue;
                            n++;gates++;
                            double[] a=location(actual,sign),b=location(platform,sign);
                            worst=Math.max(worst,Math.hypot(a[0]-b[0],a[1]-b[1]));
                        }
                        s.coach(8-i);
                        var msg=Protocol.readState(Protocol.state(s.sample(1,121,299,true)));
                        check(msg.coach()==8-i&&msg.mount()==299 &&msg.highEnd(),"seat packet");
                        check(Math.abs(mile-s.seatS(true))<1e-7,"seat chainage");coaches++;
                    }
                    check(n==14,"door count");
                    var pos=s.seatPose(false,s.seatS(false));
                    for(int t=300;t>0;t--){
                        double open=Stations.opening(t);
                        check(open>=0&&open<=1,"bounded");
                        check(!Stations.boarding(t)||open==1,"boarding");
                        if(t<=14||t>=290)check(open==0,"closed interval");
                        check(s.speed()==0&&s.atStop(),"interlock");
                        if(t==170||t==29){
                            s.run(false);s.tick(true);check(s.dwell()==t,"hold doors");
                            s.run(true);
                        }
                        s.tick(true);
                    }
                    var next=s.seatPose(false,s.seatS(false));
                    // The end coach swivels around its own row: pivot correction .23,
                    // less the two .05 m offsets from the passenger's cushion.
                    double shift=Math.hypot(next.x()-pos.x(),next.z()-pos.z());
                    check(Math.abs(shift-.13)<1e-7&&Math.abs(next.y()-pos.y())<1e-7,"incorrect swivel displacement");
                    check(Math.cos(Math.toRadians(next.yaw()-pos.yaw()))<-.999999,"seat did not face departure");
                    check(s.dwell()==0 && s.reverse()==end,"turnback");
                }
            }
        check(worst<1e-7,"wrong gate centre");
        System.out.printf(Locale.ROOT,"Stations PASS: %d bays, %d doors, error %.9f m%n",coaches,gates,worst);
    }
    static double[] location(Route.Pose p,int side){
        double a=Math.toRadians(p.yaw());
        return new double[]{p.x()-Math.sin(a)*11.18*side,p.z()+Math.cos(a)*11.18*side};
    }
}
