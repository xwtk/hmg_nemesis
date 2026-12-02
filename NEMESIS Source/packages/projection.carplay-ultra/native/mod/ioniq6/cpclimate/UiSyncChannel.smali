.class final Lioniq6/cpclimate/UiSyncChannel;
.super Ljava/lang/Thread;
.source "UiSyncChannel.java"


# static fields
.field static final KEYS:Ljava/lang/String; = "cpc-vs-3.key"

.field static final MAX_LOGGED:I = 0x12c

.field static final PORT:I = 0x1bdf


# instance fields
.field final dir:Ljava/io/File;

.field final out:Lioniq6/cpclimate/VsChannel$Log;

.field final sync:Lioniq6/cpclimate/UiSync;


# direct methods
.method constructor <init>(Ljava/io/File;Lioniq6/cpclimate/VsChannel$Log;Lioniq6/cpclimate/UiSync$Layout;)V
    .registers 5

    .line 27
    const-string v0, "cp-climate-uisync"

    invoke-direct {p0, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    .line 24
    new-instance v0, Lioniq6/cpclimate/UiSync;

    invoke-direct {v0}, Lioniq6/cpclimate/UiSync;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    .line 28
    iput-object p1, p0, Lioniq6/cpclimate/UiSyncChannel;->dir:Ljava/io/File;

    .line 29
    iput-object p2, p0, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    .line 30
    iput-object p3, v0, Lioniq6/cpclimate/UiSync;->wanted:Lioniq6/cpclimate/UiSync$Layout;

    const/4 p1, 0x1

    .line 31
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/UiSyncChannel;->setDaemon(Z)V

    return-void
.end method

.method static hex([BII)Ljava/lang/String;
    .registers 8

    .line 167
    new-instance v0, Ljava/lang/StringBuilder;

    mul-int/lit8 v1, p2, 0x2

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(I)V

    const/4 v1, 0x0

    :goto_8
    if-ge v1, p2, :cond_29

    add-int v2, p1, v1

    .line 168
    aget-byte v3, p0, v2

    shr-int/lit8 v3, v3, 0x4

    and-int/lit8 v3, v3, 0xf

    const/16 v4, 0x10

    invoke-static {v3, v4}, Ljava/lang/Character;->forDigit(II)C

    move-result v3

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    aget-byte v2, p0, v2

    and-int/lit8 v2, v2, 0xf

    invoke-static {v2, v4}, Ljava/lang/Character;->forDigit(II)C

    move-result v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    add-int/lit8 v1, v1, 0x1

    goto :goto_8

    .line 169
    :cond_29
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static readKeys(Ljava/io/File;Ljava/lang/String;)[B
    .registers 7

    const/16 v0, 0x48

    .line 147
    new-array v1, v0, [B

    const/4 v2, 0x0

    .line 149
    :try_start_5
    new-instance v3, Ljava/io/FileInputStream;

    new-instance v4, Ljava/io/File;

    invoke-direct {v4, p0, p1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-direct {v3, v4}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V
    :try_end_f
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_f} :catch_29

    const/4 p0, 0x0

    :goto_10
    if-ge p0, v0, :cond_25

    rsub-int/lit8 p1, p0, 0x48

    .line 153
    :try_start_14
    invoke-virtual {v3, v1, p0, p1}, Ljava/io/InputStream;->read([BII)I

    move-result p1
    :try_end_18
    .catchall {:try_start_14 .. :try_end_18} :catchall_20

    if-gez p1, :cond_1e

    .line 159
    :try_start_1a
    invoke-virtual {v3}, Ljava/io/InputStream;->close()V

    return-object v2

    :cond_1e
    add-int/2addr p0, p1

    goto :goto_10

    :catchall_20
    move-exception p0

    invoke-virtual {v3}, Ljava/io/InputStream;->close()V

    .line 160
    throw p0

    .line 159
    :cond_25
    invoke-virtual {v3}, Ljava/io/InputStream;->close()V
    :try_end_28
    .catch Ljava/lang/Exception; {:try_start_1a .. :try_end_28} :catch_29

    return-object v1

    :catch_29
    return-object v2
.end method


# virtual methods
.method public run()V
    .registers 6

    const-string v0, "SYNC listening on port 7135 (uiSync experiment, cluster layout "

    .line 37
    :try_start_2
    new-instance v1, Ljava/net/ServerSocket;

    invoke-direct {v1}, Ljava/net/ServerSocket;-><init>()V

    const/4 v2, 0x1

    .line 38
    invoke-virtual {v1, v2}, Ljava/net/ServerSocket;->setReuseAddress(Z)V

    .line 39
    new-instance v2, Ljava/net/InetSocketAddress;

    const/16 v3, 0x1bdf

    invoke-direct {v2, v3}, Ljava/net/InetSocketAddress;-><init>(I)V

    invoke-virtual {v1, v2}, Ljava/net/ServerSocket;->bind(Ljava/net/SocketAddress;)V

    .line 40
    iget-object v2, p0, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    .line 41
    iget-object v0, p0, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    iget-object v0, v0, Lioniq6/cpclimate/UiSync;->wanted:Lioniq6/cpclimate/UiSync$Layout;

    if-nez v0, :cond_25

    const-string v0, "not requested"

    goto :goto_45

    :cond_25
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v4, p0, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    iget-object v4, v4, Lioniq6/cpclimate/UiSync;->wanted:Lioniq6/cpclimate/UiSync$Layout;

    iget-object v4, v4, Lioniq6/cpclimate/UiSync$Layout;->name:Ljava/lang/String;

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, " "

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget-object v4, p0, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    iget-object v4, v4, Lioniq6/cpclimate/UiSync;->wanted:Lioniq6/cpclimate/UiSync$Layout;

    iget-object v4, v4, Lioniq6/cpclimate/UiSync$Layout;->palette:Ljava/lang/String;

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    :goto_45
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, ")"

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 40
    invoke-interface {v2, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 43
    :goto_54
    invoke-virtual {v1}, Ljava/net/ServerSocket;->accept()Ljava/net/Socket;

    move-result-object v0

    .line 44
    new-instance v2, Lioniq6/cpclimate/UiSyncChannel$1;

    const-string v3, "cp-climate-uisync-conn"

    invoke-direct {v2, p0, v3, v0}, Lioniq6/cpclimate/UiSyncChannel$1;-><init>(Lioniq6/cpclimate/UiSyncChannel;Ljava/lang/String;Ljava/net/Socket;)V

    .line 49
    invoke-virtual {v2}, Lioniq6/cpclimate/UiSyncChannel$1;->start()V
    :try_end_62
    .catchall {:try_start_2 .. :try_end_62} :catchall_63

    goto :goto_54

    :catchall_63
    move-exception v0

    .line 52
    iget-object v1, p0, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "SYNC listener stopped: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v1, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    return-void
.end method

.method serve(Ljava/net/Socket;)V
    .registers 24

    move-object/from16 v1, p0

    move-object/from16 v2, p1

    .line 57
    sget-wide v3, Lioniq6/cpclimate/Peers;->WAIT_MS:J

    invoke-static {v2, v3, v4}, Lioniq6/cpclimate/Peers;->fromPhone(Ljava/net/Socket;J)Z

    move-result v0

    if-nez v0, :cond_17

    .line 58
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v3, "SYNC connection from a device that isn\'t the session\'s phone: closed"

    invoke-interface {v0, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 60
    :try_start_13
    invoke-virtual {v2}, Ljava/net/Socket;->close()V
    :try_end_16
    .catchall {:try_start_13 .. :try_end_16} :catchall_287

    return-void

    .line 65
    :cond_17
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v3, "SYNC connection from the phone"

    invoke-interface {v0, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    const/4 v3, 0x0

    .line 68
    :try_start_1f
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->dir:Ljava/io/File;

    const-string v4, "cpc-vs-3.key"

    invoke-static {v0, v4}, Lioniq6/cpclimate/UiSyncChannel;->readKeys(Ljava/io/File;Ljava/lang/String;)[B

    move-result-object v0
    :try_end_27
    .catchall {:try_start_1f .. :try_end_27} :catchall_264

    if-nez v0, :cond_37

    .line 70
    :try_start_29
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v4, "SYNC no keys from the SETUP: closed"

    invoke-interface {v0, v4}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_30
    .catchall {:try_start_29 .. :try_end_30} :catchall_34

    .line 141
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    return-void

    :catchall_34
    move-exception v0

    goto/16 :goto_266

    :cond_37
    const/16 v4, 0x20

    .line 73
    :try_start_39
    new-array v5, v4, [B

    new-array v6, v4, [B

    const/16 v7, 0x8

    .line 74
    invoke-static {v0, v7, v5, v3, v4}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    const/16 v7, 0x28

    .line 75
    invoke-static {v0, v7, v6, v3, v4}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    .line 76
    new-instance v7, Lioniq6/cpclimate/ChaChaPoly;

    invoke-direct {v7, v5, v6}, Lioniq6/cpclimate/ChaChaPoly;-><init>([B[B)V

    .line 77
    invoke-virtual {v2}, Ljava/net/Socket;->getInputStream()Ljava/io/InputStream;

    move-result-object v5

    .line 78
    new-instance v6, Lioniq6/cpclimate/VsChannel$Writer;

    invoke-virtual {v2}, Ljava/net/Socket;->getOutputStream()Ljava/io/OutputStream;

    move-result-object v0

    invoke-direct {v6, v2, v0, v7}, Lioniq6/cpclimate/VsChannel$Writer;-><init>(Ljava/net/Socket;Ljava/io/OutputStream;Lioniq6/cpclimate/ChaChaPoly;)V

    .line 79
    iget-object v8, v1, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    monitor-enter v8
    :try_end_5c
    .catchall {:try_start_39 .. :try_end_5c} :catchall_264

    .line 80
    :try_start_5c
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    invoke-virtual {v0}, Lioniq6/cpclimate/UiSync;->reopen()V

    .line 81
    monitor-exit v8
    :try_end_62
    .catchall {:try_start_5c .. :try_end_62} :catchall_261

    const/high16 v0, 0x10000

    .line 82
    :try_start_64
    new-array v0, v0, [B

    .line 84
    new-instance v8, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v8}, Ljava/io/ByteArrayOutputStream;-><init>()V
    :try_end_6b
    .catchall {:try_start_64 .. :try_end_6b} :catchall_264

    const/4 v9, 0x0

    const/4 v10, 0x0

    const/4 v11, 0x0

    .line 86
    :goto_6e
    :try_start_6e
    array-length v12, v0

    if-ne v9, v12, :cond_78

    array-length v12, v0

    mul-int/lit8 v12, v12, 0x2

    invoke-static {v0, v12}, Ljava/util/Arrays;->copyOf([BI)[B

    move-result-object v0

    :cond_78
    move-object v12, v0

    .line 87
    array-length v0, v12

    sub-int/2addr v0, v9

    invoke-virtual {v5, v12, v9, v0}, Ljava/io/InputStream;->read([BII)I

    move-result v0

    if-gez v0, :cond_a1

    .line 137
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "SYNC connection closed by the phone after "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3, v10}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, " package(s)"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-interface {v0, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_9c
    .catchall {:try_start_6e .. :try_end_9c} :catchall_25e

    .line 141
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    goto/16 :goto_287

    :cond_a1
    add-int/2addr v9, v0

    .line 90
    :try_start_a2
    invoke-virtual {v7, v12, v9, v8}, Lioniq6/cpclimate/ChaChaPoly;->open([BILjava/io/ByteArrayOutputStream;)I

    move-result v0

    if-gez v0, :cond_b3

    .line 92
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v3, "SYNC a frame didn\'t authenticate: closed"

    invoke-interface {v0, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_af
    .catchall {:try_start_a2 .. :try_end_af} :catchall_25e

    .line 141
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    return-void

    :cond_b3
    sub-int/2addr v9, v0

    .line 95
    :try_start_b4
    invoke-static {v12, v0, v12, v3, v9}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    .line 97
    invoke-virtual {v8}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v13

    const/4 v14, 0x0

    .line 99
    :goto_bc
    array-length v0, v13

    sub-int/2addr v0, v14

    if-lt v0, v4, :cond_240

    .line 100
    invoke-static {v13, v14}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v15

    if-lt v15, v4, :cond_221

    const/high16 v0, 0x400000

    if-le v15, v0, :cond_cc

    goto/16 :goto_221

    .line 105
    :cond_cc
    array-length v0, v13

    sub-int/2addr v0, v14

    if-ge v0, v15, :cond_d2

    goto/16 :goto_240

    :cond_d2
    add-int/lit8 v0, v14, 0x4

    .line 106
    invoke-static {v13, v0}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v0

    const/16 v16, 0x20

    add-int/lit8 v4, v14, 0x14

    .line 107
    invoke-static {v13, v4}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v4

    int-to-long v3, v4

    shl-long v3, v3, v16

    add-int/lit8 v2, v14, 0x18

    invoke-static {v13, v2}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v2

    move-wide/from16 v18, v3

    int-to-long v2, v2

    const-wide v20, 0xffffffffL

    and-long v2, v2, v20

    or-long v2, v18, v2

    add-int/lit8 v4, v15, -0x20

    add-int/lit8 v10, v10, 0x1

    move/from16 v18, v4

    const v4, 0x73796e63

    move-object/from16 v19, v5

    const v5, 0x72706c79

    if-ne v0, v4, :cond_112

    move-object/from16 v17, v7

    const/4 v4, 0x0

    .line 110
    new-array v7, v4, [B

    invoke-static {v5, v4, v2, v3, v7}, Lioniq6/cpclimate/VsChannel;->pack(IIJ[B)[B

    move-result-object v2

    invoke-virtual {v6, v2}, Lioniq6/cpclimate/VsChannel$Writer;->send([B)V
    :try_end_111
    .catchall {:try_start_b4 .. :try_end_111} :catchall_25e

    goto :goto_115

    :cond_112
    move-object/from16 v17, v7

    const/4 v4, 0x0

    :goto_115
    if-eq v0, v5, :cond_20f

    if-lez v18, :cond_20f

    add-int/lit8 v0, v14, 0x20

    add-int v2, v14, v15

    .line 112
    :try_start_11d
    invoke-static {v13, v0, v2}, Ljava/util/Arrays;->copyOfRange([BII)[B

    move-result-object v2

    .line 115
    iget-object v3, v1, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    monitor-enter v3
    :try_end_124
    .catchall {:try_start_11d .. :try_end_124} :catchall_20b

    const/16 v5, 0x12c

    .line 117
    :try_start_126
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    invoke-virtual {v0, v2}, Lioniq6/cpclimate/UiSync;->handle([B)Ljava/util/List;

    move-result-object v0
    :try_end_12c
    .catch Ljava/lang/IllegalArgumentException; {:try_start_126 .. :try_end_12c} :catch_131
    .catchall {:try_start_126 .. :try_end_12c} :catchall_12d

    goto :goto_161

    :catchall_12d
    move-exception v0

    move v7, v10

    goto/16 :goto_205

    :catch_131
    move-exception v0

    .line 119
    :try_start_132
    sget-object v7, Ljava/util/Collections;->EMPTY_LIST:Ljava/util/List;

    add-int/lit8 v18, v11, 0x1

    if-ge v11, v5, :cond_15e

    .line 120
    iget-object v11, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "SYNC unreadable message ("

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/IllegalArgumentException;->getMessage()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "): "

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {v2}, Lioniq6/cpclimate/UiSync;->describe([B)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v11, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_15e
    move-object v0, v7

    move/from16 v11, v18

    .line 122
    :goto_161
    new-instance v4, Ljava/util/ArrayList;

    iget-object v5, v1, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    iget-object v5, v5, Lioniq6/cpclimate/UiSync;->choices:Ljava/util/List;

    invoke-direct {v4, v5}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    .line 123
    iget-object v5, v1, Lioniq6/cpclimate/UiSyncChannel;->sync:Lioniq6/cpclimate/UiSync;

    iget-object v5, v5, Lioniq6/cpclimate/UiSync;->choices:Ljava/util/List;

    invoke-interface {v5}, Ljava/util/List;->clear()V

    .line 124
    monitor-exit v3
    :try_end_172
    .catchall {:try_start_132 .. :try_end_172} :catchall_12d

    add-int/lit8 v3, v11, 0x1

    const/16 v5, 0x12c

    if-ge v11, v5, :cond_192

    .line 125
    :try_start_178
    iget-object v5, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    const-string v11, "SYNC phone: "

    invoke-virtual {v7, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {v2}, Lioniq6/cpclimate/UiSync;->describe([B)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v7, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v5, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_192
    .catchall {:try_start_178 .. :try_end_192} :catchall_25e

    .line 126
    :cond_192
    :try_start_192
    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_196
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_1d9

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, [B
    :try_end_1a2
    .catchall {:try_start_192 .. :try_end_1a2} :catchall_20b

    const v5, 0x636d6e64

    move/from16 v18, v9

    move v7, v10

    const-wide/16 v9, 0x0

    const v11, 0x6173796e

    .line 127
    :try_start_1ad
    invoke-static {v11, v5, v9, v10, v2}, Lioniq6/cpclimate/VsChannel;->pack(IIJ[B)[B

    move-result-object v5

    invoke-virtual {v6, v5}, Lioniq6/cpclimate/VsChannel$Writer;->send([B)V

    add-int/lit8 v5, v3, 0x1

    const/16 v9, 0x12c

    if-ge v3, v9, :cond_1d4

    .line 128
    iget-object v3, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V

    const-string v11, "SYNC car: "

    invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {v2}, Lioniq6/cpclimate/UiSync;->describe([B)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v10, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v10}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v3, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_1d4
    move v3, v5

    move v10, v7

    move/from16 v9, v18

    goto :goto_196

    :cond_1d9
    move/from16 v18, v9

    move v7, v10

    .line 130
    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_1e0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_203

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    iget-object v4, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    const-string v9, "SYNC the phone picked "

    invoke-virtual {v5, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v4, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_202
    .catchall {:try_start_1ad .. :try_end_202} :catchall_207

    goto :goto_1e0

    :cond_203
    move v11, v3

    goto :goto_212

    .line 124
    :goto_205
    :try_start_205
    monitor-exit v3
    :try_end_206
    .catchall {:try_start_205 .. :try_end_206} :catchall_209

    :try_start_206
    throw v0
    :try_end_207
    .catchall {:try_start_206 .. :try_end_207} :catchall_207

    :catchall_207
    move-exception v0

    goto :goto_20d

    :catchall_209
    move-exception v0

    goto :goto_205

    :catchall_20b
    move-exception v0

    move v7, v10

    :goto_20d
    move v3, v7

    goto :goto_266

    :cond_20f
    move/from16 v18, v9

    move v7, v10

    :goto_212
    add-int/2addr v14, v15

    move-object/from16 v2, p1

    move v10, v7

    move-object/from16 v7, v17

    move/from16 v9, v18

    move-object/from16 v5, v19

    const/4 v3, 0x0

    const/16 v4, 0x20

    goto/16 :goto_bc

    .line 102
    :cond_221
    :goto_221
    :try_start_221
    iget-object v0, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "SYNC implausible package size "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v15}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, ": closed"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v0, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_23c
    .catchall {:try_start_221 .. :try_end_23c} :catchall_25e

    .line 141
    invoke-static/range {p1 .. p1}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    return-void

    :cond_240
    :goto_240
    move-object/from16 v19, v5

    move-object/from16 v17, v7

    move/from16 v18, v9

    const/16 v16, 0x20

    .line 134
    :try_start_248
    invoke-virtual {v8}, Ljava/io/ByteArrayOutputStream;->reset()V

    .line 135
    array-length v0, v13

    sub-int/2addr v0, v14

    invoke-virtual {v8, v13, v14, v0}, Ljava/io/ByteArrayOutputStream;->write([BII)V
    :try_end_250
    .catchall {:try_start_248 .. :try_end_250} :catchall_25e

    move-object/from16 v2, p1

    move-object v0, v12

    move-object/from16 v7, v17

    move/from16 v9, v18

    move-object/from16 v5, v19

    const/4 v3, 0x0

    const/16 v4, 0x20

    goto/16 :goto_6e

    :catchall_25e
    move-exception v0

    move v3, v10

    goto :goto_266

    :catchall_261
    move-exception v0

    .line 81
    :try_start_262
    monitor-exit v8
    :try_end_263
    .catchall {:try_start_262 .. :try_end_263} :catchall_261

    :try_start_263
    throw v0
    :try_end_264
    .catchall {:try_start_263 .. :try_end_264} :catchall_264

    :catchall_264
    move-exception v0

    const/4 v3, 0x0

    .line 139
    :goto_266
    :try_start_266
    iget-object v2, v1, Lioniq6/cpclimate/UiSyncChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "SYNC connection ended after "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " package(s): "

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v2, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_284
    .catchall {:try_start_266 .. :try_end_284} :catchall_288

    .line 141
    invoke-static/range {p1 .. p1}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    :catchall_287
    :goto_287
    return-void

    :catchall_288
    move-exception v0

    invoke-static/range {p1 .. p1}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    .line 142
    goto :goto_28e

    :goto_28d
    throw v0

    :goto_28e
    goto :goto_28d
.end method
