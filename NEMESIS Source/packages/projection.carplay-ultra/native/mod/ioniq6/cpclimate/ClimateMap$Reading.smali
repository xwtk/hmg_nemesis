.class final Lioniq6/cpclimate/ClimateMap$Reading;
.super Ljava/lang/Object;
.source "ClimateMap.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/ClimateMap;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Reading"
.end annotation


# instance fields
.field ac:F

.field auto:F

.field defrost:F

.field driverC:F

.field driverF:F

.field driverOnly:I

.field driverSeat:I

.field driverState:I

.field fan:F

.field intake:F

.field mode:F

.field on:F

.field passengerC:F

.field passengerF:F

.field passengerRaw:F

.field passengerSeat:I

.field passengerState:I

.field rearDefog:I

.field rearLeftSeat:I

.field rearRightSeat:I

.field sync:F

.field unit:I

.field wheel:I


# direct methods
.method constructor <init>()V
    .registers 2

    .line 41
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    sget v0, Ljava/lang/Float;->NaN:F

    .line 42
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->auto:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->ac:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->defrost:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->intake:F

    .line 43
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->fan:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->mode:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverF:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerRaw:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->sync:F

    .line 45
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverC:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerC:F

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerF:F

    const/4 v0, -0x1

    .line 46
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverState:I

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerState:I

    .line 47
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverSeat:I

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerSeat:I

    .line 49
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->rearLeftSeat:I

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->rearRightSeat:I

    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->wheel:I

    .line 51
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->driverOnly:I

    .line 53
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->unit:I

    .line 55
    iput v0, p0, Lioniq6/cpclimate/ClimateMap$Reading;->rearDefog:I

    return-void
.end method
