package rail380.client;

import java.util.*;
import rail380.app.Terminal;
import rail380.app.Terminal.Part;
import rail380.client.SurfaceUnion.Rect;

/** The visible station shell. Collision and station asset selection are not
 * functions of this display cache. A frustum-excluded trim cannot cut out
 * its visible neighbour in a different geometry sector. */
final class TerminalSkin {
    final Terminal terminal;
    final ViewGlass glass;
    final Part[] solids;
    private final Map<Part,Integer> index=new IdentityHashMap<>();
    private final PlanarCuts trim;
    private final boolean[] live;
    private final Rect[] faces;
    final int[] visible;
    int count;
    TerminalSkin(Terminal terminal){
        this.terminal=terminal;
        glass=new ViewGlass(terminal.glazing);
        solids=Arrays.stream(terminal.sectors).flatMap(s->Arrays.stream(s.pieces())).toArray(Part[]::new);
        live=new boolean[solids.length];
        visible=new int[solids.length];
        faces=new Rect[6*solids.length];
        var graph=new ArrayList<PlanarCuts.Face>(faces.length);
        for(int i=0;i<solids.length;i++){
            Part p=solids[i];index.put(p,i);
            for(int side=0;side<6;side++){
                int key=i*6+side;
                faces[key]=region(p,side);
                graph.add(new PlanarCuts.Face(key,i,side,plane(p,side),faces[key]));
            }
        }
        trim=new PlanarCuts(faces.length,graph);
    }
    void clear(){for(int i=0;i<count;i++)live[visible[i]]=false;count=0;}
    void accept(Part p){int id=index.get(p);live[id]=true;visible[count++]=id;}
    Rect rect(int i,int side){return faces[i*6+side];}
    Rect[] fragments(int i,int side,Rect face){return trim.visible(i*6+side,face,live);}
    int pairs(){return trim.pairs;}
    static Rect region(Part p,int side){
        return switch(side/2){
            case 0->new Rect(p.z(),p.y(),p.Z(),p.Y());
            case 1->new Rect(p.x(),p.z(),p.X(),p.Z());
            default->new Rect(p.x(),p.y(),p.X(),p.Y());
        };
    }
    static double plane(Part p,int side){
        return switch(side){case 0->p.x();case 1->p.X();case 2->p.y();case 3->p.Y();case 4->p.z();default->p.Z();};
    }
}
