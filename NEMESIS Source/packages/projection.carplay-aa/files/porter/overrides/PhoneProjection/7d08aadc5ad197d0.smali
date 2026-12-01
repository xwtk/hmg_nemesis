# Lcom/daudio/app/phoneprojection/wireless/service/h;->onReceive(Landroid/content/Context;Landroid/content/Intent;)V (from ceev_can_250818)
.method public final onReceive(Landroid/content/Context;Landroid/content/Intent;)V
.registers 15
const/4 v9, 0x2
const/4 v2, 0x0
const/4 v6, 0x1
const/4 v7, 0x0
if-nez p2, :cond_7
:cond_6
:goto_6
return-void
:cond_7
new-instance v3, Landroid/content/Intent;
invoke-direct {v3, p2}, Landroid/content/Intent;-><init>(Landroid/content/Intent;)V
new-instance v0, Landroid/content/ContextWrapper;
invoke-direct {v0, p1}, Landroid/content/ContextWrapper;-><init>(Landroid/content/Context;)V
invoke-virtual {v0}, Landroid/content/ContextWrapper;->getBaseContext()Landroid/content/Context;
move-result-object v0
invoke-virtual {v3}, Landroid/content/Intent;->getAction()Ljava/lang/String;
move-result-object v4
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v1
new-instance v5, Ljava/lang/StringBuilder;
invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V
const-string v8, "broadcast action = "
invoke-virtual {v5, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v5
invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v5
invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v5
invoke-static {v1, v5}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
const-string v1, "com.daudio.app.dipo.support_carplay"
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_4c
const-string v0, "name"
invoke-virtual {v3, v0}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
const-string v1, "address"
invoke-virtual {v3, v1}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v1
invoke-static {v0, v1}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->b(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;Ljava/lang/String;)Ljava/lang/String;
goto :goto_6
:cond_4c
sget-object v1, Lcom/daudio/app/phoneprojection/a/c;->vE:Ljava/util/List;
invoke-interface {v1, v9}, Ljava/util/List;->get(I)Ljava/lang/Object;
move-result-object v1
check-cast v1, Ljava/lang/String;
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-nez v1, :cond_68
sget-object v1, Lcom/daudio/app/phoneprojection/a/c;->vE:Ljava/util/List;
invoke-interface {v1, v6}, Ljava/util/List;->get(I)Ljava/lang/Object;
move-result-object v1
check-cast v1, Ljava/lang/String;
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_193
:cond_68
const-string v1, "initPopupDone"
invoke-virtual {v3, v1, v7}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z
move-result v10
const-string v1, "deviceSerial"
invoke-virtual {v3, v1}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v2
const-string v1, "deviceAddress"
invoke-virtual {v3, v1}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v1
const-string v5, "transferType"
const/4 v8, -0x1
invoke-virtual {v3, v5, v8}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I
move-result v11
sget-object v3, Lcom/daudio/app/phoneprojection/a/c;->vE:Ljava/util/List;
invoke-interface {v3, v9}, Ljava/util/List;->get(I)Ljava/lang/Object;
move-result-object v3
check-cast v3, Ljava/lang/String;
invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v3
if-eqz v3, :cond_b8
move v8, v9
:goto_90
if-eqz v10, :cond_c8
move v4, v6
:goto_93
const-string v3, "init_popup"
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->ea()I
move-result v5
invoke-static/range {v0 .. v5}, Lcom/daudio/app/phoneprojection/wireless/a/f;->b(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;II)V
if-eq v8, v9, :cond_a0
if-ne v8, v6, :cond_6
:cond_a0
if-eqz v10, :cond_15a
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->dV()Z
move-result v3
if-eqz v3, :cond_ca
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v3, "FIRST_CONNECTED Current Wireless Init Popup Use!, Connectivity Activated"
invoke-static {v0, v3}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v0, v1, v2}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->g(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_6
:cond_b8
sget-object v3, Lcom/daudio/app/phoneprojection/a/c;->vE:Ljava/util/List;
invoke-interface {v3, v6}, Ljava/util/List;->get(I)Ljava/lang/Object;
move-result-object v3
check-cast v3, Ljava/lang/String;
invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v3
if-eqz v3, :cond_334
move v8, v6
goto :goto_90
:cond_c8
move v4, v7
goto :goto_93
:cond_ca
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v3
const-string v4, "FIRST_CONNECTED Current Wireless Init Popup Use!, NOT Wireless AA/CP Activated"
invoke-static {v3, v4}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
if-ne v11, v6, :cond_146
const-string v3, "CONNECTIVITY"
invoke-static {v0, v3}, Lcom/daudio/app/phoneprojection/wireless/a/f;->b(Landroid/content/Context;Ljava/lang/String;)Z
move-result v3
if-eqz v3, :cond_12e
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->k(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;)Lcom/daudio/app/phoneprojection/c/b;
move-result-object v0
if-eqz v0, :cond_106
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->k(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;)Lcom/daudio/app/phoneprojection/c/b;
move-result-object v0
invoke-virtual {v0, v1}, Lcom/daudio/app/phoneprojection/c/b;->r(Ljava/lang/String;)Z
move-result v0
if-eqz v0, :cond_106
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v3, "Current Wireless Init Popup Use!, Wireless AA/CP Connect Start!!"
invoke-static {v0, v3}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v0, v1, v2}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->c(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0, v8, v1, v2, v11}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;ILjava/lang/String;Ljava/lang/String;I)V
goto/16 :goto_6
:cond_106
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v1, "Init popup show Device is not Bt connected!"
invoke-static {v0, v1}, Lcom/daudio/app/phoneprojection/b/c;->e(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v1}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->l(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;)Ljava/lang/String;
move-result-object v1
invoke-virtual {v0, v1}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->j(Ljava/lang/String;)Z
move-result v0
if-eqz v0, :cond_6
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v1}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->l(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;)Ljava/lang/String;
move-result-object v1
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->ea()I
move-result v2
invoke-static {v0, v1, v2}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;Ljava/lang/String;I)V
goto/16 :goto_6
:cond_12e
const-string v2, "HOTSPOT"
invoke-static {v0, v2}, Lcom/daudio/app/phoneprojection/wireless/a/f;->b(Landroid/content/Context;Ljava/lang/String;)Z
move-result v0
if-eqz v0, :cond_6
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v2, "BGKim_TEST Init popup"
invoke-static {v0, v2}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v0, v8, v1, v6, v7}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(ILjava/lang/String;ZZ)V
goto/16 :goto_6
:cond_146
if-nez v11, :cond_14f
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0, v8, v1, v2, v11}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;ILjava/lang/String;Ljava/lang/String;I)V
goto/16 :goto_6
:cond_14f
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v1, "Current init transfer type!"
invoke-static {v0, v1}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_6
:cond_15a
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v1, "onWPPDeviceUpdateList() mWPPDeviceListener"
invoke-static {v0, v1}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->f(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;)Ljava/util/List;
move-result-object v1
monitor-enter v1
:try_start_16a
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->f(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;)Ljava/util/List;
move-result-object v0
invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;
move-result-object v2
:goto_174
invoke-interface {v2}, Ljava/util/Iterator;->hasNext()Z
move-result v0
if-eqz v0, :cond_187
invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;
move-result-object v0
check-cast v0, Lcom/daudio/app/phoneprojection/wireless/b/b;
invoke-interface {v0}, Lcom/daudio/app/phoneprojection/wireless/b/b;->iZ()V
goto :goto_174
:catchall_184
move-exception v0
monitor-exit v1
:try_end_186
.catchall {:try_start_16a .. :try_end_186} :catchall_184
throw v0
:cond_187
:try_start_187
monitor-exit v1
:try_end_188
.catchall {:try_start_187 .. :try_end_188} :catchall_184
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v1, "Current Wireless Init Popup Not Use!, Nothing to do..."
invoke-static {v0, v1}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_6
:cond_193
const-string v1, "com.daudio.app.PhoneProjection.Wireless.SEND_CONNECTION_PHONEPROJECTION"
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_209
const-string v1, "deviceAddress"
invoke-virtual {p2, v1}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v1
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->ea()I
move-result v3
invoke-static {v0, v1, v2, v3}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;I)Landroid/phoneprojection/WLDeviceInfo;
move-result-object v3
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v4
new-instance v5, Ljava/lang/StringBuilder;
invoke-direct {v5}, Ljava/lang/StringBuilder;-><init>()V
const-string v7, "ACTION_WIRELESS_SEND_CONNECTION_PHONEPROJECTION btAddress["
invoke-virtual {v5, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v5
invoke-virtual {v5, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v5
const-string v7, "]"
invoke-virtual {v5, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v5
invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v5
invoke-static {v4, v5}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
invoke-virtual {v3}, Landroid/phoneprojection/WLDeviceInfo;->getWLDType()I
move-result v7
invoke-virtual {v3}, Landroid/phoneprojection/WLDeviceInfo;->getWLDOnOff()Z
move-result v4
invoke-virtual {v3}, Landroid/phoneprojection/WLDeviceInfo;->getWLDevUserType()I
move-result v5
if-nez v4, :cond_1dd
const-string v3, "on_off"
move v4, v6
invoke-static/range {v0 .. v5}, Lcom/daudio/app/phoneprojection/wireless/a/f;->b(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;II)V
:cond_1dd
const-string v3, "CONNECTIVITY"
invoke-static {v0, v3}, Lcom/daudio/app/phoneprojection/wireless/a/f;->b(Landroid/content/Context;Ljava/lang/String;)Z
move-result v3
if-eqz v3, :cond_1f1
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v0, v1, v2}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->c(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v0, v1, v2}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->g(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_6
:cond_1f1
const-string v2, "HOTSPOT"
invoke-static {v0, v2}, Lcom/daudio/app/phoneprojection/wireless/a/f;->b(Landroid/content/Context;Ljava/lang/String;)Z
move-result v0
if-eqz v0, :cond_6
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v2, "ACTION_WIRELESS_SEND_CONNECTION_PHONEPROJECTION All Menu"
invoke-static {v0, v2}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v0, v7, v1, v6, v6}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(ILjava/lang/String;ZZ)V
goto/16 :goto_6
:cond_209
const-string v1, "android.bluetooth.device.action.START_SPP_CONNECT_FOR_CONNECTIVITY"
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_227
const-string v0, "ADDRESS"
invoke-virtual {p2, v0}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v0
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v1, v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;Ljava/lang/String;)Ljava/lang/String;
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v1, "ACTION_WIRELESS_RECEIVER_AUTO_CONNECTION_FROM_BT"
invoke-static {v0, v1}, Lcom/daudio/app/phoneprojection/b/c;->e(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_6
:cond_227
const-string v1, "com.daudio.app.PhoneProjection.Wireless.CHANGE_USB_PP_YES"
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_26a
const-string v0, "done"
invoke-virtual {p2, v0, v7}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z
move-result v0
sget-boolean v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->nemAsk:Z
if-eqz v1, :cond_nemn
const/4 v1, 0x0
sput-boolean v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->nemAsk:Z
if-eqz v0, :cond_nemno
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->nemDropAa()V
new-instance v1, Landroid/content/Intent;
const-string v2, "com.nemesis.carplay.GO"
invoke-direct {v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
iget-object v2, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v2, v1}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_6
:cond_nemno
new-instance v1, Landroid/content/Intent;
const-string v2, "com.daudio.app.dipo.DISCONNECT_CARPLAY"
invoke-direct {v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
iget-object v2, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v2, v1}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_6
:cond_nemn
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v1
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "ACTION_WIRELESS_CHANGE_USB_PP_YES isClose["
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v2
const-string v3, "]"
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
if-eqz v0, :cond_6
const-string v0, "deviceAddress"
invoke-virtual {p2, v0}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v0
const-string v1, "deviceSerial"
invoke-virtual {p2, v1}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v1
iget-object v2, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v2, v0, v1}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->g(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_6
:cond_26a
const-string v1, "com.daudio.app.PhoneProjection.Wireless.connection_timeout"
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_2d5
const-string v0, "ADDRESS"
invoke-virtual {p2, v0}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v1
const-string v0, "ppType"
invoke-virtual {p2, v0, v7}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I
move-result v2
const-string v0, "ppTryCount"
invoke-virtual {p2, v0, v7}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I
move-result v3
const-string v0, "ppRetryMax"
invoke-virtual {p2, v0, v7}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z
move-result v4
const-string v0, "reason"
invoke-virtual {p2, v0, v7}, Landroid/content/Intent;->getIntExtra(Ljava/lang/String;I)I
move-result v5
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
new-instance v6, Ljava/lang/StringBuilder;
invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V
const-string v7, "ACTION_WIRELESS_CONNECTION_TIMEOUT btAddress["
invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v6
invoke-virtual {v6, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v6
const-string v7, "], ppType["
invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v6
invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v6
const-string v7, "], tryCount["
invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v6
invoke-virtual {v6, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v6
const-string v7, "], timeoutReason["
invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v6
invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v6
const-string v7, "]"
invoke-virtual {v6, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v6
invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v6
invoke-static {v0, v6}, Lcom/daudio/app/phoneprojection/b/c;->e(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static/range {v0 .. v5}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;Ljava/lang/String;IIZI)V
goto/16 :goto_6
:cond_2d5
const-string v1, "com.daudio.app.PhoneProjection.Wireless.INIT_DEVICE_INFO"
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_2f2
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v0
const-string v1, "ACTION_WIRELESS_INIT_DEVICE_INFO"
invoke-static {v0, v1}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->h(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->i(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;)V
goto/16 :goto_6
:cond_2f2
const-string v1, "com.daudio.app.PhoneProjection.Wireless.ACTION_WIRELESS_HOTSPOT_CONTINUES_POPUP_YES"
invoke-virtual {v1, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_6
invoke-static {}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->du()Ljava/lang/String;
move-result-object v1
const-string v3, "ACTION_WIRELESS_HOTSPOT_CONTINUES_POPUP_YES"
invoke-static {v1, v3}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
const-string v1, "done"
invoke-virtual {p2, v1, v7}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z
move-result v1
const-string v3, "deviceAddress"
invoke-virtual {p2, v3}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
move-result-object v3
const-string v4, "connectPP"
invoke-virtual {p2, v4, v7}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z
move-result v4
const-string v5, "connectionPopup"
invoke-virtual {p2, v5, v7}, Landroid/content/Intent;->getBooleanExtra(Ljava/lang/String;Z)Z
move-result v5
if-eqz v1, :cond_6
invoke-static {v0}, Lcom/daudio/app/phoneprojection/wireless/a/f;->l(Landroid/content/Context;)V
invoke-static {v0}, Lcom/daudio/app/phoneprojection/wireless/a/f;->k(Landroid/content/Context;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v0, v3, v4, v5}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->b(Ljava/lang/String;ZZ)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-static {v0, v3}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->c(Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;Ljava/lang/String;)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/h;->cY:Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;
invoke-virtual {v0, v3, v2}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->c(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_6
:cond_334
move v8, v7
goto/16 :goto_90
.end method
