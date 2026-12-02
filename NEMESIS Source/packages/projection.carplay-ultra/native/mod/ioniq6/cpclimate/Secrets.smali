.class final Lioniq6/cpclimate/Secrets;
.super Ljava/lang/Object;
.source "Secrets.java"


# static fields
.field static final FILES:[Ljava/lang/String;

.field static final KEEP_NEWER_MS:J = 0x2710L


# direct methods
.method static constructor <clinit>()V
    .registers 6

    .line 12
    const-string v4, "cpc-video-proxy.bplist"

    const-string v5, "cpc-video-params.bplist"

    const-string v0, "cpc-vs-0.key"

    const-string v1, "cpc-vs-1.key"

    const-string v2, "cpc-vs-2.key"

    const-string v3, "cpc-vs-3.key"

    filled-new-array/range {v0 .. v5}, [Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lioniq6/cpclimate/Secrets;->FILES:[Ljava/lang/String;

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 17
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static clear(Ljava/io/File;JLioniq6/cpclimate/VsChannel$Log;)V
    .registers 15

    .line 22
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    .line 24
    sget-object v2, Lioniq6/cpclimate/Secrets;->FILES:[Ljava/lang/String;

    array-length v3, v2

    const/4 v4, 0x0

    const/4 v5, 0x0

    const/4 v6, 0x0

    :goto_a
    if-ge v4, v3, :cond_38

    aget-object v7, v2, v4

    .line 25
    new-instance v8, Ljava/io/File;

    invoke-direct {v8, p0, v7}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 26
    invoke-virtual {v8}, Ljava/io/File;->exists()Z

    move-result v7

    if-nez v7, :cond_1a

    goto :goto_35

    :cond_1a
    const-wide/16 v9, 0x0

    cmp-long v7, p1, v9

    if-lez v7, :cond_2d

    .line 27
    invoke-virtual {v8}, Ljava/io/File;->lastModified()J

    move-result-wide v9

    sub-long v9, v0, v9

    cmp-long v7, v9, p1

    if-gez v7, :cond_2d

    add-int/lit8 v6, v6, 0x1

    goto :goto_35

    .line 31
    :cond_2d
    invoke-virtual {v8}, Ljava/io/File;->delete()Z

    move-result v7

    if-eqz v7, :cond_35

    add-int/lit8 v5, v5, 0x1

    :cond_35
    :goto_35
    add-int/lit8 v4, v4, 0x1

    goto :goto_a

    :cond_38
    if-eqz p3, :cond_6f

    if-gtz v5, :cond_3e

    if-lez v6, :cond_6f

    .line 34
    :cond_3e
    new-instance p0, Ljava/lang/StringBuilder;

    const-string p1, "session keys: "

    invoke-direct {p0, p1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, " file(s) deleted"

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    if-lez v6, :cond_63

    new-instance p1, Ljava/lang/StringBuilder;

    const-string p2, ", "

    invoke-direct {p1, p2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, v6}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p2, " of the new session kept"

    invoke-virtual {p1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    goto :goto_65

    :cond_63
    const-string p1, ""

    :goto_65
    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-interface {p3, p0}, Lioniq6/cpclimate/VsChannel$Log;->log(Ljava/lang/String;)V

    :cond_6f
    return-void
.end method
