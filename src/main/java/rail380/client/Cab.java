package rail380.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.class_310;
import net.minecraft.class_304;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.class_1802;
import net.minecraft.class_2868;
import rail380.app.Dispenser;
import rail380.app.Gangway;
import rail380.app.Playback;
import rail380.app.Protocol;
import rail380.app.Service;
import rail380.app.Seating;
import rail380.app.Line;
import rail380.server.Platform;
import rail380.server.TrainCollision;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import rail380.wire.Receiver;

public final class Cab implements ClientModInitializer {
    private final Album album=new Album();
    private final rail380.app.PassengerInfo.Speaker speaker=new rail380.app.PassengerInfo.Speaker();
    private net.minecraft.class_1109 playing;
    private void silence(class_310 c){
        if(playing!=null){c.method_1483().method_4870(playing);playing=null;}
    }
    private void announcements(class_310 c,Service.Sample sample){
        if(c.field_1724==null||sample==null||!sample.onboard()){
            speaker.clear();silence(c);return;
        }
        if(c.method_1493())return;
        var cue=speaker.take(sample,playback.route().shuttle,playback.travelTicks(sample.reverse()),playback.fleet());
        if(cue==null)return;
        silence(c);
        c.field_1724.method_7353(net.minecraft.class_2561.method_43470("列车广播 · "+cue.zh()+" / "+cue.en()),false);
        var id=net.minecraft.class_2960.method_60655("harmony380",cue.key());
        playing=net.minecraft.class_1109.method_4757(net.minecraft.class_3414.method_47908(id),1f,.66f);
        c.method_1483().method_4873(playing);
    }
    private final Traction traction=new Traction();
    private final TravelUI travel=new TravelUI();
    private static final Playback playback=new Playback();
    private static boolean filled;
    private static int pointedSeat(Service.Sample frame,net.minecraft.class_746 player){
        double nose=playback.nose(System.nanoTime(),false);
        double s=nose-(frame.reverse()?0:Line.LENGTH)+Service.coachOffset(frame.coach());
        var basis=playback.track(frame.lane()).car(s,17.5);
        return SeatTarget.pick(frame,basis.yaw(),basis.pitch(),player.method_36454(),player.method_36455());
    }
    private static int requestingStand;
    public static void requestRise(net.minecraft.class_746 p){
        var frame=playback.sample();
        if(frame==null||frame.mount()<=0||frame.walk()>=0||frame.coach()<=0||
                p!=class_310.method_1551().field_1724||!follows(p,frame.mount())||
                !net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(rail380.server.DeckLink.ID)){
            requestingStand=0;return;
        }
        if(!p.field_3913.field_3903){requestingStand=0;return;}
        p.field_3913.field_3903=false;
        if(requestingStand!=frame.mount()){
            requestingStand=frame.mount();
            p.field_3944.method_45730("h380 stand");
        }
    }
    public static boolean onFloor(net.minecraft.class_746 p){
        var frame=playback.sample();
        return frame!=null&&frame.mount()<0&&frame.walk()>=0&&frame.coach()>0&&p!=null
            &&p==class_310.method_1551().field_1724&&p.method_5854()==null&&p.method_5805()&&!p.method_7325();
    }
    static boolean follows(net.minecraft.class_746 p,int reference){
        return reference<0?onFloor(p)&&playback.sample().mount()==reference:
            p!=null&&p.method_5854()!=null&&p.method_5854().method_5628()==reference;
    }
    /** Authoritative moving deck: vanilla look continues, local buttons
     * replace absolute motion only while the server holds this exact trip. */
    public static boolean floorInput(net.minecraft.class_746 p){
        LiftRider.follow(p,playback.circuit()==null?playback.route():playback.circuit().axis);
        if(!onFloor(p))return false;
        var link=rail380.server.DeckLink.ID;
        if(!net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(link))return false;
        p.field_3944.method_52787(new net.minecraft.class_2828.class_2831(p.method_36454(),p.method_36455(),p.method_24828()));
        byte flags=0;
        if(class_310.method_1551().field_1755==null){
            flags=(byte)((p.field_6250>.12?1:p.field_6250<-.12?2:0)
                |(p.field_6212>.12?4:p.field_6212<-.12?8:0)|(p.field_3913.field_3904?16:0));
        }
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
            new rail380.server.DeckLink.Keys(playback.sample().mount(),flags));
        return true;
    }
    public static boolean useBottle(class_310 client){
        // Hold through the inventory update: the same click must not drink the new potion.
        if(filled)return true;
        var p=client.field_1724;
        var frame=playback.sample();
        if(frame==null||!frame.onboard()||frame.coach()==0
                ||p==null||p.method_7325()||client.field_1755!=null||!follows(p,frame.mount()))return false;
        if(p.method_6047().method_7960()&&frame.walk()<0){
            p.field_3944.method_52787(new class_2868(p.method_31548().field_7545));
            p.field_3944.method_45730("h380 tray");
            // Consume the entire press so held use cannot toggle the latch repeatedly.
            filled=true;
            return true;
        }
        if(p.method_6047().method_7960()&&frame.walk()>=0){
            filled=true;
            int seat=pointedSeat(frame,p);
            if(seat!=0)p.field_3944.method_45730("h380 sit "+Seating.label(frame.coach(),seat));
            else p.method_7353(net.minecraft.class_2561.method_43470("对准座椅右键入座，或按 "+selectSeat.method_16007().getString()+" 选座"),true);
            return true;
        }
        if(!Dispenser.near(frame.walk())||!p.method_6047().method_31574(class_1802.field_8469))
            return false;
        filled=true;
        // A hotbar selection and a click can arrive within one client tick.
        p.field_3944.method_52787(new class_2868(p.method_31548().field_7545));
        p.field_3944.method_45730("h380 water");
        return true;
    }
    private static class_304 selectSeat;
    private boolean jump;
    private double previousAlong=-1,along=-1;
    private int mountId=0,lookingFrom=-1;
    private void doorCues(Service.Sample current,Service.Sample previous,double[] before){
        if(previous==null||current==null||current.walk()<0||current.mount()!=previous.mount()
                ||current.lane()!=previous.lane())return;
        var after=playback.passage(current.lane());
        for(int i=0;i<Gangway.COUNT;i++)if(Math.abs(Gangway.at(i)-current.along())<5){
            if(before[i]==0&&after[i]>0)DoorSound.play(true);
            if(before[i]==1&&after[i]<1)DoorSound.play(false);
        }
    }
    @Override public void onInitializeClient(){
        album.register();
        // Register the downlink capability so a 0.9.8 client never receives an on-foot frame.
        if(!net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
            rail380.server.DeckLink.ID,(unused,ctx)->{}))throw new IllegalStateException("Duplicate floor capability");
        if(!net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
            rail380.server.LiftLink.ID,(unused,ctx)->{}))throw new IllegalStateException("Duplicate lift capability");
        selectSeat=KeyBindingHelper.registerKeyBinding(new class_304("key.harmony380.seats",86,"key.categories.harmony380"));
        Receiver.install(bytes->{
            if(travel.accept(bytes,playback))return;
            if(bytes[0]==Protocol.WINDOW){playback.accept(bytes,System.nanoTime());return;}
            var previous=playback.sample();
            var before=playback.passage(previous==null?0:previous.lane());
            try {playback.accept(bytes,System.nanoTime());}
            catch(IllegalArgumentException|java.nio.BufferUnderflowException ignored){playback.clear();}
            var info=playback.sample();
            doorCues(info,previous,before);
            if(playback.circuit()!=null)Platform.syncFleet(true,playback.circuit(),(station,lane)->{
                var f=playback.fleet();int i=f==null?-1:f.calling(station,lane);
                return i<0?0:f.motion(i).door();
            });
            else Platform.sync(true,playback.route(),playback.track(1),info!=null&&info.reverse(),info==null?0:rail380.app.Stations.doors(info.dwell(),playback.route().shuttle),info!=null&&info.second());
            TrainCollision.client(playback,System.nanoTime(),false);
        },()->{filled=false;album.clear();speaker.clear();playing=null;travel.clear();playback.clear();Platform.sync(true,null,false,0);TrainCollision.client(playback,System.nanoTime(),false);mountId=0;});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(!client.field_1690.field_1904.method_1434()||client.field_1724==null)filled=false;
            var frame=playback.sample();
            var player=client.field_1724;
            if(client.field_1755 instanceof SeatScreen open)open.check(frame);
            while(selectSeat.method_1436()){
                if(client.field_1755==null&&frame!=null&&frame.onboard()&&frame.coach()>0&&player!=null
                        &&follows(player,frame.mount()))
                    client.method_1507(new SeatScreen(frame));
            }
            TrainCollision.client(playback,System.nanoTime(),client.method_1493());
            travel.tick(client,playback.route());
            traction.tick(client,playback);
            announcements(client,frame);
            album.tick(client,playback.circuit());
            TicketScreen.update(playback);
            if(player!=null&&!client.method_1493())LiftRider.follow(player,playback.circuit()==null?playback.route():playback.circuit().axis);
            if(client.method_1493())return;
            boolean pressed=client.field_1755==null&&client.field_1690.field_1903.method_1434();
            boolean stand=pressed&&!jump;
            jump=pressed;
            if(frame==null || !frame.onboard() || player==null){mountId=0;return;}
            var mount=player.method_5854();
            if(!follows(player,frame.mount())){mountId=0;return;}
            if(stand&&frame.coach()>0&&frame.walk()<0)player.field_3944.method_45730("h380 stand");
            previousAlong=mountId==frame.mount()?along:frame.along();
            along=frame.along();
            boolean boarding=mountId!=frame.mount();
            mountId=frame.mount();
            // Vanilla tracking may stop updating a moving mount at a chunk seam.
            // Reconstruct only our own mount from the same server clock as the consist.
            double nose=playback.nose(System.nanoTime(),false);
            double s=nose-(frame.reverse()?0:Line.LENGTH)+(frame.highEnd()?Line.LENGTH-8.35:8.35);
            var track=playback.track(frame.lane());
            int coach=frame.coach();
            double centre=nose-(frame.reverse()?0:Line.LENGTH)+Service.coachOffset(coach);
            var pos=coach==0?Service.seatPose(track,frame.highEnd(),s)
                :frame.walk()<0?Service.seatedPose(track,coach,centre,frame.seat(),frame.reverse())
                :Service.coachPose(track,coach,centre,frame.along(),frame.side());
            // On foot retain the server's viewpoint: rotating a held forward
            // key 90 degrees on crossing a door used to push riders out of the vestibule.
            // Sit once facing the direction of travel, then allow free look.
            int seat=frame.walk()<0&&frame.coach()>0 ? frame.coach()*100+frame.seat() : -1;
            if(seat>=0&&(boarding||lookingFrom!=seat)){
                float yaw=(float)pos.yaw(),pitch=(float)pos.pitch();
                player.method_36456(yaw);
                player.method_36457(pitch);
                player.method_5847(yaw);
                player.field_5982=yaw;
                player.field_6004=pitch;
            }
            lookingFrom=seat;
            if(frame.mount()<0){
                // Render the actual local player, not a surrogate/invisible vehicle.
                // World collision and all movement are resolved by the server.
                player.method_18800(0,0,0);
                player.method_5814(pos.x(),pos.y()+Service.sole(frame.side()),pos.z());
                player.method_24830(true);player.field_6017=0;
                return;
            }
            double lift=Math.clamp(mount.method_23318()+Service.eyeAt(frame.side())-player.method_23320(),-1.0,1.0);
            mount.method_5814(pos.x(),pos.y()+lift,pos.z());
            mount.method_24201(player);
        });
        RailRenderer.install(()->{
            var current=playback.sample();
            if(current==null)return null;
            var mc=class_310.method_1551();
            double progress=mc.method_60646().method_60637(false);
            double ride=current.onboard()&&current.coach()!=0&&mountId==current.mount()
                    ?previousAlong+(along-previousAlong)*progress:-1;
            return new RailRenderer.Frame(playback.route(),
                playback.nose(System.nanoTime(),mc.method_1493()),
                current.reverse(),playback.line().variant(),current.onboard()&&current.coach()==0,
                current.highEnd()==current.reverse(),playback.dwell(System.nanoTime(),mc.method_1493()),playback.kmh(),
                playback.track(1),current.second(),current.lane(),playback.passage(0),playback.passage(1),ride,playback.legTick(),playback.travelTicks(current.reverse()),
                playback.tableCode(0),playback.tableCode(1));
        },playback::window,playback::fleet,new WindowLayer());
    }
}
