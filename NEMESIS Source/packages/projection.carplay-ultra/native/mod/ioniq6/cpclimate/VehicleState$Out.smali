.class final Lioniq6/cpclimate/VehicleState$Out;
.super Ljava/lang/Object;
.source "VehicleState.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/VehicleState;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Out"
.end annotation


# instance fields
.field final lane:I

.field final message:[B


# direct methods
.method constructor <init>(I[B)V
    .registers 3

    .line 45
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 46
    iput p1, p0, Lioniq6/cpclimate/VehicleState$Out;->lane:I

    .line 47
    iput-object p2, p0, Lioniq6/cpclimate/VehicleState$Out;->message:[B

    return-void
.end method
