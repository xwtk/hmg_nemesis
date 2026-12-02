.class Lioniq6/cpclimate/ClusterSink$1;
.super Ljava/lang/Thread;
.source "ClusterSink.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/ClusterSink;->run()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lioniq6/cpclimate/ClusterSink;

.field final synthetic val$sock:Ljava/net/Socket;


# direct methods
.method constructor <init>(Lioniq6/cpclimate/ClusterSink;Ljava/lang/String;Ljava/net/Socket;)V
    .registers 4

    .line 45
    iput-object p1, p0, Lioniq6/cpclimate/ClusterSink$1;->this$0:Lioniq6/cpclimate/ClusterSink;

    iput-object p3, p0, Lioniq6/cpclimate/ClusterSink$1;->val$sock:Ljava/net/Socket;

    invoke-direct {p0, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 3

    .line 48
    iget-object v0, p0, Lioniq6/cpclimate/ClusterSink$1;->this$0:Lioniq6/cpclimate/ClusterSink;

    iget-object v1, p0, Lioniq6/cpclimate/ClusterSink$1;->val$sock:Ljava/net/Socket;

    invoke-virtual {v0, v1}, Lioniq6/cpclimate/ClusterSink;->drain(Ljava/net/Socket;)V

    return-void
.end method
