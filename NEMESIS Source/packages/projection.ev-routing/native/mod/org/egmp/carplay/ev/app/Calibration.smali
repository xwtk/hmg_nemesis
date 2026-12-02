.class final Lorg/egmp/carplay/ev/app/Calibration;
.super Ljava/lang/Object;
.source "Calibration.java"


# static fields
.field static final GAP_NS:J = 0x6fc23ac00L

.field static final MAX_SCALE:D = 1.35

.field static final MAX_WH_KM:D = 450.0

.field static final MEMORY_KM:D = 1000.0

.field static final MIN_SCALE:D = 0.75

.field static final MIN_WH_KM:D = 60.0

.field static final READY_KM:D = 30.0

.field static final READY_WH:D = 5000.0

.field static final WINDOW_KM:D = 5.0

.field static final WINDOW_SOC:D = 2.0


# instance fields
.field private auxWh:D

.field private final baselineWhKm:D

.field private final capacityWh:D

.field private final file:Ljava/io/File;

.field km:D

.field private lastNs:J

.field private prevSoc:Ljava/lang/Double;

.field private startOdo:Ljava/lang/Double;

.field private startSoc:Ljava/lang/Double;

.field wh:D


# direct methods
.method constructor <init>(Ljava/io/File;DD)V
    .registers 6

    .line 21
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lorg/egmp/carplay/ev/app/Calibration;->file:Ljava/io/File;

    iput-wide p2, p0, Lorg/egmp/carplay/ev/app/Calibration;->baselineWhKm:D

    iput-wide p4, p0, Lorg/egmp/carplay/ev/app/Calibration;->capacityWh:D

    return-void
.end method

.method static load(Ljava/io/File;DD)Lorg/egmp/carplay/ev/app/Calibration;
    .registers 12

    .line 24
    new-instance v6, Lorg/egmp/carplay/ev/app/Calibration;

    move-object v0, v6

    move-object v1, p0

    move-wide v2, p1

    move-wide v4, p3

    invoke-direct/range {v0 .. v5}, Lorg/egmp/carplay/ev/app/Calibration;-><init>(Ljava/io/File;DD)V

    .line 25
    if-eqz p0, :cond_4d

    invoke-virtual {p0}, Ljava/io/File;->isFile()Z

    move-result p1

    if-eqz p1, :cond_4d

    .line 26
    :try_start_11
    new-instance p1, Lorg/json/JSONObject;

    invoke-virtual {p0}, Ljava/io/File;->getPath()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lorg/egmp/carplay/ev/app/VehicleSource;->readFile(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-direct {p1, p0}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 27
    const-string p0, "km"

    invoke-virtual {p1, p0}, Lorg/json/JSONObject;->getDouble(Ljava/lang/String;)D

    move-result-wide p2

    const-string p0, "wh"

    invoke-virtual {p1, p0}, Lorg/json/JSONObject;->getDouble(Ljava/lang/String;)D

    move-result-wide p0

    .line 28
    const-wide/16 v0, 0x0

    cmpl-double p4, p2, v0

    if-ltz p4, :cond_4c

    cmpl-double p4, p0, v0

    if-ltz p4, :cond_4c

    const-wide v0, 0x416312d000000000L    # 1.0E7

    cmpg-double p4, p2, v0

    if-gez p4, :cond_4c

    const-wide v0, 0x41cdcd6500000000L    # 1.0E9

    cmpg-double p4, p0, v0

    if-gez p4, :cond_4c

    iput-wide p2, v6, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    iput-wide p0, v6, Lorg/egmp/carplay/ev/app/Calibration;->wh:D
    :try_end_4a
    .catch Ljava/lang/Exception; {:try_start_11 .. :try_end_4a} :catch_4b

    goto :goto_4c

    .line 29
    :catch_4b
    move-exception p0

    :cond_4c
    :goto_4c
    nop

    .line 30
    :cond_4d
    return-object v6
.end method

.method private reset()V
    .registers 3

    .line 67
    const/4 v0, 0x0

    iput-object v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->startSoc:Ljava/lang/Double;

    iput-object v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->startOdo:Ljava/lang/Double;

    const-wide/16 v0, 0x0

    iput-wide v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->auxWh:D

    return-void
.end method

.method private save()V
    .registers 5

    .line 69
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->file:Ljava/io/File;

    if-nez v0, :cond_5

    return-void

    .line 71
    :cond_5
    :try_start_5
    new-instance v0, Lorg/json/JSONObject;

    invoke-direct {v0}, Lorg/json/JSONObject;-><init>()V

    const-string v1, "km"

    iget-wide v2, p0, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    invoke-virtual {v0, v1, v2, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;D)Lorg/json/JSONObject;

    const-string v1, "wh"

    iget-wide v2, p0, Lorg/egmp/carplay/ev/app/Calibration;->wh:D

    invoke-virtual {v0, v1, v2, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;D)Lorg/json/JSONObject;

    const-string v1, "baseline_wh_km"

    iget-wide v2, p0, Lorg/egmp/carplay/ev/app/Calibration;->baselineWhKm:D

    invoke-virtual {v0, v1, v2, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;D)Lorg/json/JSONObject;

    const-string v1, "target_scale"

    invoke-virtual {p0}, Lorg/egmp/carplay/ev/app/Calibration;->target()D

    move-result-wide v2

    invoke-virtual {v0, v1, v2, v3}, Lorg/json/JSONObject;->put(Ljava/lang/String;D)Lorg/json/JSONObject;

    .line 72
    new-instance v1, Ljava/io/File;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v3, p0, Lorg/egmp/carplay/ev/app/Calibration;->file:Ljava/io/File;

    invoke-virtual {v3}, Ljava/io/File;->getPath()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v3, ".tmp"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-direct {v1, v2}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    .line 73
    new-instance v2, Ljava/io/FileOutputStream;

    invoke-direct {v2, v1}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V
    :try_end_4b
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_4b} :catch_73

    .line 74
    :try_start_4b
    invoke-virtual {v0}, Lorg/json/JSONObject;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v3, "UTF-8"

    invoke-virtual {v0, v3}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/io/FileOutputStream;->write([B)V

    invoke-virtual {v2}, Ljava/io/FileOutputStream;->getFD()Ljava/io/FileDescriptor;

    move-result-object v0

    invoke-virtual {v0}, Ljava/io/FileDescriptor;->sync()V
    :try_end_5f
    .catchall {:try_start_4b .. :try_end_5f} :catchall_6e

    :try_start_5f
    invoke-virtual {v2}, Ljava/io/FileOutputStream;->close()V

    .line 75
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->file:Ljava/io/File;

    invoke-virtual {v1, v0}, Ljava/io/File;->renameTo(Ljava/io/File;)Z

    move-result v0

    if-nez v0, :cond_74

    invoke-virtual {v1}, Ljava/io/File;->delete()Z

    goto :goto_74

    .line 74
    :catchall_6e
    move-exception v0

    invoke-virtual {v2}, Ljava/io/FileOutputStream;->close()V

    throw v0
    :try_end_73
    .catch Ljava/lang/Exception; {:try_start_5f .. :try_end_73} :catch_73

    .line 76
    :catch_73
    move-exception v0

    :cond_74
    :goto_74
    nop

    .line 77
    return-void
.end method


# virtual methods
.method observe(JLjava/lang/Double;Ljava/lang/Double;D)Ljava/lang/String;
    .registers 29

    .line 42
    move-object/from16 v0, p0

    move-wide/from16 v1, p1

    move-object/from16 v3, p3

    move-object/from16 v4, p4

    const/4 v5, 0x0

    if-eqz v3, :cond_172

    if-eqz v4, :cond_172

    invoke-virtual/range {p3 .. p3}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v6

    invoke-static {v6, v7}, Ljava/lang/Double;->isNaN(D)Z

    move-result v6

    if-nez v6, :cond_172

    invoke-virtual/range {p4 .. p4}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v6

    invoke-static {v6, v7}, Ljava/lang/Double;->isNaN(D)Z

    move-result v6

    if-eqz v6, :cond_23

    goto/16 :goto_172

    .line 43
    :cond_23
    iget-object v6, v0, Lorg/egmp/carplay/ev/app/Calibration;->prevSoc:Ljava/lang/Double;

    if-eqz v6, :cond_37

    invoke-virtual/range {p3 .. p3}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v9

    iget-object v6, v0, Lorg/egmp/carplay/ev/app/Calibration;->prevSoc:Ljava/lang/Double;

    invoke-virtual {v6}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v11

    cmpl-double v6, v9, v11

    if-eqz v6, :cond_37

    const/4 v6, 0x1

    goto :goto_38

    :cond_37
    const/4 v6, 0x0

    .line 44
    :goto_38
    iput-object v3, v0, Lorg/egmp/carplay/ev/app/Calibration;->prevSoc:Ljava/lang/Double;

    .line 45
    iget-object v9, v0, Lorg/egmp/carplay/ev/app/Calibration;->startSoc:Ljava/lang/Double;

    const-wide/high16 v10, 0x4059000000000000L    # 100.0

    const-wide/16 v12, 0x0

    if-eqz v9, :cond_90

    .line 46
    iget-wide v14, v0, Lorg/egmp/carplay/ev/app/Calibration;->lastNs:J

    sub-long v14, v1, v14

    .line 47
    invoke-virtual/range {p4 .. p4}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v16

    iget-object v9, v0, Lorg/egmp/carplay/ev/app/Calibration;->startOdo:Ljava/lang/Double;

    invoke-virtual {v9}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v18

    sub-double v16, v16, v18

    .line 48
    const-wide/16 v18, 0x0

    cmp-long v9, v14, v18

    if-ltz v9, :cond_8d

    const-wide v18, 0x6fc23ac00L

    cmp-long v9, v14, v18

    if-gtz v9, :cond_8d

    invoke-virtual/range {p3 .. p3}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v18

    iget-object v9, v0, Lorg/egmp/carplay/ev/app/Calibration;->startSoc:Ljava/lang/Double;

    invoke-virtual {v9}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v20

    cmpl-double v9, v18, v20

    if-gtz v9, :cond_8d

    cmpg-double v9, v16, v12

    if-ltz v9, :cond_8d

    cmpl-double v9, v16, v10

    if-lez v9, :cond_78

    goto :goto_8d

    .line 49
    :cond_78
    iget-wide v12, v0, Lorg/egmp/carplay/ev/app/Calibration;->auxWh:D

    long-to-double v14, v14

    invoke-static {v14, v15}, Ljava/lang/Double;->isNaN(D)Z

    mul-double v14, v14, p5

    const-wide v18, 0x428a3185c5000000L    # 3.6E12

    div-double v14, v14, v18

    add-double/2addr v12, v14

    iput-wide v12, v0, Lorg/egmp/carplay/ev/app/Calibration;->auxWh:D

    iput-wide v1, v0, Lorg/egmp/carplay/ev/app/Calibration;->lastNs:J

    goto :goto_90

    .line 48
    :cond_8d
    :goto_8d
    invoke-direct/range {p0 .. p0}, Lorg/egmp/carplay/ev/app/Calibration;->reset()V

    .line 51
    :cond_90
    :goto_90
    if-nez v6, :cond_93

    return-object v5

    .line 52
    :cond_93
    nop

    .line 53
    iget-object v6, v0, Lorg/egmp/carplay/ev/app/Calibration;->startSoc:Ljava/lang/Double;

    if-eqz v6, :cond_167

    .line 54
    invoke-virtual {v6}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v12

    invoke-virtual/range {p3 .. p3}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v14

    sub-double/2addr v12, v14

    invoke-virtual/range {p4 .. p4}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v14

    iget-object v6, v0, Lorg/egmp/carplay/ev/app/Calibration;->startOdo:Ljava/lang/Double;

    invoke-virtual {v6}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v18

    sub-double v14, v14, v18

    .line 55
    const-wide/high16 v18, 0x4000000000000000L    # 2.0

    cmpg-double v6, v12, v18

    if-ltz v6, :cond_166

    const-wide/high16 v18, 0x4014000000000000L    # 5.0

    cmpg-double v6, v14, v18

    if-gez v6, :cond_bb

    goto/16 :goto_166

    .line 56
    :cond_bb
    div-double v5, v12, v10

    iget-wide v9, v0, Lorg/egmp/carplay/ev/app/Calibration;->capacityWh:D

    mul-double v5, v5, v9

    iget-wide v9, v0, Lorg/egmp/carplay/ev/app/Calibration;->auxWh:D

    sub-double/2addr v5, v9

    div-double v9, v5, v14

    .line 57
    const-wide/high16 v18, 0x404e000000000000L    # 60.0

    cmpl-double v20, v9, v18

    if-ltz v20, :cond_14c

    const-wide v18, 0x407c200000000000L    # 450.0

    cmpg-double v20, v9, v18

    if-gtz v20, :cond_14c

    .line 58
    move-wide/from16 p5, v12

    iget-wide v11, v0, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    add-double/2addr v11, v14

    iput-wide v11, v0, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    iget-wide v7, v0, Lorg/egmp/carplay/ev/app/Calibration;->wh:D

    add-double/2addr v7, v5

    iput-wide v7, v0, Lorg/egmp/carplay/ev/app/Calibration;->wh:D

    .line 59
    const-wide v5, 0x408f400000000000L    # 1000.0

    cmpl-double v20, v11, v5

    if-lez v20, :cond_f3

    div-double/2addr v5, v11

    mul-double v11, v11, v5

    iput-wide v11, v0, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    mul-double v7, v7, v5

    iput-wide v7, v0, Lorg/egmp/carplay/ev/app/Calibration;->wh:D

    .line 60
    :cond_f3
    invoke-direct/range {p0 .. p0}, Lorg/egmp/carplay/ev/app/Calibration;->save()V

    .line 61
    sget-object v5, Ljava/util/Locale;->US:Ljava/util/Locale;

    const/16 v6, 0x8

    new-array v6, v6, [Ljava/lang/Object;

    invoke-static {v14, v15}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v7

    const/4 v8, 0x0

    aput-object v7, v6, v8

    invoke-static/range {p5 .. p6}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v7

    const/4 v8, 0x1

    aput-object v7, v6, v8

    iget-wide v7, v0, Lorg/egmp/carplay/ev/app/Calibration;->auxWh:D

    invoke-static {v7, v8}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v7

    const/4 v8, 0x2

    aput-object v7, v6, v8

    const/4 v7, 0x3

    invoke-static {v9, v10}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v8

    aput-object v8, v6, v7

    iget-wide v7, v0, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    invoke-static {v7, v8}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v7

    const/4 v8, 0x4

    aput-object v7, v6, v8

    iget-wide v7, v0, Lorg/egmp/carplay/ev/app/Calibration;->wh:D

    iget-wide v9, v0, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    div-double/2addr v7, v9

    invoke-static {v7, v8}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v7

    const/4 v8, 0x5

    aput-object v7, v6, v8

    invoke-virtual/range {p0 .. p0}, Lorg/egmp/carplay/ev/app/Calibration;->target()D

    move-result-wide v7

    invoke-static {v7, v8}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v7

    const/4 v8, 0x6

    aput-object v7, v6, v8

    invoke-virtual/range {p0 .. p0}, Lorg/egmp/carplay/ev/app/Calibration;->ready()Z

    move-result v7

    invoke-static {v7}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v7

    const/4 v8, 0x7

    aput-object v7, v6, v8

    const-string v7, "calibration window km=%.1f soc_drop=%.1f aux_wh=%.0f wh_km=%.1f learned_km=%.0f learned_wh_km=%.1f target_scale=%.3f ready=%b"

    invoke-static {v5, v7, v6}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v5

    goto :goto_167

    .line 62
    :cond_14c
    sget-object v5, Ljava/util/Locale;->US:Ljava/util/Locale;

    const/4 v6, 0x2

    new-array v6, v6, [Ljava/lang/Object;

    invoke-static {v9, v10}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v7

    const/4 v8, 0x0

    aput-object v7, v6, v8

    invoke-static {v14, v15}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v7

    const/4 v8, 0x1

    aput-object v7, v6, v8

    const-string v7, "calibration window discarded wh_km=%.1f km=%.1f"

    invoke-static {v5, v7, v6}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v5

    goto :goto_167

    .line 55
    :cond_166
    :goto_166
    return-object v5

    .line 64
    :cond_167
    :goto_167
    iput-object v3, v0, Lorg/egmp/carplay/ev/app/Calibration;->startSoc:Ljava/lang/Double;

    iput-object v4, v0, Lorg/egmp/carplay/ev/app/Calibration;->startOdo:Ljava/lang/Double;

    iput-wide v1, v0, Lorg/egmp/carplay/ev/app/Calibration;->lastNs:J

    const-wide/16 v1, 0x0

    iput-wide v1, v0, Lorg/egmp/carplay/ev/app/Calibration;->auxWh:D

    .line 65
    return-object v5

    .line 42
    :cond_172
    :goto_172
    invoke-direct/range {p0 .. p0}, Lorg/egmp/carplay/ev/app/Calibration;->reset()V

    iput-object v5, v0, Lorg/egmp/carplay/ev/app/Calibration;->prevSoc:Ljava/lang/Double;

    return-object v5
.end method

.method ready()Z
    .registers 6

    .line 32
    iget-wide v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    const-wide/high16 v2, 0x403e000000000000L    # 30.0

    cmpl-double v4, v0, v2

    if-ltz v4, :cond_15

    iget-wide v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->wh:D

    const-wide v2, 0x40b3880000000000L    # 5000.0

    cmpl-double v4, v0, v2

    if-ltz v4, :cond_15

    const/4 v0, 0x1

    goto :goto_16

    :cond_15
    const/4 v0, 0x0

    :goto_16
    return v0
.end method

.method scale()D
    .registers 3

    .line 38
    invoke-virtual {p0}, Lorg/egmp/carplay/ev/app/Calibration;->ready()Z

    move-result v0

    if-eqz v0, :cond_b

    invoke-virtual {p0}, Lorg/egmp/carplay/ev/app/Calibration;->target()D

    move-result-wide v0

    goto :goto_d

    :cond_b
    const-wide/high16 v0, 0x3ff0000000000000L    # 1.0

    :goto_d
    return-wide v0
.end method

.method target()D
    .registers 6

    .line 34
    iget-wide v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->km:D

    const-wide/16 v2, 0x0

    cmpg-double v4, v0, v2

    if-gtz v4, :cond_b

    const-wide/high16 v0, 0x3ff0000000000000L    # 1.0

    return-wide v0

    .line 35
    :cond_b
    iget-wide v2, p0, Lorg/egmp/carplay/ev/app/Calibration;->wh:D

    div-double/2addr v2, v0

    iget-wide v0, p0, Lorg/egmp/carplay/ev/app/Calibration;->baselineWhKm:D

    div-double/2addr v2, v0

    .line 36
    const-wide v0, 0x3ff599999999999aL    # 1.35

    invoke-static {v0, v1, v2, v3}, Ljava/lang/Math;->min(DD)D

    move-result-wide v0

    const-wide/high16 v2, 0x3fe8000000000000L    # 0.75

    invoke-static {v2, v3, v0, v1}, Ljava/lang/Math;->max(DD)D

    move-result-wide v0

    return-wide v0
.end method
