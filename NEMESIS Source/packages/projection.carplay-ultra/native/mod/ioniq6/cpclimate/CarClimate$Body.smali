.class final Lioniq6/cpclimate/CarClimate$Body;
.super Landroid/os/Binder;
.source "CarClimate.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/CarClimate;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Body"
.end annotation


# instance fields
.field volatile defogger:I

.field volatile wheel:I


# direct methods
.method constructor <init>()V
    .registers 2

    .line 99
    invoke-direct {p0}, Landroid/os/Binder;-><init>()V

    const/4 v0, -0x1

    .line 100
    iput v0, p0, Lioniq6/cpclimate/CarClimate$Body;->defogger:I

    iput v0, p0, Lioniq6/cpclimate/CarClimate$Body;->wheel:I

    return-void
.end method


# virtual methods
.method protected onTransact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z
    .registers 8

    const p4, 0x5f4e5446

    .line 104
    const-string v0, "com.hkmc.bcm.IBCMListener"

    const/4 v1, 0x1

    if-ne p1, p4, :cond_e

    if-eqz p3, :cond_d

    .line 105
    invoke-virtual {p3, v0}, Landroid/os/Parcel;->writeString(Ljava/lang/String;)V

    :cond_d
    return v1

    :cond_e
    const/4 p4, 0x0

    if-lt p1, v1, :cond_4c

    const/16 v2, 0x37

    if-le p1, v2, :cond_16

    goto :goto_4c

    :cond_16
    const/16 v2, 0x25

    if-eq p1, v2, :cond_1e

    const/16 v2, 0x27

    if-ne p1, v2, :cond_1f

    :cond_1e
    const/4 p4, 0x1

    :cond_1f
    const/4 v2, 0x0

    .line 112
    :try_start_20
    invoke-virtual {p2, v0}, Landroid/os/Parcel;->enforceInterface(Ljava/lang/String;)V

    if-eqz p4, :cond_2f

    .line 114
    invoke-virtual {p2}, Landroid/os/Parcel;->readInt()I

    move-result p1

    if-gez p1, :cond_2c

    goto :goto_41

    .line 115
    :cond_2c
    new-array v2, p1, [B

    goto :goto_41

    :cond_2f
    const/16 v0, 0x14

    if-ne p1, v0, :cond_41

    .line 117
    invoke-virtual {p2}, Landroid/os/Parcel;->readInt()I

    move-result p1

    .line 118
    invoke-virtual {p2}, Landroid/os/Parcel;->readInt()I

    move-result p2

    .line 119
    iput p1, p0, Lioniq6/cpclimate/CarClimate$Body;->wheel:I

    .line 120
    iput p2, p0, Lioniq6/cpclimate/CarClimate$Body;->defogger:I
    :try_end_3f
    .catchall {:try_start_20 .. :try_end_3f} :catchall_40

    goto :goto_41

    :catchall_40
    nop

    :cond_41
    :goto_41
    if-eqz p3, :cond_4b

    .line 126
    invoke-virtual {p3}, Landroid/os/Parcel;->writeNoException()V

    if-eqz p4, :cond_4b

    .line 127
    invoke-virtual {p3, v2}, Landroid/os/Parcel;->writeByteArray([B)V

    :cond_4b
    return v1

    :cond_4c
    :goto_4c
    return p4
.end method
