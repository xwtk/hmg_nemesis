.class final Lioniq6/cpclimate/Peers;
.super Ljava/lang/Object;
.source "Peers.java"


# static fields
.field static volatile WAIT_MS:J = 0x3a98L

.field private static final lock:Ljava/lang/Object;

.field private static phone:Ljava/net/InetAddress;


# direct methods
.method static constructor <clinit>()V
    .registers 1

    .line 19
    new-instance v0, Ljava/lang/Object;

    invoke-direct {v0}, Ljava/lang/Object;-><init>()V

    sput-object v0, Lioniq6/cpclimate/Peers;->lock:Ljava/lang/Object;

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 22
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static fromPhone(Ljava/net/Socket;J)Z
    .registers 10

    .line 56
    invoke-virtual {p0}, Ljava/net/Socket;->getInetAddress()Ljava/net/InetAddress;

    move-result-object p0

    const/4 v0, 0x0

    if-nez p0, :cond_8

    return v0

    .line 58
    :cond_8
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    add-long/2addr v1, p1

    .line 59
    sget-object p1, Lioniq6/cpclimate/Peers;->lock:Ljava/lang/Object;

    monitor-enter p1

    .line 61
    :goto_10
    :try_start_10
    sget-object p2, Lioniq6/cpclimate/Peers;->phone:Ljava/net/InetAddress;

    if-eqz p2, :cond_1d

    invoke-static {p2, p0}, Lioniq6/cpclimate/Peers;->same(Ljava/net/InetAddress;Ljava/net/InetAddress;)Z

    move-result p2

    if-eqz p2, :cond_1d

    const/4 p0, 0x1

    monitor-exit p1

    return p0

    .line 62
    :cond_1d
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v3

    sub-long v3, v1, v3

    const-wide/16 v5, 0x0

    cmp-long p2, v3, v5

    if-gtz p2, :cond_2b

    .line 63
    monitor-exit p1
    :try_end_2a
    .catchall {:try_start_10 .. :try_end_2a} :catchall_33

    return v0

    .line 65
    :cond_2b
    :try_start_2b
    sget-object p2, Lioniq6/cpclimate/Peers;->lock:Ljava/lang/Object;

    invoke-virtual {p2, v3, v4}, Ljava/lang/Object;->wait(J)V
    :try_end_30
    .catch Ljava/lang/InterruptedException; {:try_start_2b .. :try_end_30} :catch_31
    .catchall {:try_start_2b .. :try_end_30} :catchall_33

    goto :goto_10

    .line 67
    :catch_31
    :try_start_31
    monitor-exit p1

    return v0

    :catchall_33
    move-exception p0

    .line 70
    monitor-exit p1
    :try_end_35
    .catchall {:try_start_31 .. :try_end_35} :catchall_33

    goto :goto_37

    :goto_36
    throw p0

    :goto_37
    goto :goto_36
.end method

.method static isPhone(Ljava/net/InetAddress;)Z
    .registers 3

    .line 43
    sget-object v0, Lioniq6/cpclimate/Peers;->lock:Ljava/lang/Object;

    monitor-enter v0

    if-eqz p0, :cond_13

    .line 44
    :try_start_5
    sget-object v1, Lioniq6/cpclimate/Peers;->phone:Ljava/net/InetAddress;

    if-eqz v1, :cond_13

    invoke-static {v1, p0}, Lioniq6/cpclimate/Peers;->same(Ljava/net/InetAddress;Ljava/net/InetAddress;)Z

    move-result p0

    if-eqz p0, :cond_13

    const/4 p0, 0x1

    goto :goto_14

    :catchall_11
    move-exception p0

    goto :goto_16

    :cond_13
    const/4 p0, 0x0

    :goto_14
    monitor-exit v0

    return p0

    .line 45
    :goto_16
    monitor-exit v0
    :try_end_17
    .catchall {:try_start_5 .. :try_end_17} :catchall_11

    throw p0
.end method

.method static phone()Ljava/net/InetAddress;
    .registers 2

    .line 49
    sget-object v0, Lioniq6/cpclimate/Peers;->lock:Ljava/lang/Object;

    monitor-enter v0

    .line 50
    :try_start_3
    sget-object v1, Lioniq6/cpclimate/Peers;->phone:Ljava/net/InetAddress;

    monitor-exit v0

    return-object v1

    :catchall_7
    move-exception v1

    .line 51
    monitor-exit v0
    :try_end_9
    .catchall {:try_start_3 .. :try_end_9} :catchall_7

    throw v1
.end method

.method static phoneIs(Ljava/net/InetAddress;)V
    .registers 2

    if-nez p0, :cond_3

    return-void

    .line 28
    :cond_3
    sget-object v0, Lioniq6/cpclimate/Peers;->lock:Ljava/lang/Object;

    monitor-enter v0

    .line 29
    :try_start_6
    sput-object p0, Lioniq6/cpclimate/Peers;->phone:Ljava/net/InetAddress;

    .line 30
    invoke-virtual {v0}, Ljava/lang/Object;->notifyAll()V

    .line 31
    monitor-exit v0

    return-void

    :catchall_d
    move-exception p0

    monitor-exit v0
    :try_end_f
    .catchall {:try_start_6 .. :try_end_f} :catchall_d

    throw p0
.end method

.method static same(Ljava/net/InetAddress;Ljava/net/InetAddress;)Z
    .registers 2

    .line 75
    invoke-virtual {p0}, Ljava/net/InetAddress;->getAddress()[B

    move-result-object p0

    invoke-virtual {p1}, Ljava/net/InetAddress;->getAddress()[B

    move-result-object p1

    invoke-static {p0, p1}, Ljava/util/Arrays;->equals([B[B)Z

    move-result p0

    return p0
.end method

.method static sessionEnded()V
    .registers 2

    .line 36
    sget-object v0, Lioniq6/cpclimate/Peers;->lock:Ljava/lang/Object;

    monitor-enter v0

    const/4 v1, 0x0

    .line 37
    :try_start_4
    sput-object v1, Lioniq6/cpclimate/Peers;->phone:Ljava/net/InetAddress;

    .line 38
    monitor-exit v0

    return-void

    :catchall_8
    move-exception v1

    monitor-exit v0
    :try_end_a
    .catchall {:try_start_4 .. :try_end_a} :catchall_8

    throw v1
.end method
