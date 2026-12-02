.class final Lioniq6/cpclimate/UiSync$Layout;
.super Ljava/lang/Object;
.source "UiSync.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lioniq6/cpclimate/UiSync;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Layout"
.end annotation


# instance fields
.field final component:Ljava/lang/String;

.field final id:Ljava/lang/String;

.field final name:Ljava/lang/String;

.field final palette:Ljava/lang/String;

.field final zone:Ljava/lang/String;


# direct methods
.method constructor <init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .registers 6

    .line 26
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 27
    iput-object p1, p0, Lioniq6/cpclimate/UiSync$Layout;->name:Ljava/lang/String;

    .line 28
    iput-object p2, p0, Lioniq6/cpclimate/UiSync$Layout;->id:Ljava/lang/String;

    .line 29
    iput-object p3, p0, Lioniq6/cpclimate/UiSync$Layout;->palette:Ljava/lang/String;

    .line 30
    iput-object p4, p0, Lioniq6/cpclimate/UiSync$Layout;->zone:Ljava/lang/String;

    .line 31
    iput-object p5, p0, Lioniq6/cpclimate/UiSync$Layout;->component:Ljava/lang/String;

    return-void
.end method
