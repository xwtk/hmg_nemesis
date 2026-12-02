.class Lioniq6/cpclimate/CpClimate$6;
.super Ljava/lang/Thread;
.source "CpClimate.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/CpClimate;->copyLater(JZ)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$delay:J

.field final synthetic val$healthy:Z


# direct methods
.method constructor <init>(Ljava/lang/String;JZ)V
    .registers 5

    .line 460
    iput-wide p2, p0, Lioniq6/cpclimate/CpClimate$6;->val$delay:J

    iput-boolean p4, p0, Lioniq6/cpclimate/CpClimate$6;->val$healthy:Z

    invoke-direct {p0, p1}, Ljava/lang/Thread;-><init>(Ljava/lang/String;)V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 9

    const-string v0, "crash guard: CarPlay ran "

    const/4 v1, 0x0

    .line 464
    :try_start_3
    iget-wide v2, p0, Lioniq6/cpclimate/CpClimate$6;->val$delay:J

    invoke-static {v2, v3}, Ljava/lang/Thread;->sleep(J)V

    .line 465
    invoke-static {}, Lioniq6/cpclimate/CpClimate;->copy()V

    .line 466
    iget-boolean v2, p0, Lioniq6/cpclimate/CpClimate$6;->val$healthy:Z

    if-eqz v2, :cond_32

    sget-object v2, Lioniq6/cpclimate/CpClimate;->guard:Ljava/io/File;

    invoke-virtual {v2}, Ljava/io/File;->delete()Z

    move-result v2

    if-eqz v2, :cond_32

    sget-object v2, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-wide v4, p0, Lioniq6/cpclimate/CpClimate$6;->val$delay:J

    const-wide/16 v6, 0x3e8

    div-long/2addr v4, v6

    invoke-virtual {v3, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v0, " s, starts cleared"

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V
    :try_end_32
    .catchall {:try_start_3 .. :try_end_32} :catchall_40

    .line 470
    :cond_32
    iget-boolean v0, p0, Lioniq6/cpclimate/CpClimate$6;->val$healthy:Z

    if-nez v0, :cond_56

    .line 471
    const-class v0, Lioniq6/cpclimate/CpClimate;

    monitor-enter v0

    .line 472
    :try_start_39
    sput-boolean v1, Lioniq6/cpclimate/CpClimate;->busy:Z

    .line 473
    monitor-exit v0

    return-void

    :catchall_3d
    move-exception v1

    monitor-exit v0
    :try_end_3f
    .catchall {:try_start_39 .. :try_end_3f} :catchall_3d

    throw v1

    :catchall_40
    move-exception v0

    .line 468
    :try_start_41
    sget-object v2, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    const-string v3, "copying the CarPlay lines"

    invoke-virtual {v2, v3, v0}, Lepp/ultra/Mod;->error(Ljava/lang/String;Ljava/lang/Throwable;)V
    :try_end_48
    .catchall {:try_start_41 .. :try_end_48} :catchall_57

    .line 470
    iget-boolean v0, p0, Lioniq6/cpclimate/CpClimate$6;->val$healthy:Z

    if-nez v0, :cond_56

    .line 471
    const-class v0, Lioniq6/cpclimate/CpClimate;

    monitor-enter v0

    .line 472
    :try_start_4f
    sput-boolean v1, Lioniq6/cpclimate/CpClimate;->busy:Z

    .line 473
    monitor-exit v0

    goto :goto_56

    :catchall_53
    move-exception v1

    monitor-exit v0
    :try_end_55
    .catchall {:try_start_4f .. :try_end_55} :catchall_53

    throw v1

    :cond_56
    :goto_56
    return-void

    :catchall_57
    move-exception v0

    .line 470
    iget-boolean v2, p0, Lioniq6/cpclimate/CpClimate$6;->val$healthy:Z

    if-nez v2, :cond_66

    .line 471
    const-class v2, Lioniq6/cpclimate/CpClimate;

    monitor-enter v2

    .line 472
    :try_start_5f
    sput-boolean v1, Lioniq6/cpclimate/CpClimate;->busy:Z

    .line 473
    monitor-exit v2

    goto :goto_66

    :catchall_63
    move-exception v0

    monitor-exit v2
    :try_end_65
    .catchall {:try_start_5f .. :try_end_65} :catchall_63

    throw v0

    .line 475
    :cond_66
    :goto_66
    throw v0
.end method
