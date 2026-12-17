package rail380.test;

import static rail380.app.LiftMotion.*;
import rail380.app.*;
import java.util.function.Predicate;

/** Exhaust phase transitions and both landing geometries independently of
 * Minecraft. The real-lobby input and the genuine world sweep are separate. */
public final class LiftTest {
    private static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    private static void to(LiftCycle c,Predicate<Frame> end,boolean person,boolean sensor,int ticks){
        while(ticks-->=0&&!end.test(c.frame()))c.tick(person,sensor,n->true);
        check(end.test(c.frame()),"phase not reached: "+c.frame());
    }
    private static double ray(float k,double value,double t){return (value-k)/t;}
    public static void main(String[] args){
        int frames=0;
        for(int id=0;id<CAR_COUNT;id++){
            var c=new LiftCycle(id);
            double z=side(id);
            var geom=Terminal.at(station(id),true);
            double lo=storey(id,0),hi=storey(id,1);
            for(var part:geom.pieces){
                if(!part.solid()||part.Y()<=lo+.001||part.y()>=hi+2.82)continue;
                boolean overlaps=platform(id)?
                    part.x()<platformX(id)+1.52&&part.X()>platformX(id)-1.52
                        &&part.z()<EXIT_CENTER_Z+1.465&&part.Z()>EXIT_CENTER_Z-1.51:
                    part.x()<44.47&&part.X()>41.49&&part.z()<z+1.52&&part.Z()>z-1.52;
                check(!overlaps,"Solid inside swept cabin "+id+" "+part);
            }
            check(c.frame().mm()==bottom(id)&&!c.frame().busy(),"default inaccessible");
            for(int t=0;t<20;t++)c.tick(false,true,n->{throw new AssertionError("uncalled travel");});
            check(c.frame().state()==IDLE&&!c.frame().busy(),"threshold opened an uncalled hall door");
            c.request(1,false);
            to(c,f->f.landing()==1&&f.stroke()==OPEN_STEPS,false,false,120);
            to(c,f->!f.busy(),false,false,95);
            // A call from a different floor waits while an occupant who
            // has not selected a destination remains inside.
            c.request(1,false);
            to(c,f->f.stroke()==OPEN_STEPS,true,false,30);
            c.request(0,false);
            for(int t=0;t<160;t++)c.tick(true,false,n->true);
            check(c.frame().state()==OPEN&&c.frame().landing()==1,"hall call moved occupant without selection");
            check(c.request(0,true),"panel register");
            to(c,f->f.state()==CLOSING&&f.stroke()==OPEN_STEPS-1,true,false,32);
            c.tick(true,true,n->{throw new AssertionError("Closing through a passenger");});
            check(c.frame().state()==OPENING&&c.frame().stroke()==OPEN_STEPS-1,"reopen before collision");
            to(c,Frame::moving,true,false,65);
            for(int t=0;t<ticks(id);t++){
                Frame last=c.frame();
                if(t==11){
                    for(int stop=0;stop<18;stop++)c.tick(true,false,n->false);
                    check(c.frame().blocked()&&c.frame().mm()==last.mm(),"blocked car drift");
                    check(!c.request(1,true),"in-flight press");
                }
                c.tick(true,false,n->true);
                Frame f=c.frame();
                check(f.mm()<=last.mm()&&last.mm()-f.mm()<=196&&f.stroke()==0,"descending path");
                check(f.door(true)+f.door(false)==0,"shaft open in motion");
                check(LiftMotion.receive(f.packet())&&LiftMotion.view(id).equals(f),"frame roundtrip");
                frames++;
            }
            check(c.frame().landing()==0,"did not align lower");
            to(c,f->f.stroke()==OPEN_STEPS,true,false,20);
            c.request(1,true);
            to(c,Frame::moving,true,false,50);
            for(int t=0;t<ticks(id);t++){
                Frame last=c.frame(); c.tick(true,false,n->true);
                var f=c.frame();
                check(f.mm()>=last.mm()&&f.mm()-last.mm()<=196,"ascending path");
                check(f.door(false)+f.door(true)==0,"both doors locked");
                frames++;
            }
            check(c.frame().landing()==1,"did not align upper");
            for(int k=0;k<2;k++){
                var lobby=new Passenger.Place(46,storey(id,k),z-1.305);
                double e=storey(id,k)+1.62,d=46-LANDING_BUTTON_X;
                var f=c.frame();
                var call=button(lobby,e,f,-1,ray((float)e,storey(id,k)+LANDING_BUTTON_Y,d),0);
                check(call!=null&&!call.inside()&&call.floor()==k,"lobby call");
                check(button(lobby,e,f,-1,0,0)==null,"call without aiming");
                check(button(lobby,e,f,1,0,0)==null,"back of reader");
                var body=new Passenger.Place(43.1,c.frame().floorTop(),z+.65);
                double eye=body.y()+1.62,t=body.x()-CABIN_BUTTON_X;
                var key=button(body,eye,c.frame(),-1,ray((float)eye,hi+(k==0?BUTTON_2_Y:BUTTON_3_Y),t),0);
                check(key!=null&&key.inside()&&key.floor()==k,"cab select");
            }
        }
        var old=LiftMotion.view(1);
        var off=new Frame(CAR_COUNT,EGRESS,0,IDLE,false);
        check(LiftMotion.receive(off.packet())&&LiftMotion.view(1)==old,"Out of range id");
        for(int id=0;id<CAR_COUNT;id++){
            var before=LiftMotion.view(id);
            check(LiftMotion.receive(new Frame(id,bottom(id)-1,0,IDLE,false).packet())
                &&LiftMotion.view(id)==before,"Signed train floor lower bound "+id);
            check(LiftMotion.receive(new Frame(id,top(id)+1,0,IDLE,false).packet())
                &&LiftMotion.view(id)==before,"Signed train floor upper bound "+id);
        }
        check(LiftMotion.receive(new byte[]{LiftMotion.TAG})&&LiftMotion.view(1)==old,"Malformed packet");
        check(!LiftMotion.receive(new byte[]{2}),"Foreign payload");
        LiftMotion.clear();
        check(!LiftMotion.view(0).rider()&&!LiftMotion.view(1).rider(),"Disconnect");
        System.out.println("Lift PASS: twelve shafts, wait without selection, sensor reopen, 18 blocked ticks, space-checked resume, shared button hit and "+frames+" upper/lower snapshots");
    }
}

