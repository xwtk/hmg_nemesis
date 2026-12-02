.class final Lioniq6/cpclimate/VsChannel;
.super Ljava/lang/Thread;
.source "VsChannel.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/VsChannel$Log;,
        Lioniq6/cpclimate/VsChannel$Writer;
    }
.end annotation


# static fields
.field static final ASYNC:I = 0x6173796e

.field static final AUTH_POLL_MS:I = 0xfa

.field static volatile AUTH_TIMEOUT_MS:I = 0x3a98

.field static final COMMAND:I = 0x636d6e64

.field static final HEADER:I = 0x20

.field static final MAX_LOGGED:I = 0xc8

.field static final MAX_PACKAGE:I = 0x400000

.field static final MAX_PENDING:I = 0x4

.field static final MAX_TEXT:I = 0x5dc

.field static final PORT:I = 0x1bda

.field static final REPLY:I = 0x72706c79

.field static final SESSION_PAIRING_MS:J = 0x1388L

.field static final SYNC:I = 0x73796e63

.field static volatile car:Lioniq6/cpclimate/VehicleState$Car;


# instance fields
.field private volatile current:Ljava/net/Socket;

.field final dir:Ljava/io/File;

.field final lane:I

.field final lanes:[Lioniq6/cpclimate/VsChannel;

.field final out:Lioniq6/cpclimate/VsChannel$Log;

.field private final pending:Ljava/util/concurrent/atomic/AtomicInteger;

.field volatile server:Ljava/net/ServerSocket;

.field final state:[Lioniq6/cpclimate/VehicleState;

.field private writer:Lioniq6/cpclimate/VsChannel$Writer;


# direct methods
.method static constructor <clinit>()V
    .registers 0

    return-void
.end method

.method constructor <init>(ILjava/io/File;Lioniq6/cpclimate/VsChannel$Log;[Lioniq6/cpclimate/VehicleState;[Lioniq6/cpclimate/VsChannel;)V
    .registers 8

    .line 79
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "cp-climate-vs"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    .line 53
    new-instance v0, Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-direct {v0}, Ljava/util/concurrent/atomic/AtomicInteger;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    .line 80
    iput p1, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    .line 81
    iput-object p2, p0, Lioniq6/cpclimate/VsChannel;->dir:Ljava/io/File;

    .line 82
    iput-object p3, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    .line 83
    iput-object p4, p0, Lioniq6/cpclimate/VsChannel;->state:[Lioniq6/cpclimate/VehicleState;

    .line 84
    iput-object p5, p0, Lioniq6/cpclimate/VsChannel;->lanes:[Lioniq6/cpclimate/VsChannel;

    const/4 p1, 0x1

    .line 85
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/VsChannel;->setDaemon(Z)V

    return-void
.end method

.method static be32([BI)I
    .registers 4

    .line 324
    aget-byte v0, p0, p1

    and-int/lit16 v0, v0, 0xff

    shl-int/lit8 v0, v0, 0x18

    add-int/lit8 v1, p1, 0x1

    aget-byte v1, p0, v1

    and-int/lit16 v1, v1, 0xff

    shl-int/lit8 v1, v1, 0x10

    or-int/2addr v0, v1

    add-int/lit8 v1, p1, 0x2

    aget-byte v1, p0, v1

    and-int/lit16 v1, v1, 0xff

    shl-int/lit8 v1, v1, 0x8

    or-int/2addr v0, v1

    add-int/lit8 p1, p1, 0x3

    aget-byte p0, p0, p1

    and-int/lit16 p0, p0, 0xff

    or-int/2addr p0, v0

    return p0
.end method

.method static close(Ljava/net/Socket;)V
    .registers 1

    .line 333
    :try_start_0
    invoke-virtual {p0}, Ljava/net/Socket;->close()V
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_3} :catch_3

    :catch_3
    return-void
.end method

.method static pack(IIJ[B)[B
    .registers 9

    .line 301
    array-length v0, p4

    const/16 v1, 0x20

    add-int/2addr v0, v1

    new-array v2, v0, [B

    const/4 v3, 0x0

    .line 302
    invoke-static {v2, v3, v0}, Lioniq6/cpclimate/VsChannel;->put32([BII)V

    const/4 v0, 0x4

    .line 303
    invoke-static {v2, v0, p0}, Lioniq6/cpclimate/VsChannel;->put32([BII)V

    const/16 p0, 0x10

    .line 304
    invoke-static {v2, p0, p1}, Lioniq6/cpclimate/VsChannel;->put32([BII)V

    ushr-long p0, p2, v1

    long-to-int p1, p0

    const/16 p0, 0x14

    .line 305
    invoke-static {v2, p0, p1}, Lioniq6/cpclimate/VsChannel;->put32([BII)V

    const/16 p0, 0x18

    long-to-int p1, p2

    .line 306
    invoke-static {v2, p0, p1}, Lioniq6/cpclimate/VsChannel;->put32([BII)V

    .line 307
    array-length p0, p4

    invoke-static {p4, v3, v2, v1, p0}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    return-object v2
.end method

.method static put32([BII)V
    .registers 5

    ushr-int/lit8 v0, p2, 0x18

    int-to-byte v0, v0

    .line 328
    aput-byte v0, p0, p1

    add-int/lit8 v0, p1, 0x1

    ushr-int/lit8 v1, p2, 0x10

    int-to-byte v1, v1

    aput-byte v1, p0, v0

    add-int/lit8 v0, p1, 0x2

    ushr-int/lit8 v1, p2, 0x8

    int-to-byte v1, v1

    aput-byte v1, p0, v0

    add-int/lit8 p1, p1, 0x3

    int-to-byte p2, p2

    aput-byte p2, p0, p1

    return-void
.end method

.method static tag(I)Ljava/lang/String;
    .registers 8

    ushr-int/lit8 v0, p0, 0x18

    and-int/lit16 v0, v0, 0xff

    int-to-char v0, v0

    ushr-int/lit8 v1, p0, 0x10

    and-int/lit16 v1, v1, 0xff

    int-to-char v1, v1

    ushr-int/lit8 v2, p0, 0x8

    and-int/lit16 v2, v2, 0xff

    int-to-char v2, v2

    and-int/lit16 v3, p0, 0xff

    int-to-char v3, v3

    const/4 v4, 0x4

    .line 318
    new-array v5, v4, [C

    const/4 v6, 0x0

    aput-char v0, v5, v6

    const/4 v0, 0x1

    aput-char v1, v5, v0

    const/4 v0, 0x2

    aput-char v2, v5, v0

    const/4 v0, 0x3

    aput-char v3, v5, v0

    :goto_21
    if-ge v6, v4, :cond_36

    .line 319
    aget-char v0, v5, v6

    const/16 v1, 0x20

    if-lt v0, v1, :cond_31

    const/16 v1, 0x7e

    if-le v0, v1, :cond_2e

    goto :goto_31

    :cond_2e
    add-int/lit8 v6, v6, 0x1

    goto :goto_21

    :cond_31
    :goto_31
    invoke-static {p0}, Ljava/lang/Integer;->toHexString(I)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 320
    :cond_36
    new-instance p0, Ljava/lang/String;

    invoke-direct {p0, v5}, Ljava/lang/String;-><init>([C)V

    return-object p0
.end method

.method static text([B)Ljava/lang/String;
    .registers 4

    .line 312
    array-length v0, p0

    if-lez v0, :cond_8

    invoke-static {p0}, Lioniq6/cpclimate/Opack;->show([B)Ljava/lang/String;

    move-result-object v0

    goto :goto_a

    :cond_8
    const-string v0, ""

    :goto_a
    if-nez v0, :cond_20

    .line 313
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "<"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    array-length p0, p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, " bytes, not OPACK>"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 314
    :cond_20
    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result p0

    const/16 v1, 0x5dc

    if-le p0, v1, :cond_3f

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    const/4 v2, 0x0

    invoke-virtual {v0, v2, v1}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "..."

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_3f
    return-object v0
.end method


# virtual methods
.method deliver(Ljava/util/List;)V
    .registers 6
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Lioniq6/cpclimate/VehicleState$Out;",
            ">;)V"
        }
    .end annotation

    .line 112
    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :cond_4
    :goto_4
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_3a

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lioniq6/cpclimate/VehicleState$Out;

    .line 113
    iget-object v1, p0, Lioniq6/cpclimate/VsChannel;->lanes:[Lioniq6/cpclimate/VsChannel;

    iget v2, v0, Lioniq6/cpclimate/VehicleState$Out;->lane:I

    aget-object v1, v1, v2

    iget-object v2, p0, Lioniq6/cpclimate/VsChannel;->lanes:[Lioniq6/cpclimate/VsChannel;

    iget v3, v0, Lioniq6/cpclimate/VehicleState$Out;->lane:I

    rsub-int/lit8 v3, v3, 0x1

    aget-object v2, v2, v3

    if-eqz v1, :cond_28

    .line 114
    iget-object v3, v0, Lioniq6/cpclimate/VehicleState$Out;->message:[B

    invoke-virtual {v1, v3}, Lioniq6/cpclimate/VsChannel;->send([B)Z

    move-result v1

    if-nez v1, :cond_4

    :cond_28
    if-eqz v2, :cond_32

    iget-object v0, v0, Lioniq6/cpclimate/VehicleState$Out;->message:[B

    invoke-virtual {v2, v0}, Lioniq6/cpclimate/VsChannel;->send([B)Z

    move-result v0

    if-nez v0, :cond_4

    .line 115
    :cond_32
    iget-object v0, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v1, "VS no stream left to answer on"

    invoke-interface {v0, v1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_4

    :cond_3a
    return-void
.end method

.method declared-synchronized isOpen()Z
    .registers 2

    monitor-enter p0

    .line 90
    :try_start_1
    iget-object v0, p0, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;
    :try_end_3
    .catchall {:try_start_1 .. :try_end_3} :catchall_a

    if-eqz v0, :cond_7

    const/4 v0, 0x1

    goto :goto_8

    :cond_7
    const/4 v0, 0x0

    :goto_8
    monitor-exit p0

    return v0

    :catchall_a
    move-exception v0

    :try_start_b
    monitor-exit p0
    :try_end_c
    .catchall {:try_start_b .. :try_end_c} :catchall_a

    throw v0
.end method

.method readKeys()[B
    .registers 7

    .line 280
    new-instance v0, Ljava/io/File;

    iget-object v1, p0, Lioniq6/cpclimate/VsChannel;->dir:Ljava/io/File;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "cpc-vs-"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v3, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, ".key"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v0, v1, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    const/16 v1, 0x48

    .line 281
    new-array v2, v1, [B

    const/4 v3, 0x0

    .line 283
    :try_start_21
    new-instance v4, Ljava/io/FileInputStream;

    invoke-direct {v4, v0}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V
    :try_end_26
    .catch Ljava/lang/Exception; {:try_start_21 .. :try_end_26} :catch_40

    const/4 v0, 0x0

    :goto_27
    if-ge v0, v1, :cond_3c

    rsub-int/lit8 v5, v0, 0x48

    .line 287
    :try_start_2b
    invoke-virtual {v4, v2, v0, v5}, Ljava/io/InputStream;->read([BII)I

    move-result v5
    :try_end_2f
    .catchall {:try_start_2b .. :try_end_2f} :catchall_37

    if-gez v5, :cond_35

    .line 293
    :try_start_31
    invoke-virtual {v4}, Ljava/io/InputStream;->close()V

    return-object v3

    :cond_35
    add-int/2addr v0, v5

    goto :goto_27

    :catchall_37
    move-exception v0

    invoke-virtual {v4}, Ljava/io/InputStream;->close()V

    .line 294
    throw v0

    .line 293
    :cond_3c
    invoke-virtual {v4}, Ljava/io/InputStream;->close()V
    :try_end_3f
    .catch Ljava/lang/Exception; {:try_start_31 .. :try_end_3f} :catch_40

    return-object v2

    :catch_40
    return-object v3
.end method

.method public run()V
    .registers 7

    const-string v0, "VS"

    .line 145
    :try_start_2
    new-instance v1, Ljava/net/ServerSocket;

    invoke-direct {v1}, Ljava/net/ServerSocket;-><init>()V

    const/4 v2, 0x1

    .line 146
    invoke-virtual {v1, v2}, Ljava/net/ServerSocket;->setReuseAddress(Z)V

    .line 147
    new-instance v2, Ljava/net/InetSocketAddress;

    iget v3, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    add-int/lit16 v3, v3, 0x1bda

    invoke-direct {v2, v3}, Ljava/net/InetSocketAddress;-><init>(I)V

    invoke-virtual {v1, v2}, Ljava/net/ServerSocket;->bind(Ljava/net/SocketAddress;)V

    .line 148
    iput-object v1, p0, Lioniq6/cpclimate/VsChannel;->server:Ljava/net/ServerSocket;

    .line 149
    iget-object v2, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v4, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, " listening on port "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v4, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    add-int/lit16 v4, v4, 0x1bda

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-interface {v2, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 151
    :goto_38
    invoke-virtual {v1}, Ljava/net/ServerSocket;->accept()Ljava/net/Socket;

    move-result-object v2

    .line 152
    iget-object v3, p0, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v3}, Ljava/util/concurrent/atomic/AtomicInteger;->incrementAndGet()I

    move-result v3

    const/4 v4, 0x4

    if-le v3, v4, :cond_69

    .line 153
    iget-object v3, p0, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v3}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 154
    iget-object v3, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v5, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " too many connections waiting to authenticate: one closed"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-interface {v3, v4}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 155
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    goto :goto_38

    .line 158
    :cond_69
    new-instance v3, Lioniq6/cpclimate/VsChannel$1;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "cp-climate-vs"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v5, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, "-conn"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-direct {v3, p0, v4, v2}, Lioniq6/cpclimate/VsChannel$1;-><init>(Lioniq6/cpclimate/VsChannel;Ljava/lang/String;Ljava/net/Socket;)V

    .line 163
    invoke-virtual {v3}, Lioniq6/cpclimate/VsChannel$1;->start()V
    :try_end_89
    .catchall {:try_start_2 .. :try_end_89} :catchall_8a

    goto :goto_38

    :catchall_8a
    move-exception v1

    .line 166
    iget-object v2, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v0, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " listener stopped: "

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v2, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    return-void
.end method

.method send([B)Z
    .registers 8

    .line 96
    monitor-enter p0

    .line 97
    :try_start_1
    iget-object v0, p0, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 98
    monitor-exit p0
    :try_end_4
    .catchall {:try_start_1 .. :try_end_4} :catchall_3d

    const/4 v1, 0x0

    if-nez v0, :cond_8

    return v1

    :cond_8
    const v2, 0x636d6e64

    const-wide/16 v3, 0x0

    const v5, 0x6173796e

    .line 101
    :try_start_10
    invoke-static {v5, v2, v3, v4, p1}, Lioniq6/cpclimate/VsChannel;->pack(IIJ[B)[B

    move-result-object p1

    invoke-virtual {v0, p1}, Lioniq6/cpclimate/VsChannel$Writer;->send([B)V
    :try_end_17
    .catch Ljava/lang/Exception; {:try_start_10 .. :try_end_17} :catch_19

    const/4 p1, 0x1

    return p1

    :catch_19
    move-exception p1

    .line 104
    iget-object v2, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "VS"

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v4, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v4, " send failed: "

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {v2, p1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 105
    iget-object p1, v0, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    invoke-static {p1}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    return v1

    :catchall_3d
    move-exception p1

    .line 98
    :try_start_3e
    monitor-exit p0
    :try_end_3f
    .catchall {:try_start_3e .. :try_end_3f} :catchall_3d

    throw p1
.end method

.method serve(Ljava/net/Socket;)V
    .registers 28

    move-object/from16 v1, p0

    move-object/from16 v2, p1

    const-string v0, "VS"

    .line 171
    invoke-virtual {v2}, Ljava/net/Socket;->getRemoteSocketAddress()Ljava/net/SocketAddress;

    move-result-object v3

    invoke-static {v3}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v3

    .line 172
    iget-object v4, v1, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v5, Ljava/lang/StringBuilder;

    const-string v6, "VS"

    invoke-direct {v5, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v6, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v6, " connection from "

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-interface {v4, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    const/4 v3, 0x0

    const/4 v4, 0x0

    .line 176
    :try_start_2d
    invoke-virtual {v1}, Lioniq6/cpclimate/VsChannel;->readKeys()[B

    move-result-object v5
    :try_end_31
    .catch Ljava/net/SocketTimeoutException; {:try_start_2d .. :try_end_31} :catch_2fc
    .catchall {:try_start_2d .. :try_end_31} :catchall_2bd

    if-nez v5, :cond_66

    .line 178
    :try_start_33
    iget-object v5, v1, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v0, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " no keys from the SETUP: closed"

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v5, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_4b
    .catch Ljava/net/SocketTimeoutException; {:try_start_33 .. :try_end_4b} :catch_2ff
    .catchall {:try_start_33 .. :try_end_4b} :catchall_63

    .line 255
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v0}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 256
    monitor-enter p0

    .line 257
    :try_start_51
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    if-eqz v0, :cond_5b

    iget-object v0, v0, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    if-ne v0, v2, :cond_5b

    iput-object v3, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 258
    :cond_5b
    monitor-exit p0
    :try_end_5c
    .catchall {:try_start_51 .. :try_end_5c} :catchall_60

    .line 259
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    return-void

    :catchall_60
    move-exception v0

    .line 258
    :try_start_61
    monitor-exit p0
    :try_end_62
    .catchall {:try_start_61 .. :try_end_62} :catchall_60

    throw v0

    :catchall_63
    move-exception v0

    goto/16 :goto_2c1

    :cond_66
    const/16 v6, 0x20

    .line 181
    :try_start_68
    new-array v0, v6, [B

    new-array v7, v6, [B

    const/16 v8, 0x8

    .line 182
    invoke-static {v5, v8, v0, v4, v6}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    const/16 v8, 0x28

    .line 183
    invoke-static {v5, v8, v7, v4, v6}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    .line 184
    new-instance v5, Lioniq6/cpclimate/ChaChaPoly;

    invoke-direct {v5, v0, v7}, Lioniq6/cpclimate/ChaChaPoly;-><init>([B[B)V

    .line 185
    invoke-virtual {v2}, Ljava/net/Socket;->getInputStream()Ljava/io/InputStream;

    move-result-object v7

    .line 186
    invoke-virtual {v2}, Ljava/net/Socket;->getOutputStream()Ljava/io/OutputStream;

    move-result-object v0

    .line 187
    new-instance v8, Lioniq6/cpclimate/VsChannel$Writer;

    invoke-direct {v8, v2, v0, v5}, Lioniq6/cpclimate/VsChannel$Writer;-><init>(Ljava/net/Socket;Ljava/io/OutputStream;Lioniq6/cpclimate/ChaChaPoly;)V

    const/16 v0, 0xfa

    .line 191
    invoke-virtual {v2, v0}, Ljava/net/Socket;->setSoTimeout(I)V

    .line 192
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v9

    const/high16 v0, 0x10000

    .line 193
    new-array v0, v0, [B

    .line 195
    new-instance v11, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v11}, Ljava/io/ByteArrayOutputStream;-><init>()V
    :try_end_9a
    .catch Ljava/net/SocketTimeoutException; {:try_start_68 .. :try_end_9a} :catch_2fc
    .catchall {:try_start_68 .. :try_end_9a} :catchall_2bd

    const/4 v12, 0x0

    const/4 v13, 0x0

    const/4 v14, 0x0

    .line 197
    :goto_9d
    :try_start_9d
    array-length v15, v0

    if-ne v12, v15, :cond_a7

    array-length v15, v0

    mul-int/lit8 v15, v15, 0x2

    invoke-static {v0, v15}, Ljava/util/Arrays;->copyOf([BI)[B

    move-result-object v0

    :cond_a7
    move-object v15, v0

    const/4 v6, 0x1

    if-nez v13, :cond_c9

    .line 198
    invoke-virtual {v2}, Ljava/net/Socket;->getInetAddress()Ljava/net/InetAddress;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/Peers;->isPhone(Ljava/net/InetAddress;)Z

    move-result v0
    :try_end_b3
    .catch Ljava/net/SocketTimeoutException; {:try_start_9d .. :try_end_b3} :catch_2bb
    .catchall {:try_start_9d .. :try_end_b3} :catchall_2b8

    if-eqz v0, :cond_c9

    .line 200
    :try_start_b5
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v0}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 201
    invoke-virtual {v2, v4}, Ljava/net/Socket;->setSoTimeout(I)V

    .line 202
    invoke-virtual {v1, v2, v8, v4}, Lioniq6/cpclimate/VsChannel;->takeOver(Ljava/net/Socket;Lioniq6/cpclimate/VsChannel$Writer;Z)V
    :try_end_c0
    .catch Ljava/net/SocketTimeoutException; {:try_start_b5 .. :try_end_c0} :catch_c6
    .catchall {:try_start_b5 .. :try_end_c0} :catchall_c2

    const/4 v13, 0x1

    goto :goto_c9

    :catchall_c2
    move-exception v0

    const/4 v4, 0x1

    goto/16 :goto_2c1

    :catch_c6
    const/4 v4, 0x1

    goto/16 :goto_2ff

    .line 206
    :cond_c9
    :goto_c9
    :try_start_c9
    array-length v0, v15

    sub-int/2addr v0, v12

    invoke-virtual {v7, v15, v12, v0}, Ljava/io/InputStream;->read([BII)I

    move-result v0
    :try_end_cf
    .catch Ljava/net/SocketTimeoutException; {:try_start_c9 .. :try_end_cf} :catch_290
    .catchall {:try_start_c9 .. :try_end_cf} :catchall_2b8

    if-gez v0, :cond_10e

    .line 249
    :try_start_d1
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "VS"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v5, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " connection closed by the phone after "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v14}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " message(s)"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-interface {v0, v4}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_f6
    .catch Ljava/net/SocketTimeoutException; {:try_start_d1 .. :try_end_f6} :catch_2bb
    .catchall {:try_start_d1 .. :try_end_f6} :catchall_2b8

    if-nez v13, :cond_fd

    .line 255
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v0}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 256
    :cond_fd
    monitor-enter p0

    .line 257
    :try_start_fe
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    if-eqz v0, :cond_108

    iget-object v0, v0, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    if-ne v0, v2, :cond_108

    iput-object v3, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 258
    :cond_108
    monitor-exit p0

    goto/16 :goto_2f5

    :catchall_10b
    move-exception v0

    monitor-exit p0
    :try_end_10d
    .catchall {:try_start_fe .. :try_end_10d} :catchall_10b

    throw v0

    :cond_10e
    add-int/2addr v12, v0

    .line 213
    :try_start_10f
    invoke-virtual {v5, v15, v12, v11}, Lioniq6/cpclimate/ChaChaPoly;->open([BILjava/io/ByteArrayOutputStream;)I

    move-result v0

    if-gez v0, :cond_14c

    .line 215
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "VS"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v5, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " a frame didn\'t authenticate: closed"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-interface {v0, v4}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_132
    .catch Ljava/net/SocketTimeoutException; {:try_start_10f .. :try_end_132} :catch_2bb
    .catchall {:try_start_10f .. :try_end_132} :catchall_2b8

    if-nez v13, :cond_139

    .line 255
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v0}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 256
    :cond_139
    monitor-enter p0

    .line 257
    :try_start_13a
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    if-eqz v0, :cond_144

    iget-object v0, v0, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    if-ne v0, v2, :cond_144

    iput-object v3, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 258
    :cond_144
    monitor-exit p0
    :try_end_145
    .catchall {:try_start_13a .. :try_end_145} :catchall_149

    .line 259
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    return-void

    :catchall_149
    move-exception v0

    .line 258
    :try_start_14a
    monitor-exit p0
    :try_end_14b
    .catchall {:try_start_14a .. :try_end_14b} :catchall_149

    throw v0

    :cond_14c
    if-lez v0, :cond_163

    if-nez v13, :cond_163

    .line 221
    :try_start_150
    iget-object v13, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v13}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 222
    invoke-virtual {v2, v4}, Ljava/net/Socket;->setSoTimeout(I)V

    .line 223
    invoke-virtual {v2}, Ljava/net/Socket;->getInetAddress()Ljava/net/InetAddress;

    move-result-object v13

    invoke-static {v13}, Lioniq6/cpclimate/Peers;->phoneIs(Ljava/net/InetAddress;)V

    .line 224
    invoke-virtual {v1, v2, v8, v6}, Lioniq6/cpclimate/VsChannel;->takeOver(Ljava/net/Socket;Lioniq6/cpclimate/VsChannel$Writer;Z)V
    :try_end_162
    .catch Ljava/net/SocketTimeoutException; {:try_start_150 .. :try_end_162} :catch_c6
    .catchall {:try_start_150 .. :try_end_162} :catchall_c2

    const/4 v13, 0x1

    :cond_163
    sub-int/2addr v12, v0

    .line 226
    :try_start_164
    invoke-static {v15, v0, v15, v4, v12}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    .line 228
    invoke-virtual {v11}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v0

    const/4 v6, 0x0

    .line 230
    :goto_16c
    array-length v3, v0

    sub-int/2addr v3, v6

    const/16 v4, 0x20

    if-lt v3, v4, :cond_27d

    .line 231
    invoke-static {v0, v6}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v3

    if-lt v3, v4, :cond_23d

    const/high16 v4, 0x400000

    if-le v3, v4, :cond_17e

    goto/16 :goto_23d

    .line 236
    :cond_17e
    array-length v4, v0

    sub-int/2addr v4, v6

    if-ge v4, v3, :cond_184

    goto/16 :goto_27d

    :cond_184
    add-int/lit8 v4, v6, 0x4

    .line 237
    invoke-static {v0, v4}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v4

    move-object/from16 v18, v5

    add-int/lit8 v5, v6, 0x10

    invoke-static {v0, v5}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v5

    move/from16 v19, v5

    add-int/lit8 v5, v6, 0x14

    .line 238
    invoke-static {v0, v5}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v5

    move-wide/from16 v20, v9

    int-to-long v9, v5

    const/16 v16, 0x20

    shl-long v9, v9, v16

    add-int/lit8 v5, v6, 0x18

    invoke-static {v0, v5}, Lioniq6/cpclimate/VsChannel;->be32([BI)I

    move-result v5

    move-wide/from16 v22, v9

    int-to-long v9, v5

    const-wide v24, 0xffffffffL

    and-long v9, v9, v24

    or-long v9, v22, v9

    add-int/lit8 v5, v6, 0x20

    add-int/2addr v6, v3

    .line 239
    invoke-static {v0, v5, v6}, Ljava/util/Arrays;->copyOfRange([BII)[B

    move-result-object v3

    const v5, 0x73796e63

    move/from16 v22, v6

    const v6, 0x72706c79

    if-ne v4, v5, :cond_1d1

    move-object/from16 v23, v7

    const/4 v5, 0x0

    .line 240
    new-array v7, v5, [B

    invoke-static {v6, v5, v9, v10, v7}, Lioniq6/cpclimate/VsChannel;->pack(IIJ[B)[B

    move-result-object v7

    invoke-virtual {v8, v7}, Lioniq6/cpclimate/VsChannel$Writer;->send([B)V

    goto :goto_1d3

    :cond_1d1
    move-object/from16 v23, v7

    :goto_1d3
    add-int/lit8 v5, v14, 0x1

    const/16 v7, 0xc8

    if-ge v14, v7, :cond_21e

    .line 241
    iget-object v7, v1, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v9, Ljava/lang/StringBuilder;

    invoke-direct {v9}, Ljava/lang/StringBuilder;-><init>()V

    const-string v10, "VS"

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v10, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v10, " "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {v4}, Lioniq6/cpclimate/VsChannel;->tag(I)Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v10, "/"

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static/range {v19 .. v19}, Lioniq6/cpclimate/VsChannel;->tag(I)Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v10, " "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    array-length v10, v3

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v10, " B: "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {v3}, Lioniq6/cpclimate/VsChannel;->text([B)Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v9}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v9

    invoke-interface {v7, v9}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 242
    :cond_21e
    iget-object v7, v1, Lioniq6/cpclimate/VsChannel;->state:[Lioniq6/cpclimate/VehicleState;

    const/16 v17, 0x0

    aget-object v7, v7, v17

    if-eq v4, v6, :cond_231

    if-eqz v7, :cond_231

    .line 243
    iget v4, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v7, v4, v3}, Lioniq6/cpclimate/VehicleState;->handle(I[B)Ljava/util/List;

    move-result-object v3

    invoke-virtual {v1, v3}, Lioniq6/cpclimate/VsChannel;->deliver(Ljava/util/List;)V

    :cond_231
    move v14, v5

    move-object/from16 v5, v18

    move-wide/from16 v9, v20

    move/from16 v6, v22

    move-object/from16 v7, v23

    const/4 v4, 0x0

    goto/16 :goto_16c

    .line 233
    :cond_23d
    :goto_23d
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "VS"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v5, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " implausible package size "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, ": closed"

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-interface {v0, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_262
    .catch Ljava/net/SocketTimeoutException; {:try_start_164 .. :try_end_262} :catch_2bb
    .catchall {:try_start_164 .. :try_end_262} :catchall_2b8

    if-nez v13, :cond_269

    .line 255
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v0}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 256
    :cond_269
    monitor-enter p0

    .line 257
    :try_start_26a
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    if-eqz v0, :cond_275

    iget-object v0, v0, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    if-ne v0, v2, :cond_275

    const/4 v3, 0x0

    iput-object v3, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 258
    :cond_275
    monitor-exit p0
    :try_end_276
    .catchall {:try_start_26a .. :try_end_276} :catchall_27a

    .line 259
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    return-void

    :catchall_27a
    move-exception v0

    .line 258
    :try_start_27b
    monitor-exit p0
    :try_end_27c
    .catchall {:try_start_27b .. :try_end_27c} :catchall_27a

    throw v0

    :cond_27d
    :goto_27d
    move-object/from16 v18, v5

    move-object/from16 v23, v7

    move-wide/from16 v20, v9

    const/16 v16, 0x20

    const/16 v17, 0x0

    .line 246
    :try_start_287
    invoke-virtual {v11}, Ljava/io/ByteArrayOutputStream;->reset()V

    .line 247
    array-length v3, v0

    sub-int/2addr v3, v6

    invoke-virtual {v11, v0, v6, v3}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_2aa

    :catch_290
    move-exception v0

    move-object/from16 v18, v5

    move-object/from16 v23, v7

    move-wide/from16 v20, v9

    const/16 v16, 0x20

    const/16 v17, 0x0

    if-nez v13, :cond_2b7

    .line 208
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v3

    sub-long v3, v3, v20

    sget v5, Lioniq6/cpclimate/VsChannel;->AUTH_TIMEOUT_MS:I

    int-to-long v5, v5

    cmp-long v7, v3, v5

    if-gez v7, :cond_2b7

    :goto_2aa
    move-object v0, v15

    move-object/from16 v5, v18

    move-wide/from16 v9, v20

    move-object/from16 v7, v23

    const/4 v3, 0x0

    const/4 v4, 0x0

    const/16 v6, 0x20

    goto/16 :goto_9d

    :cond_2b7
    throw v0
    :try_end_2b8
    .catch Ljava/net/SocketTimeoutException; {:try_start_287 .. :try_end_2b8} :catch_2bb
    .catchall {:try_start_287 .. :try_end_2b8} :catchall_2b8

    :catchall_2b8
    move-exception v0

    move v4, v13

    goto :goto_2c1

    :catch_2bb
    move v4, v13

    goto :goto_2ff

    :catchall_2bd
    move-exception v0

    const/16 v17, 0x0

    const/4 v4, 0x0

    .line 253
    :goto_2c1
    :try_start_2c1
    iget-object v3, v1, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v5, Ljava/lang/StringBuilder;

    invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V

    const-string v6, "VS"

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v6, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v6, " connection ended: "

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v3, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_2e1
    .catchall {:try_start_2c1 .. :try_end_2e1} :catchall_341

    if-nez v4, :cond_2e8

    .line 255
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v0}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 256
    :cond_2e8
    monitor-enter p0

    .line 257
    :try_start_2e9
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    if-eqz v0, :cond_2f4

    iget-object v0, v0, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    if-ne v0, v2, :cond_2f4

    const/4 v3, 0x0

    iput-object v3, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 258
    :cond_2f4
    monitor-exit p0
    :try_end_2f5
    .catchall {:try_start_2e9 .. :try_end_2f5} :catchall_2f9

    .line 259
    :goto_2f5
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    goto :goto_33d

    :catchall_2f9
    move-exception v0

    .line 258
    :try_start_2fa
    monitor-exit p0
    :try_end_2fb
    .catchall {:try_start_2fa .. :try_end_2fb} :catchall_2f9

    throw v0

    :catch_2fc
    const/16 v17, 0x0

    const/4 v4, 0x0

    .line 251
    :catch_2ff
    :goto_2ff
    :try_start_2ff
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "VS"

    invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v5, v1, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " nothing authenticated in "

    invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget v5, Lioniq6/cpclimate/VsChannel;->AUTH_TIMEOUT_MS:I

    div-int/lit16 v5, v5, 0x3e8

    invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " s: closed"

    invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-interface {v0, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_328
    .catchall {:try_start_2ff .. :try_end_328} :catchall_341

    if-nez v4, :cond_32f

    .line 255
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v0}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 256
    :cond_32f
    monitor-enter p0

    .line 257
    :try_start_330
    iget-object v0, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    if-eqz v0, :cond_33b

    iget-object v0, v0, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    if-ne v0, v2, :cond_33b

    const/4 v3, 0x0

    iput-object v3, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 258
    :cond_33b
    monitor-exit p0

    goto :goto_2f5

    :goto_33d
    return-void

    :catchall_33e
    move-exception v0

    monitor-exit p0
    :try_end_340
    .catchall {:try_start_330 .. :try_end_340} :catchall_33e

    throw v0

    :catchall_341
    move-exception v0

    if-nez v4, :cond_349

    .line 255
    iget-object v3, v1, Lioniq6/cpclimate/VsChannel;->pending:Ljava/util/concurrent/atomic/AtomicInteger;

    invoke-virtual {v3}, Ljava/util/concurrent/atomic/AtomicInteger;->decrementAndGet()I

    .line 256
    :cond_349
    monitor-enter p0

    .line 257
    :try_start_34a
    iget-object v3, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    if-eqz v3, :cond_355

    iget-object v3, v3, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    if-ne v3, v2, :cond_355

    const/4 v3, 0x0

    iput-object v3, v1, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 258
    :cond_355
    monitor-exit p0
    :try_end_356
    .catchall {:try_start_34a .. :try_end_356} :catchall_35a

    .line 259
    invoke-static {v2}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    .line 260
    throw v0

    :catchall_35a
    move-exception v0

    .line 258
    :try_start_35b
    monitor-exit p0
    :try_end_35c
    .catchall {:try_start_35b .. :try_end_35c} :catchall_35a

    goto :goto_35e

    :goto_35d
    throw v0

    :goto_35e
    goto :goto_35d
.end method

.method startSession()V
    .registers 12

    const-string v0, "VS"

    const-string v1, "VS"

    .line 125
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    .line 128
    iget-object v4, p0, Lioniq6/cpclimate/VsChannel;->state:[Lioniq6/cpclimate/VehicleState;

    monitor-enter v4

    .line 129
    :try_start_b
    iget-object v5, p0, Lioniq6/cpclimate/VsChannel;->state:[Lioniq6/cpclimate/VehicleState;

    const/4 v6, 0x0

    aget-object v5, v5, v6

    if-eqz v5, :cond_36

    .line 130
    iget-wide v7, v5, Lioniq6/cpclimate/VehicleState;->startedAt:J

    sub-long v7, v2, v7

    const-wide/16 v9, 0x1388

    cmp-long v5, v7, v9

    if-gez v5, :cond_36

    .line 131
    iget-object v0, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v1, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " joins the session\'s vehicle state"

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-interface {v0, v1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 132
    monitor-exit v4

    return-void

    .line 134
    :cond_36
    new-instance v1, Lioniq6/cpclimate/VehicleState;

    iget-object v5, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    invoke-direct {v1, v5}, Lioniq6/cpclimate/VehicleState;-><init>(Lioniq6/cpclimate/VsChannel$Log;)V

    .line 135
    sget-object v5, Lioniq6/cpclimate/VsChannel;->car:Lioniq6/cpclimate/VehicleState$Car;

    iput-object v5, v1, Lioniq6/cpclimate/VehicleState;->car:Lioniq6/cpclimate/VehicleState$Car;

    .line 136
    iput-wide v2, v1, Lioniq6/cpclimate/VehicleState;->startedAt:J

    .line 137
    iget-object v2, p0, Lioniq6/cpclimate/VsChannel;->state:[Lioniq6/cpclimate/VehicleState;

    aput-object v1, v2, v6

    .line 138
    iget-object v1, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v0, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " new session: fresh vehicle state"

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v1, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 139
    monitor-exit v4

    return-void

    :catchall_61
    move-exception v0

    monitor-exit v4
    :try_end_63
    .catchall {:try_start_b .. :try_end_63} :catchall_61

    throw v0
.end method

.method takeOver(Ljava/net/Socket;Lioniq6/cpclimate/VsChannel$Writer;Z)V
    .registers 5

    .line 269
    iget-object v0, p0, Lioniq6/cpclimate/VsChannel;->current:Ljava/net/Socket;

    .line 270
    iput-object p1, p0, Lioniq6/cpclimate/VsChannel;->current:Ljava/net/Socket;

    if-eqz v0, :cond_b

    if-eq v0, p1, :cond_b

    .line 271
    invoke-static {v0}, Lioniq6/cpclimate/VsChannel;->close(Ljava/net/Socket;)V

    :cond_b
    if-nez p3, :cond_30

    .line 272
    iget-object p1, p0, Lioniq6/cpclimate/VsChannel;->state:[Lioniq6/cpclimate/VehicleState;

    const/4 p3, 0x0

    aget-object p1, p1, p3

    if-nez p1, :cond_15

    goto :goto_30

    .line 273
    :cond_15
    iget-object p1, p0, Lioniq6/cpclimate/VsChannel;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance p3, Ljava/lang/StringBuilder;

    const-string v0, "VS"

    invoke-direct {p3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v0, p0, Lioniq6/cpclimate/VsChannel;->lane:I

    invoke-virtual {p3, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " the phone\'s (by address)"

    invoke-virtual {p3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p3

    invoke-interface {p1, p3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_33

    .line 272
    :cond_30
    :goto_30
    invoke-virtual {p0}, Lioniq6/cpclimate/VsChannel;->startSession()V

    .line 274
    :goto_33
    monitor-enter p0

    .line 275
    :try_start_34
    iput-object p2, p0, Lioniq6/cpclimate/VsChannel;->writer:Lioniq6/cpclimate/VsChannel$Writer;

    .line 276
    monitor-exit p0

    return-void

    :catchall_38
    move-exception p1

    monitor-exit p0
    :try_end_3a
    .catchall {:try_start_34 .. :try_end_3a} :catchall_38

    throw p1
.end method
