.class final Lioniq6/cpclimate/OpackCodec$Uuid;
.super Ljava/lang/Object;
.source "OpackCodec.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/OpackCodec;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Uuid"
.end annotation


# instance fields
.field final b:[B


# direct methods
.method constructor <init>([B)V
    .registers 2

    .line 19
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 20
    iput-object p1, p0, Lioniq6/cpclimate/OpackCodec$Uuid;->b:[B

    return-void
.end method


# virtual methods
.method public equals(Ljava/lang/Object;)Z
    .registers 3

    .line 25
    instance-of v0, p1, Lioniq6/cpclimate/OpackCodec$Uuid;

    if-eqz v0, :cond_12

    iget-object v0, p0, Lioniq6/cpclimate/OpackCodec$Uuid;->b:[B

    check-cast p1, Lioniq6/cpclimate/OpackCodec$Uuid;

    iget-object p1, p1, Lioniq6/cpclimate/OpackCodec$Uuid;->b:[B

    invoke-static {v0, p1}, Ljava/util/Arrays;->equals([B[B)Z

    move-result p1

    if-eqz p1, :cond_12

    const/4 p1, 0x1

    return p1

    :cond_12
    const/4 p1, 0x0

    return p1
.end method

.method public hashCode()I
    .registers 2

    .line 30
    iget-object v0, p0, Lioniq6/cpclimate/OpackCodec$Uuid;->b:[B

    invoke-static {v0}, Ljava/util/Arrays;->hashCode([B)I

    move-result v0

    return v0
.end method
