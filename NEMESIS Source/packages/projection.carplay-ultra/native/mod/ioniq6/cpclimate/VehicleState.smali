.class final Lioniq6/cpclimate/VehicleState;
.super Ljava/lang/Object;
.source "VehicleState.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/VehicleState$Out;,
        Lioniq6/cpclimate/VehicleState$Car;
    }
.end annotation


# static fields
.field static final AMBIENT_LINE:J = 0x519L

.field static final AMBIENT_VALUE:J = 0x51cL

.field static final AUTO_CLIMATE:J = 0x212L

.field static final COMPRESSOR:J = 0x203L

.field static final DRIVER_TARGET:J = 0x208L

.field static final EXTERIOR_STYLE:J = 0x303L

.field static final FAN_AUTO:J = 0x20eL

.field static final FAN_LEVEL:J = 0x20dL

.field static final FAN_ON:J = 0x20cL

.field static final HIGH:I = 0x1

.field static final HISTORY:J = 0xe00L

.field static final HISTORY_SLOTS:I = 0xa

.field static final HOLD_MS:J = 0x9c4L

.field static final HVAC_ON:J = 0x202L

.field static final INTERIOR_STYLE:J = 0x302L

.field static final LEVELLED:[[J

.field static final MAX_AC:J = 0x204L

.field static final MUTE:J = 0x905L

.field private static final NONE:Ljava/lang/Object;

.field static final NORMAL:I = 0x0

.field static final NOW_PLAYING_SOURCE:J = 0x1102L

.field static final NO_SUCH_COMMAND:J = -0x1a4fL

.field static final NO_VALUE:J = -0x1a47L

.field static final PASSENGER_TARGET:J = 0x216L

.field static final PLUGIN_ID:J = 0x0L

.field static final REAR_ZONE:J = 0x23dL

.field static final REAR_ZONE_ON:J = 0x23eL

.field static final RECIRCULATION:J = 0x210L

.field static final REPEATS:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Integer;",
            ">;"
        }
    .end annotation
.end field

.field static final TEMPERATURE_LO:D = 16.0

.field static final TEMPORARY_ZONE:J = 0xc0dL

.field static final VARIANT_SERVICE:J = 0x301L

.field static final VEHICLE_LAYOUT:J = 0x304L

.field static final VENTS:[J

.field static final VENT_KEYS:[J

.field static final VERSION_LINE:J = 0x501L

.field static final VOLUME:J = 0x902L

.field static final WHEEL_HOLD_MS:J = 0x1f40L

.field static final WRITTEN:J = 0x0L

.field static final ZONES_SYNCED:J = 0x21aL

.field static final ZONE_ON_SERVICES:[J

.field static volatile ambientTest:Z

.field static volatile changedVersions:Ljava/lang/String;

.field static volatile coolingLayout:Z

.field static volatile coolingMin:J

.field static volatile extras:Z

.field static volatile rearZone:Z

.field static volatile rowRear:Z

.field static volatile twoRear:Z

.field static volatile variant:Ljava/lang/String;

.field static volatile ventCard:Ljava/lang/String;

.field static volatile wheelHeater:Z

.field static volatile zonePower:Z


# instance fields
.field private final accessories:Lioniq6/cpclimate/OpackCodec$Raw;

.field private beforeMaxAc:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "[",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation
.end field

.field volatile car:Lioniq6/cpclimate/VehicleState$Car;

.field private final controls:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field final followed:Ljava/util/TreeSet;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/TreeSet<",
            "Ljava/lang/Long;",
            ">;"
        }
    .end annotation
.end field

.field private final heldSince:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Long;",
            ">;"
        }
    .end annotation
.end field

.field private final names:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private final notifiers:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Long;",
            ">;"
        }
    .end annotation
.end field

.field final out:Lioniq6/cpclimate/VsChannel$Log;

.field private final resume:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation
.end field

.field private final shared:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/Long;",
            ">;"
        }
    .end annotation
.end field

.field volatile startedAt:J

.field final values:Ljava/util/TreeMap;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/TreeMap<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation
.end field

.field private final writable:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/Long;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method static constructor <clinit>()V
    .registers 7

    const/4 v0, 0x2

    .line 31
    new-array v1, v0, [J

    fill-array-data v1, :array_58

    sput-object v1, Lioniq6/cpclimate/VehicleState;->VENTS:[J

    .line 34
    new-array v1, v0, [J

    fill-array-data v1, :array_64

    new-array v2, v0, [J

    fill-array-data v2, :array_70

    new-array v3, v0, [J

    fill-array-data v3, :array_7c

    const/4 v4, 0x3

    new-array v5, v4, [[J

    const/4 v6, 0x0

    aput-object v1, v5, v6

    const/4 v1, 0x1

    aput-object v2, v5, v1

    aput-object v3, v5, v0

    sput-object v5, Lioniq6/cpclimate/VehicleState;->LEVELLED:[[J

    .line 78
    const-string v2, ""

    sput-object v2, Lioniq6/cpclimate/VehicleState;->variant:Ljava/lang/String;

    .line 299
    sput-boolean v1, Lioniq6/cpclimate/VehicleState;->wheelHeater:Z

    .line 305
    sput-boolean v1, Lioniq6/cpclimate/VehicleState;->rearZone:Z

    .line 334
    sput-boolean v1, Lioniq6/cpclimate/VehicleState;->zonePower:Z

    .line 336
    new-array v1, v4, [J

    fill-array-data v1, :array_88

    sput-object v1, Lioniq6/cpclimate/VehicleState;->ZONE_ON_SERVICES:[J

    const-wide/16 v1, -0x3

    .line 431
    sput-wide v1, Lioniq6/cpclimate/VehicleState;->coolingMin:J

    .line 448
    const-string v1, "driver"

    sput-object v1, Lioniq6/cpclimate/VehicleState;->ventCard:Ljava/lang/String;

    .line 449
    new-array v0, v0, [J

    fill-array-data v0, :array_98

    sput-object v0, Lioniq6/cpclimate/VehicleState;->VENT_KEYS:[J

    .line 676
    const-string v0, "none"

    sput-object v0, Lioniq6/cpclimate/VehicleState;->changedVersions:Ljava/lang/String;

    .line 944
    new-instance v0, Ljava/lang/Object;

    invoke-direct {v0}, Ljava/lang/Object;-><init>()V

    sput-object v0, Lioniq6/cpclimate/VehicleState;->NONE:Ljava/lang/Object;

    .line 1132
    new-instance v0, Ljava/util/HashMap;

    invoke-direct {v0}, Ljava/util/HashMap;-><init>()V

    sput-object v0, Lioniq6/cpclimate/VehicleState;->REPEATS:Ljava/util/Map;

    return-void

    nop

    :array_58
    .array-data 8
        0x224
        0x22e
    .end array-data

    :array_64
    .array-data 8
        0x402
        0x403
    .end array-data

    :array_70
    .array-data 8
        0x406
        0x407
    .end array-data

    :array_7c
    .array-data 8
        0x20d
        0x20c
    .end array-data

    :array_88
    .array-data 8
        0x233
        0x236
        0x23d
    .end array-data

    :array_98
    .array-data 8
        0x228
        0x232
    .end array-data
.end method

.method constructor <init>(Lioniq6/cpclimate/VsChannel$Log;)V
    .registers 27

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    .line 532
    invoke-direct {v0}, Ljava/lang/Object;-><init>()V

    .line 63
    new-instance v2, Ljava/util/HashMap;

    invoke-direct {v2}, Ljava/util/HashMap;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->heldSince:Ljava/util/Map;

    .line 67
    new-instance v2, Ljava/util/TreeMap;

    invoke-direct {v2}, Ljava/util/TreeMap;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    .line 68
    new-instance v2, Ljava/util/TreeSet;

    invoke-direct {v2}, Ljava/util/TreeSet;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->followed:Ljava/util/TreeSet;

    .line 69
    new-instance v2, Ljava/util/HashMap;

    invoke-direct {v2}, Ljava/util/HashMap;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->resume:Ljava/util/Map;

    .line 71
    new-instance v2, Ljava/util/HashSet;

    invoke-direct {v2}, Ljava/util/HashSet;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->writable:Ljava/util/Set;

    new-instance v2, Ljava/util/HashSet;

    invoke-direct {v2}, Ljava/util/HashSet;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->shared:Ljava/util/Set;

    .line 72
    new-instance v2, Ljava/util/HashMap;

    invoke-direct {v2}, Ljava/util/HashMap;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->notifiers:Ljava/util/Map;

    .line 73
    new-instance v2, Ljava/util/HashMap;

    invoke-direct {v2}, Ljava/util/HashMap;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    .line 74
    new-instance v2, Ljava/util/HashMap;

    invoke-direct {v2}, Ljava/util/HashMap;-><init>()V

    iput-object v2, v0, Lioniq6/cpclimate/VehicleState;->controls:Ljava/util/Map;

    .line 533
    iput-object v1, v0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    .line 534
    sget-object v2, Lioniq6/cpclimate/VsData;->VALUES:[Ljava/lang/String;

    invoke-static {v2}, Lioniq6/cpclimate/VsData;->bytes([Ljava/lang/String;)[B

    move-result-object v2

    invoke-static {v2}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/Map;

    .line 535
    invoke-interface {v2}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object v2

    invoke-interface {v2}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :goto_5c
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_7a

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/Map$Entry;

    iget-object v4, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-interface {v3}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v5

    invoke-static {v5}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v5

    invoke-interface {v3}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v3

    invoke-virtual {v4, v5, v3}, Ljava/util/TreeMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_5c

    .line 536
    :cond_7a
    sget-object v2, Lioniq6/cpclimate/VsData;->WRITABLE:[I

    array-length v3, v2

    const/4 v5, 0x0

    :goto_7e
    if-ge v5, v3, :cond_8f

    aget v6, v2, v5

    iget-object v7, v0, Lioniq6/cpclimate/VehicleState;->writable:Ljava/util/Set;

    int-to-long v8, v6

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v7, v6}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    add-int/lit8 v5, v5, 0x1

    goto :goto_7e

    .line 537
    :cond_8f
    sget-object v2, Lioniq6/cpclimate/VsData;->SHARED:[I

    array-length v3, v2

    const/4 v5, 0x0

    :goto_93
    if-ge v5, v3, :cond_a4

    aget v6, v2, v5

    iget-object v7, v0, Lioniq6/cpclimate/VehicleState;->shared:Ljava/util/Set;

    int-to-long v8, v6

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v7, v6}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    add-int/lit8 v5, v5, 0x1

    goto :goto_93

    :cond_a4
    const/4 v2, 0x0

    .line 538
    :goto_a5
    sget-object v3, Lioniq6/cpclimate/VsData;->NOTIFIERS:[I

    array-length v3, v3

    if-ge v2, v3, :cond_c6

    iget-object v3, v0, Lioniq6/cpclimate/VehicleState;->notifiers:Ljava/util/Map;

    sget-object v5, Lioniq6/cpclimate/VsData;->NOTIFIERS:[I

    aget v5, v5, v2

    int-to-long v5, v5

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    sget-object v6, Lioniq6/cpclimate/VsData;->NOTIFIERS:[I

    add-int/lit8 v7, v2, 0x1

    aget v6, v6, v7

    int-to-long v6, v6

    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v3, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v2, v2, 0x2

    goto :goto_a5

    :cond_c6
    const/4 v2, 0x0

    .line 539
    :goto_c7
    sget-object v3, Lioniq6/cpclimate/VsData;->NAME_IIDS:[I

    array-length v3, v3

    if-ge v2, v3, :cond_e1

    iget-object v3, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    sget-object v5, Lioniq6/cpclimate/VsData;->NAME_IIDS:[I

    aget v5, v5, v2

    int-to-long v5, v5

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    sget-object v6, Lioniq6/cpclimate/VsData;->NAMES:[Ljava/lang/String;

    aget-object v6, v6, v2

    invoke-interface {v3, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v2, v2, 0x1

    goto :goto_c7

    :cond_e1
    const/4 v2, 0x0

    .line 540
    :goto_e2
    sget-object v3, Lioniq6/cpclimate/VsData;->CONTROL_IIDS:[I

    array-length v3, v3

    if-ge v2, v3, :cond_fc

    iget-object v3, v0, Lioniq6/cpclimate/VehicleState;->controls:Ljava/util/Map;

    sget-object v5, Lioniq6/cpclimate/VsData;->CONTROL_IIDS:[I

    aget v5, v5, v2

    int-to-long v5, v5

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    sget-object v6, Lioniq6/cpclimate/VsData;->CONTROL_NAMES:[Ljava/lang/String;

    aget-object v6, v6, v2

    invoke-interface {v3, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v2, v2, 0x1

    goto :goto_e2

    .line 541
    :cond_fc
    sget-object v2, Lioniq6/cpclimate/VsData;->ACCESSORIES:[Ljava/lang/String;

    invoke-static {v2}, Lioniq6/cpclimate/VsData;->bytes([Ljava/lang/String;)[B

    move-result-object v2

    .line 543
    invoke-static {v2}, Lioniq6/cpclimate/VehicleState;->withoutCurrentSource([B)[B

    move-result-object v2

    .line 544
    iget-object v3, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    const-wide/16 v5, 0x1102

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    const-string v6, ""

    invoke-virtual {v3, v5, v6}, Ljava/util/TreeMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 545
    sget-boolean v3, Lioniq6/cpclimate/VehicleState;->ambientTest:Z

    if-eqz v3, :cond_163

    .line 547
    invoke-static {}, Lioniq6/cpclimate/CarClimate;->ambientHex()Ljava/lang/String;

    move-result-object v3

    if-nez v3, :cond_11f

    .line 548
    const-string v3, "#FFFFFF"

    .line 549
    :cond_11f
    iget-object v5, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {v2, v3, v5}, Lioniq6/cpclimate/VehicleState;->withAmbientTest([BLjava/lang/String;Ljava/util/Map;)[B

    move-result-object v5

    if-eqz v5, :cond_15e

    .line 552
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->writable:Ljava/util/Set;

    const-wide/16 v6, 0x51c

    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v2, v8}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    .line 553
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->shared:Ljava/util/Set;

    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v2, v8}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    .line 554
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    const-string v7, "ambientColor"

    invoke-interface {v2, v6, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 555
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v6, "VS ambient light test setting added (value 1308, "

    invoke-direct {v2, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, ")"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    move-object v2, v5

    goto :goto_163

    .line 557
    :cond_15e
    const-string v3, "VS ambient light test not added: no version line to copy"

    invoke-interface {v1, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 560
    :cond_163
    :goto_163
    sget-boolean v3, Lioniq6/cpclimate/VehicleState;->extras:Z

    if-eqz v3, :cond_2ce

    .line 561
    iget-object v3, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {v2, v3}, Lioniq6/cpclimate/VehicleState;->withExtras([BLjava/util/Map;)[B

    move-result-object v3

    if-eqz v3, :cond_2c9

    .line 564
    sget-boolean v2, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v2, :cond_17d

    sget-boolean v2, Lioniq6/cpclimate/VehicleState;->rowRear:Z

    if-eqz v2, :cond_17d

    sget-boolean v2, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-nez v2, :cond_17d

    const/4 v2, 0x1

    goto :goto_17e

    :cond_17d
    const/4 v2, 0x0

    :goto_17e
    const/16 v6, 0x8

    const/4 v7, 0x7

    const/4 v8, 0x6

    const/16 v9, 0x9

    const-wide/16 v10, 0x40b

    const-wide/16 v12, 0x40a

    const/4 v14, 0x5

    const/4 v15, 0x4

    const-wide/16 v16, 0x23c

    const/16 v18, 0x0

    const/4 v4, 0x3

    const/16 v19, 0x2

    if-eqz v2, :cond_19e

    const/16 v20, 0x1

    .line 566
    new-array v5, v4, [J

    aput-wide v12, v5, v18

    aput-wide v10, v5, v20

    aput-wide v16, v5, v19

    goto :goto_1d1

    :cond_19e
    const/16 v20, 0x1

    .line 567
    sget-boolean v5, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    const-wide/16 v21, 0x40f

    const-wide/16 v23, 0x40e

    if-eqz v5, :cond_1b5

    .line 568
    new-array v5, v14, [J

    aput-wide v12, v5, v18

    aput-wide v10, v5, v20

    aput-wide v23, v5, v19

    aput-wide v21, v5, v4

    aput-wide v16, v5, v15

    goto :goto_1d1

    .line 570
    :cond_1b5
    new-array v5, v9, [J

    aput-wide v12, v5, v18

    aput-wide v10, v5, v20

    aput-wide v23, v5, v19

    aput-wide v21, v5, v4

    const-wide/16 v10, 0x412

    aput-wide v10, v5, v15

    const-wide/16 v10, 0x413

    aput-wide v10, v5, v14

    const-wide/16 v10, 0x416

    aput-wide v10, v5, v8

    const-wide/16 v10, 0x417

    aput-wide v10, v5, v7

    aput-wide v16, v5, v6

    .line 573
    :goto_1d1
    const-string v10, "steeringWheelHeatingLevel"

    if-eqz v2, :cond_1e2

    .line 574
    new-array v4, v4, [Ljava/lang/String;

    const-string v6, "rearSeatsHeatingLevel"

    aput-object v6, v4, v18

    const-string v6, "rearSeatsHeatingOn"

    aput-object v6, v4, v20

    aput-object v10, v4, v19

    goto :goto_21b

    .line 575
    :cond_1e2
    sget-boolean v11, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    const-string v12, "rearRightSeatHeatingLevel"

    const-string v13, "rearLeftSeatHeatingOn"

    const-string v21, "rearLeftSeatHeatingLevel"

    if-eqz v11, :cond_1fc

    .line 576
    new-array v6, v14, [Ljava/lang/String;

    aput-object v21, v6, v18

    aput-object v13, v6, v20

    aput-object v12, v6, v19

    const-string v7, "rearRightSeatHeatingOn"

    aput-object v7, v6, v4

    aput-object v10, v6, v15

    move-object v4, v6

    goto :goto_21b

    .line 578
    :cond_1fc
    new-array v9, v9, [Ljava/lang/String;

    aput-object v21, v9, v18

    aput-object v13, v9, v20

    aput-object v12, v9, v19

    const-string v11, "rearRightSeatHeatingOn"

    aput-object v11, v9, v4

    const-string v4, "driverSeatFanLevel"

    aput-object v4, v9, v15

    const-string v4, "driverSeatFanOn"

    aput-object v4, v9, v14

    const-string v4, "passengerSeatFanLevel"

    aput-object v4, v9, v8

    const-string v4, "passengerSeatFanOn"

    aput-object v4, v9, v7

    aput-object v10, v9, v6

    move-object v4, v9

    :goto_21b
    const/4 v6, 0x0

    .line 580
    :goto_21c
    array-length v7, v5

    if-ge v6, v7, :cond_250

    .line 581
    sget-boolean v7, Lioniq6/cpclimate/VehicleState;->wheelHeater:Z

    if-nez v7, :cond_22a

    aget-wide v7, v5, v6

    cmp-long v9, v7, v16

    if-nez v9, :cond_22a

    goto :goto_24d

    .line 582
    :cond_22a
    iget-object v7, v0, Lioniq6/cpclimate/VehicleState;->writable:Ljava/util/Set;

    aget-wide v8, v5, v6

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v7, v8}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    .line 583
    iget-object v7, v0, Lioniq6/cpclimate/VehicleState;->shared:Ljava/util/Set;

    aget-wide v8, v5, v6

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v7, v8}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    .line 584
    iget-object v7, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    aget-wide v8, v5, v6

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    aget-object v9, v4, v6

    invoke-interface {v7, v8, v9}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :goto_24d
    add-int/lit8 v6, v6, 0x1

    goto :goto_21c

    .line 586
    :cond_250
    sget-boolean v4, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v4, :cond_261

    iget-object v4, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    const-wide/16 v5, 0x23e

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    const-string v6, "rearZoneOn"

    invoke-interface {v4, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 587
    :cond_261
    sget-boolean v4, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v4, :cond_2af

    sget-boolean v4, Lioniq6/cpclimate/VehicleState;->rearZone:Z

    if-eqz v4, :cond_2af

    .line 588
    iget-object v4, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    const-wide/16 v5, 0x241

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    sget-boolean v6, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-eqz v6, :cond_278

    const-string v6, "rearLeftTemperatureOn"

    goto :goto_27a

    :cond_278
    const-string v6, "rearTemperatureOn"

    :goto_27a
    invoke-interface {v4, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 589
    iget-object v4, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    const-wide/16 v5, 0x242

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    sget-boolean v6, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-eqz v6, :cond_28c

    const-string v6, "rearLeftTargetTemperature"

    goto :goto_28e

    :cond_28c
    const-string v6, "rearTargetTemperature"

    :goto_28e
    invoke-interface {v4, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 590
    sget-boolean v4, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-eqz v4, :cond_2af

    .line 591
    iget-object v4, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    const-wide/16 v5, 0x246

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    const-string v6, "rearRightTemperatureOn"

    invoke-interface {v4, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 592
    iget-object v4, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    const-wide/16 v5, 0x247

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    const-string v6, "rearRightTargetTemperature"

    invoke-interface {v4, v5, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 595
    :cond_2af
    sget-boolean v4, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-eqz v4, :cond_2b6

    .line 596
    const-string v2, "VS extra controls added (layout D): rear left and right seat heat, each with its own read-only rear zone, front seat cooling levels -1..-3"

    goto :goto_2c4

    :cond_2b6
    if-eqz v2, :cond_2bb

    .line 598
    const-string v2, "VS extra controls added (layout C): rear seats\' heat as one seat_2ndRow control + rear zone, front seat cooling levels -1..-3, steering wheel heater"

    goto :goto_2c4

    .line 599
    :cond_2bb
    sget-boolean v2, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v2, :cond_2c2

    .line 600
    const-string v2, "VS extra controls added (layout B): rear seat heat + rear zone, front seat cooling levels -1..-3, steering wheel heater"

    goto :goto_2c4

    .line 601
    :cond_2c2
    const-string v2, "VS extra controls added (layout A): rear seat heat, front seat ventilation (SeatFan), steering wheel heater"

    .line 595
    :goto_2c4
    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    move-object v2, v3

    goto :goto_2ce

    .line 603
    :cond_2c9
    const-string v3, "VS extra controls not added: no seat heating or climate service to copy"

    invoke-interface {v1, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 606
    :cond_2ce
    :goto_2ce
    sget-object v3, Lioniq6/cpclimate/VehicleState;->variant:Ljava/lang/String;

    if-eqz v3, :cond_32e

    .line 607
    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v4

    if-nez v4, :cond_32e

    .line 608
    new-instance v4, Ljava/util/HashMap;

    invoke-direct {v4}, Ljava/util/HashMap;-><init>()V

    .line 609
    invoke-static {v2, v3, v4}, Lioniq6/cpclimate/VehicleState;->withVariant([BLjava/lang/String;Ljava/util/Map;)[B

    move-result-object v5

    .line 610
    const-string v6, "VS vehicle variant "

    if-eqz v5, :cond_31a

    .line 612
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-virtual {v2, v4}, Ljava/util/TreeMap;->putAll(Ljava/util/Map;)V

    .line 613
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    const-wide/16 v7, 0x303

    invoke-static {v7, v8}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    const-string v7, "exteriorStyle"

    invoke-interface {v2, v4, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 614
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    const-wide/16 v7, 0x304

    invoke-static {v7, v8}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    const-string v7, "vehicleLayout"

    invoke-interface {v2, v4, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 615
    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, " (exteriorStyle, interiorStyle, vehicleLayout)"

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    move-object v2, v5

    goto :goto_32e

    .line 617
    :cond_31a
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, " not set: no interiorStyle service"

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-interface {v1, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 620
    :cond_32e
    :goto_32e
    iget-object v3, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {v2, v3}, Lioniq6/cpclimate/VehicleState;->withHvacOn([BLjava/util/Map;)[B

    move-result-object v3

    if-eqz v3, :cond_35b

    .line 623
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->writable:Ljava/util/Set;

    const-wide/16 v4, 0x202

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v2, v6}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    .line 624
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->shared:Ljava/util/Set;

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-interface {v2, v6}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    .line 625
    iget-object v2, v0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    const-string v5, "hvacOn"

    invoke-interface {v2, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 626
    const-string v2, "VS climate system power (HVACOn, 514) added to the cabin"

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    move-object v2, v3

    .line 628
    :cond_35b
    sget-boolean v3, Lioniq6/cpclimate/VehicleState;->zonePower:Z

    if-nez v3, :cond_36b

    .line 629
    invoke-static {v2}, Lioniq6/cpclimate/VehicleState;->withoutZonePower([B)[B

    move-result-object v3

    if-eqz v3, :cond_36b

    .line 632
    const-string v2, "VS per-seat power services (ZoneOn) left out (test switch)"

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    move-object v2, v3

    .line 635
    :cond_36b
    sget-boolean v3, Lioniq6/cpclimate/VehicleState;->extras:Z

    if-eqz v3, :cond_378

    sget-boolean v3, Lioniq6/cpclimate/VehicleState;->wheelHeater:Z

    if-nez v3, :cond_378

    const-string v3, "VS steering wheel heater left out (test switch)"

    invoke-interface {v1, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 636
    :cond_378
    const-string v3, "passenger"

    sget-object v4, Lioniq6/cpclimate/VehicleState;->ventCard:Ljava/lang/String;

    invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_392

    .line 637
    const-string v3, "seat_front_right"

    iget-object v4, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {v2, v3, v4}, Lioniq6/cpclimate/VehicleState;->withVentKey([BLjava/lang/String;Ljava/util/Map;)[B

    move-result-object v3

    if-eqz v3, :cond_392

    .line 640
    const-string v2, "VS vent position buttons on the passenger\'s card"

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    move-object v2, v3

    .line 643
    :cond_392
    sget-boolean v3, Lioniq6/cpclimate/VehicleState;->extras:Z

    if-eqz v3, :cond_3ba

    sget-boolean v3, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v3, :cond_3ba

    sget-wide v3, Lioniq6/cpclimate/VehicleState;->coolingMin:J

    const-wide/16 v5, -0x3

    cmp-long v7, v3, v5

    if-eqz v7, :cond_3ba

    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "VS front seat cooling published from "

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-wide v4, Lioniq6/cpclimate/VehicleState;->coolingMin:J

    invoke-virtual {v3, v4, v5}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v4, " (test)"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-interface {v1, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 644
    :cond_3ba
    sget-object v3, Lioniq6/cpclimate/VsData;->ACCESSORIES:[Ljava/lang/String;

    invoke-static {v3}, Lioniq6/cpclimate/VsData;->bytes([Ljava/lang/String;)[B

    move-result-object v3

    invoke-static {v3, v2}, Lioniq6/cpclimate/VehicleState;->withVersions([B[B)[B

    move-result-object v3

    if-eqz v3, :cond_3da

    .line 647
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v4, "VS accessory versions: "

    invoke-direct {v2, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v4, Lioniq6/cpclimate/VehicleState;->changedVersions:Ljava/lang/String;

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    move-object v2, v3

    .line 649
    :cond_3da
    new-instance v1, Lioniq6/cpclimate/OpackCodec$Raw;

    invoke-direct {v1, v2}, Lioniq6/cpclimate/OpackCodec$Raw;-><init>([B)V

    iput-object v1, v0, Lioniq6/cpclimate/VehicleState;->accessories:Lioniq6/cpclimate/OpackCodec$Raw;

    return-void
.end method

.method private carBlanks(JLjava/util/Map;)V
    .registers 8
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 801
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/util/TreeMap;->containsKey(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_d

    goto :goto_5f

    .line 802
    :cond_d
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/util/TreeMap;->remove(Ljava/lang/Object;)Ljava/lang/Object;

    .line 803
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-interface {v0, v1}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_46

    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "VS car has no "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v2, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-interface {v2, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, " (climate off)"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-interface {v0, v1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 804
    :cond_46
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->followed:Ljava/util/TreeSet;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/util/TreeSet;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_5f

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    const-wide/16 v0, -0x1a47

    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p2

    invoke-interface {p3, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_5f
    :goto_5f
    return-void
.end method

.method private carSets(JLjava/lang/Object;Ljava/util/Map;)V
    .registers 9
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/lang/Object;",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 1029
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/util/TreeMap;->containsKey(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_1e

    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    invoke-static {v0, p3}, Lioniq6/cpclimate/VehicleState;->same(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_1e

    goto/16 :goto_bc

    .line 1030
    :cond_1e
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-interface {v0, v1}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_55

    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "VS car set "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v2, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-interface {v2, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v2, " to "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {p3}, Lioniq6/cpclimate/VehicleState;->shown(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-interface {v0, v1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 1031
    :cond_55
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v0, v1, p3}, Ljava/util/TreeMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 1032
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->followed:Ljava/util/TreeSet;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/util/TreeSet;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_71

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-interface {p4, v0, p3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 1033
    :cond_71
    iget-object p3, p0, Lioniq6/cpclimate/VehicleState;->notifiers:Ljava/util/Map;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-interface {p3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p3

    check-cast p3, Ljava/lang/Long;

    if-eqz p3, :cond_bc

    .line 1034
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-interface {v0, p1}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_bc

    .line 1035
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-virtual {p1, p3}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    invoke-static {p1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object p1

    if-nez p1, :cond_9a

    const-wide/16 p1, 0x0

    goto :goto_9e

    .line 1036
    :cond_9a
    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide p1

    :goto_9e
    const-wide/16 v0, 0x1

    add-long/2addr p1, v0

    const-wide/16 v0, 0x100

    rem-long/2addr p1, v0

    .line 1037
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v0, p3, v1}, Ljava/util/TreeMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 1038
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->followed:Ljava/util/TreeSet;

    invoke-virtual {v0, p3}, Ljava/util/TreeSet;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_bc

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-interface {p4, p3, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_bc
    :goto_bc
    return-void
.end method

.method private control(Ljava/util/Map;Ljava/lang/Object;)Ljava/util/Map;
    .registers 11
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 885
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 886
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    .line 887
    invoke-interface {p1}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p1

    invoke-interface {p1}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_12
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_8e

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/Map$Entry;

    .line 888
    invoke-interface {v2}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v3

    invoke-static {v3}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v3

    const/4 v4, 0x0

    if-nez v3, :cond_2b

    move-object v3, v4

    goto :goto_33

    .line 889
    :cond_2b
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->controls:Ljava/util/Map;

    invoke-interface {v5, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    :goto_33
    if-nez v3, :cond_63

    .line 891
    iget-object v3, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, "VS phone sent command "

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v2}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v5

    invoke-static {v5}, Lioniq6/cpclimate/VehicleState;->shown(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v5, ", the car has none such"

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-interface {v3, v4}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 892
    invoke-interface {v2}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v2

    const-wide/16 v3, -0x1a4f

    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-interface {v1, v2, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_12

    .line 896
    :cond_63
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v6, Ljava/lang/StringBuilder;

    const-string v7, "VS phone pressed "

    invoke-direct {v6, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, " "

    invoke-virtual {v6, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-interface {v2}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v3

    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->shown(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v6, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    invoke-interface {v5, v3}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 897
    invoke-interface {v2}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v2

    invoke-interface {v0, v2, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_12

    :cond_8e
    const/4 p1, 0x4

    .line 899
    new-array p1, p1, [Ljava/lang/Object;

    const-string v2, "command"

    const/4 v3, 0x0

    aput-object v2, p1, v3

    const-string v2, "controlResponse"

    const/4 v3, 0x1

    aput-object v2, p1, v3

    const-string v2, "transactionID"

    const/4 v3, 0x2

    aput-object v2, p1, v3

    const/4 v2, 0x3

    aput-object p2, p1, v2

    invoke-static {p1}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object p1

    .line 900
    invoke-interface {v0}, Ljava/util/Map;->isEmpty()Z

    move-result p2

    if-nez p2, :cond_b2

    const-string p2, "values"

    invoke-interface {p1, p2, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 901
    :cond_b2
    invoke-interface {v1}, Ljava/util/Map;->isEmpty()Z

    move-result p2

    if-nez p2, :cond_bd

    const-string p2, "errors"

    invoke-interface {p1, p2, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_bd
    return-object p1
.end method

.method static deepCopy(Ljava/lang/Object;)Ljava/lang/Object;
    .registers 4

    .line 154
    instance-of v0, p0, Ljava/util/Map;

    if-eqz v0, :cond_30

    .line 155
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 156
    check-cast p0, Ljava/util/Map;

    invoke-interface {p0}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p0

    invoke-interface {p0}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_13
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_2f

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/util/Map$Entry;

    invoke-interface {v1}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v2

    invoke-interface {v1}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/VehicleState;->deepCopy(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    invoke-interface {v0, v2, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_13

    :cond_2f
    return-object v0

    .line 159
    :cond_30
    instance-of v0, p0, Ljava/util/List;

    if-eqz v0, :cond_52

    .line 160
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 161
    check-cast p0, Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_3f
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_51

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/VehicleState;->deepCopy(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_3f

    :cond_51
    return-object v0

    :cond_52
    return-object p0
.end method

.method static varargs dict([Ljava/lang/Object;)Ljava/util/Map;
    .registers 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 1064
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    const/4 v1, 0x0

    .line 1065
    :goto_6
    array-length v2, p0

    if-ge v1, v2, :cond_15

    aget-object v2, p0, v1

    add-int/lit8 v3, v1, 0x1

    aget-object v3, p0, v3

    invoke-interface {v0, v2, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v1, v1, 0x2

    goto :goto_6

    :cond_15
    return-object v0
.end method

.method private static find(Ljava/util/Map;J)Ljava/lang/Object;
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;J)",
            "Ljava/lang/Object;"
        }
    .end annotation

    .line 937
    invoke-interface {p0}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p0

    invoke-interface {p0}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_8
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_2b

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/Map$Entry;

    .line 938
    invoke-interface {v0}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v1

    if-eqz v1, :cond_8

    .line 939
    invoke-virtual {v1}, Ljava/lang/Long;->longValue()J

    move-result-wide v1

    cmp-long v3, v1, p1

    if-nez v3, :cond_8

    invoke-interface {v0}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object p0

    return-object p0

    .line 941
    :cond_2b
    sget-object p0, Lioniq6/cpclimate/VehicleState;->NONE:Ljava/lang/Object;

    return-object p0
.end method

.method private follow(Ljava/util/List;Ljava/lang/Object;)Ljava/util/Map;
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 808
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 809
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    .line 810
    new-instance v2, Ljava/util/ArrayList;

    invoke-direct {v2}, Ljava/util/ArrayList;-><init>()V

    .line 811
    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :cond_13
    :goto_13
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_58

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    .line 812
    invoke-static {v4}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v4

    if-nez v4, :cond_24

    goto :goto_13

    .line 814
    :cond_24
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->followed:Ljava/util/TreeSet;

    invoke-virtual {v5, v4}, Ljava/util/TreeSet;->add(Ljava/lang/Object;)Z

    .line 815
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-virtual {v5, v4}, Ljava/util/TreeMap;->containsKey(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_3b

    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-virtual {v5, v4}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    invoke-interface {v0, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_44

    :cond_3b
    const-wide/16 v5, -0x1a47

    .line 816
    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    invoke-interface {v1, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 817
    :goto_44
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-interface {v5, v4}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_13

    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-interface {v5, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/lang/String;

    invoke-interface {v2, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_13

    .line 819
    :cond_58
    iget-object v3, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, "VS phone follows "

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {p1}, Ljava/util/List;->size()I

    move-result p1

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, " values ("

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {v2}, Lioniq6/cpclimate/VehicleState;->join(Ljava/util/List;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "), "

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-interface {v0}, Ljava/util/Map;->size()I

    move-result p1

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, " of them set"

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {v3, p1}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    const/4 p1, 0x6

    .line 820
    new-array p1, p1, [Ljava/lang/Object;

    const-string v2, "command"

    const/4 v3, 0x0

    aput-object v2, p1, v3

    const-string v2, "registerResponse"

    const/4 v3, 0x1

    aput-object v2, p1, v3

    const-string v2, "transactionID"

    const/4 v3, 0x2

    aput-object v2, p1, v3

    const/4 v2, 0x3

    aput-object p2, p1, v2

    const-string p2, "values"

    const/4 v2, 0x4

    aput-object p2, p1, v2

    const/4 p2, 0x5

    aput-object v0, p1, p2

    invoke-static {p1}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object p1

    .line 821
    invoke-interface {v1}, Ljava/util/Map;->isEmpty()Z

    move-result p2

    if-nez p2, :cond_b8

    const-string p2, "errors"

    invoke-interface {p1, p2, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_b8
    return-object p1
.end method

.method private followAuto(Ljava/util/Map;Ljava/util/Map;)V
    .registers 26
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    move-object/from16 v2, p2

    const-wide/16 v3, 0x212

    .line 993
    invoke-static {v1, v3, v4}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v5

    .line 994
    instance-of v6, v5, Ljava/lang/Boolean;

    const-wide/16 v7, 0x2

    const-wide/16 v9, 0x20e

    const/4 v11, 0x0

    .line 1002
    invoke-static {v11}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v12

    if-eqz v6, :cond_2a

    .line 995
    invoke-direct {v0, v9, v10, v5, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    .line 996
    sget-object v1, Lioniq6/cpclimate/VehicleState;->VENTS:[J

    array-length v3, v1

    :goto_1f
    if-ge v11, v3, :cond_80

    aget-wide v9, v1, v11

    add-long/2addr v9, v7

    invoke-direct {v0, v9, v10, v5, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    add-int/lit8 v11, v11, 0x1

    goto :goto_1f

    :cond_2a
    const-wide/16 v5, 0x20d

    .line 999
    invoke-static {v1, v5, v6}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v5

    sget-object v6, Lioniq6/cpclimate/VehicleState;->NONE:Ljava/lang/Object;

    const/4 v13, 0x1

    if-ne v5, v6, :cond_40

    const-wide/16 v14, 0x20c

    invoke-static {v1, v14, v15}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v5

    if-eq v5, v6, :cond_3e

    goto :goto_40

    :cond_3e
    const/4 v5, 0x0

    goto :goto_41

    :cond_40
    :goto_40
    const/4 v5, 0x1

    .line 1001
    :goto_41
    sget-object v6, Lioniq6/cpclimate/VehicleState;->VENTS:[J

    array-length v14, v6

    const/4 v15, 0x0

    const/16 v16, 0x0

    :goto_47
    if-ge v15, v14, :cond_63

    aget-wide v17, v6, v15

    const-wide/16 v19, 0x1

    move-wide/from16 v21, v7

    add-long v7, v17, v19

    invoke-static {v1, v7, v8}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v7

    sget-object v8, Lioniq6/cpclimate/VehicleState;->NONE:Ljava/lang/Object;

    if-eq v7, v8, :cond_5b

    const/4 v7, 0x1

    goto :goto_5c

    :cond_5b
    const/4 v7, 0x0

    :goto_5c
    or-int v16, v16, v7

    add-int/lit8 v15, v15, 0x1

    move-wide/from16 v7, v21

    goto :goto_47

    :cond_63
    move-wide/from16 v21, v7

    if-eqz v5, :cond_6a

    .line 1002
    invoke-direct {v0, v9, v10, v12, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    :cond_6a
    if-eqz v16, :cond_7b

    .line 1003
    sget-object v1, Lioniq6/cpclimate/VehicleState;->VENTS:[J

    array-length v6, v1

    :goto_6f
    if-ge v11, v6, :cond_7b

    aget-wide v7, v1, v11

    add-long v7, v7, v21

    invoke-direct {v0, v7, v8, v12, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    add-int/lit8 v11, v11, 0x1

    goto :goto_6f

    :cond_7b
    if-nez v5, :cond_81

    if-eqz v16, :cond_80

    goto :goto_81

    :cond_80
    return-void

    .line 1004
    :cond_81
    :goto_81
    invoke-direct {v0, v3, v4, v12, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    return-void
.end method

.method static get(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;
    .registers 3

    .line 1070
    instance-of v0, p0, Ljava/util/Map;

    if-eqz v0, :cond_b

    check-cast p0, Ljava/util/Map;

    invoke-interface {p0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    return-object p0

    :cond_b
    const/4 p0, 0x0

    return-object p0
.end method

.method static hasIid(Ljava/util/List;J)Z
    .registers 6
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Ljava/lang/Object;",
            ">;J)Z"
        }
    .end annotation

    .line 1084
    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_4
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_1e

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    .line 1085
    invoke-static {v0}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v0

    if-eqz v0, :cond_4

    .line 1086
    invoke-virtual {v0}, Ljava/lang/Long;->longValue()J

    move-result-wide v0

    cmp-long v2, v0, p1

    if-nez v2, :cond_4

    const/4 p0, 0x1

    return p0

    :cond_1e
    const/4 p0, 0x0

    return p0
.end method

.method static historySlot(I)J
    .registers 5

    mul-int/lit8 p0, p0, 0x8

    int-to-long v0, p0

    const-wide/16 v2, 0xe01

    add-long/2addr v0, v2

    return-wide v0
.end method

.method private historyUpdate()Ljava/util/List;
    .registers 19
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Lioniq6/cpclimate/VehicleState$Out;",
            ">;"
        }
    .end annotation

    .line 907
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    const/4 v2, 0x0

    :goto_6
    const/16 v3, 0xa

    if-ge v2, v3, :cond_b7

    .line 909
    invoke-static {v2}, Lioniq6/cpclimate/VehicleState;->historySlot(I)J

    move-result-wide v4

    const-wide/16 v6, 0x1

    add-long/2addr v6, v4

    .line 910
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    const-wide/16 v7, 0x2

    add-long/2addr v7, v4

    invoke-static {v7, v8}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    const-wide/16 v8, 0x3

    add-long/2addr v8, v4

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    const-wide/16 v9, 0x0

    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v11

    const-wide/16 v12, 0x4

    add-long/2addr v12, v4

    invoke-static {v12, v13}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v12

    const-wide/16 v13, 0x5

    add-long/2addr v13, v4

    invoke-static {v13, v14}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v13

    invoke-static {v9, v10}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    const-wide/16 v14, 0x6

    add-long/2addr v14, v4

    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v10

    const/4 v14, 0x1

    invoke-static {v14}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v15

    const-wide/16 v16, 0x7

    add-long v4, v4, v16

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-static {v14}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v5

    const/16 v16, 0x0

    const/16 v1, 0xe

    const/16 v17, 0xa

    new-array v3, v1, [Ljava/lang/Object;

    aput-object v6, v3, v16

    const-string v6, ""

    aput-object v6, v3, v14

    const/4 v14, 0x2

    aput-object v7, v3, v14

    const/4 v7, 0x3

    aput-object v6, v3, v7

    const/4 v7, 0x4

    aput-object v8, v3, v7

    const/4 v7, 0x5

    aput-object v11, v3, v7

    const/4 v7, 0x6

    aput-object v12, v3, v7

    const/4 v7, 0x7

    aput-object v6, v3, v7

    const/16 v6, 0x8

    aput-object v13, v3, v6

    const/16 v6, 0x9

    aput-object v9, v3, v6

    aput-object v10, v3, v17

    const/16 v6, 0xb

    aput-object v15, v3, v6

    const/16 v6, 0xc

    aput-object v4, v3, v6

    const/16 v4, 0xd

    aput-object v5, v3, v4

    .line 911
    new-instance v4, Ljava/util/LinkedHashMap;

    invoke-direct {v4}, Ljava/util/LinkedHashMap;-><init>()V

    const/4 v5, 0x0

    :goto_8f
    if-ge v5, v1, :cond_aa

    move-object/from16 v6, p0

    .line 913
    iget-object v7, v6, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    aget-object v8, v3, v5

    check-cast v8, Ljava/lang/Long;

    add-int/lit8 v9, v5, 0x1

    aget-object v10, v3, v9

    invoke-virtual {v7, v8, v10}, Ljava/util/TreeMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 914
    aget-object v7, v3, v5

    aget-object v8, v3, v9

    invoke-interface {v4, v7, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v5, v5, 0x2

    goto :goto_8f

    :cond_aa
    move-object/from16 v6, p0

    .line 916
    invoke-static {v4}, Lioniq6/cpclimate/VehicleState;->updateNotify(Ljava/util/Map;)Lioniq6/cpclimate/VehicleState$Out;

    move-result-object v1

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    add-int/lit8 v2, v2, 0x1

    goto/16 :goto_6

    :cond_b7
    move-object/from16 v6, p0

    return-object v0
.end method

.method static join(Ljava/util/List;)Ljava/lang/String;
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;)",
            "Ljava/lang/String;"
        }
    .end annotation

    .line 1114
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    .line 1115
    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_9
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_27

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/String;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->length()I

    move-result v2

    if-nez v2, :cond_1e

    const-string v2, ""

    goto :goto_20

    :cond_1e
    const-string v2, " "

    :goto_20
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_9

    .line 1116
    :cond_27
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private keepZonesSynced(Ljava/util/Map;Ljava/util/Map;)V
    .registers 9
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 962
    sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    iget-object v1, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    const-wide/16 v2, 0x21a

    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-virtual {v1, v4}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_15

    goto :goto_49

    :cond_15
    const-wide/16 v0, 0x216

    .line 963
    invoke-static {p1, v0, v1}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v4

    sget-object v5, Lioniq6/cpclimate/VehicleState;->NONE:Ljava/lang/Object;

    if-eq v4, v5, :cond_2e

    invoke-static {p1, v2, v3}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object p1

    if-ne p1, v5, :cond_2e

    const/4 p1, 0x0

    .line 964
    invoke-static {p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p1

    invoke-direct {p0, v2, v3, p1, p2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    return-void

    .line 965
    :cond_2e
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    const-wide/16 v2, 0x208

    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-virtual {p1, v4}, Ljava/util/TreeMap;->containsKey(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_49

    .line 966
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    invoke-virtual {p1, v2}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    invoke-direct {p0, v0, v1, p1, p2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    :cond_49
    :goto_49
    return-void
.end method

.method static list(Ljava/lang/Object;)Ljava/util/List;
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/List<",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 1075
    instance-of v0, p0, Ljava/util/List;

    if-eqz v0, :cond_7

    check-cast p0, Ljava/util/List;

    return-object p0

    :cond_7
    new-instance p0, Ljava/util/ArrayList;

    invoke-direct {p0}, Ljava/util/ArrayList;-><init>()V

    return-object p0
.end method

.method static map(Ljava/lang/Object;)Ljava/util/Map;
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 1080
    instance-of v0, p0, Ljava/util/Map;

    if-eqz v0, :cond_7

    check-cast p0, Ljava/util/Map;

    return-object p0

    :cond_7
    new-instance p0, Ljava/util/LinkedHashMap;

    invoke-direct {p0}, Ljava/util/LinkedHashMap;-><init>()V

    return-object p0
.end method

.method private muteByVolume(Ljava/util/Map;Ljava/util/Map;)V
    .registers 14
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 947
    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    const-wide/16 v1, 0x902

    invoke-static {v1, v2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-virtual {v0, v3}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v0

    const-wide/16 v4, 0x0

    if-nez v0, :cond_16

    move-wide v6, v4

    goto :goto_1a

    .line 948
    :cond_16
    invoke-virtual {v0}, Ljava/lang/Long;->longValue()J

    move-result-wide v6

    :goto_1a
    const-wide/16 v8, 0x905

    .line 949
    invoke-static {p1, v8, v9}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v0

    invoke-static {p1, v1, v2}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object p1

    .line 950
    sget-object v10, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-virtual {v10, v0}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v10

    if-eqz v10, :cond_41

    cmp-long v10, v6, v4

    if-lez v10, :cond_41

    .line 951
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->resume:Ljava/util/Map;

    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-interface {p1, v3, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 952
    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-direct {p0, v1, v2, p1, p2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    return-void

    .line 953
    :cond_41
    sget-object v10, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-virtual {v10, v0}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v10

    if-eqz v10, :cond_66

    cmp-long v10, v6, v4

    if-nez v10, :cond_66

    .line 954
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->resume:Ljava/util/Map;

    invoke-interface {p1, v3}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_5c

    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->resume:Ljava/util/Map;

    invoke-interface {p1, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    goto :goto_62

    :cond_5c
    const-wide/16 v3, 0x32

    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    .line 955
    :goto_62
    invoke-direct {p0, v1, v2, p1, p2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    return-void

    .line 956
    :cond_66
    sget-object v1, Lioniq6/cpclimate/VehicleState;->NONE:Ljava/lang/Object;

    if-ne v0, v1, :cond_80

    instance-of v0, p1, Ljava/lang/Long;

    if-eqz v0, :cond_80

    check-cast p1, Ljava/lang/Long;

    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v0

    cmp-long p1, v0, v4

    if-lez p1, :cond_80

    const/4 p1, 0x0

    .line 957
    invoke-static {p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p1

    invoke-direct {p0, v8, v9, p1, p2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    :cond_80
    return-void
.end method

.method static often(Ljava/lang/String;)Z
    .registers 7

    .line 1124
    sget-object v0, Lioniq6/cpclimate/VehicleState;->REPEATS:Ljava/util/Map;

    monitor-enter v0

    .line 1125
    :try_start_3
    invoke-interface {v0, p0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/Integer;

    const/4 v2, 0x1

    if-nez v1, :cond_e

    const/4 v3, 0x1

    goto :goto_13

    .line 1126
    :cond_e
    invoke-virtual {v1}, Ljava/lang/Integer;->intValue()I

    move-result v3

    add-int/2addr v3, v2

    .line 1127
    :goto_13
    invoke-interface {v0}, Ljava/util/Map;->size()I

    move-result v4

    const/16 v5, 0x7d0

    if-lt v4, v5, :cond_1d

    if-eqz v1, :cond_24

    :cond_1d
    invoke-static {v3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v1

    invoke-interface {v0, p0, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_24
    const/4 p0, 0x3

    if-le v3, p0, :cond_2d

    .line 1128
    rem-int/lit16 v3, v3, 0x1f4

    if-nez v3, :cond_2c

    goto :goto_2d

    :cond_2c
    const/4 v2, 0x0

    :cond_2d
    :goto_2d
    monitor-exit v0

    return v2

    :catchall_2f
    move-exception p0

    .line 1129
    monitor-exit v0
    :try_end_31
    .catchall {:try_start_3 .. :try_end_31} :catchall_2f

    throw p0
.end method

.method private read(Ljava/util/List;Ljava/lang/Object;)Ljava/util/Map;
    .registers 9
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 826
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 827
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    .line 828
    new-instance v2, Ljava/util/ArrayList;

    invoke-direct {v2}, Ljava/util/ArrayList;-><init>()V

    .line 829
    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_13
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_53

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    .line 830
    invoke-static {v3}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v3

    if-nez v3, :cond_24

    goto :goto_13

    .line 832
    :cond_24
    iget-object v4, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-interface {v4, v3}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_37

    iget-object v4, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-interface {v4, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/lang/String;

    invoke-interface {v2, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 833
    :cond_37
    iget-object v4, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-virtual {v4, v3}, Ljava/util/TreeMap;->containsKey(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_49

    iget-object v4, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-virtual {v4, v3}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    invoke-interface {v0, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_13

    :cond_49
    const-wide/16 v4, -0x1a47

    .line 834
    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {v1, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_13

    .line 836
    :cond_53
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "VS phone reads "

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v2}, Lioniq6/cpclimate/VehicleState;->join(Ljava/util/List;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {p1, v2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    const/4 p1, 0x4

    .line 837
    new-array p1, p1, [Ljava/lang/Object;

    const-string v2, "command"

    const/4 v3, 0x0

    aput-object v2, p1, v3

    const-string v2, "readResponse"

    const/4 v3, 0x1

    aput-object v2, p1, v3

    const-string v2, "transactionID"

    const/4 v3, 0x2

    aput-object v2, p1, v3

    const/4 v2, 0x3

    aput-object p2, p1, v2

    invoke-static {p1}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object p1

    .line 838
    invoke-interface {v0}, Ljava/util/Map;->isEmpty()Z

    move-result p2

    if-nez p2, :cond_8e

    const-string p2, "values"

    invoke-interface {p1, p2, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 839
    :cond_8e
    invoke-interface {v1}, Ljava/util/Map;->isEmpty()Z

    move-result p2

    if-nez p2, :cond_99

    const-string p2, "errors"

    invoke-interface {p1, p2, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_99
    return-object p1
.end method

.method static rearTemperature(Ljava/util/Map;JLjava/lang/String;Ljava/util/Map;)Ljava/util/Map;
    .registers 16
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;J",
            "Ljava/lang/String;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 316
    invoke-static {p0}, Lioniq6/cpclimate/VehicleState;->deepCopy(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/util/Map;

    .line 317
    const-string v0, "iid"

    invoke-interface {p0, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/Long;->longValue()J

    move-result-wide v1

    sub-long v1, p1, v1

    .line 318
    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-interface {p0, v0, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 319
    const-string v3, "characteristics"

    invoke-interface {p0, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :cond_29
    :goto_29
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_76

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    .line 320
    check-cast v4, Ljava/util/Map;

    .line 321
    invoke-interface {v4, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    invoke-static {v5}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/Long;->longValue()J

    move-result-wide v5

    add-long/2addr v5, v1

    .line 322
    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-interface {v4, v0, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 323
    const-string v7, "writable"

    sget-object v8, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {v4, v7, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v7, 0x4

    add-long/2addr v7, p1

    .line 324
    const-string v9, "initialValue"

    cmp-long v10, v5, v7

    if-nez v10, :cond_64

    .line 325
    invoke-interface {v4, v9, p3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 326
    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {p4, v4, p3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_29

    .line 327
    :cond_64
    invoke-interface {v4, v9}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_29

    .line 328
    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    invoke-interface {v4, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    invoke-interface {p4, v5, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_29

    :cond_76
    return-object p0
.end method

.method static rearTemperature(Ljava/util/Map;Ljava/util/Map;)Ljava/util/Map;
    .registers 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    const-wide/16 v0, 0x240

    .line 310
    const-string v2, "seat_2ndRow"

    invoke-static {p0, v0, v1, v2, p1}, Lioniq6/cpclimate/VehicleState;->rearTemperature(Ljava/util/Map;JLjava/lang/String;Ljava/util/Map;)Ljava/util/Map;

    move-result-object p0

    return-object p0
.end method

.method static rearZone(Ljava/util/Map;Ljava/util/Map;)Ljava/util/Map;
    .registers 12
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 402
    invoke-static {p0}, Lioniq6/cpclimate/VehicleState;->deepCopy(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/util/Map;

    .line 403
    const-string v0, "iid"

    invoke-interface {p0, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/Long;->longValue()J

    move-result-wide v1

    const-wide/16 v3, 0x23d

    sub-long v1, v3, v1

    .line 404
    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-interface {p0, v0, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 405
    const-string v3, "characteristics"

    invoke-interface {p0, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :cond_2b
    :goto_2b
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_7b

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    .line 406
    check-cast v4, Ljava/util/Map;

    .line 407
    invoke-interface {v4, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    invoke-static {v5}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/Long;->longValue()J

    move-result-wide v5

    add-long/2addr v5, v1

    .line 408
    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-interface {v4, v0, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v7, 0x23e

    cmp-long v9, v5, v7

    if-nez v9, :cond_62

    .line 411
    sget-object v7, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    .line 412
    const-string v8, "writable"

    sget-object v9, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {v4, v8, v9}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 413
    const-string v8, "mutable"

    sget-object v9, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {v4, v8, v9}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_6c

    :cond_62
    const-wide/16 v7, 0x23f

    cmp-long v9, v5, v7

    if-nez v9, :cond_6b

    .line 415
    const-string v7, "seat_2ndRow"

    goto :goto_6c

    :cond_6b
    const/4 v7, 0x0

    :goto_6c
    if-eqz v7, :cond_2b

    .line 418
    const-string v8, "initialValue"

    invoke-interface {v4, v8, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 419
    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {p1, v4, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_2b

    :cond_7b
    return-object p0
.end method

.method private runMaxAc(Ljava/util/Map;Ljava/util/Map;)V
    .registers 20
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    move-object/from16 v2, p2

    const-wide/16 v3, 0x208

    .line 1008
    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    const-wide/high16 v4, 0x4030000000000000L    # 16.0

    invoke-static {v4, v5}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v4

    const/4 v5, 0x2

    new-array v6, v5, [Ljava/lang/Object;

    const/4 v7, 0x0

    .line 1010
    invoke-static {v7}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v8

    .line 1008
    aput-object v3, v6, v7

    const/4 v3, 0x1

    .line 1009
    invoke-static {v3}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v9

    .line 1008
    aput-object v4, v6, v3

    const-wide/16 v10, 0x216

    invoke-static {v10, v11}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v10

    new-array v11, v5, [Ljava/lang/Object;

    aput-object v10, v11, v7

    aput-object v4, v11, v3

    const-wide/16 v12, 0x203

    .line 1009
    invoke-static {v12, v13}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    new-array v10, v5, [Ljava/lang/Object;

    aput-object v4, v10, v7

    aput-object v9, v10, v3

    const-wide/16 v12, 0x210

    invoke-static {v12, v13}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    new-array v12, v5, [Ljava/lang/Object;

    aput-object v4, v12, v7

    aput-object v9, v12, v3

    const-wide/16 v13, 0x20d

    invoke-static {v13, v14}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    const-wide/16 v13, 0x7

    invoke-static {v13, v14}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v13

    new-array v14, v5, [Ljava/lang/Object;

    aput-object v4, v14, v7

    aput-object v13, v14, v3

    const-wide/16 v15, 0x20c

    invoke-static/range {v15 .. v16}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    new-array v13, v5, [Ljava/lang/Object;

    aput-object v4, v13, v7

    aput-object v9, v13, v3

    const-wide/16 v15, 0x20e

    .line 1010
    invoke-static/range {v15 .. v16}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    new-array v9, v5, [Ljava/lang/Object;

    aput-object v4, v9, v7

    aput-object v8, v9, v3

    const-wide/16 v15, 0x212

    invoke-static/range {v15 .. v16}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    new-array v15, v5, [Ljava/lang/Object;

    aput-object v4, v15, v7

    aput-object v8, v15, v3

    const/16 v4, 0x8

    const/16 v16, 0x1

    new-array v3, v4, [[Ljava/lang/Object;

    aput-object v6, v3, v7

    aput-object v11, v3, v16

    aput-object v10, v3, v5

    const/4 v6, 0x3

    aput-object v12, v3, v6

    const/4 v6, 0x4

    aput-object v14, v3, v6

    const/4 v6, 0x5

    aput-object v13, v3, v6

    const/4 v6, 0x6

    aput-object v9, v3, v6

    const/4 v6, 0x7

    aput-object v15, v3, v6

    const-wide/16 v9, 0x204

    .line 1011
    invoke-static {v1, v9, v10}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v6

    const/4 v11, 0x0

    const/4 v12, 0x0

    :goto_a0
    if-ge v11, v4, :cond_bb

    .line 1013
    aget-object v13, v3, v11

    aget-object v13, v13, v7

    check-cast v13, Ljava/lang/Long;

    invoke-virtual {v13}, Ljava/lang/Long;->longValue()J

    move-result-wide v13

    invoke-static {v1, v13, v14}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v13

    sget-object v14, Lioniq6/cpclimate/VehicleState;->NONE:Ljava/lang/Object;

    if-eq v13, v14, :cond_b6

    const/4 v13, 0x1

    goto :goto_b7

    :cond_b6
    const/4 v13, 0x0

    :goto_b7
    or-int/2addr v12, v13

    add-int/lit8 v11, v11, 0x1

    goto :goto_a0

    .line 1014
    :cond_bb
    sget-object v1, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-virtual {v1, v6}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_108

    iget-object v1, v0, Lioniq6/cpclimate/VehicleState;->beforeMaxAc:Ljava/util/List;

    if-nez v1, :cond_108

    .line 1015
    new-instance v1, Ljava/util/ArrayList;

    invoke-direct {v1}, Ljava/util/ArrayList;-><init>()V

    iput-object v1, v0, Lioniq6/cpclimate/VehicleState;->beforeMaxAc:Ljava/util/List;

    const/4 v1, 0x0

    :goto_cf
    if-ge v1, v4, :cond_f3

    .line 1016
    aget-object v6, v3, v1

    iget-object v8, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    aget-object v9, v6, v7

    invoke-virtual {v8, v9}, Ljava/util/TreeMap;->containsKey(Ljava/lang/Object;)Z

    move-result v8

    if-eqz v8, :cond_f0

    iget-object v8, v0, Lioniq6/cpclimate/VehicleState;->beforeMaxAc:Ljava/util/List;

    aget-object v6, v6, v7

    iget-object v9, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-virtual {v9, v6}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    new-array v10, v5, [Ljava/lang/Object;

    aput-object v6, v10, v7

    aput-object v9, v10, v16

    invoke-interface {v8, v10}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_f0
    add-int/lit8 v1, v1, 0x1

    goto :goto_cf

    :cond_f3
    const/4 v1, 0x0

    :goto_f4
    if-ge v1, v4, :cond_140

    .line 1017
    aget-object v5, v3, v1

    aget-object v6, v5, v7

    check-cast v6, Ljava/lang/Long;

    invoke-virtual {v6}, Ljava/lang/Long;->longValue()J

    move-result-wide v8

    aget-object v5, v5, v16

    invoke-direct {v0, v8, v9, v5, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    add-int/lit8 v1, v1, 0x1

    goto :goto_f4

    .line 1018
    :cond_108
    sget-object v1, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-virtual {v1, v6}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v1

    const/4 v3, 0x0

    if-eqz v1, :cond_135

    .line 1019
    iget-object v1, v0, Lioniq6/cpclimate/VehicleState;->beforeMaxAc:Ljava/util/List;

    .line 1020
    iput-object v3, v0, Lioniq6/cpclimate/VehicleState;->beforeMaxAc:Ljava/util/List;

    if-eqz v1, :cond_140

    .line 1021
    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_11b
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_140

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, [Ljava/lang/Object;

    aget-object v4, v3, v7

    check-cast v4, Ljava/lang/Long;

    invoke-virtual {v4}, Ljava/lang/Long;->longValue()J

    move-result-wide v4

    aget-object v3, v3, v16

    invoke-direct {v0, v4, v5, v3, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    goto :goto_11b

    .line 1022
    :cond_135
    iget-object v1, v0, Lioniq6/cpclimate/VehicleState;->beforeMaxAc:Ljava/util/List;

    if-eqz v1, :cond_140

    if-eqz v12, :cond_140

    .line 1023
    iput-object v3, v0, Lioniq6/cpclimate/VehicleState;->beforeMaxAc:Ljava/util/List;

    .line 1024
    invoke-direct {v0, v9, v10, v8, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    :cond_140
    return-void
.end method

.method static same(Ljava/lang/Object;Ljava/lang/Object;)Z
    .registers 9

    const/4 v0, 0x1

    const/4 v1, 0x0

    if-eqz p0, :cond_ad

    if-nez p1, :cond_8

    goto/16 :goto_ad

    .line 1094
    :cond_8
    instance-of v2, p0, [B

    if-eqz v2, :cond_19

    instance-of v2, p1, [B

    if-eqz v2, :cond_19

    check-cast p0, [B

    check-cast p1, [B

    invoke-static {p0, p1}, Ljava/util/Arrays;->equals([B[B)Z

    move-result p0

    return p0

    .line 1095
    :cond_19
    instance-of v2, p0, Ljava/util/List;

    if-eqz v2, :cond_4a

    instance-of v2, p1, Ljava/util/List;

    if-eqz v2, :cond_4a

    .line 1096
    check-cast p0, Ljava/util/List;

    check-cast p1, Ljava/util/List;

    .line 1097
    invoke-interface {p0}, Ljava/util/List;->size()I

    move-result v2

    invoke-interface {p1}, Ljava/util/List;->size()I

    move-result v3

    if-eq v2, v3, :cond_30

    return v1

    :cond_30
    const/4 v2, 0x0

    .line 1098
    :goto_31
    invoke-interface {p0}, Ljava/util/List;->size()I

    move-result v3

    if-ge v2, v3, :cond_49

    invoke-interface {p0, v2}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v3

    invoke-interface {p1, v2}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v4

    invoke-static {v3, v4}, Lioniq6/cpclimate/VehicleState;->same(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_46

    return v1

    :cond_46
    add-int/lit8 v2, v2, 0x1

    goto :goto_31

    :cond_49
    return v0

    .line 1101
    :cond_4a
    instance-of v2, p0, Ljava/util/Map;

    if-eqz v2, :cond_a8

    instance-of v2, p1, Ljava/util/Map;

    if-eqz v2, :cond_a8

    .line 1102
    new-instance v2, Ljava/util/ArrayList;

    check-cast p0, Ljava/util/Map;

    invoke-interface {p0}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p0

    invoke-direct {v2, p0}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    new-instance p0, Ljava/util/ArrayList;

    check-cast p1, Ljava/util/Map;

    invoke-interface {p1}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p1

    invoke-direct {p0, p1}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    .line 1103
    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result p1

    invoke-interface {p0}, Ljava/util/List;->size()I

    move-result v3

    if-eq p1, v3, :cond_73

    return v1

    :cond_73
    const/4 p1, 0x0

    .line 1104
    :goto_74
    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result v3

    if-ge p1, v3, :cond_a7

    .line 1105
    invoke-interface {v2, p1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/Map$Entry;

    invoke-interface {p0, p1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/util/Map$Entry;

    .line 1106
    invoke-interface {v3}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v5

    invoke-interface {v4}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v6

    invoke-static {v5, v6}, Lioniq6/cpclimate/VehicleState;->same(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_a6

    invoke-interface {v3}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v3

    invoke-interface {v4}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v4

    invoke-static {v3, v4}, Lioniq6/cpclimate/VehicleState;->same(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_a3

    goto :goto_a6

    :cond_a3
    add-int/lit8 p1, p1, 0x1

    goto :goto_74

    :cond_a6
    :goto_a6
    return v1

    :cond_a7
    return v0

    .line 1110
    :cond_a8
    invoke-virtual {p0, p1}, Ljava/lang/Object;->equals(Ljava/lang/Object;)Z

    move-result p0

    return p0

    :cond_ad
    :goto_ad
    if-ne p0, p1, :cond_b0

    return v0

    :cond_b0
    return v1
.end method

.method static seatCopy(Ljava/util/Map;JLjava/lang/String;JZLjava/util/Map;)Ljava/util/Map;
    .registers 18
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;J",
            "Ljava/lang/String;",
            "JZ",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 224
    invoke-static {p0}, Lioniq6/cpclimate/VehicleState;->deepCopy(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/util/Map;

    .line 225
    const-string v0, "iid"

    invoke-interface {p0, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/Long;->longValue()J

    move-result-wide v1

    sub-long v1, p1, v1

    .line 226
    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-interface {p0, v0, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 227
    const-string v3, "type"

    if-eqz p6, :cond_2b

    const-wide/32 v4, 0x22000002

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {p0, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 228
    :cond_2b
    const-string v4, "characteristics"

    invoke-interface {p0, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/util/List;

    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :goto_37
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_a4

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    .line 229
    check-cast v5, Ljava/util/Map;

    .line 230
    invoke-interface {v5, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    invoke-static {v6}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v6

    invoke-virtual {v6}, Ljava/lang/Long;->longValue()J

    move-result-wide v6

    add-long/2addr v6, v1

    .line 231
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v5, v0, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    sub-long v8, v6, p1

    long-to-int v9, v8

    const/4 v8, 0x1

    if-eq v9, v8, :cond_6a

    const/4 v8, 0x2

    if-eq v9, v8, :cond_67

    const/4 v8, 0x3

    if-eq v9, v8, :cond_65

    const/4 v8, 0x0

    goto :goto_90

    :cond_65
    move-object v8, p3

    goto :goto_90

    .line 242
    :cond_67
    sget-object v8, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    goto :goto_90

    .line 235
    :cond_6a
    const-string v8, "maximumValue"

    invoke-static {p4, p5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    invoke-interface {v5, v8, v9}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    if-eqz p6, :cond_8a

    const-wide/32 v8, 0x31000012

    .line 237
    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v5, v3, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v8, 0x1

    .line 238
    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    const-string v9, "format"

    invoke-interface {v5, v9, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_8a
    const-wide/16 v8, 0x0

    .line 240
    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    :goto_90
    if-eqz v8, :cond_a1

    .line 247
    const-string v9, "initialValue"

    invoke-interface {v5, v9, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 248
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    move-object/from16 v6, p7

    invoke-interface {v6, v5, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_37

    :cond_a1
    move-object/from16 v6, p7

    goto :goto_37

    :cond_a4
    return-object p0
.end method

.method private settle(Ljava/util/Map;Ljava/util/Map;)V
    .registers 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 928
    invoke-direct {p0, p1, p2}, Lioniq6/cpclimate/VehicleState;->keepZonesSynced(Ljava/util/Map;Ljava/util/Map;)V

    .line 929
    invoke-direct {p0, p1, p2}, Lioniq6/cpclimate/VehicleState;->switchByLevel(Ljava/util/Map;Ljava/util/Map;)V

    .line 930
    invoke-direct {p0, p1, p2}, Lioniq6/cpclimate/VehicleState;->followAuto(Ljava/util/Map;Ljava/util/Map;)V

    .line 931
    invoke-direct {p0, p1, p2}, Lioniq6/cpclimate/VehicleState;->runMaxAc(Ljava/util/Map;Ljava/util/Map;)V

    .line 932
    invoke-direct {p0, p1, p2}, Lioniq6/cpclimate/VehicleState;->muteByVolume(Ljava/util/Map;Ljava/util/Map;)V

    return-void
.end method

.method static shown(Ljava/lang/Object;)Ljava/lang/String;
    .registers 5

    .line 1054
    instance-of v0, p0, [B

    if-eqz v0, :cond_19

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    check-cast p0, [B

    array-length p0, p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p0, " B"

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 1055
    :cond_19
    instance-of v0, p0, Ljava/util/List;

    if-eqz v0, :cond_3d

    move-object v1, p0

    check-cast v1, Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v2

    const/4 v3, 0x4

    if-le v2, v3, :cond_3d

    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v0

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " items"

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_3d
    if-nez p0, :cond_42

    .line 1056
    const-string p0, "null"

    return-object p0

    .line 1057
    :cond_42
    instance-of v1, p0, Ljava/util/Map;

    if-nez v1, :cond_4e

    if-eqz v0, :cond_49

    goto :goto_4e

    .line 1058
    :cond_49
    invoke-static {p0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    .line 1057
    :cond_4e
    :goto_4e
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p0

    invoke-static {p0}, Lioniq6/cpclimate/Opack;->show([B)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private switchByLevel(Ljava/util/Map;Ljava/util/Map;)V
    .registers 20
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    move-object/from16 v2, p2

    .line 971
    sget-object v3, Lioniq6/cpclimate/VehicleState;->LEVELLED:[[J

    array-length v4, v3

    const/4 v5, 0x0

    const/4 v6, 0x0

    :goto_b
    if-ge v6, v4, :cond_a1

    aget-object v7, v3, v6

    .line 972
    aget-wide v8, v7, v5

    const/4 v10, 0x1

    aget-wide v11, v7, v10

    .line 973
    invoke-static {v1, v8, v9}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v7

    invoke-static {v1, v11, v12}, Lioniq6/cpclimate/VehicleState;->find(Ljava/util/Map;J)Ljava/lang/Object;

    move-result-object v13

    .line 974
    instance-of v14, v7, Ljava/lang/Long;

    const-wide/16 v15, 0x0

    if-eqz v14, :cond_36

    .line 975
    check-cast v7, Ljava/lang/Long;

    invoke-virtual {v7}, Ljava/lang/Long;->longValue()J

    move-result-wide v7

    cmp-long v9, v7, v15

    if-lez v9, :cond_2d

    goto :goto_2e

    :cond_2d
    const/4 v10, 0x0

    :goto_2e
    invoke-static {v10}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v7

    invoke-direct {v0, v11, v12, v7, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    goto :goto_9d

    .line 976
    :cond_36
    instance-of v7, v13, Ljava/lang/Boolean;

    if-eqz v7, :cond_9d

    .line 977
    check-cast v13, Ljava/lang/Boolean;

    invoke-virtual {v13}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v7

    .line 978
    iget-object v11, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v12

    invoke-virtual {v11, v12}, Ljava/util/TreeMap;->containsKey(Ljava/lang/Object;)Z

    move-result v11

    .line 979
    iget-object v12, v0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v13

    invoke-virtual {v12, v13}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v12

    if-eqz v11, :cond_61

    .line 980
    invoke-static/range {v15 .. v16}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v13

    invoke-virtual {v13, v12}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v13

    if-eqz v13, :cond_61

    goto :goto_62

    :cond_61
    const/4 v10, 0x0

    :goto_62
    if-nez v7, :cond_79

    if-nez v10, :cond_79

    if-eqz v11, :cond_71

    .line 982
    iget-object v7, v0, Lioniq6/cpclimate/VehicleState;->resume:Ljava/util/Map;

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v10

    invoke-interface {v7, v10, v12}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 983
    :cond_71
    invoke-static/range {v15 .. v16}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-direct {v0, v8, v9, v7, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    goto :goto_9d

    :cond_79
    if-eqz v7, :cond_9d

    if-eqz v10, :cond_9d

    .line 985
    iget-object v7, v0, Lioniq6/cpclimate/VehicleState;->resume:Ljava/util/Map;

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v10

    invoke-interface {v7, v10}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_94

    iget-object v7, v0, Lioniq6/cpclimate/VehicleState;->resume:Ljava/util/Map;

    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v10

    invoke-interface {v7, v10}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    goto :goto_9a

    :cond_94
    const-wide/16 v10, 0x1

    invoke-static {v10, v11}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    .line 986
    :goto_9a
    invoke-direct {v0, v8, v9, v7, v2}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    :cond_9d
    :goto_9d
    add-int/lit8 v6, v6, 0x1

    goto/16 :goto_b

    :cond_a1
    return-void
.end method

.method private static updateNotify(Ljava/util/Map;)Lioniq6/cpclimate/VehicleState$Out;
    .registers 6
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)",
            "Lioniq6/cpclimate/VehicleState$Out;"
        }
    .end annotation

    .line 1045
    invoke-interface {p0}, Ljava/util/Map;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_8

    const/4 p0, 0x0

    return-object p0

    .line 1046
    :cond_8
    new-instance v0, Lioniq6/cpclimate/VehicleState$Out;

    const/4 v1, 0x4

    new-array v1, v1, [Ljava/lang/Object;

    const-string v2, "command"

    const/4 v3, 0x0

    aput-object v2, v1, v3

    const-string v2, "updateNotify"

    const/4 v3, 0x1

    aput-object v2, v1, v3

    const-string v2, "values"

    const/4 v4, 0x2

    aput-object v2, v1, v4

    const/4 v2, 0x3

    aput-object p0, v1, v2

    invoke-static {v1}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object p0

    invoke-static {p0}, Lioniq6/cpclimate/VehicleState;->wrap(Ljava/lang/Object;)[B

    move-result-object p0

    invoke-direct {v0, v3, p0}, Lioniq6/cpclimate/VehicleState$Out;-><init>(I[B)V

    return-object v0
.end method

.method static wheelService(Ljava/util/Map;Ljava/util/Map;)Ljava/util/Map;
    .registers 18
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 257
    invoke-static/range {p0 .. p0}, Lioniq6/cpclimate/VehicleState;->deepCopy(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/Map;

    .line 258
    const-string v1, "iid"

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    invoke-static {v2}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/Long;->longValue()J

    move-result-wide v2

    const-wide/16 v4, 0x23b

    .line 259
    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {v0, v1, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/32 v4, 0x11000003

    .line 260
    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    const-string v5, "type"

    invoke-interface {v0, v5, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 261
    new-instance v4, Ljava/util/ArrayList;

    invoke-direct {v4}, Ljava/util/ArrayList;-><init>()V

    .line 262
    const-string v5, "characteristics"

    invoke-interface {v0, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Ljava/util/List;

    invoke-interface {v6}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v6

    :goto_3a
    invoke-interface {v6}, Ljava/util/Iterator;->hasNext()Z

    move-result v7

    if-eqz v7, :cond_9a

    invoke-interface {v6}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v7

    .line 263
    check-cast v7, Ljava/util/Map;

    .line 264
    invoke-interface {v7, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v8

    invoke-static {v8}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v8

    invoke-virtual {v8}, Ljava/lang/Long;->longValue()J

    move-result-wide v8

    sub-long/2addr v8, v2

    const-wide/16 v10, 0x1

    cmp-long v12, v8, v10

    if-eqz v12, :cond_5a

    goto :goto_3a

    :cond_5a
    const-wide/16 v8, 0x23c

    .line 265
    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v12

    invoke-interface {v7, v1, v12}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 269
    const-string v12, "minimumValue"

    const-wide/16 v13, 0x0

    invoke-static {v13, v14}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v15

    invoke-interface {v7, v12, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 270
    const-string v12, "maximumValue"

    invoke-static {v10, v11}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v15

    invoke-interface {v7, v12, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 271
    const-string v12, "stepValue"

    invoke-static {v10, v11}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v10

    invoke-interface {v7, v12, v10}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 272
    const-string v10, "initialValue"

    invoke-static {v13, v14}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v11

    invoke-interface {v7, v10, v11}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 273
    invoke-static {v8, v9}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-static {v13, v14}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v9

    move-object/from16 v10, p1

    invoke-interface {v10, v8, v9}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 274
    invoke-interface {v4, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_3a

    .line 276
    :cond_9a
    invoke-interface {v0, v5, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-object v0
.end method

.method static withAmbientTest([BLjava/lang/String;Ljava/util/Map;)[B
    .registers 17
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([B",
            "Ljava/lang/String;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)[B"
        }
    .end annotation

    .line 174
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object p0

    .line 175
    instance-of v0, p0, Ljava/util/List;

    const/4 v1, 0x0

    if-nez v0, :cond_a

    return-object v1

    .line 177
    :cond_a
    move-object v0, p0

    check-cast v0, Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_11
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_f9

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    .line 178
    instance-of v3, v2, Ljava/util/Map;

    if-eqz v3, :cond_28

    check-cast v2, Ljava/util/Map;

    const-string v3, "services"

    invoke-interface {v2, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    goto :goto_29

    :cond_28
    move-object v2, v1

    .line 179
    :goto_29
    instance-of v3, v2, Ljava/util/List;

    if-nez v3, :cond_2e

    goto :goto_11

    .line 180
    :cond_2e
    check-cast v2, Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :goto_34
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_f5

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    .line 181
    instance-of v5, v4, Ljava/util/Map;

    if-eqz v5, :cond_f1

    const-wide/16 v5, 0x501

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    move-object v8, v4

    check-cast v8, Ljava/util/Map;

    const-string v9, "iid"

    invoke-interface {v8, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v8

    invoke-static {v8}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v8

    invoke-virtual {v7, v8}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-nez v7, :cond_5c

    goto :goto_34

    .line 182
    :cond_5c
    invoke-static {v4}, Lioniq6/cpclimate/VehicleState;->deepCopy(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/Map;

    const-wide/16 v3, 0x519

    .line 183
    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    invoke-interface {v0, v9, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 184
    const-string v1, "characteristics"

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_77
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_e9

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    .line 185
    check-cast v3, Ljava/util/Map;

    .line 186
    invoke-interface {v3, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    invoke-static {v4}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v4

    invoke-virtual {v4}, Ljava/lang/Long;->longValue()J

    move-result-wide v7

    const-wide/16 v10, 0x18

    add-long/2addr v10, v7

    .line 188
    invoke-static {v10, v11}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {v3, v9, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    sub-long/2addr v7, v5

    long-to-int v4, v7

    const/4 v7, 0x1

    .line 190
    const-string v8, "initialValue"

    if-eq v4, v7, :cond_d5

    const/4 v7, 0x2

    if-eq v4, v7, :cond_d2

    const/4 v7, 0x3

    if-eq v4, v7, :cond_bb

    const/4 v7, 0x5

    if-eq v4, v7, :cond_b8

    const/4 v7, 0x6

    if-eq v4, v7, :cond_b1

    .line 200
    invoke-interface {v3, v8}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    goto :goto_d7

    :cond_b1
    const-wide/16 v12, 0x2

    .line 199
    invoke-static {v12, v13}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    goto :goto_d7

    .line 198
    :cond_b8
    const-string v4, "lightbulb"

    goto :goto_d7

    .line 194
    :cond_bb
    const-string v4, "mutable"

    sget-object v7, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-interface {v3, v4, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 195
    const-string v4, "writable"

    sget-object v7, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-interface {v3, v4, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 196
    const-string v4, "oemWritable"

    sget-object v7, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-interface {v3, v4, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    move-object v4, p1

    goto :goto_d7

    .line 192
    :cond_d2
    const-string v4, "Ambient color (test)"

    goto :goto_d7

    .line 191
    :cond_d5
    const-string v4, "AmbientColor"

    :goto_d7
    if-eqz v4, :cond_e6

    .line 203
    invoke-interface {v3, v8, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 204
    invoke-static {v10, v11}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    move-object/from16 v7, p2

    invoke-interface {v7, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_77

    :cond_e6
    move-object/from16 v7, p2

    goto :goto_77

    .line 207
    :cond_e9
    invoke-interface {v2, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 208
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p0

    return-object p0

    :cond_f1
    move-object/from16 v7, p2

    goto/16 :goto_34

    :cond_f5
    move-object/from16 v7, p2

    goto/16 :goto_11

    :cond_f9
    return-object v1
.end method

.method static withCooling(Ljava/util/Map;)V
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 436
    const-string v0, "iid"

    invoke-interface {p0, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/Long;->longValue()J

    move-result-wide v1

    .line 437
    const-string v3, "characteristics"

    invoke-interface {p0, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_1a
    :goto_1a
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_45

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    .line 438
    check-cast v3, Ljava/util/Map;

    .line 439
    invoke-interface {v3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    invoke-static {v4}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v4

    invoke-virtual {v4}, Ljava/lang/Long;->longValue()J

    move-result-wide v4

    const-wide/16 v6, 0x1

    add-long/2addr v6, v1

    cmp-long v8, v4, v6

    if-nez v8, :cond_1a

    sget-wide v4, Lioniq6/cpclimate/VehicleState;->coolingMin:J

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    const-string v5, "minimumValue"

    invoke-interface {v3, v5, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_1a

    :cond_45
    return-void
.end method

.method static withExtras([BLjava/util/Map;)[B
    .registers 18
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([B",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)[B"
        }
    .end annotation

    .line 482
    invoke-static/range {p0 .. p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object v8

    .line 483
    instance-of v0, v8, Ljava/util/List;

    const/4 v1, 0x0

    if-nez v0, :cond_a

    return-object v1

    .line 486
    :cond_a
    move-object v0, v8

    check-cast v0, Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    move-object v2, v0

    move-object v0, v1

    move-object v9, v0

    move-object v10, v9

    move-object v11, v10

    move-object v12, v11

    move-object v13, v12

    :cond_18
    :goto_18
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_99

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    .line 487
    instance-of v4, v3, Ljava/util/Map;

    if-eqz v4, :cond_2f

    check-cast v3, Ljava/util/Map;

    const-string v4, "services"

    invoke-interface {v3, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    goto :goto_30

    :cond_2f
    move-object v3, v1

    .line 488
    :goto_30
    instance-of v4, v3, Ljava/util/List;

    if-nez v4, :cond_35

    goto :goto_18

    .line 489
    :cond_35
    check-cast v3, Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :cond_3b
    :goto_3b
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_18

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    .line 490
    instance-of v6, v5, Ljava/util/Map;

    if-nez v6, :cond_4a

    goto :goto_3b

    .line 491
    :cond_4a
    check-cast v5, Ljava/util/Map;

    const-string v6, "iid"

    invoke-interface {v5, v6}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    invoke-static {v6}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v6

    const-wide/16 v14, 0x401

    .line 492
    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-virtual {v7, v6}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_64

    move-object v12, v3

    move-object v0, v5

    :cond_64
    const-wide/16 v14, 0x405

    .line 496
    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-virtual {v7, v6}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_71

    move-object v10, v5

    :cond_71
    const-wide/16 v14, 0x233

    .line 497
    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-virtual {v7, v6}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_7e

    move-object v11, v5

    :cond_7e
    const-wide/16 v14, 0x206

    .line 498
    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-virtual {v7, v6}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_8b

    move-object v13, v5

    :cond_8b
    const-wide/16 v14, 0x201

    .line 499
    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    invoke-virtual {v5, v6}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_3b

    move-object v9, v3

    goto :goto_3b

    :cond_99
    if-eqz v0, :cond_149

    if-nez v9, :cond_9f

    goto/16 :goto_149

    .line 503
    :cond_9f
    sget-boolean v2, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v2, :cond_a8

    if-eqz v10, :cond_a7

    if-nez v11, :cond_a8

    :cond_a7
    return-object v1

    .line 505
    :cond_a8
    sget-boolean v1, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v1, :cond_c5

    sget-boolean v1, Lioniq6/cpclimate/VehicleState;->rowRear:Z

    if-eqz v1, :cond_c5

    sget-boolean v1, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-nez v1, :cond_c5

    const-wide/16 v4, 0x2

    const/4 v6, 0x0

    const-wide/16 v1, 0x409

    .line 506
    const-string v3, "seat_2ndRow"

    move-object/from16 v7, p1

    invoke-static/range {v0 .. v7}, Lioniq6/cpclimate/VehicleState;->seatCopy(Ljava/util/Map;JLjava/lang/String;JZLjava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v12, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_e0

    :cond_c5
    const-wide/16 v4, 0x2

    const/4 v6, 0x0

    const-wide/16 v1, 0x409

    .line 508
    const-string v3, "seat_2ndRow_left"

    move-object/from16 v7, p1

    invoke-static/range {v0 .. v7}, Lioniq6/cpclimate/VehicleState;->seatCopy(Ljava/util/Map;JLjava/lang/String;JZLjava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v12, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    const-wide/16 v1, 0x40d

    .line 509
    const-string v3, "seat_2ndRow_right"

    invoke-static/range {v0 .. v7}, Lioniq6/cpclimate/VehicleState;->seatCopy(Ljava/util/Map;JLjava/lang/String;JZLjava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v12, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 511
    :goto_e0
    sget-boolean v1, Lioniq6/cpclimate/VehicleState;->coolingLayout:Z

    if-eqz v1, :cond_11e

    .line 512
    invoke-static {v0}, Lioniq6/cpclimate/VehicleState;->withCooling(Ljava/util/Map;)V

    .line 513
    invoke-static {v10}, Lioniq6/cpclimate/VehicleState;->withCooling(Ljava/util/Map;)V

    .line 514
    sget-boolean v1, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-nez v1, :cond_f5

    invoke-static {v11, v7}, Lioniq6/cpclimate/VehicleState;->rearZone(Ljava/util/Map;Ljava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v9, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 515
    :cond_f5
    sget-boolean v1, Lioniq6/cpclimate/VehicleState;->rearZone:Z

    if-eqz v1, :cond_139

    if-eqz v13, :cond_139

    .line 516
    sget-boolean v1, Lioniq6/cpclimate/VehicleState;->twoRear:Z

    if-eqz v1, :cond_116

    const-wide/16 v1, 0x240

    .line 517
    const-string v3, "seat_2ndRow_left"

    invoke-static {v13, v1, v2, v3, v7}, Lioniq6/cpclimate/VehicleState;->rearTemperature(Ljava/util/Map;JLjava/lang/String;Ljava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v9, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    const-wide/16 v1, 0x245

    .line 518
    const-string v3, "seat_2ndRow_right"

    invoke-static {v13, v1, v2, v3, v7}, Lioniq6/cpclimate/VehicleState;->rearTemperature(Ljava/util/Map;JLjava/lang/String;Ljava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v9, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_139

    .line 520
    :cond_116
    invoke-static {v13, v7}, Lioniq6/cpclimate/VehicleState;->rearTemperature(Ljava/util/Map;Ljava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v9, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_139

    :cond_11e
    const-wide/16 v4, 0x3

    const/4 v6, 0x1

    const-wide/16 v1, 0x411

    .line 524
    const-string v3, "seat_front_left"

    invoke-static/range {v0 .. v7}, Lioniq6/cpclimate/VehicleState;->seatCopy(Ljava/util/Map;JLjava/lang/String;JZLjava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v12, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    const-wide/16 v1, 0x415

    .line 525
    const-string v3, "seat_front_right"

    move-object/from16 v7, p1

    invoke-static/range {v0 .. v7}, Lioniq6/cpclimate/VehicleState;->seatCopy(Ljava/util/Map;JLjava/lang/String;JZLjava/util/Map;)Ljava/util/Map;

    move-result-object v1

    invoke-interface {v12, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 527
    :cond_139
    :goto_139
    sget-boolean v1, Lioniq6/cpclimate/VehicleState;->wheelHeater:Z

    if-eqz v1, :cond_144

    invoke-static {v0, v7}, Lioniq6/cpclimate/VehicleState;->wheelService(Ljava/util/Map;Ljava/util/Map;)Ljava/util/Map;

    move-result-object v0

    invoke-interface {v9, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 528
    :cond_144
    invoke-static {v8}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object v0

    return-object v0

    :cond_149
    :goto_149
    return-object v1
.end method

.method static withHvacOn([BLjava/util/Map;)[B
    .registers 11
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([B",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)[B"
        }
    .end annotation

    .line 345
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object p0

    .line 346
    instance-of v0, p0, Ljava/util/List;

    const/4 v1, 0x0

    if-nez v0, :cond_a

    return-object v1

    .line 347
    :cond_a
    move-object v0, p0

    check-cast v0, Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_11
    :goto_11
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_cb

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    .line 348
    instance-of v3, v2, Ljava/util/Map;

    if-eqz v3, :cond_28

    check-cast v2, Ljava/util/Map;

    const-string v3, "services"

    invoke-interface {v2, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    goto :goto_29

    :cond_28
    move-object v2, v1

    .line 349
    :goto_29
    instance-of v3, v2, Ljava/util/List;

    if-nez v3, :cond_2e

    goto :goto_11

    .line 350
    :cond_2e
    check-cast v2, Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :cond_34
    :goto_34
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_11

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    .line 351
    instance-of v4, v3, Ljava/util/Map;

    if-eqz v4, :cond_34

    const-wide/16 v4, 0x201

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    check-cast v3, Ljava/util/Map;

    const-string v5, "iid"

    invoke-interface {v3, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    invoke-static {v6}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v6

    invoke-virtual {v4, v6}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-nez v4, :cond_5b

    goto :goto_34

    .line 352
    :cond_5b
    const-string v0, "characteristics"

    invoke-interface {v3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/List;

    .line 354
    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    move-object v3, v1

    :cond_68
    :goto_68
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    const-wide/16 v6, 0x202

    if-eqz v4, :cond_97

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    .line 355
    check-cast v4, Ljava/util/Map;

    invoke-interface {v4, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v8

    invoke-static {v8}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v8

    .line 356
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-virtual {v6, v8}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_89

    return-object v1

    :cond_89
    const-wide/16 v6, 0x203

    .line 357
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    invoke-virtual {v6, v8}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_68

    move-object v3, v4

    goto :goto_68

    :cond_97
    if-nez v3, :cond_9a

    return-object v1

    .line 360
    :cond_9a
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1, v3}, Ljava/util/LinkedHashMap;-><init>(Ljava/util/Map;)V

    .line 361
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    invoke-interface {v1, v5, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/32 v2, 0x31000002

    .line 362
    invoke-static {v2, v3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    const-string v3, "type"

    invoke-interface {v1, v3, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 363
    const-string v2, "initialValue"

    sget-object v3, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {v1, v2, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const/4 v2, 0x0

    .line 364
    invoke-interface {v0, v2, v1}, Ljava/util/List;->add(ILjava/lang/Object;)V

    .line 365
    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    sget-object v1, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {p1, v0, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 366
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p0

    return-object p0

    :cond_cb
    return-object v1
.end method

.method static withVariant([BLjava/lang/String;Ljava/util/Map;)[B
    .registers 19
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([B",
            "Ljava/lang/String;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)[B"
        }
    .end annotation

    move-object/from16 v0, p1

    .line 88
    invoke-static/range {p0 .. p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object v1

    .line 89
    instance-of v2, v1, Ljava/util/List;

    const/4 v3, 0x0

    if-nez v2, :cond_c

    return-object v3

    .line 90
    :cond_c
    move-object v2, v1

    check-cast v2, Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :goto_13
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_f2

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    .line 91
    instance-of v5, v4, Ljava/util/Map;

    if-eqz v5, :cond_2a

    check-cast v4, Ljava/util/Map;

    const-string v5, "services"

    invoke-interface {v4, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    goto :goto_2b

    :cond_2a
    move-object v4, v3

    .line 92
    :goto_2b
    instance-of v5, v4, Ljava/util/List;

    if-nez v5, :cond_30

    goto :goto_13

    .line 93
    :cond_30
    check-cast v4, Ljava/util/List;

    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :goto_36
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_ee

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    .line 94
    instance-of v6, v5, Ljava/util/Map;

    if-eqz v6, :cond_ea

    check-cast v5, Ljava/util/Map;

    const-string v6, "characteristics"

    invoke-interface {v5, v6}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    instance-of v7, v7, Ljava/util/List;

    if-nez v7, :cond_51

    goto :goto_36

    .line 95
    :cond_51
    invoke-interface {v5, v6}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ljava/util/List;

    .line 97
    invoke-interface {v7}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v7

    move-object v8, v3

    :cond_5c
    :goto_5c
    invoke-interface {v7}, Ljava/util/Iterator;->hasNext()Z

    move-result v9

    const-string v10, "iid"

    if-eqz v9, :cond_84

    invoke-interface {v7}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v9

    .line 98
    instance-of v11, v9, Ljava/util/Map;

    if-eqz v11, :cond_5c

    const-wide/16 v11, 0x302

    invoke-static {v11, v12}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v11

    check-cast v9, Ljava/util/Map;

    invoke-interface {v9, v10}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v10

    invoke-static {v10}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v10

    invoke-virtual {v11, v10}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v10

    if-eqz v10, :cond_5c

    move-object v8, v9

    goto :goto_5c

    :cond_84
    if-nez v8, :cond_87

    goto :goto_36

    .line 101
    :cond_87
    new-instance v2, Ljava/util/ArrayList;

    invoke-direct {v2}, Ljava/util/ArrayList;-><init>()V

    const/4 v3, 0x2

    .line 102
    new-array v4, v3, [J

    fill-array-data v4, :array_f4

    new-array v7, v3, [J

    fill-array-data v7, :array_100

    new-array v9, v3, [J

    fill-array-data v9, :array_10c

    const/4 v11, 0x3

    new-array v12, v11, [[J

    const/4 v13, 0x0

    aput-object v4, v12, v13

    const/4 v4, 0x1

    aput-object v7, v12, v4

    aput-object v9, v12, v3

    const/4 v3, 0x0

    :goto_a8
    if-ge v3, v11, :cond_e2

    .line 103
    aget-object v7, v12, v3

    .line 104
    new-instance v9, Ljava/util/LinkedHashMap;

    invoke-direct {v9, v8}, Ljava/util/LinkedHashMap;-><init>(Ljava/util/Map;)V

    .line 105
    aget-wide v14, v7, v13

    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v14

    invoke-interface {v9, v10, v14}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 106
    aget-wide v14, v7, v4

    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v14

    const-string v15, "type"

    invoke-interface {v9, v15, v14}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 107
    const-string v14, "mutable"

    sget-object v15, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    invoke-interface {v9, v14, v15}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 108
    const-string v14, "initialValue"

    invoke-interface {v9, v14, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 109
    invoke-interface {v2, v9}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 110
    aget-wide v14, v7, v13

    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    move-object/from16 v9, p2

    invoke-interface {v9, v7, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v3, v3, 0x1

    goto :goto_a8

    .line 112
    :cond_e2
    invoke-interface {v5, v6, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 113
    invoke-static {v1}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object v0

    return-object v0

    :cond_ea
    move-object/from16 v9, p2

    goto/16 :goto_36

    :cond_ee
    move-object/from16 v9, p2

    goto/16 :goto_13

    :cond_f2
    return-object v3

    nop

    :array_f4
    .array-data 8
        0x303
        0x48000003
    .end array-data

    :array_100
    .array-data 8
        0x302
        0x48000004
    .end array-data

    :array_10c
    .array-data 8
        0x304
        0x48000005
    .end array-data
.end method

.method static withVentKey([BLjava/lang/String;Ljava/util/Map;)[B
    .registers 21
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([B",
            "Ljava/lang/String;",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)[B"
        }
    .end annotation

    move-object/from16 v0, p1

    .line 453
    invoke-static/range {p0 .. p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object v1

    .line 454
    instance-of v2, v1, Ljava/util/List;

    const/4 v3, 0x0

    if-nez v2, :cond_c

    return-object v3

    .line 456
    :cond_c
    move-object v2, v1

    check-cast v2, Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    const/4 v4, 0x0

    const/4 v5, 0x0

    :goto_15
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v6

    if-eqz v6, :cond_a2

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v6

    .line 457
    instance-of v7, v6, Ljava/util/Map;

    if-eqz v7, :cond_2c

    check-cast v6, Ljava/util/Map;

    const-string v7, "services"

    invoke-interface {v6, v7}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    goto :goto_2d

    :cond_2c
    move-object v6, v3

    .line 458
    :goto_2d
    instance-of v7, v6, Ljava/util/List;

    if-nez v7, :cond_32

    goto :goto_15

    .line 459
    :cond_32
    check-cast v6, Ljava/util/List;

    invoke-interface {v6}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v6

    :goto_38
    invoke-interface {v6}, Ljava/util/Iterator;->hasNext()Z

    move-result v7

    if-eqz v7, :cond_9e

    invoke-interface {v6}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v7

    .line 460
    instance-of v8, v7, Ljava/util/Map;

    if-nez v8, :cond_47

    goto :goto_38

    .line 461
    :cond_47
    check-cast v7, Ljava/util/Map;

    const-string v8, "characteristics"

    invoke-interface {v7, v8}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    .line 462
    instance-of v8, v7, Ljava/util/List;

    if-nez v8, :cond_54

    goto :goto_38

    .line 463
    :cond_54
    check-cast v7, Ljava/util/List;

    invoke-interface {v7}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v7

    :goto_5a
    invoke-interface {v7}, Ljava/util/Iterator;->hasNext()Z

    move-result v8

    if-eqz v8, :cond_9b

    invoke-interface {v7}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v8

    .line 464
    check-cast v8, Ljava/util/Map;

    .line 465
    const-string v9, "iid"

    invoke-interface {v8, v9}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v9

    invoke-static {v9}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v9

    .line 466
    sget-object v10, Lioniq6/cpclimate/VehicleState;->VENT_KEYS:[J

    array-length v11, v10

    const/4 v12, 0x0

    :goto_74
    if-ge v12, v11, :cond_98

    aget-wide v13, v10, v12

    if-eqz v9, :cond_93

    .line 467
    invoke-virtual {v9}, Ljava/lang/Long;->longValue()J

    move-result-wide v15

    cmp-long v17, v15, v13

    if-nez v17, :cond_93

    .line 468
    const-string v15, "initialValue"

    invoke-interface {v8, v15, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 469
    invoke-static {v13, v14}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v13

    move-object/from16 v14, p2

    invoke-interface {v14, v13, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v5, v5, 0x1

    goto :goto_95

    :cond_93
    move-object/from16 v14, p2

    :goto_95
    add-int/lit8 v12, v12, 0x1

    goto :goto_74

    :cond_98
    move-object/from16 v14, p2

    goto :goto_5a

    :cond_9b
    move-object/from16 v14, p2

    goto :goto_38

    :cond_9e
    move-object/from16 v14, p2

    goto/16 :goto_15

    :cond_a2
    if-nez v5, :cond_a5

    return-object v3

    .line 476
    :cond_a5
    invoke-static {v1}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object v0

    return-object v0
.end method

.method static withVersions([B[B)[B
    .registers 14

    .line 689
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object p0

    invoke-static {p1}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object p1

    .line 690
    instance-of v0, p0, Ljava/util/List;

    const/4 v1, 0x0

    if-eqz v0, :cond_d1

    instance-of v0, p1, Ljava/util/List;

    if-nez v0, :cond_13

    goto/16 :goto_d1

    .line 691
    :cond_13
    new-instance v0, Ljava/util/HashMap;

    invoke-direct {v0}, Ljava/util/HashMap;-><init>()V

    .line 692
    check-cast p0, Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_1e
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    const-string v3, "services"

    const-string v4, "iid"

    if-eqz v2, :cond_47

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    .line 693
    instance-of v5, v2, Ljava/util/Map;

    if-nez v5, :cond_31

    goto :goto_1e

    .line 694
    :cond_31
    check-cast v2, Ljava/util/Map;

    .line 695
    invoke-interface {v2, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    invoke-static {v4}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {v2, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    invoke-static {v2}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object v2

    invoke-interface {v0, v4, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_1e

    .line 697
    :cond_47
    new-instance p0, Ljava/lang/StringBuilder;

    invoke-direct {p0}, Ljava/lang/StringBuilder;-><init>()V

    .line 698
    move-object v2, p1

    check-cast v2, Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :goto_53
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_bf

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    .line 699
    instance-of v6, v5, Ljava/util/Map;

    if-nez v6, :cond_62

    goto :goto_53

    .line 700
    :cond_62
    check-cast v5, Ljava/util/Map;

    .line 701
    invoke-interface {v5, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    invoke-static {v6}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v6

    .line 702
    invoke-interface {v5, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    invoke-static {v7}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object v7

    .line 703
    invoke-interface {v0, v6}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v8

    check-cast v8, [B

    if-eqz v8, :cond_83

    .line 704
    invoke-static {v8, v7}, Ljava/util/Arrays;->equals([B[B)Z

    move-result v8

    if-eqz v8, :cond_83

    goto :goto_53

    .line 705
    :cond_83
    new-instance v8, Ljava/util/zip/CRC32;

    invoke-direct {v8}, Ljava/util/zip/CRC32;-><init>()V

    .line 706
    invoke-virtual {v8, v7}, Ljava/util/zip/CRC32;->update([B)V

    .line 707
    new-instance v7, Ljava/lang/StringBuilder;

    const-string v9, "1."

    invoke-direct {v7, v9}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v8}, Ljava/util/zip/CRC32;->getValue()J

    move-result-wide v8

    const-wide/16 v10, 0x270e

    rem-long/2addr v8, v10

    const-wide/16 v10, 0x1

    add-long/2addr v8, v10

    invoke-virtual {v7, v8, v9}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v7

    .line 708
    const-string v8, "version"

    invoke-interface {v5, v8, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 709
    invoke-virtual {p0}, Ljava/lang/StringBuilder;->length()I

    move-result v5

    if-lez v5, :cond_b3

    const-string v5, ", "

    invoke-virtual {p0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 710
    :cond_b3
    invoke-virtual {p0, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const/16 v5, 0x3d

    invoke-virtual {p0, v5}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    invoke-virtual {p0, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    goto :goto_53

    .line 712
    :cond_bf
    invoke-virtual {p0}, Ljava/lang/StringBuilder;->length()I

    move-result v0

    if-nez v0, :cond_c6

    return-object v1

    .line 713
    :cond_c6
    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    sput-object p0, Lioniq6/cpclimate/VehicleState;->changedVersions:Ljava/lang/String;

    .line 714
    invoke-static {p1}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p0

    return-object p0

    :cond_d1
    :goto_d1
    return-object v1
.end method

.method static withoutCurrentSource([B)[B
    .registers 9

    .line 128
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object v0

    .line 129
    instance-of v1, v0, Ljava/util/List;

    if-nez v1, :cond_a

    goto/16 :goto_8f

    .line 131
    :cond_a
    move-object v1, v0

    check-cast v1, Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    const/4 v2, 0x0

    :cond_12
    :goto_12
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_89

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    .line 132
    instance-of v4, v3, Ljava/util/Map;

    if-eqz v4, :cond_29

    check-cast v3, Ljava/util/Map;

    const-string v4, "services"

    invoke-interface {v3, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    goto :goto_2a

    :cond_29
    const/4 v3, 0x0

    .line 133
    :goto_2a
    instance-of v4, v3, Ljava/util/List;

    if-nez v4, :cond_2f

    goto :goto_12

    .line 134
    :cond_2f
    check-cast v3, Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :cond_35
    :goto_35
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_12

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    .line 135
    instance-of v5, v4, Ljava/util/Map;

    if-eqz v5, :cond_35

    check-cast v4, Ljava/util/Map;

    const-string v5, "characteristics"

    invoke-interface {v4, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    instance-of v6, v6, Ljava/util/List;

    if-nez v6, :cond_50

    goto :goto_35

    .line 136
    :cond_50
    invoke-interface {v4, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/util/List;

    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :cond_5a
    :goto_5a
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_35

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    .line 137
    instance-of v6, v5, Ljava/util/Map;

    if-eqz v6, :cond_5a

    const-wide/16 v6, 0x1102

    invoke-static {v6, v7}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v6

    check-cast v5, Ljava/util/Map;

    const-string v7, "iid"

    invoke-interface {v5, v7}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    invoke-static {v7}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v7

    invoke-virtual {v6, v7}, Ljava/lang/Long;->equals(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_5a

    .line 138
    const-string v2, "initialValue"

    const-string v6, ""

    invoke-interface {v5, v2, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const/4 v2, 0x1

    goto :goto_5a

    :cond_89
    if-eqz v2, :cond_8f

    .line 144
    invoke-static {v0}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p0

    :cond_8f
    :goto_8f
    return-object p0
.end method

.method static withoutZonePower([B)[B
    .registers 15

    .line 375
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object p0

    .line 376
    instance-of v0, p0, Ljava/util/List;

    const/4 v1, 0x0

    if-nez v0, :cond_a

    return-object v1

    .line 378
    :cond_a
    move-object v0, p0

    check-cast v0, Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    const/4 v2, 0x0

    const/4 v3, 0x0

    :cond_13
    :goto_13
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_6d

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    .line 379
    instance-of v5, v4, Ljava/util/Map;

    if-eqz v5, :cond_2a

    check-cast v4, Ljava/util/Map;

    const-string v5, "services"

    invoke-interface {v4, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    goto :goto_2b

    :cond_2a
    move-object v4, v1

    .line 380
    :goto_2b
    instance-of v5, v4, Ljava/util/List;

    if-nez v5, :cond_30

    goto :goto_13

    .line 381
    :cond_30
    check-cast v4, Ljava/util/List;

    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    .line 382
    :cond_36
    :goto_36
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_13

    .line 383
    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    .line 384
    instance-of v6, v5, Ljava/util/Map;

    if-eqz v6, :cond_51

    check-cast v5, Ljava/util/Map;

    const-string v6, "iid"

    invoke-interface {v5, v6}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    invoke-static {v5}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v5

    goto :goto_52

    :cond_51
    move-object v5, v1

    .line 385
    :goto_52
    sget-object v6, Lioniq6/cpclimate/VehicleState;->ZONE_ON_SERVICES:[J

    array-length v7, v6

    const/4 v8, 0x0

    :goto_56
    if-ge v8, v7, :cond_36

    aget-wide v9, v6, v8

    if-eqz v5, :cond_6a

    .line 386
    invoke-virtual {v5}, Ljava/lang/Long;->longValue()J

    move-result-wide v11

    cmp-long v13, v11, v9

    if-nez v13, :cond_6a

    .line 387
    invoke-interface {v4}, Ljava/util/Iterator;->remove()V

    add-int/lit8 v3, v3, 0x1

    goto :goto_36

    :cond_6a
    add-int/lit8 v8, v8, 0x1

    goto :goto_56

    :cond_6d
    if-nez v3, :cond_70

    return-object v1

    .line 394
    :cond_70
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p0

    return-object p0
.end method

.method static wrap(Ljava/lang/Object;)[B
    .registers 5

    const-wide/16 v0, 0x0

    .line 1050
    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p0

    const/4 v1, 0x4

    new-array v1, v1, [Ljava/lang/Object;

    const-string v2, "pluginID"

    const/4 v3, 0x0

    aput-object v2, v1, v3

    const/4 v2, 0x1

    aput-object v0, v1, v2

    const-string v0, "pluginData"

    const/4 v2, 0x2

    aput-object v0, v1, v2

    const/4 v0, 0x3

    aput-object p0, v1, v0

    invoke-static {v1}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object p0

    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p0

    return-object p0
.end method

.method private write(ILjava/util/Map;Ljava/lang/Object;)Ljava/util/List;
    .registers 13
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(I",
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/List<",
            "Lioniq6/cpclimate/VehicleState$Out;",
            ">;"
        }
    .end annotation

    .line 844
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 845
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    .line 846
    invoke-interface {p2}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object v2

    invoke-interface {v2}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v2

    :cond_12
    :goto_12
    invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_d3

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/Map$Entry;

    .line 847
    invoke-interface {v3}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v4

    invoke-static {v4}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v4

    if-nez v4, :cond_29

    goto :goto_12

    .line 849
    :cond_29
    invoke-interface {v3}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v3

    .line 850
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->writable:Ljava/util/Set;

    invoke-interface {v5, v4}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_52

    .line 851
    iget-object v3, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v5, Ljava/lang/StringBuilder;

    const-string v6, "VS phone may not write value "

    invoke-direct {v5, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-interface {v3, v5}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    const-wide/16 v5, -0x1a47

    .line 852
    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-interface {v0, v4, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_12

    .line 855
    :cond_52
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->shared:Ljava/util/Set;

    invoke-interface {v5, v4}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_82

    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v6, Ljava/lang/StringBuilder;

    const-string v7, "VS phone set "

    invoke-direct {v6, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v7, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-interface {v7, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ljava/lang/String;

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v7, " to "

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->shown(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-interface {v5, v6}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto :goto_b1

    .line 856
    :cond_82
    new-instance v5, Ljava/lang/StringBuilder;

    const-string v6, "wrote "

    invoke-direct {v5, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-static {v5}, Lioniq6/cpclimate/VehicleState;->often(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_b1

    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v6, Ljava/lang/StringBuilder;

    const-string v7, "VS phone wrote "

    invoke-direct {v6, v7}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v7, p0, Lioniq6/cpclimate/VehicleState;->names:Ljava/util/Map;

    invoke-interface {v7, v4}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ljava/lang/String;

    invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v6

    invoke-interface {v5, v6}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_b1
    :goto_b1
    const-wide/16 v5, 0x0

    .line 857
    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    invoke-interface {v0, v4, v5}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 859
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-virtual {v5, v4, v3}, Ljava/util/TreeMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    .line 860
    invoke-static {v5, v3}, Lioniq6/cpclimate/VehicleState;->same(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_12

    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->followed:Ljava/util/TreeSet;

    invoke-virtual {v5, v4}, Ljava/util/TreeSet;->contains(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_12

    invoke-interface {v1, v4, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto/16 :goto_12

    .line 862
    :cond_d3
    iget-object v2, p0, Lioniq6/cpclimate/VehicleState;->car:Lioniq6/cpclimate/VehicleState$Car;

    if-nez v2, :cond_db

    .line 864
    invoke-direct {p0, p2, v1}, Lioniq6/cpclimate/VehicleState;->settle(Ljava/util/Map;Ljava/util/Map;)V

    goto :goto_126

    .line 867
    :cond_db
    new-instance v3, Ljava/util/LinkedHashMap;

    invoke-direct {v3}, Ljava/util/LinkedHashMap;-><init>()V

    .line 868
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v4

    .line 869
    invoke-interface {p2}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p2

    invoke-interface {p2}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p2

    :cond_ec
    :goto_ec
    invoke-interface {p2}, Ljava/util/Iterator;->hasNext()Z

    move-result v6

    if-eqz v6, :cond_11c

    invoke-interface {p2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Ljava/util/Map$Entry;

    .line 870
    invoke-interface {v6}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v7

    invoke-static {v7}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v7

    if-eqz v7, :cond_ec

    .line 871
    iget-object v8, p0, Lioniq6/cpclimate/VehicleState;->writable:Ljava/util/Set;

    invoke-interface {v8, v7}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v8

    if-nez v8, :cond_10b

    goto :goto_ec

    .line 872
    :cond_10b
    invoke-interface {v6}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v6

    invoke-interface {v3, v7, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 873
    iget-object v6, p0, Lioniq6/cpclimate/VehicleState;->heldSince:Ljava/util/Map;

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v8

    invoke-interface {v6, v7, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_ec

    .line 875
    :cond_11c
    new-instance p2, Ljava/util/TreeMap;

    iget-object v4, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-direct {p2, v4}, Ljava/util/TreeMap;-><init>(Ljava/util/SortedMap;)V

    invoke-interface {v2, v3, p2}, Lioniq6/cpclimate/VehicleState$Car;->phoneWrote(Ljava/util/Map;Ljava/util/Map;)V

    .line 877
    :goto_126
    new-instance p2, Ljava/util/ArrayList;

    invoke-direct {p2}, Ljava/util/ArrayList;-><init>()V

    .line 878
    new-instance v2, Lioniq6/cpclimate/VehicleState$Out;

    const/4 v3, 0x6

    new-array v3, v3, [Ljava/lang/Object;

    const-string v4, "command"

    const/4 v5, 0x0

    aput-object v4, v3, v5

    const-string v4, "writeResponse"

    const/4 v5, 0x1

    aput-object v4, v3, v5

    const-string v4, "transactionID"

    const/4 v5, 0x2

    aput-object v4, v3, v5

    const/4 v4, 0x3

    aput-object p3, v3, v4

    const-string p3, "errors"

    const/4 v4, 0x4

    aput-object p3, v3, v4

    const/4 p3, 0x5

    aput-object v0, v3, p3

    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object p3

    invoke-static {p3}, Lioniq6/cpclimate/VehicleState;->wrap(Ljava/lang/Object;)[B

    move-result-object p3

    invoke-direct {v2, p1, p3}, Lioniq6/cpclimate/VehicleState$Out;-><init>(I[B)V

    invoke-interface {p2, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 879
    invoke-static {v1}, Lioniq6/cpclimate/VehicleState;->updateNotify(Ljava/util/Map;)Lioniq6/cpclimate/VehicleState$Out;

    move-result-object p1

    if-eqz p1, :cond_161

    .line 880
    invoke-interface {p2, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_161
    return-object p2
.end method


# virtual methods
.method declared-synchronized fromCar(Ljava/util/Map;)Ljava/util/List;
    .registers 13
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Long;",
            "Ljava/lang/Object;",
            ">;)",
            "Ljava/util/List<",
            "Lioniq6/cpclimate/VehicleState$Out;",
            ">;"
        }
    .end annotation

    monitor-enter p0

    .line 769
    :try_start_1
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 770
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    .line 771
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v2

    .line 772
    invoke-interface {p1}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p1

    invoke-interface {p1}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_17
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_96

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/util/Map$Entry;

    .line 773
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->heldSince:Ljava/util/Map;

    invoke-interface {v4}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v6

    invoke-interface {v5, v6}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/Long;

    if-eqz v5, :cond_6e

    .line 776
    invoke-interface {v4}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Ljava/lang/Long;

    invoke-virtual {v6}, Ljava/lang/Long;->longValue()J

    move-result-wide v6

    const-wide/16 v8, 0x23c

    cmp-long v10, v6, v8

    if-nez v10, :cond_44

    const-wide/16 v6, 0x1f40

    goto :goto_46

    :cond_44
    const-wide/16 v6, 0x9c4

    .line 777
    :goto_46
    invoke-virtual {v5}, Ljava/lang/Long;->longValue()J

    move-result-wide v8

    sub-long v8, v2, v8

    cmp-long v5, v8, v6

    if-gez v5, :cond_65

    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->values:Ljava/util/TreeMap;

    invoke-interface {v4}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v6

    invoke-virtual {v5, v6}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    invoke-interface {v4}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v6

    invoke-static {v5, v6}, Lioniq6/cpclimate/VehicleState;->same(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_65

    goto :goto_17

    .line 778
    :cond_65
    iget-object v5, p0, Lioniq6/cpclimate/VehicleState;->heldSince:Ljava/util/Map;

    invoke-interface {v4}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v6

    invoke-interface {v5, v6}, Ljava/util/Map;->remove(Ljava/lang/Object;)Ljava/lang/Object;

    .line 780
    :cond_6e
    invoke-interface {v4}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v5

    sget-object v6, Lioniq6/cpclimate/ClimateMap;->BLANK:Ljava/lang/Object;

    if-ne v5, v6, :cond_84

    .line 781
    invoke-interface {v4}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Ljava/lang/Long;

    invoke-virtual {v4}, Ljava/lang/Long;->longValue()J

    move-result-wide v4

    invoke-direct {p0, v4, v5, v1}, Lioniq6/cpclimate/VehicleState;->carBlanks(JLjava/util/Map;)V

    goto :goto_17

    .line 784
    :cond_84
    invoke-interface {v4}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/Long;

    invoke-virtual {v5}, Ljava/lang/Long;->longValue()J

    move-result-wide v5

    invoke-interface {v4}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v4

    invoke-direct {p0, v5, v6, v4, v0}, Lioniq6/cpclimate/VehicleState;->carSets(JLjava/lang/Object;Ljava/util/Map;)V

    goto :goto_17

    .line 786
    :cond_96
    new-instance p1, Ljava/util/ArrayList;

    invoke-direct {p1}, Ljava/util/ArrayList;-><init>()V

    .line 787
    invoke-interface {v1}, Ljava/util/Map;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_d3

    const/4 v2, 0x4

    .line 789
    new-array v2, v2, [Ljava/lang/Object;

    const-string v3, "command"

    const/4 v4, 0x0

    aput-object v3, v2, v4

    const-string v3, "updateNotify"

    const/4 v4, 0x1

    aput-object v3, v2, v4

    const-string v3, "errors"

    const/4 v5, 0x2

    aput-object v3, v2, v5

    const/4 v3, 0x3

    aput-object v1, v2, v3

    invoke-static {v2}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v1

    .line 790
    invoke-interface {v0}, Ljava/util/Map;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_c5

    const-string v2, "values"

    invoke-interface {v1, v2, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 791
    :cond_c5
    new-instance v0, Lioniq6/cpclimate/VehicleState$Out;

    invoke-static {v1}, Lioniq6/cpclimate/VehicleState;->wrap(Ljava/lang/Object;)[B

    move-result-object v1

    invoke-direct {v0, v4, v1}, Lioniq6/cpclimate/VehicleState$Out;-><init>(I[B)V

    invoke-interface {p1, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_d1
    .catchall {:try_start_1 .. :try_end_d1} :catchall_de

    .line 792
    monitor-exit p0

    return-object p1

    .line 794
    :cond_d3
    :try_start_d3
    invoke-static {v0}, Lioniq6/cpclimate/VehicleState;->updateNotify(Ljava/util/Map;)Lioniq6/cpclimate/VehicleState$Out;

    move-result-object v0

    if-eqz v0, :cond_dc

    .line 795
    invoke-interface {p1, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_dc
    .catchall {:try_start_d3 .. :try_end_dc} :catchall_de

    .line 796
    :cond_dc
    monitor-exit p0

    return-object p1

    :catchall_de
    move-exception p1

    :try_start_df
    monitor-exit p0
    :try_end_e0
    .catchall {:try_start_df .. :try_end_e0} :catchall_de

    goto :goto_e2

    :goto_e1
    throw p1

    :goto_e2
    goto :goto_e1
.end method

.method declared-synchronized handle(I[B)Ljava/util/List;
    .registers 13
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(I[B)",
            "Ljava/util/List<",
            "Lioniq6/cpclimate/VehicleState$Out;",
            ">;"
        }
    .end annotation

    const-string v0, "\""

    const-string v1, "VS phone sent "

    const-string v2, "VS message for plugin "

    const-string v3, "VS a "

    monitor-enter p0

    .line 718
    :try_start_9
    new-instance v4, Ljava/util/ArrayList;

    invoke-direct {v4}, Ljava/util/ArrayList;-><init>()V
    :try_end_e
    .catchall {:try_start_9 .. :try_end_e} :catchall_190

    .line 721
    :try_start_e
    invoke-static {p2}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object p2
    :try_end_12
    .catch Ljava/lang/IllegalArgumentException; {:try_start_e .. :try_end_12} :catch_177
    .catchall {:try_start_e .. :try_end_12} :catchall_190

    .line 726
    :try_start_12
    const-string v3, "pluginID"

    invoke-static {p2, v3}, Lioniq6/cpclimate/VehicleState;->get(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v3

    invoke-static {v3}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v3

    .line 728
    const-string v5, "pluginData"

    invoke-static {p2, v5}, Lioniq6/cpclimate/VehicleState;->get(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v5

    instance-of v5, v5, [B
    :try_end_24
    .catchall {:try_start_12 .. :try_end_24} :catchall_190

    if-eqz v5, :cond_33

    .line 730
    :try_start_26
    const-string v5, "pluginData"

    invoke-static {p2, v5}, Lioniq6/cpclimate/VehicleState;->get(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p2

    check-cast p2, [B

    invoke-static {p2}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object p2
    :try_end_32
    .catch Ljava/lang/IllegalArgumentException; {:try_start_26 .. :try_end_32} :catch_33
    .catchall {:try_start_26 .. :try_end_32} :catchall_190

    goto :goto_34

    :catch_33
    :cond_33
    const/4 p2, 0x0

    :goto_34
    if-eqz p2, :cond_15f

    if-eqz v3, :cond_15f

    .line 735
    :try_start_38
    invoke-virtual {v3}, Ljava/lang/Long;->longValue()J

    move-result-wide v5

    const-wide/16 v7, 0x0

    cmp-long v9, v5, v7

    if-eqz v9, :cond_44

    goto/16 :goto_15f

    .line 739
    :cond_44
    const-string v2, "transactionID"

    invoke-static {p2, v2}, Lioniq6/cpclimate/VehicleState;->get(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v2

    .line 740
    const-string v3, "values"

    invoke-static {p2, v3}, Lioniq6/cpclimate/VehicleState;->get(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v3

    .line 741
    const-string v5, "command"

    invoke-static {p2, v5}, Lioniq6/cpclimate/VehicleState;->get(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p2

    .line 742
    const-string v5, "configRequest"

    invoke-virtual {v5, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    const/4 v6, 0x0

    if-eqz v5, :cond_a2

    .line 743
    iget-object p2, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string v0, "VS phone reads the vehicle description"

    invoke-interface {p2, v0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    .line 744
    new-instance p2, Lioniq6/cpclimate/VehicleState$Out;

    iget-object v0, p0, Lioniq6/cpclimate/VehicleState;->accessories:Lioniq6/cpclimate/OpackCodec$Raw;

    const/4 v1, 0x2

    new-array v3, v1, [Ljava/lang/Object;

    const-string v5, "accessories"

    aput-object v5, v3, v6

    const/4 v5, 0x1

    aput-object v0, v3, v5

    .line 745
    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v0

    const/4 v3, 0x6

    new-array v3, v3, [Ljava/lang/Object;

    const-string v7, "command"

    aput-object v7, v3, v6

    const-string v6, "configResponse"

    aput-object v6, v3, v5

    const-string v5, "transactionID"

    aput-object v5, v3, v1

    const/4 v1, 0x3

    aput-object v2, v3, v1

    const-string v1, "values"

    const/4 v2, 0x4

    aput-object v1, v3, v2

    const/4 v1, 0x5

    aput-object v0, v3, v1

    .line 744
    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->dict([Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/VehicleState;->wrap(Ljava/lang/Object;)[B

    move-result-object v0

    invoke-direct {p2, p1, v0}, Lioniq6/cpclimate/VehicleState$Out;-><init>(I[B)V

    invoke-interface {v4, p2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_15d

    .line 746
    :cond_a2
    const-string v5, "registerRequest"

    invoke-virtual {v5, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_e3

    .line 747
    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->list(Ljava/lang/Object;)Ljava/util/List;

    move-result-object p2

    .line 748
    new-instance v0, Lioniq6/cpclimate/VehicleState$Out;

    invoke-direct {p0, p2, v2}, Lioniq6/cpclimate/VehicleState;->follow(Ljava/util/List;Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/VehicleState;->wrap(Ljava/lang/Object;)[B

    move-result-object v1

    invoke-direct {v0, p1, v1}, Lioniq6/cpclimate/VehicleState$Out;-><init>(I[B)V

    invoke-interface {v4, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 750
    invoke-static {v6}, Lioniq6/cpclimate/VehicleState;->historySlot(I)J

    move-result-wide v0

    const-wide/16 v2, 0x1

    add-long/2addr v0, v2

    invoke-static {p2, v0, v1}, Lioniq6/cpclimate/VehicleState;->hasIid(Ljava/util/List;J)Z

    move-result p1

    if-eqz p1, :cond_d2

    invoke-direct {p0}, Lioniq6/cpclimate/VehicleState;->historyUpdate()Ljava/util/List;

    move-result-object p1

    invoke-interface {v4, p1}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    :cond_d2
    const-wide/16 v0, 0xc0e

    .line 751
    invoke-static {p2, v0, v1}, Lioniq6/cpclimate/VehicleState;->hasIid(Ljava/util/List;J)Z

    move-result p1

    if-eqz p1, :cond_15d

    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    const-string p2, "VS phone is ready for notifications (not shown by M3)"

    invoke-interface {p1, p2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    goto/16 :goto_15d

    .line 752
    :cond_e3
    const-string v5, "readRequest"

    invoke-virtual {v5, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_100

    .line 753
    new-instance p2, Lioniq6/cpclimate/VehicleState$Out;

    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->list(Ljava/lang/Object;)Ljava/util/List;

    move-result-object v0

    invoke-direct {p0, v0, v2}, Lioniq6/cpclimate/VehicleState;->read(Ljava/util/List;Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/VehicleState;->wrap(Ljava/lang/Object;)[B

    move-result-object v0

    invoke-direct {p2, p1, v0}, Lioniq6/cpclimate/VehicleState$Out;-><init>(I[B)V

    invoke-interface {v4, p2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_15d

    .line 754
    :cond_100
    const-string v5, "writeRequest"

    invoke-virtual {v5, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_114

    .line 755
    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->map(Ljava/lang/Object;)Ljava/util/Map;

    move-result-object p2

    invoke-direct {p0, p1, p2, v2}, Lioniq6/cpclimate/VehicleState;->write(ILjava/util/Map;Ljava/lang/Object;)Ljava/util/List;

    move-result-object p1

    invoke-interface {v4, p1}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    goto :goto_15d

    .line 756
    :cond_114
    const-string v5, "controlRequest"

    invoke-virtual {v5, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_131

    .line 757
    new-instance p2, Lioniq6/cpclimate/VehicleState$Out;

    invoke-static {v3}, Lioniq6/cpclimate/VehicleState;->map(Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v0

    invoke-direct {p0, v0, v2}, Lioniq6/cpclimate/VehicleState;->control(Ljava/util/Map;Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/VehicleState;->wrap(Ljava/lang/Object;)[B

    move-result-object v0

    invoke-direct {p2, p1, v0}, Lioniq6/cpclimate/VehicleState$Out;-><init>(I[B)V

    invoke-interface {v4, p2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_15d

    .line 759
    :cond_131
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    if-nez p2, :cond_13d

    const-string p2, "no command"

    goto :goto_14e

    :cond_13d
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string p2, "\""

    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    :goto_14e
    invoke-virtual {v2, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p2, ", not handled"

    invoke-virtual {v2, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-interface {p1, p2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_15d
    .catchall {:try_start_38 .. :try_end_15d} :catchall_190

    .line 761
    :cond_15d
    :goto_15d
    monitor-exit p0

    return-object v4

    .line 736
    :cond_15f
    :goto_15f
    :try_start_15f
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v0, " without readable data, dropped"

    invoke-virtual {p2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-interface {p1, p2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_175
    .catchall {:try_start_15f .. :try_end_175} :catchall_190

    .line 737
    monitor-exit p0

    return-object v4

    .line 723
    :catch_177
    :try_start_177
    iget-object p1, p0, Lioniq6/cpclimate/VehicleState;->out:Lioniq6/cpclimate/VsChannel$Log;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    array-length p2, p2

    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p2, " B message is not OPACK"

    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-interface {p1, p2}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V
    :try_end_18e
    .catchall {:try_start_177 .. :try_end_18e} :catchall_190

    .line 724
    monitor-exit p0

    return-object v4

    :catchall_190
    move-exception p1

    :try_start_191
    monitor-exit p0
    :try_end_192
    .catchall {:try_start_191 .. :try_end_192} :catchall_190

    throw p1
.end method

.method vspi()[B
    .registers 7

    .line 659
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 660
    const-string v1, "name"

    const-string v2, "LIVI"

    invoke-interface {v0, v1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v3, 0x0

    .line 661
    invoke-static {v3, v4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v1

    const-string v3, "pluginID"

    invoke-interface {v0, v3, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 662
    iget-object v3, p0, Lioniq6/cpclimate/VehicleState;->accessories:Lioniq6/cpclimate/OpackCodec$Raw;

    iget-object v3, v3, Lioniq6/cpclimate/OpackCodec$Raw;->b:[B

    invoke-static {v3}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object v3

    const-string v4, "accessories"

    invoke-interface {v0, v4, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 663
    new-instance v3, Ljava/util/LinkedHashMap;

    invoke-direct {v3}, Ljava/util/LinkedHashMap;-><init>()V

    .line 664
    invoke-interface {v3, v2, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 665
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    .line 666
    const-string v2, "protocolVersion"

    const-string v4, "1.0"

    invoke-interface {v1, v2, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v4, 0x1

    .line 667
    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    const-string v4, "pluginCount"

    invoke-interface {v1, v4, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 668
    const-string v2, "pluginMapping"

    invoke-interface {v1, v2, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 669
    new-instance v2, Ljava/util/ArrayList;

    invoke-direct {v2}, Ljava/util/ArrayList;-><init>()V

    .line 670
    invoke-interface {v2, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 671
    const-string v0, "pluginConfigs"

    invoke-interface {v1, v0, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 672
    invoke-static {v1}, Lioniq6/cpclimate/Bplist;->encode(Ljava/lang/Object;)[B

    move-result-object v0

    return-object v0
.end method
