.class Lioniq6/cpclimate/VideoMessages$1;
.super Ljava/lang/Thread;
.source "VideoMessages.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/VideoMessages;->sendAnswer(JLjava/util/Map;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lioniq6/cpclimate/VideoMessages;


# direct methods
.method constructor <init>(Lioniq6/cpclimate/VideoMessages;Ljava/lang/String;)V
    .registers 3

    .line 196
    iput-object p1, p0, Lioniq6/cpclimate/VideoMessages$1;->this$0:Lioniq6/cpclimate/VideoMessages;

    invoke-direct {p0, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 6

    .line 202
    :goto_0
    :try_start_0
    iget-object v0, p0, Lioniq6/cpclimate/VideoMessages$1;->this$0:Lioniq6/cpclimate/VideoMessages;

    iget-object v0, v0, Lioniq6/cpclimate/VideoMessages;->outbox:Ljava/util/concurrent/LinkedBlockingQueue;

    invoke-virtual {v0}, Ljava/util/concurrent/LinkedBlockingQueue;->take()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Ljava/lang/Object;
    :try_end_a
    .catch Ljava/lang/InterruptedException; {:try_start_0 .. :try_end_a} :catch_1e

    const/4 v1, 0x1

    .line 207
    aget-object v1, v0, v1

    check-cast v1, Ljava/util/Map;

    .line 208
    iget-object v2, p0, Lioniq6/cpclimate/VideoMessages$1;->this$0:Lioniq6/cpclimate/VideoMessages;

    const/4 v3, 0x0

    aget-object v0, v0, v3

    check-cast v0, Ljava/lang/Long;

    invoke-virtual {v0}, Ljava/lang/Long;->longValue()J

    move-result-wide v3

    # invokes: Lioniq6/cpclimate/VideoMessages;->sendNow(JLjava/util/Map;)V
    invoke-static {v2, v3, v4, v1}, Lioniq6/cpclimate/VideoMessages;->access$000(Lioniq6/cpclimate/VideoMessages;JLjava/util/Map;)V

    goto :goto_0

    :catch_1e
    return-void
.end method
