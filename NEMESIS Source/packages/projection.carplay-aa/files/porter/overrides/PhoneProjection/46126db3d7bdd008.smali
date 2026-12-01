# Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->g(Ljava/lang/String;Ljava/lang/String;)V (from ceev_can_250818)
.method public final g(Ljava/lang/String;Ljava/lang/String;)V
.registers 14
const/4 v4, 0x2
const/4 v10, 0x1
if-nez p1, :cond_7
if-nez p2, :cond_7
:cond_6
:goto_6
return-void
:cond_7
sget-object v0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "connectivityConnectAnotherDevice btAddress["
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
const-string v2, "], deviceSerial["
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
const-string v2, "]"
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v1
invoke-static {v0, v1}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->ea()I
move-result v0
invoke-static {p0, p1, p2, v0}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;I)Landroid/phoneprojection/WLDeviceInfo;
move-result-object v0
if-eqz v0, :cond_6
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->dV()Z
move-result v1
if-eqz v1, :cond_7c
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lQ:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLDType()I
move-result v2
invoke-virtual {v1, v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->bL(I)V
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lQ:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLDevName()Ljava/lang/String;
move-result-object v2
invoke-virtual {v1, v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->H(Ljava/lang/String;)V
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lQ:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLDevBtAddr()Ljava/lang/String;
move-result-object v2
invoke-virtual {v1, v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->F(Ljava/lang/String;)V
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lQ:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLDevSerialNum()Ljava/lang/String;
move-result-object v2
invoke-virtual {v1, v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->G(Ljava/lang/String;)V
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lQ:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLTransferType()I
move-result v0
invoke-virtual {v1, v0}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->bo(I)V
iget-object v0, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lP:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v0}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->hp()Ljava/lang/String;
move-result-object v0
if-eqz v0, :cond_nemcp
invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z
move-result v2
if-nez v2, :cond_nemcp
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lP:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v1}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->hq()Ljava/lang/String;
move-result-object v1
invoke-virtual {p0, v0, v1, v10}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Ljava/lang/String;Ljava/lang/String;I)V
goto :goto_6
:cond_nemcp
invoke-virtual {p0, p1, p2}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->f(Ljava/lang/String;Ljava/lang/String;)V
goto :goto_6
:cond_7c
if-nez p1, :cond_80
if-eqz p2, :cond_6
:cond_80
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->ea()I
move-result v0
invoke-static {p0, p1, p2, v0}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;I)Landroid/phoneprojection/WLDeviceInfo;
move-result-object v0
if-eqz v0, :cond_6
invoke-virtual {p0, p1, p2}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->j(Ljava/lang/String;Ljava/lang/String;)Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
move-result-object v2
if-eqz v2, :cond_17c
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v3, Ljava/lang/StringBuilder;
invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V
const-string v5, "checkConnectionDevice same device btAddress["
invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
const-string v5, "], usbSerial["
invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
invoke-virtual {v3, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
const-string v5, "], isReady["
invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
invoke-virtual {v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->jP()I
move-result v5
invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v3
const-string v5, "], trans["
invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
invoke-virtual {v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->iU()I
move-result v5
invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v3
const-string v5, "]"
invoke-virtual {v3, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v3
invoke-static {v1, v3}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLDType()I
move-result v3
invoke-virtual {v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->jP()I
move-result v1
if-ne v1, v10, :cond_13e
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLDInitPopup()Z
move-result v6
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLTransferType()I
move-result v5
invoke-virtual {v0}, Landroid/phoneprojection/WLDeviceInfo;->getWLDevName()Ljava/lang/String;
move-result-object v1
sget-object v7, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v8, Ljava/lang/StringBuilder;
invoke-direct {v8}, Ljava/lang/StringBuilder;-><init>()V
const-string v9, "checkConnectionDevice same device ppType["
invoke-virtual {v8, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v8
invoke-virtual {v8, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v8
const-string v9, "], isInitPopup["
invoke-virtual {v8, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v8
invoke-virtual {v8, v6}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v8
const-string v9, "]"
invoke-virtual {v8, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v8
invoke-virtual {v8}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v8
invoke-static {v7, v8}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
if-nez v6, :cond_127
if-ne v4, v3, :cond_11e
move-object v0, p0
move-object v2, p1
move-object v3, p2
invoke-static/range {v0 .. v5}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;II)V
goto/16 :goto_6
:cond_11e
move-object v0, p0
move-object v2, p1
move-object v3, p2
move v4, v10
invoke-static/range {v0 .. v5}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;II)V
goto/16 :goto_6
:cond_127
invoke-virtual {p0, v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Landroid/phoneprojection/WLDeviceInfo;)V
if-ne v4, v3, :cond_135
invoke-virtual {v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->iU()I
move-result v0
invoke-direct {p0, v4, p1, p2, v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->connectPP(ILjava/lang/String;Ljava/lang/String;I)V
goto/16 :goto_6
:cond_135
invoke-virtual {v2}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->iU()I
move-result v0
invoke-direct {p0, v10, p1, p2, v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->connectPP(ILjava/lang/String;Ljava/lang/String;I)V
goto/16 :goto_6
:cond_13e
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "checkConnectionDevice Not Ready btAddress["
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
const-string v3, "], isExistBTDevice(btAddress)["
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {p0, p1}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->j(Ljava/lang/String;)Z
move-result v3
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v2
const-string v3, "]"
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
invoke-virtual {p0, p1}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->j(Ljava/lang/String;)Z
move-result v1
if-eqz v1, :cond_6
invoke-virtual {p0, v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Landroid/phoneprojection/WLDeviceInfo;)V
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->ea()I
move-result v0
invoke-direct {p0, p1, v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Ljava/lang/String;I)V
goto/16 :goto_6
:cond_17c
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v2, "checkConnectionDevice mStatus == null"
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
invoke-virtual {p0, p1}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->j(Ljava/lang/String;)Z
move-result v1
if-eqz v1, :cond_6
invoke-virtual {p0, v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Landroid/phoneprojection/WLDeviceInfo;)V
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->ea()I
move-result v0
invoke-direct {p0, p1, v0}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Ljava/lang/String;I)V
goto/16 :goto_6
.end method
