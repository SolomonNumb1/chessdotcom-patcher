.class public final Llocal/bothistory/HistoryRows;
.super Ljava/lang/Object;
.source "HistoryRows.java"


# static fields
.field private static final MAX_BYTES:I = 0x20000

.field private static final PREFIX:Ljava/lang/String; = "local-bot-history:"


# direct methods
.method private constructor <init>()V
    .registers 1

    .line 27
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static analyze(Landroid/app/Activity;Lcom/chess/features/versusbots/FinishedBotGame;)Z
    .registers 16

    invoke-static {p1}, Llocal/bothistory/HistoryRows;->isLocal(Lcom/chess/features/versusbots/FinishedBotGame;)Z

    move-result v0

    if-nez v0, :cond_7

    return v0

    :cond_7
    :try_start_7
    invoke-static {}, Llocal/bothistory/History;->archive()Llocal/bothistory/LocalArchive;

    move-result-object v0

    if-eqz v0, :cond_68

    iget-object v1, p1, Lcom/chess/features/versusbots/FinishedBotGame;->a:Ljava/lang/String;

    const/16 v2, 0x12

    invoke-virtual {v1, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Llocal/bothistory/LocalArchive;->open(Ljava/lang/String;)Llocal/bothistory/LocalArchive$Entry;

    move-result-object v0

    if-eqz v0, :cond_68

    iget-object v1, v0, Llocal/bothistory/LocalArchive$Entry;->pgn:Ljava/lang/String;

    if-eqz v1, :cond_68

    invoke-virtual {v1}, Ljava/lang/String;->length()I

    move-result v2

    const v3, 0x3c000

    if-gt v2, v3, :cond_68

    iget-boolean v2, v0, Llocal/bothistory/LocalArchive$Entry;->white:Z

    xor-int/lit8 v2, v2, 0x1

    new-instance v0, Lcom/chess/entities/StandaloneAnalysisGameConfiguration;

    invoke-direct {v0, v1, v2}, Lcom/chess/entities/StandaloneAnalysisGameConfiguration;-><init>(Ljava/lang/String;Z)V

    invoke-virtual {v0}, Lcom/chess/entities/StandaloneAnalysisGameConfiguration;->getAnalysisConfiguration()Lcom/chess/entities/ComputerAnalysisConfiguration;

    move-result-object v0

    new-instance v4, Lcom/chess/entities/CompatId$Uuid;

    const-string v1, "6ff59449-7503-4f4b-8bcc-1cfd9139738f"

    invoke-direct {v4, v1}, Lcom/chess/entities/CompatId$Uuid;-><init>(Ljava/lang/String;)V

    sget-object v1, Lcom/chess/entities/GameIdType;->OTHER:Lcom/chess/entities/GameIdType;

    new-instance v2, Lcom/chess/entities/CompatGameIdAndType;

    invoke-direct {v2, v4, v1}, Lcom/chess/entities/CompatGameIdAndType;-><init>(Lcom/chess/entities/CompatId;Lcom/chess/entities/GameIdType;)V

    move-object v4, v2

    const/4 v1, 0x0

    const/4 v2, 0x0

    const/4 v3, 0x0

    const/4 v5, 0x0

    const/4 v6, 0x0

    const/4 v7, 0x0

    const/4 v8, 0x0

    const/4 v9, 0x0

    const/4 v10, 0x0

    const/4 v11, 0x0

    const/16 v12, 0x7f7

    const/4 v13, 0x0

    invoke-static/range {v0 .. v13}, Lcom/chess/entities/ComputerAnalysisConfiguration;->copy$default(Lcom/chess/entities/ComputerAnalysisConfiguration;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;Lcom/chess/entities/CompatGameIdAndType;ZLcom/chess/entities/PlayerInfo;Lcom/chess/entities/PlayerInfo;Lcom/chess/entities/UserSide;Lcom/chess/entities/GameResult;Lcom/chess/entities/GameSource;Ljava/lang/Integer;ILjava/lang/Object;)Lcom/chess/entities/ComputerAnalysisConfiguration;

    move-result-object v1

    new-instance v0, Lcom/chess/entities/StandaloneAnalysisGameConfiguration;

    const/4 v2, 0x0

    const/4 v3, 0x1

    const/4 v4, 0x0

    const/4 v5, 0x0

    invoke-direct/range {v0 .. v5}, Lcom/chess/entities/StandaloneAnalysisGameConfiguration;-><init>(Lcom/chess/entities/ComputerAnalysisConfiguration;Lcom/chess/chessboard/history/h;ZZLcom/chess/entities/GameReviewInfo;)V

    invoke-static {p0, v0}, Lcom/chess/features/analysis/standalone/StandaloneAnalysisActivity$a;->a(Landroid/app/Activity;Lcom/chess/entities/StandaloneAnalysisGameConfiguration;)Landroid/content/Intent;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V
    :try_end_65
    .catch Ljava/lang/Exception; {:try_start_7 .. :try_end_65} :catch_67
    .catch Ljava/lang/LinkageError; {:try_start_7 .. :try_end_65} :catch_67

    const/4 v0, 0x1

    return v0

    :catch_67
    move-exception v0

    :cond_68
    invoke-static {p0, p1}, Llocal/bothistory/HistoryRows;->exportDialog(Landroid/app/Activity;Lcom/chess/features/versusbots/FinishedBotGame;)Z

    const/4 v0, 0x1

    return v0
.end method

.method public static dispatch(Landroid/app/Activity;Lcom/chess/features/versusbots/FinishedBotGame;)Z
    .registers 5

    invoke-static {p1}, Llocal/bothistory/HistoryRows;->isLocal(Lcom/chess/features/versusbots/FinishedBotGame;)Z

    move-result v0

    if-nez v0, :cond_7

    return v0

    :cond_7
    :try_start_7
    invoke-static {}, Llocal/bothistory/History;->archive()Llocal/bothistory/LocalArchive;

    move-result-object v0

    if-eqz v0, :cond_26

    iget-object v1, p1, Lcom/chess/features/versusbots/FinishedBotGame;->a:Ljava/lang/String;

    const/16 v2, 0x12

    invoke-virtual {v1, v2}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Llocal/bothistory/LocalArchive;->open(Ljava/lang/String;)Llocal/bothistory/LocalArchive$Entry;

    move-result-object v0

    if-eqz v0, :cond_26

    const/4 v0, 0x0

    invoke-static {p0, p1, v0}, Lcom/chess/features/versusbots/archive/ArchivedBotGameActivityV2$a;->a(Landroid/app/Activity;Lcom/chess/features/versusbots/FinishedBotGame;Ljava/lang/Integer;)Landroid/content/Intent;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V
    :try_end_23
    .catch Ljava/lang/Exception; {:try_start_7 .. :try_end_23} :catch_25
    .catch Ljava/lang/LinkageError; {:try_start_7 .. :try_end_23} :catch_25

    const/4 v0, 0x1

    return v0

    :catch_25
    move-exception v0

    :cond_26
    invoke-static {p0, p1}, Llocal/bothistory/HistoryRows;->exportDialog(Landroid/app/Activity;Lcom/chess/features/versusbots/FinishedBotGame;)Z

    const/4 v0, 0x1

    return v0
.end method

.method public static exportDialog(Landroid/app/Activity;Lcom/chess/features/versusbots/FinishedBotGame;)Z
    .registers 3

    .line 52
    invoke-static {p1}, Llocal/bothistory/HistoryRows;->isLocal(Lcom/chess/features/versusbots/FinishedBotGame;)Z

    move-result v0

    if-nez v0, :cond_8

    const/4 p0, 0x0

    return p0

    .line 53
    :cond_8
    iget-object p1, p1, Lcom/chess/features/versusbots/FinishedBotGame;->a:Ljava/lang/String;

    const-string v0, "local-bot-history:"

    invoke-virtual {v0}, Ljava/lang/String;->length()I

    move-result v0

    invoke-virtual {p1, v0}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object p1

    .line 55
    :try_start_14
    invoke-static {p1}, Llocal/bothistory/HistoryRows;->validKey(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_22

    invoke-static {p0, p1}, Llocal/bothistory/LocalGameDetail;->open(Landroid/app/Activity;Ljava/lang/String;)Z
    :try_end_1d
    .catch Ljava/lang/RuntimeException; {:try_start_14 .. :try_end_1d} :catch_20
    .catch Ljava/lang/LinkageError; {:try_start_14 .. :try_end_1d} :catch_1e

    goto :goto_21

    .line 56
    :catch_1e
    move-exception p0

    goto :goto_21

    :catch_20
    move-exception p0

    :goto_21
    nop

    .line 59
    :cond_22
    const/4 p0, 0x1

    return p0
.end method

.method public static isLocal(Lcom/chess/features/versusbots/FinishedBotGame;)Z
    .registers 2

    .line 48
    if-eqz p0, :cond_12

    iget-object v0, p0, Lcom/chess/features/versusbots/FinishedBotGame;->a:Ljava/lang/String;

    if-eqz v0, :cond_12

    iget-object p0, p0, Lcom/chess/features/versusbots/FinishedBotGame;->a:Ljava/lang/String;

    const-string v0, "local-bot-history:"

    invoke-virtual {p0, v0}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_12

    const/4 p0, 0x1

    return p0

    :cond_12
    const/4 p0, 0x0

    return p0
.end method

.method public static isLocalAnalysis(Lcom/chess/entities/StandaloneAnalysisGameConfiguration;)Z
    .registers 3

    if-eqz p0, :cond_25

    invoke-virtual {p0}, Lcom/chess/entities/StandaloneAnalysisGameConfiguration;->getUseOnlyLocalAnalysis()Z

    move-result v0

    if-eqz v0, :cond_25

    invoke-virtual {p0}, Lcom/chess/entities/StandaloneAnalysisGameConfiguration;->getAnalysisConfiguration()Lcom/chess/entities/ComputerAnalysisConfiguration;

    move-result-object v0

    invoke-virtual {v0}, Lcom/chess/entities/ComputerAnalysisConfiguration;->getGameIdAndType()Lcom/chess/entities/CompatGameIdAndType;

    move-result-object v0

    invoke-virtual {v0}, Lcom/chess/entities/CompatGameIdAndType;->getCompatId()Lcom/chess/entities/CompatId;

    move-result-object v0

    instance-of v1, v0, Lcom/chess/entities/CompatId$Uuid;

    if-eqz v1, :cond_25

    check-cast v0, Lcom/chess/entities/CompatId$Uuid;

    invoke-virtual {v0}, Lcom/chess/entities/CompatId$Uuid;->getId()Ljava/lang/String;

    move-result-object v0

    const-string v1, "6ff59449-7503-4f4b-8bcc-1cfd9139738f"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    return v0

    :cond_25
    const/4 v0, 0x0

    return v0
.end method

.method public static merge(Ljava/util/List;)Ljava/util/List;
    .registers 4

    .line 64
    invoke-static {}, Llocal/bothistory/History;->archive()Llocal/bothistory/LocalArchive;

    move-result-object v0

    .line 65
    if-nez v0, :cond_7

    return-object p0

    .line 66
    :cond_7
    new-instance v1, Ljava/util/ArrayList;

    invoke-direct {v1, p0}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    .line 68
    :try_start_c
    invoke-virtual {v0}, Llocal/bothistory/LocalArchive;->list()Ljava/util/List;

    move-result-object p0

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_14
    :goto_14
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-nez v2, :cond_1b

    .line 74
    goto :goto_34

    .line 68
    :cond_1b
    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Llocal/bothistory/LocalArchive$Entry;
    :try_end_21
    .catch Ljava/lang/Exception; {:try_start_c .. :try_end_21} :catch_33
    .catch Ljava/lang/LinkageError; {:try_start_c .. :try_end_21} :catch_31

    .line 70
    :try_start_21
    iget-object v2, v2, Llocal/bothistory/LocalArchive$Entry;->key:Ljava/lang/String;

    invoke-static {v0, v2}, Llocal/bothistory/HistoryRows;->read(Llocal/bothistory/LocalArchive;Ljava/lang/String;)Lcom/chess/features/versusbots/FinishedBotGame;

    move-result-object v2

    .line 71
    if-eqz v2, :cond_14

    invoke-interface {v1, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_2c
    .catch Ljava/lang/Exception; {:try_start_21 .. :try_end_2c} :catch_2f
    .catch Ljava/lang/LinkageError; {:try_start_21 .. :try_end_2c} :catch_2d

    goto :goto_30

    .line 72
    :catch_2d
    move-exception v2

    goto :goto_30

    :catch_2f
    move-exception v2

    :goto_30
    goto :goto_14

    .line 74
    :catch_31
    move-exception p0

    goto :goto_34

    :catch_33
    move-exception p0

    .line 75
    :goto_34
    return-object v1
.end method

.method static persist(Llocal/bothistory/LocalArchive;Lcom/chess/features/versusbots/FinishedBotGame;)V
    .registers 10

    .line 79
    if-eqz p0, :cond_b7

    invoke-static {p1}, Llocal/bothistory/HistoryRows;->isLocal(Lcom/chess/features/versusbots/FinishedBotGame;)Z

    move-result v0

    if-nez v0, :cond_a

    goto/16 :goto_b7

    .line 80
    :cond_a
    iget-object v0, p1, Lcom/chess/features/versusbots/FinishedBotGame;->a:Ljava/lang/String;

    const-string v1, "local-bot-history:"

    invoke-virtual {v1}, Ljava/lang/String;->length()I

    move-result v1

    invoke-virtual {v0, v1}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v0

    .line 81
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v1

    .line 82
    nop

    .line 84
    const/4 v2, 0x0

    :try_start_1c
    invoke-static {v0}, Llocal/bothistory/HistoryRows;->validKey(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_9d

    invoke-virtual {p0, v0}, Llocal/bothistory/LocalArchive;->open(Ljava/lang/String;)Llocal/bothistory/LocalArchive$Entry;

    move-result-object v3

    if-nez v3, :cond_2a

    goto/16 :goto_9d

    .line 85
    :cond_2a
    const/4 v3, 0x0

    invoke-virtual {p1, v1, v3}, Lcom/chess/features/versusbots/FinishedBotGame;->writeToParcel(Landroid/os/Parcel;I)V

    .line 86
    invoke-virtual {v1}, Landroid/os/Parcel;->marshall()[B

    move-result-object p1

    .line 87
    array-length v4, p1

    const/4 v5, 0x1

    if-lt v4, v5, :cond_98

    array-length v4, p1

    const/high16 v6, 0x20000

    if-le v4, v6, :cond_3c

    goto :goto_98

    .line 88
    :cond_3c
    invoke-virtual {p0}, Llocal/bothistory/LocalArchive;->rows()Ljava/nio/file/Path;

    move-result-object p0

    .line 89
    new-array v4, v3, [Ljava/nio/file/attribute/FileAttribute;

    invoke-static {p0, v4}, Ljava/nio/file/Files;->createDirectories(Ljava/nio/file/Path;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;

    .line 90
    new-instance v4, Ljava/lang/StringBuilder;

    invoke-static {v0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v0, ".native"

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {p0, v0}, Ljava/nio/file/Path;->resolve(Ljava/lang/String;)Ljava/nio/file/Path;

    move-result-object v0

    .line 91
    new-array v4, v3, [Ljava/nio/file/LinkOption;

    invoke-static {v0, v4}, Ljava/nio/file/Files;->exists(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z

    move-result v4
    :try_end_62
    .catch Ljava/lang/Exception; {:try_start_1c .. :try_end_62} :catch_96
    .catch Ljava/lang/LinkageError; {:try_start_1c .. :try_end_62} :catch_94
    .catchall {:try_start_1c .. :try_end_62} :catchall_a2

    if-eqz v4, :cond_69

    .line 101
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 102
    nop

    .line 91
    return-void

    .line 92
    :cond_69
    :try_start_69
    const-string v4, ".pending-"

    const-string v6, ".tmp"

    new-array v7, v3, [Ljava/nio/file/attribute/FileAttribute;

    invoke-static {p0, v4, v6, v7}, Ljava/nio/file/Files;->createTempFile(Ljava/nio/file/Path;Ljava/lang/String;Ljava/lang/String;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;

    move-result-object v2

    .line 93
    new-array p0, v3, [Ljava/nio/file/OpenOption;

    invoke-static {v2, p1, p0}, Ljava/nio/file/Files;->write(Ljava/nio/file/Path;[B[Ljava/nio/file/OpenOption;)Ljava/nio/file/Path;
    :try_end_78
    .catch Ljava/lang/Exception; {:try_start_69 .. :try_end_78} :catch_96
    .catch Ljava/lang/LinkageError; {:try_start_69 .. :try_end_78} :catch_94
    .catchall {:try_start_69 .. :try_end_78} :catchall_a2

    .line 95
    :try_start_78
    new-array p0, v5, [Ljava/nio/file/CopyOption;

    sget-object p1, Ljava/nio/file/StandardCopyOption;->ATOMIC_MOVE:Ljava/nio/file/StandardCopyOption;

    aput-object p1, p0, v3

    invoke-static {v2, v0, p0}, Ljava/nio/file/Files;->move(Ljava/nio/file/Path;Ljava/nio/file/Path;[Ljava/nio/file/CopyOption;)Ljava/nio/file/Path;
    :try_end_81
    .catch Ljava/nio/file/AtomicMoveNotSupportedException; {:try_start_78 .. :try_end_81} :catch_82
    .catch Ljava/lang/Exception; {:try_start_78 .. :try_end_81} :catch_96
    .catch Ljava/lang/LinkageError; {:try_start_78 .. :try_end_81} :catch_94
    .catchall {:try_start_78 .. :try_end_81} :catchall_a2

    .line 96
    goto :goto_89

    :catch_82
    move-exception p0

    .line 97
    :try_start_83
    new-array p0, v3, [Ljava/nio/file/CopyOption;

    invoke-static {v2, v0, p0}, Ljava/nio/file/Files;->move(Ljava/nio/file/Path;Ljava/nio/file/Path;[Ljava/nio/file/CopyOption;)Ljava/nio/file/Path;
    :try_end_88
    .catch Ljava/lang/Exception; {:try_start_83 .. :try_end_88} :catch_96
    .catch Ljava/lang/LinkageError; {:try_start_83 .. :try_end_88} :catch_94
    .catchall {:try_start_83 .. :try_end_88} :catchall_a2

    .line 99
    nop

    .line 101
    :goto_89
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 102
    if-eqz v2, :cond_b6

    :try_start_8e
    invoke-static {v2}, Ljava/nio/file/Files;->deleteIfExists(Ljava/nio/file/Path;)Z
    :try_end_91
    .catch Ljava/io/IOException; {:try_start_8e .. :try_end_91} :catch_92

    goto :goto_b6

    :catch_92
    move-exception p0

    goto :goto_b6

    .line 99
    :catch_94
    move-exception p0

    goto :goto_ae

    :catch_96
    move-exception p0

    goto :goto_ae

    .line 101
    :cond_98
    :goto_98
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 102
    nop

    .line 87
    return-void

    .line 101
    :cond_9d
    :goto_9d
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 102
    nop

    .line 84
    return-void

    .line 100
    :catchall_a2
    move-exception p0

    .line 101
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 102
    if-eqz v2, :cond_ad

    :try_start_a8
    invoke-static {v2}, Ljava/nio/file/Files;->deleteIfExists(Ljava/nio/file/Path;)Z
    :try_end_ab
    .catch Ljava/io/IOException; {:try_start_a8 .. :try_end_ab} :catch_ac

    goto :goto_ad

    :catch_ac
    move-exception p1

    .line 103
    :cond_ad
    :goto_ad
    throw p0

    .line 101
    :goto_ae
    invoke-virtual {v1}, Landroid/os/Parcel;->recycle()V

    .line 102
    if-eqz v2, :cond_b6

    :try_start_b3
    invoke-static {v2}, Ljava/nio/file/Files;->deleteIfExists(Ljava/nio/file/Path;)Z
    :try_end_b6
    .catch Ljava/io/IOException; {:try_start_b3 .. :try_end_b6} :catch_92

    .line 104
    :cond_b6
    :goto_b6
    return-void

    .line 79
    :cond_b7
    :goto_b7
    return-void
.end method

.method private static read(Llocal/bothistory/LocalArchive;Ljava/lang/String;)Lcom/chess/features/versusbots/FinishedBotGame;
    .registers 9
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 107
    invoke-static {p1}, Llocal/bothistory/HistoryRows;->validKey(Ljava/lang/String;)Z

    move-result v0

    const/4 v1, 0x0

    if-nez v0, :cond_8

    return-object v1

    .line 108
    :cond_8
    invoke-virtual {p0}, Llocal/bothistory/LocalArchive;->rows()Ljava/nio/file/Path;

    move-result-object p0

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-static {p1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v2

    invoke-direct {v0, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v2, ".native"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-interface {p0, v0}, Ljava/nio/file/Path;->resolve(Ljava/lang/String;)Ljava/nio/file/Path;

    move-result-object p0

    .line 109
    const/4 v0, 0x0

    new-array v2, v0, [Ljava/nio/file/LinkOption;

    invoke-static {p0, v2}, Ljava/nio/file/Files;->isRegularFile(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z

    move-result v2

    if-eqz v2, :cond_a9

    invoke-static {p0}, Ljava/nio/file/Files;->size(Ljava/nio/file/Path;)J

    move-result-wide v2

    const-wide/16 v4, 0x1

    cmp-long v2, v2, v4

    if-ltz v2, :cond_a9

    invoke-static {p0}, Ljava/nio/file/Files;->size(Ljava/nio/file/Path;)J

    move-result-wide v2

    const-wide/32 v4, 0x20000

    cmp-long v2, v2, v4

    if-lez v2, :cond_42

    goto :goto_a9

    .line 111
    :cond_42
    invoke-static {p0}, Ljava/nio/file/Files;->readAllBytes(Ljava/nio/file/Path;)[B

    move-result-object p0

    .line 112
    array-length v2, p0

    const/4 v3, 0x1

    if-lt v2, v3, :cond_a8

    array-length v2, p0

    const/high16 v3, 0x20000

    if-le v2, v3, :cond_50

    goto :goto_a8

    .line 113
    :cond_50
    invoke-static {}, Landroid/os/Parcel;->obtain()Landroid/os/Parcel;

    move-result-object v2

    .line 115
    :try_start_54
    array-length v3, p0

    invoke-virtual {v2, p0, v0, v3}, Landroid/os/Parcel;->unmarshall([BII)V

    .line 116
    invoke-virtual {v2, v0}, Landroid/os/Parcel;->setDataPosition(I)V

    .line 117
    sget-object p0, Lcom/chess/features/versusbots/FinishedBotGame;->CREATOR:Landroid/os/Parcelable$Creator;

    invoke-interface {p0, v2}, Landroid/os/Parcelable$Creator;->createFromParcel(Landroid/os/Parcel;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Lcom/chess/features/versusbots/FinishedBotGame;

    .line 118
    if-eqz p0, :cond_9e

    iget-wide v3, p0, Lcom/chess/features/versusbots/FinishedBotGame;->b:J

    const-wide/16 v5, 0x0

    cmp-long v0, v3, v5

    if-gez v0, :cond_9e

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v3, "local-bot-history:"

    invoke-direct {v0, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    iget-object v0, p0, Lcom/chess/features/versusbots/FinishedBotGame;->a:Ljava/lang/String;

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_9e

    invoke-virtual {v2}, Landroid/os/Parcel;->dataAvail()I

    move-result p1

    if-nez p1, :cond_9e

    .line 119
    iget-object p1, p0, Lcom/chess/features/versusbots/FinishedBotGame;->h:Lcom/chess/features/versusbots/BotInfo;

    instance-of p1, p1, Lcom/chess/features/versusbots/BotInfo$ActiveBot;

    if-eqz p1, :cond_9e

    .line 120
    iget-object p1, p0, Lcom/chess/features/versusbots/FinishedBotGame;->h:Lcom/chess/features/versusbots/BotInfo;

    check-cast p1, Lcom/chess/features/versusbots/BotInfo$ActiveBot;

    iget-object p1, p1, Lcom/chess/features/versusbots/BotInfo$ActiveBot;->a:Lcom/chess/features/versusbots/Bot;

    invoke-static {p1}, Llocal/mittens/Speech;->isLocal(Lcom/chess/features/versusbots/Bot;)Z

    move-result p1
    :try_end_9a
    .catchall {:try_start_54 .. :try_end_9a} :catchall_a3

    if-eqz p1, :cond_9e

    move-object v1, p0

    goto :goto_9f

    :cond_9e
    nop

    .line 122
    :goto_9f
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 118
    return-object v1

    .line 121
    :catchall_a3
    move-exception p0

    .line 122
    invoke-virtual {v2}, Landroid/os/Parcel;->recycle()V

    .line 123
    throw p0

    .line 112
    :cond_a8
    :goto_a8
    return-object v1

    .line 110
    :cond_a9
    :goto_a9
    return-object v1
.end method

.method static snapshot(Lcom/chess/features/versusbots/BotGameConfig;Lcom/chess/features/versusbots/game/h1$a;)Lcom/chess/features/versusbots/FinishedBotGame;
    .registers 35

    .line 31
    move-object/from16 v0, p0

    move-object/from16 v1, p1

    const/4 v2, 0x0

    if-eqz v0, :cond_bc

    if-eqz v1, :cond_bc

    :try_start_9
    iget-object v3, v1, Lcom/chess/features/versusbots/game/h1$a;->g:Lcom/chess/entities/GameResult;

    if-eqz v3, :cond_bc

    iget-object v3, v1, Lcom/chess/features/versusbots/game/h1$a;->b:Lcom/chess/entities/Color;

    if-eqz v3, :cond_bc

    .line 32
    iget-object v3, v1, Lcom/chess/features/versusbots/game/h1$a;->f:Lcom/chess/chessboard/variants/standard/StandardPosition;

    if-eqz v3, :cond_bc

    iget-object v3, v1, Lcom/chess/features/versusbots/game/h1$a;->d:Ljava/util/Set;

    if-eqz v3, :cond_bc

    iget-object v3, v0, Lcom/chess/features/versusbots/BotGameConfig;->g:Lcom/chess/entities/GameVariant;

    if-eqz v3, :cond_bc

    iget-object v3, v0, Lcom/chess/features/versusbots/BotGameConfig;->h:Lcom/chess/entities/GameTime;

    if-eqz v3, :cond_bc

    .line 33
    iget-object v3, v1, Lcom/chess/features/versusbots/game/h1$a;->a:Lcom/chess/features/versusbots/Bot;

    invoke-static {v3}, Llocal/mittens/Speech;->isLocal(Lcom/chess/features/versusbots/Bot;)Z

    move-result v3

    if-nez v3, :cond_2b

    goto/16 :goto_bc

    .line 34
    :cond_2b
    iget-object v3, v0, Lcom/chess/features/versusbots/BotGameConfig;->a:Ljava/lang/String;

    invoke-static {v3}, Llocal/bothistory/PgnStore;->name(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 35
    if-nez v3, :cond_34

    return-object v2

    .line 36
    :cond_34
    const/4 v4, 0x6

    const/16 v5, 0x16

    invoke-virtual {v3, v4, v5}, Ljava/lang/String;->substring(II)Ljava/lang/String;

    move-result-object v4

    const/16 v5, 0x10

    invoke-static {v4, v5}, Ljava/lang/Long;->parseUnsignedLong(Ljava/lang/String;I)J

    move-result-wide v4

    const-wide/high16 v6, -0x8000000000000000L

    or-long v10, v4, v6

    .line 37
    const-string v4, "ru"

    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object v5

    invoke-virtual {v5}, Ljava/util/Locale;->getLanguage()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v4, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_58

    const-string v4, "\u041b\u043e\u043a\u0430\u043b\u044c\u043d\u043e"

    goto :goto_5a

    :cond_58
    const-string v4, "Local"

    :goto_5a
    move-object v15, v4

    .line 38
    new-instance v4, Lcom/chess/features/versusbots/FinishedBotGame;

    new-instance v5, Ljava/lang/StringBuilder;

    const-string v6, "local-bot-history:"

    invoke-direct {v5, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v9

    const-string v14, ""

    const-string v16, ""

    .line 39
    new-instance v3, Lcom/chess/features/versusbots/BotInfo$ActiveBot;

    iget-object v5, v1, Lcom/chess/features/versusbots/game/h1$a;->a:Lcom/chess/features/versusbots/Bot;

    invoke-direct {v3, v5}, Lcom/chess/features/versusbots/BotInfo$ActiveBot;-><init>(Lcom/chess/features/versusbots/Bot;)V

    iget-object v5, v1, Lcom/chess/features/versusbots/game/h1$a;->b:Lcom/chess/entities/Color;

    iget-object v6, v0, Lcom/chess/features/versusbots/BotGameConfig;->g:Lcom/chess/entities/GameVariant;

    iget-object v7, v1, Lcom/chess/features/versusbots/game/h1$a;->f:Lcom/chess/chessboard/variants/standard/StandardPosition;

    invoke-virtual {v7}, Lcom/chess/chessboard/variants/standard/StandardPosition;->p()Ljava/lang/String;

    move-result-object v21

    .line 40
    invoke-static/range {p0 .. p0}, Lcom/chess/features/versusbots/game/e0;->a(Lcom/chess/features/versusbots/BotGameConfig;)Lcom/chess/chessboard/variants/standard/StandardPosition;

    move-result-object v7

    invoke-static {v7}, Lcom/chess/chessboard/variants/PositionExtKt;->f(Lcom/chess/chessboard/variants/e;)Ljava/lang/String;

    move-result-object v22

    iget-object v0, v0, Lcom/chess/features/versusbots/BotGameConfig;->h:Lcom/chess/entities/GameTime;

    iget-object v7, v1, Lcom/chess/features/versusbots/game/h1$a;->d:Ljava/util/Set;

    iget-object v8, v1, Lcom/chess/features/versusbots/game/h1$a;->f:Lcom/chess/chessboard/variants/standard/StandardPosition;

    iget-object v8, v8, Lcom/chess/chessboard/variants/standard/StandardPosition;->c:Ljava/util/List;

    invoke-static {v8}, Lcom/chess/chessboard/tcn/TcnEncoderKt;->c(Ljava/util/List;)Ljava/lang/String;

    move-result-object v25

    .line 41
    iget-object v1, v1, Lcom/chess/features/versusbots/game/h1$a;->g:Lcom/chess/entities/GameResult;

    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v27

    sget-object v32, Lcom/chess/features/versusbots/ArchivedGameSyncStatus;->b:Lcom/chess/features/versusbots/ArchivedGameSyncStatus;

    .line 38
    const-wide/16 v12, 0x0

    const/16 v17, 0x0

    const/16 v29, 0x0

    const/16 v30, 0x0

    const/16 v31, 0x0

    move-object v8, v4

    move-object/from16 v18, v3

    move-object/from16 v19, v5

    move-object/from16 v20, v6

    move-object/from16 v23, v0

    move-object/from16 v24, v7

    move-object/from16 v26, v1

    invoke-direct/range {v8 .. v32}, Lcom/chess/features/versusbots/FinishedBotGame;-><init>(Ljava/lang/String;JJLjava/lang/String;Ljava/lang/String;Ljava/lang/String;ILcom/chess/features/versusbots/BotInfo;Lcom/chess/entities/Color;Lcom/chess/entities/GameVariant;Ljava/lang/String;Ljava/lang/String;Lcom/chess/entities/GameTime;Ljava/util/Set;Ljava/lang/String;Lcom/chess/entities/GameResult;JLjava/lang/Integer;Ljava/lang/Float;Ljava/lang/Float;Lcom/chess/features/versusbots/ArchivedGameSyncStatus;)V
    :try_end_b7
    .catch Ljava/lang/Exception; {:try_start_9 .. :try_end_b7} :catch_ba
    .catch Ljava/lang/LinkageError; {:try_start_9 .. :try_end_b7} :catch_b8

    return-object v4

    .line 42
    :catch_b8
    move-exception v0

    goto :goto_bb

    :catch_ba
    move-exception v0

    .line 43
    :goto_bb
    return-object v2

    .line 33
    :cond_bc
    :goto_bc
    return-object v2
.end method

.method private static validKey(Ljava/lang/String;)Z
    .registers 2

    .line 127
    if-eqz p0, :cond_c

    const-string v0, "Local-[0-9a-f]{32}\\.pgn"

    invoke-virtual {p0, v0}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result p0

    if-eqz p0, :cond_c

    const/4 p0, 0x1

    return p0

    :cond_c
    const/4 p0, 0x0

    return p0
.end method
