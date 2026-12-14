package rail380.test;

import rail380.app.*;
import rail380.app.LocalStation.*;
import java.util.*;

public final class StationPrintTest {
    private static void need(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    public static void main(String[] args){
        int count=0;
        var state=new StationPrint();
        for(int yaw:new int[]{0,90,180,270})for(int profile=0;profile<4;profile++){
            byte[] land=new byte[Circuit.STOPS];Arrays.fill(land,(byte)profile);
            var loop=new Circuit(Line.shuttle("A",.75,70,35.5,yaw),7683123654L,land);
            var cards=new HashSet<Integer>();var texts=new HashSet<String>();
            for(int i=0;i<Circuit.STOPS;i++){
                var site=loop.site(i);
                if(Circuit.main(i)){
                    for(int j=0;j<50;j++)state.tick(loop,site.x(),site.y(),site.z(),true,j>=20);
                    need(state.card()==null&&!state.glint(),"main station intrusion");continue;
                }
                var l=loop.layout(i);
                Point p=l.walk(Walk.PUBLIC_GALLERY).getLast();
                double rad=Math.toRadians(site.yaw()),c=Math.cos(rad),s=Math.sin(rad);
                double x=site.x()+c*p.x()-s*p.z(),y=site.y()+p.y(),z=site.z()+s*p.x()+c*p.z();
                String where="station "+(i+1)+" at "+p;
                for(int j=0;j<45;j++)state.tick(loop,x,y,z,true,true);
                need(state.card()==null&&!state.glint(),"arrived crouching "+where);
                state.clear();
                for(int j=0;j<20;j++)state.tick(loop,x,y,z,true,false);
                need(state.card()==null&&state.glint(),"no hint "+where);
                for(int j=0;j<9;j++)state.tick(loop,x,y,z,true,true);
                need(state.card()==null,"early print "+where);
                state.tick(loop,x,y,z,true,true);
                var card=state.card();
                need(card!=null&&card.number()==i+1&&card.station().equals(loop.name(i))&&card.title().equals(l.design().title()),"card mismatch "+where);
                need(cards.add(card.plate())&&texts.add(card.line()),"duplicate "+where);
                for(int j=0;j<109;j++)state.tick(loop,x,y,z,true,true);
                need(state.card()!=null,"short read "+where);
                for(int j=0;j<35;j++)state.tick(loop,x,y,z,true,true);
                need(state.card()==null&&!state.glint(),"stale/repeated print "+where);
                state.tick(loop,x,y,z,true,false);
                for(int j=0;j<10;j++)state.tick(loop,x,y,z,true,true);
                need(state.card()!=null,"cannot revisit "+where);
                state.tick(loop,x,y,z,false,true);
                need(state.card()==null&&!state.glint(),"must close when UI opens, in transit or inactive "+where);
                for(int j=0;j<34;j++)state.tick(loop,x,y+.65,z,true,j>=20);
                need(state.card()==null&&!state.glint(),"different level "+where);
                for(int j=0;j<42;j++)state.tick(loop,x+(j%2)*.14,y,z,true,j>=24);
                need(state.card()==null&&!state.glint(),"walking intrusion "+where);
                for(Spot point:new Spot[]{Spot.SECURITY,Spot.TICKET,Spot.FORECOURT,Spot.ENTRY,Spot.WAITING,Spot.PLATFORM_0,Spot.PLATFORM_1}){
                    Point q=l.anchor(point);
                    for(int j=0;j<34;j++)state.tick(loop,site.x()+c*q.x()-s*q.z(),site.y()+q.y(),site.z()+s*q.x()+c*q.z(),true,j>=20);
                    need(state.card()==null&&!state.glint(),"service intrusion "+where+" "+point);
                }
                count++;
            }
            need(cards.size()==20&&cards.stream().allMatch(k->k>=0&&k<20),"atlas bounds");
        }
        System.out.println("StationPrint PASS: "+count+" reachable album landings; location, deliberate gesture, timeout, exclusion and dismissal");
    }
}
