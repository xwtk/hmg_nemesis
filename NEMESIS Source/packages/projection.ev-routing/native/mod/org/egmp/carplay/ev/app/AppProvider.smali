.class public final Lorg/egmp/carplay/ev/app/AppProvider;
.super Ljava/lang/Object;
.source "AppProvider.java"


# static fields
.field private static instance:Lorg/egmp/carplay/ev/app/AppProvider;


# instance fields
.field private final app:Lepp/ev/Mod;

.field private binder:Lcom/tcc/iap2/IIap2Service;

.field private closed:Z

.field private final listener:Lcom/tcc/iap2/IIap2Listener;

.field private final mod:Lepp/ev/Mod;

.field private final service:Ljava/lang/Object;

.field private final source:Lorg/egmp/carplay/ev/app/VehicleSource;

.field private final subscription:Lorg/egmp/carplay/ev/app/Subscription;

.field private worker:Ljava/lang/Thread;

.field private workerToken:J


# direct methods
.method private constructor <init>(Lepp/ev/Mod;Lepp/ev/Mod;Ljava/lang/Object;Ljava/lang/String;)V
    .registers 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 28
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 15
    new-instance v0, Lorg/egmp/carplay/ev/app/Subscription;

    invoke-direct {v0}, Lorg/egmp/carplay/ev/app/Subscription;-><init>()V

    iput-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;

    .line 20
    new-instance v0, Lorg/egmp/carplay/ev/app/AppProvider$1;

    invoke-direct {v0, p0}, Lorg/egmp/carplay/ev/app/AppProvider$1;-><init>(Lorg/egmp/carplay/ev/app/AppProvider;)V

    iput-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->listener:Lcom/tcc/iap2/IIap2Listener;

    .line 29
    iput-object p1, p0, Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;

    iput-object p2, p0, Lorg/egmp/carplay/ev/app/AppProvider;->app:Lepp/ev/Mod;

    iput-object p3, p0, Lorg/egmp/carplay/ev/app/AppProvider;->service:Ljava/lang/Object;

    new-instance p1, Lorg/egmp/carplay/ev/app/VehicleSource;

    invoke-direct {p1, p3, p4}, Lorg/egmp/carplay/ev/app/VehicleSource;-><init>(Ljava/lang/Object;Ljava/lang/String;)V

    iput-object p1, p0, Lorg/egmp/carplay/ev/app/AppProvider;->source:Lorg/egmp/carplay/ev/app/VehicleSource;

    .line 30
    return-void
.end method

.method static synthetic access$000(Lorg/egmp/carplay/ev/app/AppProvider;)Lorg/egmp/carplay/ev/app/Subscription;
    .registers 1

    .line 9
    iget-object p0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;

    return-object p0
.end method

.method static synthetic access$100(Lorg/egmp/carplay/ev/app/AppProvider;)V
    .registers 1

    .line 9
    invoke-direct {p0}, Lorg/egmp/carplay/ev/app/AppProvider;->release()V

    return-void
.end method

.method static synthetic access$200(Lorg/egmp/carplay/ev/app/AppProvider;)V
    .registers 1

    .line 9
    invoke-direct {p0}, Lorg/egmp/carplay/ev/app/AppProvider;->begin()V

    return-void
.end method

.method static synthetic access$300(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;
    .registers 1

    .line 9
    iget-object p0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;

    return-object p0
.end method

.method static synthetic access$400(Lorg/egmp/carplay/ev/app/AppProvider;)Lorg/egmp/carplay/ev/app/VehicleSource;
    .registers 1

    .line 9
    iget-object p0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->source:Lorg/egmp/carplay/ev/app/VehicleSource;

    return-object p0
.end method

.method static synthetic access$500(Lorg/egmp/carplay/ev/app/AppProvider;)Lepp/ev/Mod;
    .registers 1

    .line 9
    iget-object p0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->app:Lepp/ev/Mod;

    return-object p0
.end method

.method private declared-synchronized begin()V
    .registers 6

    monitor-enter p0

    .line 76
    :try_start_1
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;

    invoke-virtual {v0}, Lorg/egmp/carplay/ev/app/Subscription;->start()J

    move-result-wide v0
    :try_end_7
    .catchall {:try_start_1 .. :try_end_7} :catchall_43

    const-wide/16 v2, 0x0

    cmp-long v4, v0, v2

    if-nez v4, :cond_f

    monitor-exit p0

    return-void

    .line 77
    :cond_f
    :try_start_f
    iget-object v2, p0, Lorg/egmp/carplay/ev/app/AppProvider;->worker:Ljava/lang/Thread;

    if-eqz v2, :cond_21

    invoke-virtual {v2}, Ljava/lang/Thread;->isAlive()Z

    move-result v2

    if-eqz v2, :cond_21

    iget-wide v2, p0, Lorg/egmp/carplay/ev/app/AppProvider;->workerToken:J
    :try_end_1b
    .catchall {:try_start_f .. :try_end_1b} :catchall_43

    cmp-long v4, v2, v0

    if-nez v4, :cond_21

    monitor-exit p0

    return-void

    .line 78
    :cond_21
    :try_start_21
    iget-object v2, p0, Lorg/egmp/carplay/ev/app/AppProvider;->worker:Ljava/lang/Thread;

    if-eqz v2, :cond_28

    invoke-virtual {v2}, Ljava/lang/Thread;->interrupt()V

    :cond_28
    iput-wide v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->workerToken:J

    .line 79
    new-instance v2, Ljava/lang/Thread;

    new-instance v3, Lorg/egmp/carplay/ev/app/AppProvider$2;

    invoke-direct {v3, p0, v0, v1}, Lorg/egmp/carplay/ev/app/AppProvider$2;-><init>(Lorg/egmp/carplay/ev/app/AppProvider;J)V

    const-string v0, "CarPlayEV"

    invoke-direct {v2, v3, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    iput-object v2, p0, Lorg/egmp/carplay/ev/app/AppProvider;->worker:Ljava/lang/Thread;

    .line 96
    const/4 v0, 0x1

    invoke-virtual {v2, v0}, Ljava/lang/Thread;->setDaemon(Z)V

    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->worker:Ljava/lang/Thread;

    invoke-virtual {v0}, Ljava/lang/Thread;->start()V
    :try_end_41
    .catchall {:try_start_21 .. :try_end_41} :catchall_43

    .line 97
    monitor-exit p0

    return-void

    .line 75
    :catchall_43
    move-exception v0

    monitor-exit p0

    throw v0
.end method

.method private declared-synchronized close()V
    .registers 4

    monitor-enter p0

    .line 105
    :try_start_1
    iget-boolean v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->closed:Z
    :try_end_3
    .catchall {:try_start_1 .. :try_end_3} :catchall_49

    if-eqz v0, :cond_7

    monitor-exit p0

    return-void

    :cond_7
    const/4 v0, 0x1

    :try_start_8
    iput-boolean v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->closed:Z

    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;

    invoke-virtual {v0}, Lorg/egmp/carplay/ev/app/Subscription;->close()V

    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->worker:Ljava/lang/Thread;

    if-eqz v0, :cond_16

    invoke-virtual {v0}, Ljava/lang/Thread;->interrupt()V

    :cond_16
    invoke-direct {p0}, Lorg/egmp/carplay/ev/app/AppProvider;->release()V
    :try_end_19
    .catchall {:try_start_8 .. :try_end_19} :catchall_49

    .line 106
    :try_start_19
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->app:Lepp/ev/Mod;

    iget-object v0, v0, Lepp/ev/Mod;->classLoader:Ljava/lang/ClassLoader;

    const-string v1, "iap2.service.native_lock"

    const/4 v2, 0x0

    invoke-static {v0, v1, v2}, Lepp/ev/Mod;->get(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    monitor-enter v0
    :try_end_25
    .catchall {:try_start_19 .. :try_end_25} :catchall_2d

    :try_start_25
    invoke-static {}, Lorg/egmp/carplay/ev/app/NativeBridge;->shutdown()V

    monitor-exit v0

    goto :goto_35

    :catchall_2a
    move-exception v1

    monitor-exit v0
    :try_end_2c
    .catchall {:try_start_25 .. :try_end_2c} :catchall_2a

    :try_start_2c
    throw v1
    :try_end_2d
    .catchall {:try_start_2c .. :try_end_2d} :catchall_2d

    :catchall_2d
    move-exception v0

    :try_start_2e
    iget-object v1, p0, Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;

    const-string v2, "native shutdown"

    invoke-virtual {v1, v2, v0}, Lepp/ev/Mod;->error(Ljava/lang/String;Ljava/lang/Throwable;)V

    .line 107
    :goto_35
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->binder:Lcom/tcc/iap2/IIap2Service;
    :try_end_37
    .catchall {:try_start_2e .. :try_end_37} :catchall_49

    if-eqz v0, :cond_47

    :try_start_39
    iget-object v1, p0, Lorg/egmp/carplay/ev/app/AppProvider;->listener:Lcom/tcc/iap2/IIap2Listener;

    invoke-interface {v0, v1}, Lcom/tcc/iap2/IIap2Service;->Iap2SvcStopMain(Lcom/tcc/iap2/IIap2Listener;)Z
    :try_end_3e
    .catchall {:try_start_39 .. :try_end_3e} :catchall_3f

    goto :goto_47

    :catchall_3f
    move-exception v0

    :try_start_40
    iget-object v1, p0, Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;

    const-string v2, "listener unregister"

    invoke-virtual {v1, v2, v0}, Lepp/ev/Mod;->error(Ljava/lang/String;Ljava/lang/Throwable;)V
    :try_end_47
    .catchall {:try_start_40 .. :try_end_47} :catchall_49

    .line 108
    :cond_47
    :goto_47
    monitor-exit p0

    return-void

    .line 104
    :catchall_49
    move-exception v0

    monitor-exit p0

    throw v0
.end method

.method private release()V
    .registers 4

    .line 100
    :try_start_0
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider;->app:Lepp/ev/Mod;

    iget-object v0, v0, Lepp/ev/Mod;->classLoader:Ljava/lang/ClassLoader;

    const-string v1, "iap2.service.native_lock"

    const/4 v2, 0x0

    invoke-static {v0, v1, v2}, Lepp/ev/Mod;->get(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    .line 101
    monitor-enter v0
    :try_end_c
    .catchall {:try_start_0 .. :try_end_c} :catchall_14

    :try_start_c
    invoke-static {}, Lorg/egmp/carplay/ev/app/NativeBridge;->reset()V

    monitor-exit v0

    .line 102
    goto :goto_1c

    .line 101
    :catchall_11
    move-exception v1

    monitor-exit v0
    :try_end_13
    .catchall {:try_start_c .. :try_end_13} :catchall_11

    :try_start_13
    throw v1
    :try_end_14
    .catchall {:try_start_13 .. :try_end_14} :catchall_14

    .line 102
    :catchall_14
    move-exception v0

    iget-object v1, p0, Lorg/egmp/carplay/ev/app/AppProvider;->mod:Lepp/ev/Mod;

    const-string v2, "CarPlayEV release"

    invoke-virtual {v1, v2, v0}, Lepp/ev/Mod;->error(Ljava/lang/String;Ljava/lang/Throwable;)V

    .line 103
    :goto_1c
    return-void
.end method

.method public static declared-synchronized start(Lepp/ev/Mod;Lepp/ev/Mod;Ljava/lang/Object;Ljava/lang/String;)V
    .registers 11
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Throwable;
        }
    .end annotation

    const-class v0, Lorg/egmp/carplay/ev/app/AppProvider;

    monitor-enter v0

    .line 32
    :try_start_3
    sget-object v1, Lorg/egmp/carplay/ev/app/AppProvider;->instance:Lorg/egmp/carplay/ev/app/AppProvider;
    :try_end_5
    .catchall {:try_start_3 .. :try_end_5} :catchall_1ef

    if-eqz v1, :cond_9

    monitor-exit v0

    return-void

    .line 33
    :cond_9
    :try_start_9
    new-instance v1, Lorg/egmp/carplay/ev/app/AppProvider;

    invoke-direct {v1, p0, p1, p2, p3}, Lorg/egmp/carplay/ev/app/AppProvider;-><init>(Lepp/ev/Mod;Lepp/ev/Mod;Ljava/lang/Object;Ljava/lang/String;)V
    :try_end_e
    .catchall {:try_start_9 .. :try_end_e} :catchall_1ef

    .line 36
    :try_start_e
    invoke-static {}, Lorg/egmp/carplay/ev/app/NativeBridge;->open()I

    move-result p3

    if-nez p3, :cond_1ce

    .line 38
    const-string p3, "carplay_theme"

    const-string v2, "off"

    invoke-virtual {p0, p3, v2}, Lepp/ev/Mod;->settingString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p3

    .line 39
    const-string v2, "off"

    invoke-virtual {v2, p3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_2a

    const-string p3, ""

    .line 41
    :cond_2a
    const-string v2, "UTF-8"

    invoke-virtual {p3, v2}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object v2

    invoke-static {v2}, Lorg/egmp/carplay/ev/app/NativeBridge;->theme([B)I

    move-result v2

    .line 42
    invoke-virtual {p3}, Ljava/lang/String;->length()I

    move-result v3

    if-lez v3, :cond_6c

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "CarPlayEV CarPlay theme "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    if-nez v2, :cond_4e

    const-string v2, " in the wireless identification"

    goto :goto_61

    :cond_4e
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, " not set: "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    :goto_61
    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p0, v2}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 44
    :cond_6c
    const-string v2, "carplay_start_session"

    const/4 v3, 0x0

    invoke-virtual {p0, v2, v3}, Lepp/ev/Mod;->settingBoolean(Ljava/lang/String;Z)Z

    move-result v2

    const/4 v4, -0x1

    if-eqz v2, :cond_ad

    .line 46
    const-string v2, "wlan0"

    invoke-static {v2}, Lorg/egmp/carplay/ev/app/StartSession;->addresses(Ljava/lang/String;)Ljava/util/List;

    move-result-object v2

    .line 47
    iget-object v5, p1, Lepp/ev/Mod;->context:Landroid/content/Context;

    invoke-static {p0, v5, p3}, Lorg/egmp/carplay/ev/app/StartSession;->build(Lepp/ev/Mod;Landroid/content/Context;Ljava/lang/String;)[B

    move-result-object v5

    .line 48
    if-eqz v5, :cond_89

    invoke-static {v5}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSession([B)I

    move-result v6

    goto :goto_8a

    :cond_89
    const/4 v6, -0x1

    .line 49
    :goto_8a
    if-eqz v5, :cond_95

    if-eqz v6, :cond_8f

    goto :goto_95

    .line 50
    :cond_8f
    iget-object v5, p1, Lepp/ev/Mod;->context:Landroid/content/Context;

    invoke-static {p0, v5, p3, v2}, Lorg/egmp/carplay/ev/app/StartSession;->watch(Lepp/ev/Mod;Landroid/content/Context;Ljava/lang/String;Ljava/util/List;)V

    goto :goto_ad

    .line 49
    :cond_95
    :goto_95
    if-eqz v5, :cond_ad

    new-instance p3, Ljava/lang/StringBuilder;

    invoke-direct {p3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "CarPlayStart not armed: "

    invoke-virtual {p3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3, v6}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p0, p3}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 53
    :cond_ad
    :goto_ad
    const-string p3, "carplay_engine"

    const-string v2, "electric"

    invoke-virtual {p0, p3, v2}, Lepp/ev/Mod;->settingString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p3

    .line 54
    const-string v2, "electric"

    invoke-virtual {v2, p3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_117

    .line 55
    const-string v2, "gasoline"

    invoke-virtual {v2, p3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_cb

    const/4 v4, 0x0

    goto :goto_d5

    :cond_cb
    const-string v2, "none"

    invoke-virtual {v2, p3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_d4

    goto :goto_d5

    :cond_d4
    const/4 v4, 0x2

    .line 56
    :goto_d5
    invoke-static {v4}, Lorg/egmp/carplay/ev/app/NativeBridge;->engine(I)I

    move-result v2

    .line 57
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "CarPlayEV engine type in the identification: "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    if-nez v2, :cond_ed

    const-string v2, ""

    goto :goto_106

    :cond_ed
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, " (refused: "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v4, ")"

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    :goto_106
    invoke-virtual {p3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    const-string v2, " (EV routing in Apple Maps needs electric)"

    invoke-virtual {p3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p3

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p0, p3}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 59
    :cond_117
    iget-object p3, v1, Lorg/egmp/carplay/ev/app/AppProvider;->source:Lorg/egmp/carplay/ev/app/VehicleSource;

    iget-object p3, p3, Lorg/egmp/carplay/ev/app/VehicleSource;->displayName:Ljava/lang/String;

    const-string v2, "UTF-8"

    invoke-virtual {p3, v2}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object p3

    iget-object v2, v1, Lorg/egmp/carplay/ev/app/AppProvider;->source:Lorg/egmp/carplay/ev/app/VehicleSource;

    iget v2, v2, Lorg/egmp/carplay/ev/app/VehicleSource;->dcW:I

    iget-object v4, v1, Lorg/egmp/carplay/ev/app/AppProvider;->source:Lorg/egmp/carplay/ev/app/VehicleSource;

    iget v4, v4, Lorg/egmp/carplay/ev/app/VehicleSource;->acW:I

    invoke-static {p3, v2, v4}, Lorg/egmp/carplay/ev/app/NativeBridge;->configure([BII)I

    move-result p3

    .line 60
    if-nez p3, :cond_1b5

    .line 61
    iget-object p3, p1, Lepp/ev/Mod;->classLoader:Ljava/lang/ClassLoader;

    const-string v2, "iap2.service.on_bind"

    const/4 v4, 0x1

    new-array v4, v4, [Ljava/lang/Object;

    new-instance v5, Landroid/content/Intent;

    invoke-direct {v5}, Landroid/content/Intent;-><init>()V

    aput-object v5, v4, v3

    invoke-static {p3, v2, p2, v4}, Lepp/ev/Mod;->call(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p3

    .line 62
    check-cast p3, Landroid/os/IBinder;

    invoke-static {p3}, Lcom/tcc/iap2/IIap2Service$Stub;->asInterface(Landroid/os/IBinder;)Lcom/tcc/iap2/IIap2Service;

    move-result-object p3

    iput-object p3, v1, Lorg/egmp/carplay/ev/app/AppProvider;->binder:Lcom/tcc/iap2/IIap2Service;

    .line 63
    new-instance p3, Lcom/tcc/iap2/Iap2ListenerInfo;

    invoke-direct {p3}, Lcom/tcc/iap2/Iap2ListenerInfo;-><init>()V

    const-string v2, "CarPlayEV"

    invoke-virtual {p3, v2}, Lcom/tcc/iap2/Iap2ListenerInfo;->onSetListenerName(Ljava/lang/String;)V

    const/16 v2, 0x100

    invoke-virtual {p3, v2}, Lcom/tcc/iap2/Iap2ListenerInfo;->onSetSupportType(I)V

    .line 64
    sput-object v1, Lorg/egmp/carplay/ev/app/AppProvider;->instance:Lorg/egmp/carplay/ev/app/AppProvider;

    .line 65
    iget-object v2, v1, Lorg/egmp/carplay/ev/app/AppProvider;->binder:Lcom/tcc/iap2/IIap2Service;

    iget-object v4, v1, Lorg/egmp/carplay/ev/app/AppProvider;->listener:Lcom/tcc/iap2/IIap2Listener;

    invoke-interface {v2, v4, p3}, Lcom/tcc/iap2/IIap2Service;->Iap2SvcInit(Lcom/tcc/iap2/IIap2Listener;Lcom/tcc/iap2/Iap2ListenerInfo;)Z

    move-result p3
    :try_end_162
    .catchall {:try_start_e .. :try_end_162} :catchall_1e7

    if-eqz p3, :cond_1ad

    .line 66
    nop

    .line 67
    :try_start_165
    const-string p3, "CarPlayEV semantic listener registered"

    invoke-virtual {p0, p3}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 69
    :try_end_170
    .catchall {:try_start_165 .. :try_end_170} :catchall_1ef

    :try_start_179
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    const-string p2, "CarPlayEV consumption scale "

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    iget-object p2, v1, Lorg/egmp/carplay/ev/app/AppProvider;->source:Lorg/egmp/carplay/ev/app/VehicleSource;

    iget-wide p2, p2, Lorg/egmp/carplay/ev/app/VehicleSource;->appliedScale:D

    invoke-virtual {p1, p2, p3}, Ljava/lang/StringBuilder;->append(D)Ljava/lang/StringBuilder;

    move-result-object p1

    iget-object p2, v1, Lorg/egmp/carplay/ev/app/AppProvider;->source:Lorg/egmp/carplay/ev/app/VehicleSource;

    iget-wide p2, p2, Lorg/egmp/carplay/ev/app/VehicleSource;->appliedScale:D

    const-wide/high16 v1, 0x3ff0000000000000L    # 1.0

    cmpl-double v3, p2, v1

    if-nez v3, :cond_19e

    const-string p2, " (profile values; learning)"

    goto :goto_1a0

    :cond_19e
    const-string p2, " (learned from driving)"

    :goto_1a0
    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lepp/ev/Mod;->log(Ljava/lang/String;)V
    :try_end_1ab
    .catchall {:try_start_179 .. :try_end_1ab} :catchall_1ef

    .line 73
    monitor-exit v0

    return-void

    .line 65
    :cond_1ad
    :try_start_1ad
    new-instance p0, Ljava/lang/IllegalStateException;

    const-string p1, "listener refused"

    invoke-direct {p0, p1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 60
    :cond_1b5
    new-instance p0, Ljava/lang/IllegalStateException;

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    const-string p2, "native identification="

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 36
    :cond_1ce
    new-instance p0, Ljava/lang/IllegalStateException;

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    const-string p2, "native open="

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p0
    :try_end_1e7
    .catchall {:try_start_1ad .. :try_end_1e7} :catchall_1e7

    .line 66
    :catchall_1e7
    move-exception p0

    const/4 p1, 0x0

    :try_start_1e9
    sput-object p1, Lorg/egmp/carplay/ev/app/AppProvider;->instance:Lorg/egmp/carplay/ev/app/AppProvider;

    invoke-direct {v1}, Lorg/egmp/carplay/ev/app/AppProvider;->close()V

    throw p0
    :try_end_1ef
    .catchall {:try_start_1e9 .. :try_end_1ef} :catchall_1ef

    .line 31
    :catchall_1ef
    move-exception p0

    monitor-exit v0

    throw p0
.end method

.method public static declared-synchronized stop()V
    .registers 2

    const-class v0, Lorg/egmp/carplay/ev/app/AppProvider;

    monitor-enter v0

    .line 74
    :try_start_3
    sget-object v1, Lorg/egmp/carplay/ev/app/AppProvider;->instance:Lorg/egmp/carplay/ev/app/AppProvider;

    if-eqz v1, :cond_d

    invoke-direct {v1}, Lorg/egmp/carplay/ev/app/AppProvider;->close()V

    const/4 v1, 0x0

    sput-object v1, Lorg/egmp/carplay/ev/app/AppProvider;->instance:Lorg/egmp/carplay/ev/app/AppProvider;
    :try_end_d
    .catchall {:try_start_3 .. :try_end_d} :catchall_f

    :cond_d
    monitor-exit v0

    return-void

    .line 74
    :catchall_f
    move-exception v1

    monitor-exit v0

    throw v1
.end method
