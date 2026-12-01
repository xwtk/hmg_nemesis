# Lcom/broadcom/bt/service/btcmservice/E;->ap(I)V (from dl3_kor)
# ref patch:
# --- 
# +++ 
# @@ -11,4 +11,6 @@
#  return-void
#  :sswitch_b
# +sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
# +invoke-static {v0}, Lcom/broadcom/bt/service/btcmservice/Wlcp;->onVehicleOff(Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;)V
#  const-string v0, "DriveAccMode::: DELAYMODE"
#  sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
# @@ -30,4 +32,5 @@
#  goto :goto_a
#  :sswitch_32
# +invoke-static {}, Lcom/broadcom/bt/service/btcmservice/Wlcp;->onVehicleOn()V
#  const-string v0, "DriveAccMode::: ACC ON"
#  sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
# @@ -75,4 +78,5 @@
#  goto/16 :goto_a
#  :sswitch_8d
# +invoke-static {}, Lcom/broadcom/bt/service/btcmservice/Wlcp;->onVehicleOn()V
#  invoke-static {}, Lcom/android/bluetooth/a;->w()Z
#  move-result v0
.method private ap(I)V
.registers 10
const/16 v7, 0xb
const-wide/16 v5, 0x0
const/4 v4, 0x0
const/4 v3, 0x0
const/4 v2, 0x1
sparse-switch p1, :sswitch_data_e2
:cond_a
:goto_a
return-void
:sswitch_b
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-static {v0}, Lcom/broadcom/bt/service/btcmservice/Wlcp;->onVehicleOff(Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;)V
const-string v0, "DriveAccMode::: DELAYMODE"
sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-static {v0, v1}, Lcom/broadcom/bt/service/btcmservice/E;->b(Ljava/lang/String;Landroid/content/Context;)V
invoke-virtual {p0}, Lcom/broadcom/bt/service/btcmservice/E;->dh()Z
move-result v0
if-eqz v0, :cond_a
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-virtual {v0}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->btcmIsReady()Z
move-result v0
if-eqz v0, :cond_a
invoke-direct {p0, v3}, Lcom/broadcom/bt/service/btcmservice/E;->w(Z)V
iget-object v0, p0, Lcom/broadcom/bt/service/btcmservice/E;->mMicomPower:Lcom/hkmc/power/MicomPowerManager;
invoke-virtual {v0}, Lcom/hkmc/power/MicomPowerManager;->getADMSetupStatus()I
move-result v0
if-ne v0, v2, :cond_2e
invoke-static {v2}, Lcom/android/bluetooth/a;->f(Z)V
:cond_2e
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
const/16 v1, 0x7d0
invoke-virtual {v0, v1, v4, v5, v6}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->a(ILjava/lang/Object;J)V
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-virtual {v0}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->btcmSetHiddenMode()Z
goto :goto_a
:sswitch_3d
invoke-static {}, Lcom/broadcom/bt/service/btcmservice/Wlcp;->onVehicleOn()V
const-string v0, "DriveAccMode::: ACC ON"
sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-static {v0, v1}, Lcom/broadcom/bt/service/btcmservice/E;->b(Ljava/lang/String;Landroid/content/Context;)V
invoke-virtual {p0}, Lcom/broadcom/bt/service/btcmservice/E;->dh()Z
move-result v0
if-nez v0, :cond_a
invoke-direct {p0, v2}, Lcom/broadcom/bt/service/btcmservice/E;->w(Z)V
invoke-static {v3}, Lcom/android/bluetooth/a;->f(Z)V
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-virtual {v0}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->btcmIsReady()Z
move-result v0
if-eqz v0, :cond_80
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-virtual {v0}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->btcmIsBusy()Z
move-result v0
if-eqz v0, :cond_76
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->hq:Lcom/broadcom/bt/service/btcmservice/a;
invoke-virtual {v0, v7}, Landroid/os/Handler;->removeMessages(I)V
new-instance v0, Landroid/os/Message;
invoke-direct {v0}, Landroid/os/Message;-><init>()V
iput v7, v0, Landroid/os/Message;->what:I
iput p1, v0, Landroid/os/Message;->arg1:I
sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->hq:Lcom/broadcom/bt/service/btcmservice/a;
const-wide/16 v2, 0x1388
invoke-virtual {v1, v0, v2, v3}, Landroid/os/Handler;->sendMessageDelayed(Landroid/os/Message;J)Z
goto :goto_a
:cond_76
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
const/16 v1, 0x44c
invoke-virtual {v0, v1, v4, v5, v6}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->a(ILjava/lang/Object;J)V
goto :goto_a
:cond_80
invoke-virtual {p0}, Lcom/broadcom/bt/service/btcmservice/E;->di()Z
move-result v0
if-ne v0, v2, :cond_a
invoke-direct {p0, v3}, Lcom/broadcom/bt/service/btcmservice/E;->x(Z)V
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-virtual {v0}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->ee()Z
move-result v0
if-nez v0, :cond_a
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-virtual {v0}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->dH()V
goto/16 :goto_a
:sswitch_98
invoke-static {}, Lcom/broadcom/bt/service/btcmservice/Wlcp;->onVehicleOn()V
invoke-static {}, Lcom/android/bluetooth/a;->w()Z
move-result v0
if-eqz v0, :cond_a
const-string v0, "DriveAccMode::: ADM"
sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-static {v0, v1}, Lcom/broadcom/bt/service/btcmservice/E;->b(Ljava/lang/String;Landroid/content/Context;)V
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "DriveAccMode::: MicomPower->getADSetupStatus : "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
iget-object v1, p0, Lcom/broadcom/bt/service/btcmservice/E;->mMicomPower:Lcom/hkmc/power/MicomPowerManager;
invoke-virtual {v1}, Lcom/hkmc/power/MicomPowerManager;->getADMSetupStatus()I
move-result v1
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-static {v0, v1}, Lcom/broadcom/bt/service/btcmservice/E;->b(Ljava/lang/String;Landroid/content/Context;)V
iget-object v0, p0, Lcom/broadcom/bt/service/btcmservice/E;->mMicomPower:Lcom/hkmc/power/MicomPowerManager;
invoke-virtual {v0}, Lcom/hkmc/power/MicomPowerManager;->getADMSetupStatus()I
move-result v0
if-ne v0, v2, :cond_a
invoke-direct {p0, v3}, Lcom/broadcom/bt/service/btcmservice/E;->w(Z)V
invoke-static {v2}, Lcom/android/bluetooth/a;->f(Z)V
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
sget-object v1, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
const/16 v1, 0x7d0
invoke-virtual {v0, v1, v4, v5, v6}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->a(ILjava/lang/Object;J)V
sget-object v0, Lcom/broadcom/bt/service/btcmservice/E;->an:Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;
invoke-virtual {v0}, Lcom/broadcom/bt/service/btcmservice/HfDeviceBTCMService;->btcmSetHiddenMode()Z
goto/16 :goto_a
nop
:sswitch_data_e2
.sparse-switch
0x0 -> :sswitch_3d
0x2 -> :sswitch_98
0x6 -> :sswitch_b
.end sparse-switch
.end method
