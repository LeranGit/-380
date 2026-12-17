package rail380.test;

import rail380.app.*;
import static java.lang.Math.*;
public final class SeatStepsTest {
    private static void must(boolean pass,String why){if(!pass)throw new AssertionError(why);}
    public static void main(String[] args){
        int n=0, crossings=0;
        for(boolean rev:new boolean[]{false,true})for(int car=1;car<=8;car++)
        for(int code=1;code<=Seating.rows(car)*5;code++)if(Seating.valid(car,code)){
            var doors=new Gangway();
            double target=SeatSteps.gap(car,code,rev);
            must(!SeatSteps.allowed(car,code,rev,target+5),"remote seat");
            for(double start:new double[]{0,-.36,.97,-1.54}){
                double s=target+start;
                if(!SeatSteps.allowed(car,code,rev,s))continue;
                double x=SeatSteps.aisle(car,s);
                boolean arrived=false;
                for(int i=0;i<40;i++){
                    doors.tick(s);
                    var p=SeatSteps.next(doors,car,code,rev,s,x,false);
                    must(hypot(p.along()-s,p.side()-x)<.20,"stride "+s+" "+x+" to "+p+" coach "+car+" "+code+" "+rev);
                    s=p.along();x=p.side();
                    if(SeatSteps.inPlace(car,code,rev,s,x)){arrived=true;break;}
                }
                must(arrived,"cannot reach "+car+" / "+code+" "+rev+" goal "+target+" vs "+s+"/"+x);
                for(int i=0;i<10;i++){
                    var p=SeatSteps.next(doors,car,code,rev,s,x,true);
                    must(abs(s-p.along())<.00001,"wrong footwell");
                    x=p.side();
                }
                must(abs(x-SeatSteps.aisle(car,s))<.00001,"cannot stand");
                n++;
            }
        }
        for(boolean rev:new boolean[]{false,true})for(int i=0;i<14;i++)
        for(int k=-25;k<=25;k++){
            double side=k*.05;
            var doors=new Gangway();
            int direction=i%2==0?-1:1;
            double gate=Gangway.at(i),s=gate-direction*3;
            for(int j=0;j<34;j++){
                int car=Gangway.coachAt(s);
                double local=s-Service.coachOffset(car);
                doors.tick(-1,Gangway.sensors(8-car,side,1.11,local));
                var p=doors.step(s,side,direction*Gangway.STEP,0,rev);
                must(abs(p.side()-side)<.214,"lateral snap");
                s=p.along();side=p.side();
            }
            must((s-gate)*direction>2,"blocked aisle "+i+" side="+k+" s="+s);
            crossings++;
        }
        System.out.println("SeatSteps PASS "+n+" bounded walk-in / out traces, "+crossings+" bulkhead approaches");
    }
}

