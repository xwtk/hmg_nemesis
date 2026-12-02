.class Lorg/egmp/carplay/ev/app/StartSession$1;
.super Ljava/lang/Object;
.source "StartSession.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lorg/egmp/carplay/ev/app/StartSession;->watch(Lepp/ev/Mod;Landroid/content/Context;Ljava/lang/String;Ljava/util/List;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$alt:Ljava/lang/String;

.field final synthetic val$alternate:Z

.field final synthetic val$context:Landroid/content/Context;

.field final synthetic val$initial:Ljava/util/List;

.field final synthetic val$mod:Lepp/ev/Mod;

.field final synthetic val$theme:Ljava/lang/String;


# direct methods
.method constructor <init>(Ljava/util/List;Ljava/lang/String;Lepp/ev/Mod;Landroid/content/Context;ZLjava/lang/String;)V
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 163
    iput-object p1, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$initial:Ljava/util/List;

    iput-object p2, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$theme:Ljava/lang/String;

    iput-object p3, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$mod:Lepp/ev/Mod;

    iput-object p4, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$context:Landroid/content/Context;

    iput-boolean p5, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$alternate:Z

    iput-object p6, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$alt:Ljava/lang/String;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .registers 16

    .line 164
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$initial:Ljava/util/List;

    iget-object v1, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$theme:Ljava/lang/String;

    const/4 v2, 0x0

    const-wide/16 v3, 0x0

    const/4 v5, 0x0

    const/4 v6, 0x0

    .line 166
    :goto_9
    :try_start_9
    iget-object v7, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$mod:Lepp/ev/Mod;

    invoke-virtual {v7}, Lepp/ev/Mod;->enabled()Z

    move-result v7

    if-eqz v7, :cond_16b

    .line 168
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v7

    cmp-long v9, v7, v3

    if-ltz v9, :cond_5c

    .line 169
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v3

    const-wide/16 v7, 0xbb8

    add-long/2addr v3, v7

    .line 170
    const-string v7, "wlan0"

    invoke-static {v7}, Lorg/egmp/carplay/ev/app/StartSession;->addresses(Ljava/lang/String;)Ljava/util/List;

    move-result-object v7

    .line 171
    invoke-interface {v7}, Ljava/util/List;->isEmpty()Z

    move-result v8

    if-nez v8, :cond_5c

    invoke-interface {v7, v0}, Ljava/util/List;->equals(Ljava/lang/Object;)Z

    move-result v8

    if-nez v8, :cond_5c

    .line 172
    iget-object v8, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$mod:Lepp/ev/Mod;

    iget-object v9, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$context:Landroid/content/Context;

    invoke-static {v8, v9, v1}, Lorg/egmp/carplay/ev/app/StartSession;->build(Lepp/ev/Mod;Landroid/content/Context;Ljava/lang/String;)[B

    move-result-object v8

    .line 173
    if-eqz v8, :cond_5c

    invoke-static {v8}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSession([B)I

    move-result v8

    if-nez v8, :cond_44

    move-object v0, v7

    goto :goto_5c

    :cond_44
    iget-object v7, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$mod:Lepp/ev/Mod;

    new-instance v9, Ljava/lang/StringBuilder;

    invoke-direct {v9}, Ljava/lang/StringBuilder;-><init>()V

    const-string v10, "CarPlayStart re-arm failed: "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v9

    invoke-virtual {v9, v8}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v8

    invoke-virtual {v8}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v7, v8}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 176
    :cond_5c
    :goto_5c
    invoke-static {v2}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSessionStatus(I)I

    move-result v7

    const/4 v8, 0x1

    invoke-static {v8}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSessionStatus(I)I

    move-result v8

    .line 177
    if-ne v7, v5, :cond_69

    if-eq v8, v6, :cond_164

    .line 178
    :cond_69
    const/4 v5, 0x3

    invoke-static {v5}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSessionStatus(I)I

    move-result v9

    const/16 v10, 0x30

    invoke-static {v9, v10}, Ljava/lang/Math;->min(II)I

    move-result v9

    .line 179
    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V

    .line 180
    const/4 v11, 0x0

    :goto_7a
    if-ge v11, v9, :cond_9c

    add-int/lit8 v12, v11, 0x10

    invoke-static {v12}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSessionStatus(I)I

    move-result v12

    shr-int/lit8 v13, v12, 0x4

    and-int/lit8 v13, v13, 0xf

    const/16 v14, 0x10

    invoke-static {v13, v14}, Ljava/lang/Character;->forDigit(II)C

    move-result v13

    invoke-virtual {v10, v13}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    move-result-object v13

    and-int/lit8 v12, v12, 0xf

    invoke-static {v12, v14}, Ljava/lang/Character;->forDigit(II)C

    move-result v12

    invoke-virtual {v13, v12}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    add-int/lit8 v11, v11, 0x1

    goto :goto_7a

    .line 181
    :cond_9c
    iget-object v9, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$mod:Lepp/ev/Mod;

    new-instance v11, Ljava/lang/StringBuilder;

    invoke-direct {v11}, Ljava/lang/StringBuilder;-><init>()V

    const-string v12, "CarPlayStart phone CarPlayAvailability #"

    invoke-virtual {v11, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v11

    invoke-virtual {v11, v7}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v11

    const-string v12, " ("

    invoke-virtual {v11, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v11

    invoke-static {v5}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSessionStatus(I)I

    move-result v5

    invoke-virtual {v11, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v5

    const-string v11, " B params "

    invoke-virtual {v5, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    move-result-object v5

    const-string v10, "), answers sent "

    invoke-virtual {v5, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, v8}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v5

    const-string v10, ", last send "

    invoke-virtual {v5, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    const/4 v10, 0x2

    invoke-static {v10}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSessionStatus(I)I

    move-result v10

    invoke-virtual {v5, v10}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v5

    iget-boolean v10, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$alternate:Z
    :try_end_e0
    .catch Ljava/lang/InterruptedException; {:try_start_9 .. :try_end_e0} :catch_16c

    const-string v11, ")"

    const-string v12, ""

    if-eqz v10, :cond_fe

    :try_start_e6
    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V

    const-string v13, " (theme "

    invoke-virtual {v10, v13}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v10

    invoke-virtual {v10, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v10

    invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v10

    invoke-virtual {v10}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v10

    goto :goto_ff

    :cond_fe
    move-object v10, v12

    :goto_ff
    invoke-virtual {v5, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v9, v5}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 182
    iget-boolean v5, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$alternate:Z

    if-eqz v5, :cond_162

    if-eq v8, v6, :cond_162

    .line 183
    iget-object v5, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$theme:Ljava/lang/String;

    invoke-virtual {v1, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_11b

    iget-object v1, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$alt:Ljava/lang/String;

    goto :goto_11d

    :cond_11b
    iget-object v1, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$theme:Ljava/lang/String;

    .line 184
    :goto_11d
    iget-object v5, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$mod:Lepp/ev/Mod;

    iget-object v6, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$context:Landroid/content/Context;

    invoke-static {v5, v6, v1}, Lorg/egmp/carplay/ev/app/StartSession;->build(Lepp/ev/Mod;Landroid/content/Context;Ljava/lang/String;)[B

    move-result-object v5

    .line 185
    if-eqz v5, :cond_162

    invoke-static {v5}, Lorg/egmp/carplay/ev/app/NativeBridge;->startSession([B)I

    move-result v5

    iget-object v6, p0, Lorg/egmp/carplay/ev/app/StartSession$1;->val$mod:Lepp/ev/Mod;

    new-instance v9, Ljava/lang/StringBuilder;

    invoke-direct {v9}, Ljava/lang/StringBuilder;-><init>()V

    const-string v10, "CarPlayStart next answer names theme "

    invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v9

    invoke-virtual {v9, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v9

    if-nez v5, :cond_13f

    :goto_13e
    goto :goto_157

    :cond_13f
    new-instance v10, Ljava/lang/StringBuilder;

    invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V

    const-string v12, " (re-arm failed: "

    invoke-virtual {v10, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v10

    invoke-virtual {v10, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v12

    goto :goto_13e

    :goto_157
    invoke-virtual {v9, v12}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v6, v5}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 187
    :cond_162
    move v5, v7

    move v6, v8

    .line 189
    :cond_164
    const-wide/16 v7, 0x3e8

    invoke-static {v7, v8}, Ljava/lang/Thread;->sleep(J)V
    :try_end_169
    .catch Ljava/lang/InterruptedException; {:try_start_e6 .. :try_end_169} :catch_16c

    .line 190
    goto/16 :goto_9

    .line 191
    :cond_16b
    goto :goto_174

    :catch_16c
    move-exception v0

    invoke-static {}, Ljava/lang/Thread;->currentThread()Ljava/lang/Thread;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/Thread;->interrupt()V

    .line 192
    :goto_174
    return-void
.end method
