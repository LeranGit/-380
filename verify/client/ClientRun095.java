package test;
import net.minecraft.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import java.nio.file.*;
import java.util.*;
import rail380.app.*;
import rail380.server.Harmony;
public class ClientRun095 implements ClientModInitializer{
 static class_2338 mark,shaftBlock; static int waited; static int moving;static boolean trace;
 static boolean start=false,done=false;static int n,wait,missing,after;
 static Deque<String> plan=new ArrayDeque<>();
 static java.lang.reflect.Field field(String name)throws Exception{var f=Harmony.class.getDeclaredField(name);f.setAccessible(true);return f;}
 static Fleet fleet()throws Exception{return (Fleet)field("fleet").get(field("active").get(null));}
 static LiftMotion.Frame lift(int id)throws Exception{
  var a=field("active").get(null);var l=field("lifts").get(a);
  var fs=l.getClass().getDeclaredField("cars");fs.setAccessible(true);
  Object q=((Object[])fs.get(l))[id];
  var m=q.getClass().getDeclaredMethod("frame");m.setAccessible(true);
  return (LiftMotion.Frame)m.invoke(q);
 }
 static String info(class_746 p)throws Exception{
  var f=fleet();String line="";if(f!=null){var idx=f.route.nearest(p.method_23317(),p.method_23321());var a=f.route.site(idx);
   line=String.format(Locale.ROOT," st=%d local=%.3f %.3f %.3f lane=%d,%d t=%d",idx+1,p.method_23317()-a.x(),p.method_23318()-a.y(),p.method_23321()-a.z(),f.calling(idx,0),f.calling(idx,1),f.clock(0));
   {for(int i=0;i<27;i++){var t=f.train(i);if(t.coach()!=0)line+=" coach="+t.coach()+" along="+t.along()+" side="+t.side()+" wait="+t.dwell();}}
  }
  return String.format(Locale.ROOT,"#%d p=%.3f %.3f %.3f yaw=%.1f riding=%s%s",n,p.method_23317(),p.method_23318(),p.method_23321(),p.method_36454(),p.method_5854()!=null,line);
 }
 static void key(class_310 c,String k){var o=c.field_1690;o.field_1894.method_23481(k.contains("W"));o.field_1881.method_23481(k.contains("S"));o.field_1913.method_23481(k.contains("A"));o.field_1849.method_23481(k.contains("D"));o.field_1904.method_23481(k.contains("R"));o.field_1903.method_23481(k.contains("J"));o.field_1832.method_23481(k.contains("H"));}
 public void onInitializeClient(){
  org.lwjgl.glfw.GLFW.glfwInitHint(0x00050003,0x00060005);
  ClientTickEvents.END_CLIENT_TICK.register(c->{try{if(!done)tick(c);}catch(Throwable t){t.printStackTrace();System.out.println("PROBE FAILED");done=true;c.method_1592();}});
 }
 static void tick(class_310 c)throws Exception{
  if(!start){
   if(!(c.field_1755 instanceof class_442)||c.method_18506()!=null)return;
   start=true;System.out.println("PROBE start");
   if(Files.exists(Path.of("saves/Trial/level.dat")))c.method_41735().method_57784("Trial",()->System.out.println("PROBE back"));
   else c.method_41735().method_41895("Trial",new class_1940("Trial",class_1934.field_9220,false,class_1267.field_5801,true,new class_1928(),class_7712.field_40260),new class_5285(380094L,false,false),r->r.method_30530(class_7924.field_41250).method_31140(class_5317.field_25054).method_45546(),c.field_1755);
   return;
  }
  if(after>0){if(--after==0){System.out.println("PROBE normal stop");done=true;c.method_1592();}return;}
  var p=c.field_1724;if(p==null||(c.field_1755!=null&&!c.field_1755.getClass().getName().equals("rail380.client.TicketScreen")&&!c.field_1755.getClass().getName().equals("rail380.client.SeatScreen"))||c.method_18506()!=null){if(++missing%160==0)System.out.println("PROBE loading "+c.field_1755);return;}
  ++n;if(n<20)return;
  if(n%20==0||trace)System.out.println("PROBE "+info(p)+" gate="+FareGates.view());
  if(Files.exists(Path.of("reset.plan"))){
   plan.clear();key(c,"");trace=false;wait=0;moving=0;
   plan.addAll(Files.readAllLines(Path.of("reset.plan")));Files.delete(Path.of("reset.plan"));
  }
  if(wait>0&&--wait>0)return;
  if(plan.isEmpty()){var q=Path.of("queue.txt");if(!Files.exists(q))return;plan.addAll(Files.readAllLines(q));Files.delete(q);}
  while(!plan.isEmpty()){
   var s=plan.removeFirst().strip();if(s.isEmpty()||s.startsWith(";"))continue;
   System.out.println("PROBE "+info(p)+" action="+s);
   var a=s.split(" ");
   switch(a[0]){
    case "tap" -> {
     if(c.field_1755==null)throw new IllegalStateException("screen missing");
     double u=Double.parseDouble(a[1]),v=Double.parseDouble(a[2]);
     System.out.println("MOUSE "+c.field_1755.getClass()+" "+u+" "+v+" hit="+c.field_1755.method_25402(u,v,0));
     if(c.field_1755!=null)c.field_1755.method_25406(u,v,0);wait=5;return;
    }
    case "front" -> {
     var t=fleet().train(0);
     if(a.length>2){
      var q=t.route.at(t.nose()-Double.parseDouble(a[2]));
      mark=new class_2338((int)Math.floor(q.x()),(int)Math.floor(q.y())+2,(int)Math.floor(q.z()));
     }
     c.method_1562().method_45730("setblock "+mark.method_10263()+" "+mark.method_10264()+" "+mark.method_10260()+" minecraft:"+a[1]);
     wait=7;return;
    }
    case "aisle" -> {
      Service t=fleet().train(0);
      if(!t.walking()){key(c,"");System.out.println("MISSING walker");moving=0;break;}
      double delta=Double.parseDouble(a[1])-t.along();
      if(Math.abs(delta)>.21){
          if(++moving>14){key(c,"");System.out.println("WALK BLOCKED "+s);plan.clear();moving=0;return;}
          p.method_36456((float)(t.route.car(t.seatS(false),17.5).yaw()+(delta>0?0:180)));p.method_36457(0);
          plan.addFirst(s);plan.addFirst("wait 6");plan.addFirst("key");
          plan.addFirst("wait "+Math.max(1,Math.round(Math.abs(delta)/.2806)));
          plan.addFirst("key W");wait=4;return;
      }
      moving=0;key(c,"");wait=6;return;
    }
    case "seatmap" -> {class_304.method_1420(class_3675.method_15985(86,0));wait=7;return;}
    case "seatlook" -> {
     var t=fleet().train(0);
     if(!t.walking()){System.out.println("SEATLOOK not walking");break;}
     int car=t.coach(),best=-1;
     double range=3.1,X=0,Z=0;
     for(int i=1;i<=Seating.rows(car)*5;i++)if(Seating.valid(car,i)){
      double x=Seating.side(car,i)-t.side(),z=Seating.along(car,i,t.reverse())-t.along();
      double d=Math.hypot(x,z);
      if(d<range){range=d;X=x;Z=z;best=i;}
     }
     if(best<0){System.out.println("SEATLOOK out of reach");break;}
     var where=t.route.car(t.seatS(false),17.5);
     p.method_36456((float)(where.yaw()+Math.toDegrees(Math.atan2(-X,Z))));
     p.method_36457((float)Math.toDegrees(Math.atan2(1.02,range)));
     System.out.println("SEATLOOK "+Seating.label(car,best)+" yaw="+p.method_36454()+" pitch="+p.method_36455());
     wait=5;return;
    }
    case "proof" -> {
     var server=c.method_1576();var id=p.method_5667();
     server.execute(()->{try{
       var f=fleet();var tr=f.train(0);String issue=((String[])field("reasons").get(field("active").get(null)))[0];
       String block=mark==null?"-":server.method_30002().method_8320(mark).toString();
       System.out.println("CLOCK "+a[1]+" t="+f.clock(0)+" state="+tr.state()+" held="+f.held(0)+" motion="+tr.motion()+" coach="+tr.coach()+" walking="+tr.walking()+" seat="+tr.seat()+" table="+tr.tableStep()+" side="+tr.side()+" along="+tr.along()+" marker="+block+" reason="+issue);
      }catch(Exception e){e.printStackTrace();}
      var real=server.method_3760().method_14602(id);if(real!=null)
      System.out.println("EVIDENCE "+a[1]+" tags="+real.method_5752()+" riding="+(real.method_5854()!=null)+" x="+real.method_23317()+" y="+real.method_23318()+" z="+real.method_23321());});
    }
    case "liftlook" -> {
     int id=Integer.parseInt(a[1]);var site=fleet().route.site(id/2*Circuit.MID);var fr=LiftMotion.view(id);
     double u,h,v=fr.z();
     switch(a[2]){
      case "hall2","hall3" -> {u=LiftMotion.LANDING_BUTTON_X;h=LiftMotion.storey(a[2].equals("hall2")?0:1)+LiftMotion.LANDING_BUTTON_Y;v+=LiftMotion.LANDING_BUTTON_Z;}
      case "cabin2","cabin3" -> {u=LiftMotion.CABIN_BUTTON_X;h=fr.height()+(a[2].equals("cabin2")?LiftMotion.BUTTON_2_Y:LiftMotion.BUTTON_3_Y);v+=LiftMotion.CABIN_BUTTON_Z;}
      default -> throw new IllegalArgumentException(s);
     }
     double theta=Math.toRadians(site.yaw()),co=Math.cos(theta),si=Math.sin(theta);
     double x=site.x()+co*u-si*v-p.method_23317(),y=site.y()+h-p.method_23320(),z=site.z()+si*u+co*v-p.method_23321();
     p.method_36456((float)Math.toDegrees(Math.atan2(-x,z)));p.method_36457((float)Math.toDegrees(Math.atan2(-y,Math.hypot(x,z))));
     wait=4;return;
    }
    case "liftwait" -> {
     int id=Integer.parseInt(a[1]),status=Integer.parseInt(a[2]), mm=Integer.parseInt(a[3]);
     var f=LiftMotion.view(id);
     if(f.state()!=status||mm>=0&&f.mm()!=mm){
      if(++waited>245){System.out.println("PROBE FAILED wait lift "+s+" last="+f);plan.clear();key(c,"");waited=0;return;}
      plan.addFirst(s);wait=1;return;
     }
     waited=0;
    }
    case "liftproof" -> {
     String name=a[1];int i=Integer.parseInt(a[2]);var owner=p.method_5667();var server=c.method_1576();
     var base=fleet().route.site(i/2*Circuit.MID);var coord=Passenger.local(base,p.method_23317(),p.method_23318(),p.method_23321());
     System.out.println("LIFT_CLIENT "+name+" "+LiftMotion.view(i)+" "+coord+" mount="+(p.method_5854()!=null));
     server.execute(()->{try{
      var me=server.method_3760().method_14602(owner);var fr=lift(i);
      var q=Passenger.local(base,me.method_23317(),me.method_23318(),me.method_23321());
      String blocker=shaftBlock==null?"-":server.method_30002().method_8320(shaftBlock).toString();
      System.out.println("LIFT_SERVER "+name+" "+fr+" "+q+" mount="+(me.method_5854()!=null)+" tags="+me.method_5752()+" marker="+blocker);
     }catch(Exception e){e.printStackTrace();}});
    }
    case "liftfixture" -> {
     var server=c.method_1576();
     int id=Integer.parseInt(a[1]);
     var where=fleet().route.site(id/2*Circuit.MID);
     double theta=Math.toRadians(where.yaw()),co=Math.cos(theta),si=Math.sin(theta), z=LiftMotion.side(id)+1.08,x=42.46;
     shaftBlock=new class_2338((int)Math.floor(where.x()+co*x-si*z),(int)Math.floor(where.y()+Double.parseDouble(a[2])),
         (int)Math.floor(where.z()+si*x+co*z));
     server.execute(()->{
       var w=server.method_30002();
       var block=class_7923.field_41175.method_10223(class_2960.method_60655("minecraft",a[3]));
       w.method_8652(shaftBlock,block.method_9564(),3);
       System.out.println("LIFT_FIXTURE "+shaftBlock+" "+w.method_8320(shaftBlock));
     });
     wait=3;return;
    }
    case "trace" -> trace=a[1].equals("on");
    case "hud" -> c.field_1690.field_1842=a[1].equals("off");
    case "foreye" -> {
     int st=Integer.parseInt(a[1])-1;var f=fleet();var pose=f.route.site(st);var l=f.route.layout(st);
     var origin=l.anchor(LocalStation.Spot.FORECOURT);var points=l.walk(LocalStation.Walk.ACCESS);var overview=a[2].equals("overview");
     double u=origin.x()+(overview?21:0),v=origin.z()+(overview?22:0),h=origin.y()+(overview?29:.006);
     var target=points.get(overview?Math.min(points.size()-1,points.size()/3):1);
     double dx=target.x()-u,dz=target.z()-v,dy=target.y()+.82-h;
     double phi=Math.toRadians(pose.yaw()),cs=Math.cos(phi),si=Math.sin(phi);
     var az=Math.toDegrees(Math.atan2(-dx*cs+dz*si,dx*si+dz*cs));
     var el=Math.toDegrees(Math.atan2(-dy,Math.hypot(dx,dz)));
     c.method_1562().method_45730("tp @s "+(pose.x()+u*cs-v*si)+" "+(pose.y()+h)+" "+(pose.z()+u*si+v*cs)+" "+az+" "+el);
     System.out.println("REAL PLAZA CAMERA "+(st+1)+" "+a[2]+" feet "+u+" "+h+" "+v+" target "+target);
    }
    case "trail" -> {
     int st=Integer.parseInt(a[1])-1;var l=fleet().route.layout(st);
     var path=l.walk(LocalStation.Walk.valueOf(a[2]));
     int start=a.length>3?Integer.parseInt(a[3]):0;
     System.out.println("REAL ENTER PATH "+(st+1)+" "+a[2]+" length "+path.size()+" from "+start);
     for(int i=path.size()-1;i>=start;i--){var q=path.get(i);plan.addFirst("walk "+(st+1)+" "+q.x()+" "+q.z());}
     return;
    }
    case "layout" -> {var l=fleet().route.layout(Integer.parseInt(a[1])-1);System.out.println("ROOMS "+l.rooms());System.out.println("ANCHORS "+l.anchors());}
    case "walk" -> {
     var where=fleet().route.site(Integer.parseInt(a[1])-1);
     double dx=where.x()+Double.parseDouble(a[2])-p.method_23317(),dz=where.z()+Double.parseDouble(a[3])-p.method_23321();
     if(Math.hypot(dx,dz)>.365){
      if(++moving>380){System.out.println("WALK BLOCKED "+s);key(c,"");plan.clear();moving=0;return;}
      p.method_36456((float)Math.toDegrees(Math.atan2(-dx,dz)));p.method_36457(0);key(c,"W");plan.addFirst(s);wait=1;return;
     }
     key(c,"");moving=0;wait=7;return;
    }
    case "sill" -> {
     int st=Integer.parseInt(a[1])-1;
     var circuit=fleet().route;
     var g=Circuit.main(st)?ExitGate.MAIN:ExitGate.small(circuit.layout(st));
     plan.addFirst("walk "+(st+1)+" "+(g.x()+Double.parseDouble(a[2]))+" "+g.z());
     return;
    }
    case "sec" -> {
     int st=Integer.parseInt(a[1])-1;
     var g=fleet().route.layout(st).anchor(LocalStation.Spot.SECURITY);
     plan.addFirst("walk "+a[1]+" "+(g.x()+Double.parseDouble(a[2]))+" "+g.z());
     return;
    }
    case "roomway" -> {
     int st=Integer.parseInt(a[1])-1,wing=Integer.parseInt(a[2]);
     var l=fleet().route.layout(st);var g=l.rooms().get(wing);
     plan.addFirst("fixture "+a[1]+" "+a[2]);
     for(var q:List.of(g.inside(),g.threshold()))plan.addFirst("walk "+a[1]+" "+q.x()+" "+q.z());
     return;
    }
    case "fixture" -> {
     int st=Integer.parseInt(a[1])-1;
     var layout=fleet().route.layout(st);
     var d=StationInteriors.devices(layout).get(Integer.parseInt(a[2]));
     var q=d.approach();
     plan.addFirst("key");plan.addFirst("wait 2");plan.addFirst("key R");plan.addFirst("wait 4");plan.addFirst("device "+a[1]+" "+a[2]);
     plan.addFirst("walk "+a[1]+" "+q.x()+" "+q.z());return;
    }
    case "device" -> {
     int st=Integer.parseInt(a[1])-1;
     var route=fleet().route;var at=route.site(st);var p1=StationInteriors.devices(route.layout(st)).get(Integer.parseInt(a[2])).center();
     double a0=Math.toRadians(at.yaw()),co=Math.cos(a0),si=Math.sin(a0);
     double dx=at.x()+p1.x()*co-p1.z()*si-p.method_23317(), dz=at.z()+p1.x()*si+p1.z()*co-p.method_23321(), dy=at.y()+p1.y()-p.method_23320();
     p.method_36456((float)Math.toDegrees(Math.atan2(-dx,dz)));p.method_36457((float)Math.toDegrees(Math.atan2(-dy,Math.hypot(dx,dz))));
     System.out.println("TARGET FIXTURE "+StationInteriors.devices(route.layout(st)).get(Integer.parseInt(a[2])).service().label());
    }
    case "nearstaff" -> {
     int st=Integer.parseInt(a[1])-1;
     var l=fleet().route.layout(st);
     var q=l.rooms().get(Integer.parseInt(a[2])).threshold();
     plan.addFirst("walk "+a[1]+" "+q.x()+" "+q.z());
     return;
    }
    case "aim" -> {
     boolean seen=false;
     for(var ent:c.field_1687.method_18112())if(ent instanceof class_1646&&ent.method_5477().getString().contains(a[1])){
       double dx=ent.method_23317()-p.method_23317(),dz=ent.method_23321()-p.method_23321(),dy=ent.method_23318()+1.15-p.method_23320();
       p.method_36456((float)Math.toDegrees(Math.atan2(-dx,dz)));p.method_36457((float)Math.toDegrees(Math.atan2(-dy,Math.hypot(dx,dz))));
       System.out.println("NPC in view "+ent.method_5477().getString()+" distance="+Math.sqrt(ent.method_5858(p)));seen=true;break;
     }
     if(!seen)System.out.println("MISSING NPC "+a[1]);wait=6;return;
    }
    case "use" -> {
     if(c.field_1765 instanceof class_3966 hit)System.out.println("HIT "+hit.method_17782().method_5477().getString());else System.out.println("HIT BLOCK "+c.field_1765);
     var use=class_310.class.getDeclaredMethod("method_1583");use.setAccessible(true);use.invoke(c);wait=10;return;
    }
    case "esc" -> c.method_1507(null);
    case "book" -> {
      int count=0;
      for(int j=0;j<p.method_31548().method_5439();j++){
       var it=p.method_31548().method_5438(j);if(!it.method_31574(class_1802.field_8360))continue;
       var content=it.method_57824(class_9334.field_49606);
       if(content!=null){count++;System.out.println("BOUND BOOK "+j+" "+content.method_57525(false).stream().map(class_2561::getString).toList());}
      }
      System.out.println("BOOK COUNT "+count);
    }
    case "hand" -> {int slot=Integer.parseInt(a[1]);p.method_31548().field_7545=slot;p.field_3944.method_52787(new class_2868(slot));wait=4;return;}
    case "when" -> { if(fleet().clock(0)<Integer.parseInt(a[1])) {plan.addFirst(s); wait=3; return;} }
    case "eye" -> {var where=fleet().route.site(Integer.parseInt(a[1])-1);c.method_1562().method_45730("tp @s "+(where.x()+Double.parseDouble(a[2]))+" "+(where.y()+Double.parseDouble(a[3]))+" "+(where.z()+Double.parseDouble(a[4]))+" "+a[5]+" "+a[6]);}
    case "wait" -> {wait=Integer.parseInt(a[1]);return;}
    case "key" -> key(c,a.length>1?a[1]:"");
    case "look" -> {p.method_36456(Float.parseFloat(a[1]));p.method_36457(Float.parseFloat(a[2]));}
    case "snap" -> {try(var pic=class_318.method_1663(c.method_1522())){pic.method_4314(Path.of(a[1]+".png"));}}
    case "quit" -> {key(c,"");c.field_1687.method_8525();c.method_18099();c.method_1507(new class_442());after=20;return;}
    default -> {if(s.startsWith("/"))c.method_1562().method_45730(s.substring(1));else throw new IllegalArgumentException(s);}
   }
  }
 }
}
