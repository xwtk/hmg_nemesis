# Lcom/mnsoft/navi/NativeCall;->postMessage(IIILjava/lang/String;)V (from ceev_can_250818)
.method public static postMessage(IIILjava/lang/String;)V
.registers 10
const/16 v3, 0x64
const/4 v4, 0x2
const/4 v5, 0x6
const/4 v0, 0x0
const/4 v1, 0x1
sparse-switch p0, :sswitch_data_de8
int-to-double v1, p1
int-to-double v3, p2
move v0, p0
move-object v5, p3
invoke-static/range {v0 .. v5}, Lcom/mnsoft/navi/b/k;->a(IDDLjava/lang/String;)V
:cond_10
:goto_10
:sswitch_10
return-void
:sswitch_11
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
goto :goto_10
:sswitch_41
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
if-nez p1, :cond_71
if-nez p2, :cond_6f
:goto_6b
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aB(Z)V
goto :goto_10
:cond_6f
move v0, v1
goto :goto_6b
:cond_71
if-ne p1, v1, :cond_7b
if-nez p2, :cond_79
:goto_75
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aD(Z)V
goto :goto_10
:cond_79
move v0, v1
goto :goto_75
:cond_7b
if-ne p1, v4, :cond_85
if-nez p2, :cond_83
:goto_7f
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aE(Z)V
goto :goto_10
:cond_83
move v0, v1
goto :goto_7f
:cond_85
const/4 v2, 0x3
if-ne p1, v2, :cond_10
if-nez p2, :cond_8e
:goto_8a
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aF(Z)V
goto :goto_10
:cond_8e
move v0, v1
goto :goto_8a
:sswitch_90
const-string v0, "postMessage(VIT_NATIVE_RENDER_READY_MAIN) - requestDraw MAIN ready !!!!!"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/b/i;->cY()Z
move-result v0
if-eqz v0, :cond_b3
const-string v0, "postMessage(VIT_NATIVE_RENDER_READY_MAIN) It\'s ECO 3.0 - remove progressbar immidiately !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:try_start_a0
new-instance v0, Landroid/os/Message;
invoke-direct {v0}, Landroid/os/Message;-><init>()V
const/4 v2, 0x2
iput v2, v0, Landroid/os/Message;->what:I
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v2
invoke-virtual {v2, v0}, Landroid/os/Handler;->sendMessageAtFrontOfQueue(Landroid/os/Message;)Z
const/4 v0, 0x1
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aT(Z)V
:try_end_b3
.catch Ljava/lang/Exception; {:try_start_a0 .. :try_end_b3} :catch_b8
:cond_b3
:goto_b3
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aS(Z)V
goto/16 :goto_10
:catch_b8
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
goto :goto_b3
:sswitch_d0
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ap(Z)V
goto/16 :goto_10
:sswitch_d5
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->ap(Z)V
goto/16 :goto_10
:sswitch_da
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
if-ne p0, v0, :cond_10b
invoke-static {p1}, Lcom/mnsoft/navi/b/i;->aa(I)V
:cond_10b
invoke-static {p0, p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendVRMessage(III)V
goto/16 :goto_10
:sswitch_110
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
if-ne p1, v1, :cond_148
:goto_136
invoke-virtual {v2, v3, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Z)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
const-string v0, "com.mnsoft.navi.waypointpass.cancelroute.status sent."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_10
:cond_148
move v1, v0
goto :goto_136
:sswitch_14a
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
goto/16 :goto_10
:sswitch_17d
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
if-eqz p3, :cond_1c4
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
:goto_1bf
invoke-static {p0, p1, p3}, Lcom/mnsoft/navi/NativeCall;->sendVRMessageSub(IILjava/lang/String;)V
goto/16 :goto_10
:cond_1c4
const-string v0, "VIT_RESPONSE_ADDRESS_SEARCH_NA Range is null"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto :goto_1bf
:sswitch_1ca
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
goto/16 :goto_10
:sswitch_1e7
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
goto/16 :goto_10
:sswitch_20c
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v0
const/16 v1, 0x74
if-ne v0, v1, :cond_21d
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->a(Landroid/content/Context;I)V
goto/16 :goto_10
:cond_21d
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1, p2}, Lcom/mnsoft/navi/message/c;->a(Landroid/content/Context;II)V
goto/16 :goto_10
:sswitch_226
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1, p3}, Lcom/mnsoft/navi/message/c;->b(Landroid/content/Context;ILjava/lang/String;)V
goto/16 :goto_10
:sswitch_22f
:try_start_22f
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1, p3}, Lcom/mnsoft/navi/message/c;->a(Landroid/content/Context;ILjava/lang/String;)V
:try_end_236
.catch Ljava/lang/Exception; {:try_start_22f .. :try_end_236} :catch_238
goto/16 :goto_10
:catch_238
move-exception v0
invoke-virtual {v0}, Ljava/lang/Exception;->printStackTrace()V
goto/16 :goto_10
:sswitch_23e
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->c(Landroid/content/Context;I)V
goto/16 :goto_10
:sswitch_247
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->b(Landroid/content/Context;I)V
goto/16 :goto_10
:sswitch_250
invoke-static {p1, p2}, Lcom/mnsoft/navi/b/i;->l(II)V
goto/16 :goto_10
:sswitch_255
invoke-static {p1, p2}, Lcom/mnsoft/navi/b/i;->m(II)V
goto/16 :goto_10
:sswitch_25a
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/message/c;->g(Landroid/content/Context;)V
goto/16 :goto_10
:sswitch_263
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->s(Z)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v2
if-eqz v2, :cond_282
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
:cond_282
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v2
if-ne p1, v1, :cond_28d
:goto_288
invoke-static {v2, v1}, Lcom/mnsoft/navi/message/c;->a(Landroid/content/Context;Z)V
goto/16 :goto_10
:cond_28d
move v1, v0
goto :goto_288
:sswitch_28f
const/4 v2, 0x1
sput-boolean v2, Lcom/mnsoft/navi/b/i;->sOwnRoute:Z
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->s(Z)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v2
if-eqz v2, :cond_2ae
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
:cond_2ae
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/message/c;->e(Landroid/content/Context;)V
goto/16 :goto_10
:sswitch_2b7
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
if-ne v4, v1, :cond_2df
:goto_2cd
invoke-virtual {v2, v3, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
const-string v0, "VIT_SELECT_ROUTE_EXIST-Native Route Select."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_10
:cond_2df
move v1, v0
goto :goto_2cd
:sswitch_2e1
if-ne p1, v1, :cond_332
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v2
if-eq v2, v3, :cond_2f1
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ad(Z)V
const-string v2, "Forcing set Navi Sound on"
invoke-static {v2}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:cond_2f1
new-instance v2, Landroid/content/Intent;
const-string v3, "com.mnsoft.navi.action.Route_Guide_Status"
invoke-direct {v2, v3}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v3, "ROUTE_GUIDE_STATE"
invoke-virtual {v2, v3, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v3
const-string v4, "IS_BOOT"
invoke-static {}, Lcom/mnsoft/navi/b/i;->dD()Z
move-result v2
if-ne v2, v1, :cond_330
move v2, v1
:goto_307
invoke-virtual {v3, v4, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v2
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v3
invoke-virtual {v3, v2}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v2
if-eqz v2, :cond_10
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
goto/16 :goto_10
:cond_330
move v2, v0
goto :goto_307
:cond_332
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
if-ne v4, v1, :cond_370
:goto_347
invoke-virtual {v2, v3, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
move-result-object v1
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v2
invoke-virtual {v2, v1}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
invoke-static {}, Lcom/mnsoft/navi/al;->iU()Lcom/mnsoft/navi/m;
move-result-object v1
if-eqz v1, :cond_10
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
goto/16 :goto_10
:cond_370
move v1, v0
goto :goto_347
:sswitch_372
invoke-static {p1}, Lcom/mnsoft/navi/b/i;->ac(I)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->h(Landroid/content/Context;I)V
goto/16 :goto_10
:sswitch_37e
const-string v0, "VIT_Noti_SimulStatus"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1}, Lcom/mnsoft/navi/NativeCall;->sendStatus(I)V
goto/16 :goto_10
:sswitch_388
const-string v0, "VIT_Noti_CarInfo"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendRevSpeed(II)V
goto/16 :goto_10
:sswitch_392
const-string v0, "VIT_Noti_TpegTmc"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendTpegTmcValid(II)V
goto/16 :goto_10
:sswitch_39c
const-string v0, "VIT_Noti_Set_Info"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_10
:sswitch_3a3
const-string v0, "VIT_Noti_GPS_Sense"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {p1, p2}, Lcom/mnsoft/navi/NativeCall;->sendGpsSense(II)V
goto/16 :goto_10
:sswitch_3ad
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
goto/16 :goto_10
:sswitch_3c8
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
if-ne p1, v1, :cond_3f6
move v2, v1
:goto_3eb
if-ne p2, v1, :cond_3f8
:goto_3ed
invoke-static {}, Lcom/mnsoft/navi/ab;->gX()Lcom/hkmc/factory/FactoryManager;
move-result-object v0
invoke-virtual {v0, v2, v1}, Lcom/hkmc/factory/FactoryManager;->responseNaviGyroResult(ZZ)V
goto/16 :goto_10
:cond_3f6
move v2, v0
goto :goto_3eb
:cond_3f8
move v1, v0
goto :goto_3ed
:sswitch_3fa
invoke-static {}, Lcom/mnsoft/navi/ab;->gX()Lcom/hkmc/factory/FactoryManager;
move-result-object v0
invoke-virtual {v0, p1}, Lcom/hkmc/factory/FactoryManager;->responseNaviVoice(I)V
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
goto/16 :goto_10
:sswitch_419
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->f(Landroid/content/Context;I)V
goto/16 :goto_10
:sswitch_422
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->i(Landroid/content/Context;I)V
goto/16 :goto_10
:sswitch_42b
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
if-ne p1, v1, :cond_448
:goto_443
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->v(Z)V
goto/16 :goto_10
:cond_448
move v1, v0
goto :goto_443
:sswitch_44a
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
if-ne p1, v1, :cond_467
:goto_462
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->w(Z)V
goto/16 :goto_10
:cond_467
move v1, v0
goto :goto_462
:sswitch_469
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
goto/16 :goto_10
:sswitch_485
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
if-ne v0, v3, :cond_4c7
const-string v0, "LSC"
invoke-static {v0}, Lcom/mnsoft/navi/b/b/m;->ai(Ljava/lang/String;)Z
move-result v0
if-eqz v0, :cond_10
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.LAUNCH_APPLICATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "global.mode"
const/16 v2, 0xd9
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
if-eqz p3, :cond_4be
const-string v1, "com.hkmc.telematics.gis.extra.SERVICE_URI"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
:cond_4be
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:cond_4c7
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.LAUNCH_APPLICATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "global.mode"
const/16 v2, 0xd9
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
if-eqz p3, :cond_4dc
const-string v1, "com.hkmc.telematics.gis.extra.SERVICE_URI"
invoke-virtual {v0, v1, p3}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
:cond_4dc
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:sswitch_4e5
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
if-lt v2, v3, :cond_10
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
if-ne p1, v1, :cond_542
const-string v1, "ROUTE_GUIDE_SET"
invoke-virtual {v2, v1, v0}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
:goto_539
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-virtual {v0, v2}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:cond_542
const-string v0, "ROUTE_GUIDE_SET"
invoke-virtual {v2, v0, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;I)Landroid/content/Intent;
goto :goto_539
:sswitch_548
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
goto/16 :goto_10
:sswitch_582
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
if-nez p1, :cond_5aa
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.systemui.avnstatusbar.PROFILE_CLICKED"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:cond_5aa
if-ne p1, v1, :cond_10
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v0
if-ne v0, v3, :cond_5ef
invoke-static {}, Lcom/mnsoft/navi/b/i;->getStepOfSpecValue()I
move-result v0
const/16 v1, 0x2d
if-lt v0, v1, :cond_5ef
:try_start_5ba
const-string v0, "send start START_CCS_LINK_ACCOUNT intent"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
invoke-direct {v0}, Landroid/content/Intent;-><init>()V
const-string v1, "com.hkmc.system.app.userprofile.intent.action.START_CCS_LINK_ACCOUNT"
invoke-virtual {v0, v1}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
:try_end_5d0
.catch Ljava/lang/Exception; {:try_start_5ba .. :try_end_5d0} :catch_5d2
goto/16 :goto_10
:catch_5d2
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
goto/16 :goto_10
:cond_5ef
:try_start_5ef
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
:try_end_607
.catch Ljava/lang/Exception; {:try_start_5ef .. :try_end_607} :catch_609
goto/16 :goto_10
:catch_609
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
goto/16 :goto_10
:sswitch_626
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getStepOfSpecJNI()I
move-result v0
const/4 v1, 0x4
if-lt v0, v1, :cond_6a3
const-string v0, "/view/usermanual"
invoke-virtual {p3, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v0
if-nez v0, :cond_6a3
const-string v0, "/view/payment/parking"
invoke-virtual {p3, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v0
if-nez v0, :cond_6a3
const-string v0, "/view/purchaseHistory"
invoke-virtual {p3, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v0
if-nez v0, :cond_6a3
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
goto/16 :goto_10
:cond_6a3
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
goto/16 :goto_10
:sswitch_6d5
invoke-static {}, Lcom/mnsoft/navi/b/i;->dx()Z
move-result v0
if-nez v0, :cond_10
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
goto/16 :goto_10
:sswitch_6f8
const-string v0, "Navi -> Req Split Scr Hide!"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.intent.action.SPLIT_SCREEN_HIDE"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:sswitch_70d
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
goto/16 :goto_10
:sswitch_739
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
goto/16 :goto_10
:sswitch_764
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
if-ne p1, v1, :cond_781
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->at(Z)V
goto/16 :goto_10
:cond_781
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->at(Z)V
goto/16 :goto_10
:sswitch_786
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
goto/16 :goto_10
:sswitch_7a2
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
goto/16 :goto_10
:sswitch_7cd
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
if-ne p1, v1, :cond_7ed
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->av(Z)V
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ai(Z)V
goto/16 :goto_10
:cond_7ed
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->av(Z)V
goto/16 :goto_10
:sswitch_7f2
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
goto/16 :goto_10
:sswitch_81d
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
if-ne p1, v1, :cond_83a
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ax(Z)V
goto/16 :goto_10
:cond_83a
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->ax(Z)V
goto/16 :goto_10
:sswitch_83f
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
if-nez v0, :cond_862
const-string v0, "VIT_NOTI_STATUSBAR_MENU_BTN_STATE handler is null !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_10
:cond_862
if-ne p1, v1, :cond_86f
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x18
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:cond_86f
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x17
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:sswitch_87a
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
if-ne p1, v1, :cond_897
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aA(Z)V
goto/16 :goto_10
:cond_897
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aA(Z)V
goto/16 :goto_10
:sswitch_89c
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
if-ne p1, v1, :cond_8b9
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aC(Z)V
goto/16 :goto_10
:cond_8b9
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aC(Z)V
goto/16 :goto_10
:sswitch_8be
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
if-ne p1, v1, :cond_8db
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->ay(Z)V
goto/16 :goto_10
:cond_8db
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->ay(Z)V
goto/16 :goto_10
:sswitch_8e0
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
if-ne p1, v1, :cond_918
invoke-static {v1}, Lcom/mnsoft/navi/b/i;->aA(Z)V
:goto_905
if-ne p2, v1, :cond_91c
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_10
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x18
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:cond_918
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->aA(Z)V
goto :goto_905
:cond_91c
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_10
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x17
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:sswitch_92d
invoke-static {}, Lcom/mnsoft/navi/b/n;->jZ()I
move-result v0
const/16 v2, 0x69
if-ne v0, v2, :cond_973
invoke-static {}, Lcom/mnsoft/navi/b/i;->en()Z
move-result v0
if-eqz v0, :cond_94f
invoke-static {}, Lcom/mnsoft/navi/b/i;->ek()I
move-result v0
if-ne v0, v1, :cond_964
const-string v0, "request statusbar > sos btn disable when going ECALL Screen by map screen (only MES)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x1a
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
:cond_94f
:goto_94f
const-string v0, "request ECALL Screen (only MES)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.SCREEN_SOS_SHOW"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:cond_964
const-string v0, "request statusbar > sos btn disable when going ECALL Screen by menu screen (only MES)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x19
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto :goto_94f
:cond_973
const-string v0, "request SOS Screen"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.SCREEN_SOS_SHOW"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:sswitch_988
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
if-nez p1, :cond_9b1
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_10
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x13
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:cond_9b1
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_10
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x12
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:sswitch_9c2
if-ne p1, v1, :cond_9d9
const-string v0, "Navi -> Req Split Button Show !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.intent.action.SPLIT_BUTTON_SHOW"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:cond_9d9
if-nez p1, :cond_10
const-string v0, "Navi -> Req Split Button Hide !"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mobis.intent.action.SPLIT_BUTTON_HIDE"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:sswitch_9f0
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
if-eqz p3, :cond_a3e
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
:cond_a3e
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendStickyBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:sswitch_a47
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
goto/16 :goto_10
:sswitch_a81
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
goto/16 :goto_10
:sswitch_aac
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.new_mymenu.updateDB"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "send Intent. updated MyMenu DB Table"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_10
:sswitch_ac1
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
goto/16 :goto_10
:sswitch_afb
new-instance v0, Landroid/content/Intent;
const-string v1, "com.mnsoft.navi.sqlite.destination.update"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "notify - com.mnsoft.navi.sqlite.destination.update"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_10
:sswitch_b10
const-string v0, "Kill Self Navi Process"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Landroid/os/Process;->myPid()I
move-result v0
invoke-static {v0}, Landroid/os/Process;->killProcess(I)V
goto/16 :goto_10
:sswitch_b1e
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
goto/16 :goto_10
:sswitch_b49
const-string v0, "VIT_NOTIFY_TMU_PRIVACY_POPUP_REQUEST(5300) Privacy Popup Show Request -> Tmu App"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:try_start_b4e
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.telematics.apps.Vrm.settings.ui.VasActivationPopUp"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const/high16 v1, 0x10000000
invoke-virtual {v0, v1}, Landroid/content/Intent;->setFlags(I)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NaviService;->z()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V
:try_end_b61
.catch Ljava/lang/Exception; {:try_start_b4e .. :try_end_b61} :catch_b63
goto/16 :goto_10
:catch_b63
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
goto/16 :goto_10
:sswitch_b80
const-string v0, "VIT_NOTIFY_TMU_PRIVACY_NATIVE_POPUP_AGREE(5302) Privacy Popup Agree State -> Tmu App"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
:try_start_b85
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.telematics.service.intent.action.agree_privacy"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
const-string v1, "from"
const-string v2, "NAVI"
invoke-virtual {v0, v1, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
:try_end_b9a
.catch Ljava/lang/Exception; {:try_start_b85 .. :try_end_b9a} :catch_b9c
goto/16 :goto_10
:catch_b9c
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
goto/16 :goto_10
:sswitch_bb9
:try_start_bb9
const-string v0, "VIT_REQ_WEATHER_INFO(5303) req weather info to system(weather app)."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.intent.action.request_weather_from_navi"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
:try_end_bcc
.catch Ljava/lang/Exception; {:try_start_bb9 .. :try_end_bcc} :catch_bce
goto/16 :goto_10
:catch_bce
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
goto/16 :goto_10
:sswitch_beb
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
goto/16 :goto_10
:sswitch_c16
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
goto/16 :goto_10
:sswitch_c41
new-instance v0, Landroid/content/Intent;
const-string v1, "com.hkmc.telematics.service.action.START_ACTIVATION"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
const-string v0, "Request Navi -> TMUActivationQRcode ScreenMove! Send -> com.hkmc.telematics.service.action.START_ACTIVATION "
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
goto/16 :goto_10
:sswitch_c56
const-string v0, "VIT_REQ_SYSTEM_USER_UPDATE_DATE(5315)."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/message/c;->h(Landroid/content/Context;)V
goto/16 :goto_10
:sswitch_c64
const-string v0, "VIT_REQ_NEW_SYSTEM_SW_IN_SUP(5317)."
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0}, Lcom/mnsoft/navi/message/c;->i(Landroid/content/Context;)V
goto/16 :goto_10
:sswitch_c72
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
goto/16 :goto_10
:sswitch_c9d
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
goto/16 :goto_10
:sswitch_cb6
:try_start_cb6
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
:try_end_cd3
.catch Ljava/lang/Exception; {:try_start_cb6 .. :try_end_cd3} :catch_cd5
goto/16 :goto_10
:catch_cd5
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
goto/16 :goto_10
:sswitch_cf2
const-string v0, "VIT_NAVI_CIRCUIT_LAPTIMER_BUTTON(778)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->j(Landroid/content/Context;I)V
goto/16 :goto_10
:sswitch_d00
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
if-ne p1, v1, :cond_d34
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_d27
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x1c
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
:cond_d27
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {}, Lcom/mnsoft/navi/b/i;->fz()Z
move-result v1
invoke-static {v0, v1}, Lcom/mnsoft/navi/message/c;->d(Landroid/content/Context;Z)V
goto/16 :goto_10
:cond_d34
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_10
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x1b
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:sswitch_d45
const-string v0, "VIT_RES_CIRCUIT_MAP_EXIST(783)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->k(Landroid/content/Context;I)V
goto/16 :goto_10
:sswitch_d53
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
if-ne p1, v1, :cond_d7c
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_10
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x24
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:cond_d7c
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
if-eqz v0, :cond_10
invoke-static {}, Lcom/mnsoft/navi/NaviApp;->cm()Landroid/os/Handler;
move-result-object v0
const/16 v1, 0x25
invoke-virtual {v0, v1}, Landroid/os/Handler;->sendEmptyMessage(I)Z
goto/16 :goto_10
:sswitch_d8d
const-string v0, "VIT_CIRCUIT_BUTTON_IMAGE_CHANGED (784)"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v0
invoke-static {v0, p1}, Lcom/mnsoft/navi/message/c;->l(Landroid/content/Context;I)V
goto/16 :goto_10
:sswitch_d9b
const-string v0, "VIT_ICP_REQUEST_VERSION_NAME"
invoke-static {v0}, Lcom/mnsoft/navi/b/i;->y(Ljava/lang/String;)V
new-instance v0, Landroid/content/Intent;
const-string v1, "com.telematics.req.icp.ServiceVersion"
invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V
invoke-static {}, Lcom/mnsoft/navi/NativeCall;->getCurrentContext()Landroid/content/Context;
move-result-object v1
invoke-virtual {v1, v0}, Landroid/content/Context;->sendBroadcast(Landroid/content/Intent;)V
goto/16 :goto_10
:sswitch_db0
:try_start_db0
invoke-static {}, Lcom/mnsoft/navi/b/i;->fW()Z
move-result v0
if-nez v0, :cond_10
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
:try_end_dcd
.catch Ljava/lang/Exception; {:try_start_db0 .. :try_end_dcd} :catch_dcf
goto/16 :goto_10
:catch_dcf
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
goto/16 :goto_10
:sswitch_data_de8
.sparse-switch
0x14 -> :sswitch_da
0x15 -> :sswitch_da
0x16 -> :sswitch_da
0x17 -> :sswitch_da
0x18 -> :sswitch_17d
0x19 -> :sswitch_da
0x1f -> :sswitch_226
0x24 -> :sswitch_247
0x27 -> :sswitch_23e
0x2a -> :sswitch_250
0x2b -> :sswitch_255
0x32 -> :sswitch_263
0x33 -> :sswitch_28f
0x35 -> :sswitch_20c
0x39 -> :sswitch_22f
0x42 -> :sswitch_14a
0x6f -> :sswitch_25a
0x73 -> :sswitch_10
0x78 -> :sswitch_37e
0x79 -> :sswitch_388
0x7a -> :sswitch_392
0x7b -> :sswitch_39c
0x7c -> :sswitch_3a3
0x7d -> :sswitch_3ad
0x7e -> :sswitch_3c8
0x82 -> :sswitch_3fa
0x8e -> :sswitch_419
0x12e -> :sswitch_da
0x138 -> :sswitch_da
0x13a -> :sswitch_469
0x13e -> :sswitch_da
0x140 -> :sswitch_1e7
0x154 -> :sswitch_485
0x155 -> :sswitch_7cd
0x156 -> :sswitch_7a2
0x157 -> :sswitch_582
0x159 -> :sswitch_626
0x15c -> :sswitch_81d
0x15d -> :sswitch_8be
0x15e -> :sswitch_110
0x169 -> :sswitch_10
0x30a -> :sswitch_cf2
0x30d -> :sswitch_d00
0x30f -> :sswitch_d45
0x310 -> :sswitch_d8d
0x392 -> :sswitch_d0
0x393 -> :sswitch_d5
0x3e8 -> :sswitch_372
0x41d -> :sswitch_10
0x41e -> :sswitch_10
0x41f -> :sswitch_10
0x835 -> :sswitch_2e1
0x838 -> :sswitch_2b7
0x839 -> :sswitch_4e5
0x89d -> :sswitch_7f2
0x89e -> :sswitch_739
0x89f -> :sswitch_786
0x8a5 -> :sswitch_8e0
0xfa0 -> :sswitch_422
0xfaa -> :sswitch_42b
0xfab -> :sswitch_44a
0x1388 -> :sswitch_6d5
0x138a -> :sswitch_6f8
0x138b -> :sswitch_70d
0x138e -> :sswitch_9c2
0x138f -> :sswitch_9f0
0x1397 -> :sswitch_d53
0x13ef -> :sswitch_988
0x1453 -> :sswitch_a47
0x1455 -> :sswitch_aac
0x1456 -> :sswitch_ac1
0x1457 -> :sswitch_afb
0x1458 -> :sswitch_b10
0x145a -> :sswitch_b1e
0x14b4 -> :sswitch_b49
0x14b6 -> :sswitch_b80
0x14b7 -> :sswitch_bb9
0x14bf -> :sswitch_beb
0x14c0 -> :sswitch_c16
0x14c3 -> :sswitch_c56
0x14c5 -> :sswitch_c64
0x14c7 -> :sswitch_c72
0x14c8 -> :sswitch_c41
0x14dc -> :sswitch_548
0x14e6 -> :sswitch_c9d
0x1d56 -> :sswitch_764
0x1e28 -> :sswitch_92d
0x1e29 -> :sswitch_92d
0x1f42 -> :sswitch_a81
0x2711 -> :sswitch_90
0x2712 -> :sswitch_10
0x1415dec -> :sswitch_d9b
0x14180b3 -> :sswitch_da
0x1421cf3 -> :sswitch_83f
0x1421cf4 -> :sswitch_87a
0x15026bf -> :sswitch_db0
0x150ea01 -> :sswitch_1ca
0x1519068 -> :sswitch_cb6
0x160a17a -> :sswitch_41
0x16e60fd -> :sswitch_11
0x16e60fe -> :sswitch_89c
.end sparse-switch
.end method
