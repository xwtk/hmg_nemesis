package org.egmp.carplay.ev.app;
// SPDX-License-Identifier: GPL-3.0-or-later
/** What steady driving costs by speed, for Android Auto's energy model and for learning from it: a road load
 *  F = k (A + C v2) plus losses. k is set so that REF_MPS costs a given battery Wh/m. Approximate Ioniq 6 figures. */
public final class RoadModel {
    /** 2100 kg with driver, rolling resistance 0.008; Cd 0.21-0.22 x 2.3 m2 x air density / 2 */
    public static final double SHAPE_A=165,SHAPE_C=0.30,REF_MPS=110/3.6;
    /** assumed, not measured: inverter, motor and gears; the pack's resistance and voltage */
    static final double DRIVE_LOSS=0.07,DRIVE_IDLE_W=250,DRIVE_IDLE_W_PER_MPS=15,PACK_OHM=0.09,PACK_V=697;
    private RoadModel(){}
    public static double driveLoss(double wheelW,double mps){return DRIVE_IDLE_W+DRIVE_IDLE_W_PER_MPS*mps+DRIVE_LOSS*wheelW;}
    public static double packLoss(double w){return PACK_OHM*(w/PACK_V)*(w/PACK_V);}
    /** battery Wh per m at a steady speed, climate left out */
    public static double whPerM(double k,double v){
        double wheel=k*(SHAPE_A+SHAPE_C*v*v)*v,out=wheel+driveLoss(wheel,v);
        return (out+packLoss(out))/v/3600;
    }
    /** the k with which REF_MPS costs whPerM */
    public static double factor(double whPerM){
        double lo=0.2,hi=5;
        for(int i=0;i<50;i++){double mid=(lo+hi)/2;if(whPerM(mid,REF_MPS)<whPerM)lo=mid;else hi=mid;}
        return (lo+hi)/2;
    }
}
