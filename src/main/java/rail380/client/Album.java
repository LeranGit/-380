package rail380.client;

import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import rail380.app.Circuit;
import rail380.app.StationPrint;

/** The card never creates a screen, grabs focus, sends a command or reserves
 * a key. It exists only as long as its owner chooses to look at it. */
final class Album {
    private static final class_2960 IMAGES=class_2960.method_60655("harmony380","textures/station_plates.png");
    private final StationPrint state=new StationPrint();
    void register(){HudRenderCallback.EVENT.register((g,partial)->paint(class_310.method_1551(),g));}
    void clear(){state.clear();}
    private static boolean ready(class_310 c){
        var p=c.field_1724;
        return p!=null&&c.field_1687!=null&&c.field_1755==null&&!c.field_1690.field_1842&&!c.method_1493()
            &&p.method_5805()&&!p.method_7325()&&p.method_5854()==null&&!Cab.onFloor(p)&&p.method_24828();
    }
    void tick(class_310 c,Circuit loop){
        if(!ready(c)||loop==null){clear();return;}
        var p=c.field_1724;
        state.tick(loop,p.method_23317(),p.method_23318(),p.method_23321(),true,p.method_5715());
    }
    private void paint(class_310 c,class_332 g){
        if(!ready(c))return;
        var card=state.card();
        int x=9,y=10;
        if(card==null){
            if(state.glint()){
                // A four-point gleam with an unobtrusive prompt, off the HUD centre.
                g.method_25294(x,y,x+53,y+15,0xba13262a);
                g.method_25294(x+3,y+7,x+12,y+8,0xffffd485);
                g.method_25294(x+7,y+3,x+8,y+12,0xffffd485);
                g.method_51433(c.field_1772,"潜行拾景",x+15,y+3,0xffffedc5,false);
            }
            return;
        }
        String heading=card.station()+"   /   "+card.title();
        int middle=x+96;
        int right=middle+Math.max(107,Math.max(c.field_1772.method_1727(heading),c.field_1772.method_1727(card.line())))+12;
        if(right>g.method_51421()-4||g.method_51443()<y+65)return;
        g.method_25294(x+2,y+2,right+2,y+64,0x780e2122);
        g.method_25294(x,y,right,y+62,0xfff9eaca);
        g.method_25294(x,y,x+3,y+62,0xffb4472e);
        g.method_25294(x+6,y+5,x+88,y+57,0xff5b674f);
        g.method_25293(IMAGES,x+7,y+6,80,50,(card.plate()%4)*256,(card.plate()/4)*160,256,160,1024,1024);
        for(int n=3;n<61;n+=4)g.method_25294(right-6,y+n,right-5,y+n+2,0xffb1a686);
        g.method_51433(c.field_1772,"沿途拾景   "+(card.number()<10?"0":"")+card.number(),middle,y+8,0xffa23b23,false);
        g.method_25294(middle,y+21,right-10,y+22,0xffceaf75);
        g.method_51433(c.field_1772,heading,middle,y+27,0xff143b39,false);
        g.method_51433(c.field_1772,card.line(),middle,y+43,0xff755439,false);
    }
}
