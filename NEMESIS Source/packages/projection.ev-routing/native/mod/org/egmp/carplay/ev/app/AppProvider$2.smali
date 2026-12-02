.class Lorg/egmp/carplay/ev/app/AppProvider$2;
.super Ljava/lang/Object;
.source "AppProvider.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lorg/egmp/carplay/ev/app/AppProvider;->begin()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lorg/egmp/carplay/ev/app/AppProvider;

.field final synthetic val$token:J


# direct methods
.method constructor <init>(Lorg/egmp/carplay/ev/app/AppProvider;J)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 79
    iput-object p1, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    iput-wide p2, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->val$token:J

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 8

    .line 81
    nop

    :goto_1
    :try_start_1
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;
    invoke-static {v0}, Lorg/egmp/carplay/ev/app/AppProvider;->access$000(Lorg/egmp/carplay/ev/app/AppProvider;)Lorg/egmp/carplay/ev/app/Subscription;

    move-result-object v0

    iget-wide v1, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->val$token:J

    invoke-virtual {v0, v1, v2}, Lorg/egmp/carplay/ev/app/Subscription;->current(J)Z

    move-result v0

    if-eqz v0, :cond_16d

    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;
    invoke-static {v0}, Lorg/egmp/carplay/ev/app/AppProvider;->access$300(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;

    move-result-object v0

    invoke-virtual {v0}, Lepp/ev/Mod;->enabled()Z

    move-result v0
    :try_end_19
    .catch Ljava/lang/InterruptedException; {:try_start_1 .. :try_end_19} :catch_16e

    if-eqz v0, :cond_16d

    .line 83
    :try_start_1b
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->source:Lorg/egmp/carplay/ev/app/VehicleSource;
    invoke-static {v0}, Lorg/egmp/carplay/ev/app/AppProvider;->access$400(Lorg/egmp/carplay/ev/app/AppProvider;)Lorg/egmp/carplay/ev/app/VehicleSource;

    move-result-object v0

    invoke-virtual {v0}, Lorg/egmp/carplay/ev/app/VehicleSource;->poll()Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;

    move-result-object v0

    .line 84
    iget-object v1, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->app:Lepp/ev/Mod;
    invoke-static {v1}, Lorg/egmp/carplay/ev/app/AppProvider;->access$500(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;

    move-result-object v1

    iget-object v1, v1, Lepp/ev/Mod;->classLoader:Ljava/lang/ClassLoader;

    const-string v2, "iap2.service.native_lock"

    const/4 v3, 0x0

    invoke-static {v1, v2, v3}, Lepp/ev/Mod;->get(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    .line 85
    monitor-enter v1
    :try_end_35
    .catchall {:try_start_1b .. :try_end_35} :catchall_159

    .line 86
    :try_start_35
    iget-object v2, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;
    invoke-static {v2}, Lorg/egmp/carplay/ev/app/AppProvider;->access$000(Lorg/egmp/carplay/ev/app/AppProvider;)Lorg/egmp/carplay/ev/app/Subscription;

    move-result-object v2

    iget-wide v4, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->val$token:J

    invoke-virtual {v2, v4, v5}, Lorg/egmp/carplay/ev/app/Subscription;->current(J)Z

    move-result v2

    if-eqz v2, :cond_154

    iget-object v2, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;
    invoke-static {v2}, Lorg/egmp/carplay/ev/app/AppProvider;->access$300(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;

    move-result-object v2

    invoke-virtual {v2}, Lepp/ev/Mod;->enabled()Z

    move-result v2

    if-nez v2, :cond_51

    goto/16 :goto_154

    .line 87
    :cond_51
    iget-object v2, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->app:Lepp/ev/Mod;
    invoke-static {v2}, Lorg/egmp/carplay/ev/app/AppProvider;->access$500(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;

    move-result-object v2

    iget-object v2, v2, Lepp/ev/Mod;->classLoader:Ljava/lang/ClassLoader;

    const-string v4, "iap2.service.native_handle"

    invoke-static {v2, v4, v3}, Lepp/ev/Mod;->get(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/Number;

    invoke-virtual {v2}, Ljava/lang/Number;->longValue()J

    move-result-wide v2

    .line 88
    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    iget-object v5, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->charging:[B

    iget-object v6, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->consumption:[B

    invoke-static {v2, v3, v4, v5, v6}, Lorg/egmp/carplay/ev/app/NativeBridge;->send(J[I[B[B)I

    move-result v2

    .line 89
    iget-object v3, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->note:Ljava/lang/String;

    if-eqz v3, :cond_91

    iget-object v3, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;
    invoke-static {v3}, Lorg/egmp/carplay/ev/app/AppProvider;->access$300(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;

    move-result-object v3

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "CarPlayEV "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    iget-object v5, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->note:Ljava/lang/String;

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v3, v4}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 90
    :cond_91
    iget-object v3, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;
    invoke-static {v3}, Lorg/egmp/carplay/ev/app/AppProvider;->access$300(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;

    move-result-object v3

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "CarPlayEV native_send="

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " soc_e3="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/4 v5, 0x3

    aget v4, v4, v5

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " range_km="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/4 v5, 0x4

    aget v4, v4, v5

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " current_wh="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/4 v5, 0x2

    aget v4, v4, v5

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " min_wh="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/4 v5, 0x0

    aget v4, v4, v5

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " max_wh="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/4 v5, 0x1

    aget v4, v4, v5

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " full_range_km="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/16 v6, 0x8

    aget v4, v4, v6

    if-ne v4, v5, :cond_109

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/4 v5, 0x6

    aget v4, v4, v5

    invoke-static {v4}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object v4

    goto :goto_10b

    :cond_109
    const-string v4, "omitted"

    :goto_10b
    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " auxiliary_w="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-wide v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->auxiliaryW:D

    invoke-virtual {v2, v4, v5}, Ljava/lang/StringBuilder;->append(D)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " auxiliary_source="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->auxiliarySource:Ljava/lang/String;

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " warning="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v4, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/4 v5, 0x5

    aget v4, v4, v5

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, " live="

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    iget-object v0, v0, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->values:[I

    const/4 v4, 0x7

    aget v0, v0, v4

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, " charging_model=12582922 consumption_model=12582921"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 91
    monitor-exit v1

    goto :goto_165

    .line 86
    :cond_154
    :goto_154
    monitor-exit v1

    return-void

    .line 91
    :catchall_156
    move-exception v0

    monitor-exit v1
    :try_end_158
    .catchall {:try_start_35 .. :try_end_158} :catchall_156

    :try_start_158
    throw v0
    :try_end_159
    .catchall {:try_start_158 .. :try_end_159} :catchall_159

    .line 92
    :catchall_159
    move-exception v0

    :try_start_15a
    iget-object v1, p0, Lorg/egmp/carplay/ev/app/AppProvider$2;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;
    invoke-static {v1}, Lorg/egmp/carplay/ev/app/AppProvider;->access$300(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;

    move-result-object v1

    const-string v2, "CarPlayEV send (will retry while subscribed)"

    invoke-virtual {v1, v2, v0}, Lepp/ev/Mod;->error(Ljava/lang/String;Ljava/lang/Throwable;)V

    :goto_165
    nop

    .line 93
    const-wide/16 v0, 0x1388

    invoke-static {v0, v1}, Ljava/lang/Thread;->sleep(J)V
    :try_end_16b
    .catch Ljava/lang/InterruptedException; {:try_start_15a .. :try_end_16b} :catch_16e

    goto/16 :goto_1

    .line 95
    :cond_16d
    goto :goto_176

    :catch_16e
    move-exception v0

    invoke-static {}, Ljava/lang/Thread;->currentThread()Ljava/lang/Thread;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/Thread;->interrupt()V

    .line 96
    :goto_176
    return-void
.end method
