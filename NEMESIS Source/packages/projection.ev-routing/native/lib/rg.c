/* SPDX-License-Identifier: GPL-3.0-or-later
 * Automatic battery preconditioning, CarPlay side: what the iPhone says about the next stop (Apple Maps, StartRouteGuidanceUpdate
 * parameter 5 "supports preconditioning"). The stock RouteGuidanceUpdate parser knows parameters 0-20 and skips the rest with a log
 * line; bin/livepatch's cave (session kind) hands every skipped one to slot 2 first. Only "RouteGuidanceUpdate"'s parameters 22-26
 * are read (iOS 26 accessoryd, params in ascending id order, each U16 length including its 4-byte header, U16 id, payload):
 *   22 StopType U8 (0 unclassified, 1 charge station, 2 charging uncertain, 3 charging expected): a new set, so it clears the rest
 *   23 ChargingStationInfoList, a group once per connector: sub 0 ConnectorType U8 (0 CCS1, 1 CCS2, 2 J1772, 3 CHAdeMO, 4 Mennekes,
 *      5 GBT DC, 6 GBT AC, 7 NACS DC, 8 NACS AC), sub 1 Voltage U16 V, sub 2 Power U32 W
 *   24 ArrivalBatteryLevel U32 Wh (25 departure and 26 final waypoint are not used)
 * The values stay (Apple sends a parameter only when it has it) until the next 22, rg_clear (a StopRouteGuidance, a disconnect).
 * Java (epp.ev.Precondition's CarPlay side) reads them with rgEv after the RouteGuidanceUpdate notification, which comes after
 * the parser returns. The handler runs on the iAP2 receive thread inside the parser: no locks, no libc.
 */
#define RG_NAME "RouteGuidanceUpdate"
#define RG_DC_POWER 50000u   /* W: a connector this strong is DC whatever it is called */
static u32 rg_seq;           /* even: the values are stable; odd: being written */
static u32 rg_lock;
static u32 rg_stop=0xffffffffu,rg_dc,rg_power,rg_arrival;
static u32 rg_be16(const unsigned char *p){return (u32)p[0]<<8|p[1];}
static u32 rg_be32(const unsigned char *p){return (u32)p[0]<<24|(u32)p[1]<<16|(u32)p[2]<<8|p[3];}
static void rg_enter(void){
    while(__atomic_exchange_n(&rg_lock,1,__ATOMIC_ACQUIRE));
    __atomic_add_fetch(&rg_seq,1,__ATOMIC_ACQ_REL);
}
static void rg_leave(void){
    __atomic_add_fetch(&rg_seq,1,__ATOMIC_RELEASE);
    __atomic_store_n(&rg_lock,0,__ATOMIC_RELEASE);
}
static int dc_connector(u32 type){return type==0 || type==1 || type==3 || type==5 || type==7;}
/* slot 2: called by the cave as (name, id, data, length) for a parameter the stock parser has no entry for */
static void rg_param(const char *name,u32 id,const unsigned char *data,u32 length){
    if(id<22 || id>26 || !name || !data)return;
    for(u32 i=0;i<sizeof RG_NAME;i++)if(name[i]!=RG_NAME[i])return;
    if(id==22){
        if(length<1)return;
        rg_enter();rg_stop=data[0];rg_dc=0;rg_power=0;rg_arrival=0;rg_leave();
    } else if(id==23){
        u32 type=0xffffffffu,power=0;
        for(u32 at=0;at+4<=length;){
            u32 n=rg_be16(data+at),sub=rg_be16(data+at+2);
            if(n<4 || n>length-at)break;
            if(sub==0 && n>=5)type=data[at+4];
            else if(sub==2 && n>=8)power=rg_be32(data+at+4);
            at+=n;
        }
        rg_enter();
        if(power>rg_power)rg_power=power;
        if(dc_connector(type) || power>=RG_DC_POWER)rg_dc=1;
        rg_leave();
    } else if(id==24){
        if(length<4)return;
        u32 wh=rg_be32(data);
        rg_enter();rg_arrival=wh>0x7fffffffu?0x7fffffffu:wh;rg_leave();
    } else return;   /* 25, 26: not used */
}
static void rg_clear(void){rg_enter();rg_stop=0xffffffffu;rg_dc=0;rg_power=0;rg_arrival=0;rg_leave();}
/* {seq, stopType (-1 none), dc, maxPowerW, arrivalWh} as of one stable moment; seq counts the changes */
static void rg_read(int *out){
    for(int tries=0;tries<1000;tries++){
        u32 a=__atomic_load_n(&rg_seq,__ATOMIC_ACQUIRE);
        if(a&1)continue;
        out[0]=(int)(a>>1);out[1]=(int)rg_stop;out[2]=(int)rg_dc;
        out[3]=(int)(rg_power>0x7fffffffu?0x7fffffffu:rg_power);out[4]=(int)rg_arrival;
        __atomic_thread_fence(__ATOMIC_ACQUIRE);
        if(__atomic_load_n(&rg_seq,__ATOMIC_ACQUIRE)==a)return;
    }
}
