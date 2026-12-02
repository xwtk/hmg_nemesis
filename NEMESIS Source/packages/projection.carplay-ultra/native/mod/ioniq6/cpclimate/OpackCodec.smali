.class final Lioniq6/cpclimate/OpackCodec;
.super Ljava/lang/Object;
.source "OpackCodec.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/OpackCodec$Uuid;,
        Lioniq6/cpclimate/OpackCodec$Raw;
    }
.end annotation


# instance fields
.field private at:I

.field private final buf:[B

.field private depth:I

.field private final seen:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method private constructor <init>([B)V
    .registers 3

    .line 49
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 47
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/OpackCodec;->seen:Ljava/util/List;

    .line 50
    iput-object p1, p0, Lioniq6/cpclimate/OpackCodec;->buf:[B

    return-void
.end method

.method static asLong(Ljava/lang/Object;)Ljava/lang/Long;
    .registers 3

    .line 236
    instance-of v0, p0, Ljava/lang/Long;

    if-eqz v0, :cond_7

    check-cast p0, Ljava/lang/Long;

    return-object p0

    :cond_7
    instance-of v0, p0, Ljava/lang/Integer;

    if-eqz v0, :cond_17

    check-cast p0, Ljava/lang/Integer;

    invoke-virtual {p0}, Ljava/lang/Integer;->intValue()I

    move-result p0

    int-to-long v0, p0

    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p0

    return-object p0

    :cond_17
    const/4 p0, 0x0

    return-object p0
.end method

.method static decode([B)Ljava/lang/Object;
    .registers 3

    .line 56
    :try_start_0
    new-instance v0, Lioniq6/cpclimate/OpackCodec;

    invoke-direct {v0, p0}, Lioniq6/cpclimate/OpackCodec;-><init>([B)V

    .line 57
    invoke-direct {v0}, Lioniq6/cpclimate/OpackCodec;->value()Ljava/lang/Object;

    move-result-object v1

    .line 58
    iget v0, v0, Lioniq6/cpclimate/OpackCodec;->at:I

    array-length p0, p0

    if-ne v0, p0, :cond_f

    return-object v1

    :cond_f
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string v0, "trailing bytes"

    invoke-direct {p0, v0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
    :try_end_17
    .catch Ljava/lang/IllegalArgumentException; {:try_start_0 .. :try_end_17} :catch_22
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_17} :catch_17

    :catch_17
    move-exception p0

    .line 63
    new-instance v0, Ljava/lang/IllegalArgumentException;

    invoke-virtual {p0}, Ljava/lang/RuntimeException;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-direct {v0, p0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw v0

    :catch_22
    move-exception p0

    .line 61
    throw p0
.end method

.method static encode(Ljava/lang/Object;)[B
    .registers 2

    .line 158
    new-instance v0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v0}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 159
    invoke-static {v0, p0}, Lioniq6/cpclimate/OpackCodec;->write(Ljava/io/ByteArrayOutputStream;Ljava/lang/Object;)V

    .line 160
    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p0

    return-object p0
.end method

.method private item()Ljava/lang/Object;
    .registers 11

    .line 108
    invoke-direct {p0}, Lioniq6/cpclimate/OpackCodec;->take()I

    move-result v0

    const/4 v1, 0x1

    if-ne v0, v1, :cond_a

    .line 109
    sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    return-object v0

    :cond_a
    const/4 v2, 0x2

    if-ne v0, v2, :cond_10

    .line 110
    sget-object v0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    return-object v0

    :cond_10
    const/4 v2, 0x4

    if-ne v0, v2, :cond_15

    const/4 v0, 0x0

    return-object v0

    :cond_15
    const/4 v3, 0x7

    if-ne v0, v3, :cond_1f

    const-wide/16 v0, -0x1

    .line 113
    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    return-object v0

    :cond_1f
    const/4 v3, 0x5

    if-ne v0, v3, :cond_32

    .line 114
    new-instance v0, Lioniq6/cpclimate/OpackCodec$Uuid;

    const/16 v1, 0x10

    invoke-direct {p0, v1}, Lioniq6/cpclimate/OpackCodec;->take(I)[B

    move-result-object v1

    invoke-direct {v0, v1}, Lioniq6/cpclimate/OpackCodec$Uuid;-><init>([B)V

    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->remember(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    return-object v0

    :cond_32
    const/4 v3, 0x6

    const/16 v4, 0x8

    if-eq v0, v3, :cond_15f

    const/16 v3, 0x36

    if-ne v0, v3, :cond_3d

    goto/16 :goto_15f

    :cond_3d
    const/16 v3, 0x35

    if-ne v0, v3, :cond_54

    .line 116
    invoke-direct {p0, v2}, Lioniq6/cpclimate/OpackCodec;->unsigned(I)J

    move-result-wide v0

    long-to-int v1, v0

    invoke-static {v1}, Ljava/lang/Float;->intBitsToFloat(I)F

    move-result v0

    float-to-double v0, v0

    invoke-static {v0, v1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->remember(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    return-object v0

    :cond_54
    const/16 v2, 0x30

    if-lt v0, v4, :cond_61

    if-ge v0, v2, :cond_61

    sub-int/2addr v0, v4

    int-to-long v0, v0

    .line 117
    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    return-object v0

    :cond_61
    const/16 v3, 0x40

    if-lt v0, v2, :cond_7f

    const/16 v5, 0x33

    if-gt v0, v5, :cond_7f

    sub-int/2addr v0, v2

    shl-int v0, v1, v0

    .line 120
    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->unsigned(I)J

    move-result-wide v1

    mul-int/lit8 v0, v0, 0x8

    sub-int/2addr v3, v0

    shl-long v0, v1, v3

    shr-long/2addr v0, v3

    .line 122
    invoke-static {v0, v1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->remember(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    return-object v0

    :cond_7f
    if-lt v0, v3, :cond_9d

    const/16 v2, 0x64

    if-gt v0, v2, :cond_9d

    .line 124
    new-instance v1, Ljava/lang/String;

    invoke-direct {p0, v0, v3}, Lioniq6/cpclimate/OpackCodec;->len(II)I

    move-result v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->take(I)[B

    move-result-object v0

    const-string v2, "UTF-8"

    invoke-static {v2}, Ljava/nio/charset/Charset;->forName(Ljava/lang/String;)Ljava/nio/charset/Charset;

    move-result-object v2

    invoke-direct {v1, v0, v2}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    invoke-direct {p0, v1}, Lioniq6/cpclimate/OpackCodec;->remember(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    return-object v0

    :cond_9d
    const/16 v2, 0x70

    if-lt v0, v2, :cond_b2

    const/16 v3, 0x94

    if-gt v0, v3, :cond_b2

    .line 125
    invoke-direct {p0, v0, v2}, Lioniq6/cpclimate/OpackCodec;->len(II)I

    move-result v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->take(I)[B

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->remember(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    return-object v0

    :cond_b2
    const/16 v2, 0xc0

    const/16 v3, 0xa0

    if-lt v0, v3, :cond_c0

    if-gt v0, v2, :cond_c0

    sub-int/2addr v0, v3

    .line 126
    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->ref(I)Ljava/lang/Object;

    move-result-object v0

    return-object v0

    :cond_c0
    const/16 v3, 0xc1

    if-lt v0, v3, :cond_d3

    const/16 v3, 0xc4

    if-gt v0, v3, :cond_d3

    sub-int/2addr v0, v2

    .line 127
    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->unsigned(I)J

    move-result-wide v0

    long-to-int v1, v0

    invoke-direct {p0, v1}, Lioniq6/cpclimate/OpackCodec;->ref(I)Ljava/lang/Object;

    move-result-object v0

    return-object v0

    :cond_d3
    const/4 v2, 0x3

    const/16 v3, 0xd0

    const/4 v4, 0x0

    if-lt v0, v3, :cond_10c

    const/16 v5, 0xdf

    if-gt v0, v5, :cond_10c

    if-ne v0, v5, :cond_e1

    const/4 v5, 0x1

    goto :goto_e2

    :cond_e1
    const/4 v5, 0x0

    .line 130
    :goto_e2
    new-instance v6, Ljava/util/ArrayList;

    invoke-direct {v6}, Ljava/util/ArrayList;-><init>()V

    :goto_e7
    if-nez v5, :cond_ef

    add-int/lit16 v7, v0, -0xd0

    if-ge v4, v7, :cond_ee

    goto :goto_ef

    :cond_ee
    return-object v6

    :cond_ef
    :goto_ef
    if-eqz v5, :cond_102

    .line 132
    iget v7, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    iget-object v8, p0, Lioniq6/cpclimate/OpackCodec;->buf:[B

    array-length v9, v8

    if-ge v7, v9, :cond_102

    aget-byte v8, v8, v7

    and-int/lit16 v8, v8, 0xff

    if-ne v8, v2, :cond_102

    add-int/2addr v7, v1

    iput v7, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    return-object v6

    .line 133
    :cond_102
    invoke-direct {p0}, Lioniq6/cpclimate/OpackCodec;->value()Ljava/lang/Object;

    move-result-object v7

    invoke-interface {v6, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    add-int/lit8 v4, v4, 0x1

    goto :goto_e7

    :cond_10c
    const/16 v3, 0xe0

    if-lt v0, v3, :cond_147

    const/16 v5, 0xef

    if-gt v0, v5, :cond_147

    if-ne v0, v5, :cond_118

    const/4 v5, 0x1

    goto :goto_119

    :cond_118
    const/4 v5, 0x0

    .line 139
    :goto_119
    new-instance v6, Ljava/util/LinkedHashMap;

    invoke-direct {v6}, Ljava/util/LinkedHashMap;-><init>()V

    :goto_11e
    if-nez v5, :cond_126

    add-int/lit16 v7, v0, -0xe0

    if-ge v4, v7, :cond_125

    goto :goto_126

    :cond_125
    return-object v6

    :cond_126
    :goto_126
    if-eqz v5, :cond_139

    .line 141
    iget v7, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    iget-object v8, p0, Lioniq6/cpclimate/OpackCodec;->buf:[B

    array-length v9, v8

    if-ge v7, v9, :cond_139

    aget-byte v8, v8, v7

    and-int/lit16 v8, v8, 0xff

    if-ne v8, v2, :cond_139

    add-int/2addr v7, v1

    iput v7, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    return-object v6

    .line 142
    :cond_139
    invoke-direct {p0}, Lioniq6/cpclimate/OpackCodec;->value()Ljava/lang/Object;

    move-result-object v7

    .line 143
    invoke-direct {p0}, Lioniq6/cpclimate/OpackCodec;->value()Ljava/lang/Object;

    move-result-object v8

    invoke-interface {v6, v7, v8}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v4, v4, 0x1

    goto :goto_11e

    .line 147
    :cond_147
    new-instance v1, Ljava/lang/IllegalArgumentException;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "tag 0x"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v0}, Ljava/lang/Integer;->toHexString(I)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw v1

    .line 115
    :cond_15f
    :goto_15f
    invoke-direct {p0, v4}, Lioniq6/cpclimate/OpackCodec;->unsigned(I)J

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/Double;->longBitsToDouble(J)D

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/OpackCodec;->remember(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    return-object v0
.end method

.method private len(II)I
    .registers 6

    sub-int/2addr p1, p2

    const/16 p2, 0x20

    if-gt p1, p2, :cond_6

    return p1

    :cond_6
    sub-int/2addr p1, p2

    .line 88
    invoke-direct {p0, p1}, Lioniq6/cpclimate/OpackCodec;->unsigned(I)J

    move-result-wide p1

    const-wide/16 v0, 0x0

    cmp-long v2, p1, v0

    if-ltz v2, :cond_1b

    .line 89
    iget-object v0, p0, Lioniq6/cpclimate/OpackCodec;->buf:[B

    array-length v0, v0

    int-to-long v0, v0

    cmp-long v2, p1, v0

    if-gtz v2, :cond_1b

    long-to-int p2, p1

    return p2

    :cond_1b
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "length"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method private ref(I)Ljava/lang/Object;
    .registers 5

    if-ltz p1, :cond_11

    .line 151
    iget-object v0, p0, Lioniq6/cpclimate/OpackCodec;->seen:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v0

    if-ge p1, v0, :cond_11

    .line 152
    iget-object v0, p0, Lioniq6/cpclimate/OpackCodec;->seen:Ljava/util/List;

    invoke-interface {v0, p1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p1

    return-object p1

    .line 151
    :cond_11
    new-instance v0, Ljava/lang/IllegalArgumentException;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "ref "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {v0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw v0
.end method

.method private remember(Ljava/lang/Object;)Ljava/lang/Object;
    .registers 3

    .line 94
    iget-object v0, p0, Lioniq6/cpclimate/OpackCodec;->seen:Ljava/util/List;

    invoke-interface {v0, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    return-object p1
.end method

.method private take()I
    .registers 4

    .line 68
    iget v0, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    iget-object v1, p0, Lioniq6/cpclimate/OpackCodec;->buf:[B

    array-length v2, v1

    if-ge v0, v2, :cond_10

    add-int/lit8 v2, v0, 0x1

    .line 69
    iput v2, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    aget-byte v0, v1, v0

    and-int/lit16 v0, v0, 0xff

    return v0

    .line 68
    :cond_10
    new-instance v0, Ljava/lang/IllegalArgumentException;

    const-string v1, "short"

    invoke-direct {v0, v1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw v0
.end method

.method private take(I)[B
    .registers 6

    if-ltz p1, :cond_17

    .line 73
    iget v0, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    add-int v1, v0, p1

    iget-object v2, p0, Lioniq6/cpclimate/OpackCodec;->buf:[B

    array-length v3, v2

    if-gt v1, v3, :cond_17

    add-int v1, v0, p1

    .line 74
    invoke-static {v2, v0, v1}, Ljava/util/Arrays;->copyOfRange([BII)[B

    move-result-object v0

    .line 75
    iget v1, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    add-int/2addr v1, p1

    iput v1, p0, Lioniq6/cpclimate/OpackCodec;->at:I

    return-object v0

    .line 73
    :cond_17
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string v0, "short"

    invoke-direct {p1, v0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method private unsigned(I)J
    .registers 8

    const-wide/16 v0, 0x0

    const/4 v2, 0x0

    :goto_3
    if-ge v2, p1, :cond_11

    .line 81
    invoke-direct {p0}, Lioniq6/cpclimate/OpackCodec;->take()I

    move-result v3

    int-to-long v3, v3

    mul-int/lit8 v5, v2, 0x8

    shl-long/2addr v3, v5

    or-long/2addr v0, v3

    add-int/lit8 v2, v2, 0x1

    goto :goto_3

    :cond_11
    return-wide v0
.end method

.method private value()Ljava/lang/Object;
    .registers 3

    .line 99
    iget v0, p0, Lioniq6/cpclimate/OpackCodec;->depth:I

    add-int/lit8 v0, v0, 0x1

    iput v0, p0, Lioniq6/cpclimate/OpackCodec;->depth:I

    const/16 v1, 0x40

    if-gt v0, v1, :cond_1d

    .line 101
    :try_start_a
    invoke-direct {p0}, Lioniq6/cpclimate/OpackCodec;->item()Ljava/lang/Object;

    move-result-object v0
    :try_end_e
    .catchall {:try_start_a .. :try_end_e} :catchall_15

    .line 103
    iget v1, p0, Lioniq6/cpclimate/OpackCodec;->depth:I

    add-int/lit8 v1, v1, -0x1

    iput v1, p0, Lioniq6/cpclimate/OpackCodec;->depth:I

    return-object v0

    :catchall_15
    move-exception v0

    iget v1, p0, Lioniq6/cpclimate/OpackCodec;->depth:I

    add-int/lit8 v1, v1, -0x1

    iput v1, p0, Lioniq6/cpclimate/OpackCodec;->depth:I

    .line 104
    throw v0

    .line 99
    :cond_1d
    new-instance v0, Ljava/lang/IllegalArgumentException;

    const-string v1, "deep"

    invoke-direct {v0, v1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw v0
.end method

.method static write(Ljava/io/ByteArrayOutputStream;Ljava/lang/Object;)V
    .registers 12

    const/4 v0, 0x4

    if-nez p1, :cond_7

    .line 186
    invoke-virtual {p0, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    .line 187
    :cond_7
    instance-of v1, p1, Lioniq6/cpclimate/OpackCodec$Raw;

    const/4 v2, 0x0

    if-eqz v1, :cond_15

    .line 188
    check-cast p1, Lioniq6/cpclimate/OpackCodec$Raw;

    iget-object p1, p1, Lioniq6/cpclimate/OpackCodec$Raw;->b:[B

    .line 189
    array-length v0, p1

    invoke-virtual {p0, p1, v2, v0}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    return-void

    .line 190
    :cond_15
    instance-of v1, p1, Ljava/lang/Boolean;

    const/4 v3, 0x2

    const/4 v4, 0x1

    if-eqz v1, :cond_28

    .line 191
    check-cast p1, Ljava/lang/Boolean;

    invoke-virtual {p1}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p1

    if-eqz p1, :cond_24

    const/4 v3, 0x1

    :cond_24
    invoke-virtual {p0, v3}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    .line 192
    :cond_28
    instance-of v1, p1, Ljava/lang/Integer;

    const/16 v5, 0x8

    if-nez v1, :cond_116

    instance-of v1, p1, Ljava/lang/Long;

    if-eqz v1, :cond_34

    goto/16 :goto_116

    .line 201
    :cond_34
    instance-of v0, p1, Ljava/lang/Double;

    if-nez v0, :cond_fa

    instance-of v0, p1, Ljava/lang/Float;

    if-eqz v0, :cond_3e

    goto/16 :goto_fa

    .line 205
    :cond_3e
    instance-of v0, p1, Ljava/lang/String;

    if-eqz v0, :cond_59

    .line 206
    check-cast p1, Ljava/lang/String;

    const-string v0, "UTF-8"

    invoke-static {v0}, Ljava/nio/charset/Charset;->forName(Ljava/lang/String;)Ljava/nio/charset/Charset;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object p1

    const/16 v0, 0x40

    .line 207
    array-length v1, p1

    invoke-static {p0, v0, v1}, Lioniq6/cpclimate/OpackCodec;->writeLen(Ljava/io/ByteArrayOutputStream;II)V

    .line 208
    array-length v0, p1

    invoke-virtual {p0, p1, v2, v0}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    return-void

    .line 209
    :cond_59
    instance-of v0, p1, [B

    if-eqz v0, :cond_6a

    .line 210
    check-cast p1, [B

    const/16 v0, 0x70

    .line 211
    array-length v1, p1

    invoke-static {p0, v0, v1}, Lioniq6/cpclimate/OpackCodec;->writeLen(Ljava/io/ByteArrayOutputStream;II)V

    .line 212
    array-length v0, p1

    invoke-virtual {p0, p1, v2, v0}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    return-void

    .line 213
    :cond_6a
    instance-of v0, p1, Lioniq6/cpclimate/OpackCodec$Uuid;

    if-eqz v0, :cond_7c

    const/4 v0, 0x5

    .line 214
    invoke-virtual {p0, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 215
    check-cast p1, Lioniq6/cpclimate/OpackCodec$Uuid;

    iget-object p1, p1, Lioniq6/cpclimate/OpackCodec$Uuid;->b:[B

    const/16 v0, 0x10

    invoke-virtual {p0, p1, v2, v0}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    return-void

    .line 216
    :cond_7c
    instance-of v0, p1, Ljava/util/List;

    const/4 v1, 0x3

    if-eqz v0, :cond_a5

    .line 217
    check-cast p1, Ljava/util/List;

    const/16 v0, 0xd0

    .line 218
    invoke-interface {p1}, Ljava/util/List;->size()I

    move-result v2

    invoke-static {p0, v0, v2}, Lioniq6/cpclimate/OpackCodec;->writeCount(Ljava/io/ByteArrayOutputStream;II)Z

    move-result v0

    .line 219
    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_91
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_9f

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    invoke-static {p0, v2}, Lioniq6/cpclimate/OpackCodec;->write(Ljava/io/ByteArrayOutputStream;Ljava/lang/Object;)V

    goto :goto_91

    :cond_9f
    if-eqz v0, :cond_15d

    .line 220
    invoke-virtual {p0, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    .line 221
    :cond_a5
    instance-of v0, p1, Ljava/util/Map;

    if-eqz v0, :cond_de

    .line 222
    check-cast p1, Ljava/util/Map;

    const/16 v0, 0xe0

    .line 223
    invoke-interface {p1}, Ljava/util/Map;->size()I

    move-result v2

    invoke-static {p0, v0, v2}, Lioniq6/cpclimate/OpackCodec;->writeCount(Ljava/io/ByteArrayOutputStream;II)Z

    move-result v0

    .line 224
    invoke-interface {p1}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object p1

    invoke-interface {p1}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_bd
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_d8

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/Map$Entry;

    .line 225
    invoke-interface {v2}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v3

    invoke-static {p0, v3}, Lioniq6/cpclimate/OpackCodec;->write(Ljava/io/ByteArrayOutputStream;Ljava/lang/Object;)V

    .line 226
    invoke-interface {v2}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v2

    invoke-static {p0, v2}, Lioniq6/cpclimate/OpackCodec;->write(Ljava/io/ByteArrayOutputStream;Ljava/lang/Object;)V

    goto :goto_bd

    :cond_d8
    if-eqz v0, :cond_15d

    .line 228
    invoke-virtual {p0, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    .line 230
    :cond_de
    new-instance p0, Ljava/lang/IllegalArgumentException;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "can\'t write "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/Class;->getName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 202
    :cond_fa
    :goto_fa
    check-cast p1, Ljava/lang/Number;

    invoke-virtual {p1}, Ljava/lang/Number;->doubleValue()D

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/Double;->doubleToLongBits(D)J

    move-result-wide v0

    const/16 p1, 0x36

    .line 203
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    :goto_109
    if-ge v2, v5, :cond_15d

    mul-int/lit8 p1, v2, 0x8

    ushr-long v3, v0, p1

    long-to-int p1, v3

    .line 204
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    add-int/lit8 v2, v2, 0x1

    goto :goto_109

    .line 193
    :cond_116
    :goto_116
    check-cast p1, Ljava/lang/Number;

    invoke-virtual {p1}, Ljava/lang/Number;->longValue()J

    move-result-wide v6

    const-wide/16 v8, 0x0

    cmp-long p1, v6, v8

    if-ltz p1, :cond_12e

    const-wide/16 v8, 0x27

    cmp-long p1, v6, v8

    if-gtz p1, :cond_12e

    long-to-int p1, v6

    add-int/2addr p1, v5

    .line 195
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    :cond_12e
    long-to-int p1, v6

    int-to-byte v1, p1

    int-to-long v8, v1

    cmp-long v1, v6, v8

    if-nez v1, :cond_137

    const/4 v0, 0x1

    goto :goto_147

    :cond_137
    int-to-short v1, p1

    int-to-long v8, v1

    cmp-long v1, v6, v8

    if-nez v1, :cond_13f

    const/4 v0, 0x2

    goto :goto_147

    :cond_13f
    int-to-long v3, p1

    cmp-long p1, v6, v3

    if-nez p1, :cond_145

    goto :goto_147

    :cond_145
    const/16 v0, 0x8

    .line 199
    :goto_147
    invoke-static {v0}, Ljava/lang/Integer;->numberOfTrailingZeros(I)I

    move-result p1

    add-int/lit8 p1, p1, 0x30

    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    :goto_150
    if-ge v2, v0, :cond_15d

    mul-int/lit8 p1, v2, 0x8

    ushr-long v3, v6, p1

    long-to-int p1, v3

    .line 200
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    add-int/lit8 v2, v2, 0x1

    goto :goto_150

    :cond_15d
    return-void
.end method

.method static writeCount(Ljava/io/ByteArrayOutputStream;II)Z
    .registers 4

    const/16 v0, 0xe

    if-gt p2, v0, :cond_a

    add-int/2addr p1, p2

    .line 176
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    const/4 p0, 0x0

    return p0

    :cond_a
    add-int/lit8 p1, p1, 0xf

    .line 179
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    const/4 p0, 0x1

    return p0
.end method

.method static writeLen(Ljava/io/ByteArrayOutputStream;II)V
    .registers 5

    const/16 v0, 0x20

    if-gt p2, v0, :cond_9

    add-int/2addr p1, p2

    .line 165
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    :cond_9
    const/16 v1, 0xff

    if-gt p2, v1, :cond_f

    const/4 v1, 0x1

    goto :goto_1e

    :cond_f
    const v1, 0xffff

    if-gt p2, v1, :cond_16

    const/4 v1, 0x2

    goto :goto_1e

    :cond_16
    const v1, 0xffffff

    if-gt p2, v1, :cond_1d

    const/4 v1, 0x3

    goto :goto_1e

    :cond_1d
    const/4 v1, 0x4

    :goto_1e
    add-int/2addr p1, v0

    add-int/2addr p1, v1

    .line 169
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    const/4 p1, 0x0

    :goto_24
    if-ge p1, v1, :cond_30

    mul-int/lit8 v0, p1, 0x8

    ushr-int v0, p2, v0

    .line 170
    invoke-virtual {p0, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    add-int/lit8 p1, p1, 0x1

    goto :goto_24

    :cond_30
    return-void
.end method
