.class final Lioniq6/cpclimate/ClimateMap$Command;
.super Ljava/lang/Object;
.source "ClimateMap.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/ClimateMap;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Command"
.end annotation


# instance fields
.field final a:I

.field final b:I

.field final c:I

.field final kind:I


# direct methods
.method constructor <init>(IIII)V
    .registers 5

    .line 372
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 373
    iput p1, p0, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    .line 374
    iput p2, p0, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    .line 375
    iput p3, p0, Lioniq6/cpclimate/ClimateMap$Command;->b:I

    .line 376
    iput p4, p0, Lioniq6/cpclimate/ClimateMap$Command;->c:I

    return-void
.end method


# virtual methods
.method public toString()Ljava/lang/String;
    .registers 6

    .line 381
    iget v0, p0, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    const/4 v1, 0x3

    const-string v2, ")"

    if-ne v0, v1, :cond_1b

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "rear("

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_1b
    const/4 v1, 0x4

    .line 382
    const-string v3, ", "

    if-ne v0, v1, :cond_44

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "ambient("

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->b:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->c:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0

    :cond_44
    const/4 v1, 0x5

    if-ne v0, v1, :cond_5b

    .line 383
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "wheel("

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0

    .line 384
    :cond_5b
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    if-nez v1, :cond_67

    const-string v1, "vr"

    goto :goto_6f

    :cond_67
    const/4 v4, 0x1

    if-ne v1, v4, :cond_6d

    const-string v1, "front"

    goto :goto_6f

    :cond_6d
    const-string v1, "seat"

    :goto_6f
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v1, "("

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->a:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->b:I

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    iget v1, p0, Lioniq6/cpclimate/ClimateMap$Command;->kind:I

    if-nez v1, :cond_97

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget v3, p0, Lioniq6/cpclimate/ClimateMap$Command;->c:I

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    goto :goto_99

    :cond_97
    const-string v1, ""

    :goto_99
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    return-object v0
.end method
