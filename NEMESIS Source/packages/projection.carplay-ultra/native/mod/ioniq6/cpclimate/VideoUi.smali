.class final Lioniq6/cpclimate/VideoUi;
.super Ljava/lang/Object;
.source "VideoUi.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/VideoUi$ListenerList;,
        Lioniq6/cpclimate/VideoUi$Handler;
    }
.end annotation


# static fields
.field static final BORROW_ID:Ljava/lang/String; = "VideoPlayback"

.field static final PKG:Ljava/lang/String; = "com.daudio.app.dipo.telechips."

.field static final RETURN_MS:J = 0x4e20L

.field static final URL:Ljava/lang/String; = "videoplayback:"

.field private static volatile borrowedAt:J

.field static volatile carPlay:Ljava/lang/Object;

.field static volatile enabled:Z

.field static volatile out:Lioniq6/cpclimate/VsChannel$Log;


# direct methods
.method constructor <init>()V
    .registers 1

    .line 20
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static synthetic access$000()J
    .registers 2

    .line 20
    sget-wide v0, Lioniq6/cpclimate/VideoUi;->borrowedAt:J

    return-wide v0
.end method

.method static engineClosed()V
    .registers 6

    .line 151
    sget-object v0, Lioniq6/cpclimate/VideoUi;->carPlay:Ljava/lang/Object;

    if-eqz v0, :cond_11

    .line 152
    sget-wide v1, Lioniq6/cpclimate/VideoUi;->borrowedAt:J

    const-wide/16 v3, 0x0

    cmp-long v5, v1, v3

    if-eqz v5, :cond_11

    const-string v1, "video closed"

    invoke-static {v0, v1}, Lioniq6/cpclimate/VideoUi;->unborrow(Ljava/lang/Object;Ljava/lang/String;)V

    :cond_11
    return-void
.end method

.method static enumValue(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;
    .registers 5
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/ClassNotFoundException;
        }
    .end annotation

    .line 209
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "com.daudio.app.dipo.telechips."

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/ClassLoader;->loadClass(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object p0

    invoke-static {p0, p2}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    return-object p0
.end method

.method static declared-synchronized install(Ljava/lang/Object;Ljava/lang/ClassLoader;)V
    .registers 11

    const-string v0, " DiPO listener(s) wrapped (requestUI videoplayback: kept from DiPO)"

    const-string v1, "video: "

    const-string v2, "video: no listener list ("

    const-string v3, "video: listeners not wrapped: "

    const-class v4, Lioniq6/cpclimate/VideoUi;

    monitor-enter v4

    .line 33
    :try_start_b
    sget-boolean v5, Lioniq6/cpclimate/VideoUi;->enabled:Z

    if-eqz v5, :cond_7f

    if-nez p0, :cond_12

    goto :goto_7f

    .line 34
    :cond_12
    sput-object p0, Lioniq6/cpclimate/VideoUi;->carPlay:Ljava/lang/Object;
    :try_end_14
    .catchall {:try_start_b .. :try_end_14} :catchall_81

    .line 36
    :try_start_14
    const-string v5, "com.daudio.app.dipo.telechips.ICarPlayServiceListener"

    invoke-virtual {p1, v5}, Ljava/lang/ClassLoader;->loadClass(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v5

    .line 37
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v6

    const-string v7, "cbCarPlayServices"

    invoke-virtual {v6, v7}, Ljava/lang/Class;->getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object v6

    const/4 v7, 0x1

    .line 38
    invoke-virtual {v6, v7}, Ljava/lang/reflect/Field;->setAccessible(Z)V

    .line 39
    invoke-virtual {v6, p0}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    .line 40
    instance-of v8, v7, Lioniq6/cpclimate/VideoUi$ListenerList;
    :try_end_2e
    .catchall {:try_start_14 .. :try_end_2e} :catchall_6d

    if-eqz v8, :cond_32

    monitor-exit v4

    return-void

    .line 41
    :cond_32
    :try_start_32
    instance-of v8, v7, Ljava/util/ArrayList;

    if-nez v8, :cond_4c

    .line 42
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p1, ")"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V
    :try_end_4a
    .catchall {:try_start_32 .. :try_end_4a} :catchall_6d

    .line 43
    monitor-exit v4

    return-void

    .line 46
    :cond_4c
    :try_start_4c
    new-instance v2, Lioniq6/cpclimate/VideoUi$ListenerList;

    check-cast v7, Ljava/util/ArrayList;

    invoke-direct {v2, v5, p1, v7}, Lioniq6/cpclimate/VideoUi$ListenerList;-><init>(Ljava/lang/Class;Ljava/lang/ClassLoader;Ljava/util/ArrayList;)V

    .line 47
    invoke-virtual {v6, p0, v2}, Ljava/lang/reflect/Field;->set(Ljava/lang/Object;Ljava/lang/Object;)V

    .line 48
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2}, Lioniq6/cpclimate/VideoUi$ListenerList;->size()I

    move-result p1

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V
    :try_end_6c
    .catchall {:try_start_4c .. :try_end_6c} :catchall_6d

    goto :goto_7d

    :catchall_6d
    move-exception p0

    .line 50
    :try_start_6e
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V
    :try_end_7d
    .catchall {:try_start_6e .. :try_end_7d} :catchall_81

    .line 52
    :goto_7d
    monitor-exit v4

    return-void

    .line 33
    :cond_7f
    :goto_7f
    monitor-exit v4

    return-void

    :catchall_81
    move-exception p0

    :try_start_82
    monitor-exit v4
    :try_end_83
    .catchall {:try_start_82 .. :try_end_83} :catchall_81

    throw p0
.end method

.method static isOurs(Ljava/lang/Object;)Z
    .registers 2

    if-eqz p0, :cond_16

    .line 55
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v0

    invoke-static {v0}, Ljava/lang/reflect/Proxy;->isProxyClass(Ljava/lang/Class;)Z

    move-result v0

    if-eqz v0, :cond_16

    invoke-static {p0}, Ljava/lang/reflect/Proxy;->getInvocationHandler(Ljava/lang/Object;)Ljava/lang/reflect/InvocationHandler;

    move-result-object p0

    instance-of p0, p0, Lioniq6/cpclimate/VideoUi$Handler;

    if-eqz p0, :cond_16

    const/4 p0, 0x1

    return p0

    :cond_16
    const/4 p0, 0x0

    return p0
.end method

.method static log(Ljava/lang/String;)V
    .registers 2

    .line 213
    sget-object v0, Lioniq6/cpclimate/VideoUi;->out:Lioniq6/cpclimate/VsChannel$Log;

    if-eqz v0, :cond_7

    .line 214
    invoke-interface {v0, p0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_7
    return-void
.end method

.method static onVideoRequested()V
    .registers 11

    .line 157
    const-string v0, "UserInitiated"

    invoke-static {}, Lioniq6/cpclimate/ParkGuard;->parked()Z

    move-result v1

    if-nez v1, :cond_23

    .line 158
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "video: the phone asked for videoplayback:, not parked ("

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {}, Lioniq6/cpclimate/ParkGuard;->why()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "): the screen stays CarPlay\'s"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V

    return-void

    .line 161
    :cond_23
    const-string v1, "video: the phone asked for videoplayback: (kept from DiPO); borrowing the screen for VideoPlayback"

    invoke-static {v1}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V

    .line 162
    sget-object v1, Lioniq6/cpclimate/VideoUi;->carPlay:Ljava/lang/Object;

    if-nez v1, :cond_2e

    goto/16 :goto_b0

    .line 165
    :cond_2e
    :try_start_2e
    invoke-virtual {v1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/Class;->getClassLoader()Ljava/lang/ClassLoader;

    move-result-object v2

    .line 166
    const-string v3, "CarPlayTransferPriority"

    invoke-static {v2, v3, v0}, Lioniq6/cpclimate/VideoUi;->enumValue(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v3

    .line 167
    const-string v4, "CarPlayConstraint"

    invoke-static {v2, v4, v0}, Lioniq6/cpclimate/VideoUi;->enumValue(Ljava/lang/ClassLoader;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    .line 168
    invoke-virtual {v1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v2

    const-string v4, "changeModeBorrowScreen"

    .line 169
    invoke-virtual {v3}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v5

    invoke-virtual {v0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v6

    const/4 v7, 0x3

    new-array v8, v7, [Ljava/lang/Class;

    const/4 v9, 0x0

    aput-object v5, v8, v9

    const/4 v5, 0x1

    aput-object v6, v8, v5

    const-class v6, Ljava/lang/String;

    const/4 v10, 0x2

    aput-object v6, v8, v10

    .line 168
    invoke-virtual {v2, v4, v8}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v2

    .line 170
    new-array v4, v7, [Ljava/lang/Object;

    aput-object v3, v4, v9

    aput-object v0, v4, v5

    const-string v0, "VideoPlayback"

    aput-object v0, v4, v10

    invoke-virtual {v2, v1, v4}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 171
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    .line 172
    sput-wide v2, Lioniq6/cpclimate/VideoUi;->borrowedAt:J

    .line 173
    sget-object v0, Lioniq6/cpclimate/VideoMessages;->engineShow:Ljava/lang/reflect/Method;

    if-eqz v0, :cond_83

    const/4 v1, 0x0

    .line 175
    invoke-virtual {v0, v1, v1}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 176
    const-string v0, "video: screen borrowed; the video engine shows it"

    invoke-static {v0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V

    return-void

    .line 179
    :cond_83
    const-string v0, "video: screen borrowed; no player yet, giving it back in 20 s"

    invoke-static {v0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V

    .line 180
    new-instance v0, Lioniq6/cpclimate/VideoUi$1;

    const-string v4, "cp-climate-video-return"

    invoke-direct {v0, v4, v2, v3, v1}, Lioniq6/cpclimate/VideoUi$1;-><init>(Ljava/lang/String;JLjava/lang/Object;)V

    .line 190
    invoke-virtual {v0, v5}, Ljava/lang/Thread;->setDaemon(Z)V

    .line 191
    invoke-virtual {v0}, Ljava/lang/Thread;->start()V
    :try_end_95
    .catchall {:try_start_2e .. :try_end_95} :catchall_96

    return-void

    :catchall_96
    move-exception v0

    .line 193
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "video: borrow failed: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    instance-of v2, v0, Ljava/lang/reflect/InvocationTargetException;

    if-eqz v2, :cond_a6

    invoke-virtual {v0}, Ljava/lang/Throwable;->getCause()Ljava/lang/Throwable;

    move-result-object v0

    :cond_a6
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V

    :goto_b0
    return-void
.end method

.method static unborrow(Ljava/lang/Object;Ljava/lang/String;)V
    .registers 9

    const-string v0, "video: screen given back to CarPlay ("

    .line 199
    :try_start_2
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v1

    const-string v2, "changeModeUnborrowScreen"

    const/4 v3, 0x1

    new-array v4, v3, [Ljava/lang/Class;

    const-class v5, Ljava/lang/String;

    const/4 v6, 0x0

    aput-object v5, v4, v6

    invoke-virtual {v1, v2, v4}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    new-array v2, v3, [Ljava/lang/Object;

    const-string v3, "VideoPlayback"

    aput-object v3, v2, v6

    invoke-virtual {v1, p0, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v1, 0x0

    .line 200
    sput-wide v1, Lioniq6/cpclimate/VideoUi;->borrowedAt:J

    .line 201
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, ")"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V
    :try_end_35
    .catchall {:try_start_2 .. :try_end_35} :catchall_36

    return-void

    :catchall_36
    move-exception p0

    .line 203
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "video: unborrow failed: "

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    instance-of v0, p0, Ljava/lang/reflect/InvocationTargetException;

    if-eqz v0, :cond_46

    invoke-virtual {p0}, Ljava/lang/Throwable;->getCause()Ljava/lang/Throwable;

    move-result-object p0

    :cond_46
    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lioniq6/cpclimate/VideoUi;->log(Ljava/lang/String;)V

    return-void
.end method

.method static unwrap(Ljava/lang/Object;)Ljava/lang/Object;
    .registers 2

    .line 60
    invoke-static {p0}, Lioniq6/cpclimate/VideoUi;->isOurs(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_e

    invoke-static {p0}, Ljava/lang/reflect/Proxy;->getInvocationHandler(Ljava/lang/Object;)Ljava/lang/reflect/InvocationHandler;

    move-result-object p0

    check-cast p0, Lioniq6/cpclimate/VideoUi$Handler;

    iget-object p0, p0, Lioniq6/cpclimate/VideoUi$Handler;->dipo:Ljava/lang/Object;

    :cond_e
    return-object p0
.end method
