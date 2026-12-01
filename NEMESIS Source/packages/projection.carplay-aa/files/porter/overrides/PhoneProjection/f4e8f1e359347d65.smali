# Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->a(Landroid/phoneprojection/WLDeviceInfo;IZ)V (from ceev_can_250818)
.method private a(Landroid/phoneprojection/WLDeviceInfo;IZ)V
.registers 18
if-nez p1, :cond_3
:cond_2
:goto_2
return-void
:cond_3
if-ltz p2, :cond_2
const/4 v1, 0x1
move/from16 v0, p2
if-gt v0, v1, :cond_2
invoke-virtual {p1}, Landroid/phoneprojection/WLDeviceInfo;->getWLDevName()Ljava/lang/String;
move-result-object v2
invoke-virtual {p1}, Landroid/phoneprojection/WLDeviceInfo;->getWLDevBtAddr()Ljava/lang/String;
move-result-object v3
invoke-virtual {p1}, Landroid/phoneprojection/WLDeviceInfo;->getWLDevSerialNum()Ljava/lang/String;
move-result-object v4
invoke-virtual {p1}, Landroid/phoneprojection/WLDeviceInfo;->getWLTransferType()I
move-result v6
invoke-virtual {p1}, Landroid/phoneprojection/WLDeviceInfo;->getWLDType()I
move-result v5
invoke-virtual {p1}, Landroid/phoneprojection/WLDeviceInfo;->getWLDInitPopup()Z
move-result v1
invoke-virtual {p1}, Landroid/phoneprojection/WLDeviceInfo;->getWLDAutoConnection()Z
move-result v7
invoke-virtual {p1}, Landroid/phoneprojection/WLDeviceInfo;->getWLDOnOff()Z
move-result v8
sget-object v9, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v10, Ljava/lang/StringBuilder;
invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V
const-string v11, "connectivityConnectPP nReady["
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
move/from16 v0, p2
invoke-virtual {v10, v0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v10
const-string v11, "], isFromBT["
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
move/from16 v0, p3
invoke-virtual {v10, v0}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v10
const-string v11, "], ["
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
invoke-virtual {v10, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
const-string v11, "], trans["
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
invoke-virtual {v10, v6}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v10
const-string v11, "]"
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
invoke-virtual {v10}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v10
invoke-static {v9, v10}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
sget-object v9, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v10, Ljava/lang/StringBuilder;
invoke-direct {v10}, Ljava/lang/StringBuilder;-><init>()V
const-string v11, "connectivityConnectPP ppType["
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
invoke-virtual {v10, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v10
const-string v11, "], Init["
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
invoke-virtual {v10, v1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v10
const-string v11, "], Auto["
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
invoke-virtual {v10, v7}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v10
const-string v11, "], OnOff["
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
invoke-virtual {v10, v8}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v10
const-string v11, "]"
invoke-virtual {v10, v11}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v10
invoke-virtual {v10}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v10
invoke-static {v9, v10}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
const/4 v9, -0x1
invoke-static {v9}, Lcom/daudio/app/phoneprojection/d;->ak(I)Z
move-result v9
if-nez v9, :cond_b9
const/4 v9, 0x2
if-ne v5, v9, :cond_b9
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v2, "connectivityConnectPP AA global value is disabled, so nothing works."
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->e(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_2
:cond_b9
if-nez v8, :cond_c4
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v2, "connectivityConnectPP device value is OFF, so nothing works."
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->e(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_2
:cond_c4
if-nez v6, :cond_166
const/4 v8, 0x1
move/from16 v0, p2
if-ne v0, v8, :cond_166
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->dV()Z
move-result v7
if-eqz v7, :cond_13a
sget-object v7, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v8, Ljava/lang/StringBuilder;
invoke-direct {v8}, Ljava/lang/StringBuilder;-><init>()V
const-string v9, "connectivityConnectPP isConnectivityActivated mInitPopup = "
invoke-virtual {v8, v9}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v8
invoke-virtual {v8, v1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v8
invoke-virtual {v8}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v8
invoke-static {v7, v8}, Lcom/daudio/app/phoneprojection/b/c;->e(Ljava/lang/String;Ljava/lang/String;)V
if-nez v1, :cond_f1
move-object v1, p0
invoke-static/range {v1 .. v6}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;II)V
goto/16 :goto_2
:cond_f1
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lP:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v1}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->hp()Ljava/lang/String;
move-result-object v1
if-eqz v1, :cond_105
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lP:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v1}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->hp()Ljava/lang/String;
move-result-object v1
invoke-virtual {v1, v3}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z
move-result v1
if-nez v1, :cond_119
:cond_105
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lP:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v1}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->hq()Ljava/lang/String;
move-result-object v1
if-eqz v1, :cond_122
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lP:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v1}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->hq()Ljava/lang/String;
move-result-object v1
invoke-virtual {v1, v4}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z
move-result v1
if-eqz v1, :cond_122
:cond_119
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v2, "connectivityConnectPP, same device is already connected. does not work"
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_2
:cond_122
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v7, "requestWLDeviceReadyStatusUpdate, another device is already connected."
invoke-static {v1, v7}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
iget-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lP:Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;
invoke-virtual {v1}, Lcom/daudio/app/phoneprojection/wireless/info/WPPDeviceStatusInfo;->getDeviceName()Ljava/lang/String;
move-result-object v12
move-object v7, p0
move-object v8, v3
move-object v9, v4
move v10, v5
move v11, v6
move-object v13, v2
invoke-static/range {v7 .. v13}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;IILjava/lang/String;Ljava/lang/String;)V
goto/16 :goto_2
:cond_13a
if-nez v1, :cond_15a
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v7, Ljava/lang/StringBuilder;
invoke-direct {v7}, Ljava/lang/StringBuilder;-><init>()V
const-string v8, "connectivityConnectPP Wired check show Init popup! ppType = "
invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v7
invoke-virtual {v7, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v7
invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v7
invoke-static {v1, v7}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
move-object v1, p0
invoke-static/range {v1 .. v6}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;II)V
goto/16 :goto_2
:cond_15a
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v2, "connectivityConnectPP Wired connection AA/CP"
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
invoke-direct {p0, v5, v3, v4, v6}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->connectPP(ILjava/lang/String;Ljava/lang/String;I)V
goto/16 :goto_2
:cond_166
sget-object v8, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
new-instance v9, Ljava/lang/StringBuilder;
invoke-direct {v9}, Ljava/lang/StringBuilder;-><init>()V
const-string v10, "connectivityConnectPP AUTO_CONNECTION = "
invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v9
invoke-virtual {v9, v7}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v9
const-string v10, ", isFromBT = "
invoke-virtual {v9, v10}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v9
move/from16 v0, p3
invoke-virtual {v9, v0}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;
move-result-object v9
invoke-virtual {v9}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v9
invoke-static {v8, v9}, Lcom/daudio/app/phoneprojection/b/c;->i(Ljava/lang/String;Ljava/lang/String;)V
if-eqz p3, :cond_nem_auto
const/4 v8, 0x0
sput-object v8, Lcom/daudio/app/phoneprojection/wireless/service/NemAa;->off:Ljava/lang/String;
goto :cond_nem_go
:cond_nem_auto
if-eqz v7, :cond_nem_go
invoke-static {v3}, Lcom/daudio/app/phoneprojection/wireless/service/NemAa;->held(Ljava/lang/String;)Z
move-result v8
if-nez v8, :cond_1dd
:cond_nem_go
if-nez v7, :cond_19a
if-nez p3, :cond_19a
iget-object v7, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lA:Ljava/lang/String;
if-eqz v7, :cond_1dd
iget-object v7, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lA:Ljava/lang/String;
invoke-virtual {v7, v3}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z
move-result v7
if-eqz v7, :cond_1dd
:cond_19a
invoke-static {}, Lcom/daudio/app/phoneprojection/d;->dV()Z
move-result v7
if-eqz v7, :cond_1ac
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v2, "connectivityConnectPP isConnectivityActivated Wireless, set auto connection from BT mAddNewDeviceFromBT to null"
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->e(Ljava/lang/String;Ljava/lang/String;)V
const/4 v1, 0x0
iput-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lA:Ljava/lang/String;
goto/16 :goto_2
:cond_1ac
if-nez v1, :cond_1bb
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v7, "connectivityConnectPP Wireless check show Init popup!"
invoke-static {v1, v7}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
move-object v1, p0
invoke-static/range {v1 .. v6}, Lcom/daudio/app/phoneprojection/wireless/a/f;->a(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;II)V
goto/16 :goto_2
:cond_1bb
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v2, "connectivityConnectPP Wireless connection AA/CP, set auto connection from BT mAddNewDeviceFromBT to null"
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
const/4 v1, 0x0
iput-object v1, p0, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->lA:Ljava/lang/String;
if-eqz v3, :cond_1cd
invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z
move-result v1
if-eqz v1, :cond_1d5
:cond_1cd
if-eqz v4, :cond_2
invoke-virtual {v4}, Ljava/lang/String;->isEmpty()Z
move-result v1
if-nez v1, :cond_2
:cond_1d5
invoke-virtual {p0, v3, v4}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->c(Ljava/lang/String;Ljava/lang/String;)V
invoke-direct {p0, v5, v3, v4, v6}, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->connectPP(ILjava/lang/String;Ljava/lang/String;I)V
goto/16 :goto_2
:cond_1dd
sget-object v1, Lcom/daudio/app/phoneprojection/wireless/service/WirelessPhoneProjectionService;->LOG_TAG:Ljava/lang/String;
const-string v2, "connectivityConnectPP already init popup show!! Not auto/last connection"
invoke-static {v1, v2}, Lcom/daudio/app/phoneprojection/b/c;->d(Ljava/lang/String;Ljava/lang/String;)V
goto/16 :goto_2
.end method
