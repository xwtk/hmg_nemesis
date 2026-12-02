.class final Lioniq6/cpclimate/CarClimate;
.super Ljava/lang/Thread;
.source "CarClimate.java"

# interfaces
.implements Lioniq6/cpclimate/VehicleState$Car;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/CarClimate$Temperatures;,
        Lioniq6/cpclimate/CarClimate$Body;
    }
.end annotation


# static fields
.field static final BCM:Ljava/lang/String; = "com.hkmc.micom.bcm"

.field static final BCM_IFACE:Ljava/lang/String; = "com.hkmc.bcm.IBCMService"

.field static final BCM_LAST_CALL:I = 0x37

.field static final BCM_LISTENER_IFACE:Ljava/lang/String; = "com.hkmc.bcm.IBCMListener"

.field static final DATC:Ljava/lang/String; = "com.hkmc.micom.datc"

.field static final DATC_IFACE:Ljava/lang/String; = "com.hkmc.datc.IDATCService"

.field static final F_AC:I = 0x9

.field static final F_AUTO:I = 0x8

.field static final F_DEFROST:I = 0xa

.field static final F_DRIVER_F:I = 0x2

.field static final F_FAN:I = 0x5

.field static final F_INTAKE:I = 0xb

.field static final F_MODE:I = 0x6

.field static final F_ON:I = 0xc

.field static final F_PASSENGER_RAW:I = 0x1d

.field static final F_SYNC:I = 0x16

.field static final LISTENER_IFACE:Ljava/lang/String; = "com.hkmc.datc.IDATCListener"

.field static final ON_DIGITAL_KEY_DATA:I = 0x25

.field static final ON_MODEM_INFO:I = 0x27

.field static final ON_TELE_HEATING:I = 0x14

.field static final ON_TEMPERATURES:I = 0x1

.field static final PERIOD_MS:J = 0x3e8L

.field static final USM:Ljava/lang/String; = "com.hkmc.micom.usm"

.field static final USM_IFACE:Ljava/lang/String; = "com.hkmc.usm.IUSMService"

.field static final VR_IFACE:Ljava/lang/String; = "com.hkmc.vr.IVRService"

.field static final VR_SERVICE:Ljava/lang/String; = "com.hkmc.vr"

.field static final WHEEL_PRESS_MS:J = 0xc8L

.field static final WHEEL_SETTLE_MS:J = 0x1f40L

.field static volatile ambientTest:Z

.field static final bcmListenerOk:Z

.field static final datcListenerOk:Z

.field static volatile rearDefrost:Z

.field static final txAmbBlue:I

.field static final txAmbGreen:I

.field static final txAmbRed:I

.field static final txDriverOnly:I

.field static final txDriverSeat:I

.field static final txGetAmbBlue:I

.field static final txGetAmbGreen:I

.field static final txGetAmbRed:I

.field static final txGetStatus:I

.field static final txPassengerSeat:I

.field static final txRear:I

.field static final txRearLeftSeat:I

.field static final txRearRightSeat:I

.field static final txRegisterBcm:I

.field static final txRegisterDatc:I

.field static final txSetDriverSeat:I

.field static final txSetFront:I

.field static final txSetPassengerSeat:I

.field static final txSetRearLeft:I

.field static final txSetRearRight:I

.field static final txSetStatus:I

.field static final txSetWheel:I

.field static final txUnit:I

.field static final txWheelStep1:I

.field static final txWheelStep2:I


# instance fields
.field private bcm:Landroid/os/IBinder;

.field private final body:Lioniq6/cpclimate/CarClimate$Body;

.field private final bodyToken:Landroid/os/Binder;

.field private bodyTried:Z

.field private final commands:Ljava/util/concurrent/LinkedBlockingQueue;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/concurrent/LinkedBlockingQueue<",
            "Lioniq6/cpclimate/ClimateMap$Command;",
            ">;"
        }
    .end annotation
.end field

.field private datc:Landroid/os/IBinder;

.field private failures:I

.field final lanes:[Lioniq6/cpclimate/VsChannel;

.field final out:Lioniq6/cpclimate/VsChannel$Log;

.field final state:[Lioniq6/cpclimate/VehicleState;

.field private final temps:Lioniq6/cpclimate/CarClimate$Temperatures;

.field private volatile unit:I

.field private volatile wheelPressedAt:J

.field private volatile wheelPressedFor:Z


# direct methods
.method static constructor <clinit>()V
    .registers 6

    .line 39
    const-string v0, "registerDATCListener"

    const-string v1, "(Lcom/hkmc/datc/IDATCListener;Landroid/os/IBinder;)V"

    const-string v2, "com.hkmc.datc.IDATCService"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txRegisterDatc:I

    .line 40
    const-string v0, "getTemperatureUnit"

    const-string v1, "()I"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txUnit:I

    .line 41
    const-string v0, "getDriverOnlyValue"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txDriverOnly:I

    .line 42
    const-string v0, "getVRClimateStatus"

    const-string v3, "(I)F"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txGetStatus:I

    .line 43
    const-string v0, "setVRClimateStatus"

    const-string v3, "(III)V"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txSetStatus:I

    .line 44
    const-string v0, "setFrontClimateControl"

    const-string v3, "(II)V"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txSetFront:I

    .line 45
    const-string v0, "getFrontSeatHeat_DrvState"

    const-string v2, "com.hkmc.usm.IUSMService"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txDriverSeat:I

    .line 46
    const-string v0, "getFrontSeatHeat_AstState"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txPassengerSeat:I

    .line 47
    const-string v0, "setFrontSeatHeatDrvStep"

    const-string v3, "(I)V"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txSetDriverSeat:I

    .line 48
    const-string v0, "setFrontSeatHeatAstStep"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txSetPassengerSeat:I

    .line 49
    const-string v0, "com.hkmc.vr.IVRService"

    const-string v4, "set_RrDefogger_Cmd_AVN"

    invoke-static {v0, v4, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txRear:I

    .line 50
    const-string v0, "registerBCMListener"

    const-string v4, "(Lcom/hkmc/bcm/IBCMListener;Landroid/os/IBinder;)V"

    const-string v5, "com.hkmc.bcm.IBCMService"

    invoke-static {v5, v0, v4}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txRegisterBcm:I

    .line 52
    const-string v0, "setDualLight_BottomRed"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txAmbRed:I

    .line 53
    const-string v0, "setDualLight_BottomGreen"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txAmbGreen:I

    .line 54
    const-string v0, "setDualLight_BottomBlue"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txAmbBlue:I

    .line 55
    const-string v0, "getDualLight_BottomRed"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txGetAmbRed:I

    .line 56
    const-string v0, "getDualLight_BottomGreen"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txGetAmbGreen:I

    .line 57
    const-string v0, "getDualLight_BottomBlue"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txGetAmbBlue:I

    .line 65
    const-string v0, "getRearSeatHeat_LeftState"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txRearLeftSeat:I

    .line 66
    const-string v0, "getRearSeatHeat_RightState"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txRearRightSeat:I

    .line 67
    const-string v0, "setRearSeatHeatLeftStep"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txSetRearLeft:I

    .line 68
    const-string v0, "setRearSeatHeatRightStep"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txSetRearRight:I

    .line 69
    const-string v0, "getSWRC_SteeringwheelHeatIndStep1"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txWheelStep1:I

    .line 70
    const-string v0, "getSWRC_SteeringwheelHeatIndStep2"

    invoke-static {v2, v0, v1}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txWheelStep2:I

    .line 72
    const-string v0, "setSWRC_SteeringwheelWarmerSet"

    invoke-static {v2, v0, v3}, Lioniq6/cpclimate/CarApi;->code(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I

    move-result v0

    sput v0, Lioniq6/cpclimate/CarClimate;->txSetWheel:I

    .line 74
    const-string v0, "com.hkmc.datc.IDATCListener"

    invoke-static {v0}, Lioniq6/cpclimate/CarApi;->fingerprint(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    const-string v1, "8a834814775381cc8a77646c06710f8483a5b4b0bb309d49bc2c742719781d0c"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    sput-boolean v0, Lioniq6/cpclimate/CarClimate;->datcListenerOk:Z

    .line 75
    const-string v0, "com.hkmc.bcm.IBCMListener"

    invoke-static {v0}, Lioniq6/cpclimate/CarApi;->fingerprint(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    const-string v1, "b5a76b60550eed8c576003be0018d2cc00cd893b1d71d5872d4e53a966f4b861"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    sput-boolean v0, Lioniq6/cpclimate/CarClimate;->bcmListenerOk:Z

    return-void
.end method

.method constructor <init>([Lioniq6/cpclimate/VehicleState;[Lioniq6/cpclimate/VsChannel;Lioniq6/cpclimate/VsChannel$Log;)V
    .registers 5

    .line 169
    const-string v0, "cp-climate-car"

    invoke-direct {p0, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    .line 81
    new-instance v0, Lioniq6/cpclimate/CarClimate$Temperatures;

    invoke-direct {v0}, Lioniq6/cpclimate/CarClimate$Temperatures;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/CarClimate;->temps:Lioniq6/cpclimate/CarClimate$Temperatures;

    const/4 v0, -0x1

    .line 83
    iput v0, p0, Lioniq6/cpclimate/CarClimate;->unit:I

    .line 84
    new-instance v0, Ljava/util/concurrent/LinkedBlockingQueue;

    invoke-direct {v0}, Ljava/util/concurrent/LinkedBlockingQueue;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/CarClimate;->commands:Ljava/util/concurrent/LinkedBlockingQueue;

    .line 85
    new-instance v0, Lioniq6/cpclimate/CarClimate$Body;

    invoke-direct {v0}, Lioniq6/cpclimate/CarClimate$Body;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/CarClimate;->body:Lioniq6/cpclimate/CarClimate$Body;

    .line 86
    new-instance v0, Landroid/os/Binder;

    invoke-direct {v0}, Landroid/os/Binder;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/CarClimate;->bodyToken:Landroid/os/Binder;

    .line 170
    iput-object p1, p0, Lioniq6/cpclimate/CarClimate;->state:[Lioniq6/cpclimate/VehicleState;

    .line 171
    iput-object p2, p0, Lioniq6/cpclimate/CarClimate;->lanes:[Lioniq6/cpclimate/VsChannel;

    .line 172
    iput-object p3, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    const/4 p1, 0x1

    .line 173
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/CarClimate;->setDaemon(Z)V

    return-void
.end method

.method static synthetic access$000(Lioniq6/cpclimate/CarClimate;)Ljava/util/concurrent/LinkedBlockingQueue;
    .registers 1

    .line 19
    iget-object p0, p0, Lioniq6/cpclimate/CarClimate;->commands:Ljava/util/concurrent/LinkedBlockingQueue;

    return-object p0
.end method

.method static ambientHex()Ljava/lang/String;
    .registers 7

    const/4 v0, 0x0

    .line 538
    :try_start_1
    const-string v1, "com.hkmc.micom.usm"

    invoke-static {v1}, Lioniq6/cpclimate/CarClimate;->service(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object v1

    if-nez v1, :cond_a

    return-object v0

    .line 540
    :cond_a
    sget v2, Lioniq6/cpclimate/CarClimate;->txGetAmbRed:I

    invoke-static {v1, v2}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result v2

    sget v3, Lioniq6/cpclimate/CarClimate;->txGetAmbGreen:I

    invoke-static {v1, v3}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result v3

    sget v4, Lioniq6/cpclimate/CarClimate;->txGetAmbBlue:I

    invoke-static {v1, v4}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result v1

    if-ltz v2, :cond_49

    const/16 v4, 0xff

    if-gt v2, v4, :cond_49

    if-ltz v3, :cond_49

    if-gt v3, v4, :cond_49

    if-ltz v1, :cond_49

    if-le v1, v4, :cond_2b

    goto :goto_49

    .line 542
    :cond_2b
    const-string v4, "#%02X%02X%02X"

    invoke-static {v2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    invoke-static {v3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v1

    const/4 v5, 0x3

    new-array v5, v5, [Ljava/lang/Object;

    const/4 v6, 0x0

    aput-object v2, v5, v6

    const/4 v2, 0x1

    aput-object v3, v5, v2

    const/4 v2, 0x2

    aput-object v1, v5, v2

    invoke-static {v4, v5}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0
    :try_end_49
    .catchall {:try_start_1 .. :try_end_49} :catchall_49

    :catchall_49
    :cond_49
    :goto_49
    return-object v0
.end method

.method static calls()Ljava/lang/String;
    .registers 12

    .line 329
    sget v0, Lioniq6/cpclimate/CarClimate;->txRegisterDatc:I

    sget v1, Lioniq6/cpclimate/CarClimate;->txUnit:I

    sget v2, Lioniq6/cpclimate/CarClimate;->txDriverOnly:I

    sget v3, Lioniq6/cpclimate/CarClimate;->txGetStatus:I

    sget v4, Lioniq6/cpclimate/CarClimate;->txSetStatus:I

    sget v5, Lioniq6/cpclimate/CarClimate;->txSetFront:I

    sget v6, Lioniq6/cpclimate/CarClimate;->txDriverSeat:I

    sget v7, Lioniq6/cpclimate/CarClimate;->txPassengerSeat:I

    sget v8, Lioniq6/cpclimate/CarClimate;->txSetDriverSeat:I

    sget v9, Lioniq6/cpclimate/CarClimate;->txSetPassengerSeat:I

    sget v10, Lioniq6/cpclimate/CarClimate;->txRear:I

    sget v11, Lioniq6/cpclimate/CarClimate;->txRegisterBcm:I

    filled-new-array/range {v0 .. v11}, [I

    move-result-object v0

    const/16 v1, 0xc

    .line 331
    new-array v2, v1, [I

    fill-array-data v2, :array_86

    .line 332
    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "car calls"

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const/4 v4, 0x1

    const/4 v5, 0x0

    const/4 v6, 0x0

    const/4 v7, 0x1

    :goto_2e
    if-ge v6, v1, :cond_55

    if-nez v6, :cond_35

    .line 335
    const-string v8, " "

    goto :goto_37

    :cond_35
    const-string v8, ","

    :goto_37
    invoke-virtual {v3, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    aget v8, v0, v6

    if-gez v8, :cond_41

    const-string v8, "missing"

    goto :goto_45

    :cond_41
    invoke-static {v8}, Ljava/lang/Integer;->toHexString(I)Ljava/lang/String;

    move-result-object v8

    :goto_45
    invoke-virtual {v3, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 336
    aget v8, v0, v6

    aget v9, v2, v6

    if-ne v8, v9, :cond_50

    const/4 v8, 0x1

    goto :goto_51

    :cond_50
    const/4 v8, 0x0

    :goto_51
    and-int/2addr v7, v8

    add-int/lit8 v6, v6, 0x1

    goto :goto_2e

    :cond_55
    if-eqz v7, :cond_5a

    .line 338
    const-string v0, " (as the Ioniq 6\'s)"

    goto :goto_5c

    :cond_5a
    const-string v0, " (NOT the Ioniq 6\'s numbers)"

    :goto_5c
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "; DATC listener "

    .line 339
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-boolean v0, Lioniq6/cpclimate/CarClimate;->datcListenerOk:Z

    const-string v1, "verified"

    const-string v2, "differs, not registered"

    if-eqz v0, :cond_6e

    move-object v0, v1

    goto :goto_6f

    :cond_6e
    move-object v0, v2

    :goto_6f
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, ", BCM listener "

    .line 340
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-boolean v0, Lioniq6/cpclimate/CarClimate;->bcmListenerOk:Z

    if-eqz v0, :cond_7c

    goto :goto_7d

    :cond_7c
    move-object v1, v2

    :goto_7d
    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0

    nop

    :array_86
    .array-data 4
        0x1
        0x3
        0x27
        0x29
        0x28
        0x41
        0x247
        0x248
        0xd5
        0xd6
        0xf
        0x1
    .end array-data
.end method

.method static clamp(I)I
    .registers 2

    if-gez p0, :cond_4

    const/4 p0, 0x0

    return p0

    :cond_4
    const/16 v0, 0xff

    if-le p0, v0, :cond_9

    return v0

    :cond_9
    return p0
.end method

.method static describe(Lioniq6/cpclimate/ClimateMap$Reading;)Ljava/lang/String;
    .registers 3

    .line 583
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "on "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    float-to-int v1, v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " auto "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->auto:F

    float-to-int v1, v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " ac "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->ac:F

    float-to-int v1, v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " defrost "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->defrost:F

    float-to-int v1, v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " intake "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->intake:F

    float-to-int v1, v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " sync "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->sync:F

    float-to-int v1, v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " driverOnly "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverOnly:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " unit "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->unit:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " fan "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->fan:F

    float-to-int v1, v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " mode "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->mode:F

    float-to-int v1, v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " driver "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverF:F

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(F)Ljava/lang/StringBuilder;

    const-string v1, "F/"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverC:F

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(F)Ljava/lang/StringBuilder;

    const-string v1, "C ("

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverState:I

    .line 585
    invoke-static {v1}, Ljava/lang/Integer;->toHexString(I)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, ") passenger raw "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerRaw:F

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(F)Ljava/lang/StringBuilder;

    const-string v1, " "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerC:F

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(F)Ljava/lang/StringBuilder;

    const-string v1, "C/"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerF:F

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(F)Ljava/lang/StringBuilder;

    const-string v1, "F ("

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerState:I

    .line 586
    invoke-static {v1}, Ljava/lang/Integer;->toHexString(I)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, ") seats "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverSeat:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, "/"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerSeat:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " rear defroster "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget p0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->rearDefog:I

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static parseColor(Ljava/lang/Object;)[I
    .registers 4

    .line 550
    instance-of v0, p0, Ljava/lang/String;

    const/4 v1, 0x0

    if-nez v0, :cond_6

    return-object v1

    .line 551
    :cond_6
    check-cast p0, Ljava/lang/String;

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 552
    const-string v0, "#"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_19

    const/4 v0, 0x1

    invoke-virtual {p0, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p0

    .line 553
    :cond_19
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/4 v2, 0x6

    if-eq v0, v2, :cond_21

    return-object v1

    :cond_21
    const/16 v0, 0x10

    .line 555
    :try_start_23
    invoke-static {p0, v0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;I)I

    move-result p0

    shr-int/lit8 v0, p0, 0x10

    and-int/lit16 v0, v0, 0xff

    shr-int/lit8 v2, p0, 0x8

    and-int/lit16 v2, v2, 0xff

    and-int/lit16 p0, p0, 0xff

    .line 556
    filled-new-array {v0, v2, p0}, [I

    move-result-object p0
    :try_end_35
    .catch Ljava/lang/NumberFormatException; {:try_start_23 .. :try_end_35} :catch_36

    return-object p0

    :catch_36
    return-object v1
.end method

.method static seat(Landroid/os/IBinder;I)I
    .registers 6

    const/4 v0, -0x1

    if-gez p1, :cond_4

    return v0

    .line 564
    :cond_4
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v1

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v2

    .line 566
    :try_start_c
    const-string v3, "com.hkmc.usm.IUSMService"

    invoke-virtual {v1, v3}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    const/4 v3, 0x0

    .line 567
    invoke-interface {p0, p1, v1, v2, v3}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 568
    invoke-virtual {v2}, Landroid/os/Parcel;->readException()V

    .line 569
    invoke-virtual {v2}, Landroid/os/Parcel;->readInt()I

    move-result p0
    :try_end_1c
    .catchall {:try_start_c .. :try_end_1c} :catchall_23

    .line 573
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 574
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    return p0

    .line 573
    :catchall_23
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 574
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    return v0
.end method

.method static service(Ljava/lang/String;)Landroid/os/IBinder;
    .registers 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 579
    const-string v0, "android.os.ServiceManager"

    invoke-static {v0}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v0

    const/4 v1, 0x1

    new-array v2, v1, [Ljava/lang/Class;

    const-class v3, Ljava/lang/String;

    const/4 v4, 0x0

    aput-object v3, v2, v4

    const-string v3, "getService"

    invoke-virtual {v0, v3, v2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    new-array v1, v1, [Ljava/lang/Object;

    aput-object p0, v1, v4

    const/4 p0, 0x0

    invoke-virtual {v0, p0, v1}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/os/IBinder;

    return-object p0
.end method

.method private static wheelButton(Landroid/os/IBinder;I)V
    .registers 5
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 519
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v0

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v1

    .line 521
    :try_start_8
    const-string v2, "com.hkmc.usm.IUSMService"

    invoke-virtual {v0, v2}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    .line 522
    invoke-virtual {v0, p1}, Landroid/os/Parcel;->writeInt(I)V

    .line 523
    sget p1, Lioniq6/cpclimate/CarClimate;->txSetWheel:I

    const/4 v2, 0x0

    invoke-interface {p0, p1, v0, v1, v2}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 524
    invoke-virtual {v1}, Landroid/os/Parcel;->readException()V
    :try_end_19
    .catchall {:try_start_8 .. :try_end_19} :catchall_20

    .line 526
    invoke-virtual {v0}, Landroid/os/Parcel;->recycle()V

    .line 527
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    return-void

    :catchall_20
    move-exception p0

    .line 526
    invoke-virtual {v0}, Landroid/os/Parcel;->recycle()V

    .line 527
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 528
    throw p0
.end method

.method static wheelOn(Landroid/os/IBinder;)I
    .registers 3

    .line 477
    sget v0, Lioniq6/cpclimate/CarClimate;->txWheelStep1:I

    invoke-static {p0, v0}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result v0

    sget v1, Lioniq6/cpclimate/CarClimate;->txWheelStep2:I

    invoke-static {p0, v1}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result p0

    if-gez v0, :cond_12

    if-gez p0, :cond_12

    const/4 p0, -0x1

    return p0

    :cond_12
    if-gtz v0, :cond_19

    if-lez p0, :cond_17

    goto :goto_19

    :cond_17
    const/4 p0, 0x0

    return p0

    :cond_19
    :goto_19
    const/4 p0, 0x1

    return p0
.end method


# virtual methods
.method driverOnly()I
    .registers 7

    .line 403
    sget v0, Lioniq6/cpclimate/CarClimate;->txDriverOnly:I

    const/4 v1, -0x1

    if-gez v0, :cond_6

    return v1

    .line 404
    :cond_6
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v2

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v3

    .line 406
    :try_start_e
    const-string v4, "com.hkmc.datc.IDATCService"

    invoke-virtual {v2, v4}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    .line 407
    iget-object v4, p0, Lioniq6/cpclimate/CarClimate;->datc:Landroid/os/IBinder;

    const/4 v5, 0x0

    invoke-interface {v4, v0, v2, v3, v5}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 408
    invoke-virtual {v3}, Landroid/os/Parcel;->readException()V

    .line 409
    invoke-virtual {v3}, Landroid/os/Parcel;->readInt()I

    move-result v0
    :try_end_20
    .catchall {:try_start_e .. :try_end_20} :catchall_27

    .line 413
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 414
    invoke-virtual {v3}, Landroid/os/Parcel;->recycle()V

    return v0

    .line 413
    :catchall_27
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 414
    invoke-virtual {v3}, Landroid/os/Parcel;->recycle()V

    return v1
.end method

.method public phoneWrote(Ljava/util/Map;Ljava/util/Map;)V
    .registers 9
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 178
    iget v0, p0, Lioniq6/cpclimate/CarClimate;->unit:I

    invoke-static {p1, p2, v0}, Lioniq6/cpclimate/ClimateMap;->commands(Ljava/util/Map;Ljava/util/Map;I)Ljava/util/List;

    move-result-object p2

    .line 179
    sget-boolean v0, Lioniq6/cpclimate/CarClimate;->rearDefrost:Z

    if-nez v0, :cond_23

    .line 180
    invoke-interface {p2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_e
    :goto_e
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_23

    .line 181
    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lioniq6/cpclimate/ClimateMap$Command;

    iget v1, v1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    const/4 v2, 0x3

    if-ne v1, v2, :cond_e

    invoke-interface {v0}, Ljava/util/Iterator;->remove()V

    goto :goto_e

    :cond_23
    const-wide/16 v0, 0x51c

    .line 184
    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-interface {p1, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    if-eqz v0, :cond_78

    .line 186
    invoke-static {v0}, Lioniq6/cpclimate/CarClimate;->parseColor(Ljava/lang/Object;)[I

    move-result-object v1

    if-nez v1, :cond_4e

    .line 187
    iget-object v1, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "AMBIENT ignored: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v3, " is not #RRGGBB"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_78

    .line 188
    :cond_4e
    sget-boolean v2, Lioniq6/cpclimate/CarClimate;->ambientTest:Z

    if-nez v2, :cond_66

    iget-object v1, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "AMBIENT test is off, not sending "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_78

    .line 189
    :cond_66
    new-instance v2, Lioniq6/cpclimate/ClimateMap$Command;

    const/4 v3, 0x0

    aget v3, v1, v3

    const/4 v4, 0x1

    aget v4, v1, v4

    const/4 v5, 0x2

    aget v1, v1, v5

    const/4 v5, 0x4

    invoke-direct {v2, v5, v3, v4, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {p2, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 191
    :cond_78
    :goto_78
    invoke-interface {p2}, Ljava/util/List;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_af

    if-nez v0, :cond_af

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "nothing "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {p1}, Ljava/util/Map;->keySet()Ljava/util/Set;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/VehicleState;->often(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_af

    iget-object v0, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "CAR nothing to send for "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {p1}, Ljava/util/Map;->keySet()Ljava/util/Set;

    move-result-object p1

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {v0, p1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 192
    :cond_af
    iget-object p1, p0, Lioniq6/cpclimate/CarClimate;->commands:Ljava/util/concurrent/LinkedBlockingQueue;

    invoke-virtual {p1, p2}, Ljava/util/concurrent/LinkedBlockingQueue;->addAll(Ljava/util/Collection;)Z

    return-void
.end method

.method pressRear(I)Z
    .registers 8
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 256
    sget v0, Lioniq6/cpclimate/CarClimate;->txRear:I

    if-ltz v0, :cond_40

    .line 257
    const-string v1, "com.hkmc.vr"

    invoke-static {v1}, Lioniq6/cpclimate/CarClimate;->service(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object v1

    if-eqz v1, :cond_38

    .line 259
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v2

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v3

    .line 261
    :try_start_14
    const-string v4, "com.hkmc.vr.IVRService"

    invoke-virtual {v2, v4}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    const/4 v4, 0x0

    const/4 v5, 0x1

    if-ne p1, v5, :cond_1f

    const/4 p1, 0x1

    goto :goto_20

    :cond_1f
    const/4 p1, 0x0

    .line 262
    :goto_20
    invoke-virtual {v2, p1}, Landroid/os/Parcel;->writeInt(I)V

    .line 263
    invoke-interface {v1, v0, v2, v3, v4}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 264
    invoke-virtual {v3}, Landroid/os/Parcel;->readException()V
    :try_end_29
    .catchall {:try_start_14 .. :try_end_29} :catchall_30

    .line 266
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 267
    invoke-virtual {v3}, Landroid/os/Parcel;->recycle()V

    return v5

    :catchall_30
    move-exception p1

    .line 266
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 267
    invoke-virtual {v3}, Landroid/os/Parcel;->recycle()V

    .line 268
    throw p1

    .line 258
    :cond_38
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "no com.hkmc.vr"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 256
    :cond_40
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "this firmware has no set_RrDefogger_Cmd_AVN(int)"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method read()Lioniq6/cpclimate/ClimateMap$Reading;
    .registers 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 344
    sget v0, Lioniq6/cpclimate/CarClimate;->txGetStatus:I

    const/4 v1, 0x0

    if-gez v0, :cond_6

    return-object v1

    .line 345
    :cond_6
    iget-object v0, p0, Lioniq6/cpclimate/CarClimate;->datc:Landroid/os/IBinder;

    if-nez v0, :cond_20

    .line 346
    const-string v0, "com.hkmc.micom.datc"

    invoke-static {v0}, Lioniq6/cpclimate/CarClimate;->service(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object v0

    iput-object v0, p0, Lioniq6/cpclimate/CarClimate;->datc:Landroid/os/IBinder;

    if-nez v0, :cond_15

    return-object v1

    .line 348
    :cond_15
    sget-boolean v1, Lioniq6/cpclimate/CarClimate;->datcListenerOk:Z

    if-eqz v1, :cond_20

    sget v1, Lioniq6/cpclimate/CarClimate;->txRegisterDatc:I

    if-ltz v1, :cond_20

    invoke-virtual {p0, v0}, Lioniq6/cpclimate/CarClimate;->register(Landroid/os/IBinder;)V

    .line 350
    :cond_20
    new-instance v0, Lioniq6/cpclimate/ClimateMap$Reading;

    invoke-direct {v0}, Lioniq6/cpclimate/ClimateMap$Reading;-><init>()V

    const/16 v1, 0xc

    .line 351
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    const/16 v1, 0x8

    .line 352
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->auto:F

    const/16 v1, 0x9

    .line 353
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->ac:F

    const/16 v1, 0xa

    .line 354
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->defrost:F

    const/16 v1, 0xb

    .line 355
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->intake:F

    const/4 v1, 0x5

    .line 356
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->fan:F

    const/4 v1, 0x6

    .line 357
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->mode:F

    const/4 v1, 0x2

    .line 358
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverF:F

    const/16 v1, 0x1d

    .line 359
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerRaw:F

    const/16 v1, 0x16

    .line 360
    invoke-virtual {p0, v1}, Lioniq6/cpclimate/CarClimate;->status(I)F

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->sync:F

    .line 361
    invoke-virtual {p0}, Lioniq6/cpclimate/CarClimate;->temperatureUnit()I

    move-result v1

    iput v1, p0, Lioniq6/cpclimate/CarClimate;->unit:I

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->unit:I

    .line 362
    invoke-virtual {p0}, Lioniq6/cpclimate/CarClimate;->driverOnly()I

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverOnly:I

    .line 363
    iget-object v1, p0, Lioniq6/cpclimate/CarClimate;->temps:Lioniq6/cpclimate/CarClimate$Temperatures;

    iget v1, v1, Lioniq6/cpclimate/CarClimate$Temperatures;->driverC:F

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverC:F

    .line 364
    iget-object v1, p0, Lioniq6/cpclimate/CarClimate;->temps:Lioniq6/cpclimate/CarClimate$Temperatures;

    iget v1, v1, Lioniq6/cpclimate/CarClimate$Temperatures;->driverState:I

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverState:I

    .line 365
    iget-object v1, p0, Lioniq6/cpclimate/CarClimate;->temps:Lioniq6/cpclimate/CarClimate$Temperatures;

    iget v1, v1, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerC:F

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerC:F

    .line 366
    iget-object v1, p0, Lioniq6/cpclimate/CarClimate;->temps:Lioniq6/cpclimate/CarClimate$Temperatures;

    iget v1, v1, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerF:F

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerF:F

    .line 367
    iget-object v1, p0, Lioniq6/cpclimate/CarClimate;->temps:Lioniq6/cpclimate/CarClimate$Temperatures;

    iget v1, v1, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerState:I

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerState:I

    .line 368
    const-string v1, "com.hkmc.micom.usm"

    invoke-static {v1}, Lioniq6/cpclimate/CarClimate;->service(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object v1

    if-eqz v1, :cond_d0

    .line 370
    sget v2, Lioniq6/cpclimate/CarClimate;->txDriverSeat:I

    invoke-static {v1, v2}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result v2

    iput v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverSeat:I

    .line 371
    sget v2, Lioniq6/cpclimate/CarClimate;->txPassengerSeat:I

    invoke-static {v1, v2}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result v2

    iput v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerSeat:I

    .line 372
    sget-boolean v2, Lioniq6/cpclimate/ClimateMap;->extras:Z

    if-eqz v2, :cond_d0

    .line 373
    sget v2, Lioniq6/cpclimate/CarClimate;->txRearLeftSeat:I

    invoke-static {v1, v2}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result v2

    iput v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearLeftSeat:I

    .line 374
    sget v2, Lioniq6/cpclimate/CarClimate;->txRearRightSeat:I

    invoke-static {v1, v2}, Lioniq6/cpclimate/CarClimate;->seat(Landroid/os/IBinder;I)I

    move-result v2

    iput v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearRightSeat:I

    .line 375
    invoke-static {v1}, Lioniq6/cpclimate/CarClimate;->wheelOn(Landroid/os/IBinder;)I

    move-result v1

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->wheel:I

    .line 378
    :cond_d0
    sget-boolean v1, Lioniq6/cpclimate/CarClimate;->rearDefrost:Z

    if-eqz v1, :cond_dd

    .line 379
    invoke-virtual {p0}, Lioniq6/cpclimate/CarClimate;->watchBody()V

    .line 380
    iget-object v1, p0, Lioniq6/cpclimate/CarClimate;->body:Lioniq6/cpclimate/CarClimate$Body;

    iget v1, v1, Lioniq6/cpclimate/CarClimate$Body;->defogger:I

    iput v1, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearDefog:I

    :cond_dd
    return-object v0
.end method

.method register(Landroid/os/IBinder;)V
    .registers 7

    const-string v0, "CAR temperature listener not registered: "

    .line 386
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v1

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v2

    .line 388
    :try_start_a
    const-string v3, "com.hkmc.datc.IDATCService"

    invoke-virtual {v1, v3}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    .line 389
    iget-object v3, p0, Lioniq6/cpclimate/CarClimate;->temps:Lioniq6/cpclimate/CarClimate$Temperatures;

    invoke-virtual {v1, v3}, Landroid/os/Parcel;->writeStrongBinder(Landroid/os/IBinder;)V

    .line 390
    new-instance v3, Landroid/os/Binder;

    invoke-direct {v3}, Landroid/os/Binder;-><init>()V

    invoke-virtual {v1, v3}, Landroid/os/Parcel;->writeStrongBinder(Landroid/os/IBinder;)V

    .line 391
    sget v3, Lioniq6/cpclimate/CarClimate;->txRegisterDatc:I

    const/4 v4, 0x0

    invoke-interface {p1, v3, v1, v2, v4}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 392
    invoke-virtual {v2}, Landroid/os/Parcel;->readException()V

    .line 393
    iget-object p1, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v3, "CAR temperature listener registered"

    invoke-interface {p1, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_2c
    .catchall {:try_start_a .. :try_end_2c} :catchall_33

    .line 397
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 398
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    return-void

    :catchall_33
    move-exception p1

    .line 395
    :try_start_34
    iget-object v3, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {v3, p1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_45
    .catchall {:try_start_34 .. :try_end_45} :catchall_4c

    .line 397
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 398
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    return-void

    :catchall_4c
    move-exception p1

    .line 397
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 398
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 399
    throw p1
.end method

.method public run()V
    .registers 12

    .line 302
    iget-object v0, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "CAR reader and sender started; "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Lioniq6/cpclimate/CarClimate;->calls()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-interface {v0, v1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 303
    invoke-virtual {p0}, Lioniq6/cpclimate/CarClimate;->startSender()V

    const/4 v0, 0x0

    move-object v1, v0

    :cond_1c
    :goto_1c
    const-wide/16 v2, 0x3e8

    .line 307
    :try_start_1e
    invoke-static {v2, v3}, Ljava/lang/Thread;->sleep(J)V

    .line 308
    iget-object v2, p0, Lioniq6/cpclimate/CarClimate;->state:[Lioniq6/cpclimate/VehicleState;

    const/4 v3, 0x0

    aget-object v2, v2, v3

    if-eqz v2, :cond_1c

    .line 309
    iget-object v4, p0, Lioniq6/cpclimate/CarClimate;->lanes:[Lioniq6/cpclimate/VsChannel;

    aget-object v4, v4, v3

    invoke-virtual {v4}, Lioniq6/cpclimate/VsChannel;->isOpen()Z

    move-result v4

    const/4 v5, 0x1

    if-nez v4, :cond_3e

    iget-object v4, p0, Lioniq6/cpclimate/CarClimate;->lanes:[Lioniq6/cpclimate/VsChannel;

    aget-object v4, v4, v5

    invoke-virtual {v4}, Lioniq6/cpclimate/VsChannel;->isOpen()Z

    move-result v4

    if-nez v4, :cond_3e

    goto :goto_1c

    .line 310
    :cond_3e
    invoke-virtual {p0}, Lioniq6/cpclimate/CarClimate;->read()Lioniq6/cpclimate/ClimateMap$Reading;

    move-result-object v4

    if-nez v4, :cond_45

    goto :goto_1c

    .line 312
    :cond_45
    invoke-static {v4}, Lioniq6/cpclimate/ClimateMap;->toCarPlay(Lioniq6/cpclimate/ClimateMap$Reading;)Ljava/util/Map;

    move-result-object v6

    .line 313
    invoke-virtual {v6}, Ljava/lang/Object;->toString()Ljava/lang/String;

    move-result-object v7

    .line 314
    invoke-virtual {v7, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v8

    if-nez v8, :cond_6e

    .line 315
    iget-object v8, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v9, Ljava/lang/StringBuilder;

    invoke-direct {v9}, Ljava/lang/StringBuilder;-><init>()V

    const-string v10, "CAR "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {v4}, Lioniq6/cpclimate/CarClimate;->describe(Lioniq6/cpclimate/ClimateMap$Reading;)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v9, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v9}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-interface {v8, v4}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    move-object v1, v7

    .line 318
    :cond_6e
    iget-object v4, p0, Lioniq6/cpclimate/CarClimate;->lanes:[Lioniq6/cpclimate/VsChannel;

    aget-object v4, v4, v5

    invoke-virtual {v2, v6}, Lioniq6/cpclimate/VehicleState;->fromCar(Ljava/util/Map;)Ljava/util/List;

    move-result-object v2

    invoke-virtual {v4, v2}, Lioniq6/cpclimate/VsChannel;->deliver(Ljava/util/List;)V

    .line 319
    iput v3, p0, Lioniq6/cpclimate/CarClimate;->failures:I
    :try_end_7b
    .catchall {:try_start_1e .. :try_end_7b} :catchall_7c

    goto :goto_1c

    :catchall_7c
    move-exception v2

    .line 321
    iput-object v0, p0, Lioniq6/cpclimate/CarClimate;->datc:Landroid/os/IBinder;

    .line 322
    iget v3, p0, Lioniq6/cpclimate/CarClimate;->failures:I

    add-int/lit8 v4, v3, 0x1

    iput v4, p0, Lioniq6/cpclimate/CarClimate;->failures:I

    const/4 v4, 0x5

    if-ge v3, v4, :cond_1c

    iget-object v3, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, "CAR read failed: "

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v3, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_1c
.end method

.method send(Lioniq6/cpclimate/ClimateMap$Command;)Z
    .registers 10
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 221
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    const/4 v1, 0x3

    if-ne v0, v1, :cond_c

    iget p1, p1, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    invoke-virtual {p0, p1}, Lioniq6/cpclimate/CarClimate;->pressRear(I)Z

    move-result p1

    return p1

    .line 222
    :cond_c
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    const/4 v1, 0x4

    if-ne v0, v1, :cond_1c

    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    iget v1, p1, Lioniq6/cpclimate/ClimateMap$Command;->b:I

    iget p1, p1, Lioniq6/cpclimate/ClimateMap$Command;->c:I

    invoke-virtual {p0, v0, v1, p1}, Lioniq6/cpclimate/CarClimate;->writeAmbient(III)Z

    move-result p1

    return p1

    .line 223
    :cond_1c
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    const/4 v1, 0x5

    const/4 v2, 0x0

    const/4 v3, 0x1

    if-ne v0, v1, :cond_2d

    iget p1, p1, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    if-ne p1, v3, :cond_28

    const/4 v2, 0x1

    :cond_28
    invoke-virtual {p0, v2}, Lioniq6/cpclimate/CarClimate;->setWheel(Z)Z

    move-result p1

    return p1

    .line 224
    :cond_2d
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    const/4 v1, 0x2

    if-ne v0, v1, :cond_58

    .line 225
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    const/16 v4, 0xd5

    if-ne v0, v4, :cond_3b

    sget v0, Lioniq6/cpclimate/CarClimate;->txSetDriverSeat:I

    goto :goto_61

    :cond_3b
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    const/16 v4, 0xd6

    if-ne v0, v4, :cond_44

    sget v0, Lioniq6/cpclimate/CarClimate;->txSetPassengerSeat:I

    goto :goto_61

    .line 226
    :cond_44
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    const/16 v4, 0xd7

    if-ne v0, v4, :cond_4d

    sget v0, Lioniq6/cpclimate/CarClimate;->txSetRearLeft:I

    goto :goto_61

    :cond_4d
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    const/16 v4, 0xd8

    if-ne v0, v4, :cond_56

    sget v0, Lioniq6/cpclimate/CarClimate;->txSetRearRight:I

    goto :goto_61

    :cond_56
    const/4 v0, -0x1

    goto :goto_61

    .line 227
    :cond_58
    iget v0, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    if-nez v0, :cond_5f

    sget v0, Lioniq6/cpclimate/CarClimate;->txSetStatus:I

    goto :goto_61

    :cond_5f
    sget v0, Lioniq6/cpclimate/CarClimate;->txSetFront:I

    :goto_61
    if-ltz v0, :cond_c0

    .line 229
    iget v4, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    if-ne v4, v1, :cond_6a

    const-string v4, "com.hkmc.micom.usm"

    goto :goto_6c

    :cond_6a
    const-string v4, "com.hkmc.micom.datc"

    :goto_6c
    invoke-static {v4}, Lioniq6/cpclimate/CarClimate;->service(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object v4

    if-eqz v4, :cond_b8

    .line 231
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v5

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v6

    .line 233
    :try_start_7a
    iget v7, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    if-ne v7, v1, :cond_81

    const-string v7, "com.hkmc.usm.IUSMService"

    goto :goto_83

    :cond_81
    const-string v7, "com.hkmc.datc.IDATCService"

    :goto_83
    invoke-virtual {v5, v7}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    .line 234
    iget v7, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    if-ne v7, v1, :cond_90

    .line 235
    iget p1, p1, Lioniq6/cpclimate/ClimateMap$Command;->b:I

    invoke-virtual {v5, p1}, Landroid/os/Parcel;->writeInt(I)V

    goto :goto_a3

    .line 237
    :cond_90
    iget v1, p1, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    invoke-virtual {v5, v1}, Landroid/os/Parcel;->writeInt(I)V

    .line 238
    iget v1, p1, Lioniq6/cpclimate/ClimateMap$Command;->b:I

    invoke-virtual {v5, v1}, Landroid/os/Parcel;->writeInt(I)V

    .line 239
    iget v1, p1, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    if-nez v1, :cond_a3

    iget p1, p1, Lioniq6/cpclimate/ClimateMap$Command;->c:I

    invoke-virtual {v5, p1}, Landroid/os/Parcel;->writeInt(I)V

    .line 241
    :cond_a3
    :goto_a3
    invoke-interface {v4, v0, v5, v6, v2}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 242
    invoke-virtual {v6}, Landroid/os/Parcel;->readException()V
    :try_end_a9
    .catchall {:try_start_7a .. :try_end_a9} :catchall_b0

    .line 244
    invoke-virtual {v5}, Landroid/os/Parcel;->recycle()V

    .line 245
    invoke-virtual {v6}, Landroid/os/Parcel;->recycle()V

    return v3

    :catchall_b0
    move-exception p1

    .line 244
    invoke-virtual {v5}, Landroid/os/Parcel;->recycle()V

    .line 245
    invoke-virtual {v6}, Landroid/os/Parcel;->recycle()V

    .line 246
    throw p1

    .line 230
    :cond_b8
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "no service"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 228
    :cond_c0
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "this firmware has no such call"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method setWheel(Z)Z
    .registers 11
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 499
    sget v0, Lioniq6/cpclimate/CarClimate;->txSetWheel:I

    if-ltz v0, :cond_60

    sget v0, Lioniq6/cpclimate/CarClimate;->txWheelStep1:I

    if-ltz v0, :cond_60

    .line 500
    const-string v0, "com.hkmc.micom.usm"

    invoke-static {v0}, Lioniq6/cpclimate/CarClimate;->service(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object v0

    if-eqz v0, :cond_58

    .line 502
    invoke-static {v0}, Lioniq6/cpclimate/CarClimate;->wheelOn(Landroid/os/IBinder;)I

    move-result v1

    .line 503
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v2

    iget-wide v4, p0, Lioniq6/cpclimate/CarClimate;->wheelPressedAt:J

    sub-long/2addr v2, v4

    .line 504
    iget-wide v4, p0, Lioniq6/cpclimate/CarClimate;->wheelPressedAt:J

    const-wide/16 v6, 0x0

    cmp-long v8, v4, v6

    if-eqz v8, :cond_2b

    const-wide/16 v4, 0x1f40

    cmp-long v6, v2, v4

    if-gez v6, :cond_2b

    iget-boolean v1, p0, Lioniq6/cpclimate/CarClimate;->wheelPressedFor:Z

    :cond_2b
    if-ltz v1, :cond_50

    const/4 v2, 0x0

    const/4 v3, 0x1

    if-ne v1, v3, :cond_33

    const/4 v1, 0x1

    goto :goto_34

    :cond_33
    const/4 v1, 0x0

    :goto_34
    if-ne v1, p1, :cond_37

    return v2

    .line 507
    :cond_37
    invoke-static {}, Landroid/os/SystemClock;->elapsedRealtime()J

    move-result-wide v4

    iput-wide v4, p0, Lioniq6/cpclimate/CarClimate;->wheelPressedAt:J

    .line 508
    iput-boolean p1, p0, Lioniq6/cpclimate/CarClimate;->wheelPressedFor:Z

    .line 510
    :try_start_3f
    invoke-static {v0, v3}, Lioniq6/cpclimate/CarClimate;->wheelButton(Landroid/os/IBinder;I)V

    const-wide/16 v4, 0xc8

    .line 511
    invoke-static {v4, v5}, Ljava/lang/Thread;->sleep(J)V
    :try_end_47
    .catchall {:try_start_3f .. :try_end_47} :catchall_4b

    .line 513
    invoke-static {v0, v2}, Lioniq6/cpclimate/CarClimate;->wheelButton(Landroid/os/IBinder;I)V

    return v3

    :catchall_4b
    move-exception p1

    invoke-static {v0, v2}, Lioniq6/cpclimate/CarClimate;->wheelButton(Landroid/os/IBinder;I)V

    .line 514
    throw p1

    .line 505
    :cond_50
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "the steering wheel heater\'s state can\'t be read"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 501
    :cond_58
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "no com.hkmc.micom.usm"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 499
    :cond_60
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "this firmware has no steering wheel heater calls"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method startSender()V
    .registers 3

    .line 197
    new-instance v0, Lioniq6/cpclimate/CarClimate$1;

    const-string v1, "cp-climate-car-send"

    invoke-direct {v0, p0, v1}, Lioniq6/cpclimate/CarClimate$1;-><init>(Lioniq6/cpclimate/CarClimate;Ljava/lang/String;)V

    const/4 v1, 0x1

    .line 215
    invoke-virtual {v0, v1}, Ljava/lang/Thread;->setDaemon(Z)V

    .line 216
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    return-void
.end method

.method status(I)F
    .registers 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 433
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v0

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v1

    .line 435
    :try_start_8
    const-string v2, "com.hkmc.datc.IDATCService"

    invoke-virtual {v0, v2}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    .line 436
    invoke-virtual {v0, p1}, Landroid/os/Parcel;->writeInt(I)V

    .line 437
    iget-object p1, p0, Lioniq6/cpclimate/CarClimate;->datc:Landroid/os/IBinder;

    sget v2, Lioniq6/cpclimate/CarClimate;->txGetStatus:I

    const/4 v3, 0x0

    invoke-interface {p1, v2, v0, v1, v3}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 438
    invoke-virtual {v1}, Landroid/os/Parcel;->readException()V

    .line 439
    invoke-virtual {v1}, Landroid/os/Parcel;->readFloat()F

    move-result p1
    :try_end_1f
    .catchall {:try_start_8 .. :try_end_1f} :catchall_26

    .line 441
    invoke-virtual {v0}, Landroid/os/Parcel;->recycle()V

    .line 442
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    return p1

    :catchall_26
    move-exception p1

    .line 441
    invoke-virtual {v0}, Landroid/os/Parcel;->recycle()V

    .line 442
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 443
    throw p1
.end method

.method temperatureUnit()I
    .registers 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 419
    sget v0, Lioniq6/cpclimate/CarClimate;->txUnit:I

    if-gez v0, :cond_6

    const/4 v0, -0x1

    return v0

    .line 420
    :cond_6
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v1

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v2

    .line 422
    :try_start_e
    const-string v3, "com.hkmc.datc.IDATCService"

    invoke-virtual {v1, v3}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    .line 423
    iget-object v3, p0, Lioniq6/cpclimate/CarClimate;->datc:Landroid/os/IBinder;

    const/4 v4, 0x0

    invoke-interface {v3, v0, v1, v2, v4}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 424
    invoke-virtual {v2}, Landroid/os/Parcel;->readException()V

    .line 425
    invoke-virtual {v2}, Landroid/os/Parcel;->readInt()I

    move-result v0
    :try_end_20
    .catchall {:try_start_e .. :try_end_20} :catchall_27

    .line 427
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 428
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    return v0

    :catchall_27
    move-exception v0

    .line 427
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 428
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 429
    throw v0
.end method

.method watchBody()V
    .registers 8

    const-string v0, "CAR body listener registered, rear defroster "

    const-string v1, "CAR body listener not registered: "

    .line 274
    iget-boolean v2, p0, Lioniq6/cpclimate/CarClimate;->bodyTried:Z

    if-eqz v2, :cond_9

    goto :goto_79

    :cond_9
    const/4 v2, 0x1

    .line 275
    iput-boolean v2, p0, Lioniq6/cpclimate/CarClimate;->bodyTried:Z

    .line 276
    sget-boolean v2, Lioniq6/cpclimate/CarClimate;->bcmListenerOk:Z

    if-eqz v2, :cond_82

    sget v3, Lioniq6/cpclimate/CarClimate;->txRegisterBcm:I

    if-gez v3, :cond_15

    goto :goto_82

    .line 281
    :cond_15
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v2

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v4

    .line 283
    :try_start_1d
    const-string v5, "com.hkmc.micom.bcm"

    invoke-static {v5}, Lioniq6/cpclimate/CarClimate;->service(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object v5

    if-eqz v5, :cond_59

    .line 285
    const-string v6, "com.hkmc.bcm.IBCMService"

    invoke-virtual {v2, v6}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    .line 286
    iget-object v6, p0, Lioniq6/cpclimate/CarClimate;->body:Lioniq6/cpclimate/CarClimate$Body;

    invoke-virtual {v2, v6}, Landroid/os/Parcel;->writeStrongBinder(Landroid/os/IBinder;)V

    .line 287
    iget-object v6, p0, Lioniq6/cpclimate/CarClimate;->bodyToken:Landroid/os/Binder;

    invoke-virtual {v2, v6}, Landroid/os/Parcel;->writeStrongBinder(Landroid/os/IBinder;)V

    const/4 v6, 0x0

    .line 288
    invoke-interface {v5, v3, v2, v4, v6}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 289
    invoke-virtual {v4}, Landroid/os/Parcel;->readException()V

    .line 290
    iput-object v5, p0, Lioniq6/cpclimate/CarClimate;->bcm:Landroid/os/IBinder;

    .line 291
    iget-object v3, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v0, p0, Lioniq6/cpclimate/CarClimate;->body:Lioniq6/cpclimate/CarClimate$Body;

    iget v0, v0, Lioniq6/cpclimate/CarClimate$Body;->defogger:I

    invoke-virtual {v5, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v3, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_52
    .catchall {:try_start_1d .. :try_end_52} :catchall_61

    .line 295
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 296
    invoke-virtual {v4}, Landroid/os/Parcel;->recycle()V

    return-void

    .line 284
    :cond_59
    :try_start_59
    new-instance v0, Ljava/lang/IllegalStateException;

    const-string v3, "no com.hkmc.micom.bcm"

    invoke-direct {v0, v3}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_61
    .catchall {:try_start_59 .. :try_end_61} :catchall_61

    :catchall_61
    move-exception v0

    .line 293
    :try_start_62
    iget-object v3, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v3, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_73
    .catchall {:try_start_62 .. :try_end_73} :catchall_7a

    .line 295
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 296
    invoke-virtual {v4}, Landroid/os/Parcel;->recycle()V

    :goto_79
    return-void

    :catchall_7a
    move-exception v0

    .line 295
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 296
    invoke-virtual {v4}, Landroid/os/Parcel;->recycle()V

    .line 297
    throw v0

    .line 277
    :cond_82
    :goto_82
    iget-object v0, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v3, "CAR body listener left out: "

    invoke-direct {v1, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    if-eqz v2, :cond_90

    const-string v2, "no registerBCMListener"

    goto :goto_92

    :cond_90
    const-string v2, "IBCMListener differs from the one CarPlay Ultra answers"

    :goto_92
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, "; the rear window button still works, without the car\'s state"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-interface {v0, v1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    return-void
.end method

.method writeAmbient(III)Z
    .registers 10
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 452
    sget v0, Lioniq6/cpclimate/CarClimate;->txAmbRed:I

    if-ltz v0, :cond_a2

    sget v1, Lioniq6/cpclimate/CarClimate;->txAmbGreen:I

    if-ltz v1, :cond_a2

    sget v2, Lioniq6/cpclimate/CarClimate;->txAmbBlue:I

    if-ltz v2, :cond_a2

    .line 454
    const-string v3, "com.hkmc.micom.usm"

    invoke-static {v3}, Lioniq6/cpclimate/CarClimate;->service(Ljava/lang/String;)Landroid/os/IBinder;

    move-result-object v3

    if-eqz v3, :cond_9a

    .line 456
    invoke-static {p1}, Lioniq6/cpclimate/CarClimate;->clamp(I)I

    move-result p1

    invoke-static {p2}, Lioniq6/cpclimate/CarClimate;->clamp(I)I

    move-result p2

    invoke-static {p3}, Lioniq6/cpclimate/CarClimate;->clamp(I)I

    move-result p3

    filled-new-array {p1, p2, p3}, [I

    move-result-object p1

    .line 457
    filled-new-array {v0, v1, v2}, [I

    move-result-object p2

    const/4 p3, 0x0

    const/4 v0, 0x0

    :goto_2a
    const/4 v1, 0x3

    if-ge v0, v1, :cond_58

    .line 459
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v1

    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v2

    .line 461
    :try_start_35
    const-string v4, "com.hkmc.usm.IUSMService"

    invoke-virtual {v1, v4}, Landroid/os/Parcel;->writeInterfaceToken(Ljava/lang/String;)V

    .line 462
    aget v4, p1, v0

    invoke-virtual {v1, v4}, Landroid/os/Parcel;->writeInt(I)V

    .line 463
    aget v4, p2, v0

    invoke-interface {v3, v4, v1, v2, p3}, Landroid/os/IBinder;->transact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z

    .line 464
    invoke-virtual {v2}, Landroid/os/Parcel;->readException()V
    :try_end_47
    .catchall {:try_start_35 .. :try_end_47} :catchall_50

    .line 466
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 467
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    add-int/lit8 v0, v0, 0x1

    goto :goto_2a

    :catchall_50
    move-exception p1

    .line 466
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 467
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 468
    throw p1

    .line 470
    :cond_58
    iget-object p2, p0, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v2, "AMBIENT wrote "

    invoke-direct {v0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    aget v2, p1, p3

    invoke-static {v2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v2

    const/4 v3, 0x1

    aget v4, p1, v3

    invoke-static {v4}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v4

    const/4 v5, 0x2

    aget p1, p1, v5

    invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p1

    new-array v1, v1, [Ljava/lang/Object;

    aput-object v2, v1, p3

    aput-object v4, v1, v3

    aput-object p1, v1, v5

    const-string p1, "#%02X%02X%02X"

    invoke-static {p1, v1}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "; the car now reports "

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 471
    invoke-static {}, Lioniq6/cpclimate/CarClimate;->ambientHex()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    .line 470
    invoke-interface {p2, p1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    return v3

    .line 455
    :cond_9a
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string p2, "no com.hkmc.micom.usm"

    invoke-direct {p1, p2}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 453
    :cond_a2
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string p2, "this firmware has no setDualLight_Bottom* calls"

    invoke-direct {p1, p2}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    goto :goto_ab

    :goto_aa
    throw p1

    :goto_ab
    goto :goto_aa
.end method
