.class Lorg/egmp/carplay/ev/app/AppProvider$1;
.super Lcom/tcc/iap2/IIap2Listener$Stub;
.source "AppProvider.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lorg/egmp/carplay/ev/app/AppProvider;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lorg/egmp/carplay/ev/app/AppProvider;


# direct methods
.method constructor <init>(Lorg/egmp/carplay/ev/app/AppProvider;)V
    .registers 2

    .line 20
    iput-object p1, p0, Lorg/egmp/carplay/ev/app/AppProvider$1;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    invoke-direct {p0}, Lcom/tcc/iap2/IIap2Listener$Stub;-><init>()V

    return-void
.end method


# virtual methods
.method public connected(ILjava/lang/String;)V
    .registers 3

    .line 21
    iget-object p2, p0, Lorg/egmp/carplay/ev/app/AppProvider$1;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;
    invoke-static {p2}, Lorg/egmp/carplay/ev/app/AppProvider;->access$000(Lorg/egmp/carplay/ev/app/AppProvider;)Lorg/egmp/carplay/ev/app/Subscription;

    move-result-object p2

    invoke-virtual {p2, p1}, Lorg/egmp/carplay/ev/app/Subscription;->connected(I)V

    return-void
.end method

.method public disconnected(I)V
    .registers 3

    .line 22
    iget-object v0, p0, Lorg/egmp/carplay/ev/app/AppProvider$1;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;
    invoke-static {v0}, Lorg/egmp/carplay/ev/app/AppProvider;->access$000(Lorg/egmp/carplay/ev/app/AppProvider;)Lorg/egmp/carplay/ev/app/Subscription;

    move-result-object v0

    invoke-virtual {v0, p1}, Lorg/egmp/carplay/ev/app/Subscription;->disconnected(I)Z

    move-result p1

    if-eqz p1, :cond_11

    iget-object p1, p0, Lorg/egmp/carplay/ev/app/AppProvider$1;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # invokes: Lorg/egmp/carplay/ev/app/AppProvider;->release()V
    invoke-static {p1}, Lorg/egmp/carplay/ev/app/AppProvider;->access$100(Lorg/egmp/carplay/ev/app/AppProvider;)V

    :cond_11
    return-void
.end method

.method public notify(IIILcom/tcc/iap2/Iap2NotiMsg;)V
    .registers 5

    .line 24
    const/16 p2, 0xf

    if-ne p1, p2, :cond_a

    iget-object p1, p0, Lorg/egmp/carplay/ev/app/AppProvider$1;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # invokes: Lorg/egmp/carplay/ev/app/AppProvider;->begin()V
    invoke-static {p1}, Lorg/egmp/carplay/ev/app/AppProvider;->access$200(Lorg/egmp/carplay/ev/app/AppProvider;)V

    goto :goto_1c

    .line 25
    :cond_a
    const/16 p2, 0x10

    if-ne p1, p2, :cond_1c

    iget-object p1, p0, Lorg/egmp/carplay/ev/app/AppProvider$1;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # getter for: Lorg/egmp/carplay/ev/app/AppProvider;->subscription:Lorg/egmp/carplay/ev/app/Subscription;
    invoke-static {p1}, Lorg/egmp/carplay/ev/app/AppProvider;->access$000(Lorg/egmp/carplay/ev/app/AppProvider;)Lorg/egmp/carplay/ev/app/Subscription;

    move-result-object p1

    invoke-virtual {p1}, Lorg/egmp/carplay/ev/app/Subscription;->stop()V

    iget-object p1, p0, Lorg/egmp/carplay/ev/app/AppProvider$1;->this$0:Lorg/egmp/carplay/ev/app/AppProvider;

    # invokes: Lorg/egmp/carplay/ev/app/AppProvider;->release()V
    invoke-static {p1}, Lorg/egmp/carplay/ev/app/AppProvider;->access$100(Lorg/egmp/carplay/ev/app/AppProvider;)V

    .line 26
    :cond_1c
    :goto_1c
    return-void
.end method
