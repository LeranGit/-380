package rail380.test;

import rail380.app.LiftMotion;
import rail380.app.LiftMotion.Frame;
import rail380.app.Terminal;

/** Both shafts, both directions, empty approaches, landing doors and ride packets. */
public final class LiftTest {
    private static void check(boolean ok,String reason){
        if(!ok)throw new AssertionError(reason);
    }
    private static boolean near(double a,double b){return Math.abs(a-b)<1e-5;}
    public static void main(String[] args){
        LiftMotion.clear();
        int samples=0;
        for(int id=0;id<2;id++){
            double z=LiftMotion.side(id);
            for(var part:Terminal.EAST.pieces){
                if(!part.solid()||part.Y()<=1.111||part.y()>=11.44)continue;
                check(part.X()<=41.49||part.x()>=44.47||part.Z()<=z-1.52||part.z()>=z+1.52,
                        "Solid inside moving car swept volume");
            }
            for(boolean up:new boolean[]{true,false}){
                double start=up?1.11:8.61,end=up?8.61:1.11;
                Frame last=null;
                for(int t=-LiftMotion.CALL;t<=LiftMotion.LAST;t++){
                    Frame f=new Frame(id,!up,t,42+id,-1.425);
                    check(LiftMotion.receive(f.packet())&&LiftMotion.view(id).equals(f),"Lift packet round trip");
                    double a=f.door(false),b=f.door(true);
                    check(a>=0&&a<=1&&b>=0&&b<=1&&a*b==0,"Door bounds");
                    check(a==0||near(f.height(),1.11),"Lower landing");
                    check(b==0||near(f.height(),8.61),"Upper landing");
                    if(f.moving())check(a+b==0,"Moving with doors open");
                    if(t<=0)check(near(f.riderY(),start)&&near(f.riderX(),46),"Wait outside");
                    else check(near(f.riderY(),f.height()),"Rider not level with floor");
                    if(t>=38&&t<=94)check(near(f.riderX(),43),"Rider outside car");
                    if(t==0)check(near(f.height(),start),"Starting height");
                    if(t==LiftMotion.LAST)check(near(f.height(),end)&&near(f.riderX(),46),"Finish at lobby");
                    if(last!=null){
                        check(Math.abs(f.height()-last.height())<.205,"Vertical discontinuity");
                        if(!near(f.riderX(),last.riderX()))check(near(a+b,1),"Entering through a closed door");
                    }
                    last=f;
                    samples++;
                }
            }
        }
        var old=LiftMotion.view(1);
        check(LiftMotion.receive(new byte[]{LiftMotion.TAG})&&LiftMotion.view(1)==old,"Malformed packet");
        check(!LiftMotion.receive(new byte[]{2}),"Foreign payload");
        LiftMotion.clear();
        check(LiftMotion.view(0).mount()==0&&LiftMotion.view(1).mount()==0,"Disconnect");
        System.out.println("Lift PASS: 2 shafts, empty calls and both directions, "+samples+" snapshots");
    }
}
