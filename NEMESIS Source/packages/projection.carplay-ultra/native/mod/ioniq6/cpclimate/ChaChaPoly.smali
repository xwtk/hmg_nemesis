.class final Lioniq6/cpclimate/ChaChaPoly;
.super Ljava/lang/Object;
.source "ChaChaPoly.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/ChaChaPoly$Poly1305;
    }
.end annotation


# static fields
.field static final MAX_PAYLOAD:I = 0x4000


# instance fields
.field private readCount:J

.field private final readKey:[I

.field private writeCount:J

.field private final writeKey:[I


# direct methods
.method constructor <init>([B[B)V
    .registers 5

    .line 15
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const/4 v0, 0x0

    const/16 v1, 0x8

    .line 16
    invoke-static {p1, v0, v1}, Lioniq6/cpclimate/ChaChaPoly;->words([BII)[I

    move-result-object p1

    iput-object p1, p0, Lioniq6/cpclimate/ChaChaPoly;->readKey:[I

    .line 17
    invoke-static {p2, v0, v1}, Lioniq6/cpclimate/ChaChaPoly;->words([BII)[I

    move-result-object p1

    iput-object p1, p0, Lioniq6/cpclimate/ChaChaPoly;->writeKey:[I

    return-void
.end method

.method static block([II[I[B)V
    .registers 27

    const/4 v0, 0x0

    .line 67
    aget v5, p0, v0

    const/4 v1, 0x1

    aget v6, p0, v1

    const/4 v2, 0x2

    aget v7, p0, v2

    const/4 v3, 0x3

    aget v8, p0, v3

    const/4 v4, 0x4

    aget v9, p0, v4

    const/4 v10, 0x5

    const/4 v11, 0x5

    aget v10, p0, v11

    const/4 v12, 0x6

    const/4 v13, 0x5

    aget v11, p0, v12

    const/4 v14, 0x7

    aget v15, p0, v14

    const/16 v16, 0x7

    aget v14, p2, v0

    move v12, v15

    const/16 v17, 0x6

    aget v15, p2, v1

    aget v18, p2, v2

    const/16 v19, 0x1

    const v1, 0x61707865

    const/16 v20, 0x2

    const v2, 0x3320646e

    const/16 v21, 0x3

    const v3, 0x79622d32

    const/16 v22, 0x4

    const v4, 0x6b206574

    move/from16 v13, p1

    move/from16 v16, v18

    filled-new-array/range {v1 .. v16}, [I

    move-result-object v1

    .line 70
    invoke-virtual {v1}, [I->clone()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, [I

    const/4 v3, 0x0

    :goto_48
    const/16 v4, 0xa

    if-ge v3, v4, :cond_81

    const/16 v5, 0x8

    const/16 v6, 0xc

    const/4 v7, 0x4

    .line 72
    invoke-static {v2, v0, v7, v5, v6}, Lioniq6/cpclimate/ChaChaPoly;->quarter([IIIII)V

    const/16 v8, 0x9

    const/16 v9, 0xd

    const/4 v10, 0x1

    const/4 v13, 0x5

    invoke-static {v2, v10, v13, v8, v9}, Lioniq6/cpclimate/ChaChaPoly;->quarter([IIIII)V

    const/16 v11, 0xe

    const/4 v12, 0x2

    const/4 v14, 0x6

    invoke-static {v2, v12, v14, v4, v11}, Lioniq6/cpclimate/ChaChaPoly;->quarter([IIIII)V

    const/16 v15, 0xb

    const/16 v7, 0xf

    const/4 v8, 0x3

    const/4 v11, 0x7

    invoke-static {v2, v8, v11, v15, v7}, Lioniq6/cpclimate/ChaChaPoly;->quarter([IIIII)V

    .line 73
    invoke-static {v2, v0, v13, v4, v7}, Lioniq6/cpclimate/ChaChaPoly;->quarter([IIIII)V

    invoke-static {v2, v10, v14, v15, v6}, Lioniq6/cpclimate/ChaChaPoly;->quarter([IIIII)V

    invoke-static {v2, v12, v11, v5, v9}, Lioniq6/cpclimate/ChaChaPoly;->quarter([IIIII)V

    const/16 v4, 0xe

    const/16 v5, 0x9

    const/4 v7, 0x4

    invoke-static {v2, v8, v7, v5, v4}, Lioniq6/cpclimate/ChaChaPoly;->quarter([IIIII)V

    add-int/lit8 v3, v3, 0x1

    goto :goto_48

    :cond_81
    const/4 v8, 0x3

    :goto_82
    const/16 v3, 0x10

    if-ge v0, v3, :cond_a7

    .line 76
    aget v3, v2, v0

    aget v4, v1, v0

    add-int/2addr v3, v4

    mul-int/lit8 v4, v0, 0x4

    int-to-byte v5, v3

    .line 77
    aput-byte v5, p3, v4

    add-int/lit8 v5, v4, 0x1

    shr-int/lit8 v6, v3, 0x8

    int-to-byte v6, v6

    aput-byte v6, p3, v5

    add-int/lit8 v5, v4, 0x2

    shr-int/lit8 v6, v3, 0x10

    int-to-byte v6, v6

    aput-byte v6, p3, v5

    add-int/2addr v4, v8

    shr-int/lit8 v3, v3, 0x18

    int-to-byte v3, v3

    aput-byte v3, p3, v4

    add-int/lit8 v0, v0, 0x1

    goto :goto_82

    :cond_a7
    return-void
.end method

.method static nonce(J)[I
    .registers 4

    long-to-int v0, p0

    const/16 v1, 0x20

    ushr-long/2addr p0, v1

    long-to-int p1, p0

    const/4 p0, 0x0

    .line 51
    filled-new-array {p0, v0, p1}, [I

    move-result-object p0

    return-object p0
.end method

.method static open([I[I[BII[BII)[B
    .registers 11

    move-object v2, p5

    move-object p5, p2

    move-object p2, v2

    move v2, p6

    move p6, p3

    move p3, v2

    move v2, p7

    move p7, p4

    move p4, v2

    .line 106
    invoke-static/range {p0 .. p7}, Lioniq6/cpclimate/ChaChaPoly;->tag([I[I[BII[BII)[B

    move-result-object p2

    move-object p3, p5

    move p4, p6

    move p5, p7

    const/4 p6, 0x0

    const/4 p7, 0x0

    :goto_12
    const/16 v0, 0x10

    if-ge p6, v0, :cond_22

    .line 108
    aget-byte v0, p2, p6

    add-int v1, p4, p5

    add-int/2addr v1, p6

    aget-byte v1, p3, v1

    xor-int/2addr v0, v1

    or-int/2addr p7, v0

    add-int/lit8 p6, p6, 0x1

    goto :goto_12

    :cond_22
    if-eqz p7, :cond_26

    const/4 p0, 0x0

    return-object p0

    .line 110
    :cond_26
    new-array p6, p5, [B

    move-object p2, p1

    const/4 p1, 0x1

    .line 111
    invoke-static/range {p0 .. p6}, Lioniq6/cpclimate/ChaChaPoly;->xor([II[I[BII[B)V

    return-object p6
.end method

.method private static quarter([IIIII)V
    .registers 7

    .line 82
    aget v0, p0, p1

    aget v1, p0, p2

    add-int/2addr v0, v1

    aput v0, p0, p1

    aget v1, p0, p4

    xor-int/2addr v0, v1

    const/16 v1, 0x10

    invoke-static {v0, v1}, Ljava/lang/Integer;->rotateLeft(II)I

    move-result v0

    aput v0, p0, p4

    .line 83
    aget v1, p0, p3

    add-int/2addr v1, v0

    aput v1, p0, p3

    aget v0, p0, p2

    xor-int/2addr v0, v1

    const/16 v1, 0xc

    invoke-static {v0, v1}, Ljava/lang/Integer;->rotateLeft(II)I

    move-result v0

    aput v0, p0, p2

    .line 84
    aget v1, p0, p1

    add-int/2addr v1, v0

    aput v1, p0, p1

    aget p1, p0, p4

    xor-int/2addr p1, v1

    const/16 v0, 0x8

    invoke-static {p1, v0}, Ljava/lang/Integer;->rotateLeft(II)I

    move-result p1

    aput p1, p0, p4

    .line 85
    aget p4, p0, p3

    add-int/2addr p4, p1

    aput p4, p0, p3

    aget p1, p0, p2

    xor-int/2addr p1, p4

    const/4 p3, 0x7

    invoke-static {p1, p3}, Ljava/lang/Integer;->rotateLeft(II)I

    move-result p1

    aput p1, p0, p2

    return-void
.end method

.method static seal([I[I[BII[B)[B
    .registers 15

    add-int/lit8 v0, p4, 0x10

    .line 97
    new-array v6, v0, [B

    const/4 v2, 0x1

    move-object v1, p0

    move-object v3, p1

    move-object v4, p2

    move v5, p3

    move-object v7, v6

    move v6, p4

    .line 98
    invoke-static/range {v1 .. v7}, Lioniq6/cpclimate/ChaChaPoly;->xor([II[I[BII[B)V

    move-object v2, v3

    .line 99
    array-length v5, p5

    move v8, v6

    move-object v6, v7

    const/4 v7, 0x0

    const/4 v4, 0x0

    move-object v3, p5

    invoke-static/range {v1 .. v8}, Lioniq6/cpclimate/ChaChaPoly;->tag([I[I[BII[BII)[B

    move-result-object p0

    move-object v7, v6

    move v6, v8

    const/4 p1, 0x0

    const/16 p2, 0x10

    .line 100
    invoke-static {p0, p1, v7, v6, p2}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    return-object v7
.end method

.method static tag([I[I[BII[BII)[B
    .registers 12

    const/16 v0, 0x40

    .line 116
    new-array v0, v0, [B

    const/4 v1, 0x0

    .line 117
    invoke-static {p0, v1, p1, v0}, Lioniq6/cpclimate/ChaChaPoly;->block([II[I[B)V

    .line 118
    new-instance p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;

    invoke-direct {p0, v0}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;-><init>([B)V

    .line 119
    invoke-virtual {p0, p2, p3, p4}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->update([BII)V

    invoke-virtual {p0}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->pad()V

    .line 120
    invoke-virtual {p0, p5, p6, p7}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->update([BII)V

    invoke-virtual {p0}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->pad()V

    const/16 p1, 0x10

    .line 121
    new-array p2, p1, [B

    const/4 p3, 0x0

    :goto_1e
    const/16 p5, 0x8

    if-ge p3, p5, :cond_35

    int-to-long p5, p4

    mul-int/lit8 v0, p3, 0x8

    ushr-long/2addr p5, v0

    long-to-int p6, p5

    int-to-byte p5, p6

    .line 122
    aput-byte p5, p2, p3

    add-int/lit8 p5, p3, 0x8

    int-to-long v2, p7

    ushr-long/2addr v2, v0

    long-to-int p6, v2

    int-to-byte p6, p6

    aput-byte p6, p2, p5

    add-int/lit8 p3, p3, 0x1

    goto :goto_1e

    .line 123
    :cond_35
    invoke-virtual {p0, p2, v1, p1}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->update([BII)V

    .line 124
    invoke-virtual {p0}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->finish()[B

    move-result-object p0

    return-object p0
.end method

.method static words([BII)[I
    .registers 8

    .line 57
    new-array v0, p2, [I

    const/4 v1, 0x0

    :goto_3
    if-ge v1, p2, :cond_2c

    mul-int/lit8 v2, v1, 0x4

    add-int/2addr v2, p1

    .line 60
    aget-byte v3, p0, v2

    and-int/lit16 v3, v3, 0xff

    add-int/lit8 v4, v2, 0x1

    aget-byte v4, p0, v4

    and-int/lit16 v4, v4, 0xff

    shl-int/lit8 v4, v4, 0x8

    or-int/2addr v3, v4

    add-int/lit8 v4, v2, 0x2

    aget-byte v4, p0, v4

    and-int/lit16 v4, v4, 0xff

    shl-int/lit8 v4, v4, 0x10

    or-int/2addr v3, v4

    add-int/lit8 v2, v2, 0x3

    aget-byte v2, p0, v2

    and-int/lit16 v2, v2, 0xff

    shl-int/lit8 v2, v2, 0x18

    or-int/2addr v2, v3

    aput v2, v0, v1

    add-int/lit8 v1, v1, 0x1

    goto :goto_3

    :cond_2c
    return-object v0
.end method

.method static xor([II[I[BII[B)V
    .registers 15

    const/16 v0, 0x40

    .line 89
    new-array v1, v0, [B

    const/4 v2, 0x0

    const/4 v3, 0x0

    :goto_6
    if-ge v3, p5, :cond_26

    add-int/lit8 v4, p1, 0x1

    .line 91
    invoke-static {p0, p1, p2, v1}, Lioniq6/cpclimate/ChaChaPoly;->block([II[I[B)V

    const/4 p1, 0x0

    :goto_e
    if-ge p1, v0, :cond_22

    add-int v5, v3, p1

    if-ge v5, p5, :cond_22

    add-int v6, p4, v3

    add-int/2addr v6, p1

    .line 92
    aget-byte v6, p3, v6

    aget-byte v7, v1, p1

    xor-int/2addr v6, v7

    int-to-byte v6, v6

    aput-byte v6, p6, v5

    add-int/lit8 p1, p1, 0x1

    goto :goto_e

    :cond_22
    add-int/lit8 v3, v3, 0x40

    move p1, v4

    goto :goto_6

    :cond_26
    return-void
.end method


# virtual methods
.method open([BILjava/io/ByteArrayOutputStream;)I
    .registers 14

    const/4 v0, 0x0

    const/4 v7, 0x0

    :goto_2
    sub-int v1, p2, v7

    const/4 v2, 0x2

    if-lt v1, v2, :cond_3d

    .line 24
    aget-byte v2, p1, v7

    and-int/lit16 v2, v2, 0xff

    add-int/lit8 v3, v7, 0x1

    aget-byte v3, p1, v3

    and-int/lit16 v3, v3, 0xff

    shl-int/lit8 v3, v3, 0x8

    or-int v5, v2, v3

    add-int/lit8 v9, v5, 0x12

    if-ge v1, v9, :cond_1a

    goto :goto_3d

    .line 26
    :cond_1a
    iget-object v1, p0, Lioniq6/cpclimate/ChaChaPoly;->readKey:[I

    iget-wide v2, p0, Lioniq6/cpclimate/ChaChaPoly;->readCount:J

    invoke-static {v2, v3}, Lioniq6/cpclimate/ChaChaPoly;->nonce(J)[I

    move-result-object v2

    add-int/lit8 v4, v7, 0x2

    const/4 v8, 0x2

    move-object v6, p1

    move-object v3, p1

    invoke-static/range {v1 .. v8}, Lioniq6/cpclimate/ChaChaPoly;->open([I[I[BII[BII)[B

    move-result-object p1

    if-nez p1, :cond_2f

    const/4 p1, -0x1

    return p1

    .line 28
    :cond_2f
    array-length v1, p1

    invoke-virtual {p3, p1, v0, v1}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    .line 29
    iget-wide v1, p0, Lioniq6/cpclimate/ChaChaPoly;->readCount:J

    const-wide/16 v4, 0x1

    add-long/2addr v1, v4

    iput-wide v1, p0, Lioniq6/cpclimate/ChaChaPoly;->readCount:J

    add-int/2addr v7, v9

    move-object p1, v3

    goto :goto_2

    :cond_3d
    :goto_3d
    return v7
.end method

.method seal([B)[B
    .registers 14

    .line 37
    new-instance v0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v0}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/4 v1, 0x0

    const/4 v5, 0x0

    .line 40
    :goto_7
    array-length v2, p1

    sub-int/2addr v2, v5

    const/16 v8, 0x4000

    invoke-static {v8, v2}, Ljava/lang/Math;->min(II)I

    move-result v6

    int-to-byte v2, v6

    shr-int/lit8 v3, v6, 0x8

    int-to-byte v3, v3

    const/4 v9, 0x2

    .line 41
    new-array v7, v9, [B

    aput-byte v2, v7, v1

    const/4 v2, 0x1

    aput-byte v3, v7, v2

    .line 42
    iget-object v2, p0, Lioniq6/cpclimate/ChaChaPoly;->writeKey:[I

    iget-wide v3, p0, Lioniq6/cpclimate/ChaChaPoly;->writeCount:J

    const-wide/16 v10, 0x1

    add-long/2addr v10, v3

    iput-wide v10, p0, Lioniq6/cpclimate/ChaChaPoly;->writeCount:J

    invoke-static {v3, v4}, Lioniq6/cpclimate/ChaChaPoly;->nonce(J)[I

    move-result-object v3

    move-object v4, p1

    invoke-static/range {v2 .. v7}, Lioniq6/cpclimate/ChaChaPoly;->seal([I[I[BII[B)[B

    move-result-object p1

    .line 43
    invoke-virtual {v0, v7, v1, v9}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    .line 44
    array-length v2, p1

    invoke-virtual {v0, p1, v1, v2}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    add-int/2addr v5, v8

    .line 46
    array-length p1, v4

    if-lt v5, p1, :cond_3d

    .line 47
    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p1

    return-object p1

    :cond_3d
    move-object p1, v4

    goto :goto_7
.end method
