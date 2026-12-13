package rail380.client;

import rail380.app.*;
import rail380.client.RailRenderer.Frame;
import java.util.HashMap;
import java.util.Map;

/** Both sets go through all the gangways while cruising and exchanging real state packets. */
public final class WalkAtSpeedTest {
    static void require(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static void close(double a,double b){require(Math.abs(a-b)<.00001,"misaligned "+a+" vs "+b);}
    static final class Delayed implements Corridor.Chunks {
        int clock;
        Map<Long,Integer> chunks=new HashMap<>();
        long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
        public void acquire(int x,int z){chunks.put(key(x,z),clock+2+((x*53+z*7)&15));}
        public void release(int x,int z){require(chunks.remove(key(x,z))!=null,"unknown chunk");}
        public boolean ready(int x,int z){return clock>=chunks.getOrDefault(key(x,z),Integer.MAX_VALUE);}
    }
    public static void main(String[] args){
        int steps=0, crossings=0, waits=0;
        double error=0;
        for(int yaw : new int[]{0,90,180,270}){
            Line l=Line.shuttle("A",19230001,64,-4385002,yaw);
            Service[] cars={new Service(l),new Service(l.opposite())};
            boolean reverse=yaw>=180;
            boolean second=(yaw%180)!=0;
            var loads=new Delayed[]{new Delayed(),new Delayed()};
            var corridor=new Corridor[]{new Corridor(loads[0]),new Corridor(loads[1])};
            Playback[] clients={new Playback(),new Playback()};
            for(int k=0;k<2;k++){
                clients[k].accept(Protocol.route(l,31),0);
                cars[k].restore(reverse,8400,0,true,second);
                cars[k].coach(k==0?8:1);
            }
            for(int step=1;step<=1900;step++){
                boolean ready=true;
                for(int k=0;k<2;k++){
                    var s=cars[k];
                    double prev=s.along();
                    int dir=k==0?1:-1;
                    s.walk(dir,yaw+180*k,p->true);
                    s.passage().tick(s.along());
                    require((s.along()-prev)*dir>=0 && Math.abs(s.along()-prev)<=5.612/20+.000001,"sprint step");
                    for(int d=0;d<14;d++){
                        double door=25.5*(1+d/2)+(d%2==0?-4.38:4.38);
                        if((prev<door)!=(s.along()<door)){
                            require(Gangway.opening(s.passage().progress(d))==1,"door still obstructs rider");
                            crossings++;
                        }
                    }
                    loads[k].clock++;
                    ready&=corridor[k].update(s,false);
                    require(corridor[k].count()<=Corridor.MAX_ACTIVE,"ticket bound");
                }
                if(!ready)waits++;
                for(var s:cars)s.tick(ready);
                for(int k=0;k<2;k++){
                    var s=cars[k];
                    require(s.speed()>349 || !ready,"cruise");
                    var eye=s.seatPose(false,s.seatS(false));
                    var loc=Passenger.local(s.route.at(s.nose()-(reverse?0:204)),eye.x(),eye.y(),eye.z());
                    close(loc.z(),s.along());
                    var packet=Protocol.state(s.sample(31,step,9+k,false).atLane(k),
                            cars[0].passage(),cars[1].passage());
                    var view=clients[k];
                    view.accept(packet,step*50000000L);
                    close(view.sample().along(),s.along());
                    var frame=new Frame(view.route(),s.nose()+6,reverse,"A",false,false,0,s.speed(),
                            view.track(1),second,k,view.passage(0),view.passage(1),view.sample().along());
                    require(PassengerInfo.destination(frame.route().shuttle,frame.second(),frame.reverse(),k)==s.station(k),"next stop");
                    if(step==1){
                        var stopped=new Frame(s.route,s.nose(),reverse,"A",false,false,100,0,null,second,k);
                        require(PassengerInfo.tile(-1,0,s.station(k),stopped.kmh())==4,"zero speed at current stop");
                    }
                    require(frame.forTrack(1-k).rideAlong()<0,"other train inherits passenger");
                    double adjusted=RailScene.alignNose(frame.forTrack(k),eye.x(),eye.y()+2.55,eye.z());
                    error=Math.max(error,Math.abs(adjusted-s.nose()));
                    close(adjusted,s.nose());
                    for(int d=0;d<14;d++){
                        int car=(d+1)/2;
                        double open=frame.forTrack(k).opening(k,car,d%2==0?1:-1);
                        close(open,Gangway.opening(s.passage().progress(d)));
                    }
                    steps++;
                }
            }
            require(cars[0].coach()==1 && cars[1].coach()==8,"missed last car");
            for(int k=0;k<2;k++){
                corridor[k].clear();
                require(loads[k].chunks.isEmpty(),"lingering chunk");
            }
        }
        require(crossings==112 && waits>0,"incomplete route");
        System.out.printf(java.util.Locale.ROOT,
            "Cruise walk: %d frames, %d doors passed, %d delayed steps, max camera error %.8f m%n",
            steps,crossings,waits,error);
    }
}
