package rail380.test;

import rail380.app.*;
import java.util.*;

public class PassengerInfoTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        int length=18743;
        for(int v=0;v<=380;v++){
            double tile=PassengerInfo.tile(600,length,1,v);
            check(tile==1024*(v/6)+168*(v%6)+4);
        }
        for(boolean second:new boolean[]{false,true})for(boolean reverse:new boolean[]{false,true})
        for(int lane=0;lane<2;lane++){
            var speaker=new PassengerInfo.Speaker();
            var cues=new ArrayList<String>();
            int target=second?((lane==0)==reverse?0:2):1;
            double prev=-1;
            for(int i=0;i<length;i++){
                int start=PassengerInfo.start(i,length);
                var s=new Service.Sample(1,i,reverse,i,0,Service.State.RUNNING,88,false,4,second,lane,-1);
                String cue=speaker.take(s,true,length);
                if(cue!=null)cues.add(cue);
                check(speaker.take(s,true,length)==null);
                double tile=PassengerInfo.tile(i,length,target,300);
                if(start<0){
                    check(tile==51204);
                    prev=-1;
                }else{
                    check((int)(tile/1024)==64+(start==400?3:target));
                    check(tile>prev&&tile%1024+160<=1024);
                    prev=tile;
                }
            }
            String name=List.of("pa_sc","pa_tc","pa_aq").get(target);
            check(cues.equals(List.of(name,"pa_smoke",name)));
        }
        var speaker=new PassengerInfo.Speaker();
        for(var state:Service.State.values()){
            if(state==Service.State.RUNNING)continue;
            check(speaker.take(new Service.Sample(0,0,false,80,0,state,42,false,4),true,length)==null);
        }
        check(speaker.take(new Service.Sample(0,0,false,80,0,Service.State.RUNNING,0,false,0),true,length)==null);
        System.out.println("PassengerInfo PASS: 381 speed tiles, all 8 lane/leg/direction sets, 24 cues, no repeats or speed speech");
    }
}
