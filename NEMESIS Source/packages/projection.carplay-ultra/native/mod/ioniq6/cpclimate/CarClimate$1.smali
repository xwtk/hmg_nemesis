.class Lioniq6/cpclimate/CarClimate$1;
.super Ljava/lang/Thread;
.source "CarClimate.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/CarClimate;->startSender()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lioniq6/cpclimate/CarClimate;


# direct methods
.method constructor <init>(Lioniq6/cpclimate/CarClimate;Ljava/lang/String;)V
    .registers 3

    .line 197
    iput-object p1, p0, Lioniq6/cpclimate/CarClimate$1;->this$0:Lioniq6/cpclimate/CarClimate;

    invoke-direct {p0, p2}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 6

    .line 203
    :cond_0
    :goto_0
    :try_start_0
    iget-object v0, p0, Lioniq6/cpclimate/CarClimate$1;->this$0:Lioniq6/cpclimate/CarClimate;

    # getter for: Lioniq6/cpclimate/CarClimate;->commands:Ljava/util/concurrent/LinkedBlockingQueue;
    invoke-static {v0}, Lioniq6/cpclimate/CarClimate;->access$000(Lioniq6/cpclimate/CarClimate;)Ljava/util/concurrent/LinkedBlockingQueue;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/concurrent/LinkedBlockingQueue;->take()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lioniq6/cpclimate/ClimateMap$Command;
    :try_end_c
    .catch Ljava/lang/InterruptedException; {:try_start_0 .. :try_end_c} :catch_4c

    .line 208
    :try_start_c
    iget-object v1, p0, Lioniq6/cpclimate/CarClimate$1;->this$0:Lioniq6/cpclimate/CarClimate;

    invoke-virtual {v1, v0}, Lioniq6/cpclimate/CarClimate;->send(Lioniq6/cpclimate/ClimateMap$Command;)Z

    move-result v1

    if-eqz v1, :cond_0

    iget-object v1, p0, Lioniq6/cpclimate/CarClimate$1;->this$0:Lioniq6/cpclimate/CarClimate;

    iget-object v1, v1, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "CAR sent "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_2c
    .catchall {:try_start_c .. :try_end_2c} :catchall_2d

    goto :goto_0

    :catchall_2d
    move-exception v1

    .line 210
    iget-object v2, p0, Lioniq6/cpclimate/CarClimate$1;->this$0:Lioniq6/cpclimate/CarClimate;

    iget-object v2, v2, Lioniq6/cpclimate/CarClimate;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "CAR "

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v0, " failed: "

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {v2, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_0

    :catch_4c
    return-void
.end method
