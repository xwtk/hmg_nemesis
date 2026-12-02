.class final Lioniq6/cpclimate/ClusterSink;
.super Ljava/lang/Thread;
.source "ClusterSink.java"


# static fields
.field static final PORT:I = 0x1bdc

.field static final REPORT_BYTES:J = 0x400000L


# instance fields
.field final out:Lioniq6/cpclimate/VsChannel$Log;

.field final port:I

.field final what:Ljava/lang/String;


# direct methods
.method constructor <init>(Lioniq6/cpclimate/VsChannel$Log;)V
    .registers 4

    const/16 v0, 0x1bdc

    .line 24
    const-string v1, "cluster"

    invoke-direct {p0, p1, v0, v1}, Lioniq6/cpclimate/ClusterSink;-><init>(Lioniq6/cpclimate/VsChannel$Log;ILjava/lang/String;)V

    return-void
.end method

.method constructor <init>(Lioniq6/cpclimate/VsChannel$Log;ILjava/lang/String;)V
    .registers 6

    .line 29
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "cp-climate-"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    .line 30
    iput-object p1, p0, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    .line 31
    iput p2, p0, Lioniq6/cpclimate/ClusterSink;->port:I

    .line 32
    iput-object p3, p0, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    const/4 p1, 0x1

    .line 33
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/ClusterSink;->setDaemon(Z)V

    return-void
.end method


# virtual methods
.method drain(Ljava/net/Socket;)V
    .registers 25

    move-object/from16 v1, p0

    .line 58
    const-string v2, " KB, "

    const-string v3, " stream closed after "

    const-string v4, " s"

    sget-wide v5, Lioniq6/cpclimate/Peers;->WAIT_MS:J

    move-object/from16 v7, p1

    invoke-static {v7, v5, v6}, Lioniq6/cpclimate/Peers;->fromPhone(Ljava/net/Socket;J)Z

    move-result v0

    if-nez v0, :cond_2e

    .line 59
    iget-object v0, v1, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v3, v1, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, " stream from a device that isn\'t the session\'s phone: closed"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v0, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 61
    :try_start_2a
    invoke-virtual {v7}, Ljava/net/Socket;->close()V
    :try_end_2d
    .catchall {:try_start_2a .. :try_end_2d} :catchall_fb

    return-void

    .line 66
    :cond_2e
    iget-object v0, v1, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v6, v1, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v6, " stream from the phone"

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-interface {v0, v5}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 68
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v5

    const-wide/16 v12, 0x0

    .line 70
    :try_start_4c
    invoke-virtual {v7}, Ljava/net/Socket;->getInputStream()Ljava/io/InputStream;

    move-result-object v0

    const/high16 v14, 0x10000

    .line 71
    new-array v14, v14, [B
    :try_end_54
    .catchall {:try_start_4c .. :try_end_54} :catchall_d0

    const-wide/32 v15, 0x400000

    move-wide/from16 v17, v15

    const-wide/16 v19, 0x3e8

    .line 73
    :cond_5b
    :goto_5b
    :try_start_5b
    invoke-virtual {v0, v14}, Ljava/io/InputStream;->read([B)I

    move-result v8

    if-lez v8, :cond_9d

    int-to-long v8, v8

    add-long/2addr v12, v8

    cmp-long v8, v12, v17

    if-ltz v8, :cond_5b

    .line 76
    iget-object v8, v1, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v9, Ljava/lang/StringBuilder;

    invoke-direct {v9}, Ljava/lang/StringBuilder;-><init>()V
    :try_end_6e
    .catchall {:try_start_5b .. :try_end_6e} :catchall_ce

    const-wide/16 v21, 0x400

    :try_start_70
    iget-object v10, v1, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v10, " stream: "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    div-long v10, v12, v21

    invoke-virtual {v9, v10, v11}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v10, " KB in "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v10

    sub-long/2addr v10, v5

    div-long v10, v10, v19

    invoke-virtual {v9, v10, v11}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v9, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v9}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v9

    invoke-interface {v8, v9}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_98
    .catchall {:try_start_70 .. :try_end_98} :catchall_9b

    add-long v17, v17, v15

    goto :goto_5b

    :catchall_9b
    move-exception v0

    goto :goto_d5

    :cond_9d
    const-wide/16 v21, 0x400

    .line 84
    :try_start_9f
    invoke-virtual {v7}, Ljava/net/Socket;->close()V
    :try_end_a2
    .catchall {:try_start_9f .. :try_end_a2} :catchall_a2

    .line 87
    :catchall_a2
    iget-object v0, v1, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    :goto_a9
    iget-object v8, v1, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    div-long v12, v12, v21

    invoke-virtual {v7, v12, v13}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    sub-long/2addr v2, v5

    div-long v2, v2, v19

    invoke-virtual {v7, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v0, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_fb

    :catchall_ce
    move-exception v0

    goto :goto_d3

    :catchall_d0
    move-exception v0

    const-wide/16 v19, 0x3e8

    :goto_d3
    const-wide/16 v21, 0x400

    .line 81
    :goto_d5
    :try_start_d5
    iget-object v8, v1, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v9, Ljava/lang/StringBuilder;

    invoke-direct {v9}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v10, v1, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v10, " stream error: "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v9, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v9}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v8, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_f0
    .catchall {:try_start_d5 .. :try_end_f0} :catchall_fc

    .line 84
    :try_start_f0
    invoke-virtual {v7}, Ljava/net/Socket;->close()V
    :try_end_f3
    .catchall {:try_start_f0 .. :try_end_f3} :catchall_f3

    .line 87
    :catchall_f3
    iget-object v0, v1, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    goto :goto_a9

    :catchall_fb
    :goto_fb
    return-void

    :catchall_fc
    move-exception v0

    .line 84
    :try_start_fd
    invoke-virtual {v7}, Ljava/net/Socket;->close()V
    :try_end_100
    .catchall {:try_start_fd .. :try_end_100} :catchall_100

    .line 87
    :catchall_100
    iget-object v7, v1, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v8, Ljava/lang/StringBuilder;

    invoke-direct {v8}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v9, v1, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    invoke-virtual {v8, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v8, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    div-long v12, v12, v21

    invoke-virtual {v8, v12, v13}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v8, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    sub-long/2addr v2, v5

    div-long v2, v2, v19

    invoke-virtual {v8, v2, v3}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v8, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v8}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v7, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 88
    goto :goto_12d

    :goto_12c
    throw v0

    :goto_12d
    goto :goto_12c
.end method

.method public run()V
    .registers 5

    .line 39
    :try_start_0
    new-instance v0, Ljava/net/ServerSocket;

    invoke-direct {v0}, Ljava/net/ServerSocket;-><init>()V

    const/4 v1, 0x1

    .line 40
    invoke-virtual {v0, v1}, Ljava/net/ServerSocket;->setReuseAddress(Z)V

    .line 41
    new-instance v1, Ljava/net/InetSocketAddress;

    iget v2, p0, Lioniq6/cpclimate/ClusterSink;->port:I

    invoke-direct {v1, v2}, Ljava/net/InetSocketAddress;-><init>(I)V

    invoke-virtual {v0, v1}, Ljava/net/ServerSocket;->bind(Ljava/net/SocketAddress;)V

    .line 42
    iget-object v1, p0, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v3, p0, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, " listening on port "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v3, p0, Lioniq6/cpclimate/ClusterSink;->port:I

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " (experiment)"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 44
    :goto_35
    invoke-virtual {v0}, Ljava/net/ServerSocket;->accept()Ljava/net/Socket;

    move-result-object v1

    .line 45
    new-instance v2, Lioniq6/cpclimate/ClusterSink$1;

    const-string v3, "cp-climate-cluster-conn"

    invoke-direct {v2, p0, v3, v1}, Lioniq6/cpclimate/ClusterSink$1;-><init>(Lioniq6/cpclimate/ClusterSink;Ljava/lang/String;Ljava/net/Socket;)V

    .line 50
    invoke-virtual {v2}, Lioniq6/cpclimate/ClusterSink$1;->start()V
    :try_end_43
    .catchall {:try_start_0 .. :try_end_43} :catchall_44

    goto :goto_35

    :catchall_44
    move-exception v0

    .line 53
    iget-object v1, p0, Lioniq6/cpclimate/ClusterSink;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v3, p0, Lioniq6/cpclimate/ClusterSink;->what:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, " listener stopped: "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v1, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    return-void
.end method
