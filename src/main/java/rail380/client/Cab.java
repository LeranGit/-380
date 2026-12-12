package rail380.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.class_310;
import rail380.app.Playback;
import rail380.app.Service;
import rail380.app.Line;
import rail380.server.Platform;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import rail380.wire.Receiver;

public final class Cab implements ClientModInitializer {
    private final Playback playback=new Playback();
    @Override public void onInitializeClient(){
        Receiver.install(bytes->{
            try {playback.accept(bytes,System.nanoTime());}
            catch(IllegalArgumentException|java.nio.BufferUnderflowException ignored){playback.clear();}
            var info=playback.sample();
            Platform.sync(true,playback.route(),info!=null&&info.reverse(),info==null?0:info.dwell());
        },()->{playback.clear();Platform.sync(true,null,false,0);});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            var frame=playback.sample();
            var player=client.field_1724;
            if(frame==null || !frame.onboard() || player==null || client.method_1493())return;
            var mount=player.method_5854();
            if(mount==null || mount.method_5628()!=frame.mount())return;
            // Vanilla tracking may stop updating a moving mount at a chunk seam.
            // Reconstruct only our own mount from the same server clock as the consist.
            double nose=playback.nose(System.nanoTime(),false);
            double s=nose-(frame.reverse()?0:Line.LENGTH)+(frame.highEnd()?Line.LENGTH-8.35:8.35);
            var pos=frame.coach()>0?Service.coachPose(playback.route(),frame.coach(),
                nose-(frame.reverse()?0:204)+Service.coachOffset(frame.coach())):
                Service.seatPose(playback.route(),frame.highEnd(),s);
            double lift=Math.clamp(mount.method_23318()+2.55-player.method_23320(),-1.0,1.0);
            mount.method_5814(pos.x(),pos.y()+lift,pos.z());
            mount.method_24201(player);
        });
        RailRenderer.install(()->{
            var current=playback.sample();
            if(current==null)return null;
            return new RailRenderer.Frame(playback.route(),
                playback.nose(System.nanoTime(),class_310.method_1551().method_1493()),
                current.reverse(),playback.line().variant(),current.onboard()&&current.coach()==0,
                current.highEnd()==current.reverse(),playback.dwell(System.nanoTime(),class_310.method_1551().method_1493()),playback.kmh());
        });
    }
}
