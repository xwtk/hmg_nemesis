# Lcom/google/android/projection/service/GalConnectionSession;-><init>(Landroid/content/Context;Ljava/lang/String;Lcom/google/android/projection/service/GalConnectionManager;Lcom/google/android/projection/sink/audio/AudioFocusManager;Lcom/google/android/projection/sink/audio/MediaPlaybackInfo;)V (from ceev_can_250818)
.method public constructor <init>(Landroid/content/Context;Ljava/lang/String;Lcom/google/android/projection/service/GalConnectionManager;Lcom/google/android/projection/sink/audio/AudioFocusManager;Lcom/google/android/projection/sink/audio/MediaPlaybackInfo;)V
.registers 11
const/high16 v1, 0x3f800000    # 1.0f
const v2, 0x3f2ac083
const/4 v3, 0x0
invoke-direct {p0}, Ljava/lang/Object;-><init>()V
const-string v0, ""
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mSessionMode:Ljava/lang/String;
const-string v0, ""
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mSerial:Ljava/lang/String;
const-string v0, ""
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mBtAddress:Ljava/lang/String;
const-string v0, ""
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mDeviceName:Ljava/lang/String;
const-string v0, "FFFF"
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mVendorId:Ljava/lang/String;
const-string v0, "FFFF"
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mProductId:Ljava/lang/String;
const/4 v0, 0x0
iput v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mGpmStatus:I
const/4 v0, 0x2
iput v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mVRStatus:I
const/4 v0, -0x1
iput v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mCurVideoFocusMode:I
new-instance v0, Ljava/lang/Object;
invoke-direct {v0}, Ljava/lang/Object;-><init>()V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mLock:Ljava/lang/Object;
new-instance v0, Ljava/lang/Object;
invoke-direct {v0}, Ljava/lang/Object;-><init>()V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mBluetoothLock:Ljava/lang/Object;
new-instance v0, Ljava/lang/Object;
invoke-direct {v0}, Ljava/lang/Object;-><init>()V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mVideoLock:Ljava/lang/Object;
iput-object v3, p0, Lcom/google/android/projection/service/GalConnectionSession;->mWirelessExplorer:Lcom/google/android/projection/protocol/WirelessExplorer;
iput-object v3, p0, Lcom/google/android/projection/service/GalConnectionSession;->mGpmNaviTBTManager:Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
iput-object v3, p0, Lcom/google/android/projection/service/GalConnectionSession;->mGalReceiver:Lcom/google/android/projection/protocol/GalReceiver;
invoke-static {}, Lcom/google/android/projection/sink/d/d;->bo()Lcom/google/android/projection/sink/d/d;
move-result-object v0
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mUtils:Lcom/google/android/projection/sink/d/d;
new-instance v0, Lcom/google/android/projection/service/GalConnectionSession$1;
invoke-direct {v0, p0}, Lcom/google/android/projection/service/GalConnectionSession$1;-><init>(Lcom/google/android/projection/service/GalConnectionSession;)V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mAudioListener:Lcom/google/android/projection/protocol/AudioSink$AudioListener;
new-instance v0, Lcom/google/android/projection/service/GalConnectionSession$2;
invoke-direct {v0, p0}, Lcom/google/android/projection/service/GalConnectionSession$2;-><init>(Lcom/google/android/projection/service/GalConnectionSession;)V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mPhoneStatusListener:Lcom/google/android/projection/protocol/PhoneStatus$PhoneStatusListener;
new-instance v0, Lcom/google/android/projection/service/GalConnectionSession$3;
invoke-direct {v0, p0}, Lcom/google/android/projection/service/GalConnectionSession$3;-><init>(Lcom/google/android/projection/service/GalConnectionSession;)V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mMediaPlaybackStatusListener:Lcom/google/android/projection/protocol/MediaPlaybackStatus$MediaPlaybackStatusListener;
new-instance v0, Lcom/google/android/projection/service/GalConnectionSession$4;
invoke-direct {v0, p0}, Lcom/google/android/projection/service/GalConnectionSession$4;-><init>(Lcom/google/android/projection/service/GalConnectionSession;)V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mNavigationStatusListener:Lcom/google/android/projection/protocol/NavigationStatus$NavigationStatusListener;
new-instance v0, Lcom/google/android/projection/service/GalConnectionSession$5;
invoke-direct {v0, p0}, Lcom/google/android/projection/service/GalConnectionSession$5;-><init>(Lcom/google/android/projection/service/GalConnectionSession;)V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mProjectionListener:Lcom/google/android/projection/protocol/VideoSink$ProjectionListener;
new-instance v0, Lcom/google/android/projection/service/GalConnectionSession$6;
invoke-direct {v0, p0}, Lcom/google/android/projection/service/GalConnectionSession$6;-><init>(Lcom/google/android/projection/service/GalConnectionSession;)V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mAppMessageListener:Lcom/google/android/projection/protocol/GalReceiver$AppMessageListener;
if-nez p1, :cond_7f
new-instance v0, Ljava/lang/IllegalArgumentException;
const-string v1, "context input INVALID!"
invoke-direct {v0, v1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V
throw v0
:cond_7f
if-nez p3, :cond_89
new-instance v0, Ljava/lang/IllegalArgumentException;
const-string v1, "connectionManager input INVALID!"
invoke-direct {v0, v1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V
throw v0
:cond_89
sget-object v0, Lcom/google/android/projection/service/GalConnectionSession;->TAG:Ljava/lang/String;
new-instance v3, Ljava/lang/StringBuilder;
invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V
invoke-virtual {v3, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
const-string v4, " ==> init"
invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v3
invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v3
invoke-static {v0, v3}, Lcom/google/android/projection/sink/c/k;->d(Ljava/lang/String;Ljava/lang/String;)V
iput-object p2, p0, Lcom/google/android/projection/service/GalConnectionSession;->mSessionMode:Ljava/lang/String;
iput-object p1, p0, Lcom/google/android/projection/service/GalConnectionSession;->mContext:Landroid/content/Context;
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mContext:Landroid/content/Context;
check-cast v0, Lcom/google/android/projection/service/GalReceiverService;
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mService:Lcom/google/android/projection/service/GalReceiverService;
iput-object p3, p0, Lcom/google/android/projection/service/GalConnectionSession;->mConnectionManager:Lcom/google/android/projection/service/GalConnectionManager;
iput-object p4, p0, Lcom/google/android/projection/service/GalConnectionSession;->mAudioFocusManager:Lcom/google/android/projection/sink/audio/AudioFocusManager;
iput-object p5, p0, Lcom/google/android/projection/service/GalConnectionSession;->mMediaPlaybackInfo:Lcom/google/android/projection/sink/audio/MediaPlaybackInfo;
new-instance v0, Lcom/google/android/projection/service/GalConnectionSession$VideoFocusHandler;
iget-object v3, p0, Lcom/google/android/projection/service/GalConnectionSession;->mContext:Landroid/content/Context;
invoke-virtual {v3}, Landroid/content/Context;->getMainLooper()Landroid/os/Looper;
move-result-object v3
invoke-direct {v0, p0, v3}, Lcom/google/android/projection/service/GalConnectionSession$VideoFocusHandler;-><init>(Lcom/google/android/projection/service/GalConnectionSession;Landroid/os/Looper;)V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mVideoFocusRequestHandler:Lcom/google/android/projection/service/GalConnectionSession$VideoFocusHandler;
new-instance v0, Lcom/google/android/projection/sink/a/al;
invoke-direct {v0}, Lcom/google/android/projection/sink/a/al;-><init>()V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mBlockKey:Lcom/google/android/projection/sink/a/al;
sget-object v0, Lcom/hkmc/Service;->INPUTPOLICY_SERVICE:Ljava/lang/String;
invoke-static {v0}, Landroid/os/ServiceManager;->getService(Ljava/lang/String;)Landroid/os/IBinder;
move-result-object v0
invoke-static {v0}, Lcom/hkmc/server/IHkmcInputPolicyService$Stub;->asInterface(Landroid/os/IBinder;)Lcom/hkmc/server/IHkmcInputPolicyService;
move-result-object v0
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mHkmcInputPolicyService:Lcom/hkmc/server/IHkmcInputPolicyService;
invoke-static {}, Lcom/google/android/projection/sink/d/d;->isSupportWireless()Z
move-result v0
if-eqz v0, :cond_dd
invoke-static {}, Lcom/google/android/projection/protocol/WirelessExplorer;->getInstance()Lcom/google/android/projection/protocol/WirelessExplorer;
move-result-object v0
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mWirelessExplorer:Lcom/google/android/projection/protocol/WirelessExplorer;
:cond_dd
invoke-static {}, Lcom/google/android/projection/sink/d/d;->bG()I
move-result v0
const/16 v3, 0x0
if-lt v0, v3, :cond_ee
new-instance v0, Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
iget-object v3, p0, Lcom/google/android/projection/service/GalConnectionSession;->mContext:Landroid/content/Context;
invoke-direct {v0, v3}, Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;-><init>(Landroid/content/Context;)V
iput-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mGpmNaviTBTManager:Lcom/google/android/projection/sink/navigation/GpmNaviTBTManager;
:cond_ee
iget-object v3, p0, Lcom/google/android/projection/service/GalConnectionSession;->mService:Lcom/google/android/projection/service/GalReceiverService;
invoke-static {}, Lcom/google/android/projection/sink/d/d;->bs()Z
move-result v0
if-eqz v0, :cond_106
move v0, v1
:goto_f7
invoke-virtual {v3, v0}, Lcom/google/android/projection/service/GalReceiverService;->setTouchXScale(F)V
iget-object v0, p0, Lcom/google/android/projection/service/GalConnectionSession;->mService:Lcom/google/android/projection/service/GalReceiverService;
invoke-static {}, Lcom/google/android/projection/sink/d/d;->bs()Z
move-result v3
if-eqz v3, :cond_108
:goto_102
invoke-virtual {v0, v1}, Lcom/google/android/projection/service/GalReceiverService;->setTouchYScale(F)V
return-void
:cond_106
move v0, v2
goto :goto_f7
:cond_108
move v1, v2
goto :goto_102
.end method
