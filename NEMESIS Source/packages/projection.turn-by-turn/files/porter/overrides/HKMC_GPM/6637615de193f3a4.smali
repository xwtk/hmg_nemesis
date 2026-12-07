# Lcom/google/android/projection/service/GalConnectionSession$4;->onNextTurn(Ljava/lang/String;II[BII)V (from ceev_can_250818; TBT gate)
.method public onNextTurn(Ljava/lang/String;II[BII)V
    .registers 13
    invoke-static {}, Lepp/Gate;->tbt()Z
    move-result v0
    if-nez v0, :epp_tbt_on
    return-void
    :epp_tbt_on
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$500(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
    move-result-object v0
    if-eqz v0, :cond_42
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$200(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/d/d;
    invoke-static {p2}, Lcom/google/android/projection/sink/d/d;->ao(I)Z
    move-result v0
    if-eqz v0, :cond_42
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$200(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/d/d;
    invoke-static {p3}, Lcom/google/android/projection/sink/d/d;->ao(I)Z
    move-result v0
    if-eqz v0, :cond_42
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$200(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/d/d;
    invoke-static {p5}, Lcom/google/android/projection/sink/d/d;->ao(I)Z
    move-result v0
    if-eqz v0, :cond_42
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$200(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/d/d;
    invoke-static {p6}, Lcom/google/android/projection/sink/d/d;->ao(I)Z
    move-result v0
    if-eqz v0, :cond_42
    iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
    invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$500(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
    move-result-object v0
    move-object v1, p1
    move v2, p2
    move v3, p3
    move v4, p5
    move v5, p6
    invoke-virtual/range {v0 .. v5}, Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;->onNextTurn(Ljava/lang/String;IIII)V
    :cond_42
    return-void
.end method
