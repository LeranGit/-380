package rail380.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.class_310;
import net.minecraft.class_1802;
import net.minecraft.class_2868;
import rail380.app.Dispenser;
import rail380.app.Gangway;
import rail380.app.Playback;
import rail380.app.Service;
import rail380.app.Line;
import rail380.server.Platform;
import rail380.server.TrainCollision;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import rail380.wire.Receiver;

public final class Cab implements ClientModInitializer {
    private final rail380.app.PassengerInfo.Speaker speaker=new rail380.app.PassengerInfo.Speaker();
    private void announcements(class_310 c,Service.Sample sample){
        if(c.field_1724==null||sample==null){speaker.clear();return;}
        if(c.method_1493())return;
        String key=speaker.take(sample,playback.route().shuttle,playback.travelTicks(sample.reverse()));
        if(key!=null){
            var id=net.minecraft.class_2960.method_60655("harmony380",key);
            var cue=net.minecraft.class_3414.method_47908(id);
            c.method_1483().method_4873(net.minecraft.class_1109.method_4757(cue,1f,.65f));
        }
    }
    private final Traction traction=new Traction();
    private final TravelUI travel=new TravelUI();
    private static final Playback playback=new Playback();
    private static boolean filled;
    public static boolean useBottle(class_310 client){
        // Hold through the inventory update: the same click must not drink the new potion.
        if(filled)return true;
        var p=client.field_1724;
        var frame=playback.sample();
        if(frame==null||!frame.onboard()||frame.coach()==0
                ||p==null||p.method_7325()||client.field_1755!=null||p.method_5854()==null
                ||p.method_5854().method_5628()!=frame.mount())return false;
        if(p.method_6047().method_7960()&&frame.walk()<0){
            p.field_3944.method_52787(new class_2868(p.method_31548().field_7545));
            p.field_3944.method_45730("h380 tray");
            // Consume the entire press so held use cannot toggle the latch repeatedly.
            filled=true;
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
    private boolean jump;
    private double previousAlong=-1,along=-1;
    private int mountId=-1;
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
        Receiver.install(bytes->{
            if(travel.accept(bytes))return;
            var previous=playback.sample();
            var before=playback.passage(previous==null?0:previous.lane());
            try {playback.accept(bytes,System.nanoTime());}
            catch(IllegalArgumentException|java.nio.BufferUnderflowException ignored){playback.clear();}
            var info=playback.sample();
            doorCues(info,previous,before);
            Platform.sync(true,playback.route(),playback.track(1),info!=null&&info.reverse(),info==null?0:rail380.app.Stations.doors(info.dwell(),playback.route().shuttle),info!=null&&info.second());
            TrainCollision.client(playback,System.nanoTime(),false);
        },()->{filled=false;travel.clear();playback.clear();Platform.sync(true,null,false,0);TrainCollision.client(playback,System.nanoTime(),false);mountId=-1;});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(!client.field_1690.field_1904.method_1434()||client.field_1724==null)filled=false;
            var frame=playback.sample();
            var player=client.field_1724;
            TrainCollision.client(playback,System.nanoTime(),client.method_1493());
            travel.tick(client,playback.route());
            traction.tick(client,playback);
            announcements(client,frame);
            TicketScreen.update(playback);
            if(player!=null&&!client.method_1493())LiftRider.follow(player,playback.route());
            if(client.method_1493())return;
            boolean pressed=client.field_1755==null&&client.field_1690.field_1903.method_1434();
            boolean sit=pressed&&!jump;
            jump=pressed;
            if(frame==null || !frame.onboard() || player==null){mountId=-1;return;}
            var mount=player.method_5854();
            if(mount==null || mount.method_5628()!=frame.mount()){mountId=-1;return;}
            if(sit&&frame.walk()>=0)player.field_3944.method_45730("h380 sit");
            previousAlong=mountId==frame.mount()?along:frame.along();
            along=frame.along();
            mountId=frame.mount();
            // Vanilla tracking may stop updating a moving mount at a chunk seam.
            // Reconstruct only our own mount from the same server clock as the consist.
            double nose=playback.nose(System.nanoTime(),false);
            double s=nose-(frame.reverse()?0:Line.LENGTH)+(frame.highEnd()?Line.LENGTH-8.35:8.35);
            var pos=frame.coach()>0?Service.coachPose(playback.track(frame.lane()),frame.coach(),
                nose-(frame.reverse()?0:204)+Service.coachOffset(frame.coach()),frame.walk()):
                Service.seatPose(playback.track(frame.lane()),frame.highEnd(),s);
            double lift=Math.clamp(mount.method_23318()+2.55-player.method_23320(),-1.0,1.0);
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
        });
    }
}
