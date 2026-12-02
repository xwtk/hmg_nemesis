.class Lioniq6/cpclimate/CpClimate$1;
.super Ljava/lang/Object;
.source "CpClimate.java"

# interfaces
.implements Lioniq6/cpclimate/VsChannel$Log;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/CpClimate;->log(Lepp/ultra/Mod;)Lioniq6/cpclimate/VsChannel$Log;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$m:Lepp/ultra/Mod;


# direct methods
.method constructor <init>(Lepp/ultra/Mod;)V
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .line 50
    iput-object p1, p0, Lioniq6/cpclimate/CpClimate$1;->val$m:Lepp/ultra/Mod;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public log(Ljava/lang/String;)V
    .registers 3

    .line 53
    iget-object v0, p0, Lioniq6/cpclimate/CpClimate$1;->val$m:Lepp/ultra/Mod;

    invoke-virtual {v0, p1}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void
.end method
