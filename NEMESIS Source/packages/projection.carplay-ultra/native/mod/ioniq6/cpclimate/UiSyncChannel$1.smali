.class Lioniq6/cpclimate/UiSyncChannel$1;
.super Ljava/lang/Thread;
.source "UiSyncChannel.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/UiSyncChannel;->run()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lioniq6/cpclimate/UiSyncChannel;

.field final synthetic val$sock:Ljava/net/Socket;


# direct methods
.method constructor <init>(Lioniq6/cpclimate/UiSyncChannel;Ljava/lang/String;Ljava/net/Socket;)V
    .registers 4

    .line 44
    iput-object p1, p0, Lioniq6/cpclimate/UiSyncChannel$1;->this$0:Lioniq6/cpclimate/UiSyncChannel;

    iput-object p3, p0, Lioniq6/cpclimate/UiSyncChannel$1;->val$sock:Ljava/net/Socket;

    invoke-direct {p0, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 3

    .line 47
    iget-object v0, p0, Lioniq6/cpclimate/UiSyncChannel$1;->this$0:Lioniq6/cpclimate/UiSyncChannel;

    iget-object v1, p0, Lioniq6/cpclimate/UiSyncChannel$1;->val$sock:Ljava/net/Socket;

    invoke-virtual {v0, v1}, Lioniq6/cpclimate/UiSyncChannel;->serve(Ljava/net/Socket;)V

    return-void
.end method
