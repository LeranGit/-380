package rail380.client;
import net.minecraft.*;
import rail380.app.*;

/** Cues follow the authoritative traction clock. A paused or buffering train never retriggers a cue. */
final class Traction {
    private static final int CLIP_TICKS=80, STARTUP_CLIPS=26;
    private int cue=-1;
    private int revision;
    void reset(){cue=-1;}
    void tick(class_310 mc,Playback motion){
        var f=motion.sample();
        if(mc.field_1724==null||f==null||!motion.route().shuttle||f.dwell()>0){
            reset();return;
        }
        if(mc.method_1493()||f.state()!=Service.State.RUNNING)return;
        int group=(int)(f.tick()/CLIP_TICKS);
        if(group==cue&&revision==f.revision())return;
        revision=f.revision();cue=group;
        if(f.tick()%CLIP_TICKS>8)return;
        double volume=.85;
        if(!f.onboard()){
            // A single exterior mix at the nearest distance avoids doubling the
            // same phase-locked audio when the trains meet in the middle.
            var p=mc.field_1724;
            double nose=motion.nose(System.nanoTime(),false);
            double s=nose+(f.reverse()?102:-102),d=100;
            for(int i=0;i<2;i++){
                var center=motion.track(i).at(s);
                var spot=Passenger.local(center,p.method_23317(),p.method_23318(),p.method_23321());
                d=Math.min(d,Math.hypot(Math.hypot(spot.x(),spot.y()-1),Math.max(0,Math.abs(spot.z())-90)));
            }
            if(d>=68)return;
            volume=.87*Math.pow(1-d/68,1.7);
        }
        if(group>=STARTUP_CLIPS)volume*=Math.min(1,motion.kmh()/110);
        if(volume<.005)return;
        String mix=f.onboard()?"in":"out";
        String name=group<STARTUP_CLIPS
                ?"motor_"+motion.line().variant().toLowerCase(java.util.Locale.ROOT)+"_"+mix+"_"+(group<10?"0":"")+group
                :"rolling_"+mix+"_"+((group-STARTUP_CLIPS)%3);
        var sound=class_3414.method_47908(class_2960.method_60655("harmony380",name));
        mc.method_1483().method_4873(class_1109.method_4757(sound,1f,(float)volume));
    }
}
