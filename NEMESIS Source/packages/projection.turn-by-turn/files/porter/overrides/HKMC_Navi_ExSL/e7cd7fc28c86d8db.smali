# Lcom/mnsoft/navi/NativeCall;->postMessage(IIILjava/lang/String;)V (from dl3_kor)
# ref patch:
# --- 
# +++ 
# @@ -466,4 +466,6 @@
#  goto :goto_354
#  :sswitch_35b
# +const/4 v2, 0x1
# +sput-boolean v2, Lcom/mnsoft/navi/b/i;->sOwnRoute:Z
#  invoke-static {v0}, Lcom/mnsoft/navi/b/i;->s(Z)V
#  invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
# @@ -553,4 +555,6 @@
#  goto :goto_3d3
#  :cond_3fe
# +const/4 v2, 0x0
# +sput-boolean v2, Lcom/mnsoft/navi/b/i;->sOwnRoute:Z
#  new-instance v2, Landroid/content/Intent;
#  const-string v3, "com.mnsoft.navi.action.Route_Guide_Status"
.method public static postMessage(IIILjava/lang/String;)V
.registers 10
const/16 v3, 0x64
const/4 v4, 0x2
const/4 v5, 0x6
const/4 v0, 0x0
const/4 v1, 0x1
invoke-static {}, Lcom/mnsoft/navi/b/i;->dg()Z
move-result v2
if-eqz v2, :cond_12
const-string v0, "[postMessage] System Shutdown soon. Ignore this call"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:cond_11
:goto_11
:sswitch_11
return-void
:cond_12
sparse-switch p0, :sswitch_data_ea2
int-to-double v1, p1
int-to-double v3, p2
move v0, p0
move-object v5, p3
invoke-static/range {v0 .. v5}, Lcom/mnsoft/navi/b/k;->a(IDDLjava/lang/String;)V
goto :goto_11
:sswitch_1d
const-string v0, "EVS : send evsVersion to VR"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-eqz p3, :cond_54
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "EVS : evsVersion = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "android.intent.action.VIT_RES_EVSVER"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "evsVer"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "EVS : android.intent.action.VIT_RES_VR_EVSVERSION sent."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto :goto_11
:cond_54
const-string v0, "EVS : evsVersion is null."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto :goto_11
:sswitch_5a
const-string v0, "send rspVersion to VR"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-eqz p3, :cond_91
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "rspVersion : "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "android.intent.action.VIT_RES_RSPVER"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "rspVer"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "android.intent.action.VIT_RES_RSPVER sent."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto :goto_11
:cond_91
const-string v0, "rspVersion is null."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_98
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "ICP_SEARCH_DB_COUNT = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.ACTION_ICP_SEARCH_RESPONSE"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "com.hkmc.navi.EXTRA_COUNT"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "com.hkmc.intent.action.ACTION_ICP_SEARCH_RESPONSE sent."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_c9
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "VIT_REQ_NEW_MENU_STATUS ("
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
const-string v3, "), ("
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
const-string v3, ")"
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-nez p1, :cond_fa
if-nez p2, :cond_f8
:goto_f3
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aB(Z)V
goto/16 :goto_11
:cond_f8
move v0, v1
goto :goto_f3
:cond_fa
if-ne p1, v1, :cond_105
if-nez p2, :cond_103
:goto_fe
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aE(Z)V
goto/16 :goto_11
:cond_103
move v0, v1
goto :goto_fe
:cond_105
if-ne p1, v4, :cond_110
if-nez p2, :cond_10e
:goto_109
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aF(Z)V
goto/16 :goto_11
:cond_10e
move v0, v1
goto :goto_109
:cond_110
const/4 v2, 0x3
if-ne p1, v2, :cond_11
if-nez p2, :cond_11a
:goto_115
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aG(Z)V
goto/16 :goto_11
:cond_11a
move v0, v1
goto :goto_115
:sswitch_11c
const-string v0, "postMessage(VIT_NATIVE_RENDER_READY_MAIN) - requestDraw MAIN ready !!!!!"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/b/i;->cY()Z
move-result v0
if-eqz v0, :cond_13f
const-string v0, "postMessage(VIT_NATIVE_RENDER_READY_MAIN) It\'s ECO 3.0 - remove progressbar immidiately !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:try_start_12c
new-instance v0, Landroid/os/Message;
invoke-direct {v0}, Landroid/os/Message;-><init>()V
const/4 v2, 0x2
iput v2, v0, Landroid/os/Message;->what:I
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v2
invoke-virtual {v2, v0}, Landroid/os/Handler;->sendMessageAtFrontOfQueue(Landroid/os/Message;)Z
const/4 v0, 0x1
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aT(Z)V
:try_end_13f
.catch Ljava/lang/Exception; {:try_start_12c .. :try_end_13f} :catch_144
:cond_13f
:goto_13f
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aS(Z)V
goto/16 :goto_11
:catch_144
move-exception v0
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "postMessage(VIT_NATIVE_RENDER_READY_MAIN) exception = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto :goto_13f
:sswitch_15c
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ap(Z)V
goto/16 :goto_11
:sswitch_161
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->ap(Z)V
goto/16 :goto_11
:sswitch_166
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "postMessage type "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " wParam "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " lParam "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
const/16 v0, 0x138
if-ne p0, v0, :cond_197
invoke-static {p1}, Lcom/mnsoft/navi/b/i;->aa(I)V
:cond_197
invoke-static {p0, p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendVRMessage(III)V
goto/16 :goto_11
:sswitch_19c
const-string v2, "waypoint pass status"
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "cancel route status = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v2, Landroid/content/Intent;
const-string v3, "com.mnsoft.navi.waypointpass.cancelroute.status"
invoke-direct {v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v3, "status"
if-ne p1, v1, :cond_1d4
:goto_1c2
invoke-virtual {v2, v3, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Z)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
const-string v0, "com.mnsoft.navi.waypointpass.cancelroute.status sent."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:cond_1d4
move v1, v0
goto :goto_1c2
:sswitch_1d6
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "postMessage type "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " wParam "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " lParam "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1, p2}, Lcom/mnsoft/navi/message/c;->b(Landroid/content/Context;II)V
goto/16 :goto_11
:sswitch_209
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "postMessage type "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " wParam "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " lParam "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-eqz p3, :cond_250
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "VIT_RESPONSE_ADDRESS_SEARCH_NA Range : "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:goto_24b
invoke-static {p0, p1, p3}, Lcom/mnsoft/navi/NativeCall;->sendVRMessageSub(IILjava/lang/String;)V
goto/16 :goto_11
:cond_250
const-string v0, "VIT_RESPONSE_ADDRESS_SEARCH_NA Range is null"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto :goto_24b
:sswitch_256
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "postMessage type = VIT_VR_RES_W3W_DEMO, wParam = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
const-string v0, "0"
invoke-static {p0, p1, v0}, Lcom/mnsoft/navi/NativeCall;->sendVRMessageSub(IILjava/lang/String;)V
goto/16 :goto_11
:sswitch_273
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "postMessage type = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " wParam = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p0, p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendVRMessage(III)V
goto/16 :goto_11
:sswitch_298
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v0
const/16 v1, 0x74
if-ne v0, v1, :cond_2a9
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->a(Landroid/content/Context;I)V
goto/16 :goto_11
:cond_2a9
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1, p2}, Lcom/mnsoft/navi/message/c;->a(Landroid/content/Context;II)V
goto/16 :goto_11
:sswitch_2b2
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1, p3}, Lcom/mnsoft/navi/message/c;->b(Landroid/content/Context;ILjava/lang/String;)V
goto/16 :goto_11
:sswitch_2bb
:try_start_2bb
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1, p3}, Lcom/mnsoft/navi/message/c;->a(Landroid/content/Context;ILjava/lang/String;)V
:try_end_2c2
.catch Ljava/lang/Exception; {:try_start_2bb .. :try_end_2c2} :catch_2c4
goto/16 :goto_11
:catch_2c4
move-exception v0
invoke-virtual {v0}, Ljava/lang/Exception;->printStackTrace()V
goto/16 :goto_11
:sswitch_2ca
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->c(Landroid/content/Context;I)V
goto/16 :goto_11
:sswitch_2d3
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->b(Landroid/content/Context;I)V
goto/16 :goto_11
:sswitch_2dc
invoke-static {p1, p2}, Lcom/mnsoft/navi/b/i;->l(II)V
goto/16 :goto_11
:sswitch_2e1
invoke-static {p1, p2}, Lcom/mnsoft/navi/b/i;->m(II)V
goto/16 :goto_11
:sswitch_2e6
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/message/c;->g(Landroid/content/Context;)V
goto/16 :goto_11
:sswitch_2ef
const/4 v2, 0x1
sput-boolean v2, Lcom/mnsoft/navi/b/i;->sOwnRoute:Z
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->s(Z)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v2
if-eqz v2, :cond_30e
invoke-static {}, Landroid/os/Message;->obtain()Landroid/os/Message;
move-result-object v2
iput v5, v2, Landroid/os/Message;->what:I
iput v0, v2, Landroid/os/Message;->arg1:I
iput v4, v2, Landroid/os/Message;->arg2:I
const-string v3, "VIT_START_ROUTE_SEARCH - set NAVI_ROUTE_STATUS_SEARCHING (2)"
invoke-static {v3}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v3
invoke-virtual {v3, v2}, Lcom/mnsoft/navi/m;->sendMessage(Landroid/os/Message;)Z
:cond_30e
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v2
if-ne p1, v1, :cond_319
:goto_314
invoke-static {v2, v1}, Lcom/mnsoft/navi/message/c;->a(Landroid/content/Context;Z)V
goto/16 :goto_11
:cond_319
move v1, v0
goto :goto_314
:sswitch_31b
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->s(Z)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v2
if-eqz v2, :cond_33a
invoke-static {}, Landroid/os/Message;->obtain()Landroid/os/Message;
move-result-object v2
iput v5, v2, Landroid/os/Message;->what:I
iput v0, v2, Landroid/os/Message;->arg1:I
iput v1, v2, Landroid/os/Message;->arg2:I
const-string v0, "VIT_END_ROUTESEARCH - set NAVI_ROUTE_STATUS_EXIST(1)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v0
invoke-virtual {v0, v2}, Lcom/mnsoft/navi/m;->sendMessage(Landroid/os/Message;)Z
:cond_33a
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/message/c;->e(Landroid/content/Context;)V
goto/16 :goto_11
:sswitch_343
new-instance v2, Landroid/content/Intent;
const-string v3, "com.mnsoft.navi.action.Route_Guide_Status"
invoke-direct {v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v3, "ROUTE_GUIDE_STATE"
const/4 v4, 0x3
invoke-virtual {v2, v3, v4}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v2
const-string v3, "IS_BOOT"
invoke-static {}, Lcom/mnsoft/navi/b/i;->dD()Z
move-result v4
if-ne v4, v1, :cond_36b
:goto_359
invoke-virtual {v2, v3, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
const-string v0, "VIT_SELECT_ROUTE_EXIST-Native Route Select."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:cond_36b
move v1, v0
goto :goto_359
:sswitch_36d
if-ne p1, v1, :cond_3be
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v2
if-eq v2, v3, :cond_37d
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ad(Z)V
const-string v2, "Forcing set Navi Sound on"
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:cond_37d
new-instance v2, Landroid/content/Intent;
const-string v3, "com.mnsoft.navi.action.Route_Guide_Status"
invoke-direct {v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v3, "ROUTE_GUIDE_STATE"
invoke-virtual {v2, v3, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v3
const-string v4, "IS_BOOT"
invoke-static {}, Lcom/mnsoft/navi/b/i;->dD()Z
move-result v2
if-ne v2, v1, :cond_3bc
move v2, v1
:goto_393
invoke-virtual {v3, v4, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v2
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v3
invoke-virtual {v3, v2}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v2
if-eqz v2, :cond_11
invoke-static {}, Landroid/os/Message;->obtain()Landroid/os/Message;
move-result-object v2
iput v5, v2, Landroid/os/Message;->what:I
iput v0, v2, Landroid/os/Message;->arg1:I
iput v1, v2, Landroid/os/Message;->arg2:I
const-string v0, "VIT_ROUTE_EXIST_STATE - set NAVI_ROUTE_STATUS_EXIST(1)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v0
invoke-virtual {v0, v2}, Lcom/mnsoft/navi/m;->sendMessage(Landroid/os/Message;)Z
goto/16 :goto_11
:cond_3bc
move v2, v0
goto :goto_393
:cond_3be
const/4 v2, 0x0
sput-boolean v2, Lcom/mnsoft/navi/b/i;->sOwnRoute:Z
new-instance v2, Landroid/content/Intent;
const-string v3, "com.mnsoft.navi.action.Route_Guide_Status"
invoke-direct {v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v3, "ROUTE_GUIDE_STATE"
invoke-virtual {v2, v3, v0}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v2
const-string v3, "IS_BOOT"
invoke-static {}, Lcom/mnsoft/navi/b/i;->dD()Z
move-result v4
if-ne v4, v1, :cond_3fc
:goto_3d3
invoke-virtual {v2, v3, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v1
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v2
invoke-virtual {v2, v1}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v1
if-eqz v1, :cond_11
invoke-static {}, Landroid/os/Message;->obtain()Landroid/os/Message;
move-result-object v1
iput v5, v1, Landroid/os/Message;->what:I
iput v0, v1, Landroid/os/Message;->arg1:I
iput v0, v1, Landroid/os/Message;->arg2:I
const-string v0, "VIT_ROUTE_EXIST_STATE - set NAVI_ROUTE_STATUS_NONE(0)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v0
invoke-virtual {v0, v1}, Lcom/mnsoft/navi/m;->sendMessage(Landroid/os/Message;)Z
goto/16 :goto_11
:cond_3fc
move v1, v0
goto :goto_3d3
:sswitch_3fe
invoke-static {p1}, Lcom/mnsoft/navi/b/i;->ac(I)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->h(Landroid/content/Context;I)V
goto/16 :goto_11
:sswitch_40a
const-string v0, "VIT_Noti_SimulStatus"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1}, Lcom/mnsoft/navi/NativeCall;->sendStatus(I)V
goto/16 :goto_11
:sswitch_414
const-string v0, "VIT_Noti_CarInfo"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendRevSpeed(II)V
goto/16 :goto_11
:sswitch_41e
const-string v0, "VIT_Noti_TpegTmc"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendTpegTmcValid(II)V
goto/16 :goto_11
:sswitch_428
const-string v0, "VIT_Noti_Set_Info"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_42f
const-string v0, "VIT_Noti_GPS_Sense"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendGpsSense(II)V
goto/16 :goto_11
:sswitch_439
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "GPS_CONNECT - value = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1}, Lcom/mnsoft/navi/b/i;->ap(I)V
goto/16 :goto_11
:sswitch_454
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "AutoFactoryTest : Gyro Result - "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
const-string v3, " accelometer Result - "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_488
move v2, v1
:goto_477
if-ne p2, v1, :cond_48a
:goto_479
invoke-static {}, Lcom/mnsoft/navi/ab;->gX()Lcom/hkmc/factory/FactoryManager;
move-result-object v0
if-eqz v0, :cond_11
invoke-static {}, Lcom/mnsoft/navi/ab;->gX()Lcom/hkmc/factory/FactoryManager;
move-result-object v0
invoke-virtual {v0, v2, v1}, Lcom/hkmc/factory/FactoryManager;->responseNaviGyroResult(ZZ)V
goto/16 :goto_11
:cond_488
move v2, v0
goto :goto_477
:cond_48a
move v1, v0
goto :goto_479
:sswitch_48c
invoke-static {}, Lcom/mnsoft/navi/ab;->gX()Lcom/hkmc/factory/FactoryManager;
move-result-object v0
if-eqz v0, :cond_499
invoke-static {}, Lcom/mnsoft/navi/ab;->gX()Lcom/hkmc/factory/FactoryManager;
move-result-object v0
invoke-virtual {v0, p1}, Lcom/hkmc/factory/FactoryManager;->responseNaviVoice(I)V
:cond_499
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "AutoFactory TTS response value = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_4b1
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->f(Landroid/content/Context;I)V
goto/16 :goto_11
:sswitch_4ba
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->i(Landroid/content/Context;I)V
goto/16 :goto_11
:sswitch_4c3
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "MAX ZOOM STATE = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_4e0
:goto_4db
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->v(Z)V
goto/16 :goto_11
:cond_4e0
move v1, v0
goto :goto_4db
:sswitch_4e2
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "MIN ZOOM STATE = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_4ff
:goto_4fa
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->w(Z)V
goto/16 :goto_11
:cond_4ff
move v1, v0
goto :goto_4fa
:sswitch_501
const-string v0, "Native->system(tmu) Destination Shared"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.LAUNCH_APPLICATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "global.mode"
const/16 v2, 0xd9
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_51d
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Native->system(tmu) Destination Shared2. URL = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v0
if-ne v0, v3, :cond_55f
const-string v0, "LSC"
invoke-static {v0}, Lcom/mnsoft/navi/b/b/m;->ai(Ljava/lang/String;)Z
move-result v0
if-eqz v0, :cond_11
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.LAUNCH_APPLICATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "global.mode"
const/16 v2, 0xd9
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
if-eqz p3, :cond_556
const-string v1, "com.hkmc.telematics.gis.extra.SERVICE_URI"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
:cond_556
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:cond_55f
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.LAUNCH_APPLICATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "global.mode"
const/16 v2, 0xd9
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
if-eqz p3, :cond_574
const-string v1, "com.hkmc.telematics.gis.extra.SERVICE_URI"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
:cond_574
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_57d
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "Native->system(tmu) Destination State = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v2, Landroid/content/Intent;
const-string v3, "com.mnsoft.navi.action.Route_Guide_NewStatus"
invoke-direct {v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v3, "ROUTE_GUIDE_NewSTATE"
invoke-virtual {v2, v3, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v3
invoke-virtual {v3, v2}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getStepOfSpecJNI()I
move-result v2
const/4 v3, 0x4
if-lt v2, v3, :cond_11
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "Native->system(tmu) Destination Set = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v2, Landroid/content/Intent;
const-string v3, "com.mnsoft.navi.action.Route_Guide_Set"
invoke-direct {v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
if-ne p1, v1, :cond_5da
const-string v1, "ROUTE_GUIDE_SET"
invoke-virtual {v2, v1, v0}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
:goto_5d1
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-virtual {v0, v2}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:cond_5da
const-string v0, "ROUTE_GUIDE_SET"
invoke-virtual {v2, v0, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
goto :goto_5d1
:sswitch_5e0
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Native->system(tmu) LS3 Request Settings Screen Move ID = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " / info = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.REQUEST_LS3_SETTINGS_SCREEN"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "registpoint"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
const-string v1, "info"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_61a
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "Native->system Move to UPF_SETTING_SCREEN Go wParam = "
invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-nez p1, :cond_642
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.systemui.avnstatusbar.PROFILE_CLICKED"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:cond_642
if-ne p1, v1, :cond_11
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v0
if-ne v0, v3, :cond_687
invoke-static {}, Lcom/mnsoft/navi/b/i;->getStepOfSpecValue()I
move-result v0
const/16 v1, 0x2d
if-lt v0, v1, :cond_687
:try_start_652
const-string v0, "send start START_CCS_LINK_ACCOUNT intent"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
invoke-direct {v0}, Landroid/content/Intent;-><init>()V
const-string v1, "com.hkmc.system.app.userprofile.intent.action.START_CCS_LINK_ACCOUNT"
invoke-virtual {v0, v1}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
:try_end_668
.catch Ljava/lang/Exception; {:try_start_652 .. :try_end_668} :catch_66a
goto/16 :goto_11
:catch_66a
move-exception v0
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "START_CCS_LINK_ACCOUNT Exception : "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;
move-result-object v0
invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->x(Ljava/lang/String;)V
goto/16 :goto_11
:cond_687
:try_start_687
new-instance v0, Landroid/content/Intent;
invoke-direct {v0}, Landroid/content/Intent;-><init>()V
const-string v1, "com.hkmc.telematics.apps.Vrm.main"
const-string v2, "com.hkmc.telematics.apps.Vrm.userprofile.ui.LinkProfileActivity"
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->setClassName(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
const/high16 v1, 0x30000000
invoke-virtual {v0, v1}, Landroid/content/Intent;->setFlags(I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V
:try_end_69f
.catch Ljava/lang/Exception; {:try_start_687 .. :try_end_69f} :catch_6a1
goto/16 :goto_11
:catch_6a1
move-exception v0
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "LinkProfileActivity startActivity occurs Exception : "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;
move-result-object v0
invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->x(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_6be
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getStepOfSpecJNI()I
move-result v0
const/4 v1, 0x4
if-lt v0, v1, :cond_73b
const-string v0, "/view/usermanual"
invoke-virtual {p3, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v0
if-nez v0, :cond_73b
const-string v0, "/view/payment/parking"
invoke-virtual {p3, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v0
if-nez v0, :cond_73b
const-string v0, "/view/purchaseHistory"
invoke-virtual {p3, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v0
if-nez v0, :cond_73b
const-string v0, "/view/payment"
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "Native->system(tmu) Move to TMU_GCAR_PAY Gas/Electric Staion Screen Go URI = "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
const-string v2, " requestType = "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v1
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "Native->system(tmu) Move to TMU_GCAR_PAY Gas/Electric Staion Screen Go evChargingSpeedAll = "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v1
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v1, Landroid/content/Intent;
const-string v2, "com.hkmc.intent.action.LAUNCH_APPLICATION"
invoke-direct {v1, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v2, "global.mode"
const/16 v3, 0xde
invoke-virtual {v1, v2, v3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
const-string v2, "com.hkmc.telematics.gis.extra.SERVICE_URI"
invoke-virtual {v1, v2, v0}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
const-string v0, "com.hkmc.telematics.gis.extra.requestType"
invoke-virtual {v1, v0, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
const-string v0, "com.hkmc.telematics.gis.extra.evChargingSpeed"
invoke-virtual {v1, v0, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-virtual {v0, v1}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:cond_73b
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Native->system(tmu) Move to TMU_GCAR_PAY GasStaion Screen Go URI = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.LAUNCH_APPLICATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "global.mode"
const/16 v2, 0xde
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
const-string v1, "com.hkmc.telematics.gis.extra.SERVICE_URI"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_76d
invoke-static {}, Lcom/mnsoft/navi/b/i;->dx()Z
move-result v0
if-nez v0, :cond_11
const-string v0, "Navi -> Req Split Scr Show!"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.intent.action.SPLIT_SCREEN_SHOW"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "class_name"
const-string v2, "com.mnsoft.navi.NaviApp"
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_790
const-string v0, "Navi -> Req Split Scr Hide!"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.intent.action.SPLIT_SCREEN_HIDE"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_7a5
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "requested to show VR Screen -> "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "android.intent.action.VIT_REQ_VOICE_RECOGNITION_START"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "LOCAL_SCREEN"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_7d1
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Native->system Navi Export State = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.action.NaviUsbExportState"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "state"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_7fc
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "MultiTouch spec status = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_819
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->at(Z)V
goto/16 :goto_11
:cond_819
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->at(Z)V
goto/16 :goto_11
:sswitch_81e
const-string v0, "Native->system(tmu) SEND_TO_CAR_POILIST GO"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.LAUNCH_APPLICATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "global.mode"
const/16 v2, 0xc6
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_83a
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Native->system(mymenu) OEM Navi Route Start/End = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.action.RouteSearchState"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "state"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_865
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "VIT_NOTI_EV_DIST_VIEW_IN_OUT = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_885
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->av(Z)V
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ai(Z)V
goto/16 :goto_11
:cond_885
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->av(Z)V
goto/16 :goto_11
:sswitch_88a
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "VIT_NOTI_TPEG_CAPITAL_LOCAL_STATE = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.android.trafficinformationservice.action.SET_LOCATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "com.android.trafficinformationservice.extra.REGION_CODE"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_8b5
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "VIT_NOTI_NAVIMENU_IN_OUT = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_8d2
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ax(Z)V
goto/16 :goto_11
:cond_8d2
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->ax(Z)V
goto/16 :goto_11
:sswitch_8d7
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "VIT_NOTI_STATUSBAR_MENU_BTN_STATE = "
invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-nez v0, :cond_8fa
const-string v0, "VIT_NOTI_STATUSBAR_MENU_BTN_STATE handler is null !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:cond_8fa
if-ne p1, v1, :cond_907
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x18
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:cond_907
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x17
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:sswitch_912
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "VIT_NOTI_STATUSBAR_DROPDOWN_SS_BTN_STATE = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_92f
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aA(Z)V
goto/16 :goto_11
:cond_92f
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aA(Z)V
goto/16 :goto_11
:sswitch_934
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "VIT_NOTI_OPTIONMENU_SOURCE_OF_INFO = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_951
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aC(Z)V
goto/16 :goto_11
:cond_951
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aC(Z)V
goto/16 :goto_11
:sswitch_956
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "VIT_NOTI_OPTIONMENU_CARPAY_CHECK = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_973
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aD(Z)V
goto/16 :goto_11
:cond_973
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aD(Z)V
goto/16 :goto_11
:sswitch_978
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "VIT_NOTI_OPTIONMENU_WEP_MANUAL = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_995
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ay(Z)V
goto/16 :goto_11
:cond_995
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->ay(Z)V
goto/16 :goto_11
:sswitch_99a
new-instance v2, Ljava/lang/StringBuilder;
invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "VIT_NOTIFY_SS_CHECKMENU_VIEW_STATE = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
const-string v3, " / lParam = "
invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v2
invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v2
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_9d2
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aA(Z)V
:goto_9bf
if-ne p2, v1, :cond_9d6
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_11
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x18
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:cond_9d2
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aA(Z)V
goto :goto_9bf
:cond_9d6
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_11
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x17
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:sswitch_9e7
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v0
const/16 v2, 0x69
if-ne v0, v2, :cond_a2d
invoke-static {}, Lcom/mnsoft/navi/b/i;->en()Z
move-result v0
if-eqz v0, :cond_a09
invoke-static {}, Lcom/mnsoft/navi/b/i;->ek()I
move-result v0
if-ne v0, v1, :cond_a1e
const-string v0, "request statusbar > sos btn disable when going ECALL Screen by map screen (only MES)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x1a
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
:cond_a09
:goto_a09
const-string v0, "request ECALL Screen (only MES)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.SCREEN_SOS_SHOW"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:cond_a1e
const-string v0, "request statusbar > sos btn disable when going ECALL Screen by menu screen (only MES)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x19
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto :goto_a09
:cond_a2d
const-string v0, "request SOS Screen"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.SCREEN_SOS_SHOW"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_a42
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "request StatusBar Dimming = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-nez p1, :cond_a6b
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_11
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x13
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:cond_a6b
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_11
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x12
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:sswitch_a7c
if-ne p1, v1, :cond_a93
const-string v0, "Navi -> Req Split Button Show !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.intent.action.SPLIT_BUTTON_SHOW"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:cond_a93
if-nez p1, :cond_11
const-string v0, "Navi -> Req Split Button Hide !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.intent.action.SPLIT_BUTTON_HIDE"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_aaa
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Navi -> Weather App, VIT_RESPONSE_ADMINCODE current_admincode = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, " / destination_admincode = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "android.intent.action.VIT_RESPONSE_ADMIN_CODE"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "current_admincode"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
const-string v1, "destination_admincode"
invoke-virtual {v0, v1, p2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
if-eqz p3, :cond_af8
const-string v1, "city_name"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "city_name : "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v1
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:cond_af8
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_b01
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "(wide) VIT_REQ_KEYBOARD_TYPE, req keyboard = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1}, Lcom/mnsoft/navi/b/i;->au(I)I
move-result v3
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "(wide) VIT_REQ_KEYBOARD_TYPE, req keypad type = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
const/16 v0, 0x52
int-to-double v1, p1
int-to-double v3, v3
const/4 v5, 0x0
invoke-static/range {v0 .. v5}, Lcom/mnsoft/navi/NativeCall;->nativePostMessage(IDDLjava/lang/String;)V
goto/16 :goto_11
:sswitch_b3b
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.map.country_code"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "value"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "send sticky intent - com.mnsoft.navi.map.country_code = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_b66
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.new_mymenu.updateDB"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "send Intent. updated MyMenu DB Table"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_b7b
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.notify.official.countrycode"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "Status"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
const-string v1, "Country"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "send CountryCode - Status : "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
const-string v1, "  Country : "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_bb5
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.sqlite.destination.update"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "notify - com.mnsoft.navi.sqlite.destination.update"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_bca
const-string v0, "Kill Self Navi Process"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Landroid/os/Process;->myPid()I
move-result v0
invoke-static {v0}, Landroid/os/Process;->killProcess(I)V
goto/16 :goto_11
:sswitch_bd8
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.action.NaviAddressDispSettings"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "value"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "send NaviAddressDispSettings - value : "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_c03
const-string v0, "VIT_NOTIFY_TMU_PRIVACY_POPUP_REQUEST(5300) Privacy Popup Show Request -> Tmu App"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:try_start_c08
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.telematics.apps.Vrm.settings.ui.VasActivationPopUp"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const/high16 v1, 0x10000000
invoke-virtual {v0, v1}, Landroid/content/Intent;->setFlags(I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NaviService;->z()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V
:try_end_c1b
.catch Ljava/lang/Exception; {:try_start_c08 .. :try_end_c1b} :catch_c1d
goto/16 :goto_11
:catch_c1d
move-exception v0
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "VasActivationPopUp occurs Exception : "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;
move-result-object v0
invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->x(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_c3a
const-string v0, "VIT_NOTIFY_TMU_PRIVACY_NATIVE_POPUP_AGREE(5302) Privacy Popup Agree State -> Tmu App"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:try_start_c3f
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.telematics.service.intent.action.agree_privacy"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "from"
const-string v2, "NAVI"
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
:try_end_c54
.catch Ljava/lang/Exception; {:try_start_c3f .. :try_end_c54} :catch_c56
goto/16 :goto_11
:catch_c56
move-exception v0
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "PrivacyAgree startService occurs Exception : "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;
move-result-object v0
invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->x(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_c73
:try_start_c73
const-string v0, "VIT_REQ_WEATHER_INFO(5303) req weather info to system(weather app)."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.request_weather_from_navi"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
:try_end_c86
.catch Ljava/lang/Exception; {:try_start_c73 .. :try_end_c86} :catch_c88
goto/16 :goto_11
:catch_c88
move-exception v0
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "req weather info to system - occurs Exception : "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;
move-result-object v0
invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->x(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_ca5
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Send Road Link ID : "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.intent.action.road.linkid"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "com.mnsoft.navi.intent.action.road.linkid.extra"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_cd0
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Send POTA FilePath-GSensorData : "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.intent.action.gsensor_signal_info"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "com.mnsoft.navi.intent.extra.avnt_gsensor_signal_infos"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_cfb
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.telematics.service.action.START_ACTIVATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "Request Navi -> TMUActivationQRcode ScreenMove! Send -> com.hkmc.telematics.service.action.START_ACTIVATION "
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_d10
const-string v0, "VIT_REQ_SYSTEM_USER_UPDATE_DATE(5315)."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/message/c;->h(Landroid/content/Context;)V
goto/16 :goto_11
:sswitch_d1e
const-string v0, "VIT_REQ_NEW_SYSTEM_SW_IN_SUP(5317)."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/message/c;->i(Landroid/content/Context;)V
goto/16 :goto_11
:sswitch_d2c
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.ssview.map.status"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "status"
invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v1, "Send intent SSview status = "
invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_d57
const-string v0, "Request Settings Search Screen Move !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->A(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
new-instance v1, Landroid/content/Intent;
invoke-direct {v1}, Landroid/content/Intent;-><init>()V
const-string v2, "com.mobis.intent.action.SSEARCH_SCREEN"
invoke-virtual {v1, v2}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;
move-result-object v1
invoke-virtual {v0, v1}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_d70
:try_start_d70
const-string v0, "Request OFFLINE MODE Screen Move !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->A(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
invoke-direct {v0}, Landroid/content/Intent;-><init>()V
const-string v1, "com.hkmc.telematics.apps.Vrm.main"
const-string v2, "com.hkmc.telematics.apps.Vrm.settings.ui.SG.OfflineModeSG"
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->setClassName(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
const/high16 v1, 0x10000000
invoke-virtual {v0, v1}, Landroid/content/Intent;->setFlags(I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V
:try_end_d8d
.catch Ljava/lang/Exception; {:try_start_d70 .. :try_end_d8d} :catch_d8f
goto/16 :goto_11
:catch_d8f
move-exception v0
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "req OFFLINE MODE Screen move to system - occurs Exception : "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;
move-result-object v0
invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->x(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_dac
const-string v0, "VIT_NAVI_CIRCUIT_LAPTIMER_BUTTON(778)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->j(Landroid/content/Context;I)V
goto/16 :goto_11
:sswitch_dba
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "VIT_CIRCUIT_STATUSBAR_BUTTON_STATE = "
invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_dee
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_de1
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x1c
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
:cond_de1
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/b/i;->fz()Z
move-result v1
invoke-static {v0, v1}, Lcom/mnsoft/navi/message/c;->d(Landroid/content/Context;Z)V
goto/16 :goto_11
:cond_dee
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_11
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x1b
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:sswitch_dff
const-string v0, "VIT_RES_CIRCUIT_MAP_EXIST(783)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->k(Landroid/content/Context;I)V
goto/16 :goto_11
:sswitch_e0d
new-instance v0, Ljava/lang/StringBuilder;
invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "VIT_REQ_STATUSBAR_ALL_BUTTON_SHOW_HIDE = "
invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
if-ne p1, v1, :cond_e36
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_11
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x24
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:cond_e36
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_11
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x25
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_11
:sswitch_e47
const-string v0, "VIT_CIRCUIT_BUTTON_IMAGE_CHANGED (784)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->l(Landroid/content/Context;I)V
goto/16 :goto_11
:sswitch_e55
const-string v0, "VIT_ICP_REQUEST_VERSION_NAME"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.telematics.req.icp.ServiceVersion"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_11
:sswitch_e6a
:try_start_e6a
invoke-static {}, Lcom/mnsoft/navi/b/i;->fW()Z
move-result v0
if-nez v0, :cond_11
const-string v0, "VIT_NOTI_VR_DB_WRITE_DONE sent"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.noti.VR_DB_WRITE_DONE"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
const/4 v0, 0x1
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->ba(Z)V
:try_end_e87
.catch Ljava/lang/Exception; {:try_start_e6a .. :try_end_e87} :catch_e89
goto/16 :goto_11
:catch_e89
move-exception v0
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v2, "VIT_NOTI_VR_DB_WRITE_DONE exception = "
invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;
move-result-object v0
invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_11
:sswitch_data_ea2
.sparse-switch
0x14 -> :sswitch_166
0x15 -> :sswitch_166
0x16 -> :sswitch_166
0x17 -> :sswitch_166
0x18 -> :sswitch_209
0x19 -> :sswitch_166
0x1f -> :sswitch_2b2
0x24 -> :sswitch_2d3
0x27 -> :sswitch_2ca
0x2a -> :sswitch_2dc
0x2b -> :sswitch_2e1
0x32 -> :sswitch_2ef
0x33 -> :sswitch_31b
0x35 -> :sswitch_298
0x39 -> :sswitch_2bb
0x42 -> :sswitch_1d6
0x6f -> :sswitch_2e6
0x73 -> :sswitch_11
0x78 -> :sswitch_40a
0x79 -> :sswitch_414
0x7a -> :sswitch_41e
0x7b -> :sswitch_428
0x7c -> :sswitch_42f
0x7d -> :sswitch_439
0x7e -> :sswitch_454
0x82 -> :sswitch_48c
0x8e -> :sswitch_4b1
0x12e -> :sswitch_166
0x138 -> :sswitch_166
0x13a -> :sswitch_501
0x13e -> :sswitch_166
0x140 -> :sswitch_273
0x154 -> :sswitch_51d
0x155 -> :sswitch_865
0x156 -> :sswitch_83a
0x157 -> :sswitch_61a
0x159 -> :sswitch_6be
0x15c -> :sswitch_8b5
0x15d -> :sswitch_978
0x15e -> :sswitch_19c
0x169 -> :sswitch_11
0x30a -> :sswitch_dac
0x30d -> :sswitch_dba
0x30f -> :sswitch_dff
0x310 -> :sswitch_e47
0x392 -> :sswitch_15c
0x393 -> :sswitch_161
0x3e8 -> :sswitch_3fe
0x41d -> :sswitch_11
0x41e -> :sswitch_11
0x41f -> :sswitch_11
0x835 -> :sswitch_36d
0x838 -> :sswitch_343
0x839 -> :sswitch_57d
0x89d -> :sswitch_88a
0x89e -> :sswitch_7d1
0x89f -> :sswitch_81e
0x8a5 -> :sswitch_99a
0xfa0 -> :sswitch_4ba
0xfaa -> :sswitch_4c3
0xfab -> :sswitch_4e2
0x1388 -> :sswitch_76d
0x138a -> :sswitch_790
0x138b -> :sswitch_7a5
0x138e -> :sswitch_a7c
0x138f -> :sswitch_aaa
0x1397 -> :sswitch_e0d
0x13ef -> :sswitch_a42
0x1453 -> :sswitch_b01
0x1455 -> :sswitch_b66
0x1456 -> :sswitch_b7b
0x1457 -> :sswitch_bb5
0x1458 -> :sswitch_bca
0x145a -> :sswitch_bd8
0x14b4 -> :sswitch_c03
0x14b6 -> :sswitch_c3a
0x14b7 -> :sswitch_c73
0x14bf -> :sswitch_ca5
0x14c0 -> :sswitch_cd0
0x14c3 -> :sswitch_d10
0x14c5 -> :sswitch_d1e
0x14c7 -> :sswitch_d2c
0x14c8 -> :sswitch_cfb
0x14dc -> :sswitch_5e0
0x14e6 -> :sswitch_d57
0x1d56 -> :sswitch_7fc
0x1e28 -> :sswitch_9e7
0x1e29 -> :sswitch_9e7
0x1f42 -> :sswitch_b3b
0x2711 -> :sswitch_11c
0x2712 -> :sswitch_11
0x1415dec -> :sswitch_e55
0x14180b3 -> :sswitch_166
0x1421cf3 -> :sswitch_8d7
0x1421cf4 -> :sswitch_912
0x15026bf -> :sswitch_e6a
0x150ea01 -> :sswitch_256
0x1519068 -> :sswitch_d70
0x160a17a -> :sswitch_c9
0x16e60fd -> :sswitch_98
0x16e60fe -> :sswitch_934
0x16f9591 -> :sswitch_956
0x17e62a1 -> :sswitch_5a
0x17eb0c3 -> :sswitch_1d
.end sparse-switch
.end method
