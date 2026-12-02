.class final Lorg/egmp/carplay/ev/app/StartSession;
.super Ljava/lang/Object;
.source "StartSession.java"


# static fields
.field static final AIRPLAY_PORT:I = 0x1b58

.field static final DIPO_INFO:Ljava/lang/String; = "/data/data/com.daudio.app.dipo/files/cpc-airplay"

.field static final HOSTAPD:Ljava/lang/String; = "/data/misc/wifi/hostapd.conf"

.field static final HOTSPOT:Ljava/lang/String; = "wlan0"

.field static final MSG:I = 0x4301


# direct methods
.method private constructor <init>()V
    .registers 1

    .line 23
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static addresses(Ljava/lang/String;)Ljava/util/List;
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            ")",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .line 135
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 137
    :try_start_5
    invoke-static {p0}, Ljava/net/NetworkInterface;->getByName(Ljava/lang/String;)Ljava/net/NetworkInterface;

    move-result-object p0

    if-nez p0, :cond_c

    return-object v0

    .line 138
    :cond_c
    nop

    .line 139
    invoke-virtual {p0}, Ljava/net/NetworkInterface;->getInetAddresses()Ljava/util/Enumeration;

    move-result-object p0

    const/4 v1, 0x0

    :goto_12
    invoke-interface {p0}, Ljava/util/Enumeration;->hasMoreElements()Z

    move-result v2

    if-eqz v2, :cond_43

    .line 140
    invoke-interface {p0}, Ljava/util/Enumeration;->nextElement()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/net/InetAddress;

    invoke-virtual {v2}, Ljava/net/InetAddress;->getHostAddress()Ljava/lang/String;

    move-result-object v3

    const/16 v4, 0x25

    invoke-virtual {v3, v4}, Ljava/lang/String;->indexOf(I)I

    move-result v4

    const/4 v5, 0x0

    if-ltz v4, :cond_2f

    invoke-virtual {v3, v5, v4}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v3

    .line 141
    :cond_2f
    instance-of v4, v2, Ljava/net/Inet6Address;

    if-eqz v4, :cond_3d

    invoke-virtual {v2}, Ljava/net/InetAddress;->isLinkLocalAddress()Z

    move-result v4

    if-eqz v4, :cond_3d

    invoke-interface {v0, v5, v3}, Ljava/util/List;->add(ILjava/lang/Object;)V

    goto :goto_42

    .line 142
    :cond_3d
    instance-of v2, v2, Ljava/net/Inet4Address;

    if-eqz v2, :cond_42

    move-object v1, v3

    .line 143
    :cond_42
    :goto_42
    goto :goto_12

    .line 145
    :cond_43
    if-eqz v1, :cond_50

    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result p0

    if-eqz p0, :cond_50

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_4e
    .catchall {:try_start_5 .. :try_end_4e} :catchall_4f

    goto :goto_50

    .line 146
    :catchall_4f
    move-exception p0

    :cond_50
    :goto_50
    nop

    .line 147
    return-object v0
.end method

.method static apChannel(Lepp/ev/Mod;Landroid/content/Context;)I
    .registers 11

    .line 101
    const/4 v0, -0x1

    :try_start_1
    const-string v1, "wifi"

    invoke-virtual {p1, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p1

    .line 102
    invoke-virtual {p1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v1

    const-string v2, "getWifiApConfiguration"

    const/4 v3, 0x0

    new-array v4, v3, [Ljava/lang/Class;

    invoke-virtual {v1, v2, v4}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    new-array v2, v3, [Ljava/lang/Object;

    invoke-virtual {v1, p1, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    .line 103
    if-nez p1, :cond_1d

    return v0

    .line 104
    :cond_1d
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    .line 105
    invoke-virtual {p1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/Class;->getFields()[Ljava/lang/reflect/Field;

    move-result-object v2

    array-length v4, v2

    const/4 v5, -0x1

    :goto_2c
    if-ge v3, v4, :cond_66

    aget-object v6, v2, v3

    .line 106
    invoke-virtual {v6}, Ljava/lang/reflect/Field;->getName()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/String;->toLowerCase()Ljava/lang/String;

    move-result-object v7

    const-string v8, "channel"

    invoke-virtual {v7, v8}, Ljava/lang/String;->indexOf(Ljava/lang/String;)I

    move-result v7

    if-gez v7, :cond_41

    goto :goto_63

    .line 107
    :cond_41
    invoke-virtual {v6}, Ljava/lang/reflect/Field;->getName()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v1, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v7

    const/16 v8, 0x20

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    .line 108
    if-gez v5, :cond_63

    invoke-virtual {v6}, Ljava/lang/reflect/Field;->getType()Ljava/lang/Class;

    move-result-object v7

    sget-object v8, Ljava/lang/Integer;->TYPE:Ljava/lang/Class;

    if-ne v7, v8, :cond_63

    invoke-virtual {v6, p1}, Ljava/lang/reflect/Field;->getInt(Ljava/lang/Object;)I

    move-result v6

    if-lez v6, :cond_63

    const/16 v7, 0xff

    if-gt v6, v7, :cond_63

    move v5, v6

    .line 105
    :cond_63
    :goto_63
    add-int/lit8 v3, v3, 0x1

    goto :goto_2c

    .line 110
    :cond_66
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "CarPlayStart AP channel fields: "

    invoke-virtual {p1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->length()I

    move-result v2

    if-lez v2, :cond_80

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v1

    goto :goto_82

    :cond_80
    const-string v1, "none"

    :goto_82
    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v1, " -> "

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lepp/ev/Mod;->log(Ljava/lang/String;)V
    :try_end_97
    .catchall {:try_start_1 .. :try_end_97} :catchall_98

    .line 111
    return v5

    .line 112
    :catchall_98
    move-exception p0

    return v0
.end method

.method static build(Lepp/ev/Mod;Landroid/content/Context;Ljava/lang/String;)[B
    .registers 24

    .line 67
    move-object/from16 v1, p0

    .line 68
    const-string v0, "/data/data/com.daudio.app.dipo/files/cpc-airplay"

    invoke-static {v0}, Lorg/egmp/carplay/ev/app/StartSession;->lines(Ljava/lang/String;)Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    const/4 v2, 0x0

    move-object v10, v2

    move-object v14, v10

    move-object v15, v14

    :goto_10
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    const/4 v4, 0x3

    if-eqz v3, :cond_48

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    .line 69
    const-string v5, "pi="

    invoke-virtual {v3, v5}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_2a

    invoke-virtual {v3, v4}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v10

    goto :goto_47

    .line 70
    :cond_2a
    const-string v4, "deviceID="

    invoke-virtual {v3, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_39

    const/16 v4, 0x9

    invoke-virtual {v3, v4}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v14

    goto :goto_47

    .line 71
    :cond_39
    const-string v4, "sourceVersion="

    invoke-virtual {v3, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_47

    const/16 v4, 0xe

    invoke-virtual {v3, v4}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v15

    .line 72
    :cond_47
    :goto_47
    goto :goto_10

    .line 73
    :cond_48
    if-eqz v10, :cond_14f

    if-nez v14, :cond_4e

    goto/16 :goto_14f

    .line 74
    :cond_4e
    invoke-static/range {p1 .. p1}, Lorg/egmp/carplay/ev/app/StartSession;->hotspot(Landroid/content/Context;)[Ljava/lang/String;

    move-result-object v16

    .line 75
    if-nez v16, :cond_5a

    const-string v0, "CarPlayStart off: no hotspot configuration"

    invoke-virtual {v1, v0}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    return-object v2

    .line 77
    :cond_5a
    invoke-static {}, Lorg/egmp/carplay/ev/app/StartSession;->channel()I

    move-result v0

    .line 78
    if-gez v0, :cond_64

    invoke-static/range {p0 .. p1}, Lorg/egmp/carplay/ev/app/StartSession;->apChannel(Lepp/ev/Mod;Landroid/content/Context;)I

    move-result v0

    .line 79
    :cond_64
    const/4 v3, 0x0

    if-gez v0, :cond_69

    const/4 v13, 0x0

    goto :goto_6a

    :cond_69
    move v13, v0

    .line 82
    :goto_6a
    const-string v0, "wlan0"

    invoke-static {v0}, Lorg/egmp/carplay/ev/app/StartSession;->addresses(Ljava/lang/String;)Ljava/util/List;

    move-result-object v12

    .line 83
    nop

    .line 84
    const-string v0, ":"

    move-object/from16 v5, p2

    invoke-virtual {v5, v0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v0

    .line 85
    array-length v5, v0

    const/16 v17, 0x1

    const-wide/16 v6, 0x0

    if-ne v5, v4, :cond_99

    aget-object v4, v0, v3

    invoke-virtual {v4}, Ljava/lang/String;->length()I

    move-result v4

    if-lez v4, :cond_99

    :try_start_88
    aget-object v4, v0, v17

    invoke-static {v4}, Ljava/lang/Long;->parseLong(Ljava/lang/String;)J

    move-result-wide v6

    aget-object v4, v0, v3

    const/4 v5, 0x2

    aget-object v2, v0, v5
    :try_end_93
    .catch Ljava/lang/NumberFormatException; {:try_start_88 .. :try_end_93} :catch_95

    move-object v0, v4

    goto :goto_97

    :catch_95
    move-exception v0

    move-object v0, v2

    :goto_97
    move-wide v8, v6

    goto :goto_9b

    .line 86
    :cond_99
    move-object v0, v2

    move-wide v8, v6

    :goto_9b
    aget-object v3, v16, v3

    aget-object v4, v16, v17

    const/4 v7, -0x1

    const/16 v11, 0x1b58

    move v5, v13

    move-object v6, v12

    move-wide/from16 p1, v8

    move v8, v11

    move-object v9, v14

    move-object v11, v15

    move-object/from16 v18, v12

    move-object v12, v2

    move/from16 v19, v13

    move-object v13, v0

    move-object/from16 v20, v2

    move-object v1, v14

    move-object v2, v15

    move-wide/from16 v14, p1

    invoke-static/range {v3 .. v15}, Lorg/egmp/carplay/ev/app/StartSession;->encode(Ljava/lang/String;Ljava/lang/String;ILjava/util/List;IILjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)[B

    move-result-object v3

    .line 87
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    const-string v5, "CarPlayStart armed: "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    array-length v5, v3

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v4

    const-string v5, " B, Wi-Fi set (passphrase "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    aget-object v5, v16, v17

    invoke-virtual {v5}, Ljava/lang/String;->length()I

    move-result v5

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v4

    const-string v5, " chars), channel "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    move/from16 v5, v19

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v4

    const-string v5, ", addresses "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    move-object/from16 v5, v18

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    move-result-object v4

    const-string v5, ", port "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    const/16 v5, 0x1b58

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v4

    const-string v5, ", deviceID "

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v4, ", sourceVersion "

    invoke-virtual {v1, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    .line 88
    if-eqz v0, :cond_13f

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, ", theme asset "

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, " v"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    move-wide/from16 v6, p1

    invoke-virtual {v0, v6, v7}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, " sdk "

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    move-object/from16 v2, v20

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_141

    :cond_13f
    const-string v0, ", no theme"

    :goto_141
    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 87
    move-object/from16 v1, p0

    invoke-virtual {v1, v0}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    .line 89
    return-object v3

    .line 73
    :cond_14f
    :goto_14f
    const-string v0, "CarPlayStart off: no AirPlay identity from cp-climate yet (/data/data/com.daudio.app.dipo/files/cpc-airplay); it\'s saved at the next CarPlay session"

    invoke-virtual {v1, v0}, Lepp/ev/Mod;->log(Ljava/lang/String;)V

    return-object v2
.end method

.method static channel()I
    .registers 5

    .line 94
    nop

    .line 95
    const-string v0, "/data/misc/wifi/hostapd.conf"

    invoke-static {v0}, Lorg/egmp/carplay/ev/app/StartSession;->lines(Ljava/lang/String;)Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    const/4 v1, -0x1

    const/4 v2, -0x1

    :cond_d
    :goto_d
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_33

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/lang/String;

    const-string v4, "channel="

    invoke-virtual {v3, v4}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_d

    const/16 v2, 0x8

    :try_start_23
    invoke-virtual {v3, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v2
    :try_end_2f
    .catch Ljava/lang/NumberFormatException; {:try_start_23 .. :try_end_2f} :catch_30

    goto :goto_d

    :catch_30
    move-exception v2

    const/4 v2, -0x1

    goto :goto_d

    .line 96
    :cond_33
    const/16 v0, 0xff

    if-le v2, v0, :cond_38

    goto :goto_39

    :cond_38
    move v1, v2

    :goto_39
    return v1
.end method

.method static encode(Ljava/lang/String;Ljava/lang/String;ILjava/util/List;IILjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;J)[B
    .registers 24
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "I",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;II",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "J)[B"
        }
    .end annotation

    .line 28
    move v0, p2

    move v1, p4

    move/from16 v2, p5

    new-instance v3, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v3}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 29
    const/4 v4, 0x0

    if-eqz p0, :cond_13

    invoke-static {p0}, Lorg/egmp/carplay/ev/app/StartSession;->str(Ljava/lang/String;)[B

    move-result-object v5

    invoke-static {v3, v4, v5}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 30
    :cond_13
    const/4 v5, 0x1

    if-eqz p1, :cond_1d

    invoke-static {p1}, Lorg/egmp/carplay/ev/app/StartSession;->str(Ljava/lang/String;)[B

    move-result-object v6

    invoke-static {v3, v5, v6}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 31
    :cond_1d
    const/4 v6, 0x2

    if-ltz v0, :cond_28

    new-array v7, v5, [B

    int-to-byte v0, v0

    aput-byte v0, v7, v4

    invoke-static {v3, v6, v7}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 32
    :cond_28
    new-instance v0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v0}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 33
    invoke-interface {p3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v7

    :goto_31
    invoke-interface {v7}, Ljava/util/Iterator;->hasNext()Z

    move-result v8

    if-eqz v8, :cond_46

    invoke-interface {v7}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v8

    check-cast v8, Ljava/lang/String;

    invoke-static {v8}, Lorg/egmp/carplay/ev/app/StartSession;->str(Ljava/lang/String;)[B

    move-result-object v8

    array-length v9, v8

    invoke-virtual {v0, v8, v4, v9}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_31

    .line 34
    :cond_46
    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v0

    const/4 v7, 0x3

    invoke-static {v3, v7, v0}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 35
    const/4 v0, 0x4

    if-ltz v1, :cond_59

    new-array v8, v5, [B

    int-to-byte v1, v1

    aput-byte v1, v8, v4

    invoke-static {v3, v0, v8}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 36
    :cond_59
    new-instance v1, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v1}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 37
    invoke-virtual {v3}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v3

    invoke-static {v1, v5, v3}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 38
    if-ltz v2, :cond_6f

    int-to-long v2, v2

    invoke-static {v2, v3}, Lorg/egmp/carplay/ev/app/StartSession;->u32(J)[B

    move-result-object v2

    invoke-static {v1, v6, v2}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 39
    :cond_6f
    if-eqz p6, :cond_78

    invoke-static/range {p6 .. p6}, Lorg/egmp/carplay/ev/app/StartSession;->str(Ljava/lang/String;)[B

    move-result-object v2

    invoke-static {v1, v7, v2}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 40
    :cond_78
    if-eqz p7, :cond_81

    invoke-static/range {p7 .. p7}, Lorg/egmp/carplay/ev/app/StartSession;->str(Ljava/lang/String;)[B

    move-result-object v2

    invoke-static {v1, v0, v2}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 41
    :cond_81
    const/4 v2, 0x5

    if-eqz p8, :cond_8b

    invoke-static/range {p8 .. p8}, Lorg/egmp/carplay/ev/app/StartSession;->str(Ljava/lang/String;)[B

    move-result-object v3

    invoke-static {v1, v2, v3}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 42
    :cond_8b
    const/4 v3, 0x6

    if-eqz p9, :cond_95

    invoke-static/range {p9 .. p9}, Lorg/egmp/carplay/ev/app/StartSession;->str(Ljava/lang/String;)[B

    move-result-object v8

    invoke-static {v1, v3, v8}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 43
    :cond_95
    if-eqz p10, :cond_b2

    .line 44
    new-instance v8, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v8}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 45
    invoke-static/range {p10 .. p10}, Lorg/egmp/carplay/ev/app/StartSession;->str(Ljava/lang/String;)[B

    move-result-object v9

    invoke-static {v8, v4, v9}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    invoke-static/range {p11 .. p12}, Lorg/egmp/carplay/ev/app/StartSession;->u32(J)[B

    move-result-object v9

    invoke-static {v8, v5, v9}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 46
    const/4 v9, 0x7

    invoke-virtual {v8}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v8

    invoke-static {v1, v9, v8}, Lorg/egmp/carplay/ev/app/StartSession;->param(Ljava/io/ByteArrayOutputStream;I[B)V

    .line 48
    :cond_b2
    invoke-virtual {v1}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v1

    array-length v8, v1

    add-int/2addr v8, v3

    .line 49
    new-array v9, v8, [B

    .line 50
    const/16 v10, 0x40

    aput-byte v10, v9, v4

    aput-byte v10, v9, v5

    shr-int/lit8 v10, v8, 0x8

    int-to-byte v10, v10

    aput-byte v10, v9, v6

    int-to-byte v6, v8

    aput-byte v6, v9, v7

    const/16 v6, 0x43

    aput-byte v6, v9, v0

    aput-byte v5, v9, v2

    .line 51
    array-length v0, v1

    invoke-static {v1, v4, v9, v3, v0}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    .line 52
    return-object v9
.end method

.method private static field(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;
    .registers 4

    .line 128
    const/4 v0, 0x0

    :try_start_1
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v1

    invoke-virtual {v1, p1}, Ljava/lang/Class;->getField(Ljava/lang/String;)Ljava/lang/reflect/Field;

    move-result-object p1

    invoke-virtual {p1, p0}, Ljava/lang/reflect/Field;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    instance-of p1, p0, Ljava/lang/String;

    if-eqz p1, :cond_1d

    move-object p1, p0

    check-cast p1, Ljava/lang/String;

    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result p1

    if-lez p1, :cond_1d

    check-cast p0, Ljava/lang/String;
    :try_end_1c
    .catchall {:try_start_1 .. :try_end_1c} :catchall_1e

    move-object v0, p0

    :cond_1d
    return-object v0

    .line 129
    :catchall_1e
    move-exception p0

    return-object v0
.end method

.method static hotspot(Landroid/content/Context;)[Ljava/lang/String;
    .registers 6

    .line 118
    const/4 v0, 0x0

    :try_start_1
    const-string v1, "wifi"

    invoke-virtual {p0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p0

    .line 119
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v1

    const-string v2, "getWifiApConfiguration"

    const/4 v3, 0x0

    new-array v4, v3, [Ljava/lang/Class;

    invoke-virtual {v1, v2, v4}, Ljava/lang/Class;->getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;

    move-result-object v1

    new-array v2, v3, [Ljava/lang/Object;

    invoke-virtual {v1, p0, v2}, Ljava/lang/reflect/Method;->invoke(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    .line 120
    if-nez p0, :cond_1d

    return-object v0

    .line 121
    :cond_1d
    const-string v1, "ConnectivitySSID"

    invoke-static {p0, v1}, Lorg/egmp/carplay/ev/app/StartSession;->field(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    const-string v2, "ConnectivityPSK"

    invoke-static {p0, v2}, Lorg/egmp/carplay/ev/app/StartSession;->field(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 122
    if-nez v1, :cond_35

    const-string v1, "SSID"

    invoke-static {p0, v1}, Lorg/egmp/carplay/ev/app/StartSession;->field(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-static {v1}, Lorg/egmp/carplay/ev/app/StartSession;->unquote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    .line 123
    :cond_35
    if-nez v2, :cond_41

    const-string v2, "preSharedKey"

    invoke-static {p0, v2}, Lorg/egmp/carplay/ev/app/StartSession;->field(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lorg/egmp/carplay/ev/app/StartSession;->unquote(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 124
    :cond_41
    if-eqz v1, :cond_4e

    if-eqz v2, :cond_4e

    const/4 p0, 0x2

    new-array p0, p0, [Ljava/lang/String;

    aput-object v1, p0, v3

    const/4 v1, 0x1

    aput-object v2, p0, v1
    :try_end_4d
    .catchall {:try_start_1 .. :try_end_4d} :catchall_4f

    move-object v0, p0

    :cond_4e
    return-object v0

    .line 125
    :catchall_4f
    move-exception p0

    return-object v0
.end method

.method static lines(Ljava/lang/String;)Ljava/util/List;
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            ")",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .line 150
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 151
    new-instance v1, Ljava/io/File;

    invoke-direct {v1, p0}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1}, Ljava/io/File;->canRead()Z

    move-result v1

    if-nez v1, :cond_11

    return-object v0

    .line 152
    :cond_11
    :try_start_11
    new-instance v1, Ljava/io/BufferedReader;

    new-instance v2, Ljava/io/FileReader;

    invoke-direct {v2, p0}, Ljava/io/FileReader;-><init>(Ljava/lang/String;)V

    invoke-direct {v1, v2}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V
    :try_end_1b
    .catchall {:try_start_11 .. :try_end_1b} :catchall_2e

    :goto_1b
    :try_start_1b
    invoke-virtual {v1}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object p0

    if-eqz p0, :cond_25

    invoke-interface {v0, p0}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_24
    .catchall {:try_start_1b .. :try_end_24} :catchall_29

    goto :goto_1b

    :cond_25
    :try_start_25
    invoke-virtual {v1}, Ljava/io/BufferedReader;->close()V

    goto :goto_2f

    :catchall_29
    move-exception p0

    invoke-virtual {v1}, Ljava/io/BufferedReader;->close()V

    throw p0
    :try_end_2e
    .catchall {:try_start_25 .. :try_end_2e} :catchall_2e

    .line 153
    :catchall_2e
    move-exception p0

    :goto_2f
    nop

    .line 154
    return-object v0
.end method

.method private static param(Ljava/io/ByteArrayOutputStream;I[B)V
    .registers 5

    .line 55
    array-length v0, p2

    add-int/lit8 v0, v0, 0x4

    .line 56
    shr-int/lit8 v1, v0, 0x8

    invoke-virtual {p0, v1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    invoke-virtual {p0, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    shr-int/lit8 v0, p1, 0x8

    invoke-virtual {p0, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    const/4 p1, 0x0

    array-length v0, p2

    invoke-virtual {p0, p2, p1, v0}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    .line 57
    return-void
.end method

.method private static str(Ljava/lang/String;)[B
    .registers 4

    .line 59
    :try_start_0
    const-string v0, "UTF-8"

    invoke-virtual {p0, v0}, Ljava/lang/String;->getBytes(Ljava/lang/String;)[B

    move-result-object p0

    array-length v0, p0

    add-int/lit8 v0, v0, 0x1

    new-array v0, v0, [B

    array-length v1, p0

    const/4 v2, 0x0

    invoke-static {p0, v2, v0, v2, v1}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V
    :try_end_10
    .catch Ljava/io/UnsupportedEncodingException; {:try_start_0 .. :try_end_10} :catch_11

    return-object v0

    .line 60
    :catch_11
    move-exception p0

    new-instance v0, Ljava/lang/IllegalStateException;

    invoke-direct {v0, p0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/Throwable;)V

    throw v0
.end method

.method private static u32(J)[B
    .registers 5

    .line 62
    const/4 v0, 0x4

    new-array v0, v0, [B

    const/16 v1, 0x18

    shr-long v1, p0, v1

    long-to-int v2, v1

    int-to-byte v1, v2

    const/4 v2, 0x0

    aput-byte v1, v0, v2

    const/16 v1, 0x10

    shr-long v1, p0, v1

    long-to-int v2, v1

    int-to-byte v1, v2

    const/4 v2, 0x1

    aput-byte v1, v0, v2

    const/16 v1, 0x8

    shr-long v1, p0, v1

    long-to-int v2, v1

    int-to-byte v1, v2

    const/4 v2, 0x2

    aput-byte v1, v0, v2

    long-to-int p1, p0

    int-to-byte p0, p1

    const/4 p1, 0x3

    aput-byte p0, v0, p1

    return-object v0
.end method

.method private static unquote(Ljava/lang/String;)Ljava/lang/String;
    .registers 3

    .line 131
    if-eqz p0, :cond_21

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/4 v1, 0x2

    if-lt v0, v1, :cond_21

    const-string v0, "\""

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_21

    invoke-virtual {p0, v0}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_21

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v0

    const/4 v1, 0x1

    sub-int/2addr v0, v1

    invoke-virtual {p0, v1, v0}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object p0

    :cond_21
    return-object p0
.end method

.method static watch(Lepp/ev/Mod;Landroid/content/Context;Ljava/lang/String;Ljava/util/List;)V
    .registers 14
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lepp/ev/Mod;",
            "Landroid/content/Context;",
            "Ljava/lang/String;",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;)V"
        }
    .end annotation

    .line 161
    const-string v0, "carplay_theme_alt"

    const-string v1, "off"

    invoke-virtual {p0, v0, v1}, Lepp/ev/Mod;->settingString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v7

    .line 162
    const-string v0, ":"

    invoke-virtual {v7, v0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v0

    array-length v0, v0

    const/4 v1, 0x3

    const/4 v8, 0x1

    if-ne v0, v1, :cond_1f

    invoke-virtual {v7, p2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_1f

    const/4 v6, 0x1

    goto :goto_21

    :cond_1f
    const/4 v0, 0x0

    const/4 v6, 0x0

    .line 163
    :goto_21
    new-instance v0, Ljava/lang/Thread;

    new-instance v9, Lorg/egmp/carplay/ev/app/StartSession$1;

    move-object v1, v9

    move-object v2, p3

    move-object v3, p2

    move-object v4, p0

    move-object v5, p1

    invoke-direct/range {v1 .. v7}, Lorg/egmp/carplay/ev/app/StartSession$1;-><init>(Ljava/util/List;Ljava/lang/String;Lepp/ev/Mod;Landroid/content/Context;ZLjava/lang/String;)V

    const-string p0, "CarPlayStart"

    invoke-direct {v0, v9, p0}, Ljava/lang/Thread;-><init>(Ljava/lang/Runnable;Ljava/lang/String;)V

    .line 193
    invoke-virtual {v0, v8}, Ljava/lang/Thread;->setDaemon(Z)V

    invoke-virtual {v0}, Ljava/lang/Thread;->start()V

    .line 194
    return-void
.end method
