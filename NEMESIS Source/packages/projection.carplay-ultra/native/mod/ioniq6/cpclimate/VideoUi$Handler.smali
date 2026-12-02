.class final Lioniq6/cpclimate/VideoUi$Handler;
.super Ljava/lang/Object;
.source "VideoUi.java"

# interfaces
.implements Ljava/lang/reflect/InvocationHandler;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/VideoUi;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Handler"
.end annotation


# instance fields
.field final dipo:Ljava/lang/Object;


# direct methods
.method constructor <init>(Ljava/lang/Object;)V
    .registers 2

    .line 130
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 131
    iput-object p1, p0, Lioniq6/cpclimate/VideoUi$Handler;->dipo:Ljava/lang/Object;

    return-void
.end method


# virtual methods
.method public invoke(Ljava/lang/Object;Ljava/lang/reflect/Method;[Ljava/lang/Object;)Ljava/lang/Object;
    .registers 8
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Throwable;
        }
    .end annotation

    .line 136
    sget-boolean v0, Lioniq6/cpclimate/VideoUi;->enabled:Z

    const/4 v1, 0x0

    const/4 v2, 0x1

    if-eqz v0, :cond_26

    const-string v0, "onRequestUI"

    invoke-virtual {p2}, Ljava/lang/reflect/Method;->getName()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v0, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_26

    if-eqz p3, :cond_26

    array-length v0, p3

    if-ne v0, v2, :cond_26

    const-string v0, "videoplayback:"

    aget-object v3, p3, v1

    invoke-virtual {v0, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_26

    .line 137
    invoke-static {}, Lioniq6/cpclimate/VideoUi;->onVideoRequested()V

    const/4 p1, 0x0

    return-object p1

    .line 140
    :cond_26
    const-string v0, "equals"

    invoke-virtual {p2}, Ljava/lang/reflect/Method;->getName()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v0, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_3e

    if-eqz p3, :cond_3e

    array-length v0, p3

    if-ne v0, v2, :cond_3e

    aget-object v0, p3, v1

    if-ne v0, p1, :cond_3e

    sget-object p1, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    return-object p1

    .line 142
    :cond_3e
    :try_start_3e
    iget-object p1, p0, Lioniq6/cpclimate/VideoUi$Handler;->dipo:Ljava/lang/Object;

    invoke-virtual {p2, p1, p3}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1
    :try_end_44
    .catch Ljava/lang/reflect/InvocationTargetException; {:try_start_3e .. :try_end_44} :catch_45

    return-object p1

    :catch_45
    move-exception p1

    .line 144
    invoke-virtual {p1}, Ljava/lang/reflect/InvocationTargetException;->getCause()Ljava/lang/Throwable;

    move-result-object p2

    if-eqz p2, :cond_50

    invoke-virtual {p1}, Ljava/lang/reflect/InvocationTargetException;->getCause()Ljava/lang/Throwable;

    move-result-object p1

    :cond_50
    throw p1
.end method
