package rail380.test;

import rail380.app.*;

/** Unit contract, separate from the same doors in real Minecraft entity
 * movement and the private ticket-store GameTest. */
public final class ExitLeafTest {
    private static void need(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void main(String[] args){
        int e=0,ordinary=0;
        for(int i=0;i<Circuit.STOPS;i++){
            var lanes=Circuit.main(i)?FareGates.main(i/Circuit.MID):FareGates.branch(LocalStation.build(i,LocalStation.Terrain.PLAIN));
            for(var g:lanes){
                double at=g.x();
                if(g.kind()==FareGates.Kind.EXIT){
                    for(double thickness:new double[]{.275,.30,.415}){
                        double contact=at+FareGates.LEAF_HALF_THICKNESS+Math.max(thickness,.30);
                        need(!g.outsideExit(at-5,thickness),"outgoing walk never locked");
                        need(!g.outsideExit(at,thickness),"straddled threshold not locked");
                        need(!g.outsideExit(contact-.008,thickness),"must leave a safe leaf gap before body-clear margin");
                        need(g.outsideExit(contact-.001,thickness),"numerical solver must not open when leaning at leaf");
                        need(g.outsideExit(contact,thickness),"contact from the street is still outside");
                        need(g.outsideExit(contact+.002,thickness),"street-side arm");
                    }
                    need(g.height()>1.30&&g.height()<2.0,"physical visible exit security wing scale");
                    double ext=g.extension(0),prior=ext;
                    need(g.radius()-ext<.05,"closed seam clearance");
                    for(int phase=1;phase<=FareGates.TRAVEL;phase++){
                        double have=g.extension(phase);
                        need(have>=0&&have<prior,"monotone same-phase leaf");
                        prior=have;
                    }
                    need(prior==0,"complete retract");
                    e++;
                }else{
                    need(!g.outsideExit(at+10,.30),"exit rule must not leak into existing gates");
                    ordinary++;
                }
            }
        }
        need(e==35&&ordinary>=60,"expected 23 stations covered");
        System.out.printf("Exit leaf PASS: %d exits, own-body straddle, 7 synchronized phases, %d separate existing readers.%n",e,ordinary);
    }
}
