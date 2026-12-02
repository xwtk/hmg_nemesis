.class Lioniq6/cpclimate/ParkGuard$1;
.super Ljava/lang/Object;
.source "ParkGuard.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/ParkGuard;->start(Landroid/content/Context;Lioniq6/cpclimate/VsChannel$Log;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$context:Landroid/content/Context;


# direct methods
.method constructor <init>(Landroid/content/Context;)V
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 42
    iput-object p1, p0, Lioniq6/cpclimate/ParkGuard$1;->val$context:Landroid/content/Context;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 4

    .line 46
    :try_start_0
    new-instance v0, Lcom/hkmc/micom/VehicleInfoManager;

    iget-object v1, p0, Lioniq6/cpclimate/ParkGuard$1;->val$context:Landroid/content/Context;

    invoke-direct {v0, v1}, Lcom/hkmc/micom/VehicleInfoManager;-><init>(Landroid/content/Context;)V

    .line 47
    new-instance v1, Lioniq6/cpclimate/ParkGuard$Listener;

    invoke-direct {v1}, Lioniq6/cpclimate/ParkGuard$Listener;-><init>()V

    invoke-virtual {v0, v1}, Lcom/hkmc/micom/VehicleInfoManager;->addListener(Lcom/hkmc/micom/VehicleInfoListener;)V

    .line 48
    sput-object v0, Lioniq6/cpclimate/ParkGuard;->manager:Lcom/hkmc/micom/VehicleInfoManager;

    const/4 v0, 0x1

    .line 49
    sput-boolean v0, Lioniq6/cpclimate/ParkGuard;->watching:Z

    .line 50
    const-string v0, "video: parked check on (gear and speed from the car)"

    invoke-static {v0}, Lioniq6/cpclimate/ParkGuard;->log(Ljava/lang/String;)V
    :try_end_19
    .catchall {:try_start_0 .. :try_end_19} :catchall_1a

    return-void

    :catchall_1a
    move-exception v0

    .line 52
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "video: parked check unavailable ("

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v0, "): video stays off"

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/ParkGuard;->log(Ljava/lang/String;)V

    return-void
.end method
