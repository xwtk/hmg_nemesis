# Lcom/google/android/projection/service/GalConnectionSession$4;->onStatus(I)V (from ceev_can_250818; Nav.status, TBT gate)
.method public onStatus(I)V
    .registers 5
    invoke-static {p1}, Lepp/Nav;->status(I)V
    invoke-static {}, Lepp/Gate;->tbt()Z
    move-result v0
    if-nez v0, :epp_tbt_on
    return-void
    :epp_tbt_on
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$200(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/d/d;
    invoke-static {p1}, Lcom/google/android/projection/sink/d/d;->ao(I)Z
    move-result v0
    if-nez v0, :cond_c
    :goto_b
    return-void
    :cond_c
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$300(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/service/GalReceiverService;
    move-result-object v0
    invoke-virtual {v0}, Lcom/google/android/projection/service/GalReceiverService;->sendRemoveMsgCheckNaviStatus()V
    invoke-static {}, Lcom/google/android/projection/service/GalConnectionSession;->access$000()Ljava/lang/String;
    move-result-object v0
    new-instance v1, Ljava/lang/StringBuilder;
    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
    const-string v2, "==> onNavigationStatus status = "
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    move-result-object v1
    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
    move-result-object v1
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
    move-result-object v1
    invoke-static {v0, v1}, Lcom/google/android/projection/sink/c/k;->d(Ljava/lang/String;Ljava/lang/String;)V
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$500(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
    move-result-object v0
    if-eqz v0, :cond_40
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$500(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
    move-result-object v0
    invoke-virtual {v0, p1}, Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;->onStatus(I)V
    :cond_40
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$300(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/service/GalReceiverService;
    move-result-object v0
    invoke-virtual {v0, p1}, Lcom/google/android/projection/service/GalReceiverService;->setGpmNaviStatus(I)V
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$300(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/service/GalReceiverService;
    move-result-object v0
    invoke-virtual {v0}, Lcom/google/android/projection/service/GalReceiverService;->sendMsgCheckNaviStatus()V
    goto :goto_b
.end method
