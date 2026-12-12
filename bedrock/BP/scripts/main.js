import {world,system,Player,GameMode} from '@minecraft/server';
import {sample,pose,length,duration} from './motion.js';

const KEY='h380:line', DWELL=300;
/** @typedef {import('@minecraft/server').Entity} Entity */
/** @typedef {import('@minecraft/server').Dimension} Dimension */
/** @type {Dimension} */
let dim;
/** @type {Player | undefined} */
let occupant;
/** @type {{mode:string, train:string,x:number,y:number,z:number,yaw:number,rev:boolean,run:boolean,tick:number,dwell:number}|undefined} */
let line;
let occupied=-1, waiting=false, clock=0;
  /** @type {Map<number,Entity>} */
const cars=new Map();
/** @type {Map<number,Entity>} */
const deck=new Map();
const modes=['demo','curve','real'];
const distance=(a,b)=>Math.hypot(a.x-b.x,a.y-b.y,a.z-b.z);
const radians=a=>Math.PI*a/180;
const discard=e=>{try{if(e?.isValid)e.remove();}catch{}};
function save(){world.setDynamicProperty(KEY,line?JSON.stringify(line):undefined);}
function init(){
    dim=world.getDimension('overworld');
    for(const e of dim.getEntities({families:['h380']}))discard(e);
    const data=world.getDynamicProperty(KEY);
    if(typeof data!=='string')return;
    try{
        const l=JSON.parse(data);
        if(modes.includes(l.mode)&&/^[abcd]$/.test(l.train)&&[l.x,l.y,l.z,l.yaw,l.tick,l.dwell].every(Number.isFinite)
            &&l.tick>=0&&l.tick<=duration(l.mode,l.rev)&&l.dwell>=0&&l.dwell<=DWELL){
            line=l; line.run=false; // Do not start moving an unloaded ride on world entry.
        }
    }catch(e){console.warn('Harmony380 save: '+e);}
}
world.afterEvents.worldLoad.subscribe(init);

function point(s){
    const p=pose(line.mode,s),a=radians(line.yaw),c=Math.cos(a),d=Math.sin(a);
    return {x:line.x+c*p.x-d*p.z,y:line.y+p.y,z:line.z+d*p.x+c*p.z,yaw:line.yaw+p.yaw};
}
function coords(v){return {x:v.x,y:v.y,z:v.z};}
function angle(v){return {x:0,y:((v.yaw%360)+540)%360-180};}
function car(i,nose){
    const center=nose-(line.rev?0:204)+12.75+25.5*i;
    const a=point(center-8.75),b=point(center+8.75);
    return {x:(a.x+b.x)/2,y:a.y,z:(a.z+b.z)/2,
        yaw:Math.atan2(a.x-b.x,b.z-a.z)*180/Math.PI+(i<4?180:0)};
}
function loaded(p){
    try{return !!dim.getBlock({x:Math.floor(p.x),y:Math.floor(p.y),z:Math.floor(p.z)});}
    catch{return false;}
}
function create(id,p){
    if(!loaded(p))return;
    let e;
    try{e=dim.spawnEntity('h380:'+id,coords(p));e.setRotation(angle(p));return e;}
    catch{discard(e);}
}
function kind(i){return line.train+'_'+(i===0||i===7?'head':i===2||i===5?'pantograph':'coach');}
/** @param {Entity} e */
function seat(e){return e?.isValid?e.getComponent('minecraft:rideable'):undefined;}
function riding(e){return !!occupant?.isValid && !!seat(e)?.getRiders().some(p=>p.id===occupant.id);}
function leave(){
    const user=occupant,vehicle=cars.get(occupied);
    try{if(riding(vehicle))seat(vehicle).ejectRider(user);}catch{}
    occupant=undefined;occupied=-1;waiting=false;
}
function clear(){
    leave();
    for(const collection of [cars,deck]){for(const e of collection.values())discard(e);collection.clear();}
    line=undefined;save();
}
function carry(nose){
    const e=cars.get(occupied);
    if(!riding(e)){leave();return true;}
    const p=car(occupied,nose);
    const eye={x:p.x-4.4*Math.sin(radians(p.yaw)),y:p.y+2,z:p.z+4.4*Math.cos(radians(p.yaw))};
    if(!loaded(p)||!loaded(eye))return false;
    const rideable=seat(e),user=occupant;
    try{
        if(!e.tryTeleport(coords(p),{rotation:angle(p),checkForBlocks:false,keepVelocity:false}))return false;
        // Only restore an attachment that existed immediately before this teleport.
        if(!riding(e)&&!rideable.addRider(user)){
            leave();line.run=false;user.sendMessage('§e乘坐连接中断，已暂停。可用 board 重新入座。');
        }
        return true;
    }catch{return false;}
}
/** @param {Player} user */
function board(user,automatic=false){
    if(occupant)throw Error('驾驶位已被占用');
    if(line.run&&!line.dwell&&line.tick>0)throw Error('请等列车停站或先暂停');
    const index=(line.dwell>0)===line.rev?7:0;
    const nose=sample(line.mode,line.rev,line.tick).nose;
    const p=car(index,nose);
    if(distance(user.location,p)>56)throw Error('请靠近车头 '+[p.x,p.y,p.z].map(Math.round).join(' '));
    let e=cars.get(index);
    if(!e?.isValid){e=create(kind(index),p);if(e)cars.set(index,e);}
    if(!e||!seat(e)?.addRider(user))throw Error('未能入座，请确认驾驶室在已加载区域内');
    occupied=index;occupant=user;
    try{user.setRotation(angle(p));}catch{}
    if(automatic)line.run=true;
    save();
    return '§b已入座。潜行或 leave 下车。';
}
function render(nose,move){
    const near=dim.getPlayers().map(p=>p.location);
    if(!cars.size&&!deck.size&&!near.some(w=>distance(w,point(nose+(line.rev?102:-102)))<260))return;
    let budget=3;
    // The eight slots never change physical ends, even during turnback.
    for(let i=0;i<8;i++){
        if(i===occupied)continue;
        let e=cars.get(i);
        const p=car(i,nose);
        if(!near.some(w=>distance(p,w)<144)){
            discard(e);cars.delete(i);continue;
        }
        if(!e?.isValid){
            if(budget>0){e=create(kind(i),p);if(e){cars.set(i,e);budget--;}}
        } else if(move){
            try{
                if(!e.tryTeleport(coords(p),{rotation:angle(p),checkForBlocks:false,keepVelocity:false})){
                    discard(e);cars.delete(i);
                }
            }catch{discard(e);cars.delete(i);}
        }
    }
    // Fixed eight-metre spans, reused until the train moves past them. Never modify terrain.
    const wanted=new Set(),center=Math.floor((nose+(line.rev?102:-102))/8);
    const indices=[];
    for(let j=-26;j<=26;j++){
        const key=center+j,s=8*key+4;
        if(s<0||s>length(line.mode))continue;
        const p=point(s);
        const d=near.reduce((best,w)=>Math.min(best,distance(p,w)),Infinity);
        if(d<116)indices.push({key,p,d});
    }
    indices.sort((a,b)=>a.d-b.d);
    for(const {key,p} of indices.slice(0,30)){
        wanted.add(key);
        if(!deck.get(key)?.isValid && budget>0){
            const e=create(key%4===0?'pillar':'deck',p);
            if(e){deck.set(key,e);budget--;}
        }
    }
    for(const [key,e] of deck)if(!wanted.has(key)||!e.isValid){discard(e);deck.delete(key);}
}
function status(){
    const now=sample(line.mode,line.rev,line.tick);
    const label=!line.run?'暂停':waiting?'等待区块':line.dwell?'停站 '+Math.ceil(line.dwell/20)+' s':line.rev?'B→A':'A→B';
    return 'CRH380'+line.train.toUpperCase()+'  '+label+'  '+(waiting||!line.run?0:now.kmh).toFixed(1)+' km/h  余 '+Math.round(line.rev?now.nose:length(line.mode)-now.nose)+' m';
}
function advance(){
    if(!line||!dim)return;
    clock++;
    if(occupant && (!occupant.isValid||occupant.dimension.id!==dim.id||!riding(cars.get(occupied))))leave();
    let move=false;
    waiting=false;
    if(line.run){
        if(line.dwell>0){
            if(--line.dwell===0){line.rev=!line.rev;line.tick=0;save();}
        }else{
            const next=sample(line.mode,line.rev,line.tick+1);
            if(occupant&&!carry(next.nose))waiting=true;
            else{
                line.tick++;move=true;
                if(line.tick>=duration(line.mode,line.rev)){line.dwell=DWELL;save();}
            }
        }
    }
    if(move||clock%4===0)render(sample(line.mode,line.rev,line.tick).nose,move);
    if(clock%8===0&&occupant?.isValid)occupant.onScreenDisplay.setActionBar(status());
    if(line.run&&clock%100===0)save();
}
system.runInterval(()=>{
    try{advance();}catch(e){if(line)line.run=false;leave();console.warn('Harmony380 stopped: '+e);}
},1);
/** @param {Player} player @param {string} message */
function handle(player,message){
    const [op='help',train='a']=message.trim().toLowerCase().split(/\s+/);
    if(!dim||player.dimension.id!==dim.id||player.getGameMode()!==GameMode.Creative)
        throw Error('请在主世界创造模式使用');
    if(!op||op==='help')return '§b/scriptevent h380:train try A §r· demo/curve/real A–D · board · go · pause · status · leave · clear';
    if(modes.includes(op)||op==='try'){
        if(line)throw Error('已有线路。确认移除时用 clear');
        if(!/^[abcd]$/.test(train))throw Error('车型可选 A B C D');
        const v=player.location;
        line={mode:op==='try'?'demo':op,train,x:v.x,y:Math.max(-50,Math.min(v.y,300)),z:v.z,
               yaw:90*Math.round(player.getRotation().y/90),rev:false,run:false,tick:0,dwell:0};
        save();
        if(op==='try')return board(player,true);
        return '§b线路已创建。使用 board 上车，go 发车。';
    }
    if(!line)throw Error('请先输入 /scriptevent h380:train try A');
    switch(op){
        case 'board':return board(player);
        case 'go':line.run=true;save();return status();
        case 'pause':line.run=false;save();return status();
        case 'status':return status();
        case 'leave':if(player.id!==occupant?.id)throw Error('你不在车上');leave();return '已下车';
        case 'clear':clear();return '已移除列车和虚拟轨道';
        default:return '输入 /scriptevent h380:train help 查看指令';
    }
}
system.afterEvents.scriptEventReceive.subscribe(event=>{
    if(event.id!=='h380:train')return;
    const user=event.sourceEntity;
    if(!(user instanceof Player))return;
    const message=event.message;
    system.run(()=>{
        if(!user.isValid)return;
        try{user.sendMessage(handle(user,message));}
        catch(e){user.sendMessage('§eHarmony 380 · '+e.message);}
    });
});
