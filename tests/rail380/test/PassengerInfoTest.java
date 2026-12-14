package rail380.test;

import rail380.app.*;
import java.util.*;
import static rail380.app.Circuit.*;

public class PassengerInfoTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    private static void ring(){
        byte[] ground=new byte[STOPS];
        Set<Integer> ids=new HashSet<>();
        Set<String> keys=new HashSet<>();
        var line=Line.shuttle("B",.379,79.70,-.778,180);
        for(int j=0;j<4;j++)for(int k=0;k<5;k++){
            Arrays.fill(ground,(byte)j);
            var c=new Circuit(line,k*1024L,ground);
            for(int s=0;s<STOPS;s++){
                var label=PassengerInfo.station(c,s);
                check(label.zh().equals(c.name(s))&&!label.en().isBlank());
                ids.add(label.index());
                for(int slot:new int[]{80,400,1320})keys.add(PassengerInfo.key(slot,label.index()));
            }
        }
        check(ids.size()==403&&keys.size()==807);
        for(int i=0;i<ground.length;i++)ground[i]=(byte)(i%4);
        var c=new Circuit(line,-178783791L,ground);
        var f=new Fleet(c);
        var p=new Playback();
        p.accept(Fleet.map(c,4),0);
        var speaker=new PassengerInfo.Speaker();
        Set<String> spoken=new HashSet<>();
        int balloons=0;
        // Walk through the real wire format for a full lap with 7-tick periods
        // and a nonzero mount: phase never leaks into the speech clock.
        for(int t=0;t<PERIOD;t++){
            if(t%7==0){
                p.accept(f.packet(4,t+1,0,42,false,1),50_000_000L*(t+1));
                var s=p.sample(); var v=p.fleet(); var m=v.motion(0);
                int from=m.from(), length=duration(from);
                check(s.tick()==m.tick()&&p.travelTicks(s.reverse())==length);
                var cue=speaker.take(s,true,length,v);
                if(cue!=null){
                    int expected=station((from+1)%CALLS);
                    check(cue.stop().zh().equals(c.name(expected))&&cue.stop().index()==c.nameIndex(expected));
                    check(cue.start()==PassengerInfo.start(s.tick(),length)&&s.tick()-cue.start()<7);
                    check(cue.key().equals(PassengerInfo.key(cue.start(),c.nameIndex(expected))));
                    check(spoken.add(from+":"+cue.start()));
                    if(balloon(from))balloons++;
                    for(int held=0;held<30;held++)check(speaker.take(s,true,length,v)==null);
                }
            }
            f.tick(0);
        }
        check(spoken.size()==138&&balloons==6);
    }
    public static void main(String[] args){
        int length=18743;
        for(int v=0;v<=380;v++)check(PassengerInfo.speedTile(v)==1024*(v/6)+168*(v%6)+4);
        for(boolean second:new boolean[]{false,true})for(boolean reverse:new boolean[]{false,true})
        for(int lane=0;lane<2;lane++){
            var speaker=new PassengerInfo.Speaker();
            var cues=new ArrayList<String>();
            int target=second?((lane==0)==reverse?0:2):1;
            for(int i=0;i<length;i++){
                int start=PassengerInfo.start(i,length);
                var s=new Service.Sample(1,i,reverse,i,0,Service.State.RUNNING,88,false,4,second,lane,-1);
                var cue=speaker.take(s,true,length,null);
                if(cue!=null){
                    check(cue.start()==i&&cue.start()==start&&cue.stop().index()==target);
                    cues.add(cue.key());
                }
                check(speaker.take(s,true,length,null)==null);
                if(start<0)check(PassengerInfo.key(start,target)==null);
            }
            check(cues.equals(List.of("pa.next_00"+target,"pa.safety","pa.near_00"+target)));
        }
        var speaker=new PassengerInfo.Speaker();
        for(var state:Service.State.values()){
            if(state==Service.State.RUNNING)continue;
            check(speaker.take(new Service.Sample(0,0,false,80,0,state,42,false,4),true,length,null)==null);
        }
        for(int tick:new int[]{80,400,length-480}){
            check(speaker.take(new Service.Sample(0,0,false,tick,0,Service.State.RUNNING,0,false,0),true,length,null)==null);
            check(speaker.take(new Service.Sample(0,0,false,tick,1,Service.State.RUNNING,42,false,4),true,length,null)==null);
            check(speaker.take(new Service.Sample(0,0,false,tick+21,0,Service.State.RUNNING,42,false,4),true,length,null)==null);
        }
        check(PassengerInfo.start(80,110)==PassengerInfo.SPEED);
        check(PassengerInfo.start(400,485)==PassengerInfo.SPEED);
        ring();
        System.out.println("PassengerInfo PASS: 403 labels / 807 keys; 381 speed tiles, 24 shuttle + 138 loop cues (both same-name turns), no repeats or speed speech");
    }
}
