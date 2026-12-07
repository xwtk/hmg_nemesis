# Lcom/google/android/projection/service/GalConnectionSession$4;->onNextTurnDistance(IIII)V (from ceev_can_250818); Nav.trip, TBT gate
.method public onNextTurnDistance(IIII)V
.registers 8
    and-int/lit16 v0, p4, 0x100
    if-eqz v0, :epp_nav_done
    invoke-static {p1, p2, p4}, Lepp/Nav;->trip(III)V
    :epp_nav_done
    invoke-static {}, Lepp/Gate;->tbt()Z
    move-result v0
    if-nez v0, :epp_tbt_on
    return-void
    :epp_tbt_on
and-int/lit16 v0, p4, 0x200
if-eqz v0, :not_ahead
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$500(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
move-result-object v0
if-eqz v0, :cond_32
shr-int/lit8 v1, p4, 0xa
and-int/lit8 v1, v1, 0x3
invoke-virtual {v0, v1, p1, p3, p4}, Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;->onAheadDist(IIII)V
goto :cond_32
:not_ahead
and-int/lit16 v0, p4, 0x100
if-eqz v0, :step
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$500(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
move-result-object v0
if-eqz v0, :cond_32
invoke-virtual {v0, p1, p2, p4}, Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;->onTrip(III)V
goto :cond_32
:step
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$500(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
move-result-object v0
if-eqz v0, :cond_32
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$200(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/d/d;
invoke-static {p1}, Lcom/google/android/projection/sink/d/d;->ao(I)Z
move-result v0
if-eqz v0, :cond_32
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$200(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/d/d;
invoke-static {p3}, Lcom/google/android/projection/sink/d/d;->ao(I)Z
move-result v0
if-eqz v0, :cond_32
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$200(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/d/d;
invoke-static {p4}, Lcom/google/android/projection/sink/d/d;->ao(I)Z
move-result v0
if-eqz v0, :cond_32
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession$4;->this$0:Lcom/google/android/projection/service/GalConnectionSession;
invoke-static {v0}, Lcom/google/android/projection/service/GalConnectionSession;->access$500(Lcom/google/android/projection/service/GalConnectionSession;)Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
move-result-object v0
invoke-virtual {v0, p1, p3, p4}, Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;->onNextTurnDistance(III)V
:cond_32
return-void
.end method
