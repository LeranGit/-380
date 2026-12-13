package rail380.test;

import java.util.*;
import rail380.app.*;

/** Test the world-space bore of both trains, even with no riders. */
public final class LeadChunksTest {
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static int peak,steps,turns;
    private static final class Tickets implements Corridor.Chunks {
        private final Set<Long> held=new HashSet<>();
        int issued;
        private static long key(int x,int z){return ((long)x<<32)|(z&0xffffffffL);}
        public void acquire(int x,int z){
            check(held.add(key(x,z)),"duplicate ticket");issued++;
        }
        public void release(int x,int z){check(held.remove(key(x,z)),"release without ticket");}
        public boolean ready(int x,int z){
            // 1.21.x tickets start at level 33 - radius, increasing by
            // one per horizontal chunk of Chebyshev distance.
            for(long k:held){
                int distance=Math.max(Math.abs(x-(int)(k>>32)),Math.abs(z-(int)k));
                if(33-LeadChunks.RADIUS+distance<=33)return true;
            }
            return false;
        }
        void update(LeadChunks lead,Service t){
            int n=issued;
            lead.update(t);
            check(issued-n<=1,"burst acquisition");
            check(lead.count()==held.size()&&lead.count()<=10,"ticket bound");
            peak=Math.max(peak,lead.count());
        }
        void warm(LeadChunks lead,Service t){
            for(int n=0;n<10;n++)update(lead,t);
            int stable=issued;
            update(lead,t);
            check(stable==issued,"stationary churn");
        }
    }
    private static void verify(Line main,int lane,Service t,Tickets tickets){
        int dir=t.reverse()?-1:1;
        double nose=t.nose();
        if(t.dwell()>0 && t.second()){dir=-dir;nose+=dir*204;}
        check(LeadChunks.direction(t)==dir && Math.abs(LeadChunks.nose(t)-nose)<1e-7,"wrong cab");
        // Match the independent terrain coordinate transform, including
        // negative chunk boundaries and the mirrored chainage on track two.
        var a=main.points().getFirst();
        var b=main.points().getLast();
        int dx=(int)Math.signum(b.x()-a.x()),dz=(int)Math.signum(b.z()-a.z());
        for(int d=-12;d<=128;d++){
            double local=nose+dir*d;
            int s=(int)Math.floor(lane==0?local:Earthworks.LENGTH-local);
            if(s<0 || s>=Earthworks.LENGTH)continue;
            int x=(int)Math.floor(a.x())+dx*s-15*lane*dz;
            int z=(int)Math.floor(a.z())+dz*s+15*lane*dx;
            check(tickets.held.contains(Tickets.key(x>>4,z>>4)),"centre gap");
            for(int u=-5;u<=5;u+=10)
                check(tickets.ready((x+u*dz)>>4,(z-u*dx)>>4),d<=36?"emergency gap":"advance gap");
        }
        steps++;
    }
    public static void main(String[] args){
        for(int yaw=0;yaw<360;yaw+=90){
            var main=Line.shuttle("A",-119.5,64,-327.5,yaw);
            for(int lane=0;lane<2;lane++){
                Service t=new Service(lane==0?main:main.opposite());
                Tickets tickets=new Tickets();
                LeadChunks lead=new LeadChunks(tickets);
                for(boolean reverse:new boolean[]{false,true})for(boolean second:new boolean[]{false,true}){
                    t.restore(reverse,t.pilot().durationTicks()/2,0,true,second);
                    check(t.speed()>349,"not at top speed");
                    tickets.warm(lead,t);
                    for(int tick=0;tick<200;tick++){
                        tickets.update(lead,t);
                        verify(main,lane,t,tickets);
                        t.tick(true);
                    }
                    t.restore(reverse,t.pilot().durationTicks(),12,true,second);
                    tickets.warm(lead,t);
                    double departing=LeadChunks.nose(t);
                    while(t.dwell()>0){
                        tickets.update(lead,t);
                        verify(main,lane,t,tickets);
                        t.tick(true);
                    }
                    check(Math.abs(departing-t.nose())<1e-6,"cab jumped at departure");
                    tickets.update(lead,t);
                    verify(main,lane,t,tickets);
                    if(second)turns++;
                }
                lead.clear();lead.clear();
                check(tickets.held.isEmpty()&&lead.count()==0,"leaked ticket");
            }
        }
        System.out.printf("LeadChunks PASS: %d steps, %d turnbacks, peak %d tickets per train%n",steps,turns,peak);
    }
}
