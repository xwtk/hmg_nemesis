.class Lioniq6/cpclimate/CpClimate$3;
.super Ljava/lang/Object;
.source "CpClimate.java"

# interfaces
.implements Lioniq6/cpclimate/VsChannel$Log;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lioniq6/cpclimate/CpClimate;->appLoaded(Lepp/ultra/Mod;Lepp/ultra/Mod;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lioniq6/cpclimate/CpClimate;


# direct methods
.method constructor <init>(Lioniq6/cpclimate/CpClimate;)V
    .registers 2

    .line 135
    iput-object p1, p0, Lioniq6/cpclimate/CpClimate$3;->this$0:Lioniq6/cpclimate/CpClimate;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public log(Ljava/lang/String;)V
    .registers 3

    .line 138
    sget-object v0, Lioniq6/cpclimate/CpClimate;->mod:Lepp/ultra/Mod;

    invoke-virtual {v0, p1}, Lepp/ultra/Mod;->log(Ljava/lang/String;)V

    return-void
.end method
