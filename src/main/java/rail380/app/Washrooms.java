package rail380.app;

import java.util.List;
import static rail380.app.LocalStation.*;

/** Fixtures sit against the outer edges of the existing restrooms. The
 * branch's corridor and privacy returns are still geometry, not door tags.
 * This model adds no new footprint, ticket reader or persistent state. */
public final class Washrooms {
    private Washrooms(){}
    public enum Kind { BASIN, WC }
    /** center is the functional fixture reference. face points into the
     * actual usable side; approach can be reached by walking from the hall. */
    public record Fixture(Kind kind,Point center,Point approach,int nx,int nz){}
    private static Fixture at(Kind k,double x,double y,double z,int nx,int nz,double reach){
        return new Fixture(k,new Point(x,y,z),new Point(x+nx*reach,y,z+nz*reach),nx,nz);
    }
    private static List<Fixture> fixtures(Point label){
        final double y=label.y(),z=label.z();
        if(y>=0)return List.of(
            at(Kind.BASIN,17.16,y,z-.23,+1,0,.96),
            at(Kind.BASIN,23.37,y,z-.23,-1,0,.96),
            at(Kind.WC,18.54,y,z+2.42,0,-1,1.00),
            at(Kind.WC,23.15,y,z+2.42,0,-1,1.00));
        return List.of(
            at(Kind.BASIN,40.76,y,14.80,0,+1,1.02),
            at(Kind.BASIN,38.59,y,14.80,0,+1,1.02), // clear of the authored full-height shaft rib
            at(Kind.WC,38.53,y,17.56,0,-1,1.05));
    }
    public static List<Fixture> fixtures(Layout l){
        return l.anchor(Spot.TOILET)==null?List.of():fixtures(l.anchor(Spot.TOILET));
    }
    public record Tap(Fixture fixture,double distance,Point outlet){}
    public static Tap pick(Layout l,Passenger.Place body,double eye,double dx,double dy,double dz){
        double norm=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(body==null||!Double.isFinite(body.x())||!Double.isFinite(body.y())||!Double.isFinite(body.z())||
                !Double.isFinite(norm)||norm<1e-8||!Double.isFinite(eye)||
                eye-body.y()<.72||eye-body.y()>1.82)return null;
        dx/=norm;dy/=norm;dz/=norm;
        for(var f:fixtures(l))if(f.kind()==Kind.BASIN){
            var a=f.center();
            if(Math.abs(body.y()-a.y())>.19)continue;
            double ahead=(body.x()-a.x())*f.nx()+(body.z()-a.z())*f.nz();
            double lateral=-(body.x()-a.x())*f.nz()+(body.z()-a.z())*f.nx();
            double facing=dx*f.nx()+dz*f.nz();
            if(ahead<.49||ahead>1.72||Math.abs(lateral)>.61||facing>-.18)continue;
            double dist=(-.020-ahead)/facing;
            if(dist>2.40||Math.abs(eye+dist*dy-a.y()-1.096)>.101||
                    Math.abs(lateral+dist*(-dx*f.nz()+dz*f.nx()))>.106)continue;
            var out=new Point(a.x()-.046*f.nx(),a.y()+1.057,a.z()-.046*f.nz());
            if(!StationInteriors.obstructed(l,body.x(),eye,body.z(),dx,dy,dz,dist))return new Tap(f,dist,out);
        }
        return null;
    }
    private static final int PORCELAIN=0xF0EDE4,BOWL=0xD9DEDA,DARK=0x485959,POLISHED=0x9EAFB1;
    private record Tile(int frame,int panel,int glazed,int cool){}
    private static Tile theme(Builder b){
        return switch(b.terrain){
            case PLAIN -> new Tile(0x6F5142,0xD9BA9F,0xE1D0B6,0x789390);
            case HILLS -> new Tile(0x5E5758,0xCAB4A5,0xE6D9C9,0x8B9B96);
            case WATER -> new Tile(0x356667,0xBED0CB,0xDDE8E2,0x588E91);
            case FOREST -> new Tile(0x575D42,0xB8BE9F,0xD9E1CB,0x698470);
        };
    }
    /* Oriented fixture coordinates: +a faces approach, +s to that direction's left. */
    private static void box(Builder b,Fixture f,double a,double y,double s,double A,double Y,double S,
                            int color,boolean hit,Part part){
        var p=f.center();
        double x0=p.x()+a*f.nx()-s*f.nz(),z0=p.z()+a*f.nz()+s*f.nx();
        double x1=p.x()+A*f.nx()-S*f.nz(),z1=p.z()+A*f.nz()+S*f.nx();
        b.box(Math.min(x0,x1),p.y()+y,Math.min(z0,z1),Math.max(x0,x1),p.y()+Y,Math.max(z0,z1),color,hit,part);
    }
    private static void piece(Builder b,Fixture f,double a,double y,double s,double A,double Y,double S,int c,boolean hit){
        box(b,f,a,y,s,A,Y,S,c,hit,Part.FURNITURE);
    }
    private static void basin(Builder b,Fixture f,Tile t){
        // Half-glazed splashback, floating cabinet and recessed ceramic bowl.
        piece(b,f,-.259,.39,-.412,.204,.813,.412,t.frame,true);
        piece(b,f,.205,.424,-.387,.224,.779,.387,t.panel,false);
        piece(b,f,.224,.711,-.100,.250,.731,.100,POLISHED,false);
        piece(b,f,-.278,.812,-.444,.233,.879,.444,PORCELAIN,true);
        piece(b,f,-.274,.879,-.441,.222,.941,-.312,PORCELAIN,true);
        piece(b,f,-.274,.879,.312,.222,.941,.441,PORCELAIN,true);
        piece(b,f,-.274,.879,-.312,-.160,.941,.312,PORCELAIN,true);
        piece(b,f,.139,.879,-.312,.222,.941,.312,PORCELAIN,true);
        piece(b,f,-.152,.880,-.307,.133,.890,.307,BOWL,false);
        piece(b,f,-.075,.891,-.042,.008,.898,.041,POLISHED,false);
        piece(b,f,-.204,.943,-.040,-.131,1.101,.041,POLISHED,false);
        piece(b,f,-.173,1.098,-.042,-.031,1.134,.042,POLISHED,false);
        piece(b,f,-.070,1.069,-.041,-.027,1.105,.041,POLISHED,false);
        piece(b,f,-.261,.945,-.430,-.234,1.742,.430,t.glazed,false);
        piece(b,f,-.233,1.326,-.365,-.225,1.719,.365,t.cool,false);
        piece(b,f,-.224,1.343,-.358,-.213,1.703,.358,0x94ABA9,false);
        box(b,f,-.177,1.743,-.398,-.082,1.777,.398,0xF6E6B6,false,Part.LIGHT);
    }
    private static void loo(Builder b,Fixture f,Tile t){
        // Floor-contact plinth, narrowed trap bend, seat rim and cistern.
        piece(b,f,-.192,.001,-.183,.185,.112,.183,BOWL,true);
        piece(b,f,-.168,.112,-.174,.136,.291,.174,PORCELAIN,true);
        piece(b,f,-.229,.291,-.294,.331,.393,.294,PORCELAIN,true);
        piece(b,f,-.150,.393,-.290,.280,.441,-.205,0xE9E5D9,true);
        piece(b,f,-.150,.393,.205,.280,.441,.290,0xE9E5D9,true);
        piece(b,f,.277,.394,-.199,.338,.441,.199,0xE9E5D9,true);
        piece(b,f,-.228,.394,-.198,-.151,.441,.198,0xE9E5D9,true);
        piece(b,f,-.145,.394,-.201,.272,.404,.201,t.cool,false);
        piece(b,f,-.365,.391,-.299,-.184,.828,.299,PORCELAIN,true);
        piece(b,f,-.369,.826,-.305,-.176,.865,.305,BOWL,true);
        piece(b,f,-.228,.864,-.054,-.179,.881,.055,POLISHED,false);
        piece(b,f,-.343,.878,-.232,-.306,1.216,.232,t.glazed,false);
    }
    static void fit(Builder b){
        Point p=b.anchors.get(Spot.TOILET);if(p==null)return;
        Tile t=theme(b);
        for(var fixture:fixtures(p)){
            if(fixture.kind()==Kind.BASIN)basin(b,fixture,t);
            else loo(b,fixture,t);
        }
        if(p.y()<0){
            // The low-ceiling room also serves as a two-ended connection.
            // Its private niche is shallow and does not invade the central
            // pedestrian width. Isolate it from the direct entry sightline.
            b.box(38.91,p.y(),17.094,39.019,p.y()+1.94,18.081,t.frame,true,Part.SCREEN);
            b.box(38.889,p.y()+1.91,17.085,39.035,p.y()+2.025,18.09,t.glazed,false,Part.MARKING);
        }
    }
}
