.class final Lioniq6/cpclimate/VideoMessages;
.super Ljava/lang/Thread;
.source "VideoMessages.java"


# static fields
.field static final HEAD:I = 0x1c

.field static final MAX_SHOWN:I = 0x258

.field static final OUT_PORT:I = 0x1be1

.field static final PORT:I = 0x1be0

.field static final TOKEN:I = 0x10

.field static volatile engineMessage:Ljava/lang/reflect/Method;

.field static volatile engineSessionEnded:Ljava/lang/reflect/Method;

.field static volatile engineShow:Ljava/lang/reflect/Method;

.field static volatile instance:Lioniq6/cpclimate/VideoMessages;

.field static volatile token:[B


# instance fields
.field answered:I

.field answers:Ljava/net/DatagramSocket;

.field count:I

.field itemUuid:Ljava/lang/Object;

.field final out:Lioniq6/cpclimate/VsChannel$Log;

.field final outbox:Ljava/util/concurrent/LinkedBlockingQueue;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/concurrent/LinkedBlockingQueue<",
            "[",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation
.end field

.field refused:I

.field sender:Ljava/lang/Thread;


# direct methods
.method constructor <init>(Lioniq6/cpclimate/VsChannel$Log;)V
    .registers 4

    .line 41
    const-string v0, "cp-climate-video-messages"

    invoke-direct {p0, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    .line 219
    new-instance v0, Ljava/util/concurrent/LinkedBlockingQueue;

    const/16 v1, 0x100

    invoke-direct {v0, v1}, Ljava/util/concurrent/LinkedBlockingQueue;-><init>(I)V

    iput-object v0, p0, Lioniq6/cpclimate/VideoMessages;->outbox:Ljava/util/concurrent/LinkedBlockingQueue;

    .line 42
    iput-object p1, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    const/4 p1, 0x1

    .line 43
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/VideoMessages;->setDaemon(Z)V

    .line 44
    sput-object p0, Lioniq6/cpclimate/VideoMessages;->instance:Lioniq6/cpclimate/VideoMessages;

    return-void
.end method

.method static synthetic access$000(Lioniq6/cpclimate/VideoMessages;JLjava/util/Map;)V
    .registers 4

    .line 28
    invoke-direct {p0, p1, p2, p3}, Lioniq6/cpclimate/VideoMessages;->sendNow(JLjava/util/Map;)V

    return-void
.end method

.method static datagram(JLjava/util/Map;)[B
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;)[B"
        }
    .end annotation

    .line 235
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 236
    const-string v1, "data"

    invoke-static {p2}, Lioniq6/cpclimate/Bplist;->encode(Ljava/lang/Object;)[B

    move-result-object p2

    invoke-interface {v0, v1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 237
    new-instance p2, Ljava/util/LinkedHashMap;

    invoke-direct {p2}, Ljava/util/LinkedHashMap;-><init>()V

    .line 238
    const-string v1, "params"

    invoke-interface {p2, v1, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 239
    invoke-static {p2}, Lioniq6/cpclimate/Bplist;->encode(Ljava/lang/Object;)[B

    move-result-object p2

    .line 240
    array-length v0, p2

    const/16 v1, 0x1c

    add-int/2addr v0, v1

    new-array v0, v0, [B

    const/16 v2, 0x43

    const/4 v3, 0x0

    .line 241
    aput-byte v2, v0, v3

    const/4 v2, 0x1

    const/16 v4, 0x50

    aput-byte v4, v0, v2

    const/4 v2, 0x2

    const/16 v4, 0x56

    aput-byte v4, v0, v2

    const/4 v2, 0x3

    const/16 v4, 0x32

    aput-byte v4, v0, v2

    .line 242
    sget-object v2, Lioniq6/cpclimate/VideoMessages;->token:[B

    if-eqz v2, :cond_40

    const/4 v4, 0x4

    const/16 v5, 0x10

    .line 243
    invoke-static {v2, v3, v0, v4, v5}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    :cond_40
    const/4 v2, 0x0

    :goto_41
    const/16 v4, 0x8

    if-ge v2, v4, :cond_54

    add-int/lit8 v4, v2, 0x14

    mul-int/lit8 v5, v2, 0x8

    rsub-int/lit8 v5, v5, 0x38

    ushr-long v5, p0, v5

    long-to-int v6, v5

    int-to-byte v5, v6

    .line 244
    aput-byte v5, v0, v4

    add-int/lit8 v2, v2, 0x1

    goto :goto_41

    .line 245
    :cond_54
    array-length p0, p2

    invoke-static {p2, v3, v0, v1, p0}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    return-object v0
.end method

.method static describe(Ljava/util/Map;II)Ljava/lang/String;
    .registers 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "**>;II)",
            "Ljava/lang/String;"
        }
    .end annotation

    .line 297
    const-string v0, "video: message "

    if-nez p0, :cond_1e

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p2, ": unreadable ("

    invoke-virtual {p0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, " bytes)"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 298
    :cond_1e
    const-string p1, "kind"

    invoke-interface {p0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    .line 299
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p2, ": "

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, "type"

    invoke-interface {p0, p2}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    if-eqz p1, :cond_50

    new-instance p0, Ljava/lang/StringBuilder;

    const-string p2, " ("

    invoke-direct {p0, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p1, ")"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    goto :goto_52

    :cond_50
    const-string p0, ""

    :goto_52
    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static engineLog(Ljava/lang/String;)V
    .registers 2

    .line 120
    sget-object v0, Lioniq6/cpclimate/VideoMessages;->instance:Lioniq6/cpclimate/VideoMessages;

    if-eqz v0, :cond_9

    .line 121
    iget-object v0, v0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    invoke-interface {v0, p0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_9
    return-void
.end method

.method static engineSend(JLjava/util/Map;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 115
    sget-object v0, Lioniq6/cpclimate/VideoMessages;->instance:Lioniq6/cpclimate/VideoMessages;

    if-eqz v0, :cond_7

    .line 116
    invoke-virtual {v0, p0, p1, p2}, Lioniq6/cpclimate/VideoMessages;->sendAnswer(JLjava/util/Map;)V

    :cond_7
    return-void
.end method

.method static message([BI)Ljava/util/Map;
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([BI)",
            "Ljava/util/Map<",
            "**>;"
        }
    .end annotation

    const/4 v0, 0x0

    const/16 v1, 0x1c

    if-lt p1, v1, :cond_5a

    const/4 v2, 0x0

    .line 168
    aget-byte v3, p0, v2

    const/16 v4, 0x43

    if-ne v3, v4, :cond_5a

    const/4 v3, 0x1

    aget-byte v3, p0, v3

    const/16 v4, 0x50

    if-ne v3, v4, :cond_5a

    const/4 v3, 0x2

    aget-byte v3, p0, v3

    const/16 v4, 0x56

    if-ne v3, v4, :cond_5a

    const/4 v3, 0x3

    aget-byte v3, p0, v3

    const/16 v4, 0x31

    if-eq v3, v4, :cond_22

    goto :goto_5a

    :cond_22
    sub-int/2addr p1, v1

    .line 169
    new-array v3, p1, [B

    .line 170
    invoke-static {p0, v1, v3, v2, p1}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    .line 171
    invoke-static {v3}, Lioniq6/cpclimate/Bplist;->decode([B)Ljava/lang/Object;

    move-result-object p0

    .line 172
    instance-of p1, p0, Ljava/util/Map;

    if-eqz p1, :cond_39

    check-cast p0, Ljava/util/Map;

    const-string p1, "params"

    invoke-interface {p0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    goto :goto_3a

    :cond_39
    move-object p0, v0

    .line 173
    :goto_3a
    instance-of p1, p0, Ljava/util/Map;

    if-eqz p1, :cond_47

    check-cast p0, Ljava/util/Map;

    const-string p1, "data"

    invoke-interface {p0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    goto :goto_48

    :cond_47
    move-object p0, v0

    .line 174
    :goto_48
    instance-of p1, p0, [B

    if-nez p1, :cond_4d

    return-object v0

    .line 175
    :cond_4d
    check-cast p0, [B

    invoke-static {p0}, Lioniq6/cpclimate/Bplist;->decode([B)Ljava/lang/Object;

    move-result-object p0

    .line 176
    instance-of p1, p0, Ljava/util/Map;

    if-eqz p1, :cond_5a

    check-cast p0, Ljava/util/Map;

    return-object p0

    :cond_5a
    :goto_5a
    return-object v0
.end method

.method static declared-synchronized newToken(Ljava/io/File;Lioniq6/cpclimate/VsChannel$Log;)V
    .registers 8

    const-string v0, "video: no session token ("

    const-class v1, Lioniq6/cpclimate/VideoMessages;

    monitor-enter v1

    const/16 v2, 0x10

    .line 54
    :try_start_7
    new-array v2, v2, [B

    .line 55
    new-instance v3, Ljava/security/SecureRandom;

    invoke-direct {v3}, Ljava/security/SecureRandom;-><init>()V

    invoke-virtual {v3, v2}, Ljava/security/SecureRandom;->nextBytes([B)V

    .line 56
    new-instance v3, Ljava/io/File;

    const-string v4, "cpc-video-token"

    invoke-direct {v3, p0, v4}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    new-instance v4, Ljava/io/File;

    const-string v5, "cpc-video-token.tmp"

    invoke-direct {v4, p0, v5}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_1f
    .catchall {:try_start_7 .. :try_end_1f} :catchall_6a

    .line 58
    :try_start_1f
    new-instance p0, Ljava/io/FileOutputStream;

    invoke-direct {p0, v4}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V
    :try_end_24
    .catch Ljava/lang/Exception; {:try_start_1f .. :try_end_24} :catch_4e
    .catchall {:try_start_1f .. :try_end_24} :catchall_6a

    .line 60
    :try_start_24
    invoke-virtual {p0, v2}, Ljava/io/FileOutputStream;->write([B)V
    :try_end_27
    .catchall {:try_start_24 .. :try_end_27} :catchall_49

    .line 62
    :try_start_27
    invoke-virtual {p0}, Ljava/io/FileOutputStream;->close()V

    const/4 p0, 0x0

    .line 65
    invoke-virtual {v4, p0, p0}, Ljava/io/File;->setReadable(ZZ)Z

    const/4 v5, 0x1

    .line 66
    invoke-virtual {v4, v5, v5}, Ljava/io/File;->setReadable(ZZ)Z

    .line 67
    invoke-virtual {v4, p0, p0}, Ljava/io/File;->setWritable(ZZ)Z

    .line 68
    invoke-virtual {v4, v5, v5}, Ljava/io/File;->setWritable(ZZ)Z

    .line 69
    invoke-virtual {v4, v3}, Ljava/io/File;->renameTo(Ljava/io/File;)Z

    move-result p0

    if-eqz p0, :cond_41

    .line 70
    sput-object v2, Lioniq6/cpclimate/VideoMessages;->token:[B

    goto :goto_68

    .line 69
    :cond_41
    new-instance p0, Ljava/io/IOException;

    const-string v2, "rename failed"

    invoke-direct {p0, v2}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0

    :catchall_49
    move-exception v2

    .line 62
    invoke-virtual {p0}, Ljava/io/FileOutputStream;->close()V

    .line 63
    throw v2
    :try_end_4e
    .catch Ljava/lang/Exception; {:try_start_27 .. :try_end_4e} :catch_4e
    .catchall {:try_start_27 .. :try_end_4e} :catchall_6a

    :catch_4e
    move-exception p0

    .line 72
    :try_start_4f
    invoke-virtual {v4}, Ljava/io/File;->delete()Z

    if-eqz p1, :cond_68

    .line 73
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p0, "): the playback messages won\'t pass"

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-interface {p1, p0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_68
    .catchall {:try_start_4f .. :try_end_68} :catchall_6a

    .line 75
    :cond_68
    :goto_68
    monitor-exit v1

    return-void

    :catchall_6a
    move-exception p0

    :try_start_6b
    monitor-exit v1
    :try_end_6c
    .catchall {:try_start_6b .. :try_end_6c} :catchall_6a

    throw p0
.end method

.method static reply(Ljava/util/Map;Ljava/lang/Object;)Ljava/util/Map;
    .registers 13
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "**>;",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 254
    const-string v0, "kind"

    invoke-interface {p0, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    const-string v2, "request"

    invoke-virtual {v2, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_10

    const/4 p0, 0x0

    return-object p0

    .line 255
    :cond_10
    const-string v1, "type"

    invoke-interface {p0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    const-string v3, "messageID"

    invoke-interface {p0, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    .line 256
    new-instance v5, Ljava/util/LinkedHashMap;

    invoke-direct {v5}, Ljava/util/LinkedHashMap;-><init>()V

    .line 257
    const-string v6, "playbackInfo"

    invoke-virtual {v6, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v7

    const-string v8, "response"

    if-eqz v7, :cond_94

    .line 258
    new-instance p0, Ljava/util/LinkedHashMap;

    invoke-direct {p0}, Ljava/util/LinkedHashMap;-><init>()V

    if-eqz p1, :cond_41

    .line 260
    new-instance v2, Ljava/util/LinkedHashMap;

    invoke-direct {v2}, Ljava/util/LinkedHashMap;-><init>()V

    .line 261
    const-string v7, "uuid"

    invoke-interface {v2, v7, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 262
    const-string p1, "item"

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_41
    const-wide/16 v9, 0x0

    .line 264
    invoke-static {v9, v10}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p1

    const-string v2, "rate"

    invoke-interface {p0, v2, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 265
    const-string p1, "readyToPlay"

    sget-object v2, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 266
    const-string p1, "playbackLikelyToKeepUp"

    sget-object v2, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 267
    const-string p1, "droppedVideoFrames"

    const-wide/16 v9, 0x0

    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 268
    const-string p1, "totalVideoFrames"

    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 269
    const-string p1, "decodedFrameCount"

    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 270
    const-string p1, "playbackState"

    const-string v2, "loading"

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 271
    new-instance p1, Ljava/util/LinkedHashMap;

    invoke-direct {p1}, Ljava/util/LinkedHashMap;-><init>()V

    const-string v2, "interstitialInfo"

    invoke-interface {p0, v2, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 272
    const-string p1, "info"

    invoke-interface {v5, p1, p0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 273
    invoke-interface {v5, v0, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 274
    invoke-interface {v5, v1, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_ef

    .line 275
    :cond_94
    const-string p1, "seek"

    invoke-virtual {p1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_a3

    .line 276
    invoke-interface {v5, v1, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 277
    invoke-interface {v5, v0, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_ef

    .line 278
    :cond_a3
    const-string p1, "property"

    invoke-virtual {p1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v6

    if-nez v6, :cond_bb

    const-string v6, "getProperty"

    invoke-virtual {v6, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_b4

    goto :goto_bb

    .line 288
    :cond_b4
    invoke-interface {v5, v1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 289
    invoke-interface {v5, v0, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_ef

    .line 279
    :cond_bb
    :goto_bb
    const-string v2, "key"

    invoke-interface {p0, v2}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    if-nez v6, :cond_c7

    .line 280
    invoke-interface {p0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    :cond_c7
    if-eqz v6, :cond_cc

    .line 281
    invoke-interface {v5, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 282
    :cond_cc
    const-string p0, "hasEnabledAudio"

    invoke-virtual {p0, v6}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    const-string v2, "value"

    if-eqz p0, :cond_dc

    sget-object p0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-interface {v5, v2, p0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_e9

    .line 283
    :cond_dc
    const-string p0, "muted"

    invoke-virtual {p0, v6}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_e9

    sget-object p0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {v5, v2, p0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 284
    :cond_e9
    :goto_e9
    invoke-interface {v5, v0, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 285
    invoke-interface {v5, v1, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :goto_ef
    if-eqz v4, :cond_f4

    .line 291
    invoke-interface {v5, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_f4
    return-object v5
.end method

.method private sendNow(JLjava/util/Map;)V
    .registers 11
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    const-string v0, "video: answer "

    .line 224
    :try_start_2
    iget-object v1, p0, Lioniq6/cpclimate/VideoMessages;->answers:Ljava/net/DatagramSocket;

    if-nez v1, :cond_d

    new-instance v1, Ljava/net/DatagramSocket;

    invoke-direct {v1}, Ljava/net/DatagramSocket;-><init>()V

    iput-object v1, p0, Lioniq6/cpclimate/VideoMessages;->answers:Ljava/net/DatagramSocket;

    .line 225
    :cond_d
    invoke-static {p1, p2, p3}, Lioniq6/cpclimate/VideoMessages;->datagram(JLjava/util/Map;)[B

    move-result-object v1

    .line 226
    iget-object v2, p0, Lioniq6/cpclimate/VideoMessages;->answers:Ljava/net/DatagramSocket;

    new-instance v3, Ljava/net/DatagramPacket;

    array-length v4, v1

    const-string v5, "127.0.0.1"

    invoke-static {v5}, Ljava/net/InetAddress;->getByName(Ljava/lang/String;)Ljava/net/InetAddress;

    move-result-object v5

    const/16 v6, 0x1be1    # 1.0001E-41f

    invoke-direct {v3, v1, v4, v5, v6}, Ljava/net/DatagramPacket;-><init>([BILjava/net/InetAddress;I)V

    invoke-virtual {v2, v3}, Ljava/net/DatagramSocket;->send(Ljava/net/DatagramPacket;)V

    .line 227
    iget v1, p0, Lioniq6/cpclimate/VideoMessages;->answered:I

    add-int/lit8 v1, v1, 0x1

    iput v1, p0, Lioniq6/cpclimate/VideoMessages;->answered:I

    const/16 v2, 0xa

    if-le v1, v2, :cond_32

    rem-int/lit8 v1, v1, 0x1e

    if-nez v1, :cond_7e

    :cond_32
    iget-object v1, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v0, p0, Lioniq6/cpclimate/VideoMessages;->answered:I

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " ("

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "type"

    invoke-interface {p3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v0, ", messageID "

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "messageID"

    invoke-interface {p3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p3

    invoke-virtual {v2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p3, ") to stream "

    invoke-virtual {v2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, p1, p2}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {v1, p1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_69
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_69} :catch_6a

    return-void

    :catch_6a
    move-exception p1

    .line 229
    iget-object p2, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance p3, Ljava/lang/StringBuilder;

    const-string v0, "video: answer not sent: "

    invoke-direct {p3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p2, p1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_7e
    return-void
.end method

.method static sessionEnded()V
    .registers 2

    .line 79
    sget-object v0, Lioniq6/cpclimate/VideoMessages;->engineSessionEnded:Ljava/lang/reflect/Method;

    if-nez v0, :cond_5

    goto :goto_9

    :cond_5
    const/4 v1, 0x0

    .line 82
    :try_start_6
    invoke-virtual {v0, v1, v1}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;
    :try_end_9
    .catchall {:try_start_6 .. :try_end_9} :catchall_9

    :catchall_9
    :goto_9
    return-void
.end method

.method static sid([B)J
    .registers 6

    const-wide/16 v0, 0x0

    const/16 v2, 0x14

    :goto_4
    const/16 v3, 0x1c

    if-ge v2, v3, :cond_14

    const/16 v3, 0x8

    shl-long/2addr v0, v3

    .line 162
    aget-byte v3, p0, v2

    and-int/lit16 v3, v3, 0xff

    int-to-long v3, v3

    or-long/2addr v0, v3

    add-int/lit8 v2, v2, 0x1

    goto :goto_4

    :cond_14
    return-wide v0
.end method

.method static startEngine(Ljava/lang/Object;)Z
    .registers 8

    const/4 v0, 0x0

    const/4 v1, 0x0

    .line 98
    :try_start_2
    const-string v2, "ioniq6.cpclimate.video.Video"

    const-class v3, Lioniq6/cpclimate/VideoMessages;

    invoke-virtual {v3}, Ljava/lang/Class;->getClassLoader()Ljava/lang/ClassLoader;

    move-result-object v3

    const/4 v4, 0x1

    invoke-static {v2, v4, v3}, Ljava/lang/Class;->forName(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;

    move-result-object v2

    .line 99
    const-string v3, "init"

    new-array v5, v4, [Ljava/lang/Class;

    const-class v6, Landroid/content/Context;

    aput-object v6, v5, v1

    invoke-virtual {v2, v3, v5}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v3

    new-array v5, v4, [Ljava/lang/Object;

    aput-object p0, v5, v1

    invoke-virtual {v3, v0, v5}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 100
    const-string p0, "onMessage"

    const/4 v3, 0x2

    new-array v3, v3, [Ljava/lang/Class;

    sget-object v5, Ljava/lang/Long;->TYPE:Ljava/lang/Class;

    aput-object v5, v3, v1

    const-class v5, Ljava/util/Map;

    aput-object v5, v3, v4

    invoke-virtual {v2, p0, v3}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p0

    sput-object p0, Lioniq6/cpclimate/VideoMessages;->engineMessage:Ljava/lang/reflect/Method;

    .line 101
    const-string p0, "onShowRequested"

    invoke-virtual {v2, p0, v0}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p0

    sput-object p0, Lioniq6/cpclimate/VideoMessages;->engineShow:Ljava/lang/reflect/Method;

    .line 102
    const-string p0, "onSessionEnded"

    invoke-virtual {v2, p0, v0}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p0

    sput-object p0, Lioniq6/cpclimate/VideoMessages;->engineSessionEnded:Ljava/lang/reflect/Method;
    :try_end_45
    .catch Ljava/lang/ClassNotFoundException; {:try_start_2 .. :try_end_45} :catch_62
    .catchall {:try_start_2 .. :try_end_45} :catchall_46

    return v4

    :catchall_46
    move-exception p0

    .line 107
    sget-object v2, Lioniq6/cpclimate/VideoMessages;->instance:Lioniq6/cpclimate/VideoMessages;

    if-eqz v2, :cond_4f

    sget-object v0, Lioniq6/cpclimate/VideoMessages;->instance:Lioniq6/cpclimate/VideoMessages;

    iget-object v0, v0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    :cond_4f
    if-eqz v0, :cond_62

    .line 108
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "video: engine not started: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-interface {v0, p0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :catch_62
    :cond_62
    return v1
.end method

.method static tokenMatches([BI)Z
    .registers 7

    .line 88
    sget-object v0, Lioniq6/cpclimate/VideoMessages;->token:[B

    const/4 v1, 0x0

    if-eqz v0, :cond_1f

    const/16 v2, 0x1c

    if-ge p1, v2, :cond_a

    goto :goto_1f

    :cond_a
    const/4 p1, 0x0

    const/4 v2, 0x0

    :goto_c
    const/16 v3, 0x10

    if-ge p1, v3, :cond_1b

    .line 91
    aget-byte v3, v0, p1

    add-int/lit8 v4, p1, 0x4

    aget-byte v4, p0, v4

    xor-int/2addr v3, v4

    or-int/2addr v2, v3

    add-int/lit8 p1, p1, 0x1

    goto :goto_c

    :cond_1b
    if-nez v2, :cond_1f

    const/4 p0, 0x1

    return p0

    :cond_1f
    :goto_1f
    return v1
.end method


# virtual methods
.method answer(JLjava/util/Map;)V
    .registers 6
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/util/Map<",
            "**>;)V"
        }
    .end annotation

    .line 181
    const-string v0, "type"

    invoke-interface {p3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    .line 182
    const-string v1, "insertPlayQueueItem"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_26

    const-string v0, "item"

    invoke-interface {p3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    instance-of v1, v1, Ljava/util/Map;

    if-eqz v1, :cond_26

    invoke-interface {p3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/Map;

    const-string v1, "uuid"

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    iput-object v0, p0, Lioniq6/cpclimate/VideoMessages;->itemUuid:Ljava/lang/Object;

    .line 183
    :cond_26
    iget-object v0, p0, Lioniq6/cpclimate/VideoMessages;->itemUuid:Ljava/lang/Object;

    invoke-static {p3, v0}, Lioniq6/cpclimate/VideoMessages;->reply(Ljava/util/Map;Ljava/lang/Object;)Ljava/util/Map;

    move-result-object p3

    if-nez p3, :cond_2f

    return-void

    .line 185
    :cond_2f
    invoke-virtual {p0, p1, p2, p3}, Lioniq6/cpclimate/VideoMessages;->sendAnswer(JLjava/util/Map;)V

    return-void
.end method

.method public run()V
    .registers 11

    .line 127
    :try_start_0
    new-instance v0, Ljava/net/DatagramSocket;

    const/4 v1, 0x0

    invoke-direct {v0, v1}, Ljava/net/DatagramSocket;-><init>(Ljava/net/SocketAddress;)V

    const/4 v2, 0x1

    .line 128
    invoke-virtual {v0, v2}, Ljava/net/DatagramSocket;->setReuseAddress(Z)V

    .line 129
    new-instance v3, Ljava/net/InetSocketAddress;

    const-string v4, "127.0.0.1"

    invoke-static {v4}, Ljava/net/InetAddress;->getByName(Ljava/lang/String;)Ljava/net/InetAddress;

    move-result-object v4

    const/16 v5, 0x1be0    # 1.0E-41f

    invoke-direct {v3, v4, v5}, Ljava/net/InetSocketAddress;-><init>(Ljava/net/InetAddress;I)V

    invoke-virtual {v0, v3}, Ljava/net/DatagramSocket;->bind(Ljava/net/SocketAddress;)V

    .line 130
    iget-object v3, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v4, "video: playback messages listening on 127.0.0.1:7136 (experiment)"

    invoke-interface {v3, v4}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    const/high16 v3, 0x10000

    .line 131
    new-array v4, v3, [B

    .line 133
    :cond_25
    :goto_25
    new-instance v5, Ljava/net/DatagramPacket;

    invoke-direct {v5, v4, v3}, Ljava/net/DatagramPacket;-><init>([BI)V

    .line 134
    invoke-virtual {v0, v5}, Ljava/net/DatagramSocket;->receive(Ljava/net/DatagramPacket;)V
    :try_end_2d
    .catchall {:try_start_0 .. :try_end_2d} :catchall_b9

    .line 136
    :try_start_2d
    invoke-virtual {v5}, Ljava/net/DatagramPacket;->getLength()I

    move-result v5

    .line 137
    invoke-static {v4, v5}, Lioniq6/cpclimate/VideoMessages;->tokenMatches([BI)Z

    move-result v6

    const/16 v7, 0xa

    if-nez v6, :cond_48

    .line 138
    iget v5, p0, Lioniq6/cpclimate/VideoMessages;->refused:I

    add-int/2addr v5, v2

    iput v5, p0, Lioniq6/cpclimate/VideoMessages;->refused:I

    if-gt v5, v7, :cond_25

    iget-object v5, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v6, "video: a datagram without the session token: dropped"

    invoke-interface {v5, v6}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_25

    .line 141
    :cond_48
    iget v6, p0, Lioniq6/cpclimate/VideoMessages;->count:I

    add-int/2addr v6, v2

    iput v6, p0, Lioniq6/cpclimate/VideoMessages;->count:I

    .line 142
    invoke-static {v4, v5}, Lioniq6/cpclimate/VideoMessages;->message([BI)Ljava/util/Map;

    move-result-object v6

    if-eqz v6, :cond_69

    .line 144
    const-string v8, "playbackInfo"

    const-string v9, "type"

    invoke-interface {v6, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    invoke-virtual {v8, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v8

    if-eqz v8, :cond_69

    .line 145
    iget v8, p0, Lioniq6/cpclimate/VideoMessages;->count:I

    if-lt v8, v7, :cond_69

    rem-int/lit8 v8, v8, 0x1e

    if-nez v8, :cond_74

    :cond_69
    iget-object v7, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    iget v8, p0, Lioniq6/cpclimate/VideoMessages;->count:I

    invoke-static {v6, v5, v8}, Lioniq6/cpclimate/VideoMessages;->describe(Ljava/util/Map;II)Ljava/lang/String;

    move-result-object v5

    invoke-interface {v7, v5}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_74
    if-eqz v6, :cond_25

    .line 147
    sget-object v5, Lioniq6/cpclimate/VideoMessages;->engineMessage:Ljava/lang/reflect/Method;

    if-eqz v5, :cond_8e

    .line 148
    invoke-static {v4}, Lioniq6/cpclimate/VideoMessages;->sid([B)J

    move-result-wide v7

    invoke-static {v7, v8}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    const/4 v8, 0x2

    new-array v8, v8, [Ljava/lang/Object;

    const/4 v9, 0x0

    aput-object v7, v8, v9

    aput-object v6, v8, v2

    invoke-virtual {v5, v1, v8}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_25

    .line 149
    :cond_8e
    invoke-static {v4}, Lioniq6/cpclimate/VideoMessages;->sid([B)J

    move-result-wide v7

    invoke-virtual {p0, v7, v8, v6}, Lioniq6/cpclimate/VideoMessages;->answer(JLjava/util/Map;)V
    :try_end_95
    .catch Ljava/lang/Exception; {:try_start_2d .. :try_end_95} :catch_96
    .catchall {:try_start_2d .. :try_end_95} :catchall_b9

    goto :goto_25

    :catch_96
    move-exception v5

    .line 152
    :try_start_97
    iget-object v6, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V

    const-string v8, "video: message "

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v8, p0, Lioniq6/cpclimate/VideoMessages;->count:I

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v8, " not read: "

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-interface {v6, v5}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_b7
    .catchall {:try_start_97 .. :try_end_b7} :catchall_b9

    goto/16 :goto_25

    :catchall_b9
    move-exception v0

    .line 156
    iget-object v1, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "video: playback messages listener stopped: "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v1, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    return-void
.end method

.method sendAnswer(JLjava/util/Map;)V
    .registers 8
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 194
    iget-object v0, p0, Lioniq6/cpclimate/VideoMessages;->outbox:Ljava/util/concurrent/LinkedBlockingQueue;

    monitor-enter v0

    .line 195
    :try_start_3
    iget-object v1, p0, Lioniq6/cpclimate/VideoMessages;->sender:Ljava/lang/Thread;

    const/4 v2, 0x1

    if-nez v1, :cond_19

    .line 196
    new-instance v1, Lioniq6/cpclimate/VideoMessages$1;

    const-string v3, "cp-climate-video-answers"

    invoke-direct {v1, p0, v3}, Lioniq6/cpclimate/VideoMessages$1;-><init>(Lioniq6/cpclimate/VideoMessages;Ljava/lang/String;)V

    iput-object v1, p0, Lioniq6/cpclimate/VideoMessages;->sender:Ljava/lang/Thread;

    .line 212
    invoke-virtual {v1, v2}, Ljava/lang/Thread;->setDaemon(Z)V

    .line 213
    iget-object v1, p0, Lioniq6/cpclimate/VideoMessages;->sender:Ljava/lang/Thread;

    invoke-virtual {v1}, Ljava/lang/Thread;->start()V

    .line 215
    :cond_19
    monitor-exit v0
    :try_end_1a
    .catchall {:try_start_3 .. :try_end_1a} :catchall_36

    .line 216
    iget-object v0, p0, Lioniq6/cpclimate/VideoMessages;->outbox:Ljava/util/concurrent/LinkedBlockingQueue;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    const/4 p2, 0x2

    new-array p2, p2, [Ljava/lang/Object;

    const/4 v1, 0x0

    aput-object p1, p2, v1

    aput-object p3, p2, v2

    invoke-virtual {v0, p2}, Ljava/util/concurrent/LinkedBlockingQueue;->offer(Ljava/lang/Object;)Z

    move-result p1

    if-nez p1, :cond_35

    iget-object p1, p0, Lioniq6/cpclimate/VideoMessages;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string p2, "video: answer dropped, queue full"

    invoke-interface {p1, p2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_35
    return-void

    :catchall_36
    move-exception p1

    .line 215
    :try_start_37
    monitor-exit v0
    :try_end_38
    .catchall {:try_start_37 .. :try_end_38} :catchall_36

    throw p1
.end method
