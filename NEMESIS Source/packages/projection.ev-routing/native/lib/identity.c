/* SPDX-License-Identifier: GPL-3.0-or-later
 * Extend the stock identification parameter tables at serialization time.
 * Unrelated root parameters, callbacks and native framing stay with the OEM.
 */
typedef const Param *(*Children)(u16,u16,u16 *,void *,int *);
static const Param *root_table,*info_table,*status_table;
static Lookup root_lookup,info_lookup,status_lookup;
static Builder raw_builder;
static u32 *hook_mailbox;
static int (*protect_page)(void *,u32,int);
/* The patch loader restores code pages to RX. Only the data word is changed;
 * retain execute permission during the write, then restore RX before returning. */
static int set_handler(u32 value){
    if(!hook_mailbox || !protect_page)return -18;
    void *page=(void*)((u32)hook_mailbox&~4095U);
    if(protect_page(page,4096,7))return -19;
    __atomic_store_n(hook_mailbox,value,__ATOMIC_RELEASE);
    if(protect_page(page,4096,5)){
        __atomic_store_n(hook_mailbox,0,__ATOMIC_RELEASE);
        protect_page(page,4096,5);
        return -19;
    }
    return 0;
}
static u32 identity_mutex;
static int configured;
static char display_name[321];
static u32 dc_w,ac_w,engine=2,connector;
static int engine_sent=1;   /* experiment (setting carplay_engine): 0 leaves the engine type out, as LIVI's default */
static Param info_copy[9],status_copy[15];
/* Optional CarPlay theme (LIVI: WirelessCarPlayTransportComponent 24, parameter 6
 * ThemeAssetIdentifier, a string). Empty: the wireless group stays stock.
 * iOS accessoryd keeps the id only with the empty parameter 5 (supports theme assets) beside it:
 * that sets the accessory capability 0x200000 CarKit reads as supportsThemeAssets (iOS 24A437
 * _cbIdentificationInfoWirelessCarPlayTransportComponentParams). LIVI sends 5 as macro filler.
 * The stock writer emits a type 12 entry as a bare header without reading the value. */
#define WIRELESS_GROUP 24
#define WIRELESS_MAX 8
static char theme[97];
static Children stock_children;
static Lookup wireless_lookup;
static Param wireless_copy[WIRELESS_MAX+2];
static void *wireless_value(u16 id,u16 type,u16 *n,void *key,int *more){
    if(id==5 || id==6){if(more)*more=0;return theme;}
    return wireless_lookup(id,type,n,key,more);
}
/* Optional CarPlayStartSession (setting carplay_start_session; LIVI livi-runtime bringup.rs): the
 * identification also lists 0x4301 sent and 0x4300 (CarPlayAvailability) received, and when the phone
 * sends 0x4300 the car answers with the 0x4301 message Java encoded (Wi-Fi, AirPlay identity, theme
 * asset). The stock stack knows neither message: the 0x4300 handler takes over the dead duplicate
 * 0x5202 entry of iAP2CtlHandleMsgFuncList (the dispatcher stops at the first 0x5202), and the reply
 * goes out below SendCmd, whose supported-message check would refuse 0x4301. */
#define START_MAX 512
#define AVAILABILITY 0x4300
typedef struct {u32 name,id,label,arg,notify,reply;} Handler;
typedef int (*Blob)(unsigned char *,int,u32,u32,u32);
static unsigned char start_msg[START_MAX];
static u32 start_len,start_offers,start_sent,start_offer_len;
static int start_last=1;
static unsigned char start_offer[64];
static Blob stock_blob;
static void *(*packet_create)(u32,u32);
static void (*packet_destroy)(void *);
static void *(*session_malloc)(u32,const char *,u32);
static int (*send_packet)(void *);
static Handler *handlers;
static u32 start_notify(u32 link,u32 session,const unsigned char *params,u32 n){
    u32 keep=n<sizeof start_offer?n:sizeof start_offer;
    for(u32 i=0;params && i<keep;i++)start_offer[i]=params[i];
    start_offer_len=n;__atomic_add_fetch(&start_offers,1,__ATOMIC_RELEASE);
    u32 len=__atomic_load_n(&start_len,__ATOMIC_ACQUIRE);
    if(!len){start_last=-1;return 0;}
    void *packet=packet_create(link,session);
    if(!packet){start_last=-2;return 0;}
    unsigned char *buf=session_malloc(len,"carplayev",1);
    if(!buf){packet_destroy(packet);start_last=-3;return 0;}
    for(u32 i=0;i<len;i++)buf[i]=start_msg[i];
    ((u32*)packet)[1]=(u32)buf;((u32*)packet)[2]=len;
    start_last=send_packet(packet);
    __atomic_add_fetch(&start_sent,1,__ATOMIC_RELEASE);
    return 0;
}
/* messages sent (6) / received (7) by the accessory: the stock list, then 0x4301 / 0x4300 */
static int start_blob(unsigned char *buf,int cap,u32 id,u32 x,u32 y){
    int n=stock_blob(buf,cap,id,x,y);
    if(n<0 || (id!=6 && id!=7))return n;
    if(!buf)return n+2;
    if(cap-n<2)return n;
    buf[n]=0x43;buf[n+1]=id==6?0x01:0x00;return n+2;
}
static int start_bind(void *lib){
    packet_create=dlsym(lib,"iAP2SessionPacketCreate");
    packet_destroy=dlsym(lib,"iAP2SessionPacketDestroy");
    session_malloc=dlsym(lib,"iAP2SessionMalloc");
    send_packet=dlsym(lib,"iAP2ControlSessionSendPacket");
    handlers=dlsym(lib,"iAP2CtlHandleMsgFuncList");
    return packet_create && packet_destroy && session_malloc && send_packet && handlers?0:-18;
}
/* Before identity_configure: the encoded 0x4301 message (40 40 len 43 01 ...), or len 0 for off */
static int identity_start_session(const unsigned char *msg,u32 len){
    if(len>START_MAX || (len && (len<6 || msg[0]!=0x40 || msg[1]!=0x40 || ((u32)msg[2]<<8|msg[3])!=len || msg[4]!=0x43 || msg[5]!=0x01)))return -12;
    if(!len){__atomic_store_n(&start_len,0,__ATOMIC_RELEASE);return 0;}
    if(!handlers)return -18;
    Handler *h=&handlers[33];
    if(handlers[32].id!=0x5202 || (h->id!=0x5202 && h->id!=AVAILABILITY))return -20;
    if(api.lock(&identity_mutex))return -15;
    for(u32 i=0;i<len;i++)start_msg[i]=msg[i];
    __atomic_store_n(&start_len,len,__ATOMIC_RELEASE);
    if(h->id!=AVAILABILITY){
        void *page=(void*)((u32)h&~4095U);u32 span=((u32)(h+1)-(u32)page+4095U)&~4095U;
        if(protect_page(page,span,3)){__atomic_store_n(&start_len,0,__ATOMIC_RELEASE);api.unlock(&identity_mutex);return -19;}
        h->notify=(u32)start_notify;h->reply=0;h->arg=0;
        __atomic_store_n(&h->id,AVAILABILITY,__ATOMIC_RELEASE);
    }
    api.unlock(&identity_mutex);return 0;
}
static int identity_start_status(int which){
    if(which==0)return (int)__atomic_load_n(&start_offers,__ATOMIC_ACQUIRE);
    if(which==1)return (int)__atomic_load_n(&start_sent,__ATOMIC_ACQUIRE);
    if(which==2)return start_last;
    if(which==3)return (int)start_offer_len;
    if(which>=16 && which<16+(int)sizeof start_offer)return start_offer[which-16];
    return -1;
}
static void connector_ccs(u16 a,u16 b,u32 c,void *d){(void)a;(void)b;(void)c;(void)d;connector=0;}
static void connector_ac(u16 a,u16 b,u32 c,void *d){(void)a;(void)b;(void)c;(void)d;connector=2;}
static void *info_value(u16 id,u16 type,u16 *n,void *key,int *more){
    if(more)*more=0;
    if(id==2)return &engine;
    if(id==6 || id==8)return display_name;
    if(id==11)return &connector;
    if(id==12)return &dc_w;
    if(id==14)return &ac_w;
    return info_lookup(id,type,n,key,more);
}
static void *status_value(u16 id,u16 type,u16 *n,void *key,int *more){return status_lookup(id,type,n,key,more);}
static Param parameter(u16 id,u16 type);
static const Param *identity_children(u16 id,u16 type,u16 *count,void *key,int *more){
    (void)type;(void)key;if(more)*more=0;
    if(id==20){*count=9;return info_copy;}
    if(id==21){*count=15;return status_copy;}
    if(id==WIRELESS_GROUP && stock_children){
        /* the stock group, as the OEM sets its used flags for this session, plus the theme flag and id */
        /* the stock group callbacks store the count as a 32-bit word (str), not a u16 */
        u32 n=0;const Param *stock=stock_children(id,type,(u16*)&n,key,more);
        if(!stock || n>WIRELESS_MAX){*count=(u16)n;return stock;}
        for(u32 i=0;i<n;i++)wireless_copy[i]=stock[i];
        wireless_copy[n]=parameter(5,12);wireless_copy[n+1]=parameter(6,10);
        *count=(u16)(n+2);if(more)*more=0;return wireless_copy;
    }
    return 0;
}
static void *identity_value(u16 id,u16 type,u16 *n,void *key,int *more){
    if(id==20){if(more)*more=0;return (void*)info_value;}
    if(id==21){if(more)*more=0;return (void*)status_value;}
    if(id==WIRELESS_GROUP && theme[0] && wireless_lookup){if(more)*more=0;return (void*)wireless_value;}
    return root_lookup(id,type,n,key,more);
}
static Param parameter(u16 id,u16 type){Param p={1,id,type,0,0,0,0,0};return p;}
static u32 identity_builder(u32 handle,u32 session,u32 a,u32 b,u32 command,void *table,u32 count,const char *name,Lookup lookup){
    if(!__atomic_load_n(&configured,__ATOMIC_ACQUIRE) || command!=0x1d01 || table!=root_table || count!=24)
        return raw_builder(handle,session,a,b,command,table,count,name,lookup);
    if(api.lock(&identity_mutex))return 0;
    Param root[24];for(u32 i=0;i<24;i++){
        root[i]=root_table[i];
        if((root[i].id==6 || root[i].id==7) && root[i].length && __atomic_load_n(&start_len,__ATOMIC_ACQUIRE)){
            stock_blob=(Blob)root[i].length;root[i].length=(u32)start_blob;
        }
        else if(root[i].id==20 || root[i].id==21){root[i].used=1;root[i].children=(u32)identity_children;}
        /* the theme rides on the stock wireless group: its used flag stays the OEM's */
        else if(root[i].id==WIRELESS_GROUP && theme[0] && wireless_lookup && root[i].children){
            stock_children=(Children)root[i].children;root[i].children=(u32)identity_children;
        }
    }
    u32 result=raw_builder(handle,session,a,b,command,root,24,name,identity_value);
    api.unlock(&identity_mutex);return result;
}
/* The patched entry's gate first falls through the original entry instruction. Arming
 * this aligned data word redirects it only after all bindings are ready. */
static Builder gate_original(Builder entry){
    if(!entry)return 0;
    u16 *p=(u16*)((u32)entry&~1U);
    if((p[0]&0xf800)!=0xf000 || (p[1]&0xd000)!=0x9000)return 0;
    u32 s=(p[0]>>10)&1,j1=(p[1]>>13)&1,j2=(p[1]>>11)&1;
    u32 bits=(s<<24)|((!(j1^s))<<23)|((!(j2^s))<<22)|((p[0]&1023)<<12)|((p[1]&2047)<<1);
    int delta=(int)(bits<<7)>>7;
    char *gate=(char*)p+4+delta;u32 *header=(u32*)(gate+16);
    if(header[0]!=0x45564731 || header[1]!=1 || header[2]<32 || header[2]>128 || header[3]!=0)return 0;
    hook_mailbox=&header[3];return (Builder)((u32)(gate+header[2])|1);
}
static int identity_bind(void *lib,void *libc,Builder entry){
    protect_page=dlsym(libc,"mprotect");if(!protect_page)return -18;
    raw_builder=gate_original(entry);if(!raw_builder)return -18;
    root_table=dlsym(lib,"iAP2IdenInfoMsgList");
    root_lookup=dlsym(lib,"_Z26iAP2ControlIden_GetPointerttPtPvPi");
    info_lookup=dlsym(lib,"_Z41iAP2ControlIden_VehicleInfoIdenGetPointerttPtPvPi");
    status_lookup=dlsym(lib,"iAP2ControlIden_VehicleStatusGetPointer");
    wireless_lookup=dlsym(lib,"iAP2ControlIden_WirelessGetPointer");   /* optional: no theme without it */
    const Param *(*get_info)(u32*)=dlsym(lib,"iAP2ControlIden_GetVehicleInfoParamList");
    const Param *(*get_status)(u32*)=dlsym(lib,"iAP2ControlIden_GetVehicleStatusParamList");
    if(!root_table || !root_lookup || !info_lookup || !status_lookup || !get_info || !get_status)return -18;
    u32 n=0;info_table=get_info(&n);if(n!=5 || !info_table)return -18;
    status_table=get_status(&n);if(n!=13 || !status_table)return -18;
    start_bind(lib);   /* optional: no CarPlayStartSession without it */
    return 0;
}
/* Before identity_configure: the theme asset id (e.g. "44C9FA31EC:985:19.0"), or len 0 for none. */
static int identity_theme(const char *id,u32 len){
    if(len>96 || (len && !string_ok(id,len)))return -12;
    for(u32 i=0;i<len;i++)if(id[i]<0x21 || id[i]>0x7e)return -12;
    if(api.lock(&identity_mutex))return -15;
    copy(theme,id,len);theme[len]=0;
    api.unlock(&identity_mutex);return len && !wireless_lookup?-18:0;
}
/* Before identity_configure: the engine type (0 gasoline, 1 diesel, 2 electric, 3 CNG), or -1 for none */
static int identity_engine(int type){
    if(type<-1 || type>3)return -12;
    if(type<0)engine_sent=0;else{engine_sent=1;engine=(u32)type;}
    return 0;
}
static int identity_configure(const char *name,u32 len,u32 dc,u32 ac){
    if(!hook_mailbox || !string_ok(name,len) || len>320 || !dc || dc>1000000 || !ac || ac>1000000)return -12;
    if(api.lock(&identity_mutex))return -15;
    copy(display_name,name,len);display_name[len]=0;dc_w=dc;ac_w=ac;
    for(u32 i=0;i<5;i++){
        info_copy[i]=info_table[i];
        if(info_copy[i].id==2 || info_copy[i].id==6 || info_copy[i].id==8){info_copy[i].used=1;info_copy[i].init=info_copy[i].length=info_copy[i].done=0;}
        if(info_copy[i].id==2 && !engine_sent)info_copy[i].used=0;
    }
    info_copy[5]=parameter(11,8);info_copy[5].init=(u32)connector_ccs;
    info_copy[6]=parameter(11,8);info_copy[6].init=(u32)connector_ac;
    info_copy[7]=parameter(12,6);info_copy[8]=parameter(14,6);
    for(u32 i=0;i<13;i++){status_copy[i]=status_table[i];u16 id=status_copy[i].id;if(id==3 || id==6 || id==11 || id==15)status_copy[i].used=1;}
    status_copy[13]=parameter(21,12);status_copy[14]=parameter(30,12);
    __atomic_store_n(&configured,1,__ATOMIC_RELEASE);
    int result=set_handler((u32)identity_builder);
    if(result)__atomic_store_n(&configured,0,__ATOMIC_RELEASE);
    api.unlock(&identity_mutex);return result;
}
