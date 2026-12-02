.class final Lioniq6/cpclimate/ClimateMap;
.super Ljava/lang/Object;
.source "ClimateMap.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/ClimateMap$Reading;,
        Lioniq6/cpclimate/ClimateMap$Command;
    }
.end annotation


# static fields
.field static final AMBIENT:I = 0x4

.field static final AUTO_CLIMATE:J = 0x212L

.field static final BLANK:Ljava/lang/Object;

.field static final CELSIUS:I = 0x1

.field static final COMPRESSOR:J = 0x203L

.field static final DRIVER_ON:J = 0x207L

.field static final DRIVER_SEAT_LEVEL:J = 0x402L

.field static final DRIVER_SEAT_ON:J = 0x403L

.field static final DRIVER_TARGET:J = 0x208L

.field static final DRIVER_VENT_LEVEL:J = 0x412L

.field static final DRIVER_VENT_ON:J = 0x413L

.field static final DRIVER_ZONE_ON:J = 0x234L

.field static final FAHRENHEIT:I = 0x2

.field static final FAN_AUTO:J = 0x20eL

.field static final FAN_LEVEL:J = 0x20dL

.field static final FAN_ON:J = 0x20cL

.field static final FRONT:I = 0x1

.field static final FRONT_DRIVER_C:I = 0x1c

.field static final FRONT_DRIVER_ONLY:I = 0x18

.field static final FRONT_PASSENGER_C:I = 0x1d

.field static final FRONT_PASSENGER_F:I = 0x1f

.field static final FRONT_WINDOW_HEATING:J = 0x21dL

.field static final HI:D = 32.5

.field static final HVAC_ON:J = 0x202L

.field static final LO:D = 16.0

.field static final LOWER_AUTO:J = 0x230L

.field static final LOWER_ON:J = 0x22fL

.field static final MAX_AC:J = 0x204L

.field static final MAX_DEFROST:J = 0x205L

.field static final MAX_F:I = 0x5a

.field static final MIN_F:I = 0x3e

.field static final PASSENGER_ON:J = 0x215L

.field static final PASSENGER_SEAT_LEVEL:J = 0x406L

.field static final PASSENGER_SEAT_ON:J = 0x407L

.field static final PASSENGER_TARGET:J = 0x216L

.field static final PASSENGER_VENT_LEVEL:J = 0x416L

.field static final PASSENGER_VENT_ON:J = 0x417L

.field static final PASSENGER_ZONE_ON:J = 0x237L

.field static final REAR:I = 0x3

.field static final REAR2_ON:J = 0x246L

.field static final REAR2_TARGET:J = 0x247L

.field static final REAR2_TEMP:J = 0x245L

.field static final REAR_CURRENT:J = 0x243L

.field static final REAR_LEFT_LEVEL:J = 0x40aL

.field static final REAR_LEFT_ON:J = 0x40bL

.field static final REAR_ON:J = 0x241L

.field static final REAR_RIGHT_LEVEL:J = 0x40eL

.field static final REAR_RIGHT_ON:J = 0x40fL

.field static final REAR_TARGET:J = 0x242L

.field static final REAR_TEMP:J = 0x240L

.field static final REAR_TEMP_KEY:J = 0x244L

.field static final REAR_WINDOW_HEATING:J = 0x221L

.field static final RECIRCULATION:J = 0x210L

.field static final SEAT:I = 0x2

.field static final SET_DRIVER_SEAT:I = 0xd5

.field static final SET_PASSENGER_SEAT:I = 0xd6

.field static final SET_REAR_LEFT:I = 0xd7

.field static final SET_REAR_RIGHT:I = 0xd8

.field static final TEMP_NORMAL:I = 0xffff

.field static final UPPER_AUTO:J = 0x226L

.field static final UPPER_ON:J = 0x225L

.field static final VR:I = 0x0

.field static final WHEEL:I = 0x5

.field static final WHEEL_LEVEL:J = 0x23cL

.field static final ZONES_SYNCED:J = 0x21aL

.field static volatile blankWhenOff:Z

.field static volatile extras:Z

.field static volatile lastDriver:Ljava/lang/Double;

.field static volatile lastPassenger:Ljava/lang/Double;

.field static volatile setpointFile:Ljava/io/File;


# direct methods
.method static constructor <clinit>()V
    .registers 1

    .line 268
    new-instance v0, Lioniq6/cpclimate/ClimateMap$1;

    invoke-direct {v0}, Lioniq6/cpclimate/ClimateMap$1;-><init>()V

    sput-object v0, Lioniq6/cpclimate/ClimateMap;->BLANK:Ljava/lang/Object;

    return-void
.end method

.method constructor <init>()V
    .registers 1

    .line 26
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static blankTargets(Ljava/util/Map;)V
    .registers 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    const-wide/16 v0, 0x208

    .line 277
    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    sget-object v1, Lioniq6/cpclimate/ClimateMap;->BLANK:Ljava/lang/Object;

    invoke-interface {p0, v0, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v2, 0x216

    .line 278
    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-interface {p0, v0, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 279
    invoke-static {}, Lioniq6/cpclimate/ClimateMap;->rearZone()Z

    move-result v0

    if-eqz v0, :cond_30

    const-wide/16 v2, 0x242

    .line 280
    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-interface {p0, v0, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 281
    sget-boolean v0, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-eqz v0, :cond_30

    const-wide/16 v2, 0x247

    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-interface {p0, v0, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_30
    return-void
.end method

.method static celsiusRaw(D)I
    .registers 4

    const-wide/high16 v0, 0x4000000000000000L    # 2.0

    mul-double p0, p0, v0

    .line 539
    invoke-static {p0, p1}, Ljava/lang/Math;->round(D)J

    move-result-wide p0

    const-wide/16 v0, 0x1c

    sub-long/2addr p0, v0

    const-wide/16 v0, 0x24

    invoke-static {v0, v1, p0, p1}, Ljava/lang/Math;->min(JJ)J

    move-result-wide p0

    const-wide/16 v0, 0x6

    invoke-static {v0, v1, p0, p1}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p0

    long-to-int p1, p0

    return p1
.end method

.method static commands(Ljava/util/Map;Ljava/util/Map;I)Ljava/util/List;
    .registers 34
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;I)",
            "Ljava/util/List<",
            "Lioniq6/cpclimate/ClimateMap$Command;",
            ">;"
        }
    .end annotation

    move-object/from16 v0, p1

    const/4 v1, 0x0

    const/4 v2, 0x1

    move/from16 v3, p2

    if-ne v3, v2, :cond_a

    const/4 v3, 0x1

    goto :goto_b

    :cond_a
    const/4 v3, 0x0

    .line 395
    :goto_b
    new-instance v4, Ljava/util/ArrayList;

    invoke-direct {v4}, Ljava/util/ArrayList;-><init>()V

    .line 397
    invoke-interface/range {p0 .. p0}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object v5

    invoke-interface {v5}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v5

    const/4 v6, 0x0

    :cond_19
    :goto_19
    invoke-interface {v5}, Ljava/util/Iterator;->hasNext()Z

    move-result v7

    const/4 v8, 0x3

    if-eqz v7, :cond_3e8

    invoke-interface {v5}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ljava/util/Map$Entry;

    .line 398
    invoke-interface {v7}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v14

    check-cast v14, Ljava/lang/Long;

    invoke-virtual {v14}, Ljava/lang/Long;->longValue()J

    move-result-wide v14

    .line 399
    invoke-interface {v7}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v7

    const-wide/16 v16, 0x234

    const-wide/16 v18, 0x202

    const-wide/16 v20, 0x20d

    const-wide/16 v22, 0x0

    const-wide/16 v24, 0x22f

    const-wide/16 v9, 0x1

    cmp-long v26, v14, v18

    if-eqz v26, :cond_4c

    cmp-long v26, v14, v16

    if-nez v26, :cond_49

    goto :goto_4c

    :cond_49
    const-wide/16 v26, 0x225

    goto :goto_72

    :cond_4c
    :goto_4c
    const-wide/16 v26, 0x225

    .line 400
    instance-of v11, v7, Ljava/lang/Boolean;

    if-eqz v11, :cond_72

    .line 402
    check-cast v7, Ljava/lang/Boolean;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    if-eqz v7, :cond_6a

    invoke-static/range {v20 .. v21}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-interface {v0, v7}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    invoke-static {v7, v9, v10}, Lioniq6/cpclimate/ClimateMap;->number(Ljava/lang/Object;J)J

    move-result-wide v7

    invoke-static {v9, v10, v7, v8}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v22

    :cond_6a
    invoke-static/range {v22 .. v23}, Lioniq6/cpclimate/ClimateMap;->fan(J)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_19

    :cond_72
    :goto_72
    const-wide/16 v11, 0x20c

    cmp-long v28, v14, v11

    if-nez v28, :cond_9d

    .line 403
    instance-of v11, v7, Ljava/lang/Boolean;

    if-eqz v11, :cond_9d

    .line 404
    check-cast v7, Ljava/lang/Boolean;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    if-eqz v7, :cond_94

    invoke-static/range {v20 .. v21}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-interface {v0, v7}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    invoke-static {v7, v9, v10}, Lioniq6/cpclimate/ClimateMap;->number(Ljava/lang/Object;J)J

    move-result-wide v7

    invoke-static {v9, v10, v7, v8}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v22

    :cond_94
    invoke-static/range {v22 .. v23}, Lioniq6/cpclimate/ClimateMap;->fan(J)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_9d
    cmp-long v11, v14, v20

    if-nez v11, :cond_b4

    .line 405
    instance-of v11, v7, Ljava/lang/Long;

    if-eqz v11, :cond_b4

    .line 406
    check-cast v7, Ljava/lang/Long;

    invoke-virtual {v7}, Ljava/lang/Long;->longValue()J

    move-result-wide v7

    invoke-static {v7, v8}, Lioniq6/cpclimate/ClimateMap;->fan(J)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_b4
    const-wide/16 v11, 0x212

    cmp-long v28, v14, v11

    if-eqz v28, :cond_c0

    const-wide/16 v11, 0x20e

    cmp-long v28, v14, v11

    if-nez v28, :cond_d6

    .line 407
    :cond_c0
    instance-of v11, v7, Ljava/lang/Boolean;

    if-eqz v11, :cond_d6

    .line 408
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Boolean;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    const/16 v9, 0x8

    invoke-direct {v8, v1, v9, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_d6
    const-wide/16 v28, 0x203

    const/16 v11, 0x9

    cmp-long v12, v14, v28

    if-nez v12, :cond_f2

    .line 409
    instance-of v12, v7, Ljava/lang/Boolean;

    if-eqz v12, :cond_f2

    .line 410
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Boolean;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    invoke-direct {v8, v1, v11, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_f2
    const-wide/16 v28, 0x205

    const/16 v12, 0xa

    cmp-long v30, v14, v28

    if-nez v30, :cond_10e

    .line 411
    instance-of v13, v7, Ljava/lang/Boolean;

    if-eqz v13, :cond_10e

    .line 412
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Boolean;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    invoke-direct {v8, v1, v12, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_10e
    const-wide/16 v28, 0x21d

    cmp-long v13, v14, v28

    if-nez v13, :cond_12f

    .line 413
    instance-of v13, v7, Ljava/lang/Long;

    if-eqz v13, :cond_12f

    .line 415
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Long;

    invoke-virtual {v7}, Ljava/lang/Long;->longValue()J

    move-result-wide v9

    cmp-long v7, v9, v22

    if-lez v7, :cond_126

    const/4 v7, 0x1

    goto :goto_127

    :cond_126
    const/4 v7, 0x0

    :goto_127
    invoke-direct {v8, v1, v12, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_12f
    const-wide/16 v12, 0x221

    cmp-long v28, v14, v12

    if-nez v28, :cond_150

    .line 416
    instance-of v12, v7, Ljava/lang/Long;

    if-eqz v12, :cond_150

    .line 417
    new-instance v9, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Long;

    invoke-virtual {v7}, Ljava/lang/Long;->longValue()J

    move-result-wide v10

    cmp-long v7, v10, v22

    if-lez v7, :cond_147

    const/4 v7, 0x1

    goto :goto_148

    :cond_147
    const/4 v7, 0x0

    :goto_148
    invoke-direct {v9, v8, v7, v1, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v9}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_150
    const-wide/16 v12, 0x210

    const/16 v8, 0xb

    cmp-long v28, v14, v12

    if-nez v28, :cond_171

    .line 418
    instance-of v12, v7, Ljava/lang/Boolean;

    if-eqz v12, :cond_171

    .line 419
    new-instance v9, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Boolean;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    if-eqz v7, :cond_168

    const/4 v13, 0x1

    goto :goto_169

    :cond_168
    const/4 v13, 0x2

    :goto_169
    invoke-direct {v9, v1, v8, v13, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v9}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_171
    const-wide/16 v12, 0x215

    cmp-long v28, v14, v12

    if-eqz v28, :cond_17d

    const-wide/16 v12, 0x237

    cmp-long v28, v14, v12

    if-nez v28, :cond_1d1

    .line 420
    :cond_17d
    instance-of v12, v7, Ljava/lang/Boolean;

    if-eqz v12, :cond_1d1

    .line 423
    check-cast v7, Ljava/lang/Boolean;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v8

    if-eqz v8, :cond_1c0

    sget-object v8, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-static/range {v18 .. v19}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v11

    invoke-interface {v0, v11}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v11

    invoke-virtual {v8, v11}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v8

    if-nez v8, :cond_1c0

    sget-object v8, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-static/range {v16 .. v17}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v11

    invoke-interface {v0, v11}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v11

    invoke-virtual {v8, v11}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v8

    if-nez v8, :cond_1c0

    .line 424
    invoke-static/range {v20 .. v21}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v0, v8}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v8

    invoke-static {v8, v9, v10}, Lioniq6/cpclimate/ClimateMap;->number(Ljava/lang/Object;J)J

    move-result-wide v11

    invoke-static {v9, v10, v11, v12}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v8

    invoke-static {v8, v9}, Lioniq6/cpclimate/ClimateMap;->fan(J)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v8

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 425
    :cond_1c0
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    xor-int/2addr v7, v2

    const/16 v9, 0x18

    invoke-direct {v8, v2, v9, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_1d1
    const-wide/16 v9, 0x21a

    cmp-long v12, v14, v9

    if-nez v12, :cond_1f2

    .line 426
    instance-of v9, v7, Ljava/lang/Boolean;

    if-eqz v9, :cond_1f2

    .line 427
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Boolean;

    invoke-virtual {v7}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    if-eqz v7, :cond_1e7

    const/4 v13, 0x2

    goto :goto_1e8

    :cond_1e7
    const/4 v13, 0x1

    :goto_1e8
    const/16 v7, 0x16

    invoke-direct {v8, v1, v7, v13, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_1f2
    const-wide/16 v9, 0x204

    cmp-long v12, v14, v9

    if-nez v12, :cond_21b

    .line 428
    sget-object v9, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-virtual {v9, v7}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v9

    if-eqz v9, :cond_21b

    .line 430
    new-instance v7, Lioniq6/cpclimate/ClimateMap$Command;

    invoke-direct {v7, v1, v11, v2, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 431
    new-instance v7, Lioniq6/cpclimate/ClimateMap$Command;

    invoke-direct {v7, v1, v8, v2, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    const-wide/16 v7, 0x8

    .line 432
    invoke-static {v7, v8}, Lioniq6/cpclimate/ClimateMap;->fan(J)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_21b
    const-wide/16 v8, 0x208

    cmp-long v10, v14, v8

    if-nez v10, :cond_24e

    .line 433
    instance-of v8, v7, Ljava/lang/Double;

    if-eqz v8, :cond_24e

    if-eqz v3, :cond_239

    .line 435
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Double;

    invoke-virtual {v7}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v9

    invoke-static {v9, v10}, Lioniq6/cpclimate/ClimateMap;->celsiusRaw(D)I

    move-result v7

    const/16 v9, 0x1c

    invoke-direct {v8, v2, v9, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    goto :goto_249

    .line 436
    :cond_239
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Double;

    invoke-virtual {v7}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v9

    invoke-static {v9, v10}, Lioniq6/cpclimate/ClimateMap;->toFahrenheit(D)I

    move-result v7

    const/4 v9, 0x2

    invoke-direct {v8, v1, v9, v7, v9}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    .line 435
    :goto_249
    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_24e
    const-wide/16 v8, 0x216

    cmp-long v10, v14, v8

    if-nez v10, :cond_284

    .line 437
    instance-of v8, v7, Ljava/lang/Double;

    if-eqz v8, :cond_284

    if-eqz v3, :cond_26c

    .line 439
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Double;

    invoke-virtual {v7}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v9

    invoke-static {v9, v10}, Lioniq6/cpclimate/ClimateMap;->celsiusRaw(D)I

    move-result v7

    const/16 v9, 0x1d

    invoke-direct {v8, v2, v9, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    goto :goto_27f

    .line 440
    :cond_26c
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Double;

    invoke-virtual {v7}, Ljava/lang/Double;->doubleValue()D

    move-result-wide v9

    invoke-static {v9, v10}, Lioniq6/cpclimate/ClimateMap;->toFahrenheit(D)I

    move-result v7

    add-int/lit8 v7, v7, -0x38

    const/16 v9, 0x1f

    invoke-direct {v8, v2, v9, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    .line 439
    :goto_27f
    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_284
    cmp-long v8, v14, v26

    if-eqz v8, :cond_3e5

    cmp-long v8, v14, v24

    if-nez v8, :cond_28e

    goto/16 :goto_3e5

    :cond_28e
    const-wide/16 v8, 0x403

    const/16 v10, 0xd5

    const-wide/16 v11, 0x402

    cmp-long v13, v14, v11

    if-eqz v13, :cond_3cb

    cmp-long v13, v14, v8

    if-nez v13, :cond_29e

    goto/16 :goto_3cb

    :cond_29e
    const-wide/16 v8, 0x407

    const/16 v13, 0xd6

    const-wide/16 v16, 0x406

    cmp-long v18, v14, v16

    if-eqz v18, :cond_3b1

    cmp-long v18, v14, v8

    if-nez v18, :cond_2ae

    goto/16 :goto_3b1

    .line 449
    :cond_2ae
    sget-boolean v8, Lioniq6/cpclimate/ClimateMap;->extras:Z

    if-eqz v8, :cond_2e2

    const-wide/16 v8, 0x412

    cmp-long v18, v14, v8

    if-eqz v18, :cond_2be

    const-wide/16 v18, 0x413

    cmp-long v20, v14, v18

    if-nez v20, :cond_2e2

    :cond_2be
    const-wide/16 v16, 0x413

    cmp-long v13, v14, v16

    if-nez v13, :cond_2c6

    const/4 v13, 0x1

    goto :goto_2c7

    :cond_2c6
    const/4 v13, 0x0

    .line 450
    :goto_2c7
    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v0, v8}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v8

    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    invoke-interface {v0, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    invoke-static {v10, v13, v7, v8, v9}, Lioniq6/cpclimate/ClimateMap;->ventSeat(IZLjava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    if-eqz v7, :cond_19

    .line 451
    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    .line 452
    :cond_2e2
    sget-boolean v8, Lioniq6/cpclimate/ClimateMap;->extras:Z

    if-eqz v8, :cond_316

    const-wide/16 v8, 0x416

    cmp-long v10, v14, v8

    if-eqz v10, :cond_2f2

    const-wide/16 v10, 0x417

    cmp-long v12, v14, v10

    if-nez v12, :cond_316

    :cond_2f2
    const-wide/16 v10, 0x417

    cmp-long v12, v14, v10

    if-nez v12, :cond_2fa

    const/4 v10, 0x1

    goto :goto_2fb

    :cond_2fa
    const/4 v10, 0x0

    .line 453
    :goto_2fb
    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v0, v8}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v8

    invoke-static/range {v16 .. v17}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    invoke-interface {v0, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    invoke-static {v13, v10, v7, v8, v9}, Lioniq6/cpclimate/ClimateMap;->ventSeat(IZLjava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    if-eqz v7, :cond_19

    .line 454
    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    .line 455
    :cond_316
    sget-boolean v8, Lioniq6/cpclimate/ClimateMap;->extras:Z

    if-eqz v8, :cond_35b

    const-wide/16 v8, 0x40a

    cmp-long v10, v14, v8

    if-eqz v10, :cond_326

    const-wide/16 v8, 0x40b

    cmp-long v10, v14, v8

    if-nez v10, :cond_35b

    :cond_326
    const-wide/16 v8, 0x40b

    cmp-long v10, v14, v8

    if-nez v10, :cond_32e

    const/4 v8, 0x1

    goto :goto_32f

    :cond_32e
    const/4 v8, 0x0

    :goto_32f
    const-wide/16 v9, 0x40a

    .line 456
    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    invoke-interface {v0, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    const/16 v10, 0xd7

    invoke-static {v10, v8, v7, v9}, Lioniq6/cpclimate/ClimateMap;->rearSeat(IZLjava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    if-eqz v7, :cond_344

    .line 457
    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_344
    if-eqz v7, :cond_19

    .line 459
    invoke-static {}, Lioniq6/cpclimate/ClimateMap;->rowRear()Z

    move-result v8

    if-eqz v8, :cond_19

    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    const/16 v9, 0xd8

    iget v7, v7, Lioniq6/cpclimate/ClimateMap$Command;->b:I

    const/4 v10, 0x2

    invoke-direct {v8, v10, v9, v7, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    .line 460
    :cond_35b
    sget-boolean v8, Lioniq6/cpclimate/ClimateMap;->extras:Z

    if-eqz v8, :cond_38b

    const-wide/16 v8, 0x40e

    cmp-long v10, v14, v8

    if-eqz v10, :cond_36b

    const-wide/16 v8, 0x40f

    cmp-long v10, v14, v8

    if-nez v10, :cond_38b

    :cond_36b
    const-wide/16 v8, 0x40f

    cmp-long v10, v14, v8

    if-nez v10, :cond_373

    const/4 v8, 0x1

    goto :goto_374

    :cond_373
    const/4 v8, 0x0

    :goto_374
    const-wide/16 v9, 0x40e

    .line 461
    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    invoke-interface {v0, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    const/16 v10, 0xd8

    invoke-static {v10, v8, v7, v9}, Lioniq6/cpclimate/ClimateMap;->rearSeat(IZLjava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    if-eqz v7, :cond_19

    .line 462
    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    .line 463
    :cond_38b
    sget-boolean v8, Lioniq6/cpclimate/ClimateMap;->extras:Z

    if-eqz v8, :cond_19

    const-wide/16 v8, 0x23c

    cmp-long v10, v14, v8

    if-nez v10, :cond_19

    instance-of v8, v7, Ljava/lang/Long;

    if-eqz v8, :cond_19

    .line 464
    new-instance v8, Lioniq6/cpclimate/ClimateMap$Command;

    check-cast v7, Ljava/lang/Long;

    invoke-virtual {v7}, Ljava/lang/Long;->longValue()J

    move-result-wide v9

    cmp-long v7, v9, v22

    if-lez v7, :cond_3a7

    const/4 v7, 0x1

    goto :goto_3a8

    :cond_3a7
    const/4 v7, 0x0

    :goto_3a8
    const/4 v9, 0x5

    invoke-direct {v8, v9, v7, v1, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v8}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_3b1
    :goto_3b1
    cmp-long v10, v14, v8

    if-nez v10, :cond_3b7

    const/4 v8, 0x1

    goto :goto_3b8

    :cond_3b7
    const/4 v8, 0x0

    .line 447
    :goto_3b8
    invoke-static/range {v16 .. v17}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    invoke-interface {v0, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    invoke-static {v13, v8, v7, v9}, Lioniq6/cpclimate/ClimateMap;->seat(IZLjava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    if-eqz v7, :cond_19

    .line 448
    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_3cb
    :goto_3cb
    cmp-long v13, v14, v8

    if-nez v13, :cond_3d1

    const/4 v8, 0x1

    goto :goto_3d2

    :cond_3d1
    const/4 v8, 0x0

    .line 444
    :goto_3d2
    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    invoke-interface {v0, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    invoke-static {v10, v8, v7, v9}, Lioniq6/cpclimate/ClimateMap;->seat(IZLjava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;

    move-result-object v7

    if-eqz v7, :cond_19

    .line 445
    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_19

    :cond_3e5
    :goto_3e5
    const/4 v6, 0x1

    goto/16 :goto_19

    :cond_3e8
    const/4 v10, 0x2

    const-wide/16 v24, 0x22f

    const-wide/16 v26, 0x225

    if-eqz v6, :cond_422

    .line 468
    sget-object v3, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-static/range {v26 .. v27}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    invoke-interface {v0, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    invoke-virtual {v3, v5}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v3

    sget-object v5, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-static/range {v24 .. v25}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v0, v6}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    invoke-virtual {v5, v0}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v3, :cond_40f

    if-eqz v0, :cond_422

    .line 469
    :cond_40f
    new-instance v5, Lioniq6/cpclimate/ClimateMap$Command;

    if-eqz v3, :cond_417

    if-eqz v0, :cond_417

    const/4 v2, 0x2

    goto :goto_41b

    :cond_417
    if-eqz v3, :cond_41a

    goto :goto_41b

    :cond_41a
    const/4 v2, 0x3

    :goto_41b
    const/4 v0, 0x6

    invoke-direct {v5, v1, v0, v2, v1}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    invoke-interface {v4, v5}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_422
    return-object v4
.end method

.method static cooling()Z
    .registers 1

    .line 228
    sget-boolean v0, Lioniq6/cpclimate/ClimateMap;->extras:Z

    if-eqz v0, :cond_a

    sget-boolean v0, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v0, :cond_a

    const/4 v0, 0x1

    return v0

    :cond_a
    const/4 v0, 0x0

    return v0
.end method

.method static coolingLevel(I)J
    .registers 6

    .line 216
    sget-wide v0, Lioniq6/cpclimate/VehicleState;->coolingMin:J

    const-wide/16 v2, -0x4

    cmp-long v4, v0, v2

    if-gtz v4, :cond_15

    const/4 v0, 0x5

    if-ne p0, v0, :cond_c

    return-wide v2

    :cond_c
    const/4 v0, 0x4

    if-ne p0, v0, :cond_12

    const-wide/16 v0, -0x2

    return-wide v0

    :cond_12
    const-wide/16 v0, -0x1

    return-wide v0

    :cond_15
    add-int/lit8 p0, p0, -0x2

    neg-int p0, p0

    int-to-long v0, p0

    return-wide v0
.end method

.method static coolingState(J)I
    .registers 7

    .line 222
    sget-wide v0, Lioniq6/cpclimate/VehicleState;->coolingMin:J

    const-wide/16 v2, -0x4

    cmp-long v4, v0, v2

    if-gtz v4, :cond_18

    cmp-long v0, p0, v2

    if-gtz v0, :cond_e

    const/4 p0, 0x5

    return p0

    :cond_e
    const-wide/16 v0, -0x2

    cmp-long v2, p0, v0

    if-gtz v2, :cond_16

    const/4 p0, 0x4

    return p0

    :cond_16
    const/4 p0, 0x3

    return p0

    :cond_18
    const-wide/16 v0, 0x3

    neg-long p0, p0

    .line 223
    invoke-static {v0, v1, p0, p1}, Ljava/lang/Math;->min(JJ)J

    move-result-wide p0

    long-to-int p1, p0

    add-int/lit8 p1, p1, 0x2

    return p1
.end method

.method static eq(Ljava/lang/Double;Ljava/lang/Double;)Z
    .registers 2

    if-nez p0, :cond_8

    if-nez p1, :cond_6

    const/4 p0, 0x1

    return p0

    :cond_6
    const/4 p0, 0x0

    return p0

    .line 338
    :cond_8
    invoke-virtual {p0, p1}, Ljava/lang/Double;->equals(Ljava/lang/Object;)Z

    move-result p0

    return p0
.end method

.method static fahrenheit(D)D
    .registers 4

    const-wide/high16 v0, 0x4040000000000000L    # 32.0

    sub-double/2addr p0, v0

    const-wide v0, 0x3ffccccccccccccdL    # 1.8

    div-double/2addr p0, v0

    .line 254
    invoke-static {p0, p1}, Lioniq6/cpclimate/ClimateMap;->temperature(D)D

    move-result-wide p0

    return-wide p0
.end method

.method static fan(J)Lioniq6/cpclimate/ClimateMap$Command;
    .registers 7

    const-wide/16 v0, 0x8

    .line 478
    invoke-static {v0, v1, p0, p1}, Ljava/lang/Math;->min(JJ)J

    move-result-wide p0

    const-wide/16 v0, 0x0

    invoke-static {v0, v1, p0, p1}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p0

    .line 479
    new-instance v2, Lioniq6/cpclimate/ClimateMap$Command;

    const/4 v3, 0x0

    cmp-long v4, p0, v0

    if-nez v4, :cond_15

    const/4 p1, 0x0

    goto :goto_18

    :cond_15
    long-to-int p1, p0

    add-int/lit8 p1, p1, 0x1

    :goto_18
    const/4 p0, 0x5

    invoke-direct {v2, v3, p0, p1, v3}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    return-object v2
.end method

.method static fanLevel(F)J
    .registers 5

    const/4 v0, 0x0

    cmpg-float v0, p0, v0

    if-gtz v0, :cond_8

    const-wide/16 v0, 0x0

    return-wide v0

    :cond_8
    float-to-long v0, p0

    const-wide/16 v2, 0x1

    sub-long/2addr v0, v2

    .line 169
    invoke-static {v2, v3, v0, v1}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v0

    return-wide v0
.end method

.method static known(F)Z
    .registers 2

    .line 342
    invoke-static {p0}, Ljava/lang/Float;->isNaN(F)Z

    move-result v0

    if-nez v0, :cond_d

    const/4 v0, 0x0

    cmpl-float p0, p0, v0

    if-ltz p0, :cond_d

    const/4 p0, 0x1

    return p0

    :cond_d
    const/4 p0, 0x0

    return p0
.end method

.method static declared-synchronized loadSetpoints(Ljava/io/File;)V
    .registers 6

    const-class v0, Lioniq6/cpclimate/ClimateMap;

    monitor-enter v0

    .line 310
    :try_start_3
    sput-object p0, Lioniq6/cpclimate/ClimateMap;->setpointFile:Ljava/io/File;
    :try_end_5
    .catchall {:try_start_3 .. :try_end_5} :catchall_49

    .line 312
    :try_start_5
    new-instance v1, Ljava/io/FileInputStream;

    invoke-direct {v1, p0}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    const/16 p0, 0x40

    .line 313
    new-array p0, p0, [B
    :try_end_e
    .catchall {:try_start_5 .. :try_end_e} :catchall_47

    .line 316
    :try_start_e
    invoke-virtual {v1, p0}, Ljava/io/FileInputStream;->read([B)I

    move-result v2
    :try_end_12
    .catchall {:try_start_e .. :try_end_12} :catchall_42

    .line 318
    :try_start_12
    invoke-virtual {v1}, Ljava/io/FileInputStream;->close()V

    .line 320
    new-instance v1, Ljava/lang/String;

    const/4 v3, 0x0

    invoke-static {v3, v2}, Ljava/lang/Math;->max(II)I

    move-result v2

    const-string v4, "UTF-8"

    invoke-direct {v1, p0, v3, v2, v4}, Ljava/lang/String;-><init>([BIILjava/lang/String;)V

    invoke-virtual {v1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    const-string v1, " "

    invoke-virtual {p0, v1}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    .line 321
    aget-object v1, p0, v3

    invoke-static {v1}, Lioniq6/cpclimate/ClimateMap;->parse(Ljava/lang/String;)Ljava/lang/Double;

    move-result-object v1

    sput-object v1, Lioniq6/cpclimate/ClimateMap;->lastDriver:Ljava/lang/Double;

    .line 322
    array-length v1, p0

    const/4 v2, 0x1

    if-le v1, v2, :cond_3e

    aget-object p0, p0, v2

    invoke-static {p0}, Lioniq6/cpclimate/ClimateMap;->parse(Ljava/lang/String;)Ljava/lang/Double;

    move-result-object p0

    goto :goto_3f

    :cond_3e
    const/4 p0, 0x0

    :goto_3f
    sput-object p0, Lioniq6/cpclimate/ClimateMap;->lastPassenger:Ljava/lang/Double;

    goto :goto_47

    :catchall_42
    move-exception p0

    .line 318
    invoke-virtual {v1}, Ljava/io/FileInputStream;->close()V

    .line 319
    throw p0
    :try_end_47
    .catchall {:try_start_12 .. :try_end_47} :catchall_47

    .line 326
    :catchall_47
    :goto_47
    monitor-exit v0

    return-void

    :catchall_49
    move-exception p0

    :try_start_4a
    monitor-exit v0
    :try_end_4b
    .catchall {:try_start_4a .. :try_end_4b} :catchall_49

    throw p0
.end method

.method static number(Ljava/lang/Object;J)J
    .registers 4

    .line 543
    instance-of v0, p0, Ljava/lang/Long;

    if-eqz v0, :cond_b

    check-cast p0, Ljava/lang/Long;

    invoke-virtual {p0}, Ljava/lang/Long;->longValue()J

    move-result-wide p0

    return-wide p0

    :cond_b
    return-wide p1
.end method

.method static parse(Ljava/lang/String;)Ljava/lang/Double;
    .registers 6

    const/4 v0, 0x0

    .line 330
    :try_start_1
    invoke-static {p0}, Ljava/lang/Double;->parseDouble(Ljava/lang/String;)D

    move-result-wide v1

    const-wide/high16 v3, 0x4030000000000000L    # 16.0

    cmpl-double p0, v1, v3

    if-ltz p0, :cond_19

    const-wide v3, 0x4040400000000000L    # 32.5

    cmpg-double p0, v1, v3

    if-gtz p0, :cond_19

    .line 331
    invoke-static {v1, v2}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p0
    :try_end_18
    .catchall {:try_start_1 .. :try_end_18} :catchall_19

    return-object p0

    :catchall_19
    :cond_19
    return-object v0
.end method

.method static rearSeat(IZLjava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;
    .registers 11

    const/4 v0, 0x0

    const-wide/16 v1, 0x1

    const-wide/16 v3, 0x0

    if-eqz p1, :cond_1f

    .line 506
    instance-of p1, p2, Ljava/lang/Boolean;

    if-nez p1, :cond_c

    return-object v0

    .line 507
    :cond_c
    check-cast p2, Ljava/lang/Boolean;

    invoke-virtual {p2}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p1

    if-eqz p1, :cond_1d

    invoke-static {p3, v1, v2}, Lioniq6/cpclimate/ClimateMap;->number(Ljava/lang/Object;J)J

    move-result-wide p1

    invoke-static {v1, v2, p1, p2}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p1

    goto :goto_34

    :cond_1d
    move-wide p1, v3

    goto :goto_34

    .line 509
    :cond_1f
    instance-of p1, p2, Ljava/lang/Long;

    if-nez p1, :cond_24

    return-object v0

    .line 510
    :cond_24
    check-cast p2, Ljava/lang/Long;

    invoke-virtual {p2}, Ljava/lang/Long;->longValue()J

    move-result-wide p1

    const-wide/16 v5, 0x2

    invoke-static {v5, v6, p1, p2}, Ljava/lang/Math;->min(JJ)J

    move-result-wide p1

    invoke-static {v3, v4, p1, p2}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p1

    .line 512
    :goto_34
    new-instance p3, Lioniq6/cpclimate/ClimateMap$Command;

    const/4 v0, 0x2

    cmp-long v5, p1, v3

    if-nez v5, :cond_3d

    const/4 p1, 0x2

    goto :goto_45

    :cond_3d
    cmp-long v3, p1, v1

    if-nez v3, :cond_43

    const/4 p1, 0x6

    goto :goto_45

    :cond_43
    const/16 p1, 0x8

    :goto_45
    const/4 p2, 0x0

    invoke-direct {p3, v0, p0, p1, p2}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    return-object p3
.end method

.method static rearSeat(Ljava/util/Map;IJJ)V
    .registers 11
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;IJJ)V"
        }
    .end annotation

    const/4 v0, 0x2

    const-wide/16 v1, 0x0

    if-eq p1, v0, :cond_16

    const/4 v0, 0x6

    if-eq p1, v0, :cond_13

    const/4 v0, 0x7

    if-eq p1, v0, :cond_10

    const/16 v0, 0x8

    if-eq p1, v0, :cond_10

    return-void

    :cond_10
    const-wide/16 v3, 0x2

    goto :goto_17

    :cond_13
    const-wide/16 v3, 0x1

    goto :goto_17

    :cond_16
    move-wide v3, v1

    .line 163
    :goto_17
    invoke-static {p2, p3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p2

    invoke-interface {p0, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 164
    invoke-static {p4, p5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    cmp-long p2, v3, v1

    if-lez p2, :cond_2c

    const/4 p2, 0x1

    goto :goto_2d

    :cond_2c
    const/4 p2, 0x0

    :goto_2d
    invoke-static {p2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p2

    invoke-interface {p0, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-void
.end method

.method static rearZone()Z
    .registers 1

    .line 237
    invoke-static {}, Lioniq6/cpclimate/ClimateMap;->cooling()Z

    move-result v0

    if-eqz v0, :cond_c

    sget-boolean v0, Lioniq6/cpclimate/VehicleState;->rearZone:Z

    if-eqz v0, :cond_c

    const/4 v0, 0x1

    return v0

    :cond_c
    const/4 v0, 0x0

    return v0
.end method

.method static declared-synchronized remember(Ljava/lang/Double;Ljava/lang/Double;)V
    .registers 5

    const-class v0, Lioniq6/cpclimate/ClimateMap;

    monitor-enter v0

    .line 291
    :try_start_3
    sget-object v1, Lioniq6/cpclimate/ClimateMap;->lastDriver:Ljava/lang/Double;

    invoke-static {p0, v1}, Lioniq6/cpclimate/ClimateMap;->eq(Ljava/lang/Double;Ljava/lang/Double;)Z

    move-result v1

    if-eqz v1, :cond_15

    sget-object v1, Lioniq6/cpclimate/ClimateMap;->lastPassenger:Ljava/lang/Double;

    invoke-static {p1, v1}, Lioniq6/cpclimate/ClimateMap;->eq(Ljava/lang/Double;Ljava/lang/Double;)Z

    move-result v1
    :try_end_11
    .catchall {:try_start_3 .. :try_end_11} :catchall_4c

    if-eqz v1, :cond_15

    monitor-exit v0

    return-void

    .line 292
    :cond_15
    :try_start_15
    sput-object p0, Lioniq6/cpclimate/ClimateMap;->lastDriver:Ljava/lang/Double;

    .line 293
    sput-object p1, Lioniq6/cpclimate/ClimateMap;->lastPassenger:Ljava/lang/Double;

    .line 294
    sget-object v1, Lioniq6/cpclimate/ClimateMap;->setpointFile:Ljava/io/File;
    :try_end_1b
    .catchall {:try_start_15 .. :try_end_1b} :catchall_4c

    if-nez v1, :cond_1f

    .line 295
    monitor-exit v0

    return-void

    .line 297
    :cond_1f
    :try_start_1f
    new-instance v2, Ljava/io/FileOutputStream;

    invoke-direct {v2, v1}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V
    :try_end_24
    .catchall {:try_start_1f .. :try_end_24} :catchall_4a

    .line 299
    :try_start_24
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p0, " "

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string p1, "UTF-8"

    invoke-virtual {p0, p1}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object p0

    invoke-virtual {v2, p0}, Ljava/io/FileOutputStream;->write([B)V
    :try_end_41
    .catchall {:try_start_24 .. :try_end_41} :catchall_45

    .line 301
    :try_start_41
    invoke-virtual {v2}, Ljava/io/FileOutputStream;->close()V

    goto :goto_4a

    :catchall_45
    move-exception p0

    invoke-virtual {v2}, Ljava/io/FileOutputStream;->close()V

    .line 302
    throw p0
    :try_end_4a
    .catchall {:try_start_41 .. :try_end_4a} :catchall_4a

    .line 306
    :catchall_4a
    :goto_4a
    monitor-exit v0

    return-void

    :catchall_4c
    move-exception p0

    :try_start_4d
    monitor-exit v0
    :try_end_4e
    .catchall {:try_start_4d .. :try_end_4e} :catchall_4c

    throw p0
.end method

.method static rowRear()Z
    .registers 1

    .line 242
    invoke-static {}, Lioniq6/cpclimate/ClimateMap;->cooling()Z

    move-result v0

    if-eqz v0, :cond_c

    sget-boolean v0, Lioniq6/cpclimate/VehicleState;->rowRear:Z

    if-eqz v0, :cond_c

    const/4 v0, 0x1

    return v0

    :cond_c
    const/4 v0, 0x0

    return v0
.end method

.method static seat(IZLjava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;
    .registers 12

    .line 488
    invoke-static {}, Lioniq6/cpclimate/ClimateMap;->cooling()Z

    move-result v0

    const/4 v1, 0x0

    const-wide/16 v2, 0x0

    if-eqz p1, :cond_2a

    .line 490
    instance-of p1, p2, Ljava/lang/Boolean;

    if-nez p1, :cond_e

    return-object v1

    :cond_e
    const-wide/16 v4, 0x1

    .line 491
    invoke-static {p3, v4, v5}, Lioniq6/cpclimate/ClimateMap;->number(Ljava/lang/Object;J)J

    move-result-wide v6

    .line 492
    check-cast p2, Ljava/lang/Boolean;

    invoke-virtual {p2}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p1

    if-eqz p1, :cond_28

    cmp-long p1, v6, v2

    if-eqz p1, :cond_35

    if-nez v0, :cond_26

    cmp-long p1, v6, v2

    if-lez p1, :cond_35

    :cond_26
    move-wide v4, v6

    goto :goto_35

    :cond_28
    move-wide v4, v2

    goto :goto_35

    .line 494
    :cond_2a
    instance-of p1, p2, Ljava/lang/Long;

    if-nez p1, :cond_2f

    return-object v1

    .line 495
    :cond_2f
    check-cast p2, Ljava/lang/Long;

    invoke-virtual {p2}, Ljava/lang/Long;->longValue()J

    move-result-wide v4

    :cond_35
    :goto_35
    if-eqz v0, :cond_3a

    const-wide/16 p1, -0x4

    goto :goto_3b

    :cond_3a
    move-wide p1, v2

    :goto_3b
    const-wide/16 v0, 0x3

    .line 497
    invoke-static {v0, v1, v4, v5}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v0

    invoke-static {p1, p2, v0, v1}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p1

    const/4 p3, 0x0

    const/4 v0, 0x2

    cmp-long v1, p1, v2

    if-gez v1, :cond_55

    .line 498
    new-instance v1, Lioniq6/cpclimate/ClimateMap$Command;

    invoke-static {p1, p2}, Lioniq6/cpclimate/ClimateMap;->coolingState(J)I

    move-result p1

    invoke-direct {v1, v0, p0, p1, p3}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    return-object v1

    .line 499
    :cond_55
    new-instance v1, Lioniq6/cpclimate/ClimateMap$Command;

    cmp-long v4, p1, v2

    if-nez v4, :cond_5d

    const/4 p2, 0x2

    goto :goto_60

    :cond_5d
    long-to-int p2, p1

    add-int/lit8 p2, p2, 0x5

    :goto_60
    invoke-direct {v1, v0, p0, p2, p3}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    return-object v1
.end method

.method static seat(Ljava/util/Map;IJJ)V
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;IJJ)V"
        }
    .end annotation

    const-wide/16 v0, 0x0

    packed-switch p1, :pswitch_data_3a

    return-void

    :pswitch_6
    const-wide/16 v2, 0x3

    goto :goto_1b

    :pswitch_9
    const-wide/16 v2, 0x2

    goto :goto_1b

    :pswitch_c
    const-wide/16 v2, 0x1

    goto :goto_1b

    .line 201
    :pswitch_f
    invoke-static {}, Lioniq6/cpclimate/ClimateMap;->cooling()Z

    move-result v2

    if-eqz v2, :cond_1a

    invoke-static {p1}, Lioniq6/cpclimate/ClimateMap;->coolingLevel(I)J

    move-result-wide v2

    goto :goto_1b

    :cond_1a
    :pswitch_1a
    move-wide v2, v0

    .line 204
    :goto_1b
    invoke-static {p2, p3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p2

    invoke-interface {p0, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 205
    invoke-static {p4, p5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    cmp-long p2, v2, v0

    if-eqz p2, :cond_30

    const/4 p2, 0x1

    goto :goto_31

    :cond_30
    const/4 p2, 0x0

    :goto_31
    invoke-static {p2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p2

    invoke-interface {p0, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-void

    nop

    :pswitch_data_3a
    .packed-switch 0x2
        :pswitch_1a
        :pswitch_f
        :pswitch_f
        :pswitch_f
        :pswitch_c
        :pswitch_9
        :pswitch_6
    .end packed-switch
.end method

.method static temperature(D)D
    .registers 5

    const-wide/high16 v0, 0x4000000000000000L    # 2.0

    mul-double p0, p0, v0

    .line 259
    invoke-static {p0, p1}, Ljava/lang/Math;->round(D)J

    move-result-wide p0

    long-to-double p0, p0

    invoke-static {p0, p1}, Ljava/lang/Double;->isNaN(D)Z

    div-double/2addr p0, v0

    const-wide/high16 v0, 0x4030000000000000L    # 16.0

    cmpg-double v2, p0, v0

    if-gtz v2, :cond_14

    return-wide v0

    :cond_14
    const-wide v0, 0x4040400000000000L    # 32.5

    cmpl-double v2, p0, v0

    if-ltz v2, :cond_1e

    return-wide v0

    :cond_1e
    return-wide p0
.end method

.method static toCarPlay(Lioniq6/cpclimate/ClimateMap$Reading;)Ljava/util/Map;
    .registers 20
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lioniq6/cpclimate/ClimateMap$Reading;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    move-object/from16 v0, p0

    .line 61
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    .line 62
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    invoke-static {v2}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v2

    const-wide/16 v7, 0x0

    const/high16 v3, 0x3f800000    # 1.0f

    const/4 v5, 0x1

    if-eqz v2, :cond_77

    .line 63
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    cmpl-float v2, v2, v3

    if-nez v2, :cond_1c

    const/4 v2, 0x1

    goto :goto_1d

    :cond_1c
    const/4 v2, 0x0

    :goto_1d
    const-wide/16 v9, 0x202

    .line 64
    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-static {v2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v9

    invoke-interface {v1, v6, v9}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v9, 0x207

    .line 65
    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-static {v2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v9

    invoke-interface {v1, v6, v9}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v9, 0x234

    .line 66
    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-static {v2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v9

    invoke-interface {v1, v6, v9}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 67
    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->fan:F

    invoke-static {v6}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v6

    if-eqz v6, :cond_77

    if-eqz v2, :cond_55

    .line 68
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->fan:F

    invoke-static {v2}, Lioniq6/cpclimate/ClimateMap;->fanLevel(F)J

    move-result-wide v9

    goto :goto_56

    :cond_55
    move-wide v9, v7

    :goto_56
    const-wide/16 v11, 0x20d

    .line 69
    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v11, 0x20c

    .line 70
    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    cmp-long v6, v9, v7

    if-lez v6, :cond_6f

    const/4 v6, 0x1

    goto :goto_70

    :cond_6f
    const/4 v6, 0x0

    :goto_70
    invoke-static {v6}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 73
    :cond_77
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->auto:F

    invoke-static {v2}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v2

    if-eqz v2, :cond_ab

    const-wide/16 v9, 0x212

    .line 74
    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->auto:F

    cmpl-float v6, v6, v3

    if-nez v6, :cond_8d

    const/4 v6, 0x1

    goto :goto_8e

    :cond_8d
    const/4 v6, 0x0

    :goto_8e
    invoke-static {v6}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v9, 0x20e

    .line 75
    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->auto:F

    cmpl-float v6, v6, v3

    if-nez v6, :cond_a3

    const/4 v6, 0x1

    goto :goto_a4

    :cond_a3
    const/4 v6, 0x0

    :goto_a4
    invoke-static {v6}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 77
    :cond_ab
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->ac:F

    invoke-static {v2}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v2

    if-eqz v2, :cond_c9

    const-wide/16 v9, 0x203

    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->ac:F

    cmpl-float v6, v6, v3

    if-nez v6, :cond_c1

    const/4 v6, 0x1

    goto :goto_c2

    :cond_c1
    const/4 v6, 0x0

    :goto_c2
    invoke-static {v6}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 78
    :cond_c9
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->defrost:F

    invoke-static {v2}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v2

    const-wide/16 v9, 0x1

    if-eqz v2, :cond_ff

    const-wide/16 v11, 0x205

    .line 79
    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->defrost:F

    cmpl-float v6, v6, v3

    if-nez v6, :cond_e1

    const/4 v6, 0x1

    goto :goto_e2

    :cond_e1
    const/4 v6, 0x0

    :goto_e2
    invoke-static {v6}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v11, 0x21d

    .line 80
    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->defrost:F

    cmpl-float v6, v6, v3

    if-nez v6, :cond_f7

    move-wide v11, v9

    goto :goto_f8

    :cond_f7
    move-wide v11, v7

    :goto_f8
    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 82
    :cond_ff
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearDefog:I

    if-ltz v2, :cond_117

    const-wide/16 v11, 0x221

    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearDefog:I

    if-ne v6, v5, :cond_10f

    move-wide v11, v9

    goto :goto_110

    :cond_10f
    move-wide v11, v7

    :goto_110
    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 83
    :cond_117
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->intake:F

    invoke-static {v2}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v2

    if-eqz v2, :cond_135

    const-wide/16 v11, 0x210

    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->intake:F

    cmpl-float v6, v6, v3

    if-nez v6, :cond_12d

    const/4 v6, 0x1

    goto :goto_12e

    :cond_12d
    const/4 v6, 0x0

    :goto_12e
    invoke-static {v6}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v6

    invoke-interface {v1, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 84
    :cond_135
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->mode:F

    invoke-static {v2}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v2

    if-eqz v2, :cond_143

    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->mode:F

    float-to-int v2, v2

    invoke-static {v1, v2}, Lioniq6/cpclimate/ClimateMap;->vents(Ljava/util/Map;I)V

    .line 85
    :cond_143
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->unit:I

    if-ne v2, v5, :cond_149

    const/4 v2, 0x1

    goto :goto_14a

    :cond_149
    const/4 v2, 0x0

    .line 88
    :goto_14a
    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    invoke-static {v6}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v6

    if-eqz v6, :cond_15a

    iget v6, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    cmpl-float v6, v6, v3

    if-eqz v6, :cond_15a

    const/4 v6, 0x1

    goto :goto_15b

    :cond_15a
    const/4 v6, 0x0

    :goto_15b
    const/4 v11, 0x0

    const v12, 0xffff

    if-eqz v6, :cond_164

    .line 89
    sget-object v13, Lioniq6/cpclimate/ClimateMap;->lastDriver:Ljava/lang/Double;

    goto :goto_198

    .line 90
    :cond_164
    iget v13, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverF:F

    invoke-static {v13}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v13

    if-eqz v13, :cond_17f

    iget v13, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverF:F

    float-to-double v13, v13

    if-eqz v2, :cond_176

    invoke-static {v13, v14}, Lioniq6/cpclimate/ClimateMap;->temperature(D)D

    move-result-wide v13

    goto :goto_17a

    :cond_176
    invoke-static {v13, v14}, Lioniq6/cpclimate/ClimateMap;->fahrenheit(D)D

    move-result-wide v13

    :goto_17a
    invoke-static {v13, v14}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v13

    goto :goto_198

    .line 91
    :cond_17f
    iget v13, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverState:I

    if-ne v13, v12, :cond_197

    iget v13, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverC:F

    invoke-static {v13}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v13

    if-eqz v13, :cond_197

    iget v13, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverC:F

    float-to-double v13, v13

    invoke-static {v13, v14}, Lioniq6/cpclimate/ClimateMap;->temperature(D)D

    move-result-wide v13

    invoke-static {v13, v14}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v13

    goto :goto_198

    :cond_197
    move-object v13, v11

    :goto_198
    if-nez v6, :cond_1a1

    if-eqz v13, :cond_1a1

    .line 92
    sget-object v14, Lioniq6/cpclimate/ClimateMap;->lastPassenger:Ljava/lang/Double;

    invoke-static {v13, v14}, Lioniq6/cpclimate/ClimateMap;->remember(Ljava/lang/Double;Ljava/lang/Double;)V

    :cond_1a1
    if-eqz v13, :cond_1ac

    const-wide/16 v14, 0x208

    .line 93
    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v14

    invoke-interface {v1, v14, v13}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 94
    :cond_1ac
    invoke-static {}, Lioniq6/cpclimate/ClimateMap;->rearZone()Z

    move-result v14

    if-eqz v14, :cond_208

    if-eqz v13, :cond_1bd

    const-wide/16 v14, 0x242

    .line 96
    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v14

    invoke-interface {v1, v14, v13}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 97
    :cond_1bd
    iget v14, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    invoke-static {v14}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v14

    if-eqz v14, :cond_1db

    const-wide/16 v14, 0x241

    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v14

    iget v15, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    cmpl-float v15, v15, v3

    if-nez v15, :cond_1d3

    const/4 v15, 0x1

    goto :goto_1d4

    :cond_1d3
    const/4 v15, 0x0

    :goto_1d4
    invoke-static {v15}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v15

    invoke-interface {v1, v14, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 98
    :cond_1db
    sget-boolean v14, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-eqz v14, :cond_208

    if-eqz v13, :cond_1ea

    const-wide/16 v14, 0x247

    .line 99
    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v14

    invoke-interface {v1, v14, v13}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 100
    :cond_1ea
    iget v14, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    invoke-static {v14}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v14

    if-eqz v14, :cond_208

    const-wide/16 v14, 0x246

    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v14

    iget v15, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    cmpl-float v15, v15, v3

    if-nez v15, :cond_200

    const/4 v15, 0x1

    goto :goto_201

    :cond_200
    const/4 v15, 0x0

    :goto_201
    invoke-static {v15}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v15

    invoke-interface {v1, v14, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 103
    :cond_208
    iget v14, v0, Lioniq6/cpclimate/ClimateMap$Reading;->sync:F

    invoke-static {v14}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v14

    if-eqz v14, :cond_2ef

    iget v14, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerRaw:F

    invoke-static {v14}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v14

    if-eqz v14, :cond_2ef

    .line 104
    iget v14, v0, Lioniq6/cpclimate/ClimateMap$Reading;->sync:F

    cmpl-float v14, v14, v3

    if-nez v14, :cond_220

    const/4 v14, 0x1

    goto :goto_221

    :cond_220
    const/4 v14, 0x0

    .line 105
    :goto_221
    iget v15, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverOnly:I

    if-ltz v15, :cond_22c

    iget v15, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverOnly:I

    if-nez v15, :cond_22a

    goto :goto_236

    :cond_22a
    const/4 v15, 0x0

    goto :goto_237

    :cond_22c
    if-nez v14, :cond_236

    iget v15, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerRaw:F

    const/16 v16, 0x0

    cmpl-float v15, v15, v16

    if-eqz v15, :cond_22a

    :cond_236
    :goto_236
    const/4 v15, 0x1

    :goto_237
    const-wide/16 v16, 0x21a

    const/high16 v18, 0x3f800000    # 1.0f

    .line 106
    invoke-static/range {v16 .. v17}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-static {v14}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v4

    invoke-interface {v1, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 107
    iget v3, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    invoke-static {v3}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v3

    if-eqz v3, :cond_27e

    const-wide/16 v3, 0x215

    .line 108
    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    iget v4, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    cmpl-float v4, v4, v18

    if-nez v4, :cond_25e

    if-eqz v15, :cond_25e

    const/4 v4, 0x1

    goto :goto_25f

    :cond_25e
    const/4 v4, 0x0

    :goto_25f
    invoke-static {v4}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v4

    invoke-interface {v1, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v3, 0x237

    .line 109
    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    iget v4, v0, Lioniq6/cpclimate/ClimateMap$Reading;->on:F

    cmpl-float v4, v4, v18

    if-nez v4, :cond_276

    if-eqz v15, :cond_276

    const/4 v4, 0x1

    goto :goto_277

    :cond_276
    const/4 v4, 0x0

    :goto_277
    invoke-static {v4}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v4

    invoke-interface {v1, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_27e
    if-eqz v14, :cond_281

    goto :goto_28a

    :cond_281
    if-eqz v6, :cond_28c

    .line 112
    sget-object v2, Lioniq6/cpclimate/ClimateMap;->lastPassenger:Ljava/lang/Double;

    if-eqz v2, :cond_28a

    sget-object v11, Lioniq6/cpclimate/ClimateMap;->lastPassenger:Ljava/lang/Double;

    goto :goto_2d7

    :cond_28a
    :goto_28a
    move-object v11, v13

    goto :goto_2d7

    :cond_28c
    if-nez v15, :cond_28f

    goto :goto_2d7

    .line 114
    :cond_28f
    iget v3, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerState:I

    if-ne v3, v12, :cond_2a9

    if-eqz v2, :cond_2a9

    iget v3, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerC:F

    invoke-static {v3}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v3

    if-eqz v3, :cond_2a9

    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerC:F

    float-to-double v2, v2

    invoke-static {v2, v3}, Lioniq6/cpclimate/ClimateMap;->temperature(D)D

    move-result-wide v2

    invoke-static {v2, v3}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v11

    goto :goto_2d7

    .line 115
    :cond_2a9
    iget v3, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerState:I

    if-ne v3, v12, :cond_2c3

    if-nez v2, :cond_2c3

    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerF:F

    invoke-static {v2}, Lioniq6/cpclimate/ClimateMap;->known(F)Z

    move-result v2

    if-eqz v2, :cond_2c3

    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerF:F

    float-to-double v2, v2

    invoke-static {v2, v3}, Lioniq6/cpclimate/ClimateMap;->fahrenheit(D)D

    move-result-wide v2

    invoke-static {v2, v3}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v11

    goto :goto_2d7

    .line 116
    :cond_2c3
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerRaw:F

    float-to-double v2, v2

    const-wide/high16 v4, 0x4000000000000000L    # 2.0

    invoke-static {v2, v3}, Ljava/lang/Double;->isNaN(D)Z

    div-double/2addr v2, v4

    const-wide/high16 v4, 0x402c000000000000L    # 14.0

    add-double/2addr v2, v4

    invoke-static {v2, v3}, Lioniq6/cpclimate/ClimateMap;->temperature(D)D

    move-result-wide v2

    invoke-static {v2, v3}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v11

    :goto_2d7
    if-nez v6, :cond_2e4

    if-eqz v15, :cond_2e4

    if-nez v14, :cond_2e4

    if-eqz v11, :cond_2e4

    .line 117
    sget-object v2, Lioniq6/cpclimate/ClimateMap;->lastDriver:Ljava/lang/Double;

    invoke-static {v2, v11}, Lioniq6/cpclimate/ClimateMap;->remember(Ljava/lang/Double;Ljava/lang/Double;)V

    :cond_2e4
    if-eqz v11, :cond_2ef

    const-wide/16 v2, 0x216

    .line 118
    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    invoke-interface {v1, v2, v11}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_2ef
    if-eqz v6, :cond_2f8

    .line 120
    sget-boolean v2, Lioniq6/cpclimate/ClimateMap;->blankWhenOff:Z

    if-eqz v2, :cond_2f8

    invoke-static {v1}, Lioniq6/cpclimate/ClimateMap;->blankTargets(Ljava/util/Map;)V

    .line 121
    :cond_2f8
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverSeat:I

    const-wide/16 v3, 0x402

    const-wide/16 v5, 0x403

    invoke-static/range {v1 .. v6}, Lioniq6/cpclimate/ClimateMap;->seat(Ljava/util/Map;IJJ)V

    .line 122
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerSeat:I

    const-wide/16 v3, 0x406

    const-wide/16 v5, 0x407

    invoke-static/range {v1 .. v6}, Lioniq6/cpclimate/ClimateMap;->seat(Ljava/util/Map;IJJ)V

    .line 123
    sget-boolean v2, Lioniq6/cpclimate/ClimateMap;->extras:Z

    if-eqz v2, :cond_362

    .line 124
    sget-boolean v2, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-nez v2, :cond_324

    .line 125
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->driverSeat:I

    const-wide/16 v3, 0x412

    const-wide/16 v5, 0x413

    invoke-static/range {v1 .. v6}, Lioniq6/cpclimate/ClimateMap;->ventSeat(Ljava/util/Map;IJJ)V

    .line 126
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->passengerSeat:I

    const-wide/16 v3, 0x416

    const-wide/16 v5, 0x417

    invoke-static/range {v1 .. v6}, Lioniq6/cpclimate/ClimateMap;->ventSeat(Ljava/util/Map;IJJ)V

    .line 128
    :cond_324
    invoke-static {}, Lioniq6/cpclimate/ClimateMap;->rowRear()Z

    move-result v2

    if-eqz v2, :cond_33a

    .line 130
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearLeftSeat:I

    iget v3, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearRightSeat:I

    invoke-static {v2, v3}, Lioniq6/cpclimate/ClimateMap;->warmer(II)I

    move-result v2

    const-wide/16 v3, 0x40a

    const-wide/16 v5, 0x40b

    invoke-static/range {v1 .. v6}, Lioniq6/cpclimate/ClimateMap;->rearSeat(Ljava/util/Map;IJJ)V

    goto :goto_34c

    .line 132
    :cond_33a
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearLeftSeat:I

    const-wide/16 v3, 0x40a

    const-wide/16 v5, 0x40b

    invoke-static/range {v1 .. v6}, Lioniq6/cpclimate/ClimateMap;->rearSeat(Ljava/util/Map;IJJ)V

    .line 133
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->rearRightSeat:I

    const-wide/16 v3, 0x40e

    const-wide/16 v5, 0x40f

    invoke-static/range {v1 .. v6}, Lioniq6/cpclimate/ClimateMap;->rearSeat(Ljava/util/Map;IJJ)V

    .line 135
    :goto_34c
    iget v2, v0, Lioniq6/cpclimate/ClimateMap$Reading;->wheel:I

    if-ltz v2, :cond_362

    const-wide/16 v2, 0x23c

    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    iget v0, v0, Lioniq6/cpclimate/ClimateMap$Reading;->wheel:I

    if-lez v0, :cond_35b

    move-wide v7, v9

    :cond_35b
    invoke-static {v7, v8}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-interface {v1, v2, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_362
    return-object v1
.end method

.method static toFahrenheit(D)I
    .registers 4

    const-wide v0, 0x3ffccccccccccccdL    # 1.8

    mul-double p0, p0, v0

    const-wide/high16 v0, 0x4040000000000000L    # 32.0

    add-double/2addr p0, v0

    .line 534
    invoke-static {p0, p1}, Ljava/lang/Math;->round(D)J

    move-result-wide p0

    const-wide/16 v0, 0x5a

    invoke-static {v0, v1, p0, p1}, Ljava/lang/Math;->min(JJ)J

    move-result-wide p0

    const-wide/16 v0, 0x3e

    invoke-static {v0, v1, p0, p1}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p0

    long-to-int p1, p0

    return p1
.end method

.method static ventSeat(IZLjava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Lioniq6/cpclimate/ClimateMap$Command;
    .registers 10

    const/4 v0, 0x0

    const-wide/16 v1, 0x0

    if-eqz p1, :cond_1f

    .line 522
    instance-of p1, p2, Ljava/lang/Boolean;

    if-nez p1, :cond_a

    return-object v0

    .line 523
    :cond_a
    check-cast p2, Ljava/lang/Boolean;

    invoke-virtual {p2}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p1

    if-eqz p1, :cond_1d

    const-wide/16 p1, 0x1

    invoke-static {p3, p1, p2}, Lioniq6/cpclimate/ClimateMap;->number(Ljava/lang/Object;J)J

    move-result-wide v3

    invoke-static {p1, p2, v3, v4}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p1

    goto :goto_34

    :cond_1d
    move-wide p1, v1

    goto :goto_34

    .line 525
    :cond_1f
    instance-of p1, p2, Ljava/lang/Long;

    if-nez p1, :cond_24

    return-object v0

    .line 526
    :cond_24
    check-cast p2, Ljava/lang/Long;

    invoke-virtual {p2}, Ljava/lang/Long;->longValue()J

    move-result-wide p1

    const-wide/16 v3, 0x3

    invoke-static {v3, v4, p1, p2}, Ljava/lang/Math;->min(JJ)J

    move-result-wide p1

    invoke-static {v1, v2, p1, p2}, Ljava/lang/Math;->max(JJ)J

    move-result-wide p1

    :goto_34
    const/4 p3, 0x0

    const/4 v3, 0x2

    cmp-long v4, p1, v1

    if-nez v4, :cond_49

    .line 528
    invoke-static {p4, v1, v2}, Lioniq6/cpclimate/ClimateMap;->number(Ljava/lang/Object;J)J

    move-result-wide p1

    cmp-long p4, p1, v1

    if-lez p4, :cond_43

    return-object v0

    :cond_43
    new-instance p1, Lioniq6/cpclimate/ClimateMap$Command;

    invoke-direct {p1, v3, p0, v3, p3}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    return-object p1

    .line 529
    :cond_49
    new-instance p4, Lioniq6/cpclimate/ClimateMap$Command;

    long-to-int p2, p1

    add-int/2addr p2, v3

    invoke-direct {p4, v3, p0, p2, p3}, Lioniq6/cpclimate/ClimateMap$Command;-><init>(IIII)V

    return-object p4
.end method

.method static ventSeat(Ljava/util/Map;IJJ)V
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;IJJ)V"
        }
    .end annotation

    const-wide/16 v0, 0x0

    packed-switch p1, :pswitch_data_2e

    return-void

    :pswitch_6
    const-wide/16 v2, 0x3

    goto :goto_10

    :pswitch_9
    const-wide/16 v2, 0x2

    goto :goto_10

    :pswitch_c
    const-wide/16 v2, 0x1

    goto :goto_10

    :pswitch_f
    move-wide v2, v0

    .line 150
    :goto_10
    invoke-static {p2, p3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p2

    invoke-interface {p0, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 151
    invoke-static {p4, p5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    cmp-long p2, v2, v0

    if-lez p2, :cond_25

    const/4 p2, 0x1

    goto :goto_26

    :cond_25
    const/4 p2, 0x0

    :goto_26
    invoke-static {p2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p2

    invoke-interface {p0, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-void

    :pswitch_data_2e
    .packed-switch 0x2
        :pswitch_f
        :pswitch_c
        :pswitch_9
        :pswitch_6
        :pswitch_f
        :pswitch_f
        :pswitch_f
    .end packed-switch
.end method

.method static vents(Ljava/util/Map;I)V
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;I)V"
        }
    .end annotation

    const-wide/16 v0, 0x230

    const-wide/16 v2, 0x226

    const/4 v4, 0x1

    if-eqz p1, :cond_51

    const/4 v5, 0x0

    if-eq p1, v4, :cond_1f

    const/4 v6, 0x2

    if-eq p1, v6, :cond_1d

    const/4 v6, 0x3

    if-eq p1, v6, :cond_1a

    const/4 v6, 0x4

    if-eq p1, v6, :cond_1a

    const/16 v4, 0xa

    if-eq p1, v4, :cond_18

    return-void

    :cond_18
    const/4 p1, 0x0

    goto :goto_1b

    :cond_1a
    const/4 p1, 0x1

    :goto_1b
    const/4 v4, 0x0

    goto :goto_20

    :cond_1d
    const/4 p1, 0x1

    goto :goto_20

    :cond_1f
    const/4 p1, 0x0

    :goto_20
    const-wide/16 v6, 0x225

    .line 187
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-static {v4}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v4

    invoke-interface {p0, v6, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v6, 0x22f

    .line 188
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-static {p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p1

    invoke-interface {p0, v4, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 189
    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-static {v5}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v2

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 190
    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-static {v5}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v0

    invoke-interface {p0, p1, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-void

    .line 177
    :cond_51
    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-static {v4}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v2

    invoke-interface {p0, p1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 178
    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-static {v4}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v0

    invoke-interface {p0, p1, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-void
.end method

.method static warmer(II)I
    .registers 10

    const/4 v0, 0x0

    const/4 v1, -0x1

    const/16 v2, 0x8

    const/4 v3, 0x1

    const/4 v4, 0x7

    const/4 v5, 0x2

    const/4 v6, 0x6

    if-ne p0, v6, :cond_c

    const/4 v7, 0x1

    goto :goto_18

    :cond_c
    if-eq p0, v4, :cond_17

    if-ne p0, v2, :cond_11

    goto :goto_17

    :cond_11
    if-ne p0, v5, :cond_15

    const/4 v7, 0x0

    goto :goto_18

    :cond_15
    const/4 v7, -0x1

    goto :goto_18

    :cond_17
    :goto_17
    const/4 v7, 0x2

    :goto_18
    if-ne p1, v6, :cond_1c

    const/4 v0, 0x1

    goto :goto_27

    :cond_1c
    if-eq p1, v4, :cond_26

    if-ne p1, v2, :cond_21

    goto :goto_26

    :cond_21
    if-ne p1, v5, :cond_24

    goto :goto_27

    :cond_24
    const/4 v0, -0x1

    goto :goto_27

    :cond_26
    :goto_26
    const/4 v0, 0x2

    :goto_27
    if-lt v7, v0, :cond_2a

    return p0

    :cond_2a
    return p1
.end method
