package rail380.client;

import rail380.app.LocalStation.Box;
import rail380.app.LocalStation.Layout;
import rail380.app.LocalStation.Part;
import java.util.*;

/** Subtract only the overlapping part of a coplanar, co-oriented surface.
 * Never edit a collision box or move a plane towards the camera. All calculations
 * use local coordinates, before float conversion. Material patches retain their
 * UV phase and per-vertex day/night lighting after clipping. */
final class SurfaceUnion {
    record Rect(double l,double b,double r,double t) {
        double area(){return (r-l)*(t-b);}
        Rect intersect(Rect other){
            double L=Math.max(l,other.l),B=Math.max(b,other.b),R=Math.min(r,other.r),T=Math.min(t,other.t);
            return R-L>1e-8 && T-B>1e-8 ? new Rect(L,B,R,T) : null;
        }
        void subtract(Rect cut,List<Rect> out){
            Rect q=intersect(cut);
            if(q==null){out.add(this);return;}
            if(q.l>l+1e-8)out.add(new Rect(l,b,q.l,t));
            if(q.r<r-1e-8)out.add(new Rect(q.r,b,r,t));
            if(q.b>b+1e-8)out.add(new Rect(q.l,b,q.r,q.b));
            if(q.t<t-1e-8)out.add(new Rect(q.l,q.t,q.r,t));
        }
    }
    private record Item(int index,Rect rect,int priority){}
    private final Map<Integer,List<Rect>> cuts=new HashMap<>();
    private final BitSet retained=new BitSet();
    private static int detail(Part part){
        return switch(part){
            case MARKING,SIGN,SCREEN,CHECKPOINT->3;
            case LIGHT,RAILING,FURNITURE->2;
            default->1;
        };
    }
    private static boolean wins(Item a,Item b){
        if(a.priority()!=b.priority())return a.priority()>b.priority();
        int compare=Double.compare(a.rect.area(),b.rect.area());
        return compare==0?a.index>b.index:compare<0;
    }
    boolean keep(int i){return retained.get(i);}
    SurfaceUnion(Layout layout){
        var boxes=layout.boxes();
        for(int side=0;side<6;side++){
            int axis=side/2;
            Map<Long,List<Item>> planes=new HashMap<>();
            for(int i=0;i<boxes.size();i++){
                Box b=boxes.get(i);
                if(b.part()==Part.GLASS)continue;
                double p=switch(side){case 0->b.x0();case 1->b.x1();case 2->b.y0();case 3->b.y1();case 4->b.z0();default->b.z1();};
                Rect r=switch(axis){
                    case 0->new Rect(b.z0(),b.y0(),b.z1(),b.y1());
                    case 1->new Rect(b.x0(),b.z0(),b.x1(),b.z1());
                    default->new Rect(b.x0(),b.y0(),b.x1(),b.y1());
                };
                planes.computeIfAbsent(Math.round(p*1e7),k->new ArrayList<>()).add(new Item(i,r,detail(b.part())));
            }
            for(var plane:planes.values()){
                if(plane.size()<2)continue;
                plane.sort(Comparator.comparingDouble(a->a.rect.l));
                for(int i=0;i<plane.size()-1;i++){
                    Item a=plane.get(i);
                    for(int j=i+1;j<plane.size();j++){
                        Item b=plane.get(j);
                        if(b.rect.l>=a.rect.r-1e-8)break;
                        Rect both=a.rect.intersect(b.rect);
                        if(both==null)continue;
                        Item removed=wins(a,b)?b:a;
                        cuts.computeIfAbsent(removed.index*6+side,k->new ArrayList<>()).add(both);
                        // Do not leave holes at the detail LOD boundary.
                        retained.set(a.index); retained.set(b.index);
                    }
                }
            }
        }
    }
    /** Coordinates returned in tile units, i.e. u in [0,n] and v in [0,m].
     * Null cell: untouched. Empty array: fully occluded. */
    Rect[][] tiles(int key,double x,double y,double z,double du,double dv,int n,int m){
        List<Rect> list=cuts.get(key);if(list==null)return null;
        int axis=key%6/2;
        double u=axis==0?z:x,v=axis==1?z:y;
        Rect[][] changed=new Rect[n*m][];
        for(Rect d:list){
            double a=(d.l-u)/du*n,b=(d.b-v)/dv*m,c=(d.r-u)/du*n,e=(d.t-v)/dv*m;
            Rect q=new Rect(Math.min(a,c),Math.min(b,e),Math.max(a,c),Math.max(b,e));
            for(int j=Math.max(0,(int)Math.floor(q.b));j<Math.min(m,Math.ceil(q.t));j++)
                for(int i=Math.max(0,(int)Math.floor(q.l));i<Math.min(n,Math.ceil(q.r));i++){
                    int index=i+n*j;Rect[] old=changed[index];
                    if(old!=null&&old.length==0)continue;
                    var next=new ArrayList<Rect>(4);
                    if(old==null)new Rect(i,j,i+1,j+1).subtract(q,next);
                    else for(Rect r:old)r.subtract(q,next);
                    changed[index]=next.toArray(Rect[]::new);
                }
        }
        return changed;
    }
}
