.class final Lioniq6/cpclimate/Opack;
.super Ljava/lang/Object;
.source "Opack.java"


# static fields
.field static final MAX_DEPTH:I = 0x40


# instance fields
.field private at:I

.field private final buf:[B

.field private depth:I

.field private final seen:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method private constructor <init>([B)V
    .registers 3

    .line 18
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 16
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/Opack;->seen:Ljava/util/List;

    .line 19
    iput-object p1, p0, Lioniq6/cpclimate/Opack;->buf:[B

    return-void
.end method

.method static hex([B)Ljava/lang/String;
    .registers 7

    .line 135
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    .line 136
    array-length v1, p0

    const/4 v2, 0x0

    const/4 v3, 0x0

    :goto_8
    if-ge v3, v1, :cond_23

    aget-byte v4, p0, v3

    and-int/lit16 v4, v4, 0xff

    invoke-static {v4}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v4

    const/4 v5, 0x1

    new-array v5, v5, [Ljava/lang/Object;

    aput-object v4, v5, v2

    const-string v4, "%02x"

    invoke-static {v4, v5}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v0, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v3, v3, 0x1

    goto :goto_8

    .line 137
    :cond_23
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private item()Ljava/lang/String;
    .registers 11

    .line 73
    invoke-direct {p0}, Lioniq6/cpclimate/Opack;->take()I

    move-result v0

    const/4 v1, 0x1

    if-ne v0, v1, :cond_a

    .line 74
    const-string v0, "true"

    return-object v0

    :cond_a
    const/4 v2, 0x2

    if-ne v0, v2, :cond_10

    .line 75
    const-string v0, "false"

    return-object v0

    :cond_10
    const/4 v2, 0x4

    if-ne v0, v2, :cond_16

    .line 76
    const-string v0, "null"

    return-object v0

    :cond_16
    const/4 v3, 0x5

    const/16 v4, 0x10

    const/4 v5, 0x0

    if-ne v0, v3, :cond_47

    .line 78
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v2, "uuid:"

    invoke-direct {v0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const/4 v2, 0x0

    :goto_24
    if-ge v2, v4, :cond_3e

    .line 79
    invoke-direct {p0}, Lioniq6/cpclimate/Opack;->take()I

    move-result v3

    invoke-static {v3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    new-array v6, v1, [Ljava/lang/Object;

    aput-object v3, v6, v5

    const-string v3, "%02x"

    invoke-static {v3, v6}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v2, v2, 0x1

    goto :goto_24

    .line 80
    :cond_3e
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->remember(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_47
    const/4 v3, 0x6

    const/16 v6, 0x8

    if-eq v0, v3, :cond_219

    const/16 v3, 0x36

    if-ne v0, v3, :cond_52

    goto/16 :goto_219

    :cond_52
    const/16 v3, 0x35

    if-ne v0, v3, :cond_68

    .line 83
    invoke-direct {p0, v2}, Lioniq6/cpclimate/Opack;->unsigned(I)J

    move-result-wide v0

    long-to-int v1, v0

    invoke-static {v1}, Ljava/lang/Float;->intBitsToFloat(I)F

    move-result v0

    invoke-static {v0}, Ljava/lang/String;->valueOf(F)Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->remember(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_68
    const/16 v2, 0x30

    if-lt v0, v6, :cond_74

    if-ge v0, v2, :cond_74

    sub-int/2addr v0, v6

    .line 84
    invoke-static {v0}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_74
    if-lt v0, v2, :cond_8a

    const/16 v3, 0x33

    if-gt v0, v3, :cond_8a

    sub-int/2addr v0, v2

    shl-int v0, v1, v0

    .line 85
    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->signed(I)J

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/String;->valueOf(J)Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->remember(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_8a
    const/16 v2, 0x40

    if-lt v0, v2, :cond_d2

    const/16 v3, 0x64

    if-gt v0, v3, :cond_d2

    .line 87
    invoke-direct {p0, v0, v2}, Lioniq6/cpclimate/Opack;->len(II)I

    move-result v0

    .line 88
    iget v1, p0, Lioniq6/cpclimate/Opack;->at:I

    add-int/2addr v1, v0

    iget-object v2, p0, Lioniq6/cpclimate/Opack;->buf:[B

    array-length v2, v2

    if-gt v1, v2, :cond_ca

    .line 89
    new-instance v1, Ljava/lang/String;

    iget-object v2, p0, Lioniq6/cpclimate/Opack;->buf:[B

    iget v3, p0, Lioniq6/cpclimate/Opack;->at:I

    const-string v4, "UTF-8"

    invoke-static {v4}, Ljava/nio/charset/Charset;->forName(Ljava/lang/String;)Ljava/nio/charset/Charset;

    move-result-object v4

    invoke-direct {v1, v2, v3, v0, v4}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    .line 90
    iget v2, p0, Lioniq6/cpclimate/Opack;->at:I

    add-int/2addr v2, v0

    iput v2, p0, Lioniq6/cpclimate/Opack;->at:I

    .line 91
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v2, "\""

    invoke-direct {v0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const/16 v1, 0x22

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->remember(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    return-object v0

    .line 88
    :cond_ca
    new-instance v0, Ljava/lang/IllegalStateException;

    const-string v1, "string"

    invoke-direct {v0, v1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_d2
    const/16 v2, 0x70

    if-lt v0, v2, :cond_149

    const/16 v3, 0x94

    if-gt v0, v3, :cond_149

    .line 94
    invoke-direct {p0, v0, v2}, Lioniq6/cpclimate/Opack;->len(II)I

    move-result v0

    .line 95
    iget v1, p0, Lioniq6/cpclimate/Opack;->at:I

    add-int v2, v1, v0

    iget-object v3, p0, Lioniq6/cpclimate/Opack;->buf:[B

    array-length v6, v3

    if-gt v2, v6, :cond_141

    .line 96
    new-array v2, v0, [B

    .line 97
    invoke-static {v3, v1, v2, v5, v0}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    .line 98
    iget v1, p0, Lioniq6/cpclimate/Opack;->at:I

    add-int/2addr v1, v0

    iput v1, p0, Lioniq6/cpclimate/Opack;->at:I

    if-lez v0, :cond_f8

    .line 99
    invoke-static {v2}, Lioniq6/cpclimate/Opack;->show([B)Ljava/lang/String;

    move-result-object v1

    goto :goto_f9

    :cond_f8
    const/4 v1, 0x0

    :goto_f9
    if-eqz v1, :cond_10a

    .line 100
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v2, "opack"

    invoke-direct {v0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_13c

    :cond_10a
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v3, "<"

    invoke-direct {v1, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " bytes"

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-gt v0, v4, :cond_12e

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v3, " "

    invoke-direct {v0, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v2}, Lioniq6/cpclimate/Opack;->hex([B)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_130

    :cond_12e
    const-string v0, ""

    :goto_130
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, ">"

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    :goto_13c
    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->remember(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    return-object v0

    .line 95
    :cond_141
    new-instance v0, Ljava/lang/IllegalStateException;

    const-string v1, "data"

    invoke-direct {v0, v1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw v0

    :cond_149
    const/16 v2, 0xc0

    const/16 v3, 0xa0

    if-lt v0, v3, :cond_157

    if-gt v0, v2, :cond_157

    sub-int/2addr v0, v3

    .line 102
    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->ref(I)Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_157
    const/16 v3, 0xc1

    if-lt v0, v3, :cond_16a

    const/16 v3, 0xc4

    if-gt v0, v3, :cond_16a

    sub-int/2addr v0, v2

    .line 103
    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->unsigned(I)J

    move-result-wide v0

    long-to-int v1, v0

    invoke-direct {p0, v1}, Lioniq6/cpclimate/Opack;->ref(I)Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_16a
    const/4 v2, 0x3

    .line 104
    const-string v3, ", "

    const/16 v4, 0xf

    const/16 v6, 0xd0

    if-lt v0, v6, :cond_1b4

    const/16 v7, 0xdf

    if-gt v0, v7, :cond_1b4

    add-int/lit16 v6, v0, -0xd0

    if-ne v6, v4, :cond_17d

    const/4 v7, 0x1

    goto :goto_17e

    :cond_17d
    const/4 v7, 0x0

    .line 107
    :goto_17e
    new-instance v8, Ljava/lang/StringBuilder;

    const-string v0, "["

    invoke-direct {v8, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    :goto_185
    if-nez v7, :cond_189

    if-ge v5, v6, :cond_19b

    :cond_189
    if-eqz v7, :cond_1a5

    .line 109
    iget v0, p0, Lioniq6/cpclimate/Opack;->at:I

    iget-object v4, p0, Lioniq6/cpclimate/Opack;->buf:[B

    array-length v9, v4

    if-ge v0, v9, :cond_1a5

    aget-byte v4, v4, v0

    and-int/lit16 v4, v4, 0xff

    if-ne v4, v2, :cond_1a5

    add-int/2addr v0, v1

    iput v0, p0, Lioniq6/cpclimate/Opack;->at:I

    :cond_19b
    const/16 v0, 0x5d

    .line 113
    invoke-virtual {v8, v0}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    invoke-virtual {v8}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_1a5
    if-lez v5, :cond_1aa

    .line 110
    invoke-virtual {v8, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 111
    :cond_1aa
    invoke-direct {p0}, Lioniq6/cpclimate/Opack;->value()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v8, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v5, v5, 0x1

    goto :goto_185

    :cond_1b4
    const/16 v6, 0xe0

    if-lt v0, v6, :cond_205

    const/16 v7, 0xef

    if-gt v0, v7, :cond_205

    add-int/lit16 v6, v0, -0xe0

    if-ne v6, v4, :cond_1c2

    const/4 v4, 0x1

    goto :goto_1c3

    :cond_1c2
    const/4 v4, 0x0

    .line 118
    :goto_1c3
    new-instance v7, Ljava/lang/StringBuilder;

    const-string v0, "{"

    invoke-direct {v7, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    :goto_1ca
    if-nez v4, :cond_1ce

    if-ge v5, v6, :cond_1e0

    :cond_1ce
    if-eqz v4, :cond_1ea

    .line 120
    iget v0, p0, Lioniq6/cpclimate/Opack;->at:I

    iget-object v8, p0, Lioniq6/cpclimate/Opack;->buf:[B

    array-length v9, v8

    if-ge v0, v9, :cond_1ea

    aget-byte v8, v8, v0

    and-int/lit16 v8, v8, 0xff

    if-ne v8, v2, :cond_1ea

    add-int/2addr v0, v1

    iput v0, p0, Lioniq6/cpclimate/Opack;->at:I

    :cond_1e0
    const/16 v0, 0x7d

    .line 124
    invoke-virtual {v7, v0}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_1ea
    if-lez v5, :cond_1ef

    .line 121
    invoke-virtual {v7, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    .line 122
    :cond_1ef
    invoke-direct {p0}, Lioniq6/cpclimate/Opack;->value()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v7, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, ": "

    invoke-virtual {v7, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-direct {p0}, Lioniq6/cpclimate/Opack;->value()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v7, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v5, v5, 0x1

    goto :goto_1ca

    .line 126
    :cond_205
    new-instance v1, Ljava/lang/IllegalStateException;

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "tag "

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw v1

    .line 82
    :cond_219
    :goto_219
    invoke-direct {p0, v6}, Lioniq6/cpclimate/Opack;->unsigned(I)J

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/Double;->longBitsToDouble(J)D

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/String;->valueOf(D)Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lioniq6/cpclimate/Opack;->remember(Ljava/lang/String;)Ljava/lang/String;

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

    .line 53
    invoke-direct {p0, p1}, Lioniq6/cpclimate/Opack;->unsigned(I)J

    move-result-wide p1

    const-wide/16 v0, 0x0

    cmp-long v2, p1, v0

    if-ltz v2, :cond_1b

    .line 54
    iget-object v0, p0, Lioniq6/cpclimate/Opack;->buf:[B

    array-length v0, v0

    int-to-long v0, v0

    cmp-long v2, p1, v0

    if-gtz v2, :cond_1b

    long-to-int p2, p1

    return p2

    :cond_1b
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string p2, "length"

    invoke-direct {p1, p2}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method private ref(I)Ljava/lang/String;
    .registers 3

    if-ltz p1, :cond_13

    .line 130
    iget-object v0, p0, Lioniq6/cpclimate/Opack;->seen:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v0

    if-ge p1, v0, :cond_13

    .line 131
    iget-object v0, p0, Lioniq6/cpclimate/Opack;->seen:Ljava/util/List;

    invoke-interface {v0, p1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/String;

    return-object p1

    .line 130
    :cond_13
    new-instance p1, Ljava/lang/IllegalStateException;

    const-string v0, "ref"

    invoke-direct {p1, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method private remember(Ljava/lang/String;)Ljava/lang/String;
    .registers 3

    .line 59
    iget-object v0, p0, Lioniq6/cpclimate/Opack;->seen:Ljava/util/List;

    invoke-interface {v0, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    return-object p1
.end method

.method static show([B)Ljava/lang/String;
    .registers 4

    const/4 v0, 0x0

    .line 25
    :try_start_1
    new-instance v1, Lioniq6/cpclimate/Opack;

    invoke-direct {v1, p0}, Lioniq6/cpclimate/Opack;-><init>([B)V

    .line 26
    invoke-direct {v1}, Lioniq6/cpclimate/Opack;->value()Ljava/lang/String;

    move-result-object v2

    .line 27
    iget v1, v1, Lioniq6/cpclimate/Opack;->at:I

    array-length p0, p0
    :try_end_d
    .catch Ljava/lang/RuntimeException; {:try_start_1 .. :try_end_d} :catch_10

    if-ne v1, p0, :cond_10

    return-object v2

    :catch_10
    :cond_10
    return-object v0
.end method

.method private signed(I)J
    .registers 4

    .line 45
    invoke-direct {p0, p1}, Lioniq6/cpclimate/Opack;->unsigned(I)J

    move-result-wide v0

    mul-int/lit8 p1, p1, 0x8

    rsub-int/lit8 p1, p1, 0x40

    shl-long/2addr v0, p1

    shr-long/2addr v0, p1

    return-wide v0
.end method

.method private take()I
    .registers 4

    .line 34
    iget v0, p0, Lioniq6/cpclimate/Opack;->at:I

    iget-object v1, p0, Lioniq6/cpclimate/Opack;->buf:[B

    array-length v2, v1

    if-ge v0, v2, :cond_10

    add-int/lit8 v2, v0, 0x1

    .line 35
    iput v2, p0, Lioniq6/cpclimate/Opack;->at:I

    aget-byte v0, v1, v0

    and-int/lit16 v0, v0, 0xff

    return v0

    .line 34
    :cond_10
    new-instance v0, Ljava/lang/IllegalStateException;

    const-string v1, "short"

    invoke-direct {v0, v1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw v0
.end method

.method private unsigned(I)J
    .registers 8

    const-wide/16 v0, 0x0

    const/4 v2, 0x0

    :goto_3
    if-ge v2, p1, :cond_11

    .line 40
    invoke-direct {p0}, Lioniq6/cpclimate/Opack;->take()I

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

.method private value()Ljava/lang/String;
    .registers 3

    .line 64
    iget v0, p0, Lioniq6/cpclimate/Opack;->depth:I

    add-int/lit8 v0, v0, 0x1

    iput v0, p0, Lioniq6/cpclimate/Opack;->depth:I

    const/16 v1, 0x40

    if-gt v0, v1, :cond_1d

    .line 66
    :try_start_a
    invoke-direct {p0}, Lioniq6/cpclimate/Opack;->item()Ljava/lang/String;

    move-result-object v0
    :try_end_e
    .catchall {:try_start_a .. :try_end_e} :catchall_15

    .line 68
    iget v1, p0, Lioniq6/cpclimate/Opack;->depth:I

    add-int/lit8 v1, v1, -0x1

    iput v1, p0, Lioniq6/cpclimate/Opack;->depth:I

    return-object v0

    :catchall_15
    move-exception v0

    iget v1, p0, Lioniq6/cpclimate/Opack;->depth:I

    add-int/lit8 v1, v1, -0x1

    iput v1, p0, Lioniq6/cpclimate/Opack;->depth:I

    .line 69
    throw v0

    .line 64
    :cond_1d
    new-instance v0, Ljava/lang/IllegalStateException;

    const-string v1, "deep"

    invoke-direct {v0, v1}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw v0
.end method
