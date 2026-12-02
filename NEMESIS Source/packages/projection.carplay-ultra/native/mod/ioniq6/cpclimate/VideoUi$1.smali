.class Lioniq6/cpclimate/VideoUi$1;
.super Ljava/lang/Thread;
.source "VideoUi.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/VideoUi;->onVideoRequested()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$at:J

.field final synthetic val$service:Ljava/lang/Object;


# direct methods
.method constructor <init>(Ljava/lang/String;JLjava/lang/Object;)V
    .registers 5

    .line 180
    iput-wide p2, p0, Lioniq6/cpclimate/VideoUi$1;->val$at:J

    iput-object p4, p0, Lioniq6/cpclimate/VideoUi$1;->val$service:Ljava/lang/Object;

    invoke-direct {p0, p1}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 6

    const-wide/16 v0, 0x4e20

    .line 184
    :try_start_2
    invoke-static {v0, v1}, Ljava/lang/Thread;->sleep(J)V
    :try_end_5
    .catch Ljava/lang/InterruptedException; {:try_start_2 .. :try_end_5} :catch_6

    goto :goto_7

    :catch_6
    nop

    .line 187
    :goto_7
    # getter for: Lioniq6/cpclimate/VideoUi;->borrowedAt:J
    invoke-static {}, Lioniq6/cpclimate/VideoUi;->access$000()J

    move-result-wide v0

    iget-wide v2, p0, Lioniq6/cpclimate/VideoUi$1;->val$at:J

    cmp-long v4, v0, v2

    if-nez v4, :cond_18

    iget-object v0, p0, Lioniq6/cpclimate/VideoUi$1;->val$service:Ljava/lang/Object;

    const-string v1, "stage 1 timer"

    invoke-static {v0, v1}, Lioniq6/cpclimate/VideoUi;->unborrow(Ljava/lang/Object;Ljava/lang/String;)V

    :cond_18
    return-void
.end method
