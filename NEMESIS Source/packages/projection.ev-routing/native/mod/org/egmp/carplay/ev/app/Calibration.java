package org.egmp.carplay.ev.app;
// SPDX-License-Identifier: GPL-3.0-or-later
import java.io.*;
import org.json.*;
/** Learns one overall consumption scale from driving: SOC steps x usable capacity, minus the live
 *  auxiliary energy (Apple models that separately), over odometer distance. Windows run from one SOC
 *  step to another, so the 0.5 % display resolution adds no error. The ten consumption values have no
 *  known speed mapping, so all of them are scaled together. A learned scale is used only from the next
 *  start of the routing process, never mid-route: contract changes make Apple Maps re-plan. */
final class Calibration {
    static final double MIN_SCALE=0.75,MAX_SCALE=1.35,READY_KM=30,READY_WH=5000,MEMORY_KM=1000;
    static final double WINDOW_KM=5,WINDOW_SOC=2.0,MIN_WH_KM=60,MAX_WH_KM=450;
    static final long GAP_NS=30000000000L;
    private final File file;
    private final double baselineWhKm,capacityWh;
    double km,wh;
    private Double prevSoc,startSoc,startOdo;
    private long lastNs;
    private double auxWh;

    Calibration(File file,double baselineWhKm,double capacityWh){this.file=file;this.baselineWhKm=baselineWhKm;this.capacityWh=capacityWh;}

    static Calibration load(File file,double baselineWhKm,double capacityWh){
        Calibration c=new Calibration(file,baselineWhKm,capacityWh);
        if(file!=null && file.isFile())try {
            JSONObject j=new JSONObject(VehicleSource.readFile(file.getPath()));
            double k=j.getDouble("km"),w=j.getDouble("wh");
            if(k>=0 && w>=0 && k<1e7 && w<1e9){c.km=k;c.wh=w;}
        } catch(Exception ignored){}
        return c;
    }
    boolean ready(){return km>=READY_KM && wh>=READY_WH;}
    double target(){
        if(km<=0)return 1.0;
        double s=(wh/km)/baselineWhKm;
        return Math.max(MIN_SCALE,Math.min(MAX_SCALE,s));
    }
    double scale(){return ready()?target():1.0;}

    /** One poll's readings; returns a log line when a window closed, else null. */
    String observe(long now,Double soc,Double odo,double auxW){
        if(soc==null || odo==null || Double.isNaN(soc.doubleValue()) || Double.isNaN(odo.doubleValue())){reset();prevSoc=null;return null;}
        boolean edge=prevSoc!=null && soc.doubleValue()!=prevSoc.doubleValue();
        prevSoc=soc;
        if(startSoc!=null){
            long dt=now-lastNs;
            double dist=odo.doubleValue()-startOdo.doubleValue();
            if(dt<0 || dt>GAP_NS || soc.doubleValue()>startSoc.doubleValue() || dist<0 || dist>100)reset();
            else {auxWh+=auxW*dt/3600e9;lastNs=now;}
        }
        if(!edge)return null;
        String note=null;
        if(startSoc!=null){
            double drop=startSoc.doubleValue()-soc.doubleValue(),dist=odo.doubleValue()-startOdo.doubleValue();
            if(drop<WINDOW_SOC || dist<WINDOW_KM)return null;   // keep the window open
            double driveWh=drop/100.0*capacityWh-auxWh,whKm=driveWh/dist;
            if(whKm>=MIN_WH_KM && whKm<=MAX_WH_KM){
                km+=dist;wh+=driveWh;
                if(km>MEMORY_KM){double f=MEMORY_KM/km;km*=f;wh*=f;}
                save();
                note=String.format(java.util.Locale.US,"calibration window km=%.1f soc_drop=%.1f aux_wh=%.0f wh_km=%.1f learned_km=%.0f learned_wh_km=%.1f target_scale=%.3f ready=%b",dist,drop,auxWh,whKm,km,wh/km,target(),ready());
            } else note=String.format(java.util.Locale.US,"calibration window discarded wh_km=%.1f km=%.1f",whKm,dist);
        }
        startSoc=soc;startOdo=odo;lastNs=now;auxWh=0;
        return note;
    }
    private void reset(){startSoc=null;startOdo=null;auxWh=0;}
    private void save(){
        if(file==null)return;
        try {
            JSONObject j=new JSONObject();j.put("km",km);j.put("wh",wh);j.put("baseline_wh_km",baselineWhKm);j.put("target_scale",target());
            File tmp=new File(file.getPath()+".tmp");
            FileOutputStream out=new FileOutputStream(tmp);
            try{out.write(j.toString().getBytes("UTF-8"));out.getFD().sync();}finally{out.close();}
            if(!tmp.renameTo(file))tmp.delete();
        } catch(Exception ignored){}
    }
}
