package rail380.client;

import java.nio.ByteBuffer;
import net.minecraft.*;
import rail380.app.*;
import static rail380.app.Passenger.*;

/** Separate, short one-shots: an alarm cannot stay on after a player walks away. */
final class TravelUI {
    private boolean pressed;
    private rail380.geometry.Route route;
    private rail380.geometry.Route.Pose east;
    void clear(){route=null;east=null;pressed=false;GateLight.until=0;LiftMotion.clear();FareGates.clear();}
    boolean accept(byte[] packet,Playback live){
        if(packet.length==0)return true;
        if(packet[0]==Protocol.CLEAR){clear();return false;}
        if(FareGates.receive(packet)||LiftMotion.receive(packet))return true;
        var client=class_310.method_1551();
        if(packet[0]==CIRCUIT_PANEL){
            if(packet.length==11&&live.circuit()!=null&&(packet[8]==0||client.field_1755 instanceof TicketScreen))
                TicketScreen.ring(ByteBuffer.wrap(packet).getInt(1),packet[5],packet[6],packet[7],packet[9],packet[10],live);
            return true;
        }
        if(packet[0]==PANEL){
            if(packet.length!=9 || packet[8]!=0 && !(client.field_1755 instanceof TicketScreen))return true;
            TicketScreen.show(ByteBuffer.wrap(packet).getInt(1),packet[5],packet[6],"CRH380"+(char)packet[7]);
            return true;
        }
        if(packet[0]!=FLASH)return false;
        if(packet.length!=2)return true;
        int code=packet[1];
        if((code==PASS||code==ISSUED)&&client.field_1724!=null
            &&client.field_1724.method_6047().method_7960()&&!client.field_1724.method_6115()){
            // A local hand presentation only. Never turn a gate event into
            // an interaction with whatever the player is holding or aiming at.
            client.field_1724.method_6104(class_1268.field_5808);
        }
        if(code==ALARM||code==PASS||code==NO_TICKET){
            GateLight.lamp=code;GateLight.until=System.nanoTime()+(code==ALARM?525000000L:1600000000L);
        }
        if(code>0&&code<sounds.length&&!sounds[code].isEmpty()){
            var sound=class_3414.method_47908(class_2960.method_60655("harmony380",sounds[code]));
            client.method_1483().method_4873(class_1109.method_4757(sound,1f,.72f));
        }
        return true;
    }
    void tick(class_310 client,rail380.geometry.Route current){
        if(current!=route){route=current;east=route!=null&&(route instanceof Circuit.Path||Stations.valid(route))?route.at(102):null;}
        var p=client.field_1724;
        boolean use=client.field_1690.field_1904.method_1434();
        boolean next=use&&!pressed;pressed=use;
        if(!next||client.field_1765 instanceof net.minecraft.class_3966||east==null||p==null||client.field_1755!=null||p.method_5854()!=null||Cab.onFloor(p)
            ||!p.method_6047().method_7960()||p.method_7325())return;
        if(route instanceof Circuit.Path path){
            var ring=path.circuit();int st=ring.nearest(p.method_23317(),p.method_23321());east=ring.site(st);
            if(!Circuit.main(st)){
                var here=local(east,p.method_23317(),p.method_23318(),p.method_23321());
                var layout=ring.layout(st);
                if(StationAccess.vicinity(here.x(),here.z(),0)&&StationAccess.ticket(here,layout))
                    p.field_3944.method_45730("h380 12306");
                else {
                    var look=p.method_5828(1);
                    double a=Math.toRadians(east.yaw()),s=Math.sin(a),c=Math.cos(a);
                    double U=c*look.field_1352+s*look.field_1350,V=-s*look.field_1352+c*look.field_1350;
                    double eye=p.method_23320()-east.y();
                    if(Washrooms.pick(layout,here,eye,U,look.field_1351,V)!=null){
                        p.method_6104(class_1268.field_5808);
                        p.field_3944.method_45730("h380 rinse");
                    }else if(StationInteriors.pick(layout,here,eye,U,look.field_1351,V)!=null)
                        p.field_3944.method_45730("h380 room");
                }
                return;
            }
        }
        else if(route.shuttle)east=Stations.site(route,Stations.nearest(route,p.method_23317(),p.method_23321()));
        var loc=local(east,p.method_23317(),p.method_23318(),p.method_23321());
        if(loc.kiosk())p.field_3944.method_45730("h380 12306");
        else{
            int station=route instanceof Circuit.Path path?path.circuit().nearest(p.method_23317(),p.method_23321())/Circuit.MID:
                        Stations.nearest(route,p.method_23317(),p.method_23321());
            var look=p.method_5828(1);
            for(int bay=0;bay<4;bay++){
                int id=LiftMotion.car(station,bay);
                var room=LiftMotion.room(east,id);
                var body=local(room,p.method_23317(),p.method_23318(),p.method_23321());
                double a=Math.toRadians(room.yaw()),s=Math.sin(a),c=Math.cos(a);
                if(LiftMotion.button(body,p.method_23320()-room.y(),LiftMotion.view(id),
                        c*look.field_1352+s*look.field_1350,look.field_1351,-s*look.field_1352+c*look.field_1350)!=null){
                    p.method_6104(class_1268.field_5808);
                    p.field_3944.method_45730("h380 lift press");
                    break;
                }
            }
        }
    }
}
