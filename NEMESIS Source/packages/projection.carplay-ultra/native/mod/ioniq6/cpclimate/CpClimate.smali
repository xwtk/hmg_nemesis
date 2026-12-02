.class public final Lioniq6/cpclimate/CpClimate;
.super Ljava/lang/Object;
.source "CpClimate.java"


# static fields
.field static final COPY_DELAY_MS:J = 0x1388L

.field static final DIPO:Ljava/lang/String; = "com.daudio.app.dipo"

.field static final GUARD_FILE:Ljava/lang/String; = "cp-climate-guard"

.field static final GUARD_MS:J = 0x927c0L

.field static final GUARD_STARTS:I = 0x2

.field static final HEALTHY_MS:J = 0xea60L

.field static final LIVI_ALL:J = 0x205253ac62L

.field static final LIVI_NON_AUDIO:J = 0x205203a462L

.field static final MARKS:[Ljava/lang/String;

.field static final MAX_LINES:I = 0x258

.field static busy:Z

.field static final copied:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field static volatile filesDir:Ljava/io/File;

.field static guard:Ljava/io/File;

.field static mod:Lepp/ultra/Mod;

.field static volatile videoOn:Z


# direct methods
.method static constructor <clinit>()V
    .registers 8

    .line 41
    const-string v6, "ChangeModeUnborrow"

    const-string v7, "Modes changed"

    const-string v0, "Setting up session"

    const-string v1, "CarPlay Ultra"

    const-string v2, "Unsupported stream type"

    const-string v3, "Command \'"

    const-string v4, "Request accessory UI"

    const-string v5, "ChangeModeBorrow"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lioniq6/cpclimate/CpClimate;->MARKS:[Ljava/lang/String;

    .line 64
    new-instance v0, Ljava/util/HashSet;

    invoke-direct {v0}, Ljava/util/HashSet;-><init>()V

    sput-object v0, Lioniq6/cpclimate/CpClimate;->copied:Ljava/util/Set;

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    .line 31
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static declared-synchronized copy()V
    .registers 14
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    const-class v1, Lioniq6/cpclimate/CpClimate;

    monitor-enter v1

    .line 482
    :try_start_3
    invoke-static {}, Ljava/lang/Runtime;->getRuntime()Ljava/lang/Runtime;

    move-result-object v0

    const-string v2, "logcat"

    const-string v3, "-d"

    const-string v4, "-v"

    const-string v5, "threadtime"

    const-string v6, "-s"

    const-string v7, "TccCarPlay:*"

    filled-new-array/range {v2 .. v7}, [Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/Runtime;->exec([Ljava/lang/String;)Ljava/lang/Process;

    move-result-object v2

    .line 483
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 484
    new-instance v3, Ljava/io/BufferedReader;

    new-instance v4, Ljava/io/InputStreamReader;

    invoke-virtual {v2}, Ljava/lang/Process;->getInputStream()Ljava/io/InputStream;

    move-result-object v5

    invoke-direct {v4, v5}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;)V

    invoke-direct {v3, v4}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V
    :try_end_2e
    .catchall {:try_start_3 .. :try_end_2e} :catchall_109

    .line 487
    :goto_2e
    :try_start_2e
    invoke-virtual {v3}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v4

    if-eqz v4, :cond_38

    invoke-interface {v0, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_37
    .catchall {:try_start_2e .. :try_end_37} :catchall_101

    goto :goto_2e

    .line 489
    :cond_38
    :try_start_38
    invoke-virtual {v3}, Ljava/io/BufferedReader;->close()V

    .line 490
    invoke-virtual {v2}, Ljava/lang/Process;->destroy()V

    const/4 v2, 0x0

    const/4 v3, 0x0

    const/4 v4, 0x0

    const/4 v5, 0x0

    .line 494
    :goto_42
    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v6

    const/4 v7, 0x1

    if-ge v2, v6, :cond_c1

    const/16 v6, 0x258

    if-ge v3, v6, :cond_c1

    .line 495
    invoke-interface {v0, v2}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v8

    check-cast v8, Ljava/lang/String;

    .line 496
    invoke-static {v8}, Lioniq6/cpclimate/CpClimate;->marked(Ljava/lang/String;)Z

    move-result v9

    if-nez v9, :cond_5a

    goto :goto_be

    .line 497
    :cond_5a
    invoke-static {v8}, Lioniq6/cpclimate/CpClimate;->header(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v8

    if-eqz v8, :cond_be

    .line 498
    sget-object v9, Lioniq6/cpclimate/CpClimate;->copied:Ljava/util/Set;

    invoke-interface {v9, v8}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    move-result v9

    if-nez v9, :cond_69

    goto :goto_be

    :cond_69
    add-int/lit8 v4, v4, 0x1

    move v9, v2

    .line 500
    :goto_6c
    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v10

    if-ge v9, v10, :cond_be

    if-ge v3, v6, :cond_be

    invoke-interface {v0, v9}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v10

    check-cast v10, Ljava/lang/String;

    invoke-static {v10}, Lioniq6/cpclimate/CpClimate;->header(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v8, v10}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v10

    if-eqz v10, :cond_be

    .line 501
    invoke-interface {v0, v9}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v10

    check-cast v10, Ljava/lang/String;

    invoke-virtual {v8}, Ljava/lang/String;->length()I

    move-result v11

    invoke-virtual {v10, v11}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v10

    .line 502
    const-string v11, "\"type\" : 130"

    invoke-virtual {v10, v11}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v11

    if-nez v11, :cond_a2

    const-string v11, "stream type: 130"

    invoke-virtual {v10, v11}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v11

    if-eqz v11, :cond_a3

    :cond_a2
    const/4 v5, 0x1

    .line 503
    :cond_a3
    sget-object v11, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v12, Ljava/lang/StringBuilder;

    invoke-direct {v12}, Ljava/lang/StringBuilder;-><init>()V

    const-string v13, "CP "

    invoke-virtual {v12, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v12, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v12}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v10

    invoke-virtual {v11, v10}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    add-int/lit8 v3, v3, 0x1

    add-int/lit8 v9, v9, 0x1

    goto :goto_6c

    :cond_be
    :goto_be
    add-int/lit8 v2, v2, 0x1

    goto :goto_42

    :cond_c1
    if-lez v4, :cond_ff

    .line 508
    sget-object v0, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v6, "CP copied "

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v6, " entr"

    invoke-virtual {v2, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-ne v4, v7, :cond_dc

    const-string v4, "y"

    goto :goto_de

    :cond_dc
    const-string v4, "ies"

    :goto_de
    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, ", "

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " line(s); type 130 streams "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-eqz v5, :cond_f3

    .line 509
    const-string v3, "ASKED FOR"

    goto :goto_f5

    :cond_f3
    const-string v3, "not seen"

    :goto_f5
    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    .line 508
    invoke-virtual {v0, v2}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V
    :try_end_ff
    .catchall {:try_start_38 .. :try_end_ff} :catchall_109

    .line 511
    :cond_ff
    monitor-exit v1

    return-void

    :catchall_101
    move-exception v0

    .line 489
    :try_start_102
    invoke-virtual {v3}, Ljava/io/BufferedReader;->close()V

    .line 490
    invoke-virtual {v2}, Ljava/lang/Process;->destroy()V

    .line 491
    throw v0

    :catchall_109
    move-exception v0

    monitor-exit v1
    :try_end_10b
    .catchall {:try_start_102 .. :try_end_10b} :catchall_109

    goto :goto_10d

    :goto_10c
    throw v0

    :goto_10d
    goto :goto_10c
.end method

.method static declared-synchronized copyLater(JZ)V
    .registers 6

    const-class v0, Lioniq6/cpclimate/CpClimate;

    monitor-enter v0

    .line 458
    :try_start_3
    sget-boolean v1, Lioniq6/cpclimate/CpClimate;->busy:Z
    :try_end_5
    .catchall {:try_start_3 .. :try_end_5} :catchall_1c

    if-eqz v1, :cond_b

    if-nez p2, :cond_b

    monitor-exit v0

    return-void

    :cond_b
    if-nez p2, :cond_10

    const/4 v1, 0x1

    .line 459
    :try_start_e
    sput-boolean v1, Lioniq6/cpclimate/CpClimate;->busy:Z

    .line 460
    :cond_10
    new-instance v1, Lioniq6/cpclimate/CpClimate$6;

    const-string v2, "cp-climate"

    invoke-direct {v1, v2, p0, p1, p2}, Lioniq6/cpclimate/CpClimate$6;-><init>(Ljava/lang/String;JZ)V

    .line 477
    invoke-virtual {v1}, Lioniq6/cpclimate/CpClimate$6;->start()V
    :try_end_1a
    .catchall {:try_start_e .. :try_end_1a} :catchall_1c

    .line 478
    monitor-exit v0

    return-void

    :catchall_1c
    move-exception p0

    :try_start_1d
    monitor-exit v0
    :try_end_1e
    .catchall {:try_start_1d .. :try_end_1e} :catchall_1c

    throw p0
.end method

.method static header(Ljava/lang/String;)Ljava/lang/String;
    .registers 8

    .line 520
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/16 v1, 0x1f

    const/4 v2, 0x0

    if-lt v0, v1, :cond_54

    const/4 v0, 0x2

    invoke-virtual {p0, v0}, Ljava/lang/String;->charAt(I)C

    move-result v1

    const/16 v3, 0x2d

    if-ne v1, v3, :cond_54

    const/4 v1, 0x5

    invoke-virtual {p0, v1}, Ljava/lang/String;->charAt(I)C

    move-result v1

    const/16 v3, 0x20

    if-eq v1, v3, :cond_1c

    goto :goto_54

    :cond_1c
    const/4 v1, 0x0

    const/16 v4, 0x12

    const/4 v5, 0x0

    :goto_20
    if-ge v5, v0, :cond_47

    .line 523
    :goto_22
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v6

    if-ge v4, v6, :cond_31

    invoke-virtual {p0, v4}, Ljava/lang/String;->charAt(I)C

    move-result v6

    if-ne v6, v3, :cond_31

    add-int/lit8 v4, v4, 0x1

    goto :goto_22

    .line 524
    :cond_31
    :goto_31
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v6

    if-ge v4, v6, :cond_44

    invoke-virtual {p0, v4}, Ljava/lang/String;->charAt(I)C

    move-result v6

    invoke-static {v6}, Ljava/lang/Character;->isDigit(C)Z

    move-result v6

    if-eqz v6, :cond_44

    add-int/lit8 v4, v4, 0x1

    goto :goto_31

    :cond_44
    add-int/lit8 v5, v5, 0x1

    goto :goto_20

    .line 526
    :cond_47
    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    if-ge v4, v0, :cond_54

    add-int/lit8 v4, v4, 0x1

    invoke-virtual {p0, v1, v4}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_54
    :goto_54
    return-object v2
.end method

.method static log(Lepp/ultra/Mod;)Lioniq6/cpclimate/VsChannel$Log;
    .registers 2

    .line 50
    new-instance v0, Lioniq6/cpclimate/CpClimate$1;

    invoke-direct {v0, p0}, Lioniq6/cpclimate/CpClimate$1;-><init>(Lepp/ultra/Mod;)V

    return-object v0
.end method

.method static marked(Ljava/lang/String;)Z
    .registers 6

    .line 514
    sget-object v0, Lioniq6/cpclimate/CpClimate;->MARKS:[Ljava/lang/String;

    array-length v1, v0

    const/4 v2, 0x0

    const/4 v3, 0x0

    :goto_5
    if-ge v3, v1, :cond_14

    aget-object v4, v0, v3

    invoke-virtual {p0, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_11

    const/4 p0, 0x1

    return p0

    :cond_11
    add-int/lit8 v3, v3, 0x1

    goto :goto_5

    :cond_14
    return v2
.end method

.method static recentStarts()Ljava/util/List;
    .registers 11
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Ljava/lang/Long;",
            ">;"
        }
    .end annotation

    .line 421
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 422
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v1

    .line 424
    :try_start_9
    new-instance v3, Ljava/io/BufferedReader;

    new-instance v4, Ljava/io/FileReader;

    sget-object v5, Lioniq6/cpclimate/CpClimate;->guard:Ljava/io/File;

    invoke-direct {v4, v5}, Ljava/io/FileReader;-><init>(Ljava/io/File;)V

    invoke-direct {v3, v4}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V
    :try_end_15
    .catch Ljava/lang/Exception; {:try_start_9 .. :try_end_15} :catch_41

    .line 427
    :catch_15
    :cond_15
    :goto_15
    :try_start_15
    invoke-virtual {v3}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v4
    :try_end_19
    .catchall {:try_start_15 .. :try_end_19} :catchall_3c

    if-eqz v4, :cond_38

    .line 429
    :try_start_1b
    invoke-virtual {v4}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v4

    invoke-static {v4}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v4

    sub-long v6, v1, v4

    const-wide/32 v8, 0x927c0

    cmp-long v10, v6, v8

    if-gez v10, :cond_15

    cmp-long v6, v4, v1

    if-gtz v6, :cond_15

    .line 430
    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {v0, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_37
    .catch Ljava/lang/NumberFormatException; {:try_start_1b .. :try_end_37} :catch_15
    .catchall {:try_start_1b .. :try_end_37} :catchall_3c

    goto :goto_15

    .line 436
    :cond_38
    :try_start_38
    invoke-virtual {v3}, Ljava/io/BufferedReader;->close()V

    goto :goto_41

    :catchall_3c
    move-exception v1

    invoke-virtual {v3}, Ljava/io/BufferedReader;->close()V

    .line 437
    throw v1
    :try_end_41
    .catch Ljava/lang/Exception; {:try_start_38 .. :try_end_41} :catch_41

    :catch_41
    :goto_41
    return-object v0
.end method

.method static save(Ljava/util/List;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Ljava/lang/Long;",
            ">;)V"
        }
    .end annotation

    .line 446
    :try_start_0
    new-instance v0, Ljava/io/FileWriter;

    sget-object v1, Lioniq6/cpclimate/CpClimate;->guard:Ljava/io/File;

    invoke-direct {v0, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_7
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_7} :catch_35

    .line 448
    :try_start_7
    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_b
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_2c

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/Long;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v1, "\n"

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_2b
    .catchall {:try_start_7 .. :try_end_2b} :catchall_30

    goto :goto_b

    .line 450
    :cond_2c
    :try_start_2c
    invoke-virtual {v0}, Ljava/io/FileWriter;->close()V

    return-void

    :catchall_30
    move-exception p0

    invoke-virtual {v0}, Ljava/io/FileWriter;->close()V

    .line 451
    throw p0
    :try_end_35
    .catch Ljava/lang/Exception; {:try_start_2c .. :try_end_35} :catch_35

    :catch_35
    move-exception p0

    .line 453
    sget-object v0, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "crash guard: can\'t write "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v2, Lioniq6/cpclimate/CpClimate;->guard:Ljava/io/File;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1, p0}, Lepp/ultra/Mod;->error(Ljava/lang/String;Ljava/lang/Throwable;)V

    return-void
.end method

.method static seatLayout(Lepp/ultra/Mod;)Ljava/lang/String;
    .registers 3

    .line 60
    const-string v0, "extras_layout"

    const-string v1, "d"

    invoke-virtual {p0, v0, v1}, Lepp/ultra/Mod;->settingString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    .line 61
    const-string v0, "off"

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1a

    const-string v0, "c"

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_19

    goto :goto_1a

    :cond_19
    return-object v1

    :cond_1a
    :goto_1a
    return-object p0
.end method

.method static writeCluster(Ljava/io/File;Ljava/lang/Object;)V
    .registers 6

    const-string v0, "instrument panel: "

    .line 398
    new-instance v1, Ljava/io/File;

    const-string v2, "cpc-nocluster"

    invoke-direct {v1, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    if-nez p1, :cond_e

    .line 399
    const-string p0, "full"

    goto :goto_12

    :cond_e
    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    .line 401
    :goto_12
    const-string p1, "off"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-nez p1, :cond_4d

    const-string p1, "false"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_23

    goto :goto_4d

    :cond_23
    const-string p1, "no_instruments"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_2d

    const/4 p1, 0x2

    goto :goto_4e

    :cond_2d
    const-string p1, "no_plugin"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_37

    const/4 p1, 0x3

    goto :goto_4e

    .line 402
    :cond_37
    const-string p1, "plugin_main"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_41

    const/4 p1, 0x4

    goto :goto_4e

    :cond_41
    const-string p1, "plugin_stream"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_4b

    const/4 p1, 0x5

    goto :goto_4e

    :cond_4b
    const/4 p1, 0x0

    goto :goto_4e

    :cond_4d
    :goto_4d
    const/4 p1, 0x1

    :goto_4e
    if-nez p1, :cond_54

    .line 404
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    return-void

    .line 408
    :cond_54
    :try_start_54
    new-instance v2, Ljava/io/FileWriter;

    invoke-direct {v2, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_59
    .catch Ljava/lang/Exception; {:try_start_54 .. :try_end_59} :catch_8c

    .line 410
    :try_start_59
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, "\n"

    invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v2, p1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_6d
    .catchall {:try_start_59 .. :try_end_6d} :catchall_87

    .line 412
    :try_start_6d
    invoke-virtual {v2}, Ljava/io/FileWriter;->close()V

    .line 414
    sget-object p1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, " (experiment)"

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void

    :catchall_87
    move-exception p0

    .line 412
    invoke-virtual {v2}, Ljava/io/FileWriter;->close()V

    .line 413
    throw p0
    :try_end_8c
    .catch Ljava/lang/Exception; {:try_start_6d .. :try_end_8c} :catch_8c

    .line 416
    :catch_8c
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    return-void
.end method

.method static writeDock(Ljava/io/File;Ljava/lang/String;)V
    .registers 6

    const-string v0, "CarPlay dock edge "

    .line 241
    new-instance v1, Ljava/io/File;

    const-string v2, "cpc-dock"

    invoke-direct {v1, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 243
    :try_start_9
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0

    if-ltz p0, :cond_16

    const/4 p1, 0x4

    if-le p0, p1, :cond_17

    :cond_16
    const/4 p0, 0x1

    .line 245
    :cond_17
    new-instance p1, Ljava/io/FileWriter;

    invoke-direct {p1, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_1c
    .catch Ljava/lang/Exception; {:try_start_9 .. :try_end_1c} :catch_4a

    .line 247
    :try_start_1c
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, "\n"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p1, v2}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_30
    .catchall {:try_start_1c .. :try_end_30} :catchall_45

    .line 249
    :try_start_30
    invoke-virtual {p1}, Ljava/io/FileWriter;->close()V

    .line 251
    sget-object p1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void

    :catchall_45
    move-exception p0

    .line 249
    invoke-virtual {p1}, Ljava/io/FileWriter;->close()V

    .line 250
    throw p0
    :try_end_4a
    .catch Ljava/lang/Exception; {:try_start_30 .. :try_end_4a} :catch_4a

    :catch_4a
    move-exception p0

    .line 253
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    .line 254
    sget-object p1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "CarPlay dock: bottom ("

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p0, ")"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void
.end method

.method static writeFeatures(Ljava/io/File;Ljava/lang/String;)V
    .registers 8

    const-string v0, "/info feature bits 0x"

    .line 305
    new-instance v1, Ljava/io/File;

    const-string v2, "cpc-feat"

    invoke-direct {v1, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 306
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 308
    const-string p1, "livi_nonaudio"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    const-wide/16 v2, 0x0

    if-eqz p1, :cond_1d

    const-wide v4, 0x205203a462L

    goto :goto_48

    .line 309
    :cond_1d
    const-string p1, "livi_all"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_2b

    const-wide v4, 0x205253ac62L

    goto :goto_48

    .line 310
    :cond_2b
    const-string p1, "bit_"

    invoke-virtual {p0, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-eqz p1, :cond_47

    const/4 p1, 0x4

    .line 312
    :try_start_34
    invoke-virtual {p0, p1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p1
    :try_end_3c
    .catch Ljava/lang/NumberFormatException; {:try_start_34 .. :try_end_3c} :catch_46

    if-ltz p1, :cond_47

    const/16 v4, 0x3f

    if-ge p1, v4, :cond_47

    const-wide/16 v4, 0x1

    shl-long/2addr v4, p1

    goto :goto_48

    :catch_46
    nop

    :cond_47
    move-wide v4, v2

    :goto_48
    cmp-long p1, v4, v2

    if-nez p1, :cond_50

    .line 319
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    return-void

    .line 323
    :cond_50
    :try_start_50
    new-instance p1, Ljava/io/FileWriter;

    invoke-direct {p1, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_55
    .catch Ljava/lang/Exception; {:try_start_50 .. :try_end_55} :catch_98

    .line 325
    :try_start_55
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-static {v4, v5}, Ljava/lang/Long;->toHexString(J)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "\n"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p1, v2}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_6d
    .catchall {:try_start_55 .. :try_end_6d} :catchall_93

    .line 327
    :try_start_6d
    invoke-virtual {p1}, Ljava/io/FileWriter;->close()V

    .line 329
    sget-object p1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v4, v5}, Ljava/lang/Long;->toHexString(J)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, " ("

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, ") on (experiment)"

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    goto :goto_9b

    :catchall_93
    move-exception p0

    .line 327
    invoke-virtual {p1}, Ljava/io/FileWriter;->close()V

    .line 328
    throw p0
    :try_end_98
    .catch Ljava/lang/Exception; {:try_start_6d .. :try_end_98} :catch_98

    .line 331
    :catch_98
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    :goto_9b
    return-void
.end method

.method static writeFlag(Ljava/io/File;Ljava/lang/String;ZLjava/lang/String;)V
    .registers 5

    .line 280
    new-instance v0, Ljava/io/File;

    invoke-direct {v0, p0, p1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    if-nez p2, :cond_b

    .line 282
    invoke-virtual {v0}, Ljava/io/File;->delete()Z

    return-void

    .line 286
    :cond_b
    :try_start_b
    new-instance p0, Ljava/io/FileWriter;

    invoke-direct {p0, v0}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_10
    .catch Ljava/lang/Exception; {:try_start_b .. :try_end_10} :catch_34

    .line 288
    :try_start_10
    const-string p1, "1\n"

    invoke-virtual {p0, p1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_15
    .catchall {:try_start_10 .. :try_end_15} :catchall_2f

    .line 290
    :try_start_15
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V

    .line 292
    sget-object p0, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, " on (experiment)"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void

    :catchall_2f
    move-exception p1

    .line 290
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V

    .line 291
    throw p1
    :try_end_34
    .catch Ljava/lang/Exception; {:try_start_15 .. :try_end_34} :catch_34

    .line 294
    :catch_34
    invoke-virtual {v0}, Ljava/io/File;->delete()Z

    return-void
.end method

.method static writeNumber(Ljava/io/File;Ljava/lang/String;ILjava/lang/String;)V
    .registers 5

    .line 337
    new-instance v0, Ljava/io/File;

    invoke-direct {v0, p0, p1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    if-nez p2, :cond_b

    .line 339
    invoke-virtual {v0}, Ljava/io/File;->delete()Z

    return-void

    .line 343
    :cond_b
    :try_start_b
    new-instance p0, Ljava/io/FileWriter;

    invoke-direct {p0, v0}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_10
    .catch Ljava/lang/Exception; {:try_start_b .. :try_end_10} :catch_43

    .line 345
    :try_start_10
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p2, "\n"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_24
    .catchall {:try_start_10 .. :try_end_24} :catchall_3e

    .line 347
    :try_start_24
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V

    .line 349
    sget-object p0, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {p1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, " on (experiment)"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void

    :catchall_3e
    move-exception p1

    .line 347
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V

    .line 348
    throw p1
    :try_end_43
    .catch Ljava/lang/Exception; {:try_start_24 .. :try_end_43} :catch_43

    .line 351
    :catch_43
    invoke-virtual {v0}, Ljava/io/File;->delete()Z

    return-void
.end method

.method static writeSize(Ljava/io/File;Ljava/lang/String;)V
    .registers 6

    const-string v0, "CarPlay size "

    .line 222
    new-instance v1, Ljava/io/File;

    const-string v2, "cpc-size"

    invoke-direct {v1, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 224
    :try_start_9
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0

    const/16 p1, 0x32

    const/16 v2, 0x64

    if-lt p0, p1, :cond_19

    if-le p0, v2, :cond_1b

    :cond_19
    const/16 p0, 0x64

    .line 226
    :cond_1b
    new-instance p1, Ljava/io/FileWriter;

    invoke-direct {p1, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_20
    .catch Ljava/lang/Exception; {:try_start_9 .. :try_end_20} :catch_53

    .line 228
    :try_start_20
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, "\n"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p1, v2}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_34
    .catchall {:try_start_20 .. :try_end_34} :catchall_4e

    .line 230
    :try_start_34
    invoke-virtual {p1}, Ljava/io/FileWriter;->close()V

    .line 232
    sget-object p1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, " %"

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void

    :catchall_4e
    move-exception p0

    .line 230
    invoke-virtual {p1}, Ljava/io/FileWriter;->close()V

    .line 231
    throw p0
    :try_end_53
    .catch Ljava/lang/Exception; {:try_start_34 .. :try_end_53} :catch_53

    :catch_53
    move-exception p0

    .line 234
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    .line 235
    sget-object p1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "CarPlay size: real size ("

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p0, ")"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void
.end method

.method static writeUltra(Ljava/io/File;I)V
    .registers 6

    const-string v0, "CarPlay Ultra virtual cluster on"

    .line 357
    new-instance v1, Ljava/io/File;

    const-string v2, "cpc-ultra"

    invoke-direct {v1, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    if-nez p1, :cond_f

    .line 359
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    return-void

    .line 363
    :cond_f
    :try_start_f
    new-instance p0, Ljava/io/FileWriter;

    invoke-direct {p0, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_14
    .catch Ljava/lang/Exception; {:try_start_f .. :try_end_14} :catch_4f

    .line 365
    :try_start_14
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, "\n"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {p0, v2}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_28
    .catchall {:try_start_14 .. :try_end_28} :catchall_4a

    .line 367
    :try_start_28
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V

    .line 369
    sget-object p0, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const/4 v0, 0x2

    if-ne p1, v0, :cond_38

    const-string p1, ", with the theme\'s display ids"

    goto :goto_3a

    :cond_38
    const-string p1, ""

    :goto_3a
    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, " (experiment)"

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void

    :catchall_4a
    move-exception p1

    .line 367
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V

    .line 368
    throw p1
    :try_end_4f
    .catch Ljava/lang/Exception; {:try_start_28 .. :try_end_4f} :catch_4f

    .line 371
    :catch_4f
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    return-void
.end method

.method static writeVersion(Ljava/io/File;Ljava/lang/String;)V
    .registers 4

    .line 260
    new-instance v0, Ljava/io/File;

    const-string v1, "cpc-version"

    invoke-direct {v0, p0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 261
    const-string p0, "950"

    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_17

    .line 262
    invoke-virtual {v0}, Ljava/io/File;->delete()Z

    return-void

    .line 266
    :cond_17
    :try_start_17
    new-instance p0, Ljava/io/FileWriter;

    invoke-direct {p0, v0}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_1c
    .catch Ljava/lang/Exception; {:try_start_17 .. :try_end_1c} :catch_31

    .line 268
    :try_start_1c
    const-string p1, "1\n"

    invoke-virtual {p0, p1}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_21
    .catchall {:try_start_1c .. :try_end_21} :catchall_2c

    .line 270
    :try_start_21
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V

    .line 272
    sget-object p0, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    const-string p1, "CarPlay receiver version 950.7.1 in /info (experiment)"

    invoke-virtual {p0, p1}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void

    :catchall_2c
    move-exception p1

    .line 270
    invoke-virtual {p0}, Ljava/io/FileWriter;->close()V

    .line 271
    throw p1
    :try_end_31
    .catch Ljava/lang/Exception; {:try_start_21 .. :try_end_31} :catch_31

    .line 274
    :catch_31
    invoke-virtual {v0}, Ljava/io/File;->delete()Z

    return-void
.end method

.method static writeVspi(Ljava/io/File;Lioniq6/cpclimate/VsChannel$Log;)V
    .registers 6

    const-string v0, "vehicleStateProtocolInfo for /info written ("

    .line 69
    new-instance v1, Ljava/io/File;

    const-string v2, "cpc-vspi.bplist"

    invoke-direct {v1, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    new-instance v2, Ljava/io/File;

    const-string v3, "cpc-vspi.bplist.tmp"

    invoke-direct {v2, p0, v3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 71
    :try_start_10
    new-instance p0, Lioniq6/cpclimate/VehicleState;

    new-instance v3, Lioniq6/cpclimate/CpClimate$2;

    invoke-direct {v3}, Lioniq6/cpclimate/CpClimate$2;-><init>()V

    invoke-direct {p0, v3}, Lioniq6/cpclimate/VehicleState;-><init>(Lioniq6/cpclimate/VsChannel$Log;)V

    .line 75
    invoke-virtual {p0}, Lioniq6/cpclimate/VehicleState;->vspi()[B

    move-result-object p0

    .line 76
    new-instance v3, Ljava/io/FileOutputStream;

    invoke-direct {v3, v2}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V
    :try_end_23
    .catchall {:try_start_10 .. :try_end_23} :catchall_5c

    .line 78
    :try_start_23
    invoke-virtual {v3, p0}, Ljava/io/FileOutputStream;->write([B)V
    :try_end_26
    .catchall {:try_start_23 .. :try_end_26} :catchall_57

    .line 80
    :try_start_26
    invoke-virtual {v3}, Ljava/io/FileOutputStream;->close()V

    .line 82
    invoke-virtual {v2, v1}, Ljava/io/File;->renameTo(Ljava/io/File;)Z

    move-result v3

    if-eqz v3, :cond_4f

    .line 83
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    array-length p0, p0

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, " bytes, accessory versions "

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object p0, Lioniq6/cpclimate/VehicleState;->changedVersions:Ljava/lang/String;

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, ")"

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-interface {p1, p0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    return-void

    .line 82
    :cond_4f
    new-instance p0, Ljava/io/IOException;

    const-string v0, "rename failed"

    invoke-direct {p0, v0}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0

    :catchall_57
    move-exception p0

    .line 80
    invoke-virtual {v3}, Ljava/io/FileOutputStream;->close()V

    .line 81
    throw p0
    :try_end_5c
    .catchall {:try_start_26 .. :try_end_5c} :catchall_5c

    :catchall_5c
    move-exception p0

    .line 85
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    .line 86
    invoke-virtual {v2}, Ljava/io/File;->delete()Z

    .line 87
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "vehicleStateProtocolInfo for /info not written, LIVI\'s is used: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-interface {p1, p0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    return-void
.end method

.method static writeWide(Ljava/io/File;Ljava/lang/String;)V
    .registers 7

    const-string v0, "Apple widescreen view areas, start "

    .line 377
    new-instance v1, Ljava/io/File;

    const-string v2, "cpc-wide"

    invoke-direct {v1, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 378
    invoke-virtual {p1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 379
    const-string p1, "1"

    invoke-virtual {p1, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    const-string v2, "2"

    if-nez p1, :cond_21

    invoke-virtual {v2, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-nez p1, :cond_21

    .line 380
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    return-void

    .line 384
    :cond_21
    :try_start_21
    new-instance p1, Ljava/io/FileWriter;

    invoke-direct {p1, v1}, Ljava/io/FileWriter;-><init>(Ljava/io/File;)V
    :try_end_26
    .catch Ljava/lang/Exception; {:try_start_21 .. :try_end_26} :catch_64

    .line 386
    :try_start_26
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v4, "\n"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {p1, v3}, Ljava/io/FileWriter;->write(Ljava/lang/String;)V
    :try_end_3a
    .catchall {:try_start_26 .. :try_end_3a} :catchall_5f

    .line 388
    :try_start_3a
    invoke-virtual {p1}, Ljava/io/FileWriter;->close()V

    .line 390
    sget-object p1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_4d

    const-string p0, "right"

    goto :goto_4f

    :cond_4d
    const-string p0, "whole"

    :goto_4f
    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p0, " (experiment)"

    invoke-virtual {v3, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void

    :catchall_5f
    move-exception p0

    .line 388
    invoke-virtual {p1}, Ljava/io/FileWriter;->close()V

    .line 389
    throw p0
    :try_end_64
    .catch Ljava/lang/Exception; {:try_start_3a .. :try_end_64} :catch_64

    .line 392
    :catch_64
    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    return-void
.end method


# virtual methods
.method public appLoaded(Lepp/ultra/Mod;Lepp/ultra/Mod;)V
    .registers 19

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    move-object/from16 v2, p2

    .line 93
    const-string v3, "com.daudio.app.dipo"

    iget-object v4, v2, Lepp/ultra/Mod;->packageName:Ljava/lang/String;

    invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_11

    return-void

    .line 94
    :cond_11
    sput-object v1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    .line 95
    iget-object v3, v2, Lepp/ultra/Mod;->context:Landroid/content/Context;

    if-eqz v3, :cond_1e

    iget-object v3, v2, Lepp/ultra/Mod;->context:Landroid/content/Context;

    invoke-virtual {v3}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object v3

    goto :goto_25

    :cond_1e
    new-instance v3, Ljava/io/File;

    const-string v4, "/data/data/com.daudio.app.dipo/files"

    invoke-direct {v3, v4}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    :goto_25
    move-object v7, v3

    .line 96
    new-instance v3, Ljava/io/File;

    const-string v4, "cp-climate-guard"

    invoke-direct {v3, v7, v4}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    sput-object v3, Lioniq6/cpclimate/CpClimate;->guard:Ljava/io/File;

    .line 97
    new-instance v3, Ljava/io/File;

    const-string v4, "cpc-setpoints"

    invoke-direct {v3, v7, v4}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-static {v3}, Lioniq6/cpclimate/ClimateMap;->loadSetpoints(Ljava/io/File;)V

    .line 98
    invoke-static {}, Lioniq6/cpclimate/CpClimate;->recentStarts()Ljava/util/List;

    move-result-object v3

    .line 99
    invoke-interface {v3}, Ljava/util/List;->size()I

    move-result v4

    const/4 v11, 0x2

    if-lt v4, v11, :cond_6b

    .line 100
    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, "crash guard: DiPO started "

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v3}, Ljava/util/List;->size()I

    move-result v5

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v5, " times in 10 min with the patch on, so it stays off this time (delete "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v5, Lioniq6/cpclimate/CpClimate;->guard:Ljava/io/File;

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v5, " to retry)"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    const/4 v5, 0x0

    invoke-virtual {v1, v4, v5}, Lepp/ultra/Mod;->error(Ljava/lang/String;Ljava/lang/Throwable;)V

    goto/16 :goto_231

    .line 103
    :cond_6b
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v4

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {v3, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 104
    invoke-static {v3}, Lioniq6/cpclimate/CpClimate;->save(Ljava/util/List;)V

    const-wide/16 v4, 0x0

    .line 106
    invoke-static {v1}, Lioniq6/cpclimate/CpClimate;->log(Lepp/ultra/Mod;)Lioniq6/cpclimate/VsChannel$Log;

    move-result-object v6

    invoke-static {v7, v4, v5, v6}, Lioniq6/cpclimate/Secrets;->clear(Ljava/io/File;JLioniq6/cpclimate/VsChannel$Log;)V

    .line 110
    const-string v4, "carplay_ultra"

    const/4 v12, 0x1

    invoke-virtual {v1, v4, v12}, Lepp/ultra/Mod;->settingBoolean(Ljava/lang/String;Z)Z

    move-result v4

    .line 111
    const-string v5, "100"

    invoke-static {v7, v5}, Lioniq6/cpclimate/CpClimate;->writeSize(Ljava/io/File;Ljava/lang/String;)V

    .line 112
    const-string v5, "1"

    invoke-static {v7, v5}, Lioniq6/cpclimate/CpClimate;->writeDock(Ljava/io/File;Ljava/lang/String;)V

    .line 113
    const-string v5, "950"

    invoke-static {v7, v5}, Lioniq6/cpclimate/CpClimate;->writeVersion(Ljava/io/File;Ljava/lang/String;)V

    .line 114
    const-string v5, "cpc-extras"

    const-string v6, "LIVI display extras"

    invoke-static {v7, v5, v12, v6}, Lioniq6/cpclimate/CpClimate;->writeFlag(Ljava/io/File;Ljava/lang/String;ZLjava/lang/String;)V

    .line 115
    const-string v5, "full"

    invoke-static {v7, v5}, Lioniq6/cpclimate/CpClimate;->writeCluster(Ljava/io/File;Ljava/lang/Object;)V

    .line 116
    const-string v5, "0"

    invoke-static {v7, v5}, Lioniq6/cpclimate/CpClimate;->writeWide(Ljava/io/File;Ljava/lang/String;)V

    const/4 v13, 0x0

    if-eqz v4, :cond_ae

    const/4 v5, 0x2

    goto :goto_af

    :cond_ae
    const/4 v5, 0x0

    .line 117
    :goto_af
    invoke-static {v7, v5}, Lioniq6/cpclimate/CpClimate;->writeUltra(Ljava/io/File;I)V

    .line 118
    const-string v5, "cpc-iap"

    const-string v6, "iAPChannel"

    invoke-static {v7, v5, v13, v6}, Lioniq6/cpclimate/CpClimate;->writeFlag(Ljava/io/File;Ljava/lang/String;ZLjava/lang/String;)V

    if-eqz v4, :cond_be

    .line 121
    const-string v5, "DBX"

    goto :goto_c0

    :cond_be
    const-string v5, ""

    :goto_c0
    sput-object v5, Lioniq6/cpclimate/VehicleState;->variant:Ljava/lang/String;

    .line 122
    new-instance v5, Ljava/lang/StringBuilder;

    const-string v6, "vehicle variant "

    invoke-direct {v5, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v6, Lioniq6/cpclimate/VehicleState;->variant:Ljava/lang/String;

    invoke-virtual {v6}, Ljava/lang/String;->isEmpty()Z

    move-result v6

    if-eqz v6, :cond_d4

    const-string v6, "none"

    goto :goto_d6

    :cond_d4
    sget-object v6, Lioniq6/cpclimate/VehicleState;->variant:Ljava/lang/String;

    :goto_d6
    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v1, v5}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    .line 124
    const-string v5, "cpc-uisync"

    const-string v6, "uiSync (CarPlay theme layouts and palettes)"

    invoke-static {v7, v5, v4, v6}, Lioniq6/cpclimate/CpClimate;->writeFlag(Ljava/io/File;Ljava/lang/String;ZLjava/lang/String;)V

    .line 125
    const-string v14, "off"

    if-eqz v4, :cond_ee

    const-string v5, "livi_all"

    goto :goto_ef

    :cond_ee
    move-object v5, v14

    :goto_ef
    invoke-static {v7, v5}, Lioniq6/cpclimate/CpClimate;->writeFeatures(Ljava/io/File;Ljava/lang/String;)V

    .line 126
    const-string v5, "cpc-xfeat"

    const-string v6, "/info enhancedRequestCarUI"

    invoke-static {v7, v5, v4, v6}, Lioniq6/cpclimate/CpClimate;->writeFlag(Ljava/io/File;Ljava/lang/String;ZLjava/lang/String;)V

    .line 129
    const-string v5, "video_playback"

    invoke-virtual {v1, v5, v13}, Lepp/ultra/Mod;->settingBoolean(Ljava/lang/String;Z)Z

    move-result v15

    if-eqz v15, :cond_104

    .line 130
    const-string v5, "SETUP extra features: videoPlayback"

    goto :goto_106

    :cond_104
    const-string v5, "SETUP extra features off"

    :goto_106
    const-string v6, "cpc-xenable"

    invoke-static {v7, v6, v15, v5}, Lioniq6/cpclimate/CpClimate;->writeNumber(Ljava/io/File;Ljava/lang/String;ILjava/lang/String;)V

    .line 131
    const-string v5, "cpc-hid"

    const-string v6, "LIVI input devices in /info"

    invoke-static {v7, v5, v13, v6}, Lioniq6/cpclimate/CpClimate;->writeNumber(Ljava/io/File;Ljava/lang/String;ILjava/lang/String;)V

    .line 132
    const-string v5, "libCarPlayCore.so"


    .line 135
    new-instance v8, Lioniq6/cpclimate/CpClimate$3;

    invoke-direct {v8, v0}, Lioniq6/cpclimate/CpClimate$3;-><init>(Lioniq6/cpclimate/CpClimate;)V

    .line 141
    new-array v9, v12, [Lioniq6/cpclimate/VehicleState;

    .line 142
    new-array v10, v11, [Lioniq6/cpclimate/VsChannel;

    const/4 v6, 0x0

    :goto_121
    if-ge v6, v11, :cond_12d

    .line 143
    new-instance v5, Lioniq6/cpclimate/VsChannel;

    invoke-direct/range {v5 .. v10}, Lioniq6/cpclimate/VsChannel;-><init>(ILjava/io/File;Lioniq6/cpclimate/VsChannel$Log;[Lioniq6/cpclimate/VehicleState;[Lioniq6/cpclimate/VsChannel;)V

    aput-object v5, v10, v6

    add-int/lit8 v6, v6, 0x1

    goto :goto_121

    :cond_12d
    const/4 v5, 0x0

    :goto_12e
    if-ge v5, v11, :cond_138

    .line 144
    aget-object v6, v10, v5

    invoke-virtual {v6}, Lioniq6/cpclimate/VsChannel;->start()V

    add-int/lit8 v5, v5, 0x1

    goto :goto_12e

    .line 146
    :cond_138
    const-string v5, "rear_defrost"

    invoke-virtual {v1, v5, v12}, Lepp/ultra/Mod;->settingBoolean(Ljava/lang/String;Z)Z

    move-result v5

    sput-boolean v5, Lioniq6/cpclimate/CarClimate;->rearDefrost:Z

    .line 149
    sput-boolean v13, Lioniq6/cpclimate/CarClimate;->ambientTest:Z

    sput-boolean v13, Lioniq6/cpclimate/VehicleState;->ambientTest:Z

    .line 150
    sput-boolean v13, Lioniq6/cpclimate/VehicleState;->zonePower:Z

    .line 151
    sput-boolean v13, Lioniq6/cpclimate/ClimateMap;->blankWhenOff:Z

    const-wide/16 v5, -0x4

    .line 152
    sput-wide v5, Lioniq6/cpclimate/VehicleState;->coolingMin:J

    .line 153
    sput-boolean v12, Lioniq6/cpclimate/VehicleState;->rearZone:Z

    .line 156
    invoke-static {v1}, Lioniq6/cpclimate/CpClimate;->seatLayout(Lepp/ultra/Mod;)Ljava/lang/String;

    move-result-object v5

    .line 157
    invoke-virtual {v14, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v6

    xor-int/2addr v6, v12

    sput-boolean v6, Lioniq6/cpclimate/ClimateMap;->extras:Z

    sput-boolean v6, Lioniq6/cpclimate/VehicleState;->extras:Z

    .line 158
    sget-boolean v6, Lioniq6/cpclimate/VehicleState;->extras:Z

    sput-boolean v6, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    .line 159
    const-string v6, "c"

    invoke-virtual {v6, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v11

    sput-boolean v11, Lioniq6/cpclimate/VehicleState;->rowRear:Z

    .line 160
    const-string v11, "d"

    invoke-virtual {v11, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v11

    sput-boolean v11, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    .line 161
    new-instance v11, Ljava/lang/StringBuilder;

    const-string v13, "seat controls: "

    invoke-direct {v11, v13}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v14, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v13

    if-eqz v13, :cond_17e

    move-object v5, v14

    goto :goto_189

    :cond_17e
    invoke-virtual {v6, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_187

    const-string v5, "rear row as one seat"

    goto :goto_189

    :cond_187
    const-string v5, "rear left and right"

    :goto_189
    invoke-virtual {v11, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v11}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v1, v5}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    .line 163
    const-string v5, "wheel_heater"

    invoke-virtual {v1, v5, v12}, Lepp/ultra/Mod;->settingBoolean(Ljava/lang/String;Z)Z

    move-result v5

    sput-boolean v5, Lioniq6/cpclimate/VehicleState;->wheelHeater:Z

    .line 164
    const-string v5, "vent_card"

    const-string v6, "passenger"

    invoke-virtual {v1, v5, v6}, Lepp/ultra/Mod;->settingString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v5

    const-string v11, "driver"

    invoke-virtual {v11, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_1ac

    move-object v6, v11

    :cond_1ac
    sput-object v6, Lioniq6/cpclimate/VehicleState;->ventCard:Ljava/lang/String;

    .line 166
    invoke-static {v7, v8}, Lioniq6/cpclimate/CpClimate;->writeVspi(Ljava/io/File;Lioniq6/cpclimate/VsChannel$Log;)V

    .line 167
    new-instance v5, Lioniq6/cpclimate/CarClimate;

    invoke-direct {v5, v9, v10, v8}, Lioniq6/cpclimate/CarClimate;-><init>([Lioniq6/cpclimate/VehicleState;[Lioniq6/cpclimate/VsChannel;Lioniq6/cpclimate/VsChannel$Log;)V

    .line 168
    sput-object v5, Lioniq6/cpclimate/VsChannel;->car:Lioniq6/cpclimate/VehicleState$Car;

    .line 169
    invoke-virtual {v5}, Lioniq6/cpclimate/CarClimate;->start()V

    if-eqz v4, :cond_1c5

    .line 171
    new-instance v5, Lioniq6/cpclimate/ClusterSink;

    invoke-direct {v5, v8}, Lioniq6/cpclimate/ClusterSink;-><init>(Lioniq6/cpclimate/VsChannel$Log;)V

    invoke-virtual {v5}, Lioniq6/cpclimate/ClusterSink;->start()V

    :cond_1c5
    if-eqz v15, :cond_1d3

    .line 172
    new-instance v5, Lioniq6/cpclimate/ClusterSink;

    const/16 v6, 0x1bde

    const-string v9, "videoPlayback"

    invoke-direct {v5, v8, v6, v9}, Lioniq6/cpclimate/ClusterSink;-><init>(Lioniq6/cpclimate/VsChannel$Log;ILjava/lang/String;)V

    invoke-virtual {v5}, Lioniq6/cpclimate/ClusterSink;->start()V

    .line 174
    :cond_1d3
    new-instance v5, Ljava/io/File;

    const-string v6, "cpc-video-nopicture"

    invoke-direct {v5, v7, v6}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v5}, Ljava/io/File;->delete()Z

    .line 175
    new-instance v5, Ljava/io/File;

    const-string v6, "cpc-video-nosound"

    invoke-direct {v5, v7, v6}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v5}, Ljava/io/File;->delete()Z

    if-eqz v15, :cond_21b

    .line 179
    const-string v5, "video_debug_log"

    const/4 v6, 0x0

    invoke-virtual {v1, v5, v6}, Lepp/ultra/Mod;->settingBoolean(Ljava/lang/String;Z)Z

    move-result v5

    const-string v6, "video: detailed log"

    const-string v9, "cpc-video-debug"

    invoke-static {v7, v9, v5, v6}, Lioniq6/cpclimate/CpClimate;->writeFlag(Ljava/io/File;Ljava/lang/String;ZLjava/lang/String;)V

    .line 181
    invoke-static {v7, v8}, Lioniq6/cpclimate/VideoMessages;->newToken(Ljava/io/File;Lioniq6/cpclimate/VsChannel$Log;)V

    .line 182
    iget-object v5, v2, Lepp/ultra/Mod;->context:Landroid/content/Context;

    invoke-static {v5, v8}, Lioniq6/cpclimate/ParkGuard;->start(Landroid/content/Context;Lioniq6/cpclimate/VsChannel$Log;)V

    .line 183
    new-instance v5, Lioniq6/cpclimate/VideoMessages;

    invoke-direct {v5, v8}, Lioniq6/cpclimate/VideoMessages;-><init>(Lioniq6/cpclimate/VsChannel$Log;)V

    invoke-virtual {v5}, Lioniq6/cpclimate/VideoMessages;->start()V

    .line 185
    iget-object v5, v2, Lepp/ultra/Mod;->context:Landroid/content/Context;

    if-eqz v5, :cond_216

    iget-object v5, v2, Lepp/ultra/Mod;->context:Landroid/content/Context;

    invoke-static {v5}, Lioniq6/cpclimate/VideoMessages;->startEngine(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_216

    .line 186
    const-string v5, "video: engine loaded"

    goto :goto_218

    :cond_216
    const-string v5, "video: no engine in this build (answers only)"

    :goto_218
    invoke-interface {v8, v5}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 189
    :cond_21b
    sput-object v8, Lioniq6/cpclimate/VideoUi;->out:Lioniq6/cpclimate/VsChannel$Log;

    .line 190
    sput-boolean v15, Lioniq6/cpclimate/VideoUi;->enabled:Z

    .line 191
    sput-object v7, Lioniq6/cpclimate/CpClimate;->filesDir:Ljava/io/File;

    .line 192
    sput-boolean v15, Lioniq6/cpclimate/CpClimate;->videoOn:Z

    if-eqz v4, :cond_231

    .line 195
    new-instance v4, Lioniq6/cpclimate/UiSyncChannel;

    invoke-static {v14}, Lioniq6/cpclimate/UiSync;->layout(Ljava/lang/String;)Lioniq6/cpclimate/UiSync$Layout;

    move-result-object v5

    invoke-direct {v4, v7, v8, v5}, Lioniq6/cpclimate/UiSyncChannel;-><init>(Ljava/io/File;Lioniq6/cpclimate/VsChannel$Log;Lioniq6/cpclimate/UiSync$Layout;)V

    invoke-virtual {v4}, Lioniq6/cpclimate/UiSyncChannel;->start()V

    .line 197
    :cond_231
    :goto_231

    .line 217
    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, "M4 in "

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v2, v2, Lepp/ultra/Mod;->processName:Ljava/lang/String;

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, " (guard "

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    sget-object v2, Lioniq6/cpclimate/CpClimate;->guard:Ljava/io/File;

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v2, ", "

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-interface {v3}, Ljava/util/List;->size()I

    move-result v2

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v2, " recent start(s))"

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void
.end method

.method public static sessionStarted(Ljava/lang/Object;Ljava/lang/ClassLoader;)V
    .registers 4

    .line 200
    sget-boolean v0, Lioniq6/cpclimate/CpClimate;->videoOn:Z

    if-eqz v0, :cond_13

    sget-object v0, Lioniq6/cpclimate/CpClimate;->filesDir:Ljava/io/File;

    if-eqz v0, :cond_13

    sget-object v0, Lioniq6/cpclimate/CpClimate;->filesDir:Ljava/io/File;

    sget-object v1, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    invoke-static {v1}, Lioniq6/cpclimate/CpClimate;->log(Lepp/ultra/Mod;)Lioniq6/cpclimate/VsChannel$Log;

    move-result-object v1

    invoke-static {v0, v1}, Lioniq6/cpclimate/VideoMessages;->newToken(Ljava/io/File;Lioniq6/cpclimate/VsChannel$Log;)V

    .line 201
    :cond_13



    invoke-static {p0, p1}, Lioniq6/cpclimate/VideoUi;->install(Ljava/lang/Object;Ljava/lang/ClassLoader;)V

    const-wide/16 v0, 0x1388

    const/4 p0, 0x0

    .line 202
    invoke-static {v0, v1, p0}, Lioniq6/cpclimate/CpClimate;->copyLater(JZ)V

    const-wide/32 v0, 0xea60

    const/4 p0, 0x1

    .line 203
    invoke-static {v0, v1, p0}, Lioniq6/cpclimate/CpClimate;->copyLater(JZ)V

    return-void
.end method

.method public static sessionFinalized()V
    .registers 4

    .line 211
    invoke-static {}, Lioniq6/cpclimate/Peers;->sessionEnded()V

    .line 212
    sget-object v3, Lioniq6/cpclimate/CpClimate;->filesDir:Ljava/io/File;

    if-eqz v3, :cond_14

    sget-object v3, Lioniq6/cpclimate/CpClimate;->filesDir:Ljava/io/File;

    sget-object v0, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    invoke-static {v0}, Lioniq6/cpclimate/CpClimate;->log(Lepp/ultra/Mod;)Lioniq6/cpclimate/VsChannel$Log;

    move-result-object v0

    const-wide/16 v1, 0x2710

    invoke-static {v3, v1, v2, v0}, Lioniq6/cpclimate/Secrets;->clear(Ljava/io/File;JLioniq6/cpclimate/VsChannel$Log;)V

    .line 213
    :cond_14
    invoke-static {}, Lioniq6/cpclimate/VideoMessages;->sessionEnded()V

    const-wide/16 v0, 0x1388

    const/4 v3, 0x0

    .line 214
    invoke-static {v0, v1, v3}, Lioniq6/cpclimate/CpClimate;->copyLater(JZ)V

    return-void
.end method
