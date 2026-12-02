.class final Lioniq6/cpclimate/ParkGuard;
.super Ljava/lang/Object;
.source "ParkGuard.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/ParkGuard$Listener;
    }
.end annotation


# static fields
.field static final PARK:I = 0x0

.field static final SPEED_INVALID:I = 0x1ff

.field static volatile gear:I = -0x1

.field static volatile manager:Lcom/hkmc/micom/VehicleInfoManager; = null

.field static out:Lioniq6/cpclimate/VsChannel$Log; = null

.field static volatile speed:I = -0x1

.field static volatile watching:Z


# direct methods
.method static constructor <clinit>()V
    .registers 0

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 29
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static gearName(I)Ljava/lang/String;
    .registers 2

    const/4 v0, -0x1

    if-eq p0, v0, :cond_26

    if-eqz p0, :cond_23

    const/4 v0, 0x5

    if-eq p0, v0, :cond_20

    const/4 v0, 0x6

    if-eq p0, v0, :cond_1d

    const/4 v0, 0x7

    if-eq p0, v0, :cond_1a

    const/16 v0, 0xff

    if-eq p0, v0, :cond_17

    .line 117
    invoke-static {p0}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 113
    :cond_17
    const-string p0, "none"

    return-object p0

    .line 111
    :cond_1a
    const-string p0, "R"

    return-object p0

    .line 109
    :cond_1d
    const-string p0, "N"

    return-object p0

    .line 107
    :cond_20
    const-string p0, "D"

    return-object p0

    .line 105
    :cond_23
    const-string p0, "P"

    return-object p0

    .line 115
    :cond_26
    const-string p0, "unknown"

    return-object p0
.end method

.method static log(Ljava/lang/String;)V
    .registers 2

    .line 122
    sget-object v0, Lioniq6/cpclimate/ParkGuard;->out:Lioniq6/cpclimate/VsChannel$Log;

    if-eqz v0, :cond_7

    .line 123
    invoke-interface {v0, p0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_7
    return-void
.end method

.method static parked()Z
    .registers 3

    .line 76
    sget-boolean v0, Lioniq6/cpclimate/ParkGuard;->watching:Z

    const/4 v1, 0x0

    if-nez v0, :cond_6

    return v1

    .line 77
    :cond_6
    sget v0, Lioniq6/cpclimate/ParkGuard;->speed:I

    if-gez v0, :cond_e

    .line 78
    invoke-static {}, Lioniq6/cpclimate/ParkGuard;->readSpeed()I

    move-result v0

    .line 79
    :cond_e
    sget v2, Lioniq6/cpclimate/ParkGuard;->gear:I

    if-nez v2, :cond_16

    if-nez v0, :cond_16

    const/4 v0, 0x1

    return v0

    :cond_16
    return v1
.end method

.method static readSpeed()I
    .registers 2

    .line 84
    sget-object v0, Lioniq6/cpclimate/ParkGuard;->manager:Lcom/hkmc/micom/VehicleInfoManager;

    const/4 v1, -0x1

    if-nez v0, :cond_6

    return v1

    .line 87
    :cond_6
    :try_start_6
    invoke-virtual {v0}, Lcom/hkmc/micom/VehicleInfoManager;->getVehicleSpeed()I

    move-result v0

    if-ltz v0, :cond_e

    .line 88
    sput v0, Lioniq6/cpclimate/ParkGuard;->speed:I
    :try_end_e
    .catchall {:try_start_6 .. :try_end_e} :catchall_f

    :cond_e
    return v0

    :catchall_f
    return v1
.end method

.method static start(Landroid/content/Context;Lioniq6/cpclimate/VsChannel$Log;)V
    .registers 3

    .line 34
    sput-object p1, Lioniq6/cpclimate/ParkGuard;->out:Lioniq6/cpclimate/VsChannel$Log;

    if-nez p0, :cond_a

    .line 36
    const-string p0, "video: no context for the parked check: video stays off"

    invoke-static {p0}, Lioniq6/cpclimate/ParkGuard;->log(Ljava/lang/String;)V

    return-void

    .line 39
    :cond_a
    new-instance p1, Landroid/os/HandlerThread;

    const-string v0, "cp-climate-park"

    invoke-direct {p1, v0}, Landroid/os/HandlerThread;-><init>(Ljava/lang/String;)V

    const/4 v0, 0x1

    .line 40
    invoke-virtual {p1, v0}, Landroid/os/HandlerThread;->setDaemon(Z)V

    .line 41
    invoke-virtual {p1}, Landroid/os/HandlerThread;->start()V

    .line 42
    new-instance v0, Landroid/os/Handler;

    invoke-virtual {p1}, Landroid/os/HandlerThread;->getLooper()Landroid/os/Looper;

    move-result-object p1

    invoke-direct {v0, p1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    new-instance p1, Lioniq6/cpclimate/ParkGuard$1;

    invoke-direct {p1, p0}, Lioniq6/cpclimate/ParkGuard$1;-><init>(Landroid/content/Context;)V

    invoke-virtual {v0, p1}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    return-void
.end method

.method static why()Ljava/lang/String;
    .registers 3

    .line 97
    sget-boolean v0, Lioniq6/cpclimate/ParkGuard;->watching:Z

    if-nez v0, :cond_7

    const-string v0, "the parked check isn\'t running"

    return-object v0

    .line 98
    :cond_7
    sget v0, Lioniq6/cpclimate/ParkGuard;->speed:I

    .line 99
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "gear "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget v2, Lioniq6/cpclimate/ParkGuard;->gear:I

    invoke-static {v2}, Lioniq6/cpclimate/ParkGuard;->gearName(I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, ", speed "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-gez v0, :cond_23

    const-string v0, "unknown"

    goto :goto_31

    :cond_23
    const/16 v2, 0x1ff

    if-lt v0, v2, :cond_2a

    const-string v0, "not valid"

    goto :goto_31

    :cond_2a
    if-nez v0, :cond_2f

    const-string v0, "0"

    goto :goto_31

    :cond_2f
    const-string v0, "above 0"

    :goto_31
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0
.end method
