// All coordinates are in the same station frame as terminal.py.
// The guide also supports legacy stations without physical construction.
// On new lines prepare each destination before checking teleport clearance.
const F=1.11,U=8.61, TICKET='h380:single';
const itemFlag=s=>!!s && (/^minecraft:(?:(?:wooden|stone|iron|golden|diamond|netherite)_(?:sword|axe)|bow|crossbow|trident|mace)$/.test(s.typeId)
    ||s.hasTag('minecraft:is_sword')||s.hasTag('minecraft:is_axe')||s.hasTag('h380:alarm'));
const counter=[75,F,3.3],entry=[74,F,0],scan=[71.7,F,0],lobby=[64,F,0];
const platform=[4.45,F,1.57]; // stop_a4, centre 12.75, south-side door 11.18 m inboard
const returnDesk=[6.3,F,1.57],returnGate=[5.6,F,1.57];
const captions={
    arrival:'§b已到站 · 跳跃购买返程票，free 退出引导',
    counter:'§b12306 §f· 潜行打开购票页 · 跳跃快捷购票（1 绿宝石）',
    entry:'§a12306 · 已购票  §f跳跃进入安检',
    scan:'§b正在安检…',
    lobby:'§a安检通过  §f跳跃前往站台 · 潜行乘电梯',
    upper:'§b上层候车廊  §f按跳跃继续',
    platform:'§b04 车  §f绿灯时跳跃上车  ·  屏蔽门与列车门同步'
};
const alertText='§c滴滴！安检未通过 · 请移出背包及副手中的游戏武器';
const noFare='§612306 · 请先用 1 颗绿宝石买票';
const ring=(p,id='random.orb',pitch=1)=>{try{p.playSound(id,{volume:.7,pitch});}catch{}};
const message=(p,text)=>p.onScreenDisplay.setActionBar(text);
function inventory(p){
    const bag=p.getComponent('minecraft:inventory')?.container;
    if(!bag)throw Error('暂时无法读取背包');
    return bag;
}
function flagged(p,offhand){
    const bag=inventory(p);
    for(let i=0;i<bag.size;i++)if(itemFlag(bag.getItem(i)))return true;
    return itemFlag(p.getComponent('minecraft:equippable')?.getEquipment(offhand))
        ||itemFlag(p.getComponent('minecraft:cursor_inventory')?.item);
}
const paid=p=>p.getDynamicProperty(TICKET);
const multi=end=>typeof end==='number';
const ticket=p=>String(paid(p)??'');
const valid=p=>paid(p)===true||paid(p)==='B'||/^S[012][012]$/.test(ticket(p));
const match=(p,end)=>valid(p)&&(multi(end)?ticket(p).startsWith('S'+end):end===(paid(p)==='B'));
const names=['舒城东','桐城东','安庆西'];
const other=end=>end===1?2:1;
const island=[-17.79,F,-1.57];
const west=end=>end===true;
const route=(end,dest=null)=>multi(end)?names[end]+' → '+names[dest??other(end)]:end?'安庆西 → 桐城东':'桐城东 → 安庆西';
function buy(p,end,dest=null){
    if(multi(end)){
        dest=dest??other(end);
        if(!Number.isInteger(dest)||dest<0||dest>2||dest===end)throw Error('请选择另一个目的站');
    }
    if(valid(p)&&!match(p,end))throw Error('已有另一方向的电子票，未重复扣款');
    if(valid(p))return '§a已有未使用的电子票，未再次扣款';
    const bag=inventory(p);
    for(let i=0;i<bag.size;i++){
        const stack=bag.getItem(i);
        if(stack?.typeId!=='minecraft:emerald')continue;
        const rest=stack.amount>1?stack.clone():undefined;
        if(rest)rest.amount--;
        bag.setItem(i,rest);
        try{p.setDynamicProperty(TICKET,multi(end)?'S'+end+dest:end?'B':true);}
        catch(err){bag.setItem(i,stack);throw err;}
        ring(p);
        return '§b12306 §f'+route(end,dest)+'  §a已支付 1 颗绿宝石 · 上车核销';
    }
    throw Error('12306 · 缺少绿宝石，请在背包放入至少 1 颗再买票');
}
const clamp=t=>Math.max(0,Math.min(1,t));
const smooth=t=>clamp(t)**2*(3-2*clamp(t));
const dist=(a,b)=>Math.hypot(...a.map((v,i)=>v-b[i]));
const blend=(a,b,t)=>a.map((v,i)=>v+(b[i]-v)*t);
const liftState=side=>({side,level:0,door:0,owner:null});
/** @typedef {import('@minecraft/server').Player} Player */
export class Journey {
    constructor(api){
        this.api=api;
        this.trips=new Map();
        this.checked=new Set();
        this.alarms=new Map();
        this.lifts=[liftState(1),liftState(-1)];
        this.clock=0;
    }
    clear(){
        this.trips.clear();
        this.checked.clear();
        this.alarms.clear();
        this.lifts=[liftState(1),liftState(-1)];
    }
    release(id){
        this.api.cancelForm(id);
        this.trips.delete(id);
        this.alarms.delete(id);
        for(const l of this.lifts)if(l.owner===id){
            l.owner=null;l.door=0;l.level=Math.round(l.level);
        }
    }
    destination(p){
        const t=ticket(p);
        return t.startsWith('S')?Number(t[2]):other(this.end(p));
    }
    lane(p){
        return this.api.dual()?this.api.lane(this.end(p),this.destination(p)):0;
    }
    end(p){
        const trip=this.trips.get(p.id);
        if(trip)return trip.end;
        if(this.api.dual())return this.api.nearest(p.location);
        const {x,z}=p.location,b=this.api.center(true);
        return Math.hypot(b.x-x,b.z-z)<194;
    }
    local(p,end=this.end(p)){
        const c=this.api.center(end),a=c.yaw*Math.PI/180;
        const {x,y,z}=p.location;
        return [(x-c.x)*Math.cos(a)+(z-c.z)*Math.sin(a),y-c.y,(z-c.z)*Math.cos(a)-(x-c.x)*Math.sin(a)];
    }
    hold(p,pos,yaw=undefined){
        const [x,y,z]=pos;
        const c=this.api.center(this.end(p)),a=c.yaw*Math.PI/180;
        const dst={x:c.x+x*Math.cos(a)-z*Math.sin(a),y:c.y+y,z:c.z+x*Math.sin(a)+z*Math.cos(a)};
        const options={keepVelocity:false,checkForBlocks:true};
        if(yaw!==undefined)options.rotation={x:0,y:((c.yaw+yaw)%360+540)%360-180};
        if(!this.api.loaded(dst)||this.api.landing?.(dst)===false||!p.tryTeleport(dst,options))
            throw Error('请先靠近已加载且开阔的站房，目标约 '+[dst.x,dst.y,dst.z].map(Math.round).join(' '));
    }
    arrival(p,end,lane=0,along=undefined){
        const spot=lane?island:platform;
        this.release(p.id);
        this.checked.delete(p.id);
        this.trips.set(p.id,{pos:spot,end,stage:'arrival',pending:null,stamp:this.clock});
        try{this.hold(p,spot,lane?-90:90);}
        catch(err){
            // A rider in 01/08 may be outside the simulation distance of 04.
            // Fall back to the same platform beside the occupied car.
            if(!Number.isFinite(along)){this.release(p.id);throw err;}
            const near=[spot[0],F,(lane?-1:1)*(along-102)];
            this.trips.get(p.id).pos=near;
            try{this.hold(p,near,lane?-90:90);}
            catch(failed){this.release(p.id);throw failed;}
        }
        message(p,captions.arrival);
    }
    begin(p){
        const end=this.end(p);
        if(valid(p)&&!match(p,end))throw Error('持有 '+(multi(end)?ticket(p):route(!end))+' 电子票，请回到出发站');
        const spot=west(end)?returnDesk:valid(p)?entry:counter;
        this.hold(p,spot,90);
        this.release(p.id);
        this.checked.delete(p.id);
        const stage=valid(p)?'entry':'counter';
        this.trips.set(p.id,{pos:spot,end,stage,pending:null,stamp:this.clock});
        message(p,captions[stage]);
        return '§b12306 · '+route(end)+'  §7轻按跳跃逐步前进，free 退出引导';
    }
    purchase(p,dest=null){return buy(p,this.end(p),dest);}
    hasTicket(p){return valid(p);}
    toEntry(p){
        const t=this.trips.get(p.id);
        if(t&&t.stage==='counter'&&valid(p))this.walk(t,'entry',[[west(t.end)?returnDesk:entry,12,90,'§a已购票 · 前往安检']]);
    }
    // Segment [destination, duration, facing, caption]. Omitting a facing
    // lets the player look around. Never reorient a stationary passenger.
    walk(trip,to,segments){
        trip.pending={to,segments,index:0,t:0,start:trip.pos};
        trip.stamp=this.clock;
    }
    route(p,trip){
        const r=trip.pending;
        const [dst,n,yaw,text]=r.segments[r.index];
        if(++r.t===1)message(p,text);
        trip.pos=blend(r.start,dst,r.t/n);
        this.hold(p,trip.pos,r.t===1?yaw:undefined);
        if(r.t<n)return;
        trip.pos=dst;
        if(++r.index<r.segments.length){r.start=dst;r.t=0;return;}
        trip.stage=r.to;trip.pending=null;trip.stamp=this.clock;
        if(trip.stage==='scan')this.screen(p,trip);
        else message(p,captions[trip.stage]);
    }
    alarm(p){
        if(!this.alarms.has(p.id)){
            this.alarms.set(p.id,this.clock);
            this.checked.delete(p.id);
            p.sendMessage(alertText);
            ring(p,'note.pling',1.85);
        }
        message(p,alertText);
    }
    screen(p,trip){
        if(flagged(p,this.api.offhand)){this.alarm(p);return;}
        this.alarms.delete(p.id);
        const end=this.end(p);
        if(!valid(p)||!match(p,end)){
            message(p,noFare);
            if(trip)this.walk(trip,'counter',west(end)?[[returnDesk,10,90,noFare]]:[[entry,7,90,noFare],[counter,10,90,noFare]]);
            else this.hold(p,[72.5,F,0]);
            return;
        }
        ring(p,'random.orb',1.3);
        this.checked.add(p.id);
        if(trip?.stage==='platform'){message(p,captions.platform);return;}
        if(trip&&west(end))this.walk(trip,'platform',[[platform,14,90,'§a已验票 · 安庆西 1 站台']]);
        else if(trip)this.walk(trip,'lobby',[[lobby,27,90,'§a已验票 · 欢迎乘车']]);
        else message(p,'§a已验票 · 输入 platform 可跟随引导去 1 站台');
    }
    lift(p,t){
        if(!['lobby','upper'].includes(t.stage)||!this.checked.has(p.id))
            throw Error('请先完成安检，在候车厅乘梯');
        const floor=t.stage==='upper'?1:0;
        const l=this.lifts.find(l=>!l.owner&&l.level===floor)||this.lifts.find(l=>!l.owner);
        if(!l)throw Error('两部电梯都在运行，请稍候');
        l.owner=p.id;
        const z=l.side*5.5, y=floor?U:F;
        t.lift={car:l,from:floor,t:0,origin:t.pos,approach:[46,y,z],wait:l.level===floor?0:60};
        return '§b已呼梯 · '+(floor?'下行到二层':'上行到候车廊');
    }
    rideLift(p,t){
        const state=t.lift, l=state.car,z=l.side*5.5,from=state.from;
        const startY=from?U:F,endY=from?F:U;
        const go=++state.t;
        const hall=state.approach;
        // Join a lane forward of both lift doors. Approach the shaft via
        // its +X opening. The other lift may be in use by another player.
        if(go<=48){
            const corner=[state.origin[0],startY,z];
            t.pos=go<14?blend(state.origin,corner,go/14):blend(corner,hall,(go-14)/34);
            this.hold(p,t.pos,go===1?90:undefined);
            if(go===1)message(p,'§b无障碍电梯  ·  '+(from?'下行':'上行'));
            return;
        }
        const k=go-48-state.wait;
        if(k<=0){
            l.level=(1-from)+(2*from-1)*smooth((60+k)/60);
            message(p,'§b电梯正在到达…');
        }else if(k<=12){
            l.level=from;l.door=k/12;
            if(k===1)ring(p);
        }else if(k<=26)t.pos=blend(hall,[43,startY,z],(k-12)/14);
        else if(k<=38)l.door=(38-k)/12;
        else if(k<=98){
            l.level=from+(1-2*from)*smooth((k-38)/60);
            t.pos=[43,F+(U-F)*l.level,z];
            if(k%5===0)message(p,(from?'§b▼ 下行 ':'§b▲ 上行 ')+Math.round((k-38)*100/60)+'%');
        }else if(k<=110){
            l.level=1-from;l.door=(k-98)/12;
            if(k===99)ring(p,'random.orb',1.5);
        }else if(k<=124)t.pos=blend([43,endY,z],[46,endY,z],(k-110)/14);
        else{
            l.door=clamp((136-k)/12);
            if(k>=136){
                l.owner=null;t.lift=null;t.stamp=this.clock;
                t.stage=from?'lobby':'upper';message(p,captions[t.stage]);
            }
        }
        this.hold(p,t.pos,k===27?-90:k===136?90:undefined);
    }
    use(p,op){
        const t=this.trips.get(p.id);
        if(op==='free'){
            this.release(p.id);return '§b已离开引导 · 已购票保留';
        }
        if(op==='ticket')return !valid(p)?'§712306 · 暂无车票':
            '§b12306 · '+(ticket(p).startsWith('S')?route(Number(ticket(p)[1]),this.destination(p)):route(paid(p)==='B'))+(this.checked.has(p.id)?' 已验票':' 已购票，待安检');
        if(t?.pending||t?.lift)throw Error('行进中，请稍候');
        if(op==='12306')return this.begin(p);
        if(op==='buy'){
            const info=this.purchase(p);
            this.toEntry(p);
            return info;
        }
        if(op==='check'){
            if(!t){
                if(west(this.end(p)))throw Error('请用 12306 到站台验票点');
                const [x,y,z]=this.local(p);
                if(x<68||x>78||Math.abs(y-F)>2||Math.abs(z)>8)throw Error('请用 12306 到安检前');
                this.hold(p,scan,90);this.screen(p,null);
                return this.alarms.has(p.id)?alertText:valid(p)?'§a安检通过':noFare;
            }
            if(!['entry','counter','scan'].includes(t.stage))throw Error('当前已在候车区');
            this.walk(t,'scan',west(t.end)?[[returnGate,9,90,'§b站台安检中']]:[[entry,9,90,'§b请准备车票'],[scan,9,90,'§b安检中']]);
            return '§b正在前往安检';
        }
        if(!valid(p)||!this.checked.has(p.id)||!match(p,this.end(p)))throw Error('请先通过 12306 购票和安检');
        if(op==='lift'){
            if(west(this.end(p)))throw Error('升降电梯位于桐城东候车厅');
            if(!t)throw Error('请先用 12306 进入引导并通过安检');
            return this.lift(p,t);
        }
        if(op==='platform'&&this.api.dual()){
            if(!t||!['lobby','upper','platform'].includes(t.stage))throw Error('请先到候车厅');
            const lane=this.lane(p);
            if(t.stage==='platform'&&t.lane===lane)return captions.platform;
            if(t.stage==='platform'){
                if(t.lane===1)this.walk(t,'upper',[[[-17.79,F,20],38,0,'前往天桥'],[[-21,F,19],8,90,''],[[-21,U,4],45,180,'上楼'],[[-21,U,0],10,180,'天桥'],[[46,U,0],110,-90,'返回候车廊']]);
                else this.walk(t,'lobby',[[[4.45,F,0],8,-90,'返回候车厅'],[lobby,100,-90,'重新选站台']]);
                return '下一班方向已改变，回到候车厅后跳跃换站台';
            }
            t.lane=lane;
            const top=t.stage==='upper';
            if(lane&&!top)return this.lift(p,t);
            if(!lane&&top)return this.lift(p,t);
            const caption=names[t.end]+' · '+(lane+1)+' 站台';
            const x=t.pos[0],y=top?U:F;
            const steps=[[[x,y,0],16,90,caption],[[26,y,0],Math.ceil((x-26)*2.4),90,'前往检票口'],[[18,y,0],24,90,'检票通过']];
            if(lane)steps.push([[-21,U,0],95,90,'天桥 · 2 站台'],[[-21,U,4],10,0,'下楼'],
                [[-21,F,19],45,0,'前往 2 站台'],[[-21,F,20],4,0,''],[[-17.79,F,20],9,-90,''],
                [island,50,180,'04 车 · 黄线内等候']);
            else steps.push([[4.45,F,0],34,90,'黄线内等候'],[platform,6,90,'04 车 · 等待开门']);
            this.walk(t,'platform',steps);
            return '前往 '+caption+' 04 车';
        }
        if(op==='platform'){
            if(t&&t.stage!=='lobby')throw Error('请在二层候车厅前往 1 站台');
            if(!t){
                if(west(this.end(p))){
                    this.hold(p,platform,90);
                    this.trips.set(p.id,{stage:'platform',pos:platform,end:true,stamp:this.clock});
                    return captions.platform;
                }
                this.hold(p,lobby,90);this.trips.set(p.id,{stage:'lobby',pos:lobby,end:false});
            }
            const current=this.trips.get(p.id),x=current.pos[0];
            this.walk(current,'platform',[
                [[x,F,0],16,90,'§b桐城东 · 1 站台'],
                [[26,F,0],Math.ceil((x-26)*2.4),90,'§b前往 1 号检票口'],
                [[18,F,0],24,90,'§a检票通过'],
                [[platform[0],F,0],34,90,'§b请在黄线内等候'],
                [platform,6,90,'§b04 车 · 等待开门']
            ]);
            return '§b前往 1 站台 04 车';
        }
        throw Error('输入 help 查看选项');
    }
    requireBoard(p){
        if(!valid(p)||!this.checked.has(p.id)||!match(p,this.end(p)))throw Error('请先用 12306 买票并通过安检');
        const t=this.trips.get(p.id);
        if(t&&(t.pending||t.lift||t.stage!=='platform'))throw Error('请先到 1 站台');
        const [x,y,z]=this.local(p);
        const lane=this.lane(p),spot=lane?island:platform;
        if(this.api.dual()&&t&&t.lane!==lane)throw Error('下一班已换方向，按跳跃返回候车厅');
        if(!(Math.abs(x-spot[0])<3.2&&Math.abs(y-F)<1.75&&Math.abs(z-spot[2])<3.5))
            throw Error('请到对应站台 04 车门前，或输入 platform');
        if(flagged(p,this.api.offhand)){
            if(!t)this.trips.set(p.id,{stage:'platform',pos:platform,end:this.end(p),stamp:this.clock});
            this.alarm(p);throw Error(alertText);
        }
    }
    boarded(p){
        p.setDynamicProperty(TICKET,undefined);
        this.checked.delete(p.id);
        this.release(p.id);
    }
    action(p,sneak){
        const t=this.trips.get(p.id);
        if(!t||t.pending||t.lift||this.clock-t.stamp<6)return;
        if(this.api.dual()&&t.stage==='upper')return sneak?'lift':'platform';
        if(this.api.dual()&&t.stage==='platform'&&this.lane(p)!==t.lane)return 'platform';
        if(sneak)return t.stage==='lobby'?'lift':['entry','counter'].includes(t.stage)?'12306':null;
        return ({arrival:'12306',counter:'buy',entry:'check',lobby:'platform',upper:'lift',platform:'board'})[t.stage];
    }
    step(p){
        const id=p.id,t=this.trips.get(id);
        if(t){
            if(dist(this.local(p),t.pos)>4){
                this.release(id);this.checked.delete(id);return;
            }
            if(t.lift)return this.rideLift(p,t);
            if(t.pending)return this.route(p,t);
            this.hold(p,t.pos);
            if(this.clock%12===0&&!this.alarms.has(id))message(p,t.stage==='platform'?this.api.gate(t.end,t.lane,p):
                this.api.dual()&&(t.stage==='lobby'||t.stage==='upper')?'§b'+names[this.destination(p)]+'方向 · '+(this.lane(p)+1)+' 站台 · 跳跃继续 · 潜行乘梯':captions[t.stage]);
        }
        if(!t&&this.clock%2===0&&!west(this.end(p))){
            const [x,y,z]=this.local(p);
            const atGate=Math.abs(y-F)<=1.9&&Math.abs(z)<8&&x>68.45&&x<72;
            if(atGate&&!this.alarms.has(id)){
                if(flagged(p,this.api.offhand)){
                    this.hold(p,scan);this.alarm(p);
                }else if(!this.checked.has(id))this.screen(p,null);
            }else if(this.alarms.has(id)&&!atGate)this.alarms.delete(id);
            if(atGate&&this.alarms.has(id)&&x<71.1)this.hold(p,scan);
        }
        const start=this.alarms.get(id);
        if(start!==undefined&&this.clock>start&&(this.clock-start)%6===0){
            if(!flagged(p,this.api.offhand)){
                this.alarms.delete(id);
                this.screen(p,t);
            }else{
                message(p,alertText);ring(p,'note.pling',1.85);
            }
        }
    }
    tick(players){
        this.clock++;
        const active=new Set();
        for(const p of players){
            if(!p.isValid||!this.api.allowed(p))continue;
            active.add(p.id);
            try{this.step(p);}
            catch(err){this.release(p.id);this.checked.delete(p.id);try{p.sendMessage('§e12306 · '+err.message);}catch{}}
        }
        for(const id of [...this.trips.keys(),...this.alarms.keys(),...this.checked])
            if(!active.has(id)){this.release(id);this.checked.delete(id);}
    }
}
