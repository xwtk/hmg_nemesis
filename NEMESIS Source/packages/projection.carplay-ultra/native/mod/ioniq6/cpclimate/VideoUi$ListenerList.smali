.class final Lioniq6/cpclimate/VideoUi$ListenerList;
.super Ljava/util/ArrayList;
.source "VideoUi.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/VideoUi;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "ListenerList"
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/util/ArrayList<",
        "Ljava/lang/Object;",
        ">;"
    }
.end annotation


# static fields
.field private static final serialVersionUID:J = 0x1L


# instance fields
.field final cl:Ljava/lang/ClassLoader;

.field final iface:Ljava/lang/Class;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/lang/Class<",
            "*>;"
        }
    .end annotation
.end field


# direct methods
.method constructor <init>(Ljava/lang/Class;Ljava/lang/ClassLoader;Ljava/util/ArrayList;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/Class<",
            "*>;",
            "Ljava/lang/ClassLoader;",
            "Ljava/util/ArrayList<",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 73
    invoke-direct {p0}, Ljava/util/ArrayList;-><init>()V

    .line 74
    iput-object p1, p0, Lioniq6/cpclimate/VideoUi$ListenerList;->iface:Ljava/lang/Class;

    .line 75
    iput-object p2, p0, Lioniq6/cpclimate/VideoUi$ListenerList;->cl:Ljava/lang/ClassLoader;

    .line 76
    invoke-virtual {p3}, Ljava/util/ArrayList;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_b
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result p2

    if-eqz p2, :cond_19

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object p2

    invoke-virtual {p0, p2}, Lioniq6/cpclimate/VideoUi$ListenerList;->add(Ljava/lang/Object;)Z

    goto :goto_b

    :cond_19
    return-void
.end method


# virtual methods
.method public add(ILjava/lang/Object;)V
    .registers 3

    .line 91
    invoke-virtual {p0, p2}, Lioniq6/cpclimate/VideoUi$ListenerList;->wrap(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p2

    invoke-super {p0, p1, p2}, Ljava/util/ArrayList;->add(ILjava/lang/Object;)V

    return-void
.end method

.method public add(Ljava/lang/Object;)Z
    .registers 2

    .line 86
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/VideoUi$ListenerList;->wrap(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    invoke-super {p0, p1}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z

    move-result p1

    return p1
.end method

.method public contains(Ljava/lang/Object;)Z
    .registers 2

    .line 115
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/VideoUi$ListenerList;->indexOf(Ljava/lang/Object;)I

    move-result p1

    if-ltz p1, :cond_8

    const/4 p1, 0x1

    return p1

    :cond_8
    const/4 p1, 0x0

    return p1
.end method

.method public indexOf(Ljava/lang/Object;)I
    .registers 4

    .line 101
    invoke-static {p1}, Lioniq6/cpclimate/VideoUi;->unwrap(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    const/4 v0, 0x0

    .line 102
    :goto_5
    invoke-virtual {p0}, Lioniq6/cpclimate/VideoUi$ListenerList;->size()I

    move-result v1

    if-ge v0, v1, :cond_19

    invoke-virtual {p0, v0}, Lioniq6/cpclimate/VideoUi$ListenerList;->get(I)Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/VideoUi;->unwrap(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    if-ne v1, p1, :cond_16

    return v0

    :cond_16
    add-int/lit8 v0, v0, 0x1

    goto :goto_5

    :cond_19
    const/4 p1, -0x1

    return p1
.end method

.method public lastIndexOf(Ljava/lang/Object;)I
    .registers 4

    .line 108
    invoke-static {p1}, Lioniq6/cpclimate/VideoUi;->unwrap(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    .line 109
    invoke-virtual {p0}, Lioniq6/cpclimate/VideoUi$ListenerList;->size()I

    move-result v0

    add-int/lit8 v0, v0, -0x1

    :goto_a
    if-ltz v0, :cond_1a

    invoke-virtual {p0, v0}, Lioniq6/cpclimate/VideoUi$ListenerList;->get(I)Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/VideoUi;->unwrap(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    if-ne v1, p1, :cond_17

    return v0

    :cond_17
    add-int/lit8 v0, v0, -0x1

    goto :goto_a

    :cond_1a
    const/4 p1, -0x1

    return p1
.end method

.method public remove(Ljava/lang/Object;)Z
    .registers 2

    .line 120
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/VideoUi$ListenerList;->indexOf(Ljava/lang/Object;)I

    move-result p1

    if-gez p1, :cond_8

    const/4 p1, 0x0

    return p1

    .line 122
    :cond_8
    invoke-virtual {p0, p1}, Lioniq6/cpclimate/VideoUi$ListenerList;->remove(I)Ljava/lang/Object;

    const/4 p1, 0x1

    return p1
.end method

.method public set(ILjava/lang/Object;)Ljava/lang/Object;
    .registers 3

    .line 96
    invoke-virtual {p0, p2}, Lioniq6/cpclimate/VideoUi$ListenerList;->wrap(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p2

    invoke-super {p0, p1, p2}, Ljava/util/ArrayList;->set(ILjava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    return-object p1
.end method

.method wrap(Ljava/lang/Object;)Ljava/lang/Object;
    .registers 6

    if-eqz p1, :cond_24

    .line 80
    invoke-static {p1}, Lioniq6/cpclimate/VideoUi;->isOurs(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_24

    iget-object v0, p0, Lioniq6/cpclimate/VideoUi$ListenerList;->iface:Ljava/lang/Class;

    invoke-virtual {v0, p1}, Ljava/lang/Class;->isInstance(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_11

    goto :goto_24

    .line 81
    :cond_11
    iget-object v0, p0, Lioniq6/cpclimate/VideoUi$ListenerList;->cl:Ljava/lang/ClassLoader;

    iget-object v1, p0, Lioniq6/cpclimate/VideoUi$ListenerList;->iface:Ljava/lang/Class;

    const/4 v2, 0x1

    new-array v2, v2, [Ljava/lang/Class;

    const/4 v3, 0x0

    aput-object v1, v2, v3

    new-instance v1, Lioniq6/cpclimate/VideoUi$Handler;

    invoke-direct {v1, p1}, Lioniq6/cpclimate/VideoUi$Handler;-><init>(Ljava/lang/Object;)V

    invoke-static {v0, v2, v1}, Ljava/lang/reflect/Proxy;->newProxyInstance(Ljava/lang/ClassLoader;[Ljava/lang/Class;Ljava/lang/reflect/InvocationHandler;)Ljava/lang/Object;

    move-result-object p1

    :cond_24
    :goto_24
    return-object p1
.end method
