package rail380.client;

import java.util.ArrayList;
import rail380.app.LocalStation;
import rail380.app.Terminal;
import rail380.client.SurfaceUnion.Rect;

/** Count a shared face once, not as stacked tinted panes. Do not merge
 * physically separated glass, and do not use this mesh for collision. */
final class ViewGlass {
    interface Drawing{void face(int direction,double p,Rect r,int color);}
    private record Pane(double x,double y,double z,double X,double Y,double Z,int dir,double mid,Rect rect,int color,int range){
        boolean within(double a,double b,double c){
            double u=a-Math.clamp(a,x,X),v=b-Math.clamp(b,y,Y),w=c-Math.clamp(c,z,Z);
            return u*u+v*v+w*w<=range*range;
        }
    }
    private static int axis(double x,double y,double z){
        return y<Math.min(x,z)?1:x<z?0:2;
    }
    private static Pane make(double x,double y,double z,double X,double Y,double Z,int axis,double mid,int color,int range){
        Rect r=switch(axis){case 0->new Rect(z,y,Z,Y);case 1->new Rect(x,z,X,Z);default->new Rect(x,y,X,Y);};
        return new Pane(x,y,z,X,Y,Z,axis,mid,r,color,range);
    }
    ViewGlass(Terminal.Part[] parts){
        panes=new Pane[parts.length];
        for(int i=0;i<panes.length;i++){
            var b=parts[i];int a=axis(b.X()-b.x(),b.Y()-b.y(),b.Z()-b.z());
            // The legacy asset uses floats; take its actual authored/rendered plane.
            double m=switch(a){case 0->(b.x()+b.X())*.5;case 1->(b.y()+b.Y())*.5;default->(b.z()+b.Z())*.5;};
            int opacity=(b.rgb()&Terminal.VIEW)!=0?0x2d:0x66;
            panes[i]=make(b.x(),b.y(),b.z(),b.X(),b.Y(),b.Z(),a,m,opacity<<24|(b.rgb()&0xffffff),b.range());
        }
        trim=index(panes);live=new boolean[panes.length];
    }
    ViewGlass(LocalStation.Layout layout){
        var list=new ArrayList<Pane>();
        for(var b:layout.boxes())if(b.part()==LocalStation.Part.GLASS){
            int a=axis(b.x1()-b.x0(),b.y1()-b.y0(),b.z1()-b.z0());
            double m=switch(a){case 0->(b.x0()+b.x1())*.5;case 1->(b.y0()+b.y1())*.5;default->(b.z0()+b.z1())*.5;};
            list.add(make(b.x0(),b.y0(),b.z0(),b.x1(),b.y1(),b.z1(),a,m,0x5c000000|(b.rgb()&0xffffff),167));
        }
        panes=list.toArray(Pane[]::new);trim=index(panes);live=new boolean[panes.length];
    }
    private static PlanarCuts index(Pane[] panes){
        var list=new ArrayList<PlanarCuts.Face>(panes.length);
        for(int i=0;i<panes.length;i++){var p=panes[i];list.add(new PlanarCuts.Face(i,i,p.dir,p.mid,p.rect));}
        return new PlanarCuts(panes.length,list);
    }
    private final Pane[] panes;
    private final PlanarCuts trim;
    private final boolean[] live;
    int pairs(){return trim.pairs;}
    void draw(Drawing output,double x,double y,double z){
        for(int i=0;i<panes.length;i++)live[i]=panes[i].within(x,y,z);
        for(int i=0;i<panes.length;i++)if(live[i]){
            var b=panes[i];
            double eye=b.dir==0?x:b.dir==1?y:z;
            // View the same plane from either direction with its proper winding.
            int side=2*b.dir+(eye>=b.mid?1:0);
            var slices=trim.visible(i,b.rect,live);
            if(slices==null)output.face(side,b.mid,b.rect,b.color);
            else for(Rect r:slices)output.face(side,b.mid,r,b.color);
        }
    }
}
