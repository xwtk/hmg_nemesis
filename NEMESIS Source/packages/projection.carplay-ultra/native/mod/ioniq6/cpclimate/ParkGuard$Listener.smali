.class final Lioniq6/cpclimate/ParkGuard$Listener;
.super Lcom/hkmc/micom/VehicleInfoListener;
.source "ParkGuard.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/ParkGuard;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Listener"
.end annotation


# direct methods
.method constructor <init>()V
    .registers 1

    .line 58
    invoke-direct {p0}, Lcom/hkmc/micom/VehicleInfoListener;-><init>()V

    return-void
.end method


# virtual methods
.method public onGearStatus(I)V
    .registers 4

    .line 61
    sget v0, Lioniq6/cpclimate/ParkGuard;->gear:I

    .line 62
    sput p1, Lioniq6/cpclimate/ParkGuard;->gear:I

    if-eq v0, p1, :cond_1b

    .line 63
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "video: gear "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {p1}, Lioniq6/cpclimate/ParkGuard;->gearName(I)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lioniq6/cpclimate/ParkGuard;->log(Ljava/lang/String;)V

    :cond_1b
    return-void
.end method

.method public onVehicleSpeedChanged(I)V
    .registers 5

    .line 68
    sget v0, Lioniq6/cpclimate/ParkGuard;->speed:I

    .line 69
    sput p1, Lioniq6/cpclimate/ParkGuard;->speed:I

    const/4 v1, 0x1

    const/4 v2, 0x0

    if-nez v0, :cond_a

    const/4 v0, 0x1

    goto :goto_b

    :cond_a
    const/4 v0, 0x0

    :goto_b
    if-nez p1, :cond_e

    goto :goto_f

    :cond_e
    const/4 v1, 0x0

    :goto_f
    if-eq v0, v1, :cond_2b

    if-nez p1, :cond_16

    .line 70
    const-string p1, "0"

    goto :goto_22

    :cond_16
    if-ltz p1, :cond_20

    const/16 v0, 0x1ff

    if-lt p1, v0, :cond_1d

    goto :goto_20

    :cond_1d
    const-string p1, "above 0"

    goto :goto_22

    :cond_20
    :goto_20
    const-string p1, "not valid"

    :goto_22
    const-string v0, "video: speed "

    invoke-virtual {v0, p1}, Ljava/lang/String;->concat(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lioniq6/cpclimate/ParkGuard;->log(Ljava/lang/String;)V

    :cond_2b
    return-void
.end method
