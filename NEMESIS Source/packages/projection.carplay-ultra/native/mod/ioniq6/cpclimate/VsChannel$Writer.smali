.class final Lioniq6/cpclimate/VsChannel$Writer;
.super Ljava/lang/Object;
.source "VsChannel.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/VsChannel;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Writer"
.end annotation


# instance fields
.field final cipher:Lioniq6/cpclimate/ChaChaPoly;

.field final os:Ljava/io/OutputStream;

.field final sock:Ljava/net/Socket;


# direct methods
.method constructor <init>(Ljava/net/Socket;Ljava/io/OutputStream;Lioniq6/cpclimate/ChaChaPoly;)V
    .registers 4

    .line 63
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 64
    iput-object p1, p0, Lioniq6/cpclimate/VsChannel$Writer;->sock:Ljava/net/Socket;

    .line 65
    iput-object p2, p0, Lioniq6/cpclimate/VsChannel$Writer;->os:Ljava/io/OutputStream;

    .line 66
    iput-object p3, p0, Lioniq6/cpclimate/VsChannel$Writer;->cipher:Lioniq6/cpclimate/ChaChaPoly;

    return-void
.end method


# virtual methods
.method declared-synchronized send([B)V
    .registers 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    monitor-enter p0

    .line 70
    :try_start_1
    iget-object v0, p0, Lioniq6/cpclimate/VsChannel$Writer;->os:Ljava/io/OutputStream;

    iget-object v1, p0, Lioniq6/cpclimate/VsChannel$Writer;->cipher:Lioniq6/cpclimate/ChaChaPoly;

    invoke-virtual {v1, p1}, Lioniq6/cpclimate/ChaChaPoly;->seal([B)[B

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/io/OutputStream;->write([B)V
    :try_end_c
    .catchall {:try_start_1 .. :try_end_c} :catchall_e

    .line 71
    monitor-exit p0

    return-void

    :catchall_e
    move-exception p1

    :try_start_f
    monitor-exit p0
    :try_end_10
    .catchall {:try_start_f .. :try_end_10} :catchall_e

    throw p1
.end method
