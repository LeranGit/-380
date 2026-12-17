package rail380.server;

import java.util.*;
import net.minecraft.*;
import rail380.app.*;
import rail380.app.LocalStation.Point;

/** Temporary station staff, never converted from native villagers. Each shift
 * exists only while a real, unmounted visitor is in the same loaded station.
 * A small optional story rides the normal ticket and arrival state machine. */
final class StationCrew {
    private enum Role { TICKETS, HOST, ARCHIVE, PLATFORM, FAR_PLATFORM, SECURITY, CHECK_1, CHECK_2, EXIT;
        DutyRoster.Post post(){return switch(this){
            case SECURITY->DutyRoster.Post.SECURITY;case CHECK_1->DutyRoster.Post.CHECK_1;
            case CHECK_2->DutyRoster.Post.CHECK_2;case EXIT->DutyRoster.Post.EXIT;
            default->null;
        };}
    }
    private record Desk(int station,Role role){}
    private final Map<Desk,Worker> staff=new HashMap<>();
    private final Booking booking;
    private Fleet line;
    private final Map<Desk,List<Point>> places=new HashMap<>();
    StationCrew(Booking booking){this.booking=booking;booking.staff(this::react);}

    private void react(class_3222 p,int st,FareGates.Lane lane,DutyRoster.Signal signal){
        var role=switch(DutyRoster.post(lane)){
            case SECURITY->Role.SECURITY;case CHECK_1->Role.CHECK_1;case CHECK_2->Role.CHECK_2;case EXIT->Role.EXIT;
        };
        var n=staff.get(new Desk(st,role));
        if(n!=null&&n.usable()&&n.method_5858(p)<21*21)n.signal(p,signal,lane.z());
    }

    private final class Worker extends class_1646 {
        final Desk desk;
        private int gesture;
        private float look;
        private final double homeX,homeY,homeZ,cos,sin;
        private final Point where;
        private double step;
        private DutyRoster.Signal action;
        private void prop(String id){
            method_5946(class_1304.field_6173,0f);
            method_5673(class_1304.field_6173,new class_1799(class_7923.field_41178.method_10223(
                class_2960.method_60655("minecraft",id))));
        }
        private void signal(class_3222 p,DutyRoster.Signal s,double lane){
            if(action==s&&gesture>8)return;
            look=(float)Math.toDegrees(Math.atan2(method_23317()-p.method_23317(),p.method_23321()-method_23321()));
            step=Math.clamp(lane-where.z(),-.36,.36);
            if(method_37908() instanceof class_3218 level){
                if(!footClear(level,homeX-sin*step,homeZ+cos*step))step=-step;
            }
            action=s;gesture=40;
            prop(switch(s){
                case ALARM,HOLD->"redstone";
                case SCREENED->"clock";
                case TICKET_OK->"paper";
                case EXITED->"written_book";
            });
        }
        private boolean footClear(class_3218 world,double x,double z){
            var body=new class_238(x-.30,homeY,z-.30,x+.30,homeY+1.95,z+.30);
            return Platform.passable(world,x,homeY,z)&&world.method_18026(body)&&
                Platform.shapes(false,body,List.of()).isEmpty();
        }
        private void foot(double d){
            // Aligned with the gate bank, not across the approach. A new
            // world block can stop the gesture without moving the player.
            double x=homeX-sin*d,z=homeZ+cos*d,dx=x-method_23317(),dz=z-method_23321();
            double len=Math.hypot(dx,dz);
            if(len<.001||!(method_37908() instanceof class_3218 world))return;
            double scale=Math.min(1,.093/len);
            dx*=scale;dz*=scale;
            if(footClear(world,method_23317()+dx,method_23321()+dz))
                method_5784(class_1313.field_6308,new class_243(dx,0,dz));
        }
        boolean usable(){return line!=null&&staff.get(desk)==this&&method_5805();}
        private boolean canServe(class_1657 user){
            return usable()&&user instanceof class_3222 p&&p.method_51469()==method_37908()&&p.method_5805()&&!p.method_7325()
                &&p.method_5854()==null&&!Harmony.travelling(p)&&p.method_5858(this)<20.25
                &&p.method_6057(this)
                &&(desk.role().post()==null||publicSight(p,this))
                &&booking.station(p)==desk.station();
        }
        private void locker(class_3222 p){
            var bag=p.method_7274();
            p.method_17355(new class_3908(){
                @Override public class_2561 method_5476(){return class_2561.method_43470("个人行李寄存 · 末影箱");}
                @Override public class_1703 createMenu(int sync,class_1661 inv,class_1657 user){
                    if(user!=p||!canServe(user))return null;
                    bag.method_7661(null);
                    return new class_1707(class_3917.field_17326,sync,inv,bag,3){
                        @Override public boolean method_7597(class_1657 who){return who==p&&canServe(who);}
                    };
                }
            });
        }
        private void endJourney(class_3222 p){
            if(!p.method_6047().method_7960()){deskNote(p,"请把主手留空再办理。");return;}
            boolean[] canOffer={false};
            String reply=booking.prepareEnd(p,false,()->canOffer[0]=true);
            if(!canOffer[0]){deskNote(p,reply);return;}
            int expected=booking.target(p);
            int until=field_6012+300;
            p.method_17355(new class_3908(){
                @Override public class_2561 method_5476(){return class_2561.method_43470("提前结束本程（不退费）");}
                @Override public class_1703 createMenu(int sync,class_1661 inv,class_1657 user){
                    if(user!=p||!canServe(user))return null;
                    var pane=new class_1277(27);
                    pane.method_5447(11,card("barrier","取消 · 保留车票"));
                    pane.method_5447(13,card("paper","票面终点："+line.route.name(expected)+" · 仍须自己走出闸机"));
                    pane.method_5447(15,card("lime_dye","确认提前结束 · 不退费"));
                    return new class_1707(class_3917.field_17326,sync,inv,pane,3){
                        private boolean used;
                        @Override public boolean method_7597(class_1657 who){
                            return who==p&&!used&&field_6012<=until&&canServe(who)
                                &&Booking.paid(p)&&booking.target(p)==expected;
                        }
                        @Override public void method_7593(int slot,int button,class_1713 kind,class_1657 who){
                            if(who!=p||p.field_7512!=this||!method_7597(who)
                                ||button!=0||kind!=class_1713.field_7790||slot!=11&&slot!=15)return;
                            // Display inventory is never handed to the player.
                            // A left-click on the explicit green button is a
                            // different packet than holding Use on the NPC.
                            used=true;
                            if(slot==15)deskNote(p,booking.prepareEnd(p,true));
                            p.method_7346();
                        }
                    };
                }
            });
        }
        private class_1799 card(String icon,String caption){
            var stack=new class_1799(class_7923.field_41178.method_10223(class_2960.method_60655("minecraft",icon)));
            stack.method_57379(class_9334.field_49631,class_2561.method_43470(caption));
            return stack;
        }
        private void greet(class_3222 p){
            float face=(float)Math.toDegrees(Math.atan2(method_23317()-p.method_23317(),
                p.method_23321()-method_23321()));
            look=face;gesture=32;action=null;step=0;
            // Vanilla villager rendering shows the object between the hands.
            // This display copy is never awarded, persisted or dropped.
            String prop=switch(desk.role()){
                case TICKETS->"paper";
                case HOST->"writable_book";
                case ARCHIVE->"book";
                case PLATFORM,FAR_PLATFORM,CHECK_1,CHECK_2->"name_tag";
                case SECURITY->"ender_chest";
                case EXIT->"book";
            };
            prop(prop);
        }
        @Override public void method_5773(){
            super.method_5773();
            if(gesture<=0){
                if(desk.role().post()!=null)foot(0);
                return;
            }
            if(action!=null){
                int t=40-gesture--;
                foot(t<23?step:0);
                method_36456(look);method_5847(look);
                boolean deny=action==DutyRoster.Signal.ALARM||action==DutyRoster.Signal.HOLD;
                float tilt=deny?0f:(float)(Math.sin(Math.PI*t/40)*22);
                method_36457(tilt);
                if(deny)method_5847(look+(float)(Math.sin(t*.55)*17));
                if(t==6||t==14&&!deny)method_6104(class_1268.field_5808);
                if(gesture==0){action=null;method_5673(class_1304.field_6173,class_1799.field_8037);method_36457(0);}
                return;
            }
            int t=32-gesture--;
            // Inspect the document, make the acknowledgement, then look back
            // to the visitor. Platform staff nod twice while stamping.
            boolean stamp=desk.role()==Role.PLATFORM||desk.role()==Role.FAR_PLATFORM;
            double read=Math.clamp(Math.min(t,(24-t))/6.0,0,1);
            double nod=stamp&&t<20?Math.pow(Math.sin(t*Math.PI/10),2):0;
            float tilt=(float)(read*(stamp?13:25)+nod*15);
            method_36457(tilt);method_36456(look);method_5847(look);
            if(stamp&&(t==5||t==15))method_6104(class_1268.field_5808);
            if(gesture==0){method_5673(class_1304.field_6173,class_1799.field_8037);method_36457(0);}
        }
        Worker(class_3218 world,Desk desk,Point where,double x,double y,double z,float yaw,float axis){
            super(class_1299.field_6077,world);
            this.desk=desk;this.where=where;
            homeX=x;homeY=y;homeZ=z;
            cos=Math.cos(Math.toRadians(axis));sin=Math.sin(Math.toRadians(axis));
            method_5808(x,y,z,yaw,0);
            method_5636(yaw);method_5847(yaw);
            method_5977(true);method_5875(true);method_5684(true);method_5803(true);
            method_7195(method_7231().method_16921(switch(desk.role()){
                case TICKETS,ARCHIVE -> class_3852.field_17060;
                case HOST -> class_3852.field_17054;
                case PLATFORM,FAR_PLATFORM,CHECK_1,CHECK_2 -> class_3852.field_17064;
                case SECURITY,EXIT -> class_3852.field_17054;
            }));
            method_5665(class_2561.method_43470(title(desk)));
            method_5880(false);
        }
        @Override public boolean method_5662(class_2487 nbt){return false;}
        @Override public boolean method_5786(class_2487 nbt){return false;}
        @Override public boolean method_5810(){return false;}
        @Override public boolean method_5860(class_1297 vehicle){return false;}
        @Override public boolean method_5822(boolean vehicles){return false;}
        @Override public class_1269 method_5992(class_1657 user,class_1268 hand){
            if(hand==class_1268.field_5808&&user instanceof class_3222 p&&canServe(p)){
                greet(p);method_6104(hand);
                switch(desk.role()){
                    case SECURITY->locker(p);
                    case EXIT->endJourney(p);
                    default->speak(p,desk);
                }
            }
            return class_1269.field_5812;
        }
    }
    static boolean publicSight(class_1657 p,class_1646 actor){
        var eye=new class_243(p.method_23317(),p.method_23320(),p.method_23321());
        // The usual blocks-only check cannot see our station's virtual
        // pillars. Require visibility of the villager, not just its UUID.
        for(double y:new double[]{1.15,1.54,1.78}){
            var dest=new class_243(actor.method_23317(),actor.method_23318()+y,actor.method_23321());
            if(clearDutyRay(eye,dest))return true;
        }
        return false;
    }
    static boolean clearDutyRay(class_243 eye,class_243 dest){
        var near=new class_238(eye,dest).method_1014(.032);
        for(var block:Platform.shapes(false,near,List.of()))
            if(block.method_1092(eye,dest,class_2338.field_10980)!=null)return false;
        return true;
    }
    private String title(Desk d){
        int s=d.station();
        return switch(d.role()){
            case TICKETS -> "售票员 · 小禾";
            case HOST -> "值班站长 · 许师傅";
            case ARCHIVE -> "地方志采编 · 小桐";
            case PLATFORM -> "一站台 · 江师傅";
            case FAR_PLATFORM -> "二站台 · 江师傅";
            case SECURITY -> "安检与行李寄存 · 小闻";
            case CHECK_1 -> "一站台检票 · 小乔";
            case CHECK_2 -> "二站台检票 · 小岑";
            case EXIT -> "出站服务 · 梅师傅";
        };
    }
    private static Point point(Circuit c,Desk d){
        int s=d.station();
        if(Circuit.main(s))return switch(d.role()){
            case TICKETS -> new Point(75.3,1.11,-2.13);
            case HOST -> new Point(64,1.11,3.4);
            case ARCHIVE -> new Point(76,1.11,2.14);
            case PLATFORM -> new Point(5,1.11,8.2);
            case FAR_PLATFORM -> new Point(-20,1.11,-8.2);
            default->throw new IllegalArgumentException("duty posts use their own lanes");
        };
        var l=c.layout(s);
        var ticket=l.anchor(LocalStation.Spot.TICKET);
        var a=l.anchor(d.role()==Role.FAR_PLATFORM?LocalStation.Spot.PLATFORM_1:LocalStation.Spot.PLATFORM_0);
        return switch(d.role()){
            case TICKETS -> new Point(ticket.x(),ticket.y(),ticket.z()+1.3);
            case HOST -> l.rooms().isEmpty()?l.anchor(LocalStation.Spot.SERVICE_DESK):StationInteriors.staff(l,0);
            case ARCHIVE -> l.rooms().size()<2?l.anchor(LocalStation.Spot.WAITING):StationInteriors.staff(l,1);
            case PLATFORM,FAR_PLATFORM -> new Point(a.x(),a.y(),a.z()+2.42);
            default->throw new IllegalArgumentException("duty posts use their own lanes");
        };
    }
    private String room(int s,int i){
        if(Circuit.main(s))return i==0?"安检后值班台":"售票厅东侧";
        var rooms=line.route.layout(s).rooms();
        return rooms.size()>i?rooms.get(i).use():"候车厅";
    }
    private static final String[] NOTE={
        "最早的站名牌背面，有一行没擦干净的粉笔字","有人把一颗星描在旧车票的背面",
        "桃树下的长椅，是从一辆退役列车搬来的","城洞拱顶的砖上还留着修桥人的名字",
        "船工把第一趟火车的时刻刻在了船桨上","旧水位尺最深处，画着一扇亮灯的窗",
        "云散开时，从塔上能同时望见来车和去车","守花人留着一本写满开花日期的站历",
        "书页里夹着一张盖错日子的站台票","收场的锣声曾是末班车的发车信号",
        "谷仓墙上刻的不是年份，是丰收时多开的班次","一张旧时刻表上，所有列车都在这里画了一圈",
        "老码头的缆绳，编成了站厅里的绳结","有人问，天井里的月亮会不会也坐车",
        "第一本借出的书，坐了一整圈才还回来","池边的莲灯，每盏对应一名老站员",
        "一包茶种沿着山势，从坡底种到了站前","红岩里的一道浅色石纹，正好像一条铁路",
        "窑工把车窗的蓝调进了釉里","湖岸的雁群飞过，旧站钟恰好报时",
        "一局棋下到末班车，次日两人仍来续弈","观景廊的第一张合照，是四代人的背影",
        "曲线那头不是终点，旧站牌上写着再会"
    };
    private static final String POST="h380.post.",STAMP="h380.imprint.",VOLUME="h380.vault.";
    private String volume(int index){return VOLUME+index;}
    private boolean sealed(class_3222 p,int side){return p.method_5752().contains(STAMP+side);}
    private static class_9262<class_2561> page(String text){return class_9262.method_57137(class_2561.method_43470(text));}
    private class_1799 issue(class_3222 p,Mail m){
        String from=line.route.name(m.from()),to=line.route.name(m.to());
        var pages=new ArrayList<class_9262<class_2561>>();
        pages.add(page("环线小记\n\n第 "+(m.to()+1)+" 辑 · "+to+"\n\n来稿站 / "+from+"\n采编 / 小桐\n\n"+NOTE[m.from()]+"。"));
        pages.add(page("回信 / "+to+"\n\n"+NOTE[m.to()]+"。\n\n"+(m.from()==m.to()?"绕行一周，又回故乡。":"你带来一页，我回赠一页。")));
        for(int i=0;i<2;i++)if(sealed(p,i))pages.add(page("值乘附页 · "+(i+1)+" 站台\n\n"+from+" · 江师傅\n\n"
                +(i==0?"从舒城东出站，铁道向外舒展。回到二站台时，窗外的站名还和离开时一样。":"从安庆西向外走，铁道沿大弯折回。认准一站台，就知道已经转回来了。")));
        var copy=new class_1799(class_1802.field_8360,1);
        copy.method_57379(class_9334.field_49606,new class_9302(class_9262.method_57137("环线小记 · "+to),"小桐",0,pages,true));
        return copy;
    }
    private String shelf(class_3222 p){
        var names=new ArrayList<String>();
        for(int i=0;i<Circuit.STOPS;i++)if(p.method_5752().contains(volume(i)))names.add(line.route.name(i));
        return "地方志已收录 "+names.size()+"/23"+(names.isEmpty()?"":" · "+String.join("、",names))+"。";
    }
    private void publish(class_3222 p,Mail m){
        String edition=volume(m.to());
        boolean first=!p.method_5752().contains(edition);
        boolean print=first&&!p.method_5715();
        if(first&&!p.method_5780(edition)){tell(p,"地方志登记失败，稿件仍在。");return;}
        if(print&&!p.method_31548().method_7394(issue(p,m))){
            p.method_5738(edition);
            tell(p,"背包已满，先空一格再来领书。也可空手潜行右键将书捐入馆藏。");return;
        }
        forget(p);
        tell(p,"小桐："+(print?"新书已经放进背包，拿在手中右键可读。":first?"谢谢捐赠，本辑已归入馆藏。":"本辑已入藏，补录来信，不重复发书。")+" "+shelf(p));
    }

    private String mark(int source,int target,boolean delivered){
        return POST+Long.toUnsignedString(line.route.seed,36)+"."+source+"."+target+"."+(delivered?1:0);
    }
    private record Mail(int from,int to,boolean arrived){}
    private Mail mail(class_3222 p){
        String prefix=POST+Long.toUnsignedString(line.route.seed,36)+".";
        for(String q:p.method_5752())if(q.startsWith(prefix)){
            String[] a=q.substring(prefix.length()).split("[.]");
            if(a.length!=3||!a[0].matches("[0-9]{1,2}")||!a[1].matches("[0-9]{1,2}")||!a[2].matches("[01]"))continue;
            int f=Integer.parseInt(a[0]),t=Integer.parseInt(a[1]);
            if(f<Circuit.STOPS&&t<Circuit.STOPS)return new Mail(f,t,a[2].equals("1"));
        }
        return null;
    }
    static void forget(class_3222 p){
        for(String tag:List.copyOf(p.method_5752()))if(tag.startsWith(POST)||tag.startsWith(STAMP))p.method_5738(tag);
    }
    void arrived(class_3222 p,int st){
        if(line==null)return;
        var m=mail(p);if(m==null||m.arrived()||m.to()!=st)return;
        // A visit by command is not a rail arrival.
        if(p.method_5780(mark(m.from(),st,true))){
            p.method_5738(mark(m.from(),st,false));
            tell(p,"车票背面的字显出来了。下车后到 "+room(st,1)+" 找小桐；首次右键领书，空手潜行右键捐入馆藏。");
        }
    }
    private void tell(class_3222 p,String text){p.method_7353(class_2561.method_43470("§6环线小记 §f· "+text),false);}
    private void deskNote(class_3222 p,String text){
        p.method_7353(class_2561.method_43470("§b站务服务 §f· "+text),false);
    }
    private String direction(class_3222 p,Desk desk){
        var a=line.route.site(desk.station());var spot=point(line.route,desk);
        double r=Math.toRadians(a.yaw());
        return "（约 "+Math.round(a.x()+Math.cos(r)*spot.x()-Math.sin(r)*spot.z())+" "
                +Math.round(a.y()+spot.y())+" "+Math.round(a.z()+Math.sin(r)*spot.x()+Math.cos(r)*spot.z())+"）";
    }
    String journal(class_3222 p){
        int s=booking.station(p);var m=mail(p);
        if(m==null)return shelf(p)+"先买票，过检后到 "+room(s,0)+direction(p,new Desk(s,Role.HOST))+" 找许师傅领取旅途小记。";
        if(m.arrived())return line.route.name(m.to())+" · "+room(m.to(),1)+direction(p,new Desk(m.to(),Role.ARCHIVE))+" 找小桐交稿。首次右键领书，空手潜行右键则捐入馆藏。";
        int side=booking.advice(p,line.train(0));
        String extra=sealed(p,0)||sealed(p,1)?"站台附页已盖章。":m.from()==s?"可到 "+(side+1)+" 站台"+direction(p,new Desk(s,side==0?Role.PLATFORM:Role.FAR_PLATFORM))+" 找江师傅盖章。":"";
        return extra+"乘车到 "+line.route.name(m.to())+" 后交稿。/h380 story cancel 放弃，不影响车票。";
    }
    private void speak(class_3222 p,Desk d){
        int s=d.station();
        var mail=mail(p);
        switch(d.role()){
            case TICKETS->{
                if(!Booking.paid(p))booking.show(p,line.train(0),false,false);
                else tell(p,booking.ticket(p,false)+" · "+journal(p));
            }
            case HOST->{
                if(mail!=null){tell(p,journal(p));return;}
                if(!Booking.passed(p)){tell(p,journal(p));return;}
                int to=booking.target(p);forget(p);
                if(p.method_5780(mark(s,to,false)))
                    tell(p,"许师傅：地方志缺一页。"+NOTE[s]+"。替我把这段故事带去 "+line.route.name(to)+"，交给小桐吧。附页可找站台员盖章，/h380 story 查位置。");
                else tell(p,"本次无法登记，车票未改变。");
            }
            case ARCHIVE->{
                if(mail!=null&&mail.arrived()&&mail.to()==s){
                    tell(p,"小桐：记下了！「"+NOTE[mail.from()]+"。」翻到我们这页，接下去是「"+NOTE[s]+"。」");
                    publish(p,mail);
                }else tell(p,"小桐："+NOTE[s]+"。"+journal(p));
            }
            case CHECK_1,CHECK_2->{
                if(!Booking.paid(p))deskNote(p,"未购票。请在安检前的售票台买票。");
                else if(!Booking.passed(p))deskNote(p,"还未过安检。需要寄存时右键安检员，再从安检门通行。");
                else if(Booking.checkedIn(p))deskNote(p,"本站已检票。到 "+(booking.advice(p,line.train(0))+1)+" 站台，车门绿灯时步行登车。");
                else deskNote(p,"本班在 "+(booking.advice(p,line.train(0))+1)+" 站台。请步行过正确的检票闸；工作人员不能代闸机验票。");
            }
            case SECURITY,EXIT->{}
            case PLATFORM,FAR_PLATFORM->{
                int side=d.role()==Role.PLATFORM?0:1;
                if(mail!=null&&!mail.arrived()&&mail.from()==s&&Booking.checkedIn(p)&&booking.lane(p)==side
                        &&booking.target(p)==mail.to()&&!sealed(p,0)&&!sealed(p,1)&&p.method_5780(STAMP+side)){
                    tell(p,"江师傅盖上站台章，成书会多出一页值乘见闻。");
                }
                int id=line.next(s,side),eta=(line.eta(s,side)+19)/20;
                String when=!line.running()?"暂停发车":line.held(id)?"调度等候中":"预计 "+eta/60+" 分 "+eta%60+" 秒后发车";
                tell(p,"江师傅："+Circuit.number(id)+" · "+(side+1)+" 站台 · "+when+"。"
                    +(Booking.checkedIn(p)?"绿灯时从车门上车；到站可自行走出。":"请先过安检和检票闸，验票后再来。"));
            }
        }
    }
    void tick(class_3218 world,Fleet current,List<class_3222> players){
        if(current==null){clear();return;}
        line=current;
        Set<Desk> needed=new HashSet<>();
        for(var p:players){
            if(p.method_51469()!=world||p.method_7325()||!p.method_5805()||p.method_5854()!=null)continue;
            int s=booking.station(p);var a=current.route.site(s);
            var v=Passenger.local(a,p.method_23317(),p.method_23318(),p.method_23321());
            if(Math.abs(v.x())>160||Math.abs(v.z())>150||Math.abs(v.y())>56)continue;
            double yaw=Math.toRadians(a.yaw()),cos=Math.cos(yaw),sin=Math.sin(yaw);
            for(var role:Role.values()){
                var desk=new Desk(s,role);
                if(needed.contains(desk))continue;
                var candidates=places.computeIfAbsent(desk,d->role.post()==null?List.of(point(current.route,d)):
                    DutyRoster.candidates(DutyRoster.lanes(current.route,s),role.post()));
                var existing=staff.get(desk);
                if(existing!=null&&existing.method_5805()&&near(v,existing.where)
                    &&Platform.passable(world,existing.method_23317(),existing.homeY,existing.method_23321())){
                    needed.add(desk);
                    if(existing.method_5858(p)<36){
                        float lookAt=(float)Math.toDegrees(Math.atan2(existing.method_23317()-p.method_23317(),p.method_23321()-existing.method_23321()));
                        existing.method_36456(lookAt);existing.method_5636(lookAt);existing.method_5847(lookAt);
                    }
                    continue;
                }
                for(var mark:candidates){
                    if(!near(v,mark))continue;
                    double x=a.x()+cos*mark.x()-sin*mark.z(),z=a.z()+sin*mark.x()+cos*mark.z(),y=a.y()+mark.y()+.002;
                    if(!Platform.passable(world,x,y,z))continue;
                    var tall=new class_238(x-.30,y,z-.30,x+.30,y+1.95,z+.30);
                    if(!world.method_18026(tall)||!Platform.shapes(false,tall,List.of()).isEmpty())continue;
                    if(existing!=null){existing.method_31472();staff.remove(desk);}
                    float angle=(float)a.yaw()+(role==Role.HOST?180:role==Role.ARCHIVE?0:90);
                    var n=new Worker(world,desk,mark,x,y,z,angle,(float)a.yaw());
                    if(world.method_8649(n)){staff.put(desk,n);needed.add(desk);}
                    break;
                }
            }
        }
        staff.entrySet().removeIf(entry->{
            if(needed.contains(entry.getKey()))return false;
            entry.getValue().method_31472();return true;
        });
    }
    private boolean near(Passenger.Place p,Point at){return Math.hypot(p.x()-at.x(),p.z()-at.z())<=55&&Math.abs(p.y()-at.y())<=20;}
    void open(Fleet fleet){clear();line=fleet;}
    void clear(){for(var n:staff.values())n.method_31472();staff.clear();places.clear();line=null;}
}
