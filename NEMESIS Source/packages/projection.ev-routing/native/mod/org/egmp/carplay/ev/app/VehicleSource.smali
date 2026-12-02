.class public final Lorg/egmp/carplay/ev/app/VehicleSource;
.super Ljava/lang/Object;
.source "VehicleSource.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;
    }
.end annotation


# instance fields
.field public final acW:I

.field private adapter:Ljava/lang/Object;

.field public final appliedScale:D

.field private auxiliaryHeldNs:J

.field private binder:Ljava/lang/Object;

.field private final calibration:Lorg/egmp/carplay/ev/app/Calibration;

.field private final charging:Ljava/lang/String;

.field private final consumption:Ljava/lang/String;

.field public final dcW:I

.field public final displayName:Ljava/lang/String;

.field private lastAuxiliary:Ljava/lang/Integer;

.field private final maxWh:I

.field private final minWh:I

.field private final service:Ljava/lang/Object;


# direct methods
.method public constructor <init>(Ljava/lang/Object;Ljava/lang/String;)V
    .registers 14
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 26
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 27
    iput-object p1, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->service:Ljava/lang/Object;

    new-instance v0, Lorg/json/JSONObject;

    invoke-direct {v0, p2}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 28
    const-string p2, "schema_version"

    invoke-virtual {v0, p2}, Lorg/json/JSONObject;->getInt(Ljava/lang/String;)I

    move-result p2

    const/4 v1, 0x1

    if-ne p2, v1, :cond_1d6

    .line 29
    const-string p2, "vehicle"

    invoke-virtual {v0, p2}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p2

    const-string v2, "display_name"

    invoke-virtual {p2, v2}, Lorg/json/JSONObject;->getString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p2

    iput-object p2, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->displayName:Ljava/lang/String;

    .line 30
    invoke-virtual {p2}, Ljava/lang/String;->length()I

    move-result v2

    if-eqz v2, :cond_1ce

    invoke-virtual {p2}, Ljava/lang/String;->length()I

    move-result v2

    const/16 v3, 0x50

    if-gt v2, v3, :cond_1ce

    const/4 v2, 0x0

    invoke-virtual {p2, v2}, Ljava/lang/String;->indexOf(I)I

    move-result p2

    if-gez p2, :cond_1ce

    .line 31
    const-string p2, "connectors"

    invoke-virtual {v0, p2}, Lorg/json/JSONObject;->getJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v3

    .line 32
    invoke-virtual {v3}, Lorg/json/JSONArray;->length()I

    move-result v4

    const/4 v5, 0x2

    if-ne v4, v5, :cond_1c8

    .line 33
    const/4 p2, 0x0

    const/4 v4, 0x0

    const/4 v6, 0x0

    :goto_46
    if-ge p2, v5, :cond_89

    invoke-virtual {v3, p2}, Lorg/json/JSONArray;->getJSONObject(I)Lorg/json/JSONObject;

    move-result-object v7

    const-string v8, "maximum_power_w"

    invoke-virtual {v7, v8}, Lorg/json/JSONObject;->getInt(Ljava/lang/String;)I

    move-result v8

    const-string v9, "type"

    invoke-virtual {v7, v9}, Lorg/json/JSONObject;->getString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v7

    .line 34
    if-lt v8, v1, :cond_81

    const v9, 0xf4240

    if-gt v8, v9, :cond_81

    .line 35
    const-string v9, "ccs1"

    invoke-virtual {v7, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-eqz v9, :cond_6b

    if-nez v4, :cond_6b

    move v4, v8

    goto :goto_76

    :cond_6b
    const-string v9, "j1772"

    invoke-virtual {v7, v9}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_79

    if-nez v6, :cond_79

    move v6, v8

    .line 33
    :goto_76
    add-int/lit8 p2, p2, 0x1

    goto :goto_46

    .line 35
    :cond_79
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "connector type"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 34
    :cond_81
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "connector power"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 36
    :cond_89
    iput v4, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->dcW:I

    iput v6, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->acW:I

    .line 37
    const-string p2, "battery"

    invoke-virtual {v0, p2}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p2

    const-string v1, "minimum_energy_wh"

    invoke-virtual {p2, v1}, Lorg/json/JSONObject;->getInt(Ljava/lang/String;)I

    move-result v1

    iput v1, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->minWh:I

    const-string v3, "maximum_energy_wh"

    invoke-virtual {p2, v3}, Lorg/json/JSONObject;->getInt(Ljava/lang/String;)I

    move-result p2

    iput p2, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->maxWh:I

    .line 39
    if-nez v1, :cond_1c0

    const v1, 0x12e58

    if-eq p2, v1, :cond_af

    const v1, 0x12110

    if-ne p2, v1, :cond_1c0

    .line 40
    :cond_af
    const-string p2, "charging_contract"

    invoke-virtual {v0, p2}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p2

    const-string v1, "consumption_contract"

    invoke-virtual {v0, v1}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v0

    .line 41
    const-string v1, "model_id"

    invoke-virtual {p2, v1}, Lorg/json/JSONObject;->getInt(Ljava/lang/String;)I

    move-result v3

    const v4, 0xc0000a

    if-ne v3, v4, :cond_1b8

    invoke-virtual {v0, v1}, Lorg/json/JSONObject;->getInt(Ljava/lang/String;)I

    move-result v1

    const v3, 0xc00009

    if-ne v1, v3, :cond_1b8

    .line 42
    const-string v1, "vehicle_parameters"

    invoke-virtual {p2, v1}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v3

    invoke-virtual {v0, v1}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v4

    .line 43
    const-string v5, "vehicle_energy_axis_wh"

    invoke-virtual {v3, v5}, Lorg/json/JSONObject;->getJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v5

    invoke-virtual {v5}, Lorg/json/JSONArray;->length()I

    move-result v5

    const/16 v6, 0xb

    if-ne v5, v6, :cond_1b0

    const-string v5, "vehicle_charge_axis_w"

    invoke-virtual {v3, v5}, Lorg/json/JSONObject;->getJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v5

    invoke-virtual {v5}, Lorg/json/JSONArray;->length()I

    move-result v5

    if-ne v5, v6, :cond_1b0

    const-string v5, "energy_w_per_h"

    invoke-virtual {v3, v5}, Lorg/json/JSONObject;->getJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v3

    invoke-virtual {v3}, Lorg/json/JSONArray;->length()I

    move-result v3

    const/16 v5, 0x15

    if-ne v3, v5, :cond_1b0

    const-string v3, "vehicle_consumption_values_wh_per_m"

    invoke-virtual {v4, v3}, Lorg/json/JSONObject;->getJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v5

    invoke-virtual {v5}, Lorg/json/JSONArray;->length()I

    move-result v5

    const/16 v6, 0xa

    if-ne v5, v6, :cond_1b0

    .line 44
    invoke-virtual {v4, v3}, Lorg/json/JSONObject;->getJSONArray(Ljava/lang/String;)Lorg/json/JSONArray;

    move-result-object v3

    .line 45
    const-wide/16 v4, 0x0

    move-wide v7, v4

    const/4 v6, 0x0

    :goto_117
    invoke-virtual {v3}, Lorg/json/JSONArray;->length()I

    move-result v9

    if-ge v6, v9, :cond_125

    invoke-virtual {v3, v6}, Lorg/json/JSONArray;->getDouble(I)D

    move-result-wide v9

    add-double/2addr v7, v9

    add-int/lit8 v6, v6, 0x1

    goto :goto_117

    .line 46
    :cond_125
    invoke-static {p1}, Lorg/egmp/carplay/ev/app/VehicleSource;->calibrationFile(Ljava/lang/Object;)Ljava/io/File;

    move-result-object p1

    invoke-virtual {v3}, Lorg/json/JSONArray;->length()I

    move-result v6

    int-to-double v9, v6

    invoke-static {v9, v10}, Ljava/lang/Double;->isNaN(D)Z

    div-double/2addr v7, v9

    const-wide v9, 0x408f400000000000L    # 1000.0

    mul-double v7, v7, v9

    iget v6, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->maxWh:I

    int-to-double v9, v6

    invoke-static {p1, v7, v8, v9, v10}, Lorg/egmp/carplay/ev/app/Calibration;->load(Ljava/io/File;DD)Lorg/egmp/carplay/ev/app/Calibration;

    move-result-object p1

    iput-object p1, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->calibration:Lorg/egmp/carplay/ev/app/Calibration;

    .line 47
    invoke-virtual {p1}, Lorg/egmp/carplay/ev/app/Calibration;->scale()D

    move-result-wide v6

    iput-wide v6, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->appliedScale:D

    .line 48
    const-wide/high16 v8, 0x3ff0000000000000L    # 1.0

    cmpl-double p1, v6, v8

    if-eqz p1, :cond_172

    :goto_14e
    invoke-virtual {v3}, Lorg/json/JSONArray;->length()I

    move-result p1

    if-ge v2, p1, :cond_172

    invoke-virtual {v3, v2}, Lorg/json/JSONArray;->getDouble(I)D

    move-result-wide v6

    iget-wide v8, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->appliedScale:D

    mul-double v6, v6, v8

    const-wide v8, 0x40f86a0000000000L    # 100000.0

    mul-double v6, v6, v8

    invoke-static {v6, v7}, Ljava/lang/Math;->round(D)J

    move-result-wide v6

    long-to-double v6, v6

    invoke-static {v6, v7}, Ljava/lang/Double;->isNaN(D)Z

    div-double/2addr v6, v8

    invoke-virtual {v3, v2, v6, v7}, Lorg/json/JSONArray;->put(ID)Lorg/json/JSONArray;

    add-int/lit8 v2, v2, 0x1

    goto :goto_14e

    .line 49
    :cond_172
    invoke-virtual {p2}, Lorg/json/JSONObject;->toString()Ljava/lang/String;

    move-result-object p1

    iput-object p1, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->charging:Ljava/lang/String;

    invoke-virtual {v0}, Lorg/json/JSONObject;->toString()Ljava/lang/String;

    move-result-object p2

    iput-object p2, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->consumption:Ljava/lang/String;

    .line 50
    invoke-static {p1}, Lorg/egmp/carplay/ev/app/VehicleSource;->bounded(Ljava/lang/String;)[B

    invoke-static {p2}, Lorg/egmp/carplay/ev/app/VehicleSource;->bounded(Ljava/lang/String;)[B

    .line 51
    invoke-virtual {v0, v1}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object p1

    const-string p2, "vehicle_auxiliary_power_w"

    invoke-virtual {p1, p2}, Lorg/json/JSONObject;->getDouble(Ljava/lang/String;)D

    move-result-wide p1

    .line 52
    invoke-static {p1, p2}, Ljava/lang/Double;->isNaN(D)Z

    move-result v0

    if-nez v0, :cond_1a8

    invoke-static {p1, p2}, Ljava/lang/Double;->isInfinite(D)Z

    move-result v0

    if-nez v0, :cond_1a8

    cmpg-double v0, p1, v4

    if-ltz v0, :cond_1a8

    const-wide v0, 0x40dd4c0000000000L    # 30000.0

    cmpl-double v2, p1, v0

    if-gtz v2, :cond_1a8

    .line 53
    return-void

    .line 52
    :cond_1a8
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "auxiliary default"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 43
    :cond_1b0
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "contract shape"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 41
    :cond_1b8
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "contract roles"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 39
    :cond_1c0
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "unsupported capacity"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 32
    :cond_1c8
    new-instance p1, Ljava/lang/IllegalArgumentException;

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 30
    :cond_1ce
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "display name"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 28
    :cond_1d6
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "profile schema"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    goto :goto_1df

    :goto_1de
    throw p1

    :goto_1df
    goto :goto_1de
.end method

.method static auxiliary(IIII)I
    .registers 5

    .line 82
    if-ltz p0, :cond_2d

    const v0, 0xffff

    if-ge p0, v0, :cond_2d

    if-ltz p1, :cond_2d

    const/16 v0, 0xff

    if-ge p1, v0, :cond_2d

    if-ltz p2, :cond_2d

    if-ge p2, v0, :cond_2d

    if-ltz p3, :cond_2d

    if-ge p3, v0, :cond_2d

    .line 83
    mul-int/lit8 p0, p0, 0x14

    mul-int/lit8 p1, p1, 0xa

    add-int/2addr p0, p1

    mul-int/lit8 p2, p2, 0x14

    add-int/2addr p0, p2

    mul-int/lit8 p3, p3, 0x64

    add-int/2addr p0, p3

    const/16 p1, 0x7530

    if-gt p0, p1, :cond_25

    return p0

    :cond_25
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "auxiliary watts"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 82
    :cond_2d
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "auxiliary raw"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method private static bounded(Ljava/lang/String;)[B
    .registers 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 67
    const-string v0, "UTF-8"

    invoke-virtual {p0, v0}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object v0

    array-length v1, v0

    if-eqz v1, :cond_16

    array-length v1, v0

    const/16 v2, 0x2000

    if-ge v1, v2, :cond_16

    const/4 v1, 0x0

    invoke-virtual {p0, v1}, Ljava/lang/String;->indexOf(I)I

    move-result p0

    if-gez p0, :cond_16

    return-object v0

    :cond_16
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string v0, "contract length/NUL"

    invoke-direct {p0, v0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method static calibrationFile(Ljava/lang/Object;)Ljava/io/File;
    .registers 6

    .line 56
    :try_start_0
    new-instance v0, Ljava/io/File;

    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v1

    const-string v2, "getFilesDir"

    const/4 v3, 0x0

    new-array v4, v3, [Ljava/lang/Class;

    invoke-virtual {v1, v2, v4}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    new-array v2, v3, [Ljava/lang/Object;

    invoke-virtual {v1, p0, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/io/File;

    const-string v1, "carplay-ev-calibration.json"

    invoke-direct {v0, p0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
    :try_end_1c
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_1c} :catch_1d

    return-object v0

    .line 57
    :catch_1d
    move-exception p0

    const/4 p0, 0x0

    return-object p0
.end method

.method static encode(IILjava/lang/String;Ljava/lang/String;Ljava/lang/Double;Ljava/lang/Integer;Ljava/lang/Integer;Z)Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;
    .registers 25
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 127
    move/from16 v0, p1

    const/16 v1, 0x9

    new-array v1, v1, [I

    const/4 v2, 0x0

    aput p0, v1, v2

    const/4 v3, 0x1

    aput v0, v1, v3

    const/4 v4, 0x2

    aput v2, v1, v4

    const/4 v5, 0x3

    aput v2, v1, v5

    const/4 v6, 0x4

    aput v2, v1, v6

    const/4 v7, 0x5

    aput v2, v1, v7

    const/4 v8, 0x6

    aput v2, v1, v8

    const/4 v9, 0x7

    aput v2, v1, v9

    const/16 v10, 0x8

    aput v2, v1, v10

    .line 128
    if-eqz p4, :cond_a5

    if-eqz p5, :cond_a5

    .line 129
    invoke-virtual/range {p4 .. p4}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v11

    invoke-virtual/range {p5 .. p5}, Ljava/lang/Integer;->intValue()I

    move-result v13

    .line 130
    invoke-static {v11, v12}, Ljava/lang/Double;->isNaN(D)Z

    move-result v14

    if-nez v14, :cond_9d

    invoke-static {v11, v12}, Ljava/lang/Double;->isInfinite(D)Z

    move-result v14

    if-nez v14, :cond_9d

    const-wide/16 v14, 0x0

    cmpg-double v16, v11, v14

    if-ltz v16, :cond_9d

    const-wide/high16 v14, 0x4059000000000000L    # 100.0

    cmpl-double v16, v11, v14

    if-gtz v16, :cond_9d

    if-ltz v13, :cond_9d

    const/16 v14, 0x7d0

    if-ge v13, v14, :cond_9d

    .line 131
    const-wide v14, 0x408f400000000000L    # 1000.0

    mul-double v11, v11, v14

    invoke-static {v11, v12}, Ljava/lang/Math;->round(D)J

    move-result-wide v11

    long-to-int v12, v11

    int-to-long v14, v0

    int-to-long v10, v12

    mul-long v14, v14, v10

    const-wide/32 v10, 0xc350

    add-long/2addr v14, v10

    const-wide/32 v10, 0x186a0

    div-long/2addr v14, v10

    long-to-int v0, v14

    aput v0, v1, v4

    aput v12, v1, v5

    aput v13, v1, v6

    const/16 v0, 0x4e20

    if-gt v12, v0, :cond_70

    const/4 v2, 0x1

    :cond_70
    aput v2, v1, v7

    aput v3, v1, v9

    .line 132
    if-lez v12, :cond_a5

    int-to-double v4, v13

    const-wide v6, 0x40f86a0000000000L    # 100000.0

    invoke-static {v4, v5}, Ljava/lang/Double;->isNaN(D)Z

    mul-double v4, v4, v6

    int-to-double v6, v12

    invoke-static {v6, v7}, Ljava/lang/Double;->isNaN(D)Z

    div-double/2addr v4, v6

    invoke-static {v4, v5}, Ljava/lang/Math;->round(D)J

    move-result-wide v4

    int-to-long v6, v13

    cmp-long v0, v4, v6

    if-ltz v0, :cond_a5

    const-wide/16 v6, 0x7d0

    cmp-long v0, v4, v6

    if-gez v0, :cond_a5

    long-to-int v0, v4

    aput v0, v1, v8

    const/16 v0, 0x8

    aput v3, v1, v0

    goto :goto_a5

    .line 130
    :cond_9d
    new-instance v0, Ljava/lang/IllegalArgumentException;

    const-string v1, "sample"

    invoke-direct {v0, v1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw v0

    .line 134
    :cond_a5
    :goto_a5
    new-instance v0, Lorg/json/JSONObject;

    move-object/from16 v2, p3

    invoke-direct {v0, v2}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    .line 135
    const-string v2, "vehicle_auxiliary_power_w"

    const-string v3, "vehicle_parameters"

    if-eqz p6, :cond_d4

    invoke-virtual/range {p6 .. p6}, Ljava/lang/Integer;->intValue()I

    move-result v4

    if-ltz v4, :cond_cc

    invoke-virtual/range {p6 .. p6}, Ljava/lang/Integer;->intValue()I

    move-result v4

    const/16 v5, 0x7530

    if-gt v4, v5, :cond_cc

    invoke-virtual {v0, v3}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v4

    invoke-virtual/range {p6 .. p6}, Ljava/lang/Integer;->doubleValue()D

    move-result-wide v5

    invoke-virtual {v4, v2, v5, v6}, Lorg/json/JSONObject;->put(Ljava/lang/String;D)Lorg/json/JSONObject;

    goto :goto_d4

    :cond_cc
    new-instance v0, Ljava/lang/IllegalArgumentException;

    const-string v1, "auxiliary watts"

    invoke-direct {v0, v1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw v0

    .line 136
    :cond_d4
    :goto_d4
    new-instance v4, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;

    invoke-static/range {p2 .. p2}, Lorg/egmp/carplay/ev/app/VehicleSource;->bounded(Ljava/lang/String;)[B

    move-result-object v5

    invoke-virtual {v0}, Lorg/json/JSONObject;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-static {v6}, Lorg/egmp/carplay/ev/app/VehicleSource;->bounded(Ljava/lang/String;)[B

    move-result-object v6

    if-nez p6, :cond_e7

    const-string v7, "profile_default"

    goto :goto_ee

    :cond_e7
    if-eqz p7, :cond_ec

    const-string v7, "live"

    goto :goto_ee

    :cond_ec
    const-string v7, "last_known"

    :goto_ee
    invoke-virtual {v0, v3}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v0

    invoke-virtual {v0, v2}, Lorg/json/JSONObject;->getDouble(Ljava/lang/String;)D

    move-result-wide v2

    move-object/from16 p0, v4

    move-object/from16 p1, v1

    move-object/from16 p2, v5

    move-object/from16 p3, v6

    move-object/from16 p4, v7

    move-wide/from16 p5, v2

    invoke-direct/range {p0 .. p6}, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;-><init>([I[B[BLjava/lang/String;D)V

    return-object v4
.end method

.method static fresh(JJ)Z
    .registers 7

    .line 125
    sub-long/2addr p2, p0

    const-wide/16 v0, 0x0

    cmp-long v2, p0, v0

    if-eqz v2, :cond_16

    cmp-long p0, p2, v0

    if-ltz p0, :cond_16

    const-wide p0, 0x37e11d600L

    cmp-long v0, p2, p0

    if-gtz v0, :cond_16

    const/4 p0, 0x1

    goto :goto_17

    :cond_16
    const/4 p0, 0x0

    :goto_17
    return p0
.end method

.method private hev(ILjava/lang/Integer;)I
    .registers 16
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 70
    const-string v0, "recycle"

    const-string v1, "android.os.Parcel"

    invoke-static {v1}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v1

    const-string v2, "android.os.IBinder"

    invoke-static {v2}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v2

    .line 71
    iget-object v3, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->binder:Ljava/lang/Object;

    const/4 v4, 0x0

    const/4 v5, 0x1

    const/4 v6, 0x0

    if-nez v3, :cond_33

    const-string v3, "android.os.ServiceManager"

    invoke-static {v3}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v3

    new-array v7, v5, [Ljava/lang/Class;

    const-class v8, Ljava/lang/String;

    aput-object v8, v7, v6

    const-string v8, "getService"

    invoke-virtual {v3, v8, v7}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v3

    new-array v7, v5, [Ljava/lang/Object;

    const-string v8, "com.hkmc.micom.hev"

    aput-object v8, v7, v6

    invoke-virtual {v3, v4, v7}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    iput-object v3, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->binder:Ljava/lang/Object;

    .line 72
    :cond_33
    iget-object v3, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->binder:Ljava/lang/Object;

    if-eqz v3, :cond_10a

    .line 73
    new-array v3, v6, [Ljava/lang/Class;

    const-string v7, "obtain"

    invoke-virtual {v1, v7, v3}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v3

    new-array v8, v6, [Ljava/lang/Object;

    invoke-virtual {v3, v4, v8}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    new-array v8, v6, [Ljava/lang/Class;

    invoke-virtual {v1, v7, v8}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v7

    new-array v8, v6, [Ljava/lang/Object;

    invoke-virtual {v7, v4, v8}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    .line 75
    :try_start_51
    const-string v7, "writeInterfaceToken"

    new-array v8, v5, [Ljava/lang/Class;

    const-class v9, Ljava/lang/String;

    aput-object v9, v8, v6

    invoke-virtual {v1, v7, v8}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v7

    new-array v8, v5, [Ljava/lang/Object;

    const-string v9, "com.hkmc.hev.IHEVService"

    aput-object v9, v8, v6

    invoke-virtual {v7, v3, v8}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 76
    if-eqz p2, :cond_7b

    const-string v7, "writeInt"

    new-array v8, v5, [Ljava/lang/Class;

    sget-object v9, Ljava/lang/Integer;->TYPE:Ljava/lang/Class;

    aput-object v9, v8, v6

    invoke-virtual {v1, v7, v8}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v7

    new-array v8, v5, [Ljava/lang/Object;

    aput-object p2, v8, v6

    invoke-virtual {v7, v3, v8}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 77
    :cond_7b
    sget-object p2, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    const-string v7, "transact"

    const/4 v8, 0x4

    new-array v9, v8, [Ljava/lang/Class;

    sget-object v10, Ljava/lang/Integer;->TYPE:Ljava/lang/Class;

    aput-object v10, v9, v6

    aput-object v1, v9, v5

    const/4 v10, 0x2

    aput-object v1, v9, v10

    sget-object v11, Ljava/lang/Integer;->TYPE:Ljava/lang/Class;

    const/4 v12, 0x3

    aput-object v11, v9, v12

    invoke-virtual {v2, v7, v9}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v2

    iget-object v7, p0, Lorg/egmp/carplay/ev/app/VehicleSource;->binder:Ljava/lang/Object;

    new-array v8, v8, [Ljava/lang/Object;

    invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p1

    aput-object p1, v8, v6

    aput-object v3, v8, v5

    aput-object v4, v8, v10

    invoke-static {v6}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p1

    aput-object p1, v8, v12

    invoke-virtual {v2, v7, v8}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_ea

    .line 78
    const-string p1, "readException"

    new-array p2, v6, [Ljava/lang/Class;

    invoke-virtual {v1, p1, p2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p1

    new-array p2, v6, [Ljava/lang/Object;

    invoke-virtual {p1, v4, p2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    const-string p1, "readInt"

    new-array p2, v6, [Ljava/lang/Class;

    invoke-virtual {v1, p1, p2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p1

    new-array p2, v6, [Ljava/lang/Object;

    invoke-virtual {p1, v4, p2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/Integer;

    invoke-virtual {p1}, Ljava/lang/Integer;->intValue()I

    move-result p1
    :try_end_d3
    .catchall {:try_start_51 .. :try_end_d3} :catchall_f2

    .line 79
    new-array p2, v6, [Ljava/lang/Class;

    invoke-virtual {v1, v0, p2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p2

    new-array v2, v6, [Ljava/lang/Object;

    invoke-virtual {p2, v3, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    new-array p2, v6, [Ljava/lang/Class;

    invoke-virtual {v1, v0, p2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p2

    new-array v0, v6, [Ljava/lang/Object;

    invoke-virtual {p2, v4, v0}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    .line 78
    return p1

    .line 77
    :cond_ea
    :try_start_ea
    new-instance p1, Ljava/io/IOException;

    const-string p2, "HEV refused"

    invoke-direct {p1, p2}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p1
    :try_end_f2
    .catchall {:try_start_ea .. :try_end_f2} :catchall_f2

    .line 79
    :catchall_f2
    move-exception p1

    new-array p2, v6, [Ljava/lang/Class;

    invoke-virtual {v1, v0, p2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p2

    new-array v2, v6, [Ljava/lang/Object;

    invoke-virtual {p2, v3, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    new-array p2, v6, [Ljava/lang/Class;

    invoke-virtual {v1, v0, p2}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object p2

    new-array v0, v6, [Ljava/lang/Object;

    invoke-virtual {p2, v4, v0}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    throw p1

    .line 72
    :cond_10a
    new-instance p1, Ljava/io/IOException;

    const-string p2, "HEV unavailable"

    invoke-direct {p1, p2}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method static holdAuxiliary(Ljava/lang/Integer;JIJ)Ljava/lang/Integer;
    .registers 8

    .line 120
    add-int/lit8 p3, p3, 0x32

    div-int/lit8 p3, p3, 0x64

    mul-int/lit8 p3, p3, 0x64

    .line 121
    if-nez p0, :cond_d

    invoke-static {p3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p0

    return-object p0

    .line 122
    :cond_d
    invoke-virtual {p0}, Ljava/lang/Integer;->intValue()I

    move-result v0

    sub-int v0, p3, v0

    invoke-static {v0}, Ljava/lang/Math;->abs(I)I

    move-result v0

    const/16 v1, 0x12c

    if-lt v0, v1, :cond_2a

    sub-long/2addr p4, p1

    const-wide p1, 0x45d964b800L

    cmp-long v0, p4, p1

    if-ltz v0, :cond_2a

    invoke-static {p3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p0

    return-object p0

    .line 123
    :cond_2a
    return-object p0
.end method

.method public static readFile(Ljava/lang/String;)Ljava/lang/String;
    .registers 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 60
    new-instance v0, Ljava/io/FileInputStream;

    invoke-direct {v0, p0}, Ljava/io/FileInputStream;-><init>(Ljava/lang/String;)V

    .line 61
    :try_start_5
    new-instance p0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {p0}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/16 v1, 0x1000

    new-array v1, v1, [B

    .line 62
    :goto_e
    invoke-virtual {v0, v1}, Ljava/io/InputStream;->read([B)I

    move-result v2

    const/4 v3, -0x1

    if-eq v2, v3, :cond_2c

    invoke-virtual {p0}, Ljava/io/ByteArrayOutputStream;->size()I

    move-result v3

    add-int/2addr v3, v2

    const v4, 0x8000

    if-gt v3, v4, :cond_24

    const/4 v3, 0x0

    invoke-virtual {p0, v1, v3, v2}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_e

    :cond_24
    new-instance p0, Ljava/io/IOException;

    const-string v1, "file too large"

    invoke-direct {p0, v1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 63
    :cond_2c
    new-instance v1, Ljava/lang/String;

    invoke-virtual {p0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p0

    const-string v2, "UTF-8"

    invoke-direct {v1, p0, v2}, Ljava/lang/String;-><init>([BLjava/lang/String;)V
    :try_end_37
    .catchall {:try_start_5 .. :try_end_37} :catchall_3b

    .line 64
    invoke-virtual {v0}, Ljava/io/InputStream;->close()V

    .line 63
    return-object v1

    .line 64
    :catchall_3b
    move-exception p0

    invoke-virtual {v0}, Ljava/io/InputStream;->close()V

    goto :goto_41

    :goto_40
    throw p0

    :goto_41
    goto :goto_40
.end method


# virtual methods
.method public declared-synchronized poll()Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;
    .registers 27
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    move-object/from16 v1, p0

    monitor-enter p0

    .line 86
    nop

    .line 88
    const/4 v2, 0x2

    const/4 v3, 0x1

    const/4 v4, 0x0

    const/4 v5, 0x0

    :try_start_8
    iget-object v0, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;

    if-nez v0, :cond_68

    .line 89
    iget-object v0, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->service:Ljava/lang/Object;

    invoke-virtual {v0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v0

    const-string v6, "getClassLoader"

    new-array v7, v5, [Ljava/lang/Class;

    invoke-virtual {v0, v6, v7}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    iget-object v6, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->service:Ljava/lang/Object;

    new-array v7, v5, [Ljava/lang/Object;

    invoke-virtual {v0, v6, v7}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/ClassLoader;

    .line 90
    const-string v6, "dalvik.system.PathClassLoader"

    invoke-static {v6}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v6

    new-array v7, v2, [Ljava/lang/Class;

    const-class v8, Ljava/lang/String;

    aput-object v8, v7, v5

    const-class v8, Ljava/lang/ClassLoader;

    aput-object v8, v7, v3

    invoke-virtual {v6, v7}, Ljava/lang/Class;->getConstructor([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;

    move-result-object v6

    new-array v7, v2, [Ljava/lang/Object;

    const-string v8, "/system/framework/com.hkmc.ext.hcan.jar"

    aput-object v8, v7, v5

    aput-object v0, v7, v3

    invoke-virtual {v6, v7}, Ljava/lang/reflect/Constructor;->newInstance([Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/ClassLoader;

    .line 91
    const-string v6, "com.hkmc.telematics.hscan.tm_interface.TM_HSCANAdapter"

    invoke-virtual {v0, v6}, Ljava/lang/ClassLoader;->loadClass(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v0

    .line 92
    const-string v6, "getDefaultAdapter"

    new-array v7, v3, [Ljava/lang/Class;

    const-string v8, "android.content.Context"

    invoke-static {v8}, Ljava/lang/Class;->forName(Ljava/lang/String;)Ljava/lang/Class;

    move-result-object v8

    aput-object v8, v7, v5

    invoke-virtual {v0, v6, v7}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    new-array v6, v3, [Ljava/lang/Object;

    iget-object v7, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->service:Ljava/lang/Object;

    aput-object v7, v6, v5

    invoke-virtual {v0, v4, v6}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    iput-object v0, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;

    .line 94
    :cond_68
    iget-object v0, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;

    invoke-virtual {v0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v0

    const-string v6, "remainBatteryPercentage"

    new-array v7, v5, [Ljava/lang/Class;

    invoke-virtual {v0, v6, v7}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    iget-object v6, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;

    new-array v7, v5, [Ljava/lang/Object;

    invoke-virtual {v0, v6, v7}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    .line 95
    iget-object v6, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;

    invoke-virtual {v6}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v6

    const-string v7, "ableDriveDistance"

    new-array v8, v3, [Ljava/lang/Class;

    sget-object v9, Ljava/lang/Byte;->TYPE:Ljava/lang/Class;

    aput-object v9, v8, v5

    invoke-virtual {v6, v7, v8}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v6

    iget-object v7, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;

    new-array v8, v3, [Ljava/lang/Object;

    invoke-static {v5}, Ljava/lang/Byte;->valueOf(B)Ljava/lang/Byte;

    move-result-object v9

    aput-object v9, v8, v5

    invoke-virtual {v6, v7, v8}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    .line 96
    instance-of v7, v0, Ljava/lang/Number;

    if-eqz v7, :cond_128

    instance-of v7, v6, Ljava/lang/Integer;

    if-eqz v7, :cond_128

    .line 97
    check-cast v0, Ljava/lang/Number;

    invoke-virtual {v0}, Ljava/lang/Number;->doubleValue()D

    move-result-wide v7

    check-cast v6, Ljava/lang/Integer;

    invoke-virtual {v6}, Ljava/lang/Integer;->intValue()I

    move-result v0

    .line 98
    invoke-static {v7, v8}, Ljava/lang/Double;->isNaN(D)Z

    move-result v6

    if-nez v6, :cond_120

    invoke-static {v7, v8}, Ljava/lang/Double;->isInfinite(D)Z

    move-result v6

    if-nez v6, :cond_120

    const-wide/16 v9, 0x0

    cmpg-double v6, v7, v9

    if-ltz v6, :cond_120

    const-wide/high16 v11, 0x4059000000000000L    # 100.0

    cmpl-double v6, v7, v11

    if-gtz v6, :cond_120

    if-ltz v0, :cond_120

    const/16 v6, 0x7d0

    if-ge v0, v6, :cond_120

    .line 99
    invoke-static {v7, v8}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v6
    :try_end_d4
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_d4} :catch_133
    .catchall {:try_start_8 .. :try_end_d4} :catchall_130

    :try_start_d4
    invoke-static {v0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v7
    :try_end_d8
    .catch Ljava/lang/Exception; {:try_start_d4 .. :try_end_d8} :catch_11d
    .catchall {:try_start_d4 .. :try_end_d8} :catchall_130

    :try_start_d8
    invoke-static {}, Ljava/lang/System;->nanoTime()J

    move-result-wide v11
    :try_end_dc
    .catch Ljava/lang/Exception; {:try_start_d8 .. :try_end_dc} :catch_11b
    .catchall {:try_start_d8 .. :try_end_dc} :catchall_130

    .line 101
    :try_start_dc
    iget-object v0, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;

    invoke-virtual {v0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v0

    const-string v8, "getOdometer"

    new-array v13, v3, [Ljava/lang/Class;

    sget-object v14, Ljava/lang/Byte;->TYPE:Ljava/lang/Class;

    aput-object v14, v13, v5

    invoke-virtual {v0, v8, v13}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v0

    iget-object v8, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;

    new-array v13, v3, [Ljava/lang/Object;

    invoke-static {v5}, Ljava/lang/Byte;->valueOf(B)Ljava/lang/Byte;

    move-result-object v14

    aput-object v14, v13, v5

    invoke-virtual {v0, v8, v13}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    .line 102
    check-cast v0, Ljava/lang/Number;

    invoke-virtual {v0}, Ljava/lang/Number;->doubleValue()D

    move-result-wide v13

    cmpl-double v0, v13, v9

    if-lez v0, :cond_114

    const-wide v8, 0x413e848000000000L    # 2000000.0

    cmpg-double v0, v13, v8

    if-gez v0, :cond_114

    invoke-static {v13, v14}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v0
    :try_end_113
    .catch Ljava/lang/Exception; {:try_start_dc .. :try_end_113} :catch_116
    .catchall {:try_start_dc .. :try_end_113} :catchall_130

    goto :goto_115

    .line 103
    :cond_114
    move-object v0, v4

    :goto_115
    goto :goto_118

    :catch_116
    move-exception v0

    move-object v0, v4

    .line 104
    :goto_118
    move-object/from16 v17, v0

    goto :goto_13c

    :catch_11b
    move-exception v0

    goto :goto_136

    :catch_11d
    move-exception v0

    move-object v7, v4

    goto :goto_136

    .line 98
    :cond_120
    :try_start_120
    new-instance v0, Ljava/io/IOException;

    const-string v6, "HSCAN bounds"

    invoke-direct {v0, v6}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw v0

    .line 96
    :cond_128
    new-instance v0, Ljava/io/IOException;

    const-string v6, "HSCAN types"

    invoke-direct {v0, v6}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_130
    .catch Ljava/lang/Exception; {:try_start_120 .. :try_end_130} :catch_133
    .catchall {:try_start_120 .. :try_end_130} :catchall_130

    .line 85
    :catchall_130
    move-exception v0

    goto/16 :goto_202

    .line 104
    :catch_133
    move-exception v0

    move-object v6, v4

    move-object v7, v6

    :goto_136
    :try_start_136
    iput-object v4, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->adapter:Ljava/lang/Object;
    :try_end_138
    .catchall {:try_start_136 .. :try_end_138} :catchall_130

    const-wide/16 v11, 0x0

    move-object/from16 v17, v4

    .line 106
    :goto_13c
    const/16 v0, 0x1b

    const/4 v8, -0x1

    :try_start_13f
    invoke-direct {v1, v0, v4}, Lorg/egmp/carplay/ev/app/VehicleSource;->hev(ILjava/lang/Integer;)I

    move-result v0

    if-ne v0, v2, :cond_196

    .line 107
    const/16 v0, 0x4f

    invoke-static {v0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v0

    const/4 v2, 0x3

    invoke-direct {v1, v2, v0}, Lorg/egmp/carplay/ev/app/VehicleSource;->hev(ILjava/lang/Integer;)I

    move-result v0

    const/16 v9, 0x24

    invoke-static {v9}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v9

    invoke-direct {v1, v2, v9}, Lorg/egmp/carplay/ev/app/VehicleSource;->hev(ILjava/lang/Integer;)I

    move-result v9

    const/16 v10, 0x33

    invoke-static {v10}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v10

    invoke-direct {v1, v2, v10}, Lorg/egmp/carplay/ev/app/VehicleSource;->hev(ILjava/lang/Integer;)I

    move-result v10

    const/16 v13, 0x43

    invoke-static {v13}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v13

    invoke-direct {v1, v2, v13}, Lorg/egmp/carplay/ev/app/VehicleSource;->hev(ILjava/lang/Integer;)I

    move-result v2

    invoke-static {v0, v9, v10, v2}, Lorg/egmp/carplay/ev/app/VehicleSource;->auxiliary(IIII)I

    move-result v8

    invoke-static {}, Ljava/lang/System;->nanoTime()J

    move-result-wide v9

    .line 108
    iget-object v0, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->lastAuxiliary:Ljava/lang/Integer;

    iget-wide v13, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->auxiliaryHeldNs:J

    move-object/from16 v18, v0

    move-wide/from16 v19, v13

    move/from16 v21, v8

    move-wide/from16 v22, v9

    invoke-static/range {v18 .. v23}, Lorg/egmp/carplay/ev/app/VehicleSource;->holdAuxiliary(Ljava/lang/Integer;JIJ)Ljava/lang/Integer;

    move-result-object v0

    .line 109
    iget-object v2, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->lastAuxiliary:Ljava/lang/Integer;

    invoke-virtual {v0, v2}, Ljava/lang/Integer;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_192

    iput-object v0, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->lastAuxiliary:Ljava/lang/Integer;

    iput-wide v9, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->auxiliaryHeldNs:J

    .line 110
    :cond_192
    nop

    .line 111
    const/16 v25, 0x1

    goto :goto_1a3

    .line 106
    :cond_196
    new-instance v0, Ljava/io/IOException;

    const-string v2, "CAN generation"

    invoke-direct {v0, v2}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw v0
    :try_end_19e
    .catch Ljava/lang/Exception; {:try_start_13f .. :try_end_19e} :catch_19e
    .catchall {:try_start_13f .. :try_end_19e} :catchall_130

    .line 111
    :catch_19e
    move-exception v0

    :try_start_19f
    iput-object v4, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->binder:Ljava/lang/Object;

    const/16 v25, 0x0

    .line 112
    :goto_1a3
    invoke-static {}, Ljava/lang/System;->nanoTime()J

    move-result-wide v2

    invoke-static {v11, v12, v2, v3}, Lorg/egmp/carplay/ev/app/VehicleSource;->fresh(JJ)Z

    move-result v0

    if-nez v0, :cond_1b2

    move-object/from16 v22, v4

    move-object/from16 v23, v22

    goto :goto_1b6

    :cond_1b2
    move-object/from16 v22, v6

    move-object/from16 v23, v7

    .line 113
    :goto_1b6
    if-ltz v8, :cond_1bc

    int-to-double v2, v8

    :goto_1b9
    move-wide/from16 v18, v2

    goto :goto_1da

    :cond_1bc
    iget-object v0, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->lastAuxiliary:Ljava/lang/Integer;

    if-eqz v0, :cond_1c6

    invoke-virtual {v0}, Ljava/lang/Integer;->intValue()I

    move-result v0

    int-to-double v2, v0

    goto :goto_1b9

    :cond_1c6
    new-instance v0, Lorg/json/JSONObject;

    iget-object v2, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->consumption:Ljava/lang/String;

    invoke-direct {v0, v2}, Lorg/json/JSONObject;-><init>(Ljava/lang/String;)V

    const-string v2, "vehicle_parameters"

    invoke-virtual {v0, v2}, Lorg/json/JSONObject;->getJSONObject(Ljava/lang/String;)Lorg/json/JSONObject;

    move-result-object v0

    const-string v2, "vehicle_auxiliary_power_w"

    invoke-virtual {v0, v2}, Lorg/json/JSONObject;->getDouble(Ljava/lang/String;)D

    move-result-wide v2

    goto :goto_1b9

    .line 114
    :goto_1da
    iget-object v13, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->calibration:Lorg/egmp/carplay/ev/app/Calibration;

    invoke-static {}, Ljava/lang/System;->nanoTime()J

    move-result-wide v14

    move-object/from16 v16, v22

    invoke-virtual/range {v13 .. v19}, Lorg/egmp/carplay/ev/app/Calibration;->observe(JLjava/lang/Double;Ljava/lang/Double;D)Ljava/lang/String;

    move-result-object v0

    .line 115
    iget v2, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->minWh:I

    iget v3, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->maxWh:I

    iget-object v4, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->charging:Ljava/lang/String;

    iget-object v5, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->consumption:Ljava/lang/String;

    iget-object v6, v1, Lorg/egmp/carplay/ev/app/VehicleSource;->lastAuxiliary:Ljava/lang/Integer;

    move/from16 v18, v2

    move/from16 v19, v3

    move-object/from16 v20, v4

    move-object/from16 v21, v5

    move-object/from16 v24, v6

    invoke-static/range {v18 .. v25}, Lorg/egmp/carplay/ev/app/VehicleSource;->encode(IILjava/lang/String;Ljava/lang/String;Ljava/lang/Double;Ljava/lang/Integer;Ljava/lang/Integer;Z)Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;

    move-result-object v2

    iput-object v0, v2, Lorg/egmp/carplay/ev/app/VehicleSource$Snapshot;->note:Ljava/lang/String;
    :try_end_200
    .catchall {:try_start_19f .. :try_end_200} :catchall_130

    monitor-exit p0

    return-object v2

    .line 85
    :goto_202
    monitor-exit p0

    goto :goto_205

    :goto_204
    throw v0

    :goto_205
    goto :goto_204
.end method
