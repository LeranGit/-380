package rail380.test;
import java.util.*;
import rail380.app.*;
import static rail380.app.Circuit.*;

public final class CircuitTest {
    static void ok(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    static void close(double x,double y,String msg){if(Math.abs(x-y)>.00001)throw new AssertionError(msg+" "+x+" vs "+y);}
    static Circuit make(float yaw){
        byte[] terrain=new byte[STOPS];
        for(int j=0;j<STOPS;j++)terrain[j]=(byte)(j%4);
        return new Circuit(Line.shuttle("D",.75,70,35.5,yaw),7683123654L,terrain);
    }
    static void geometry(Circuit c){
        var names=new HashSet<String>(); var types=new HashSet<String>();
        for(int i=0;i<STOPS;i++){
            ok(names.add(c.name(i)),"duplicate station");
            for(int a=0;a<2;a++){
                var nose=c.path.at(origin(call(i,a))+102);
                var stop=a==0?c.site(i):c.parallel.at(L-center(i));
                close(nose.x(),stop.x(),"platform x");close(nose.z(),stop.z(),"platform z");
            }
        }
        for(int i=0;i<TRAINS;i++)types.add(c.variant(i));
        ok(types.size()==4&&c.variant(0).equals("D"),"train deck");
        var p=c.path.at(-1);double area=0;
        for(int g=0;g<LENGTH;g++){
            var q=c.path.at(-g-2);
            double dx=q.x()-p.x(),dz=q.z()-p.z();
            close(Math.hypot(dx,dz),1,"seam "+g);
            ok(Math.abs(dx-Math.sin(Math.toRadians(c.path.at(-g-1.5).yaw())))<.00006,"tangent");
            area+=p.x()*q.z()-p.z()*q.x();
            p=q;
        }
        ok(area<0,"must be anticlockwise (+Z drawn down)");
        close(RADIUS*(Math.PI+4*THETA),TURN,"curve length");
        ok(RADIUS>4500,"tight curve");
    }
    static void timetable(Circuit c){
        Fleet f=new Fleet(c);int total=0;
        int[] last=new int[STOPS],count=new int[STOPS],lane=new int[STOPS]; Arrays.fill(last,-10000);
        double min=Double.POSITIVE_INFINITY,peak=0;
        for(int j=0;j<CALLS;j++){
            ok(speed(j,28*20)>=200,"traction too slow");ok(standing(j)>=300,"short dwell");
            close(nose(j,duration(j)),origin((j+1)%CALLS),"arrival");
        }
        for(int tick=0;tick<PERIOD+INTERVAL;tick++){
            for(int i=0;i<TRAINS;i++){
                ok(!f.held(i),"phantom hold t="+tick+" train="+i);
                var m=f.train(i).motion();
                min=Math.min(min,f.gap(i));
                if(m.tick()==0){
                    int s=station(m.from()),l=lane(m.from());
                    if(last[s]>=0)ok(tick-last[s]==INTERVAL&&lane[s]!=l,"dispatch "+tick+" st="+s+" train="+i+" prev="+last[s]);
                    last[s]=tick;lane[s]=l;
                    if(tick<PERIOD){count[s]++;total++;}
                }
                if(i==0)peak=Math.max(peak,m.kmh());
            }
            f.tick(0);
            if(tick==24041||tick==511||tick==129599){
                byte[] data=f.save(true);f=Fleet.restore(data);ok(Arrays.equals(data,f.save(true)),"reload");
                data[35]^=4;try{Fleet.restore(data);throw new AssertionError("bad crc");}catch(IllegalArgumentException expect){}
            }
        }
        for(int n:count)ok(n==54,"departures");
        System.out.printf(Locale.ROOT,"RING PASS: radius %.2f, period %d, trains %d, %d departures (54 per station), min %.2f m, peak %.2f km/h, 28 s %.2f%n",RADIUS,PERIOD,TRAINS,total,min,peak,speed(0,560));
        int jammed=0;double nose=f.train(jammed).nose();
        for(int n=0;n<28000;n++){
            f.tick(n<10000?1:0);
            if(n<10000)close(f.train(0).nose(),nose,"jam slipped");
            for(int i=0;i<TRAINS;i++)ok(f.gap(i)>=Fleet.CLEARANCE-.001,"rear end");
            if(n%4000==5)f=Fleet.restore(f.save(true));
        }
        ok(Math.abs(f.train(0).nose()-nose)>300,"jam did not release");
    }
    static void rider(Circuit c){
        var f=new Fleet(c); var pb=new Playback();pb.accept(Fleet.map(c,5),0);
        var s=f.train(0);s.boardAtDoor(4);
        for(int t=0;t<14;t++){
            s.passage().tickPassenger(s,0);
            pb.accept(f.packet(5,t,0,793,false,1),50_000_000L*t);
            ok(pb.fleet()!=null&&pb.fleet().active(0)&&!pb.fleet().active(1),"visibility");
            close(pb.nose(50_000_000L*t,false),s.nose(),"wire pose");
            f.tick(0);
        }
        for(int car=1;car<=8;car++)for(int code=1;code<=80;code++)if(Seating.valid(car,code)){
            s.coach(car);s.sit(code);
            for(int i=0;i<42;i++)s.passage().tickPassenger(s,0);
            ok(!s.passage().active(),"seated activated");
            double z=s.along()-Service.coachOffset(car);
            ok(Gangway.sensors(8-car,s.side(),1.12,z)==0,"seat opens beam");
        }
        s.boardAtDoor(8);double start=s.along();
        for(int i=0;i<20;i++){ok(s.walk(1,0,c.path.car(s.seatS(false),17.5).yaw(),p->true),"sprint blocked");s.passage().tickPassenger(s,0);}
        close(s.along()-start,5.612,"sprint");
    }
    static void heights(){
        int layouts=0;
        for(double grade:new double[]{-55,-38,232,286})for(int t=0;t<4;t++){
            byte[] landscape=new byte[STOPS];
            Arrays.fill(landscape,(byte)t);
            Circuit c=new Circuit(Line.shuttle("A",.5,grade-7,.5,0),7735502L,landscape);
            for(int i=1;i<STOPS-1;i++)if(i!=MID){
                var l=c.layout(i);
                if(grade==-38||grade==232)
                    ok(l.design().title().equals(LocalStation.build(i,LocalStation.Terrain.values()[t]).design().title()),
                       "new demo should not need low-height replacement: "+i);
                for(var v:l.clearances())if(grade+v.floor()< -64||grade+v.top()>320)
                    throw new AssertionError("clipped cut: "+grade+" "+i+" "+v);
                for(var path:l.walks().values())for(var p:path)
                    if(grade+p.y()< -64||grade+p.y()+1.8>320)
                        throw new AssertionError("clipped visit: "+grade+" "+i+" "+p);
                layouts++;
            }
        }
        System.out.println("District heights PASS: "+layouts+" layouts at legacy and new demo limits");
    }
    public static void main(String[] args){
        heights();
        var c=make(0);
        for(int a=0;a<360;a+=90)geometry(make(a));
        timetable(c);rider(c);
    }
}
