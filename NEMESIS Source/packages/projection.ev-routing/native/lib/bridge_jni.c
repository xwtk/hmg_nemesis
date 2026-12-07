/* SPDX-License-Identifier: GPL-3.0-or-later */
#include <jni.h>
#include "bridge_core.c"
extern void *dlopen(const char *,int);
extern void *dlsym(void *,const char *);

#include "identity.c"
#include "rg.c"
/* The client's session at +0x14 (bin/livepatch, kind client, refuses a libiap2client that doesn't
 * keep it there), the handle in it at handle_offset (from the session cave's header). ARM32 only. */
static u32 session_from_client(jlong client){
    u32 pointer=(u32)client;
    if(!pointer || (pointer&3) || (client!=(jlong)pointer && client!=(jlong)(int)pointer))return 0;
    u32 native_session=*(u32*)(pointer+0x14);
    if(!native_session || (native_session&3))return 0;
    return *(u32*)(native_session+handle_offset);
}
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_open(JNIEnv *env,jclass cls){
    (void)env;(void)cls;
    if(api.context)return 0;
    void *lib=dlopen("/system/lib/libiap2session.so",2);
    void *c=dlopen("/system/lib/libc.so",2);
    if(!lib || !c)return -10;
    Api a;
    a.table=dlsym(lib,"iAP2VehicleStatusSendList");
    a.lookup=dlsym(lib,"iAP2ControlVehicleStatusGetUpdatesPointer");
    Builder entry=dlsym(lib,"iAP2SessionPacketMakePacketUsingParamListNew");
    int identity=identity_bind(lib,entry);if(identity)return identity;
    a.build=raw_builder;
    a.context=dlsym(lib,"iAP2SessionGetControlContext");
    a.send=dlsym(lib,"iAP2ControlSessionSendCmd");
    a.lock=dlsym(c,"pthread_mutex_lock");a.unlock=dlsym(c,"pthread_mutex_unlock");
    return bridge_bind(&a);
}
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_send(JNIEnv *env,jclass cls,jlong client,jintArray values,jbyteArray charging,jbyteArray consumption){
    (void)cls;
    if(!api.context)return -10;
    if(!__atomic_load_n(&configured,__ATOMIC_ACQUIRE))return -18;
    if(!values || !charging || !consumption)return -12;
    if((*env)->GetArrayLength(env,values)!=9)return -12;
    jsize n=(*env)->GetArrayLength(env,charging),m=(*env)->GetArrayLength(env,consumption);
    if(n<1 || n>=MAX_JSON || m<1 || m>=MAX_JSON)return -12;
    jint input[9];char charge[MAX_JSON],consume[MAX_JSON];
    (*env)->GetIntArrayRegion(env,values,0,9,input);
    if((*env)->ExceptionCheck(env))return -12;
    for(int i=0;i<9;i++)if(input[i]<0)return -12;
    (*env)->GetByteArrayRegion(env,charging,0,n,(jbyte*)charge);
    if((*env)->ExceptionCheck(env))return -12;
    (*env)->GetByteArrayRegion(env,consumption,0,m,(jbyte*)consume);
    if((*env)->ExceptionCheck(env))return -12;
    u32 handle=session_from_client(client);if(!handle)return -11;
    return bridge_send(handle,(const Sample*)input,charge,(u32)n,consume,(u32)m);
}
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_stop(JNIEnv *env,jclass cls,jlong client){
    (void)env;(void)cls;
    if(!api.context)return -10;
    return bridge_stop(session_from_client(client));
}
_Static_assert(sizeof(void*)==4,"HU ABI is ARM32");

/* Called only with the Java service lock held, after its subscription worker is
 * invalidated. This avoids dereferencing a client being torn down by the OEM.
 * The sender is synchronous; no sidecar callback remains queued on return. */
JNIEXPORT void JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_reset(JNIEnv *env,jclass cls){
    (void)env;(void)cls;
    for(u32 i=0;i<CONTEXTS;i++){ev_disable(i);states[i].key=0;states[i].original=0;states[i].original_count=0;keys[i]=0;handles[i]=0;}
}

JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_configure(JNIEnv *env,jclass cls,jbyteArray name,jint dc,jint ac){
    (void)cls;
    if(!api.context || !name)return -10;
    jsize n=(*env)->GetArrayLength(env,name);if(n<1 || n>320 || dc<1 || ac<1)return -12;
    char bytes[321];(*env)->GetByteArrayRegion(env,name,0,n,(jbyte*)bytes);
    if((*env)->ExceptionCheck(env))return -12;
    return identity_configure(bytes,(u32)n,(u32)dc,(u32)ac);
}
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_theme(JNIEnv *env,jclass cls,jbyteArray id){
    (void)cls;
    if(!api.context)return -10;
    jsize n=id?(*env)->GetArrayLength(env,id):0;if(n<0 || n>96)return -12;
    char bytes[97];if(n)(*env)->GetByteArrayRegion(env,id,0,n,(jbyte*)bytes);
    if((*env)->ExceptionCheck(env))return -12;
    return identity_theme(bytes,(u32)n);
}
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_engine(JNIEnv *env,jclass cls,jint type){
    (void)env;(void)cls;
    if(!api.context)return -10;
    return identity_engine(type);
}
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_connectors(JNIEnv *env,jclass cls,jint dc,jint ac){
    (void)env;(void)cls;
    if(!api.context)return -10;
    return identity_connectors(dc,ac);
}
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_startSession(JNIEnv *env,jclass cls,jbyteArray msg){
    (void)cls;
    if(!api.context)return -10;
    jsize n=msg?(*env)->GetArrayLength(env,msg):0;if(n<0 || n>START_MAX)return -12;
    unsigned char bytes[START_MAX];if(n)(*env)->GetByteArrayRegion(env,msg,0,n,(jbyte*)bytes);
    if((*env)->ExceptionCheck(env))return -12;
    return identity_start_session(bytes,(u32)n);
}
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_startSessionStatus(JNIEnv *env,jclass cls,jint which){
    (void)env;(void)cls;return identity_start_status(which);
}
JNIEXPORT void JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_shutdown(JNIEnv *env,jclass cls){
    Java_org_egmp_carplay_ev_app_NativeBridge_reset(env,cls);
    __atomic_store_n(&configured,0,__ATOMIC_RELEASE);
    if(slots){set_slot(0,0);set_slot(1,0);set_slot(2,0);}
    rg_clear();
}
/* automatic battery preconditioning (CarPlay): 1 gives slot 2 the parser's skipped parameters 22-26 (after the setting
 * ev_precondition, and only then does Java ask the phone for them), 0 takes it back: the cave runs the stock log line alone */
JNIEXPORT jint JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_precondition(JNIEnv *env,jclass cls,jint on){
    (void)env;(void)cls;
    if(!api.context || !slots)return -10;
    if(!on)rg_clear();
    set_slot(2,on?(u32)rg_param:0);return 0;
}
/* {seq, stopType (-1: none), dc (0 1), maxPowerW, arrivalWh}: what the phone last said about the next stop */
JNIEXPORT jintArray JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_rgEv(JNIEnv *env,jclass cls){
    (void)cls;
    jint v[5];rg_read(v);
    jintArray out=(*env)->NewIntArray(env,5);
    if(out)(*env)->SetIntArrayRegion(env,out,0,5,v);
    return out;
}
JNIEXPORT void JNICALL Java_org_egmp_carplay_ev_app_NativeBridge_rgClear(JNIEnv *env,jclass cls){
    (void)env;(void)cls;rg_clear();
}
/* ARM EABI helper emitted for zeroed table entries; no host libc dependency. */
void __aeabi_memclr(void *dest,u32 n){volatile unsigned char *p=dest;while(n--)*p++=0;}
