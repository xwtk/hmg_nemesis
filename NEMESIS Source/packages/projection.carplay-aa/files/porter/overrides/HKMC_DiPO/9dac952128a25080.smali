# Lcom/daudio/app/dipo/service/q;->onSessionStarted(Lcom/daudio/app/dipo/telechips/CarPlayTransportType;)V (from ceev_can_250818)
.method public final onSessionStarted(Lcom/daudio/app/dipo/telechips/CarPlayTransportType;)V
.registers 7
const/4 v0, 0x0
const/4 v1, 0x1
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v2
const-string v3, "onSessionStarted()"
invoke-static {v2, v3}, Lcom/daudio/app/dipo/a/a;->i(Ljava/lang/String;Ljava/lang/String;)V
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->k(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/e/b;
move-result-object v2
if-eqz v2, :do_att
invoke-virtual {v2}, Lcom/daudio/app/dipo/e/b;->nemAa()Z
move-result v3
if-nez v3, :skip_att
:do_att
invoke-static {}, Lcom/daudio/app/dipo/ui/DipoActivity$NemAttach;->post()V
:skip_att
if-eqz v2, :cond_nem
invoke-virtual {v2}, Lcom/daudio/app/dipo/e/b;->nemSessOn()V
:cond_nem
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v2
if-nez v2, :cond_1d
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v1, "onSessionStarted() mCarPlayUtils is null"
invoke-static {v0, v1}, Lcom/daudio/app/dipo/a/a;->i(Ljava/lang/String;Ljava/lang/String;)V
:goto_1c
return-void
:cond_1d
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->k(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/e/b;
move-result-object v2
if-nez v2, :cond_2f
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v1, "onSessionStarted() mDipoPlayer is null"
invoke-static {v0, v1}, Lcom/daudio/app/dipo/a/a;->i(Ljava/lang/String;Ljava/lang/String;)V
goto :goto_1c
:cond_2f
if-nez p1, :cond_3b
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v1, "onSessionStarted() transportType is null"
invoke-static {v0, v1}, Lcom/daudio/app/dipo/a/a;->i(Ljava/lang/String;Ljava/lang/String;)V
goto :goto_1c
:cond_3b
invoke-static {}, Lcom/daudio/app/dipo/i/e;->hL()Z
move-result v2
if-eqz v2, :cond_68
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v2
iget-object v3, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-virtual {v3}, Landroid/content/ContextWrapper;->getApplicationContext()Landroid/content/Context;
move-result-object v3
iget-object v4, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v4}, Lcom/daudio/app/dipo/service/DipoService;->cc(Lcom/daudio/app/dipo/service/DipoService;)Landroid/phoneprojection/PPManager;
move-result-object v4
invoke-virtual {v2, v3, v4}, Lcom/daudio/app/dipo/i/e;->a(Landroid/content/Context;Landroid/phoneprojection/PPManager;)Z
move-result v2
if-nez v2, :cond_68
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v1, "isCarPlayEnabled() false"
invoke-static {v0, v1}, Lcom/daudio/app/dipo/a/a;->i(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-virtual {v0}, Lcom/daudio/app/dipo/service/DipoService;->bP()V
goto :goto_1c
:cond_68
sget-object v2, Lcom/daudio/app/dipo/telechips/CarPlayTransportType;->Wireless:Lcom/daudio/app/dipo/telechips/CarPlayTransportType;
if-ne p1, v2, :cond_nemwired
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-virtual {v2, v0}, Lcom/daudio/app/dipo/service/DipoService;->Z(I)V
:cond_nemwired
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v2
invoke-virtual {v2, v0}, Lcom/daudio/app/dipo/i/e;->aF(Z)V
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
const/4 v3, 0x3
invoke-virtual {v2, v3}, Lcom/daudio/app/dipo/service/DipoService;->af(I)V
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v2
invoke-virtual {p1}, Lcom/daudio/app/dipo/telechips/CarPlayTransportType;->getValue()I
move-result v3
invoke-virtual {v2, v3}, Lcom/daudio/app/dipo/i/e;->aS(I)V
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->bh(Lcom/daudio/app/dipo/service/DipoService;)Z
move-result v2
if-eqz v2, :cond_9e
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v2
const-string v3, "onSessionStarted() tmu call ring state "
invoke-static {v2, v3}, Lcom/daudio/app/dipo/a/a;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->g(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/b;
move-result-object v2
invoke-virtual {v2, v1}, Lcom/daudio/app/dipo/i/b;->ad(Z)V
:cond_9e
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->bE(Lcom/daudio/app/dipo/service/DipoService;)Z
move-result v2
if-eqz v2, :cond_b6
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v2, "onSessionStarted() waiting: Emergency"
invoke-static {v0, v2}, Lcom/daudio/app/dipo/a/a;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0, v1}, Lcom/daudio/app/dipo/service/DipoService;->B(Lcom/daudio/app/dipo/service/DipoService;Z)V
goto/16 :goto_1c
:cond_b6
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->cz(Lcom/daudio/app/dipo/service/DipoService;)Z
move-result v2
if-eqz v2, :cond_ce
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v1, "onSessionStarted() waiting: UVOService"
invoke-static {v0, v1}, Lcom/daudio/app/dipo/a/a;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0}, Lcom/daudio/app/dipo/service/DipoService;->cA(Lcom/daudio/app/dipo/service/DipoService;)V
goto/16 :goto_1c
:cond_ce
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->aJ(Lcom/daudio/app/dipo/service/DipoService;)Z
move-result v2
if-eqz v2, :cond_e6
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v2, "onSessionStarted() waiting: ACC ON "
invoke-static {v0, v2}, Lcom/daudio/app/dipo/a/a;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0, v1}, Lcom/daudio/app/dipo/service/DipoService;->i(Lcom/daudio/app/dipo/service/DipoService;Z)V
goto/16 :goto_1c
:cond_e6
invoke-static {}, Lcom/daudio/app/dipo/i/e;->jl()Z
move-result v2
if-eqz v2, :cond_10c
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v2
invoke-virtual {v2}, Lcom/daudio/app/dipo/i/e;->jn()Z
move-result v2
if-ne v2, v1, :cond_10c
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v2, "onSessionStarted() Current VALET MODE"
invoke-static {v0, v2}, Lcom/daudio/app/dipo/a/a;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v0
invoke-virtual {v0, v1}, Lcom/daudio/app/dipo/i/e;->az(Z)V
goto/16 :goto_1c
:cond_10c
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->v(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/k/d;
move-result-object v2
const/high16 v3, 0x100000
invoke-virtual {v2, v3}, Lcom/daudio/app/dipo/k/d;->bG(I)V
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v2
new-instance v3, Ljava/lang/StringBuilder;
invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V
const-string v4, "onSessionStarted() CP ICON PAGE : "
invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
invoke-static {}, Lcom/daudio/app/dipo/i/e;->hv()I
move-result v4
invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v3
invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v3
invoke-static {v2, v3}, Lcom/daudio/app/dipo/a/a;->d(Ljava/lang/String;Ljava/lang/String;)V
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v2
new-instance v3, Ljava/lang/StringBuilder;
invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V
const-string v4, "onSessionStarted() mLastWigetPage : "
invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
iget-object v4, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v4}, Lcom/daudio/app/dipo/service/DipoService;->bI(Lcom/daudio/app/dipo/service/DipoService;)I
move-result v4
invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v3
invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v3
invoke-static {v2, v3}, Lcom/daudio/app/dipo/a/a;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-virtual {v2, v1}, Lcom/daudio/app/dipo/service/DipoService;->ag(I)V
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v2
invoke-virtual {v2}, Lcom/daudio/app/dipo/i/e;->iw()Z
move-result v2
if-nez v2, :cond_172
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v2}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v2
invoke-virtual {v2}, Lcom/daudio/app/dipo/i/e;->iv()Z
move-result v2
if-eqz v2, :cond_173
:cond_172
move v0, v1
:cond_173
iget-object v2, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-virtual {v2}, Landroid/content/ContextWrapper;->getApplicationContext()Landroid/content/Context;
move-result-object v2
invoke-static {v2}, Lcom/daudio/app/dipo/i/e;->K(Landroid/content/Context;)Z
move-result v2
invoke-static {}, Lcom/daudio/app/dipo/i/e;->ka()Z
move-result v3
if-eqz v3, :cond_20a
if-nez v0, :cond_20a
if-nez v2, :cond_20a
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0}, Lcom/daudio/app/dipo/service/DipoService;->l(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/i/e;
move-result-object v0
invoke-virtual {v0}, Lcom/daudio/app/dipo/i/e;->kc()Z
move-result v0
if-nez v0, :cond_20a
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-virtual {v0}, Landroid/content/ContextWrapper;->getApplicationContext()Landroid/content/Context;
move-result-object v0
const-string v2, "com.android.settings.search.SearchActivity"
invoke-static {v0, v2}, Lcom/daudio/app/dipo/i/e;->d(Landroid/content/Context;Ljava/lang/String;)Z
move-result v0
if-nez v0, :cond_20a
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-virtual {v0}, Lcom/daudio/app/dipo/service/DipoService;->cW()V
:goto_1a6
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0}, Lcom/daudio/app/dipo/service/DipoService;->bF(Lcom/daudio/app/dipo/service/DipoService;)Z
move-result v0
if-eqz v0, :cond_1bc
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v2, "onSessionStarted() waiting: TMUCall"
invoke-static {v0, v2}, Lcom/daudio/app/dipo/a/a;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0, v1}, Lcom/daudio/app/dipo/service/DipoService;->b(Lcom/daudio/app/dipo/service/DipoService;Z)V
:cond_1bc
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
new-instance v1, Landroid/content/Intent;
const-string v2, "com.telechips.android.iap2.set"
invoke-direct {v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-virtual {v0, v1}, Landroid/content/ContextWrapper;->sendBroadcast(Landroid/content/Intent;)V
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v1, "onSessionStarted() removeMessageFromHandler HANDLER_MESSAGE_CHECK_CONNECTION_ERROR"
invoke-static {v0, v1}, Lcom/daudio/app/dipo/a/a;->i(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
const/16 v1, 0xf
invoke-virtual {v0, v1}, Lcom/daudio/app/dipo/service/DipoService;->d(I)V
invoke-static {}, Landroid/os/Message;->obtain()Landroid/os/Message;
move-result-object v0
const/16 v1, 0x8
iput v1, v0, Landroid/os/Message;->what:I
invoke-virtual {p1}, Lcom/daudio/app/dipo/telechips/CarPlayTransportType;->getValue()I
move-result v1
iput v1, v0, Landroid/os/Message;->arg1:I
iget-object v1, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
const-wide/16 v2, 0x0
invoke-virtual {v1, v0, v2, v3}, Lcom/daudio/app/dipo/service/DipoService;->a(Landroid/os/Message;J)V
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0}, Lcom/daudio/app/dipo/service/DipoService;->bx(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/f/c;
move-result-object v0
iget-object v1, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-virtual {v1}, Lcom/daudio/app/dipo/service/DipoService;->fM()Lcom/daudio/app/dipo/service/i;
move-result-object v1
invoke-static {v0, v1}, Lcom/daudio/app/dipo/i/f;->a(Lcom/daudio/app/dipo/f/c;Lcom/daudio/app/dipo/service/i;)Z
move-result v0
if-eqz v0, :cond_214
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v1, "onSessionStarted() BT: CALL"
invoke-static {v0, v1}, Lcom/daudio/app/dipo/a/a;->i(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_1c
:cond_20a
iget-object v0, p0, Lcom/daudio/app/dipo/service/q;->R:Lcom/daudio/app/dipo/service/DipoService;
invoke-static {v0}, Lcom/daudio/app/dipo/service/DipoService;->v(Lcom/daudio/app/dipo/service/DipoService;)Lcom/daudio/app/dipo/k/d;
move-result-object v0
invoke-virtual {v0}, Lcom/daudio/app/dipo/k/d;->cW()V
goto :goto_1a6
:cond_214
invoke-static {}, Lcom/daudio/app/dipo/service/DipoService;->access$000()Ljava/lang/String;
move-result-object v0
const-string v1, "onSessionStarted() BT: Not CALL"
invoke-static {v0, v1}, Lcom/daudio/app/dipo/a/a;->i(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_1c
.end method
