.class final Lioniq6/cpclimate/ChaChaPoly$Poly1305;
.super Ljava/lang/Object;
.source "ChaChaPoly.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/ChaChaPoly;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Poly1305"
.end annotation


# static fields
.field static final P:Ljava/math/BigInteger;


# instance fields
.field acc:Ljava/math/BigInteger;

.field final buf:[B

.field have:I

.field final r:Ljava/math/BigInteger;

.field final s:Ljava/math/BigInteger;


# direct methods
.method static constructor <clinit>()V
    .registers 3

    .line 129
    sget-object v0, Ljava/math/BigInteger;->ONE:Ljava/math/BigInteger;

    const/16 v1, 0x82

    invoke-virtual {v0, v1}, Ljava/math/BigInteger;->shiftLeft(I)Ljava/math/BigInteger;

    move-result-object v0

    const-wide/16 v1, 0x5

    invoke-static {v1, v2}, Ljava/math/BigInteger;->valueOf(J)Ljava/math/BigInteger;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/math/BigInteger;->subtract(Ljava/math/BigInteger;)Ljava/math/BigInteger;

    move-result-object v0

    sput-object v0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->P:Ljava/math/BigInteger;

    return-void
.end method

.method constructor <init>([B)V
    .registers 8

    .line 135
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 131
    sget-object v0, Ljava/math/BigInteger;->ZERO:Ljava/math/BigInteger;

    iput-object v0, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->acc:Ljava/math/BigInteger;

    const/16 v0, 0x10

    .line 132
    new-array v1, v0, [B

    iput-object v1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->buf:[B

    .line 136
    new-array v1, v0, [B

    const/4 v2, 0x0

    .line 137
    invoke-static {p1, v2, v1, v2, v0}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    const/4 v3, 0x3

    .line 138
    aget-byte v4, v1, v3

    const/16 v5, 0xf

    and-int/2addr v4, v5

    int-to-byte v4, v4

    aput-byte v4, v1, v3

    const/4 v3, 0x7

    aget-byte v4, v1, v3

    and-int/2addr v4, v5

    int-to-byte v4, v4

    aput-byte v4, v1, v3

    const/16 v3, 0xb

    aget-byte v4, v1, v3

    and-int/2addr v4, v5

    int-to-byte v4, v4

    aput-byte v4, v1, v3

    aget-byte v3, v1, v5

    and-int/2addr v3, v5

    int-to-byte v3, v3

    aput-byte v3, v1, v5

    const/4 v3, 0x4

    aget-byte v4, v1, v3

    and-int/lit16 v4, v4, 0xfc

    int-to-byte v4, v4

    aput-byte v4, v1, v3

    const/16 v3, 0x8

    aget-byte v4, v1, v3

    and-int/lit16 v4, v4, 0xfc

    int-to-byte v4, v4

    aput-byte v4, v1, v3

    const/16 v3, 0xc

    aget-byte v4, v1, v3

    and-int/lit16 v4, v4, 0xfc

    int-to-byte v4, v4

    aput-byte v4, v1, v3

    .line 139
    invoke-static {v1, v2, v0}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->le([BII)Ljava/math/BigInteger;

    move-result-object v1

    iput-object v1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->r:Ljava/math/BigInteger;

    .line 140
    invoke-static {p1, v0, v0}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->le([BII)Ljava/math/BigInteger;

    move-result-object p1

    iput-object p1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->s:Ljava/math/BigInteger;

    return-void
.end method

.method private chunk(I)V
    .registers 6

    add-int/lit8 v0, p1, 0x1

    .line 165
    new-array v1, v0, [B

    .line 166
    iget-object v2, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->buf:[B

    const/4 v3, 0x0

    invoke-static {v2, v3, v1, v3, p1}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    const/4 v2, 0x1

    .line 167
    aput-byte v2, v1, p1

    .line 168
    iget-object p1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->acc:Ljava/math/BigInteger;

    invoke-static {v1, v3, v0}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->le([BII)Ljava/math/BigInteger;

    move-result-object v0

    invoke-virtual {p1, v0}, Ljava/math/BigInteger;->add(Ljava/math/BigInteger;)Ljava/math/BigInteger;

    move-result-object p1

    iget-object v0, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->r:Ljava/math/BigInteger;

    invoke-virtual {p1, v0}, Ljava/math/BigInteger;->multiply(Ljava/math/BigInteger;)Ljava/math/BigInteger;

    move-result-object p1

    sget-object v0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->P:Ljava/math/BigInteger;

    invoke-virtual {p1, v0}, Ljava/math/BigInteger;->mod(Ljava/math/BigInteger;)Ljava/math/BigInteger;

    move-result-object p1

    iput-object p1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->acc:Ljava/math/BigInteger;

    .line 169
    iput v3, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->have:I

    return-void
.end method

.method static le([BII)Ljava/math/BigInteger;
    .registers 7

    add-int/lit8 v0, p2, 0x1

    .line 144
    new-array v0, v0, [B

    const/4 v1, 0x0

    :goto_5
    if-ge v1, p2, :cond_12

    sub-int v2, p2, v1

    add-int v3, p1, v1

    .line 145
    aget-byte v3, p0, v3

    aput-byte v3, v0, v2

    add-int/lit8 v1, v1, 0x1

    goto :goto_5

    .line 146
    :cond_12
    new-instance p0, Ljava/math/BigInteger;

    invoke-direct {p0, v0}, Ljava/math/BigInteger;-><init>([B)V

    return-object p0
.end method


# virtual methods
.method finish()[B
    .registers 6

    .line 173
    iget v0, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->have:I

    if-lez v0, :cond_7

    invoke-direct {p0, v0}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->chunk(I)V

    .line 174
    :cond_7
    iget-object v0, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->acc:Ljava/math/BigInteger;

    iget-object v1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->s:Ljava/math/BigInteger;

    invoke-virtual {v0, v1}, Ljava/math/BigInteger;->add(Ljava/math/BigInteger;)Ljava/math/BigInteger;

    move-result-object v0

    const/16 v1, 0x10

    .line 175
    new-array v2, v1, [B

    const/4 v3, 0x0

    :goto_14
    if-ge v3, v1, :cond_25

    mul-int/lit8 v4, v3, 0x8

    .line 176
    invoke-virtual {v0, v4}, Ljava/math/BigInteger;->shiftRight(I)Ljava/math/BigInteger;

    move-result-object v4

    invoke-virtual {v4}, Ljava/math/BigInteger;->byteValue()B

    move-result v4

    aput-byte v4, v2, v3

    add-int/lit8 v3, v3, 0x1

    goto :goto_14

    :cond_25
    return-object v2
.end method

.method pad()V
    .registers 4

    .line 158
    iget v0, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->have:I

    if-nez v0, :cond_5

    return-void

    :cond_5
    :goto_5
    const/16 v1, 0x10

    if-ge v0, v1, :cond_11

    .line 159
    iget-object v1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->buf:[B

    const/4 v2, 0x0

    aput-byte v2, v1, v0

    add-int/lit8 v0, v0, 0x1

    goto :goto_5

    .line 160
    :cond_11
    iput v1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->have:I

    .line 161
    invoke-direct {p0, v1}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->chunk(I)V

    return-void
.end method

.method update([BII)V
    .registers 9

    const/4 v0, 0x0

    :goto_1
    if-ge v0, p3, :cond_1b

    .line 151
    iget-object v1, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->buf:[B

    iget v2, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->have:I

    add-int/lit8 v3, v2, 0x1

    iput v3, p0, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->have:I

    add-int v4, p2, v0

    aget-byte v4, p1, v4

    aput-byte v4, v1, v2

    const/16 v1, 0x10

    if-ne v3, v1, :cond_18

    .line 152
    invoke-direct {p0, v1}, Lioniq6/cpclimate/ChaChaPoly$Poly1305;->chunk(I)V

    :cond_18
    add-int/lit8 v0, v0, 0x1

    goto :goto_1

    :cond_1b
    return-void
.end method
