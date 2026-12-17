package rail380.server;

import net.minecraft.*;

/** Transport by a moving floor, not by armour stand or teleport. The station
 * mesh and stock body are an exterior approximation. Once the authorised
 * traveller is on the floor, the interior mesh supplies its own constraint.
 * No world blocks or neighbours are excluded from vanilla collision. */
public final class DeckMotion {
    private DeckMotion(){}
    private static final ThreadLocal<class_1297> stepping=new ThreadLocal<>();
    public static boolean active(class_1297 e){return e!=null&&stepping.get()==e;}
    static boolean clear(class_3222 p,double x,double y,double z){
        var d=new class_243(x-p.method_23317(),y-p.method_23318(),z-p.method_23321());
        if(!Double.isFinite(d.field_1352+d.field_1351+d.field_1350)||d.method_1027()>6.5*6.5)return false;
        if(stepping.get()!=null)throw new IllegalStateException("Nested floor check");
        stepping.set(p);
        try{
            var box=p.method_5829();var w=p.method_37908();
            var others=w.method_20743(p,box.method_18804(d));
            var resolved=class_1297.method_20736(p,d,box,w,others);
            return Math.abs(d.field_1352-resolved.field_1352)<1e-5
                &&Math.abs(d.field_1351-resolved.field_1351)<1e-5
                &&Math.abs(d.field_1350-resolved.field_1350)<1e-5;
        }finally{stepping.remove();}
    }
    static boolean move(class_3222 p,double x,double y,double z){
        var d=new class_243(x-p.method_23317(),y-p.method_23318(),z-p.method_23321());
        if(!Double.isFinite(d.field_1352+d.field_1351+d.field_1350)||d.method_1027()>6.5*6.5)return false;
        if(stepping.get()!=null)throw new IllegalStateException("Nested floor movement");
        stepping.set(p);
        try{
            p.method_18800(0,0,0);
            // Entity.move resolves swept collisions against the live world.
            p.method_5784(class_1313.field_6308,d);
        }finally{stepping.remove();}
        p.field_6017=0;
        p.method_24830(true);
        // The floor travelled after the normal network tick. Publish this real,
        // collision-resolved position as the movement origin before the next input.
        p.field_13987.method_14372();
        return Math.abs(p.method_23317()-x)<.004&&Math.abs(p.method_23318()-y)<.004&&Math.abs(p.method_23321()-z)<.004;
    }
}

