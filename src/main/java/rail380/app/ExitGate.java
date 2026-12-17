package rail380.app;

import rail380.app.Passenger.Place;

/** Ticket exchange occurs at this local sill, not when leaving a large station bounding box. */
public final class ExitGate {
    private ExitGate(){}
    public record Sill(double x,double y,double z,double width){
        public boolean near(Place foot){
            return Math.abs(foot.x()-x)<4&&Math.abs(foot.z()-z)<width+1
                &&foot.y()>=y-.23&&foot.y()<y+2.20;
        }
        public boolean exit(Place from,Place to){
            return Entrance.crosses(to,from,x,y,z,width);
        }
    }
    public static final Sill MAIN=new Sill(76,-4.39,20,3.9);
    public static Sill small(LocalStation.Layout l){
        return small(l.index(),l.anchor(LocalStation.Spot.SECURITY));
    }
    public static Sill small(int stationIndex,LocalStation.Point security){
        boolean underground=security.y()< -2;
        return new Sill(underground?53:security.x()+7,security.y(),underground?-10:-11.1,1.5);
    }
}
