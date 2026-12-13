// Player collision in the moving reference frame of each rendered car.
// The native 0-width rideable remains responsible for verified passengers.
import { trainShapes } from './train-shapes.js';

import { sweep } from './station-collision.js';
const R=.3;
const {geometry,models}=trainShapes,cache=new Map();
const bodies=geometry.map(q=>{
    const b=q.map(n=>n/1000);
    // Let a standing player clear the sensor and door header at the joint.
    if(b[1]>=2.84&&b[1]<2.94&&Math.abs(b[2])>8.2&&Math.abs(b[2])<8.55&&b[0]<.46&&b[3]>-.46)
        b[1]=Math.min(b[4],2.94);
    return b;
});
function body(kind,j){
    const id=kind+j;
    if(cache.has(id))return cache.get(id);
    const m=models[kind],n=8-j;
    const indices=[...m.body,...m['coach_number_'+n],...m[n>=5?'water_back':'wash_back'],
        ...(m[n>=2&&n<=4?'water_front':'wash_front']||[])];
    const bins=Array.from({length:28},()=>[]);
    for(const index of indices){
        const b=bodies[index];
        for(let k=Math.floor(b[2]+13);k<=Math.floor(b[5]+13);k++)bins[k].push(b);
    }
    cache.set(id,bins);return bins;
}
const clamp=v=>Math.min(1,Math.max(0,v));
function shift(box,x,z){
    return [box[0]/1000+x,box[1]/1000,box[2]/1000+z,box[3]/1000+x,box[4]/1000,box[5]/1000+z];
}
// Same signs, plug stroke and pocket travel as the RP door bones.
function parts(car,out){
    const {kind,j,opening,front,back,tray}=car,m=models[kind];
    for(const d of [-1,1]){
        const inside=m['gang_'+(d<0?'back':'front')+'_panel'];
        if(!inside)continue;
        out.push(shift(inside,d*.94*(d<0?back:front),0));
        for(const side of [-1,1]){
            const t=clamp(opening*side);
            const leaf=m['leaf'+(d<0?'n':'p')+(side<0?'l':'r')];
            out.push(shift(leaf,side*.109*clamp(t/.16),d*1.272*clamp((t-.16)/.84)));
        }
    }
    // Hinge rotates through 84 degrees after the quarter-stroke latch.
    const b=m.tray_leaf,x=b[6]/1000,y=b[7]/1000,z=-b[8]/1000;
    const a=(6+84*clamp((tray-.25)/.75))*Math.PI/180;
    out.push([x-.171,y-.012,z-.247*Math.sin(a)-.012,x+.171,y+.247*Math.cos(a)+.012,z+.012]);
    out.push(shift(m.tray_latch,0,0));
}
const local=(p,o)=>[(p.x-o.x)*o.c+(p.z-o.z)*o.s,p.y-o.y,(p.z-o.z)*o.c-(p.x-o.x)*o.s];
const world=(p,o)=>({x:o.x+p[0]*o.c-p[2]*o.s,y:o.y+p[1],z:o.z+p[0]*o.s+p[2]*o.c});
const origin=(p,yaw)=>({...p,c:Math.cos(yaw*Math.PI/180),s:Math.sin(yaw*Math.PI/180)});

// Resolve the earliest hit of the swept player box, then slide along the
// remaining axes. Relative motion includes the train's own 4.86 m/tick.
export function constrain(car,from,to,height=1.8){
    const lo=Math.min(from[2],to[2])-R,hi=Math.max(from[2],to[2])+R;
    if(lo>12.8||hi< -12.8||Math.min(from[0],to[0])>2.2||Math.max(from[0],to[0])< -2.2||
        Math.min(from[1],to[1])>5.65||Math.max(from[1],to[1])+height<0)return;
    const bins=body(car.kind,car.j),list=[];
    const first=Math.max(0,Math.floor(lo+13));
    for(let k=first;k<=Math.min(27,Math.floor(hi+13));k++)
        for(const b of bins[k])if(k===first||Math.floor(b[2]+13)===k)list.push(b);
    parts(car,list);
    const min=Math.min(from[0],to[0])-R,max=Math.max(from[0],to[0])+R;
    const boxes=list.filter(b=>b[4]>b[1]&&b[0]<=max&&b[3]>=min&&b[2]<=hi&&b[5]>=lo);
    const {point,grounded}=sweep(from,to,boxes,height,true);
    if(point.some((v,i)=>Math.abs(v-to[i])>.0001))return {point,ground:grounded};

}

export class TrainCollision {
    constructor(){
        this.players=new WeakMap();
        this.origins=new WeakMap();
        this.sensors=[[],[]];
    }
    tick(players,cars,skip,shown,passages,seats){
        const free=new Set(players.filter(p=>!skip(p)&&p.getGameMode()!=='Spectator'));
        this.sensors=[[],[]];
        if(!free.size){this.players=new WeakMap();this.origins=new WeakMap();return;}
        const frames=[];
        for(const [key,e] of cars){
            if(!e?.isValid)continue;
            try{
                const j=key%8,lane=Math.floor(key/8),kind=e.typeId.slice(5);
                if(!models[kind])continue;
                const now=origin(e.location,e.getRotation().y),prev=this.origins.get(e)??now;
                this.origins.set(e,now);
                const gang=passages[lane],s=seats[lane];
                frames.push({j,lane,kind,now,prev,opening:shown.get(e)||0,
                    front:gang.opening(j<4?2*j-1:2*j),back:gang.opening(j<4?2*j:2*j-1),
                    tray:s?.index===j?(s.angle||0)/12:0});
            }catch{} // The entity's chunk can have unloaded since rendering.
        }
        for(const p of players){
            if(!free.has(p)){this.players.delete(p);continue;}
            const current=p.location,prior=this.players.get(p);
            const old=prior&&Math.hypot(current.x-prior.x,current.y-prior.y,current.z-prior.z)<12?prior:current;
            let target=current,ground=false;
            for(const car of frames){
                const {now,prev,j,lane}=car;
                if(Math.hypot(now.x-target.x,now.z-target.z)>27)continue;
                const here=local(target,now);
                if(Math.abs(here[0])<1.4&&here[1]>.9&&here[1]<2.4&&Math.abs(here[2])<=12.75)
                    this.sensors[lane].push((j+.5)*25.5+(j<4?-1:1)*here[2]);
                const was=local(old,prev);
                const motion=Math.hypot(now.x-prev.x,now.z-prev.z);
                // The only moving passenger slots are the ticketed rideables.
                // Clear a bystander from the swept path instead of carrying
                // them in a pocket between the closed doors or at the nose.
                if(motion>.001&&Math.abs(here[0])<2.01&&here[1]<3.59&&here[1]>-1.7&&
                    Math.min(here[2],was[2])<12.65&&Math.max(here[2],was[2])>-12.65){
                    const side=here[0]===0?(j<4?-1:1):Math.sign(here[0]);
                    const step=here[1]>=.85&&here[1]<1.2?1.13:here[1];
                    target=world([side*2.4,step,here[2]],now);
                    continue;
                }
                const hit=constrain(car,was,here,p.isSneaking?1.5:1.8);
                if(!hit)continue;
                target=world(hit.point,now);ground=ground||hit.ground;
            }
            if(target!==current){
                try{
                    if(p.tryTeleport(target,{checkForBlocks:true,keepVelocity:!ground})&&ground&&
                       p.inputInfo?.getButtonState?.('Jump')==='Pressed')p.applyImpulse({x:0,y:.42,z:0});
                }catch{} // A blocked correction must not interrupt either service.
            }
            this.players.set(p,{...p.location});
        }
    }
}
