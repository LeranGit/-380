package rail380.test;

import rail380.app.LocalStation;
import static rail380.app.LocalStation.*;

/** Distinguishes a tower with operable stairs and a caisson with a real
 * skylight from empty facade paint or a solid lid painted as sky. */
public final class MonumentDetailsTest {
    private static void require(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args){
        int opening=0,canopy=0;
        for(Terrain t:Terrain.values()){
            var gate=LocalStation.build(3,t);
            require(gate.walk(Walk.PUBLIC_GALLERY).stream().anyMatch(p->p.x()>88&&p.y()>9.19&&p.z()>15),"gate platform not on walking route "+t);
            require(gate.boxes().stream().filter(b->b.part()==Part.STAIR&&b.x0()>91&&b.y1()>1.4&&b.z0()>8).count()==21,"gate stair not complete "+t);
            require(gate.boxes().stream().anyMatch(b->b.part()==Part.ROOF&&b.x0()>75&&b.y1()>28.95),"gate's upper roof missing "+t);
            var hall=LocalStation.build(8,t);
            for(double x=-16;x<=16;x+=.47)for(double z=-16;z<=16;z+=.49){
                double radius=Math.max(Math.max(Math.abs(x),Math.abs(z)),(Math.abs(x)+Math.abs(z))/1.48);
                if(radius<4.2){
                    require(!roofAbove(hall,66.05+x,-5.85+z,9.0),"caisson's real sky is covered "+x+","+z);
                    opening++;
                }else if(radius>6.1&&radius<17.35){
                    require(roofAbove(hall,66.05+x,-5.85+z,12.0),"roof has a gap at "+x+","+z);
                    canopy++;
                }
            }
        }
        System.out.println("MonumentDetails: "+opening+" skylight and "+canopy+" covered roof rays; all four terrains and all 21 gate risers.");
    }
    private static boolean roofAbove(Layout l,double x,double z,double y){
        for(Box b:l.boxes())if(b.part()==Part.ROOF&&b.y1()>y&&x>b.x0()&&x<b.x1()&&z>b.z0()&&z<b.z1())return true;
        return false;
    }
}
