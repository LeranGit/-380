package rail380.test;
import rail380.app.*;
import java.util.*;
import rail380.geometry.Route;
public final class ShuttleTest {
    static void test(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static void close(double a,double b){test(Math.abs(a-b)<.0001,"geometry "+a+" "+b);}
    static final class Load implements Corridor.Chunks {
        int time;Map<String,Integer> held=new HashMap<>();
        public void acquire(int x,int z){held.put(x+"/"+z,time);}
        public void release(int x,int z){test(held.remove(x+"/"+z)!=null,"release");}
        public boolean ready(int x,int z){Integer t=held.get(x+"/"+z);return t!=null&&time-t>=((x*737+z*183)&31)+3;}
    }
    public static void main(String[] args){
        int stops=0,steps=0,restores=0,holds=0,peak=0;
        for(int yaw=0;yaw<360;yaw+=90){
            var line=Line.shuttle("A",88,60,-55,yaw);var a=new Service(line);var b=new Service(line.opposite());
            close(a.route.length(),140204);close(a.route.length(),b.route.length());
            var pl=new Playback();pl.accept(Protocol.route(line,8),0);
            a.initialStop();b.initialStop();test(a.enabled()&&!a.second(),"auto-start");
            a.coach(4);b.coach(4);
            Load[] l={new Load(),new Load()};Corridor[] c={new Corridor(l[0]),new Corridor(l[1])};
            boolean[][] visited=new boolean[3][2];
            int lap=0;
            double prevA=0,prevB=0;
            for(int t=0;lap<6&&t<300000;t++){
                steps++;
                boolean ready=true;
                if(yaw==0||yaw==90)for(int i=0;i<2;i++){
                    l[i].time++;ready&=c[i].update(i==0?a:b,true);
                    peak=Math.max(peak,c[i].count());
                }
                if(!ready)holds++;
                a.tick(ready);b.tick(ready);
                test(a.second()==b.second()&&a.reverse()==b.reverse()&&a.state()==b.state(),"synchrony");
                close(a.dwell(),b.dwell());close(a.nose(),b.nose());
                double s=a.nose()+(a.reverse()?102:-102);
                var p=a.route.at(s);var q=b.route.at(s);
                var u=Passenger.local(a.route.at(70102),p.x(),p.y(),p.z());
                var v=Passenger.local(a.route.at(70102),q.x(),q.y(),q.z());
                close(u.z(),-v.z());close(v.x(),-15);close(u.x(),0);
                if(t>0){
                    close(u.z()-prevA,prevB-v.z());
                    test(Math.abs(u.z()-prevA)<=350/72.+1e-5,"speed");
                }
                prevA=u.z();prevB=v.z();
                if(t%147==0||a.dwell()==1||a.dwell()==1199){
                    var r=Protocol.load(Protocol.save(a));
                    close(r.nose(),a.nose());test(r.second()==a.second()&&r.dwell()==a.dwell()&&r.reverse()==a.reverse(),"restore");
                    restores++;
                    var frame=b.sample(8,t+1,138,true).atLane(1);
                    var bytes=Protocol.state(frame);
                    pl.accept(bytes,50000000L*t);
                    test(frame.equals(pl.sample()),"client packet");
                    close(pl.nose(50000000L*t,true),a.nose());
                }
                if(a.dwell()==1100){
                    lap++;
                    for(int lane=0;lane<2;lane++){
                        int st=a.station(lane);stops++;visited[st][lane]=true;
                        int dest=(a.leavingReverse()^(lane==1))?0:2;
                        test(dest!=st&&Stations.platform(st,dest,a.reverse(),a.second(),a.dwell())==lane,"wrong platform");
                        close((lane==0?u:v).z(),(st-1)*70000.);
                        test(Stations.boarding(Stations.doors(a.dwell(),true)),"doors");
                        for(int j=0;j<8;j++){
                            var r=lane==0?a.route:b.route;
                            var pose=Stations.bay(r,lane==0?st:2-st,j);
                            var car=r.car(s-102+(j+.5)*25.5,17.5);
                            close(car.x(),pose.x());close(car.z(),pose.z());
                        }
                    }
                }
            }
            test(lap==6,"no progress: "+yaw+" "+lap+" "+a.state()+" "+a.pilot().ticks()+" "+a.seatPose(true,a.seatS(true))+" vs "+l[0].held+"; "+b.seatPose(true,b.seatS(true))+" vs "+l[1].held);
            for(var flag:visited)test(flag[0]&&flag[1],"unused platform");
            for(int j=0;j<2;j++){c[j].clear();test(l[j].held.isEmpty(),"leaked reservation");}
        }
        System.out.printf("Shuttle PASS: %,d steps, %d arrivals, %,d saves, %,d synchronized holds, peak %d tickets/ride%n",steps,stops,restores,holds,peak);
    }
}
