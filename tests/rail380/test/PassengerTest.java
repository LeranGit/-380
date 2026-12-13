package rail380.test;

import java.nio.ByteBuffer;
import rail380.app.*;
import rail380.geometry.Route;
import static rail380.app.Passenger.*;

/** Check the UI, arcade and ticket logic independently of the Minecraft runtime. */
public final class PassengerTest {
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        for(int facing=0;facing<4;facing++){
            var line=Line.demo("A",19,116,-42,facing*90,false,false);
            var r=line.route();
            var east=r.at(102);
            double c=Math.cos(Math.toRadians(east.yaw())),s=Math.sin(Math.toRadians(east.yaw()));
            for(int side:new int[]{1,-1}){
                var desk=local(east,east.x()+75*c-3.3*side*s,east.y()+1.11,east.z()+75*s+3.3*side*c);
                check(desk.kiosk()&&!desk.portal()&&!desk.secureSide());
                for(double h:new double[]{1.11,8.61}){
                    var v=local(east,east.x()+46*c-5.5*side*s,east.y()+h,east.z()+46*s+5.5*side*c);
                    check(v.lift()&&v.secureSide()&&!v.platform());
                }
                check(!new Place(46,-4.39,5.5*side).lift());
            }
            check(new Place(71.62,1.11,0).portal()&&!new Place(71.62,1.11,0).secureSide());
            check(!new Place(70.1,-4.39,0).portal());
            check(!new Place(50,-4.39,20).secureSide());
            check(new Place(53,1.11,40).secureSide());
            for(boolean b:new boolean[]{false,true})for(int i=0;i<8;i++){
                var mid=r.at(b?r.length()-102:102);
                var p=Stations.bay(r,b,i);
                for(int side:new int[]{1,-1})if(Stations.gate(i,side)){
                    var a=local(mid,p.x()+1.8*c-11.18*side*s,p.y()+1.11,p.z()+1.8*s+11.18*side*c);
                    check(a.platform());
                }
            }
        }
        check(decision(false,false)==NO_TICKET);
        check(decision(true,false)==PASS);
        check(decision(false,true)==ALARM&&decision(true,true)==ALARM);
        check(INTERVAL==8);
        for(int state=0;state<4;state++)for(boolean b:new boolean[]{false,true})
            for(boolean refresh:new boolean[]{false,true}){
                var wire=ByteBuffer.wrap(panel(1337,state,b,"D",refresh));
                check(wire.get()==PANEL&&wire.getInt()==1337&&wire.get()==state);
                check((wire.get()!=0)==b&&wire.get()=='D'&&(wire.get()!=0)==refresh&&!wire.hasRemaining());
            }
        System.out.println("Passenger PASS: 4 orientations, 112 doorway positions, 16 ticket frames, booth and lift zones");
    }
}
