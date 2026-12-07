package org.egmp.carplay.ev.app;
// SPDX-License-Identifier: GPL-3.0-or-later
import android.os.IBinder;
import android.os.RemoteException;
import android.content.Intent;
import com.tcc.iap2.*;
import epp.ev.Ev;
import epp.ev.Mod;
/** Runs in Iap2ServerApp, where the OEM listener classes resolve. */
public final class AppProvider {
    private static AppProvider instance;
    private final Mod mod;
    private final Mod app;
    private final Object service;
    private final VehicleSource source;
    private final Subscription subscription=new Subscription();
    private IIap2Service binder;
    private Thread worker;
    private long workerToken;
    private boolean closed;
    private final IIap2Listener listener=new IIap2Listener.Stub(){
        public void connected(int component,String serial){subscription.connected(component);}
        public void disconnected(int component){Ev.rgStop("phone disconnected");if(subscription.disconnected(component))release();}
        public void notify(int what,int a,int b,Iap2NotiMsg msg){
            if(what==15)begin();
            else if(what==16){Ev.rgStop("session ended");subscription.stop();release();}
        }
    };
    private AppProvider(Mod mod,Mod app,Object service,String profile) throws Exception {
        this.mod=mod;this.app=app;this.service=service;source=new VehicleSource(service,profile);
    }
    public static synchronized void start(Mod mod,Mod app,Object service,String profile) throws Throwable {
        if(instance!=null)return;
        AppProvider next=new AppProvider(mod,app,service,profile);
        try {
        // Arm the verified native identification extension before registering.
        int opened=NativeBridge.open();if(opened!=0)throw new IllegalStateException("native open="+opened);
        // Optional CarPlay theme (setting carplay_theme); the EV vehicle identity below is unchanged by it.
        String theme=mod.settingString("carplay_theme","off").trim();
        if("off".equals(theme))theme="";
        // the whole "id:version:sdk": with the id alone (LIVI's form) the iPhone doesn't look the theme up (2026-11-08)
        int themed=NativeBridge.theme(theme.getBytes("UTF-8"));
        if(theme.length()>0)mod.log("CarPlayEV CarPlay theme "+theme+(themed==0?" in the wireless identification":" not set: "+themed));
        // Optional CarPlayStartSession (setting carplay_start_session): answer the phone's CarPlayAvailability
        if(mod.settingBoolean("carplay_start_session",false)){
            // at boot the hotspot may not be up yet: the watcher re-arms with its addresses
            java.util.List<String> ips=StartSession.addresses(StartSession.HOTSPOT);
            byte[] start=StartSession.build(mod,app.context,theme);
            int armed=start!=null?NativeBridge.startSession(start):-1;
            if(start==null || armed!=0){if(start!=null)mod.log("CarPlayStart not armed: "+armed);}
            else StartSession.watch(mod,app.context,theme,ips);
        }
        // experiment (setting carplay_engine): the theme 44C9FA31EC is for an ICE car (package.json vehicleType "ICE")
        String engine=mod.settingString("carplay_engine","electric").trim();
        if(!"electric".equals(engine)){
            int type="gasoline".equals(engine)?0:"none".equals(engine)?-1:2;
            int set=NativeBridge.engine(type);
            mod.log("CarPlayEV engine type in the identification: "+engine+(set==0?"":" (refused: "+set+")")+" (EV routing in Apple Maps needs electric)");
        }
        int ports=NativeBridge.connectors(next.source.dcType,next.source.acType);
        if(ports!=0)throw new IllegalStateException("native connectors="+ports);
        int configured=NativeBridge.configure(next.source.displayName.getBytes("UTF-8"),next.source.dcW,next.source.acW);
        if(configured!=0)throw new IllegalStateException("native identification="+configured);
        Object raw=Mod.call(app.classLoader,"iap2.service.on_bind",service,new Object[]{new Intent()});
        next.binder=IIap2Service.Stub.asInterface((IBinder)raw);
        Iap2ListenerInfo info=new Iap2ListenerInfo();info.onSetListenerName("CarPlayEV");info.onSetSupportType(0x100);
        instance=next;
        if(!next.binder.Iap2SvcInit(next.listener,info))throw new IllegalStateException("listener refused");
        } catch(Throwable failure){instance=null;next.close();throw failure;}
        mod.log("CarPlayEV semantic listener registered");
        mod.log("CarPlayEV consumption scale "+next.source.appliedScale+(next.source.appliedScale==1.0?" (profile values; learning)":" (learned from driving)"));
    }
    public static synchronized void stop(){if(instance!=null){instance.close();instance=null;}}
    private synchronized void begin(){
        final long token=subscription.start();if(token==0)return;
        if(worker!=null && worker.isAlive() && workerToken==token)return;
        if(worker!=null)worker.interrupt();workerToken=token;
        worker=new Thread(new Runnable(){public void run(){
            try {
                while(subscription.current(token) && mod.enabled()){
                    try {
                        VehicleSource.Snapshot snapshot=source.poll();
                        Object lock=Mod.get(app.classLoader,"iap2.service.native_lock",null);
                        synchronized(lock){
                            if(!subscription.current(token) || !mod.enabled())return;
                            long handle=((Number)Mod.get(app.classLoader,"iap2.service.native_handle",null)).longValue();
                            int rc=NativeBridge.send(handle,snapshot.values,snapshot.charging,snapshot.consumption);
                            if(snapshot.note!=null)mod.log("CarPlayEV "+snapshot.note);
                            mod.log("CarPlayEV native_send="+rc+" soc_e3="+snapshot.values[3]+" range_km="+snapshot.values[4]+" current_wh="+snapshot.values[2]+" min_wh="+snapshot.values[0]+" max_wh="+snapshot.values[1]+" full_range_km="+(snapshot.values[8]==1?String.valueOf(snapshot.values[6]):"omitted")+" auxiliary_w="+snapshot.auxiliaryW+" auxiliary_source="+snapshot.auxiliarySource+" warning="+snapshot.values[5]+" live="+snapshot.values[7]+" charging_model=12582922 consumption_model=12582921");
                        }
                    } catch(Throwable error){mod.error("CarPlayEV send (will retry while subscribed)",error);}
                    Thread.sleep(5000);
                }
            } catch(InterruptedException ended){Thread.currentThread().interrupt();}
        }},"CarPlayEV");worker.setDaemon(true);worker.start();
    }
    private void release(){
        try {
            Object lock=Mod.get(app.classLoader,"iap2.service.native_lock",null);
            synchronized(lock){NativeBridge.reset();}
        } catch(Throwable error){mod.error("CarPlayEV release",error);}
    }
    private synchronized void close(){
        if(closed)return;closed=true;Ev.rgStop("closing");subscription.close();if(worker!=null)worker.interrupt();release();
        try{Object lock=Mod.get(app.classLoader,"iap2.service.native_lock",null);synchronized(lock){NativeBridge.shutdown();}}catch(Throwable error){mod.error("native shutdown",error);}
        if(binder!=null)try{binder.Iap2SvcStopMain(listener);}catch(Throwable error){mod.error("listener unregister",error);}
    }
}
