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
    /** MIN_SCALE: learning never takes more than 10 % off the profile, so easy driving can't promise too much range */
    static final double MIN_SCALE=0.90,MAX_SCALE=1.35,READY_KM=30,READY_WH=5000,MEMORY_KM=1000;
    static final double WINDOW_KM=5,WINDOW_SOC=2.0,MIN_WH_KM=60,MAX_WH_KM=450;
    static final long GAP_NS=30000000000L;
    /** Android Auto's road load has a speed in it, so it learns apart: from windows averaging ROAD_KMH or more, each against
     *  what RoadModel expects at that speed. */
    static final double ROAD_KMH=70;
    private final File file;
    private final double baselineWhKm,capacityWh;
    double km,wh,roadKm,roadWh,roadExpected;
    private long startNs;
    private Double prevSoc,startSoc,startOdo;
    private long lastNs;
    private double auxWh;

    Calibration(File file,double baselineWhKm,double capacityWh){this.file=file;this.baselineWhKm=baselineWhKm;this.capacityWh=capacityWh;}

    static Calibration load(File file,double baselineWhKm,double capacityWh){
        Calibration c=new Calibration(file,baselineWhKm,capacityWh);c.read();return c;
    }
    /** what the file says now: the other phone's app may have learned since */
    private void read(){
        if(file!=null && file.isFile())try {
            JSONObject j=new JSONObject(VehicleSource.readFile(file.getPath()));
            double k=j.getDouble("km"),w=j.getDouble("wh");
            if(k>=0 && w>=0 && k<1e7 && w<1e9){km=k;wh=w;}
            double rk=j.optDouble("road_km",0),rw=j.optDouble("road_wh",0),re=j.optDouble("road_expected_wh",0);
            if(rk>=0 && rw>=0 && re>=0 && rk<1e7 && rw<1e9 && re<1e9){roadKm=rk;roadWh=rw;roadExpected=re;}
        } catch(Exception ignored){}
    }
    boolean ready(){return km>=READY_KM && wh>=READY_WH;}
    double target(){
        if(km<=0)return 1.0;
        double s=(wh/km)/baselineWhKm;
        return Math.max(MIN_SCALE,Math.min(MAX_SCALE,s));
    }
    double scale(){return ready()?target():1.0;}
    double roadScale(){
        if(roadKm<READY_KM || roadWh<READY_WH || roadExpected<=0)return 1.0;
        return Math.max(MIN_SCALE,Math.min(MAX_SCALE,roadWh/roadExpected));
    }
    private void road(double dist,double driveWh,double seconds){
        if(seconds<=0 || dist/seconds*3600<ROAD_KMH)return;
        roadKm+=dist;roadWh+=driveWh;
        roadExpected+=RoadModel.whPerM(RoadModel.factor(baselineWhKm/1000),dist*1000/seconds)*dist*1000;
        if(roadKm>MEMORY_KM){double f=MEMORY_KM/roadKm;roadKm*=f;roadWh*=f;roadExpected*=f;}
    }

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
                read();km+=dist;wh+=driveWh;
                if(km>MEMORY_KM){double f=MEMORY_KM/km;km*=f;wh*=f;}
                road(dist,driveWh,(now-startNs)/1e9);
                save();
                note=String.format(java.util.Locale.US,"calibration window km=%.1f soc_drop=%.1f aux_wh=%.0f wh_km=%.1f learned_km=%.0f learned_wh_km=%.1f target_scale=%.3f ready=%b kmh=%.0f road_km=%.0f road_scale=%.3f",dist,drop,auxWh,whKm,km,wh/km,target(),ready(),dist/((now-startNs)/3600e9),roadKm,roadScale());
            } else note=String.format(java.util.Locale.US,"calibration window discarded wh_km=%.1f km=%.1f",whKm,dist);
        }
        startSoc=soc;startOdo=odo;lastNs=startNs=now;auxWh=0;
        return note;
    }
    private void reset(){startSoc=null;startOdo=null;auxWh=0;}
    private void save(){
        if(file==null)return;
        try {
            JSONObject j=new JSONObject();j.put("km",km);j.put("wh",wh);j.put("baseline_wh_km",baselineWhKm);j.put("target_scale",target());
            j.put("road_km",roadKm);j.put("road_wh",roadWh);j.put("road_expected_wh",roadExpected);
            File tmp=new File(file.getPath()+".tmp");
            FileOutputStream out=new FileOutputStream(tmp);
            try{out.write(j.toString().getBytes("UTF-8"));out.getFD().sync();}finally{out.close();}
            if(!tmp.renameTo(file))tmp.delete();
        } catch(Exception ignored){}
    }
}
