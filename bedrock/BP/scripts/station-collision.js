// Bedrock's entity meshes have no collision. Native blocks carry the main
// floors. These sweeps supply sub-block geometry, including moving leaves,
// without turning an entire pane of glass into a one-metre-thick wall.
import {stationShapes} from './station-shapes.js';

const code=new Uint8Array(128);
for(const [i,c] of [...'0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz-_'].entries())
    code[c.charCodeAt(0)]=i;
const word=(s,i)=>4096*code[s.charCodeAt(i)]+64*code[s.charCodeAt(i+1)]+code[s.charCodeAt(i+2)];
function box(s,i){
    return [(word(s,i)-50000)/1000,(word(s,i+3)-70000)/1000,(word(s,i+6)-120000)/1000,
        (word(s,i+9)-50000)/1000,(word(s,i+12)-70000)/1000,(word(s,i+15)-120000)/1000];
}
const parts={};
for(const [key,s] of Object.entries(stationShapes.parts)){
    const cubes=parts[key]=[];
    for(let i=0;i<s.length;i+=18)cubes.push(box(s,i));
}
const cells=new Map(),R=.30,SPACING=70000,END=SPACING+102;
const EPS=1e-7;
function cell(key){
    if(cells.has(key))return cells.get(key);
    const refs=stationShapes.grid[key]||'',boxes=[];
    for(let i=0;i<refs.length;i+=3)boxes.push(box(stationShapes.body,18*word(refs,i)));
    if(cells.size>=64)cells.delete(cells.keys().next().value);
    cells.set(key,boxes);
    return boxes;
}
function touches(b,x,y,z,X,Y,Z){
    return b[0]<X&&b[1]<Y&&b[2]<Z&&b[3]>x&&b[4]>y&&b[5]>z;
}
// Coordinates use the nearest station's track 1 centre. Track and door
// geometry has the same longitudinal phase as renderTwin in main.js.
export function boxesAlong(from,to,station,opening,lifts,alarm=false){
    const x=Math.min(from[0],to[0])-.38,X=Math.max(from[0],to[0])+.38;
    const z=Math.min(from[2],to[2])-.38,Z=Math.max(from[2],to[2])+.38;
    const y=Math.min(from[1],to[1])-.2,Y=Math.max(from[1],to[1])+2.5;
    const result=[];
    function emit(name,dx=0,dy=0,dz=0,sign=1){
        const a=sign===1?x-dx:dx-X,A=sign===1?X-dx:dx-x;
        const c=sign===1?z-dz:dz-Z,C=sign===1?Z-dz:dz-z;
        for(const b of parts[name]){
            if(!touches(b,a,y-dy,c,A,Y-dy,C))continue;
            result.push(sign===1?[dx+b[0],dy+b[1],dz+b[2],dx+b[3],dy+b[4],dz+b[5]]:
                [dx-b[3],dy+b[1],dz-b[5],dx-b[0],dy+b[4],dz-b[2]]);
        }
    }
    if(Z>=-113&&z<=113&&X>=-28&&x<=178){
        for(let i=Math.floor(x/8);i<=Math.floor(X/8);i++)
            for(let j=Math.floor(z/8);j<=Math.floor(Z/8);j++)
                for(const b of cell(i*256+j))if(touches(b,x,y,z,X,Y,Z))result.push(b);
        if(x<46&&X>40&&z<8&&Z> -8)for(const l of lifts){
            const side=l.side===1?'l':'r',rise=7.5*l.level;
            emit(side+'_cab',0,rise);
            for(const suffix of ['a','b']){
                const slide=(suffix==='a'?-.94:.94)*l.door;
                emit(side+'_leaf_'+suffix,0,rise,slide);
                emit(side+'_lower_'+suffix,0,0,l.level<.001?slide:0);
                emit(side+'_upper_'+suffix,0,0,l.level>.999?slide:0);
            }
        }
        if(alarm)emit('scan_alarm');
        for(let i=0;i<2;i++){
            const side=i===0?1:-1;
            if(Math.abs((x+X)/2-(-15*i+1.89*side))>(X-x)/2+.3)continue;
            emit('gate'+i+'L',0,0,-.749*side*opening[i]);
            emit('gate'+i+'R',0,0,.749*side*opening[i]);
        }
    }
    const origin=(station-1)*SPACING+END,lo=Math.max(0,Math.floor((z+origin-.03)/8));
    for(let k=lo;k*8<2*END&&k*8<=Z+origin+.03;k++){
        const mid=k*8+4-origin;
        const model=Math.abs(mid)>=108&&k%4===0?'pillar':'deck';
        for(let lane=0;lane<2;lane++){
            if(x>3-15*lane||X< -3-15*lane)continue;
            emit(model,-15*lane,0,mid,lane?-1:1);
        }
    }
    return result;
}

// Ray against the Minkowski expansion by the player's width and height.
// Using the entire displacement catches glass thinner than a single tick.
function firstHit(p,d,solids){
    let time=1,axis=-1,top=0;
    for(const b of solids){
        let enter=-Infinity,exit=Infinity,side=-1;
        for(let i=0;i<3;i++){
            const v=d[i];
            if(Math.abs(v)<EPS){
                if(p[i]<=b[i]+EPS||p[i]>=b[i+3]-EPS){exit=-Infinity;break;}
            }else{
                const a=(b[v>0?i:i+3]-p[i])/v,c=(b[v>0?i+3:i]-p[i])/v;
                if(a>enter){enter=a;side=i;}
                exit=Math.min(exit,c);
            }
        }
        if(side>=0&&exit>Math.max(0,enter)+EPS&&enter>=-EPS&&enter<time){
            time=Math.max(0,enter);axis=side;top=b[4];
        }
    }
    return {axis,time,top};
}
const nearFoot=(p,b)=>p[0]>b[0]+EPS&&p[0]<b[3]-EPS&&p[2]>b[2]+EPS&&p[2]<b[5]-EPS;
const supported=(p,boxes)=>boxes.some(b=>nearFoot(p,b)&&Math.abs(p[1]-b[4])<.05);
function inside(p,b){return nearFoot(p,b)&&p[1]>b[1]+EPS&&p[1]<b[4]-EPS;}
// A closing door can move onto a stationary player without a movement event.
// Find the shortest path clear of the entire overlapping set (not each
// pane in turn), preferring the floor when resting on a thin surface.
function release(p,solids){
    if(!solids.some(b=>inside(p,b)))return;
    let best=1.3,move;
    for(const i of [1,0,2])for(const dir of [1,-1]){
        const q=p.slice();
        for(let pass=0;pass<8;pass++){
            let face=q[i];
            for(const b of solids)if(inside(q,b))
                face=dir>0?Math.max(face,b[i+3]):Math.min(face,b[i]);
            if(face===q[i]){
                const dist=Math.abs(q[i]-p[i]);
                if(dist<best){best=dist;move=[i,q[i]];}
                break;
            }
            if(Math.abs(face-p[i])>best)break;
            q[i]=face;
        }
    }
    if(move)p[move[0]]=move[1];
}
export function sweep(from,to,boxes,height=1.8,step=true){
    const solids=boxes.map(b=>[b[0]-R,b[1]-height,b[2]-R,b[3]+R,b[4],b[5]+R]);
    const p=from.slice(),d=to.map((v,i)=>v-from[i]);
    release(p,solids);
    let grounded=supported(p,solids);
    for(let pass=0;pass<12&&d.some(v=>Math.abs(v)>EPS);pass++){
        const hit=firstHit(p,d,solids);
        for(let i=0;i<3;i++){p[i]+=d[i]*hit.time;d[i]*=1-hit.time;}
        if(hit.axis<0)break;
        if(hit.axis===1&&d[1]<0)grounded=true;
        const rise=hit.top-p[1];
        if(step&&grounded&&hit.axis!==1&&rise>EPS&&rise<=.601&&hit.top-from[1]<=.601&&
                firstHit(p,[0,rise,0],solids).axis===-1){
            p[1]=hit.top;
            d[1]=Math.max(d[1]-rise,0);
        }else d[hit.axis]=0;
    }
    return {point:p,grounded:supported(p,solids)};
}
function belt([x,y,z]){
    const d=Math.abs(z),outside=Math.abs(x-89.4)<=.48;
    if(!outside&&Math.abs(x-54.3)>.41)return 0;
    const [from,to,base,top,n,a,b]=outside?[29.5,40.5,-4.39,1.11,22,28.65,41.95]:
        [17.5,32.5,1.11,8.61,38,16.45,34.2];
    if(d<a||d>=b)return 0;
    const at=(d+.3-from)*n/(to-from),rise=(top-base)/n;
    const k=Math.max(0,Math.min(n,Math.round((y-base)/rise)));
    if(Math.abs(y-base-k*rise)>.075||(k&&at<k-1.1)||(k<n&&at>k+.1))return 0;
    return Math.sign(z)*.07;
}
export class StationCollision {
    constructor(){
        this.players=new Map();
        this.line=null;
    }
    tick(line,players,skip,doors,lifts,alarm,jump){
        if(this.line!==line){this.players.clear();this.line=line;}
        const seen=new Set(),a=line.yaw*Math.PI/180,c=Math.round(Math.cos(a)),s=Math.round(Math.sin(a));
        for(const p of players){
            if(skip(p)||!p.isValid||p.getGameMode()==='Spectator')continue;
            const v=p.location,x=v.x-line.x,z=v.z-line.z;
            const along=z*c-x*s,u=x*c+z*s;
            const st=Math.round(along/SPACING)+1,k=along-(st-1)*SPACING;
            if(st<0||st>2||Math.abs(along)>END+12||v.y>line.y+42||v.y<line.y-55||
                    (Math.abs(k)>125?(u< -27||u>12):(u< -37||u>190)))continue;
            const here=[u,v.y-line.y-7,k],last=this.players.get(p.id);
            seen.add(p.id);
            const old=last&&last.st===st&&Math.hypot(...here.map((v,i)=>v-last.pos[i]))<12;
            const from=old?last.pos.slice():here.slice(),to=here.slice();
            const heights=lifts.map(l=>1.112+l.level*7.5);
            if(old)for(const [i,l] of lifts.entries()){
                if(Math.abs(from[1]-last.heights[i])<.1&&from[0]>41.58&&from[0]<44.47&&
                        Math.abs(from[2]-l.side*5.5)<1.43){
                    from[1]=heights[i];to[1]=heights[i];
                }
            }
            const step=!p.isFlying&&!p.isSwimming;
            if(step&&!p.isSneaking)to[2]+=belt(from);
            const boxes=boxesAlong(from,to,st,doors(st),lifts,alarm(st));
            const {point,grounded}=sweep(from,to,boxes,p.isSwimming ? .6 : p.isSneaking ? 1.5 : 1.8,step);
            const changed=point.some((v,i)=>Math.abs(v-here[i])>.0001);
            if(changed){
                const d=point[2]+(st-1)*SPACING;
                const target={x:line.x+c*point[0]-s*d,y:line.y+7+point[1],z:line.z+s*point[0]+c*d};
                try{
                    if(!p.tryTeleport(target,{keepVelocity:false,checkForBlocks:true})){
                        this.players.delete(p.id);continue;
                    }
                }catch{this.players.delete(p.id);continue;}
            }
            const pressed=jump(p);
            if(step&&grounded&&!p.isOnGround&&pressed&&!last?.pressed)p.applyImpulse?.({x:0,y:.42,z:0});
            this.players.set(p.id,{pos:point,st,heights,pressed});
        }
        for(const id of this.players.keys())if(!seen.has(id))this.players.delete(id);
    }
}
