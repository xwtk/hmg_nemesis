.class final Lioniq6/cpclimate/CarClimate$Temperatures;
.super Landroid/os/Binder;
.source "CarClimate.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/CarClimate;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Temperatures"
.end annotation


# instance fields
.field volatile driverC:F

.field volatile driverState:I

.field volatile passengerC:F

.field volatile passengerF:F

.field volatile passengerState:I


# direct methods
.method constructor <init>()V
    .registers 2

    .line 134
    invoke-direct {p0}, Landroid/os/Binder;-><init>()V

    sget v0, Ljava/lang/Float;->NaN:F

    .line 135
    iput v0, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->driverC:F

    iput v0, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerC:F

    iput v0, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerF:F

    const/4 v0, -0x1

    .line 136
    iput v0, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->driverState:I

    iput v0, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerState:I

    return-void
.end method


# virtual methods
.method protected onTransact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z
    .registers 8

    const p4, 0x5f4e5446

    .line 140
    const-string v0, "com.hkmc.datc.IDATCListener"

    const/4 v1, 0x1

    if-ne p1, p4, :cond_e

    if-eqz p3, :cond_d

    .line 141
    invoke-virtual {p3, v0}, Landroid/os/Parcel;->writeString(Ljava/lang/String;)V

    :cond_d
    return v1

    :cond_e
    if-ne p1, v1, :cond_39

    .line 146
    :try_start_10
    invoke-virtual {p2, v0}, Landroid/os/Parcel;->enforceInterface(Ljava/lang/String;)V

    .line 147
    invoke-virtual {p2}, Landroid/os/Parcel;->readFloat()F

    move-result p1

    .line 148
    invoke-virtual {p2}, Landroid/os/Parcel;->readInt()I

    move-result p4

    .line 149
    invoke-virtual {p2}, Landroid/os/Parcel;->readFloat()F

    .line 150
    invoke-virtual {p2}, Landroid/os/Parcel;->readInt()I

    .line 151
    invoke-virtual {p2}, Landroid/os/Parcel;->readFloat()F

    move-result v0

    .line 152
    invoke-virtual {p2}, Landroid/os/Parcel;->readInt()I

    move-result v2

    .line 153
    invoke-virtual {p2}, Landroid/os/Parcel;->readFloat()F

    move-result p2

    .line 154
    iput p1, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->driverC:F

    .line 155
    iput p2, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerF:F

    .line 156
    iput p4, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->driverState:I

    .line 157
    iput v0, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerC:F

    .line 158
    iput v2, p0, Lioniq6/cpclimate/CarClimate$Temperatures;->passengerState:I
    :try_end_37
    .catchall {:try_start_10 .. :try_end_37} :catchall_38

    goto :goto_39

    :catchall_38
    nop

    :cond_39
    :goto_39
    if-eqz p3, :cond_3e

    .line 163
    invoke-virtual {p3}, Landroid/os/Parcel;->writeNoException()V

    :cond_3e
    return v1
.end method
