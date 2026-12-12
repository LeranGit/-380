package rail380.test;

import rail380.app.*;
import rail380.app.Service.*;
import rail380.geometry.Route;
import rail380.geometry.Route.Point;
import rail380.sim.Pilot;
import java.util.*;

public final class Trial {
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    static void close(double a,double b){check(Math.abs(a-b)<1e-6,a+" != "+b);}
    static void roundTrip(){
        int ticks=0,legs=0,loads=0;
        double top=0;
        for(int index=0;index<4;index++){
            Line line=Line.demo("ABCD".substring(index,index+1),-538,86,135,index*90,index==2,index%2!=0);
            Service s=new Service(line);
            check(s.state()==State.READY,"ready");close(s.nose(),204);s.run(true);
            for(int j=0;j<2;j++){
                int run=0;
                while(s.dwell()==0){
                    if(run%197==0){
                        byte[] saved=Protocol.save(s);
                        Service read=Protocol.load(saved);
                        check(read.line.equals(line)&&read.reverse()==s.reverse(),"load");
                        close(s.nose(),read.nose());close(s.speed(),read.speed());s=read;loads++;
                        double v=s.nose();
                        s.run(false);s.tick(true);close(s.nose(),v);
                        s.run(true);s.tick(false);close(s.nose(),v);check(s.state()==State.BUFFERING,"buffer");
                    }
                    double old=s.nose();s.tick(true);run++;ticks++;
                    check(Math.abs(s.nose()-old)<=380/72.+1e-6,"overspeed");
                    check(s.reverse()==(j==1),"wrong direction");
                    top=Math.max(top,s.speed());check(run<=s.pilot().durationTicks(),"timeout");
                }
                check(run==s.pilot().durationTicks(),"duration");close(s.speed(),0);
                close(s.nose(),j==0?s.route.length():0);
                s=Protocol.load(Protocol.save(s));
                double a=s.seatS(true),b=s.seatS(false);
                for(int t=Service.DWELL;t>0;t--){
                    check(s.dwell()==t,"dwell");s.tick(true);close(a,s.seatS(true));close(b,s.seatS(false));
                }
                legs++;
            }
        }
        close(top,380);
        System.out.printf("roundTrip trips=%d ticks=%d save_resume=%d top=%.2f km/h%n",legs,ticks,loads,top);
    }

    record Packet(long ns,byte[] bytes,double nose){}
    static double percentile(List<Double> values,double q){
        values.sort(null);return values.get((int)(q*(values.size()-1)));
    }
    static void latency(int tps,int delayMs,int jitterMs,int dropPercent) {
        Line line=Line.demo("A",0,90,0,0,false,false);Service service=new Service(line);
        Playback client = new Playback();
        var queue=new PriorityQueue<Packet>(Comparator.comparingLong(Packet::ns));
        int seq=0,count=0;
        client.accept(Protocol.route(line,1),0);service.run(true);
        Random seed=new Random(380);long t=0;
        while(service.dwell()==0){
            service.tick(true);seq++;t=seq*1_000_000_000L/tps;
            if(seq%4==0&&seed.nextInt(100)>=dropPercent){
                long ns=t+1_000_000L*(delayMs+seed.nextInt(-jitterMs,jitterMs+1));
                queue.add(new Packet(ns,Protocol.state(service.sample(1,seq,false,false)),service.nose()));count++;
            }
        }
        List<Double> oldErr=new ArrayList<>(),newErr=new ArrayList<>(),oldStep=new ArrayList<>(),newStep=new ArrayList<>();
        double lastHold=0,prev=0,hold=0;
        long previousSeq=0;
        int frozen=0,rawFrozen=0;
        for(long frame=0;frame<seq*60/tps;frame++){
            long now=frame*1_000_000_000L/60;
            while(!queue.isEmpty() && queue.peek().ns()<=now){
                var p=queue.remove();client.accept(p.bytes(),p.ns());
                if(client.sample().sequence()!=previousSeq){hold=p.nose();previousSeq=client.sample().sequence();}
            }
            if(client.sample()==null)continue;
            double tick=now*tps*1e-9;
            double truth=204+service.pilot().positionAt(tick);
            double display=client.nose(now,false);
            if(tick>150 && tick<seq-120){
                oldErr.add(Math.abs(hold-truth));newErr.add(Math.abs(display-truth));
                oldStep.add(Math.abs(hold-lastHold));newStep.add(Math.abs(display-prev));
                if(Math.abs(display-prev)<1e-6)frozen++;
                if(Math.abs(hold-lastHold)<1e-6)rawFrozen++;
            }
            prev=display;lastHold=hold;
        }
        double old=percentile(oldErr,.95),now=percentile(newErr,.95);
        double stp1=percentile(oldStep,.99),stp2=percentile(newStep,.99);
        System.out.printf("sync %dTPS %d±%dms loss=%d%% samples=%d hold/predict p95_error=%.3f/%.3fm p99_step=%.3f/%.3fm frozen=%d/%d of %d%n",
            tps,delayMs,jitterMs,dropPercent,count,old,now,stp1,stp2,rawFrozen,frozen,newErr.size());
        check(now<old && stp2<stp1 && frozen<rawFrozen/2,"smoother regression");
        double freeze=client.nose(t+5_000_000_000L,false);
        close(freeze,client.nose(t+6_000_000_000L,false));
        long oldSeq=client.sample().sequence();
        client.accept(Protocol.state(service.sample(1,0,false,false)),t+7_000_000_000L);
        check(client.sample().sequence()==oldSeq,"reordered");
        client.accept(new byte[]{Protocol.CLEAR},t);check(client.sample()==null,"clear");
    }
    static final class Loader implements Corridor.Chunks{
        int tick,latency,peak,issued,acquired;
        final Map<Long,Integer> loaded=new HashMap<>();
        static long code(int x,int z){return (long)x<<32|(z&0xffffffffL);}
        public boolean ready(int x,int z){return loaded.getOrDefault(code(x,z),Integer.MAX_VALUE)<=tick;}
        public void acquire(int x,int z){
            check(++issued==1,"more than one ticket/tick");
            acquired++;
            check(loaded.put(code(x,z),tick+latency)==null,"duplicate");
            peak=Math.max(peak,loaded.size());
        }
        public void release(int x,int z){check(loaded.remove(code(x,z))!=null,"unpaired");}
    }
    static void chunks(boolean curve,int latency){
        Service s=new Service(Line.demo("D",-310,86,-271,90,false,curve));s.run(true);
        Loader l=new Loader();l.latency=latency;
        Corridor c=new Corridor(l);
        int stalls=0,unsafe=0;
        for(int trip=0;trip<2;trip++){
            while(s.dwell()==0){
                l.tick++;l.issued=0;
                boolean ready=c.update(s,true);
                double before=s.seatS(true);
                s.tick(ready);
                if(!ready){stalls++;close(s.seatS(true),before);}
                else {
                    var p=s.seatPose(true,s.seatS(true));
                    if(!l.ready(((int)Math.floor(p.x()))>>4,((int)Math.floor(p.z()))>>4))unsafe++;
                }
                check(l.tick<50000,"stuck");
            }
            for(int i=0;i<Service.DWELL;i++)s.tick(true);
        }
        c.clear();
        System.out.printf("chunks curve=%s load=%dt peak=%d issued=%d hold=%dt unsafeSteps=%d remaining=%d%n",curve,latency,l.peak,l.acquired,stalls,unsafe,l.loaded.size());
        check(l.peak<=Corridor.MAX_ACTIVE && l.loaded.isEmpty() && unsafe==0,"unavailable chunk");
    }
    static void preparation(){
        for(int delay:new int[]{5,120,1500}){
            var loader=new Loader();loader.latency=delay;
            var p=new Preparation(Line.demo("A",0,80,0,0,false,true).route(),loader);
            int progress=0;
            while(p.active()){
                loader.tick++;loader.issued=0;
                p.step();check(p.failed()||p.percent()>=progress,"progress regression");
                progress=p.percent();check(loader.tick<=30000,"hung preparation");
            }
            check(p.failed()==(delay>1200)&&loader.peak<=4&&loader.loaded.isEmpty(),"ticket cleanup");
        }
        var loader=new Loader();
        var job=new Preparation(Line.demo("D",0,80,0,0,true,false).route(),loader);
        for(int i=0;i<13;i++){loader.issued=0;job.step();}
        check(loader.loaded.size()==3,"setup");job.cancel();check(loader.loaded.isEmpty(),"cancel leak");
        System.out.println("prepare: bounded generation, timeout, cancellation PASS");
    }
    public static void main(String[]args) {
        Locale.setDefault(Locale.ROOT);roundTrip();preparation();
        latency(20,60,25,0);latency(20,120,90,5);latency(12,120,90,5);
        for(boolean curve:new boolean[]{false,true}) for(int lag:new int[]{3,20,60}) chunks(curve,lag);
        System.out.println("PASS");
    }
}
