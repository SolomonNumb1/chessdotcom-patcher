.class public final Llocal/botpatch/Selection;
.super Ljava/lang/Object;
.source "Selection.java"


# static fields
.field private static final GROUP:Ljava/lang/String; = "c30b541a-4a80-4c43-a6fe-814a37ceb80b"

.field private static final OLD:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static cached:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static cachedRussian:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static volatile mgr:Landroid/content/res/AssetManager;


# direct methods
.method static constructor <clinit>()V
    .registers 6

    .line 14
    new-instance v0, Ljava/util/HashSet;

    .line 16
    nop

    .line 17
    nop

    .line 18
    nop

    .line 19
    nop

    .line 20
    const-string v1, "184a2ec4-2e38-53a8-8849-bb0d62625fe4"

    const-string v2, "7e6879c6-53af-40bc-8348-78a7c3d13b1d"

    const-string v3, "7fc5a7a1-b51c-5b1f-89e4-f3f06b7b228c"

    const-string v4, "e30680d0-6802-5427-8630-7e886026de12"

    const-string v5, "e84782b3-ffae-51a2-9c61-ea859bd46430"

    filled-new-array {v2, v3, v4, v5, v1}, [Ljava/lang/String;

    move-result-object v1

    .line 15
    invoke-static {v1}, Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;

    move-result-object v1

    .line 14
    invoke-direct {v0, v1}, Ljava/util/HashSet;-><init>(Ljava/util/Collection;)V

    .line 13
    invoke-static {v0}, Ljava/util/Collections;->unmodifiableSet(Ljava/util/Set;)Ljava/util/Set;

    move-result-object v0

    .line 12
    sput-object v0, Llocal/botpatch/Selection;->OLD:Ljava/util/Set;

    .line 22
    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 24
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static attach(Landroid/content/Context;)V
    .registers 2

    .line 28
    :try_start_0
    sget-object v0, Llocal/botpatch/Selection;->mgr:Landroid/content/res/AssetManager;

    if-nez v0, :cond_17

    if-eqz p0, :cond_17

    .line 29
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object v0

    .line 30
    if-nez v0, :cond_d

    goto :goto_e

    :cond_d
    move-object p0, v0

    :goto_e
    invoke-virtual {p0}, Landroid/content/Context;->getAssets()Landroid/content/res/AssetManager;

    move-result-object p0

    sput-object p0, Llocal/botpatch/Selection;->mgr:Landroid/content/res/AssetManager;
    :try_end_14
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_14} :catch_15

    goto :goto_16

    .line 32
    :catch_15
    move-exception p0

    :goto_16
    nop

    .line 34
    :cond_17
    return-void
.end method

.method public static filter(Lchesscom/bots/v1/ListBotGroupsResponse;Lchesscom/bots/v1/ListBotGroupsResponse;)Lchesscom/bots/v1/ListBotGroupsResponse;
    .registers 23

    .line 84
    if-nez p0, :cond_3

    return-object p1

    .line 86
    :cond_3
    :try_start_3
    invoke-static {}, Llocal/botpatch/Selection;->selected()Ljava/util/Set;

    move-result-object v0

    .line 87
    new-instance v2, Ljava/util/ArrayList;

    invoke-virtual/range {p0 .. p0}, Lchesscom/bots/v1/ListBotGroupsResponse;->getBot_groups()Ljava/util/List;

    move-result-object v1

    invoke-direct {v2, v1}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    .line 88
    nop

    .line 89
    const/4 v1, 0x0

    const/4 v3, -0x1

    move v4, v1

    :goto_14
    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result v5

    if-lt v4, v5, :cond_8b

    .line 94
    if-gez v3, :cond_1d

    return-object p0

    .line 95
    :cond_1d
    invoke-interface {v2, v3}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v4

    move-object v5, v4

    check-cast v5, Lchesscom/bots/v1/BotGroup;

    .line 96
    new-instance v10, Ljava/util/ArrayList;

    invoke-direct {v10}, Ljava/util/ArrayList;-><init>()V

    .line 97
    nop

    .line 98
    invoke-virtual {v5}, Lchesscom/bots/v1/BotGroup;->getBot_personalities()Ljava/util/List;

    move-result-object v4

    invoke-interface {v4}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :goto_32
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v6

    if-nez v6, :cond_6e

    .line 104
    if-nez v1, :cond_3b

    return-object p0

    .line 105
    :cond_3b
    invoke-interface {v10}, Ljava/util/List;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_45

    invoke-interface {v2, v3}, Ljava/util/List;->remove(I)Ljava/lang/Object;

    goto :goto_63

    .line 107
    :cond_45
    nop

    .line 108
    nop

    .line 110
    nop

    .line 111
    nop

    .line 109
    const/4 v6, 0x0

    const/4 v7, 0x0

    const/4 v8, 0x0

    const/4 v9, 0x0

    const/4 v11, 0x0

    const/4 v12, 0x0

    const/4 v13, 0x0

    const/4 v14, 0x0

    const/4 v15, 0x0

    const/16 v16, 0x0

    const/16 v17, 0x0

    const/16 v18, 0x0

    const/16 v19, 0x1fef

    const/16 v20, 0x0

    invoke-static/range {v5 .. v20}, Lchesscom/bots/v1/BotGroup;->copy$default(Lchesscom/bots/v1/BotGroup;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;Ljava/lang/String;ZLjava/lang/String;Lchesscom/bots/v1/BotEvent;Ljava/lang/String;Ljava/lang/Boolean;Ljava/lang/Boolean;Lokio/ByteString;ILjava/lang/Object;)Lchesscom/bots/v1/BotGroup;

    move-result-object v0

    .line 107
    invoke-interface {v2, v3, v0}, Ljava/util/List;->set(ILjava/lang/Object;)Ljava/lang/Object;

    .line 112
    :goto_63
    const/4 v5, 0x6

    const/4 v6, 0x0

    const/4 v3, 0x0

    const/4 v4, 0x0

    move-object/from16 v1, p0

    invoke-static/range {v1 .. v6}, Lchesscom/bots/v1/ListBotGroupsResponse;->copy$default(Lchesscom/bots/v1/ListBotGroupsResponse;Ljava/util/List;Ljava/lang/String;Lokio/ByteString;ILjava/lang/Object;)Lchesscom/bots/v1/ListBotGroupsResponse;

    move-result-object v0

    return-object v0

    .line 98
    :cond_6e
    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Lchesscom/bots/v1/BotPersonality;

    .line 99
    invoke-virtual {v6}, Lchesscom/bots/v1/BotPersonality;->getId()Ljava/lang/String;

    move-result-object v7

    .line 100
    invoke-static {v7}, Llocal/botpatch/Selection;->known(Ljava/lang/String;)Z

    move-result v8

    if-nez v8, :cond_7f

    return-object p1

    .line 101
    :cond_7f
    invoke-interface {v0, v7}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_89

    invoke-interface {v10, v6}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_32

    .line 102
    :cond_89
    const/4 v1, 0x1

    goto :goto_32

    .line 90
    :cond_8b
    const-string v5, "c30b541a-4a80-4c43-a6fe-814a37ceb80b"

    invoke-interface {v2, v4}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Lchesscom/bots/v1/BotGroup;

    invoke-virtual {v6}, Lchesscom/bots/v1/BotGroup;->getUuid()Ljava/lang/String;

    move-result-object v6

    invoke-virtual {v5, v6}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5
    :try_end_9b
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_9b} :catch_a7
    .catch Ljava/lang/LinkageError; {:try_start_3 .. :try_end_9b} :catch_a5

    if-eqz v5, :cond_a1

    .line 91
    if-ltz v3, :cond_a0

    return-object p1

    .line 92
    :cond_a0
    move v3, v4

    .line 89
    :cond_a1
    add-int/lit8 v4, v4, 0x1

    goto/16 :goto_14

    .line 113
    :catch_a5
    move-exception v0

    goto :goto_a8

    :catch_a7
    move-exception v0

    .line 114
    :goto_a8
    return-object p1
.end method

.method private static known(Ljava/lang/String;)Z
    .registers 2

    .line 37
    sget-object v0, Llocal/botpatch/Selection;->OLD:Ljava/util/Set;

    invoke-interface {v0, p0}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_10

    invoke-static {p0}, Llocal/retired/Registry;->knownUuid(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_10

    const/4 p0, 0x0

    return p0

    :cond_10
    const/4 p0, 0x1

    return p0
.end method

.method private static readMask(Ljava/lang/String;)Ljava/util/Set;
    .registers 9
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            ")",
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 60
    sget-object v0, Llocal/botpatch/Selection;->mgr:Landroid/content/res/AssetManager;

    .line 61
    if-eqz v0, :cond_c1

    .line 62
    const/4 v1, 0x0

    :try_start_5
    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "patcher-selection/v1/"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Landroid/content/res/AssetManager;->open(Ljava/lang/String;)Ljava/io/InputStream;

    move-result-object p0
    :try_end_18
    .catchall {:try_start_5 .. :try_end_18} :catchall_b7

    .line 63
    :try_start_18
    new-instance v0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v0}, Ljava/io/ByteArrayOutputStream;-><init>()V
    :try_end_1d
    .catchall {:try_start_18 .. :try_end_1d} :catchall_a7

    .line 64
    const/16 v2, 0x800

    :try_start_1f
    new-array v2, v2, [B

    .line 65
    nop

    :goto_22
    invoke-virtual {p0, v2}, Ljava/io/InputStream;->read([B)I

    move-result v3

    const/4 v4, 0x0

    const/4 v5, -0x1

    if-ne v3, v5, :cond_8d

    .line 69
    new-instance v2, Ljava/lang/String;

    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v3

    sget-object v6, Ljava/nio/charset/StandardCharsets;->US_ASCII:Ljava/nio/charset/Charset;

    invoke-direct {v2, v3, v6}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    const-string v3, "\n"

    invoke-virtual {v2, v3, v5}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v2

    .line 70
    array-length v3, v2

    const/4 v5, 0x2

    if-lt v3, v5, :cond_87

    array-length v3, v2

    const/16 v5, 0x802

    if-gt v3, v5, :cond_87

    aget-object v3, v2, v4

    const-string v4, "BOTSEL1\t280171"

    invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_87

    .line 72
    new-instance v3, Ljava/util/HashSet;

    invoke-direct {v3}, Ljava/util/HashSet;-><init>()V

    .line 73
    const/4 v4, 0x1

    move v5, v4

    :goto_55
    array-length v6, v2

    if-lt v5, v6, :cond_65

    .line 78
    invoke-static {v3}, Ljava/util/Collections;->unmodifiableSet(Ljava/util/Set;)Ljava/util/Set;

    move-result-object v2
    :try_end_5c
    .catchall {:try_start_1f .. :try_end_5c} :catchall_a2

    .line 79
    :try_start_5c
    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->close()V
    :try_end_5f
    .catchall {:try_start_5c .. :try_end_5f} :catchall_a7

    if-eqz p0, :cond_64

    :try_start_61
    invoke-virtual {p0}, Ljava/io/InputStream;->close()V
    :try_end_64
    .catchall {:try_start_61 .. :try_end_64} :catchall_b7

    .line 78
    :cond_64
    return-object v2

    .line 74
    :cond_65
    :try_start_65
    aget-object v6, v2, v5

    .line 75
    array-length v7, v2

    sub-int/2addr v7, v4

    if-ne v5, v7, :cond_72

    invoke-virtual {v6}, Ljava/lang/String;->isEmpty()Z

    move-result v7

    if-eqz v7, :cond_72

    goto :goto_7e

    .line 76
    :cond_72
    invoke-static {v6}, Llocal/botpatch/Selection;->known(Ljava/lang/String;)Z

    move-result v7

    if-eqz v7, :cond_81

    invoke-interface {v3, v6}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_81

    .line 73
    :goto_7e
    add-int/lit8 v5, v5, 0x1

    goto :goto_55

    .line 76
    :cond_81
    new-instance v1, Ljava/io/IOException;

    invoke-direct {v1}, Ljava/io/IOException;-><init>()V

    throw v1

    .line 71
    :cond_87
    new-instance v1, Ljava/io/IOException;

    invoke-direct {v1}, Ljava/io/IOException;-><init>()V

    throw v1

    .line 66
    :cond_8d
    if-lez v3, :cond_9c

    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->size()I

    move-result v5

    const/high16 v6, 0x10000

    sub-int/2addr v6, v3

    if-gt v5, v6, :cond_9c

    .line 67
    invoke-virtual {v0, v2, v4, v3}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_22

    .line 66
    :cond_9c
    new-instance v1, Ljava/io/IOException;

    invoke-direct {v1}, Ljava/io/IOException;-><init>()V

    throw v1
    :try_end_a2
    .catchall {:try_start_65 .. :try_end_a2} :catchall_a2

    .line 78
    :catchall_a2
    move-exception v1

    .line 79
    :try_start_a3
    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->close()V

    throw v1
    :try_end_a7
    .catchall {:try_start_a3 .. :try_end_a7} :catchall_a7

    :catchall_a7
    move-exception v0

    if-nez v1, :cond_ac

    move-object v1, v0

    goto :goto_b1

    :cond_ac
    if-eq v1, v0, :cond_b1

    :try_start_ae
    invoke-virtual {v1, v0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_b1
    :goto_b1
    if-eqz p0, :cond_b6

    invoke-virtual {p0}, Ljava/io/InputStream;->close()V

    :cond_b6
    throw v1
    :try_end_b7
    .catchall {:try_start_ae .. :try_end_b7} :catchall_b7

    :catchall_b7
    move-exception p0

    if-eqz v1, :cond_c0

    if-eq v1, p0, :cond_bf

    invoke-virtual {v1, p0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_bf
    move-object p0, v1

    :cond_c0
    throw p0

    .line 61
    :cond_c1
    new-instance p0, Ljava/io/IOException;

    invoke-direct {p0}, Ljava/io/IOException;-><init>()V

    throw p0
.end method

.method public static russian(Ljava/lang/String;)Z
    .registers 3

    .line 51
    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/Locale;->getLanguage()Ljava/lang/String;

    move-result-object v0

    const-string v1, "ru"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_2f

    if-nez p0, :cond_14

    goto :goto_2f

    .line 53
    :cond_14
    :try_start_14
    invoke-static {}, Llocal/botpatch/Selection;->selected()Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0, p0}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_2a

    invoke-static {}, Llocal/botpatch/Selection;->translated()Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0, p0}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result p0
    :try_end_26
    .catch Ljava/io/IOException; {:try_start_14 .. :try_end_26} :catch_2d
    .catch Ljava/lang/RuntimeException; {:try_start_14 .. :try_end_26} :catch_2b

    if-eqz p0, :cond_2a

    const/4 p0, 0x1

    return p0

    :cond_2a
    return v1

    .line 54
    :catch_2b
    move-exception p0

    goto :goto_2e

    :catch_2d
    move-exception p0

    .line 55
    :goto_2e
    return v1

    .line 51
    :cond_2f
    :goto_2f
    return v1
.end method

.method private static declared-synchronized selected()Ljava/util/Set;
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    const-class v0, Llocal/botpatch/Selection;

    monitor-enter v0

    .line 41
    :try_start_3
    sget-object v1, Llocal/botpatch/Selection;->cached:Ljava/util/Set;

    if-nez v1, :cond_f

    const-string v1, "retired.tsv"

    invoke-static {v1}, Llocal/botpatch/Selection;->readMask(Ljava/lang/String;)Ljava/util/Set;

    move-result-object v1

    sput-object v1, Llocal/botpatch/Selection;->cached:Ljava/util/Set;

    .line 42
    :cond_f
    sget-object v1, Llocal/botpatch/Selection;->cached:Ljava/util/Set;
    :try_end_11
    .catchall {:try_start_3 .. :try_end_11} :catchall_13

    monitor-exit v0

    return-object v1

    .line 40
    :catchall_13
    move-exception v1

    monitor-exit v0

    throw v1
.end method

.method private static declared-synchronized translated()Ljava/util/Set;
    .registers 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    const-class v0, Llocal/botpatch/Selection;

    monitor-enter v0

    .line 46
    :try_start_3
    sget-object v1, Llocal/botpatch/Selection;->cachedRussian:Ljava/util/Set;

    if-nez v1, :cond_f

    const-string v1, "retired-ru.tsv"

    invoke-static {v1}, Llocal/botpatch/Selection;->readMask(Ljava/lang/String;)Ljava/util/Set;

    move-result-object v1

    sput-object v1, Llocal/botpatch/Selection;->cachedRussian:Ljava/util/Set;

    .line 47
    :cond_f
    sget-object v1, Llocal/botpatch/Selection;->cachedRussian:Ljava/util/Set;
    :try_end_11
    .catchall {:try_start_3 .. :try_end_11} :catchall_13

    monitor-exit v0

    return-object v1

    .line 45
    :catchall_13
    move-exception v1

    monitor-exit v0

    throw v1
.end method
