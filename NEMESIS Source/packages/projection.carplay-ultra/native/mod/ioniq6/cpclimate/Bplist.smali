.class final Lioniq6/cpclimate/Bplist;
.super Ljava/lang/Object;
.source "Bplist.java"


# static fields
.field static final ASCII:Ljava/nio/charset/Charset;

.field static final MAX_OBJECTS:I = 0x186a0

.field static final UTF16:Ljava/nio/charset/Charset;


# instance fields
.field private final b:[B

.field private final count:I

.field private final offsetSize:I

.field private final refSize:I

.field private final tableAt:I


# direct methods
.method static constructor <clinit>()V
    .registers 1

    .line 16
    const-string v0, "US-ASCII"

    invoke-static {v0}, Ljava/nio/charset/Charset;->forName(Ljava/lang/String;)Ljava/nio/charset/Charset;

    move-result-object v0

    sput-object v0, Lioniq6/cpclimate/Bplist;->ASCII:Ljava/nio/charset/Charset;

    const-string v0, "UTF-16BE"

    invoke-static {v0}, Ljava/nio/charset/Charset;->forName(Ljava/lang/String;)Ljava/nio/charset/Charset;

    move-result-object v0

    sput-object v0, Lioniq6/cpclimate/Bplist;->UTF16:Ljava/nio/charset/Charset;

    return-void
.end method

.method private constructor <init>([B)V
    .registers 12

    .line 22
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 23
    array-length v0, p1

    const/16 v1, 0x28

    if-lt v0, v1, :cond_6e

    new-instance v0, Ljava/lang/String;

    const/4 v1, 0x0

    sget-object v2, Lioniq6/cpclimate/Bplist;->ASCII:Ljava/nio/charset/Charset;

    const/16 v3, 0x8

    invoke-direct {v0, p1, v1, v3, v2}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    const-string v1, "bplist00"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_6e

    .line 24
    iput-object p1, p0, Lioniq6/cpclimate/Bplist;->b:[B

    .line 25
    array-length v0, p1

    add-int/lit8 v1, v0, -0x20

    add-int/lit8 v2, v0, -0x1a

    .line 26
    aget-byte v2, p1, v2

    and-int/lit16 v2, v2, 0xff

    iput v2, p0, Lioniq6/cpclimate/Bplist;->offsetSize:I

    add-int/lit8 v4, v0, -0x19

    .line 27
    aget-byte p1, p1, v4

    and-int/lit16 p1, p1, 0xff

    iput p1, p0, Lioniq6/cpclimate/Bplist;->refSize:I

    add-int/lit8 v4, v0, -0x18

    .line 28
    invoke-direct {p0, v4, v3}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide v4

    sub-int/2addr v0, v3

    invoke-direct {p0, v0, v3}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide v6

    const/4 v0, 0x1

    if-lt v2, v0, :cond_66

    if-gt v2, v3, :cond_66

    if-lt p1, v0, :cond_66

    if-gt p1, v3, :cond_66

    const-wide/16 v8, 0x1

    cmp-long p1, v4, v8

    if-ltz p1, :cond_66

    const-wide/32 v8, 0x186a0

    cmp-long p1, v4, v8

    if-gtz p1, :cond_66

    const-wide/16 v8, 0x8

    cmp-long p1, v6, v8

    if-ltz p1, :cond_66

    int-to-long v2, v2

    mul-long v2, v2, v4

    add-long/2addr v2, v6

    int-to-long v0, v1

    cmp-long p1, v2, v0

    if-gtz p1, :cond_66

    long-to-int p1, v4

    .line 31
    iput p1, p0, Lioniq6/cpclimate/Bplist;->count:I

    long-to-int p1, v6

    .line 32
    iput p1, p0, Lioniq6/cpclimate/Bplist;->tableAt:I

    return-void

    .line 30
    :cond_66
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string v0, "bad bplist trailer"

    invoke-direct {p1, v0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 23
    :cond_6e
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string v0, "not a bplist00"

    invoke-direct {p1, v0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method private be(II)J
    .registers 8

    const-wide/16 v0, 0x0

    const/4 v2, 0x0

    :goto_3
    if-ge v2, p2, :cond_15

    const/16 v3, 0x8

    shl-long/2addr v0, v3

    .line 49
    iget-object v3, p0, Lioniq6/cpclimate/Bplist;->b:[B

    add-int v4, p1, v2

    aget-byte v3, v3, v4

    and-int/lit16 v3, v3, 0xff

    int-to-long v3, v3

    or-long/2addr v0, v3

    add-int/lit8 v2, v2, 0x1

    goto :goto_3

    :cond_15
    return-wide v0
.end method

.method private copy(II)[B
    .registers 6

    add-int v0, p1, p2

    .line 117
    iget v1, p0, Lioniq6/cpclimate/Bplist;->tableAt:I

    if-gt v0, v1, :cond_f

    .line 118
    new-array v0, p2, [B

    .line 119
    iget-object v1, p0, Lioniq6/cpclimate/Bplist;->b:[B

    const/4 v2, 0x0

    invoke-static {v1, p1, v0, v2, p2}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    return-object v0

    .line 117
    :cond_f
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "short bplist data"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method static decode([B)Ljava/lang/Object;
    .registers 4

    .line 37
    :try_start_0
    new-instance v0, Lioniq6/cpclimate/Bplist;

    invoke-direct {v0, p0}, Lioniq6/cpclimate/Bplist;-><init>([B)V

    .line 38
    array-length p0, p0

    add-int/lit8 p0, p0, -0x10

    const/16 v1, 0x8

    invoke-direct {v0, p0, v1}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide v1

    const/4 p0, 0x0

    .line 39
    invoke-direct {v0, v1, v2, p0}, Lioniq6/cpclimate/Bplist;->object(JI)Ljava/lang/Object;

    move-result-object p0
    :try_end_13
    .catch Ljava/lang/IllegalArgumentException; {:try_start_0 .. :try_end_13} :catch_1f
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_13} :catch_14

    return-object p0

    :catch_14
    move-exception p0

    .line 43
    new-instance v0, Ljava/lang/IllegalArgumentException;

    invoke-virtual {p0}, Ljava/lang/RuntimeException;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-direct {v0, p0}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw v0

    :catch_1f
    move-exception p0

    .line 41
    throw p0
.end method

.method static encode(Ljava/lang/Object;)[B
    .registers 14

    .line 126
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 127
    invoke-static {p0, v0}, Lioniq6/cpclimate/Bplist;->flatten(Ljava/lang/Object;Ljava/util/List;)V

    .line 128
    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result p0

    const/16 v1, 0x100

    const/4 v2, 0x2

    const/4 v3, 0x4

    const/4 v4, 0x1

    if-ge p0, v1, :cond_15

    const/4 v1, 0x1

    goto :goto_1c

    :cond_15
    const/high16 v1, 0x10000

    if-ge p0, v1, :cond_1b

    const/4 v1, 0x2

    goto :goto_1c

    :cond_1b
    const/4 v1, 0x4

    .line 129
    :goto_1c
    new-instance v5, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v5}, Ljava/io/ByteArrayOutputStream;-><init>()V

    const/16 v6, 0x62

    .line 130
    invoke-virtual {v5, v6}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 131
    const-string v6, "plist00"

    sget-object v7, Lioniq6/cpclimate/Bplist;->ASCII:Ljava/nio/charset/Charset;

    invoke-virtual {v6, v7}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object v6

    array-length v7, v6

    const/4 v8, 0x0

    const/4 v9, 0x0

    :goto_31
    if-ge v9, v7, :cond_3b

    aget-byte v10, v6, v9

    invoke-virtual {v5, v10}, Ljava/io/ByteArrayOutputStream;->write(I)V

    add-int/lit8 v9, v9, 0x1

    goto :goto_31

    .line 132
    :cond_3b
    new-array v6, p0, [J

    const/4 v7, 0x0

    :goto_3e
    if-ge v7, p0, :cond_51

    .line 134
    invoke-virtual {v5}, Ljava/io/ByteArrayOutputStream;->size()I

    move-result v9

    int-to-long v9, v9

    aput-wide v9, v6, v7

    .line 135
    invoke-interface {v0, v7}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v9

    invoke-static {v5, v9, v0, v7, v1}, Lioniq6/cpclimate/Bplist;->write(Ljava/io/ByteArrayOutputStream;Ljava/lang/Object;Ljava/util/List;II)V

    add-int/lit8 v7, v7, 0x1

    goto :goto_3e

    .line 137
    :cond_51
    invoke-virtual {v5}, Ljava/io/ByteArrayOutputStream;->size()I

    move-result v0

    int-to-long v9, v0

    const-wide/16 v11, 0x100

    const/16 v0, 0x8

    cmp-long v7, v9, v11

    if-gez v7, :cond_60

    const/4 v2, 0x1

    goto :goto_75

    :cond_60
    const-wide/32 v11, 0x10000

    cmp-long v4, v9, v11

    if-gez v4, :cond_68

    goto :goto_75

    :cond_68
    const-wide v11, 0x100000000L

    cmp-long v2, v9, v11

    if-gez v2, :cond_73

    const/4 v2, 0x4

    goto :goto_75

    :cond_73
    const/16 v2, 0x8

    :goto_75
    const/4 v3, 0x0

    :goto_76
    if-ge v3, p0, :cond_80

    .line 139
    aget-wide v11, v6, v3

    invoke-static {v5, v11, v12, v2}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    add-int/lit8 v3, v3, 0x1

    goto :goto_76

    :cond_80
    const/4 v3, 0x0

    :goto_81
    const/4 v4, 0x6

    if-ge v3, v4, :cond_8a

    .line 140
    invoke-virtual {v5, v8}, Ljava/io/ByteArrayOutputStream;->write(I)V

    add-int/lit8 v3, v3, 0x1

    goto :goto_81

    .line 141
    :cond_8a
    invoke-virtual {v5, v2}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 142
    invoke-virtual {v5, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    int-to-long v1, p0

    .line 143
    invoke-static {v5, v1, v2, v0}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    const-wide/16 v1, 0x0

    .line 144
    invoke-static {v5, v1, v2, v0}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    .line 145
    invoke-static {v5, v9, v10, v0}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    .line 146
    invoke-virtual {v5}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p0

    return-object p0
.end method

.method private static flatten(Ljava/lang/Object;Ljava/util/List;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/Object;",
            "Ljava/util/List<",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 152
    invoke-interface {p1, p0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 153
    instance-of v0, p0, Ljava/util/Map;

    if-eqz v0, :cond_39

    .line 154
    check-cast p0, Ljava/util/Map;

    invoke-interface {p0}, Ljava/util/Map;->keySet()Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_11
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_23

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v1

    invoke-static {v1, p1}, Lioniq6/cpclimate/Bplist;->flatten(Ljava/lang/Object;Ljava/util/List;)V

    goto :goto_11

    .line 155
    :cond_23
    invoke-interface {p0}, Ljava/util/Map;->values()Ljava/util/Collection;

    move-result-object p0

    invoke-interface {p0}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_2b
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_51

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    invoke-static {v0, p1}, Lioniq6/cpclimate/Bplist;->flatten(Ljava/lang/Object;Ljava/util/List;)V

    goto :goto_2b

    .line 156
    :cond_39
    instance-of v0, p0, Ljava/util/List;

    if-eqz v0, :cond_51

    .line 157
    check-cast p0, Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_43
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_51

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    invoke-static {v0, p1}, Lioniq6/cpclimate/Bplist;->flatten(Ljava/lang/Object;Ljava/util/List;)V

    goto :goto_43

    :cond_51
    return-void
.end method

.method private static header(Ljava/io/ByteArrayOutputStream;II)V
    .registers 5

    const/16 v0, 0xf

    if-ge p2, v0, :cond_9

    or-int/2addr p1, p2

    .line 223
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    :cond_9
    or-int/2addr p1, v0

    .line 226
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    const/16 p1, 0x100

    if-ge p2, p1, :cond_13

    const/4 p1, 0x1

    goto :goto_1a

    :cond_13
    const/high16 p1, 0x10000

    if-ge p2, p1, :cond_19

    const/4 p1, 0x2

    goto :goto_1a

    :cond_19
    const/4 p1, 0x4

    .line 228
    :goto_1a
    invoke-static {p1}, Ljava/lang/Integer;->numberOfTrailingZeros(I)I

    move-result v0

    or-int/lit8 v0, v0, 0x10

    invoke-virtual {p0, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    int-to-long v0, p2

    .line 229
    invoke-static {p0, v0, v1, p1}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    return-void
.end method

.method private length(II)[I
    .registers 9

    const/4 v0, 0x1

    const/16 v1, 0xf

    if-eq p2, v1, :cond_b

    add-int/2addr p1, v0

    .line 107
    filled-new-array {p2, p1}, [I

    move-result-object p1

    return-object p1

    .line 108
    :cond_b
    iget-object p2, p0, Lioniq6/cpclimate/Bplist;->b:[B

    add-int/lit8 v2, p1, 0x1

    aget-byte p2, p2, v2

    and-int/lit16 v2, p2, 0xff

    shr-int/lit8 v2, v2, 0x4

    .line 109
    const-string v3, "bad bplist length"

    if-ne v2, v0, :cond_3d

    and-int/2addr p2, v1

    shl-int p2, v0, p2

    add-int/lit8 p1, p1, 0x2

    .line 111
    invoke-direct {p0, p1, p2}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide v0

    const-wide/16 v4, 0x0

    cmp-long v2, v0, v4

    if-ltz v2, :cond_37

    .line 112
    iget-object v2, p0, Lioniq6/cpclimate/Bplist;->b:[B

    array-length v2, v2

    int-to-long v4, v2

    cmp-long v2, v0, v4

    if-gtz v2, :cond_37

    long-to-int v1, v0

    add-int/2addr p1, p2

    .line 113
    filled-new-array {v1, p1}, [I

    move-result-object p1

    return-object p1

    .line 112
    :cond_37
    new-instance p1, Ljava/lang/IllegalArgumentException;

    invoke-direct {p1, v3}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 109
    :cond_3d
    new-instance p1, Ljava/lang/IllegalArgumentException;

    invoke-direct {p1, v3}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method private object(JI)Ljava/lang/Object;
    .registers 11

    const-wide/16 v0, 0x0

    cmp-long v2, p1, v0

    if-ltz v2, :cond_14a

    .line 54
    iget v0, p0, Lioniq6/cpclimate/Bplist;->count:I

    int-to-long v0, v0

    cmp-long v2, p1, v0

    if-gez v2, :cond_14a

    const/16 v0, 0x20

    if-gt p3, v0, :cond_14a

    .line 55
    iget v0, p0, Lioniq6/cpclimate/Bplist;->tableAt:I

    long-to-int p2, p1

    iget p1, p0, Lioniq6/cpclimate/Bplist;->offsetSize:I

    mul-int p2, p2, p1

    add-int/2addr v0, p2

    invoke-direct {p0, v0, p1}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide p1

    long-to-int p2, p1

    const/16 p1, 0x8

    if-lt p2, p1, :cond_142

    .line 56
    iget v0, p0, Lioniq6/cpclimate/Bplist;->tableAt:I

    if-ge p2, v0, :cond_142

    .line 57
    iget-object v0, p0, Lioniq6/cpclimate/Bplist;->b:[B

    aget-byte v0, v0, p2

    and-int/lit16 v1, v0, 0xff

    shr-int/lit8 v2, v1, 0x4

    and-int/lit8 v0, v0, 0xf

    if-eqz v2, :cond_134

    const/4 v3, 0x1

    if-eq v2, v3, :cond_11e

    const/4 v4, 0x2

    const/4 v5, 0x4

    if-eq v2, v4, :cond_101

    const/4 v6, 0x3

    if-eq v2, v6, :cond_f3

    if-eq v2, p1, :cond_e8

    .line 77
    invoke-direct {p0, p2, v0}, Lioniq6/cpclimate/Bplist;->length(II)[I

    move-result-object p1

    .line 78
    aget p2, p1, v3

    const/4 v0, 0x0

    aget p1, p1, v0

    if-eq v2, v5, :cond_e3

    const/4 v5, 0x5

    if-eq v2, v5, :cond_d9

    const/4 v5, 0x6

    if-eq v2, v5, :cond_cd

    const/4 v4, 0x7

    if-eq v2, v4, :cond_bf

    const/16 v4, 0xa

    if-eq v2, v4, :cond_a2

    const/16 v4, 0xd

    if-ne v2, v4, :cond_8a

    .line 94
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    :goto_5f
    if-ge v0, p1, :cond_89

    .line 96
    iget v2, p0, Lioniq6/cpclimate/Bplist;->refSize:I

    mul-int v4, v0, v2

    add-int/2addr v4, p2

    invoke-direct {p0, v4, v2}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide v4

    add-int/lit8 v2, p3, 0x1

    invoke-direct {p0, v4, v5, v2}, Lioniq6/cpclimate/Bplist;->object(JI)Ljava/lang/Object;

    move-result-object v4

    .line 97
    invoke-static {v4}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v4

    add-int v5, p1, v0

    iget v6, p0, Lioniq6/cpclimate/Bplist;->refSize:I

    mul-int v5, v5, v6

    add-int/2addr v5, p2

    invoke-direct {p0, v5, v6}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide v5

    invoke-direct {p0, v5, v6, v2}, Lioniq6/cpclimate/Bplist;->object(JI)Ljava/lang/Object;

    move-result-object v2

    invoke-interface {v1, v4, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v0, v0, 0x1

    goto :goto_5f

    :cond_89
    return-object v1

    .line 102
    :cond_8a
    new-instance p1, Ljava/lang/IllegalArgumentException;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string p3, "unknown bplist marker 0x"

    invoke-direct {p2, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-static {v1}, Ljava/lang/Integer;->toHexString(I)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 89
    :cond_a2
    new-instance v1, Ljava/util/ArrayList;

    invoke-direct {v1, p1}, Ljava/util/ArrayList;-><init>(I)V

    :goto_a7
    if-ge v0, p1, :cond_be

    .line 90
    iget v2, p0, Lioniq6/cpclimate/Bplist;->refSize:I

    mul-int v4, v0, v2

    add-int/2addr v4, p2

    invoke-direct {p0, v4, v2}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide v4

    add-int/lit8 v2, p3, 0x1

    invoke-direct {p0, v4, v5, v2}, Lioniq6/cpclimate/Bplist;->object(JI)Ljava/lang/Object;

    move-result-object v2

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    add-int/lit8 v0, v0, 0x1

    goto :goto_a7

    :cond_be
    return-object v1

    .line 87
    :cond_bf
    new-instance p3, Ljava/lang/String;

    iget-object v0, p0, Lioniq6/cpclimate/Bplist;->b:[B

    const-string v1, "UTF-8"

    invoke-static {v1}, Ljava/nio/charset/Charset;->forName(Ljava/lang/String;)Ljava/nio/charset/Charset;

    move-result-object v1

    invoke-direct {p3, v0, p2, p1, v1}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    return-object p3

    .line 85
    :cond_cd
    new-instance p3, Ljava/lang/String;

    iget-object v0, p0, Lioniq6/cpclimate/Bplist;->b:[B

    mul-int/lit8 p1, p1, 0x2

    sget-object v1, Lioniq6/cpclimate/Bplist;->UTF16:Ljava/nio/charset/Charset;

    invoke-direct {p3, v0, p2, p1, v1}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    return-object p3

    .line 83
    :cond_d9
    new-instance p3, Ljava/lang/String;

    iget-object v0, p0, Lioniq6/cpclimate/Bplist;->b:[B

    sget-object v1, Lioniq6/cpclimate/Bplist;->ASCII:Ljava/nio/charset/Charset;

    invoke-direct {p3, v0, p2, p1, v1}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    return-object p3

    .line 81
    :cond_e3
    invoke-direct {p0, p2, p1}, Lioniq6/cpclimate/Bplist;->copy(II)[B

    move-result-object p1

    return-object p1

    :cond_e8
    add-int/2addr p2, v3

    add-int/2addr v0, v3

    .line 75
    invoke-direct {p0, p2, v0}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide p1

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    return-object p1

    :cond_f3
    add-int/2addr p2, v3

    .line 73
    invoke-direct {p0, p2, p1}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide p1

    invoke-static {p1, p2}, Ljava/lang/Double;->longBitsToDouble(J)D

    move-result-wide p1

    invoke-static {p1, p2}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p1

    return-object p1

    :cond_101
    shl-int p3, v3, v0

    add-int/2addr p2, v3

    if-ne p3, v5, :cond_111

    .line 70
    invoke-direct {p0, p2, v5}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide p1

    long-to-int p2, p1

    invoke-static {p2}, Ljava/lang/Float;->intBitsToFloat(I)F

    move-result p1

    float-to-double p1, p1

    goto :goto_119

    :cond_111
    invoke-direct {p0, p2, p1}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide p1

    invoke-static {p1, p2}, Ljava/lang/Double;->longBitsToDouble(J)D

    move-result-wide p1

    :goto_119
    invoke-static {p1, p2}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object p1

    return-object p1

    :cond_11e
    shl-int p3, v3, v0

    if-gt p3, p1, :cond_12c

    add-int/2addr p2, v3

    .line 66
    invoke-direct {p0, p2, p3}, Lioniq6/cpclimate/Bplist;->be(II)J

    move-result-wide p1

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    return-object p1

    .line 65
    :cond_12c
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "int too wide"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    :cond_134
    if-ne v0, p1, :cond_139

    .line 60
    sget-object p1, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;

    return-object p1

    :cond_139
    const/16 p1, 0x9

    if-ne v0, p1, :cond_140

    .line 61
    sget-object p1, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    return-object p1

    :cond_140
    const/4 p1, 0x0

    return-object p1

    .line 56
    :cond_142
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "bad object offset"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p1

    .line 54
    :cond_14a
    new-instance p1, Ljava/lang/IllegalArgumentException;

    const-string p2, "bad object ref"

    invoke-direct {p1, p2}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    goto :goto_153

    :goto_152
    throw p1

    :goto_153
    goto :goto_152
.end method

.method private static put(Ljava/io/ByteArrayOutputStream;JI)V
    .registers 6

    add-int/lit8 p3, p3, -0x1

    :goto_2
    if-ltz p3, :cond_f

    mul-int/lit8 v0, p3, 0x8

    ushr-long v0, p1, v0

    long-to-int v1, v0

    .line 233
    invoke-virtual {p0, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    add-int/lit8 p3, p3, -0x1

    goto :goto_2

    :cond_f
    return-void
.end method

.method private static size(Ljava/lang/Object;)I
    .registers 3

    .line 165
    instance-of v0, p0, Ljava/util/Map;

    const/4 v1, 0x1

    if-eqz v0, :cond_25

    .line 166
    check-cast p0, Ljava/util/Map;

    invoke-interface {p0}, Ljava/util/Map;->size()I

    move-result v0

    add-int/2addr v0, v1

    .line 167
    invoke-interface {p0}, Ljava/util/Map;->values()Ljava/util/Collection;

    move-result-object p0

    invoke-interface {p0}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_14
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_24

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    invoke-static {v1}, Lioniq6/cpclimate/Bplist;->size(Ljava/lang/Object;)I

    move-result v1

    add-int/2addr v0, v1

    goto :goto_14

    :cond_24
    return v0

    .line 168
    :cond_25
    instance-of v0, p0, Ljava/util/List;

    if-eqz v0, :cond_3f

    .line 169
    check-cast p0, Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_2f
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_3f

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    invoke-static {v0}, Lioniq6/cpclimate/Bplist;->size(Ljava/lang/Object;)I

    move-result v0

    add-int/2addr v1, v0

    goto :goto_2f

    :cond_3f
    return v1
.end method

.method private static write(Ljava/io/ByteArrayOutputStream;Ljava/lang/Object;Ljava/util/List;II)V
    .registers 9
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/io/ByteArrayOutputStream;",
            "Ljava/lang/Object;",
            "Ljava/util/List<",
            "Ljava/lang/Object;",
            ">;II)V"
        }
    .end annotation

    const/4 p2, 0x0

    if-nez p1, :cond_7

    .line 177
    invoke-virtual {p0, p2}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    .line 178
    :cond_7
    instance-of v0, p1, Ljava/lang/Boolean;

    const/16 v1, 0x8

    if-eqz v0, :cond_1b

    .line 179
    check-cast p1, Ljava/lang/Boolean;

    invoke-virtual {p1}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p1

    if-eqz p1, :cond_17

    const/16 v1, 0x9

    :cond_17
    invoke-virtual {p0, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    return-void

    .line 180
    :cond_1b
    instance-of v0, p1, Ljava/lang/Integer;

    const/4 v2, 0x2

    const/4 v3, 0x1

    if-nez v0, :cond_113

    instance-of v0, p1, Ljava/lang/Long;

    if-eqz v0, :cond_27

    goto/16 :goto_113

    .line 185
    :cond_27
    instance-of v0, p1, Ljava/lang/Double;

    if-nez v0, :cond_100

    instance-of v0, p1, Ljava/lang/Float;

    if-eqz v0, :cond_31

    goto/16 :goto_100

    .line 188
    :cond_31
    instance-of v0, p1, [B

    if-eqz v0, :cond_42

    .line 189
    check-cast p1, [B

    const/16 p3, 0x40

    .line 190
    array-length p4, p1

    invoke-static {p0, p3, p4}, Lioniq6/cpclimate/Bplist;->header(Ljava/io/ByteArrayOutputStream;II)V

    .line 191
    array-length p3, p1

    invoke-virtual {p0, p1, p2, p3}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    return-void

    .line 192
    :cond_42
    instance-of v0, p1, Ljava/lang/String;

    if-eqz v0, :cond_7f

    .line 193
    check-cast p1, Ljava/lang/String;

    const/4 p3, 0x0

    const/4 p4, 0x1

    .line 195
    :goto_4a
    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result v0

    if-ge p3, v0, :cond_5f

    invoke-virtual {p1, p3}, Ljava/lang/String;->charAt(I)C

    move-result v0

    const/16 v1, 0x80

    if-ge v0, v1, :cond_5a

    const/4 v0, 0x1

    goto :goto_5b

    :cond_5a
    const/4 v0, 0x0

    :goto_5b
    and-int/2addr p4, v0

    add-int/lit8 p3, p3, 0x1

    goto :goto_4a

    :cond_5f
    if-eqz p4, :cond_64

    .line 196
    sget-object p3, Lioniq6/cpclimate/Bplist;->ASCII:Ljava/nio/charset/Charset;

    goto :goto_66

    :cond_64
    sget-object p3, Lioniq6/cpclimate/Bplist;->UTF16:Ljava/nio/charset/Charset;

    :goto_66
    invoke-virtual {p1, p3}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object p1

    if-eqz p4, :cond_6f

    const/16 p3, 0x50

    goto :goto_71

    :cond_6f
    const/16 p3, 0x60

    :goto_71
    if-eqz p4, :cond_75

    .line 197
    array-length p4, p1

    goto :goto_77

    :cond_75
    array-length p4, p1

    div-int/2addr p4, v2

    :goto_77
    invoke-static {p0, p3, p4}, Lioniq6/cpclimate/Bplist;->header(Ljava/io/ByteArrayOutputStream;II)V

    .line 198
    array-length p3, p1

    invoke-virtual {p0, p1, p2, p3}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    return-void

    .line 199
    :cond_7f
    instance-of v0, p1, Ljava/util/Map;

    if-eqz v0, :cond_bb

    .line 200
    check-cast p1, Ljava/util/Map;

    const/16 v0, 0xd0

    .line 201
    invoke-interface {p1}, Ljava/util/Map;->size()I

    move-result v1

    invoke-static {p0, v0, v1}, Lioniq6/cpclimate/Bplist;->header(Ljava/io/ByteArrayOutputStream;II)V

    add-int/2addr p3, v3

    .line 203
    :goto_8f
    invoke-interface {p1}, Ljava/util/Map;->size()I

    move-result v0

    if-ge p2, v0, :cond_9f

    add-int/lit8 v0, p3, 0x1

    int-to-long v1, p3

    invoke-static {p0, v1, v2, p4}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    add-int/lit8 p2, p2, 0x1

    move p3, v0

    goto :goto_8f

    .line 204
    :cond_9f
    invoke-interface {p1}, Ljava/util/Map;->values()Ljava/util/Collection;

    move-result-object p1

    invoke-interface {p1}, Ljava/util/Collection;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_a7
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result p2

    if-eqz p2, :cond_e3

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object p2

    int-to-long v0, p3

    .line 205
    invoke-static {p0, v0, v1, p4}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    .line 206
    invoke-static {p2}, Lioniq6/cpclimate/Bplist;->size(Ljava/lang/Object;)I

    move-result p2

    add-int/2addr p3, p2

    goto :goto_a7

    .line 208
    :cond_bb
    instance-of p2, p1, Ljava/util/List;

    if-eqz p2, :cond_e4

    .line 209
    check-cast p1, Ljava/util/List;

    const/16 p2, 0xa0

    .line 210
    invoke-interface {p1}, Ljava/util/List;->size()I

    move-result v0

    invoke-static {p0, p2, v0}, Lioniq6/cpclimate/Bplist;->header(Ljava/io/ByteArrayOutputStream;II)V

    add-int/2addr p3, v3

    .line 212
    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_cf
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result p2

    if-eqz p2, :cond_e3

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object p2

    int-to-long v0, p3

    .line 213
    invoke-static {p0, v0, v1, p4}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    .line 214
    invoke-static {p2}, Lioniq6/cpclimate/Bplist;->size(Ljava/lang/Object;)I

    move-result p2

    add-int/2addr p3, p2

    goto :goto_cf

    :cond_e3
    return-void

    .line 217
    :cond_e4
    new-instance p0, Ljava/lang/IllegalArgumentException;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string p3, "can\'t write "

    invoke-direct {p2, p3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/Class;->getName()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0

    :cond_100
    :goto_100
    const/16 p2, 0x23

    .line 186
    invoke-virtual {p0, p2}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 187
    check-cast p1, Ljava/lang/Number;

    invoke-virtual {p1}, Ljava/lang/Number;->doubleValue()D

    move-result-wide p1

    invoke-static {p1, p2}, Ljava/lang/Double;->doubleToLongBits(D)J

    move-result-wide p1

    invoke-static {p0, p1, p2, v1}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    return-void

    .line 181
    :cond_113
    :goto_113
    check-cast p1, Ljava/lang/Number;

    invoke-virtual {p1}, Ljava/lang/Number;->longValue()J

    move-result-wide p1

    const-wide/16 p3, 0x0

    cmp-long v0, p1, p3

    if-gez v0, :cond_120

    goto :goto_13b

    :cond_120
    const-wide/16 p3, 0x100

    cmp-long v0, p1, p3

    if-gez v0, :cond_128

    const/4 v1, 0x1

    goto :goto_13b

    :cond_128
    const-wide/32 p3, 0x10000

    cmp-long v0, p1, p3

    if-gez v0, :cond_131

    const/4 v1, 0x2

    goto :goto_13b

    :cond_131
    const-wide p3, 0x100000000L

    cmp-long v0, p1, p3

    if-gez v0, :cond_13b

    const/4 v1, 0x4

    .line 183
    :cond_13b
    :goto_13b
    invoke-static {v1}, Ljava/lang/Integer;->numberOfTrailingZeros(I)I

    move-result p3

    or-int/lit8 p3, p3, 0x10

    invoke-virtual {p0, p3}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 184
    invoke-static {p0, p1, p2, v1}, Lioniq6/cpclimate/Bplist;->put(Ljava/io/ByteArrayOutputStream;JI)V

    return-void
.end method
