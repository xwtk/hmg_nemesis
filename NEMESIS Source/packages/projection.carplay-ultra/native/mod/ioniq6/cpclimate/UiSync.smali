.class final Lioniq6/cpclimate/UiSync;
.super Ljava/lang/Object;
.source "UiSync.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lioniq6/cpclimate/UiSync$Layout;
    }
.end annotation


# static fields
.field static final ALLOW_LAYOUT_CHANGE:J = 0x11L

.field static final APPEARANCE_PREFERENCE_CHANGE:J = 0x13L

.field static final COMMAND:J = 0x2L

.field static final COMMAND_ACK:J = 0x3L

.field static final DARK:J = 0x1L

.field static final FOCUS_TOKEN:J = 0x1267L

.field static final GIVE_FOCUS:J = 0x7L

.field static final LIGHT:J = 0x0L

.field static final PALETTE_CHANGE:J = 0x10L

.field static final REQUEST_FOCUS:J = 0x8L

.field static final REQUEST_LAYOUT:J = 0x5L

.field static final RESET:J = 0x0L

.field static final RESET_COMPLETE:J = 0x1L

.field static final START_LAYOUT_TRANSITION:J = 0x3L

.field static final THEME_LAYOUTS:[Lioniq6/cpclimate/UiSync$Layout;

.field static final VERSION:J = 0x2L


# instance fields
.field awaitingResetComplete:Z

.field final choices:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field lastRx:J

.field light:Z

.field nextTx:J

.field panel:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/Object;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation
.end field

.field phoneId:Ljava/lang/Object;

.field ready:Z

.field session:J

.field version:J

.field wanted:Lioniq6/cpclimate/UiSync$Layout;


# direct methods
.method static constructor <clinit>()V
    .registers 13

    const/4 v0, 0x6

    .line 36
    new-array v0, v0, [Lioniq6/cpclimate/UiSync$Layout;

    new-instance v1, Lioniq6/cpclimate/UiSync$Layout;

    const-string v5, "F0786093-7DEF-5F93-A171-2839E58C7EB4"

    const-string v6, "2B28C705-6563-5F11-8867-2AAEC2FC0555"

    const-string v2, "Modular"

    const-string v3, "0D38B526-1271-575D-8A92-393A86B718F9"

    const-string v4, "blue"

    invoke-direct/range {v1 .. v6}, Lioniq6/cpclimate/UiSync$Layout;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    const/4 v2, 0x0

    aput-object v1, v0, v2

    new-instance v3, Lioniq6/cpclimate/UiSync$Layout;

    const-string v7, "BC653D68-76F1-5FC2-B2D5-2F1B78E72C90"

    const-string v8, "5B5182A0-F0F6-5A8E-B108-D625D0FDC01B"

    const-string v4, "DigiRing"

    const-string v5, "8BC9ABB1-CB20-595E-92BF-D8F099BF3515"

    const-string v6, "green"

    invoke-direct/range {v3 .. v8}, Lioniq6/cpclimate/UiSync$Layout;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    const/4 v1, 0x1

    aput-object v3, v0, v1

    new-instance v4, Lioniq6/cpclimate/UiSync$Layout;

    const-string v8, "0B64D0E5-D130-5269-A668-DBF46FEBB017"

    const-string v9, "E5F49B90-ADDE-5E2B-8995-66A7C2D0E92F"

    const-string v5, "DigiBand"

    const-string v6, "1B54747B-5609-52E0-A1DD-9CC8EF0B11BE"

    const-string v7, "starlight"

    invoke-direct/range {v4 .. v9}, Lioniq6/cpclimate/UiSync$Layout;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    const/4 v1, 0x2

    aput-object v4, v0, v1

    new-instance v5, Lioniq6/cpclimate/UiSync$Layout;

    const-string v9, "9A37CE0F-197C-5087-8734-466801532847"

    const-string v10, "8ADC3266-A892-5C79-AB5E-6FC2B95794B4"

    const-string v6, "DigiBandTicks"

    const-string v7, "1B0484EC-1933-524D-80F8-2FC1FC7B4B2D"

    const-string v8, "orange"

    invoke-direct/range {v5 .. v10}, Lioniq6/cpclimate/UiSync$Layout;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    const/4 v1, 0x3

    aput-object v5, v0, v1

    new-instance v6, Lioniq6/cpclimate/UiSync$Layout;

    const-string v10, "1839387C-CF95-5D87-B686-7E8501ECE674"

    const-string v11, "2C9F5C1F-EA6C-51CA-9AAE-68DA4021DB00"

    const-string v7, "MapsMedia"

    const-string v8, "DB7C6944-5DFF-58DF-94E9-91006781FA93"

    const-string v9, "vibrant"

    invoke-direct/range {v6 .. v11}, Lioniq6/cpclimate/UiSync$Layout;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    const/4 v1, 0x4

    aput-object v6, v0, v1

    new-instance v7, Lioniq6/cpclimate/UiSync$Layout;

    const-string v11, "D6E7BC4C-744C-5944-BA96-8F578A31ED6D"

    const-string v12, "8D56ED3C-CA1D-5110-B846-EC79FF4A2A93"

    const-string v8, "Cobranded"

    const-string v9, "6C45CC47-EC01-527A-B40D-1316AA9C936F"

    const-string v10, "custom"

    invoke-direct/range {v7 .. v12}, Lioniq6/cpclimate/UiSync$Layout;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    const/4 v1, 0x5

    aput-object v7, v0, v1

    sput-object v0, Lioniq6/cpclimate/UiSync;->THEME_LAYOUTS:[Lioniq6/cpclimate/UiSync$Layout;

    return-void
.end method

.method constructor <init>()V
    .registers 2

    .line 16
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 66
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/UiSync;->panel:Ljava/util/Map;

    .line 68
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/UiSync;->choices:Ljava/util/List;

    return-void
.end method

.method static command(JLjava/lang/String;Ljava/lang/Object;)Ljava/util/Map;
    .registers 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 189
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 190
    invoke-interface {v0, p2, p3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 191
    new-instance p2, Ljava/util/LinkedHashMap;

    invoke-direct {p2}, Ljava/util/LinkedHashMap;-><init>()V

    .line 192
    const-string p3, "type"

    invoke-static {p0, p1}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p0

    invoke-interface {p2, p3, p0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 193
    const-string p0, "data"

    invoke-interface {p2, p0, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-object p2
.end method

.method static describe([B)Ljava/lang/String;
    .registers 7

    .line 216
    const-string v0, "data"

    .line 0
    const-string v1, " command "

    .line 216
    :try_start_4
    invoke-static {p0}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/Map;

    .line 217
    invoke-interface {v2, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, [B

    invoke-static {v3}, Lioniq6/cpclimate/Bplist;->decode([B)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/Map;

    .line 218
    invoke-interface {v3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    instance-of v4, v4, [B

    if-eqz v4, :cond_29

    invoke-interface {v3, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, [B

    invoke-static {v4}, Lioniq6/cpclimate/Bplist;->decode([B)Ljava/lang/Object;

    move-result-object v4

    goto :goto_2a

    :cond_29
    const/4 v4, 0x0

    .line 219
    :goto_2a
    new-instance v5, Ljava/util/LinkedHashMap;

    invoke-direct {v5, v3}, Ljava/util/LinkedHashMap;-><init>(Ljava/util/Map;)V

    .line 220
    invoke-interface {v5, v0}, Ljava/util/Map;->remove(Ljava/lang/Object;)Ljava/lang/Object;

    .line 221
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    array-length v3, p0

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v3, " B for "

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v3, "displayUUID"

    invoke-interface {v2, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v2, ": "

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    if-eqz v4, :cond_60

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    goto :goto_62

    :cond_60
    const-string v1, ""

    :goto_62
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0
    :try_end_69
    .catch Ljava/lang/RuntimeException; {:try_start_4 .. :try_end_69} :catch_6a

    return-object p0

    .line 223
    :catch_6a
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    array-length v1, p0

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v1, " B "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    array-length v1, p0

    const/16 v2, 0x40

    invoke-static {v1, v2}, Ljava/lang/Math;->min(II)I

    move-result v1

    const/4 v2, 0x0

    invoke-static {p0, v2, v1}, Lioniq6/cpclimate/UiSyncChannel;->hex([BII)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static layout(Ljava/lang/String;)Lioniq6/cpclimate/UiSync$Layout;
    .registers 7

    .line 53
    const-string v0, "off"

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_a

    const/4 p0, 0x0

    return-object p0

    .line 54
    :cond_a
    sget-object v0, Lioniq6/cpclimate/UiSync;->THEME_LAYOUTS:[Lioniq6/cpclimate/UiSync$Layout;

    array-length v1, v0

    const/4 v2, 0x0

    const/4 v3, 0x0

    :goto_f
    if-ge v3, v1, :cond_1f

    aget-object v4, v0, v3

    iget-object v5, v4, Lioniq6/cpclimate/UiSync$Layout;->name:Ljava/lang/String;

    invoke-virtual {v5, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_1c

    return-object v4

    :cond_1c
    add-int/lit8 v3, v3, 0x1

    goto :goto_f

    .line 55
    :cond_1f
    sget-object p0, Lioniq6/cpclimate/UiSync;->THEME_LAYOUTS:[Lioniq6/cpclimate/UiSync$Layout;

    aget-object p0, p0, v2

    return-object p0
.end method

.method private orLast(Ljava/lang/Object;)J
    .registers 4

    .line 133
    invoke-static {p1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object p1

    if-nez p1, :cond_9

    .line 134
    iget-wide v0, p0, Lioniq6/cpclimate/UiSync;->lastRx:J

    return-wide v0

    :cond_9
    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v0

    return-wide v0
.end method

.method static requestLayout(Lioniq6/cpclimate/UiSync$Layout;J)Ljava/util/Map;
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Lioniq6/cpclimate/UiSync$Layout;",
            "J)",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;"
        }
    .end annotation

    .line 173
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 174
    iget-object v1, p0, Lioniq6/cpclimate/UiSync$Layout;->zone:Ljava/lang/String;

    iget-object v2, p0, Lioniq6/cpclimate/UiSync$Layout;->component:Ljava/lang/String;

    invoke-interface {v0, v1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 175
    new-instance v1, Ljava/util/LinkedHashMap;

    invoke-direct {v1}, Ljava/util/LinkedHashMap;-><init>()V

    .line 176
    const-string v2, "layoutID"

    iget-object v3, p0, Lioniq6/cpclimate/UiSync$Layout;->id:Ljava/lang/String;

    invoke-interface {v1, v2, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 177
    const-string v2, "paletteID"

    iget-object p0, p0, Lioniq6/cpclimate/UiSync$Layout;->palette:Ljava/lang/String;

    invoke-interface {v1, v2, p0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 178
    const-string p0, "appearanceMode"

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-interface {v1, p0, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 179
    const-string p0, "fadeInNewLayout"

    sget-object p1, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-interface {v1, p0, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 180
    const-string p0, "fadeOutOldLayout"

    sget-object p1, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    invoke-interface {v1, p0, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 181
    const-string p0, "activeComponents"

    invoke-interface {v1, p0, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 182
    new-instance p0, Ljava/util/LinkedHashMap;

    invoke-direct {p0}, Ljava/util/LinkedHashMap;-><init>()V

    const-wide/16 p1, 0x5

    .line 183
    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    const-string p2, "type"

    invoke-interface {p0, p2, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 184
    const-string p1, "data"

    invoke-interface {p0, p1, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-object p0
.end method

.method private withId(Ljava/util/Map;)V
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;)V"
        }
    .end annotation

    .line 168
    iget-object v0, p0, Lioniq6/cpclimate/UiSync;->phoneId:Ljava/lang/Object;

    if-eqz v0, :cond_9

    const-string v1, "id"

    invoke-interface {p1, v1, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_9
    return-void
.end method


# virtual methods
.method followPhone(Ljava/util/Map;)Z
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;)Z"
        }
    .end annotation

    .line 140
    const-string v0, "data"

    invoke-interface {p1, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    .line 141
    instance-of v1, p1, [B

    const/4 v2, 0x0

    if-nez v1, :cond_c

    return v2

    .line 144
    :cond_c
    :try_start_c
    check-cast p1, [B

    invoke-static {p1}, Lioniq6/cpclimate/Bplist;->decode([B)Ljava/lang/Object;

    move-result-object p1
    :try_end_12
    .catch Ljava/lang/IllegalArgumentException; {:try_start_c .. :try_end_12} :catch_123

    .line 148
    instance-of v1, p1, Ljava/util/Map;

    if-nez v1, :cond_17

    return v2

    .line 149
    :cond_17
    check-cast p1, Ljava/util/Map;

    .line 150
    invoke-interface {p1, v0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    .line 151
    instance-of v1, v0, Ljava/util/Map;

    if-eqz v1, :cond_24

    check-cast v0, Ljava/util/Map;

    goto :goto_29

    :cond_24
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 152
    :goto_29
    const-string v1, "type"

    invoke-interface {p1, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    invoke-static {p1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object p1

    if-nez p1, :cond_36

    return v2

    .line 154
    :cond_36
    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v3

    const-wide/16 v5, 0x3

    cmp-long v1, v3, v5

    if-nez v1, :cond_85

    const-string v1, "layoutID"

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    instance-of v3, v3, Ljava/lang/String;

    if-eqz v3, :cond_85

    .line 155
    iget-object p1, p0, Lioniq6/cpclimate/UiSync;->choices:Ljava/util/List;

    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "layout "

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v1, "paletteID"

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    instance-of v4, v4, Ljava/lang/String;

    if-eqz v4, :cond_77

    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, " palette "

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_79

    :cond_77
    const-string v0, ""

    :goto_79
    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {p1, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto/16 :goto_123

    .line 156
    :cond_85
    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v3

    const-wide/16 v5, 0x10

    cmp-long v1, v3, v5

    if-nez v1, :cond_c7

    const-string v1, "layoutIdentifier"

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    instance-of v3, v3, Ljava/lang/String;

    if-eqz v3, :cond_c7

    const-string v3, "paletteIdentifier"

    invoke-interface {v0, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    instance-of v4, v4, Ljava/lang/String;

    if-eqz v4, :cond_c7

    .line 157
    iget-object p1, p0, Lioniq6/cpclimate/UiSync;->choices:Ljava/util/List;

    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, "palette "

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-interface {v0, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v3, " of layout "

    invoke-virtual {v4, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {p1, v0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_123

    .line 158
    :cond_c7
    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v3

    const-wide/16 v5, 0x13

    cmp-long v1, v3, v5

    if-nez v1, :cond_117

    .line 159
    const-string p1, "preference"

    invoke-interface {v0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    invoke-static {p1}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object p1

    if-eqz p1, :cond_123

    .line 160
    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v0

    const-wide/16 v3, 0x0

    cmp-long v5, v0, v3

    if-ltz v5, :cond_123

    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v0

    const-wide/16 v5, 0x2

    cmp-long v7, v0, v5

    if-gtz v7, :cond_123

    iget-object v0, p0, Lioniq6/cpclimate/UiSync;->choices:Ljava/util/List;

    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v5

    cmp-long v1, v5, v3

    if-nez v1, :cond_fe

    const-string p1, "automatic"

    goto :goto_10d

    :cond_fe
    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v3

    const-wide/16 v5, 0x1

    cmp-long p1, v3, v5

    if-nez p1, :cond_10b

    const-string p1, "light"

    goto :goto_10d

    :cond_10b
    const-string p1, "dark"

    :goto_10d
    const-string v1, "appearance "

    invoke-virtual {v1, p1}, Ljava/lang/String;->concat(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-interface {v0, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_123

    .line 161
    :cond_117
    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v0

    const-wide/16 v3, 0x8

    cmp-long p1, v0, v3

    if-nez p1, :cond_123

    const/4 p1, 0x1

    return p1

    :catch_123
    :cond_123
    :goto_123
    return v2
.end method

.method handle([B)Ljava/util/List;
    .registers 24
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([B)",
            "Ljava/util/List<",
            "[B>;"
        }
    .end annotation

    move-object/from16 v0, p0

    .line 81
    new-instance v1, Ljava/util/ArrayList;

    invoke-direct {v1}, Ljava/util/ArrayList;-><init>()V

    .line 82
    invoke-static/range {p1 .. p1}, Lioniq6/cpclimate/OpackCodec;->decode([B)Ljava/lang/Object;

    move-result-object v2

    .line 83
    instance-of v3, v2, Ljava/util/Map;

    if-nez v3, :cond_11

    goto/16 :goto_193

    .line 84
    :cond_11
    check-cast v2, Ljava/util/Map;

    .line 85
    const-string v3, "data"

    invoke-interface {v2, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    .line 86
    instance-of v5, v4, [B

    if-nez v5, :cond_1f

    goto/16 :goto_193

    .line 87
    :cond_1f
    check-cast v4, [B

    invoke-static {v4}, Lioniq6/cpclimate/Bplist;->decode([B)Ljava/lang/Object;

    move-result-object v4

    .line 88
    instance-of v5, v4, Ljava/util/Map;

    if-nez v5, :cond_2b

    goto/16 :goto_193

    .line 89
    :cond_2b
    check-cast v4, Ljava/util/Map;

    .line 90
    new-instance v5, Ljava/util/LinkedHashMap;

    invoke-direct {v5, v2}, Ljava/util/LinkedHashMap;-><init>(Ljava/util/Map;)V

    iput-object v5, v0, Lioniq6/cpclimate/UiSync;->panel:Ljava/util/Map;

    .line 91
    invoke-interface {v5, v3}, Ljava/util/Map;->remove(Ljava/lang/Object;)Ljava/lang/Object;

    .line 92
    const-string v2, "type"

    invoke-interface {v4, v2}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    invoke-static {v2}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v2

    .line 93
    const-string v3, "ssn"

    invoke-interface {v4, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    invoke-static {v3}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v3

    const/4 v5, 0x1

    const/4 v6, 0x0

    .line 94
    const-string v7, "version"

    const-wide/16 v8, 0x0

    const-wide/16 v10, 0x1

    const/4 v12, 0x0

    const-wide/16 v13, 0x2

    if-eqz v2, :cond_98

    invoke-virtual {v2}, Ljava/lang/Long;->longValue()J

    move-result-wide v15

    cmp-long v17, v15, v8

    if-nez v17, :cond_98

    .line 95
    iget-boolean v2, v0, Lioniq6/cpclimate/UiSync;->awaitingResetComplete:Z

    if-eqz v2, :cond_6c

    iget-wide v2, v0, Lioniq6/cpclimate/UiSync;->nextTx:J

    cmp-long v15, v2, v13

    if-nez v15, :cond_6c

    goto/16 :goto_193

    .line 96
    :cond_6c
    iget-wide v2, v0, Lioniq6/cpclimate/UiSync;->session:J

    add-long/2addr v2, v10

    iput-wide v2, v0, Lioniq6/cpclimate/UiSync;->session:J

    .line 97
    iput-wide v10, v0, Lioniq6/cpclimate/UiSync;->nextTx:J

    .line 98
    iput-wide v8, v0, Lioniq6/cpclimate/UiSync;->lastRx:J

    .line 99
    iput-boolean v6, v0, Lioniq6/cpclimate/UiSync;->ready:Z

    .line 100
    iput-boolean v5, v0, Lioniq6/cpclimate/UiSync;->awaitingResetComplete:Z

    .line 101
    const-string v2, "id"

    invoke-interface {v4, v2}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    iput-object v2, v0, Lioniq6/cpclimate/UiSync;->phoneId:Ljava/lang/Object;

    .line 102
    new-instance v2, Ljava/util/LinkedHashMap;

    invoke-direct {v2}, Ljava/util/LinkedHashMap;-><init>()V

    .line 103
    invoke-static {v13, v14}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    invoke-interface {v2, v7, v3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 104
    invoke-direct {v0, v2}, Lioniq6/cpclimate/UiSync;->withId(Ljava/util/Map;)V

    .line 105
    invoke-virtual {v0, v8, v9, v12, v2}, Lioniq6/cpclimate/UiSync;->message(JLjava/util/Map;Ljava/util/Map;)[B

    move-result-object v2

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    return-object v1

    :cond_98
    if-eqz v3, :cond_193

    .line 106
    invoke-virtual {v3}, Ljava/lang/Long;->longValue()J

    move-result-wide v15

    iget-wide v8, v0, Lioniq6/cpclimate/UiSync;->session:J

    cmp-long v3, v15, v8

    if-eqz v3, :cond_a6

    goto/16 :goto_193

    .line 108
    :cond_a6
    const-string v3, "tokenID"

    const-wide/16 v15, 0x1267

    move-wide/from16 v18, v15

    const-string v15, "psn"

    if-eqz v2, :cond_138

    invoke-virtual {v2}, Ljava/lang/Long;->longValue()J

    move-result-wide v20

    cmp-long v16, v20, v10

    if-nez v16, :cond_138

    iget-boolean v8, v0, Lioniq6/cpclimate/UiSync;->awaitingResetComplete:Z

    if-eqz v8, :cond_138

    .line 109
    iput-boolean v6, v0, Lioniq6/cpclimate/UiSync;->awaitingResetComplete:Z

    .line 110
    iput-boolean v5, v0, Lioniq6/cpclimate/UiSync;->ready:Z

    .line 111
    invoke-interface {v4, v7}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    invoke-static {v2}, Lioniq6/cpclimate/OpackCodec;->asLong(Ljava/lang/Object;)Ljava/lang/Long;

    move-result-object v2

    if-nez v2, :cond_cc

    move-wide v5, v10

    goto :goto_d0

    .line 112
    :cond_cc
    invoke-virtual {v2}, Ljava/lang/Long;->longValue()J

    move-result-wide v5

    :goto_d0
    invoke-static {v5, v6, v13, v14}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v5

    iput-wide v5, v0, Lioniq6/cpclimate/UiSync;->version:J

    .line 113
    invoke-interface {v4, v15}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    invoke-direct {v0, v2}, Lioniq6/cpclimate/UiSync;->orLast(Ljava/lang/Object;)J

    move-result-wide v4

    iput-wide v4, v0, Lioniq6/cpclimate/UiSync;->lastRx:J

    .line 114
    new-instance v2, Ljava/util/LinkedHashMap;

    invoke-direct {v2}, Ljava/util/LinkedHashMap;-><init>()V

    .line 115
    iget-wide v4, v0, Lioniq6/cpclimate/UiSync;->version:J

    invoke-static {v4, v5}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v4

    invoke-interface {v2, v7, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 116
    iget-wide v4, v0, Lioniq6/cpclimate/UiSync;->version:J

    cmp-long v6, v4, v13

    if-ltz v6, :cond_f7

    invoke-direct {v0, v2}, Lioniq6/cpclimate/UiSync;->withId(Ljava/util/Map;)V

    .line 117
    :cond_f7
    invoke-virtual {v0, v10, v11, v12, v2}, Lioniq6/cpclimate/UiSync;->message(JLjava/util/Map;Ljava/util/Map;)[B

    move-result-object v2

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 118
    const-string v2, "allow"

    sget-object v4, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    const-wide/16 v5, 0x11

    invoke-static {v5, v6, v2, v4}, Lioniq6/cpclimate/UiSync;->command(JLjava/lang/String;Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v2

    invoke-virtual {v0, v13, v14, v2, v12}, Lioniq6/cpclimate/UiSync;->message(JLjava/util/Map;Ljava/util/Map;)[B

    move-result-object v2

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 119
    iget-object v2, v0, Lioniq6/cpclimate/UiSync;->wanted:Lioniq6/cpclimate/UiSync$Layout;

    if-eqz v2, :cond_126

    iget-boolean v4, v0, Lioniq6/cpclimate/UiSync;->light:Z

    if-eqz v4, :cond_11a

    const-wide/16 v8, 0x0

    goto :goto_11b

    :cond_11a
    move-wide v8, v10

    :goto_11b
    invoke-static {v2, v8, v9}, Lioniq6/cpclimate/UiSync;->requestLayout(Lioniq6/cpclimate/UiSync$Layout;J)Ljava/util/Map;

    move-result-object v2

    invoke-virtual {v0, v13, v14, v2, v12}, Lioniq6/cpclimate/UiSync;->message(JLjava/util/Map;Ljava/util/Map;)[B

    move-result-object v2

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    .line 120
    :cond_126
    invoke-static/range {v18 .. v19}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    const-wide/16 v4, 0x7

    invoke-static {v4, v5, v3, v2}, Lioniq6/cpclimate/UiSync;->command(JLjava/lang/String;Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v2

    invoke-virtual {v0, v13, v14, v2, v12}, Lioniq6/cpclimate/UiSync;->message(JLjava/util/Map;Ljava/util/Map;)[B

    move-result-object v2

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    return-object v1

    :cond_138
    const-wide/16 v5, 0x3

    if-eqz v2, :cond_17f

    .line 121
    invoke-virtual {v2}, Ljava/lang/Long;->longValue()J

    move-result-wide v7

    cmp-long v9, v7, v13

    if-nez v9, :cond_17f

    iget-boolean v7, v0, Lioniq6/cpclimate/UiSync;->ready:Z

    if-eqz v7, :cond_17f

    .line 122
    invoke-interface {v4, v15}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    invoke-direct {v0, v2}, Lioniq6/cpclimate/UiSync;->orLast(Ljava/lang/Object;)J

    move-result-wide v7

    iput-wide v7, v0, Lioniq6/cpclimate/UiSync;->lastRx:J

    .line 123
    invoke-virtual {v0, v4}, Lioniq6/cpclimate/UiSync;->followPhone(Ljava/util/Map;)Z

    move-result v2

    .line 124
    sget-object v7, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;

    const-string v8, "noAck"

    invoke-interface {v4, v8}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    invoke-virtual {v7, v4}, Ljava/lang/Boolean;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-nez v4, :cond_16b

    invoke-virtual {v0, v5, v6, v12, v12}, Lioniq6/cpclimate/UiSync;->message(JLjava/util/Map;Ljava/util/Map;)[B

    move-result-object v4

    invoke-interface {v1, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_16b
    if-eqz v2, :cond_193

    .line 125
    invoke-static/range {v18 .. v19}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v2

    const-wide/16 v4, 0x7

    invoke-static {v4, v5, v3, v2}, Lioniq6/cpclimate/UiSync;->command(JLjava/lang/String;Ljava/lang/Object;)Ljava/util/Map;

    move-result-object v2

    invoke-virtual {v0, v13, v14, v2, v12}, Lioniq6/cpclimate/UiSync;->message(JLjava/util/Map;Ljava/util/Map;)[B

    move-result-object v2

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    return-object v1

    :cond_17f
    if-eqz v2, :cond_193

    .line 126
    invoke-virtual {v2}, Ljava/lang/Long;->longValue()J

    move-result-wide v2

    cmp-long v7, v2, v5

    if-nez v7, :cond_193

    .line 127
    invoke-interface {v4, v15}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    invoke-direct {v0, v2}, Lioniq6/cpclimate/UiSync;->orLast(Ljava/lang/Object;)J

    move-result-wide v2

    iput-wide v2, v0, Lioniq6/cpclimate/UiSync;->lastRx:J

    :cond_193
    :goto_193
    return-object v1
.end method

.method message(JLjava/util/Map;Ljava/util/Map;)[B
    .registers 8
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/Object;",
            ">;)[B"
        }
    .end annotation

    .line 199
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 200
    const-string v1, "type"

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    invoke-interface {v0, v1, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 201
    iget-wide p1, p0, Lioniq6/cpclimate/UiSync;->session:J

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    const-string p2, "ssn"

    invoke-interface {v0, p2, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 202
    iget-wide p1, p0, Lioniq6/cpclimate/UiSync;->nextTx:J

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    const-string p2, "psn"

    invoke-interface {v0, p2, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 203
    iget-wide p1, p0, Lioniq6/cpclimate/UiSync;->lastRx:J

    invoke-static {p1, p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p1

    const-string p2, "asn"

    invoke-interface {v0, p2, p1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    if-eqz p4, :cond_34

    .line 204
    invoke-interface {v0, p4}, Ljava/util/Map;->putAll(Ljava/util/Map;)V

    .line 205
    :cond_34
    const-string p1, "data"

    if-eqz p3, :cond_3f

    invoke-static {p3}, Lioniq6/cpclimate/Bplist;->encode(Ljava/lang/Object;)[B

    move-result-object p2

    invoke-interface {v0, p1, p2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 206
    :cond_3f
    iget-wide p2, p0, Lioniq6/cpclimate/UiSync;->nextTx:J

    const-wide/16 v1, 0x1

    add-long/2addr p2, v1

    iput-wide p2, p0, Lioniq6/cpclimate/UiSync;->nextTx:J

    .line 207
    new-instance p2, Ljava/util/LinkedHashMap;

    iget-object p3, p0, Lioniq6/cpclimate/UiSync;->panel:Ljava/util/Map;

    invoke-direct {p2, p3}, Ljava/util/LinkedHashMap;-><init>(Ljava/util/Map;)V

    .line 208
    invoke-static {v0}, Lioniq6/cpclimate/Bplist;->encode(Ljava/lang/Object;)[B

    move-result-object p3

    invoke-interface {p2, p1, p3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    .line 209
    invoke-static {p2}, Lioniq6/cpclimate/OpackCodec;->encode(Ljava/lang/Object;)[B

    move-result-object p1

    return-object p1
.end method

.method reopen()V
    .registers 3

    const-wide/16 v0, 0x0

    .line 72
    iput-wide v0, p0, Lioniq6/cpclimate/UiSync;->version:J

    iput-wide v0, p0, Lioniq6/cpclimate/UiSync;->lastRx:J

    iput-wide v0, p0, Lioniq6/cpclimate/UiSync;->nextTx:J

    iput-wide v0, p0, Lioniq6/cpclimate/UiSync;->session:J

    const/4 v0, 0x0

    .line 73
    iput-boolean v0, p0, Lioniq6/cpclimate/UiSync;->awaitingResetComplete:Z

    iput-boolean v0, p0, Lioniq6/cpclimate/UiSync;->ready:Z

    const/4 v0, 0x0

    .line 74
    iput-object v0, p0, Lioniq6/cpclimate/UiSync;->phoneId:Ljava/lang/Object;

    .line 75
    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    iput-object v0, p0, Lioniq6/cpclimate/UiSync;->panel:Ljava/util/Map;

    return-void
.end method
