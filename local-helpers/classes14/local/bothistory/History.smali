.class public final Llocal/bothistory/History;
.super Ljava/lang/Object;
.source "History.java"


# static fields
.field private static final DIR:Ljava/lang/String;

.field private static final IO:Ljava/util/concurrent/ThreadPoolExecutor;

.field private static volatile archive:Llocal/bothistory/LocalArchive;

.field private static volatile context:Landroid/content/Context;


# direct methods
.method static constructor <clinit>()V
    .registers 8

    .line 19
    new-instance v0, Ljava/lang/StringBuilder;

    sget-object v1, Landroid/os/Environment;->DIRECTORY_DOWNLOADS:Ljava/lang/String;

    invoke-static {v1}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v1, "/Chess.com Local Games/"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    sput-object v0, Llocal/bothistory/History;->DIR:Ljava/lang/String;

    .line 20
    new-instance v0, Ljava/util/concurrent/ThreadPoolExecutor;

    sget-object v6, Ljava/util/concurrent/TimeUnit;->SECONDS:Ljava/util/concurrent/TimeUnit;

    new-instance v7, Ljava/util/concurrent/LinkedBlockingQueue;

    const/16 v1, 0x18

    invoke-direct {v7, v1}, Ljava/util/concurrent/LinkedBlockingQueue;-><init>(I)V

    const/4 v2, 0x0

    const/4 v3, 0x1

    const-wide/16 v4, 0x19

    move-object v1, v0

    invoke-direct/range {v1 .. v7}, Ljava/util/concurrent/ThreadPoolExecutor;-><init>(IIJLjava/util/concurrent/TimeUnit;Ljava/util/concurrent/BlockingQueue;)V

    sput-object v0, Llocal/bothistory/History;->IO:Ljava/util/concurrent/ThreadPoolExecutor;

    .line 22
    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 23
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static archive()Llocal/bothistory/LocalArchive;
    .registers 1

    .line 50
    sget-object v0, Llocal/bothistory/History;->archive:Llocal/bothistory/LocalArchive;

    return-object v0
.end method

.method public static attach(Landroid/content/Context;)V
    .registers 4

    .line 25
    if-eqz p0, :cond_25

    sget-object v0, Llocal/bothistory/History;->context:Landroid/content/Context;

    if-eqz v0, :cond_7

    goto :goto_25

    .line 26
    :cond_7
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    .line 27
    if-eqz p0, :cond_24

    .line 28
    new-instance v0, Llocal/bothistory/LocalArchive;

    invoke-virtual {p0}, Landroid/content/Context;->getNoBackupFilesDir()Ljava/io/File;

    move-result-object v1

    invoke-virtual {v1}, Ljava/io/File;->toPath()Ljava/nio/file/Path;

    move-result-object v1

    const-string v2, "local-bot-games-v1"

    invoke-interface {v1, v2}, Ljava/nio/file/Path;->resolve(Ljava/lang/String;)Ljava/nio/file/Path;

    move-result-object v1

    invoke-direct {v0, v1}, Llocal/bothistory/LocalArchive;-><init>(Ljava/nio/file/Path;)V

    sput-object v0, Llocal/bothistory/History;->archive:Llocal/bothistory/LocalArchive;

    .line 29
    sput-object p0, Llocal/bothistory/History;->context:Landroid/content/Context;

    .line 31
    :cond_24
    return-void

    .line 25
    :cond_25
    :goto_25
    return-void
.end method

.method private static commit(Landroid/content/ContentResolver;Ljava/lang/String;[B)Z
    .registers 14

    .line 65
    const-string v0, "is_pending"

    .line 67
    const/4 v1, 0x0

    const/4 v2, 0x0

    :try_start_4
    const-string v3, "external_primary"

    invoke-static {v3}, Landroid/provider/MediaStore$Downloads;->getContentUri(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v3

    .line 68
    const-string v7, "_display_name=? AND relative_path=? AND is_pending=0"
    :try_end_c
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_c} :catch_bf

    .line 69
    :try_start_c
    const-string v4, "_id"

    filled-new-array {v4}, [Ljava/lang/String;

    move-result-object v6

    sget-object v4, Llocal/bothistory/History;->DIR:Ljava/lang/String;

    filled-new-array {p1, v4}, [Ljava/lang/String;

    move-result-object v8

    const/4 v9, 0x0

    move-object v4, p0

    move-object v5, v3

    invoke-virtual/range {v4 .. v9}, Landroid/content/ContentResolver;->query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object v4
    :try_end_1f
    .catchall {:try_start_c .. :try_end_1f} :catchall_b4

    .line 70
    const/4 v5, 0x1

    if-eqz v4, :cond_3b

    :try_start_22
    invoke-interface {v4}, Landroid/database/Cursor;->moveToFirst()Z

    move-result v6
    :try_end_26
    .catchall {:try_start_22 .. :try_end_26} :catchall_2e

    if-eqz v6, :cond_3b

    .line 71
    if-eqz v4, :cond_2d

    :try_start_2a
    invoke-interface {v4}, Landroid/database/Cursor;->close()V
    :try_end_2d
    .catchall {:try_start_2a .. :try_end_2d} :catchall_b4

    .line 70
    :cond_2d
    return v5

    .line 71
    :catchall_2e
    move-exception p1

    if-eqz v4, :cond_34

    :try_start_31
    invoke-interface {v4}, Landroid/database/Cursor;->close()V

    :cond_34
    throw p1
    :try_end_35
    .catchall {:try_start_31 .. :try_end_35} :catchall_35

    :catchall_35
    move-exception p2

    move-object v10, p2

    move-object p2, p1

    move-object p1, v10

    goto/16 :goto_b6

    :cond_3b
    if-eqz v4, :cond_40

    :try_start_3d
    invoke-interface {v4}, Landroid/database/Cursor;->close()V
    :try_end_40
    .catchall {:try_start_3d .. :try_end_40} :catchall_b4

    .line 72
    :cond_40
    :try_start_40
    new-instance v4, Landroid/content/ContentValues;

    invoke-direct {v4}, Landroid/content/ContentValues;-><init>()V

    .line 73
    const-string v6, "_display_name"

    invoke-virtual {v4, v6, p1}, Landroid/content/ContentValues;->put(Ljava/lang/String;Ljava/lang/String;)V

    .line 74
    const-string p1, "mime_type"

    const-string v6, "application/x-chess-pgn"

    invoke-virtual {v4, p1, v6}, Landroid/content/ContentValues;->put(Ljava/lang/String;Ljava/lang/String;)V

    .line 75
    const-string p1, "relative_path"

    sget-object v6, Llocal/bothistory/History;->DIR:Ljava/lang/String;

    invoke-virtual {v4, p1, v6}, Landroid/content/ContentValues;->put(Ljava/lang/String;Ljava/lang/String;)V

    .line 76
    invoke-static {v5}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p1

    invoke-virtual {v4, v0, p1}, Landroid/content/ContentValues;->put(Ljava/lang/String;Ljava/lang/Integer;)V

    .line 77
    invoke-virtual {p0, v3, v4}, Landroid/content/ContentResolver;->insert(Landroid/net/Uri;Landroid/content/ContentValues;)Landroid/net/Uri;

    move-result-object p1
    :try_end_63
    .catch Ljava/lang/Exception; {:try_start_40 .. :try_end_63} :catch_bf

    .line 78
    if-nez p1, :cond_66

    return v1

    .line 79
    :cond_66
    :try_start_66
    const-string v3, "wt"

    invoke-virtual {p0, p1, v3}, Landroid/content/ContentResolver;->openOutputStream(Landroid/net/Uri;Ljava/lang/String;)Ljava/io/OutputStream;

    move-result-object v3
    :try_end_6c
    .catchall {:try_start_66 .. :try_end_6c} :catchall_a7

    .line 80
    if-eqz v3, :cond_94

    .line 81
    :try_start_6e
    invoke-virtual {v3, p2}, Ljava/io/OutputStream;->write([B)V
    :try_end_71
    .catchall {:try_start_6e .. :try_end_71} :catchall_92

    .line 82
    if-eqz v3, :cond_76

    :try_start_73
    invoke-virtual {v3}, Ljava/io/OutputStream;->close()V
    :try_end_76
    .catchall {:try_start_73 .. :try_end_76} :catchall_a7

    .line 83
    :cond_76
    :try_start_76
    new-instance p2, Landroid/content/ContentValues;

    invoke-direct {p2}, Landroid/content/ContentValues;-><init>()V

    .line 84
    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    invoke-virtual {p2, v0, v3}, Landroid/content/ContentValues;->put(Ljava/lang/String;Ljava/lang/Integer;)V

    .line 85
    invoke-virtual {p0, p1, p2, v2, v2}, Landroid/content/ContentResolver;->update(Landroid/net/Uri;Landroid/content/ContentValues;Ljava/lang/String;[Ljava/lang/String;)I

    move-result p2

    if-ne p2, v5, :cond_8a

    .line 86
    nop

    .line 87
    return v5

    .line 85
    :cond_8a
    new-instance p2, Ljava/lang/IllegalStateException;

    const-string v0, "Publish failed"

    invoke-direct {p2, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p2
    :try_end_92
    .catch Ljava/lang/Exception; {:try_start_76 .. :try_end_92} :catch_b2

    .line 82
    :catchall_92
    move-exception p2

    goto :goto_9c

    .line 80
    :cond_94
    :try_start_94
    new-instance p2, Ljava/lang/IllegalStateException;

    const-string v0, "Output unavailable"

    invoke-direct {p2, v0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p2
    :try_end_9c
    .catchall {:try_start_94 .. :try_end_9c} :catchall_92

    .line 82
    :goto_9c
    if-eqz v3, :cond_a1

    :try_start_9e
    invoke-virtual {v3}, Ljava/io/OutputStream;->close()V

    :cond_a1
    throw p2
    :try_end_a2
    .catchall {:try_start_9e .. :try_end_a2} :catchall_a2

    :catchall_a2
    move-exception v0

    move-object v10, v0

    move-object v0, p2

    move-object p2, v10

    goto :goto_a9

    :catchall_a7
    move-exception p2

    move-object v0, v2

    :goto_a9
    if-eqz v0, :cond_b1

    if-eq v0, p2, :cond_b0

    :try_start_ad
    invoke-virtual {v0, p2}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_b0
    move-object p2, v0

    :cond_b1
    throw p2
    :try_end_b2
    .catch Ljava/lang/Exception; {:try_start_ad .. :try_end_b2} :catch_b2

    .line 88
    :catch_b2
    move-exception p2

    goto :goto_c1

    .line 71
    :catchall_b4
    move-exception p1

    move-object p2, v2

    :goto_b6
    if-eqz p2, :cond_be

    if-eq p2, p1, :cond_bd

    :try_start_ba
    invoke-virtual {p2, p1}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_bd
    move-object p1, p2

    :cond_be
    throw p1
    :try_end_bf
    .catch Ljava/lang/Exception; {:try_start_ba .. :try_end_bf} :catch_bf

    .line 88
    :catch_bf
    move-exception p1

    move-object p1, v2

    .line 89
    :goto_c1
    if-eqz p1, :cond_c8

    :try_start_c3
    invoke-virtual {p0, p1, v2, v2}, Landroid/content/ContentResolver;->delete(Landroid/net/Uri;Ljava/lang/String;[Ljava/lang/String;)I
    :try_end_c6
    .catch Ljava/lang/Exception; {:try_start_c3 .. :try_end_c6} :catch_c7

    goto :goto_c8

    :catch_c7
    move-exception p0

    .line 90
    :cond_c8
    :goto_c8
    return v1
.end method

.method static export(Ljava/lang/String;Ljava/lang/String;Ljava/util/function/Consumer;)V
    .registers 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "Ljava/util/function/Consumer<",
            "Ljava/lang/Boolean;",
            ">;)V"
        }
    .end annotation

    .line 53
    sget-object v0, Llocal/bothistory/History;->context:Landroid/content/Context;

    .line 54
    invoke-static {p1}, Llocal/bothistory/PgnStore;->completed(Ljava/lang/String;)[B

    move-result-object p1

    .line 55
    const/4 v1, 0x0

    .line 56
    invoke-static {v1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v1

    .line 55
    if-eqz v0, :cond_30

    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x1d

    if-lt v2, v3, :cond_30

    if-eqz p1, :cond_30

    if-eqz p0, :cond_30

    const-string v2, "Local-[0-9a-f]{32}\\.pgn"

    invoke-virtual {p0, v2}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_20

    goto :goto_30

    .line 60
    :cond_20
    :try_start_20
    sget-object v2, Llocal/bothistory/History;->IO:Ljava/util/concurrent/ThreadPoolExecutor;

    new-instance v3, Llocal/bothistory/History$$ExternalSyntheticLambda0;

    invoke-direct {v3, p2, v0, p0, p1}, Llocal/bothistory/History$$ExternalSyntheticLambda0;-><init>(Ljava/util/function/Consumer;Landroid/content/Context;Ljava/lang/String;[B)V

    invoke-virtual {v2, v3}, Ljava/util/concurrent/ThreadPoolExecutor;->execute(Ljava/lang/Runnable;)V
    :try_end_2a
    .catch Ljava/util/concurrent/RejectedExecutionException; {:try_start_20 .. :try_end_2a} :catch_2b

    .line 61
    goto :goto_2f

    :catch_2b
    move-exception p0

    invoke-interface {p2, v1}, Ljava/util/function/Consumer;->accept(Ljava/lang/Object;)V

    .line 62
    :goto_2f
    return-void

    .line 56
    :cond_30
    :goto_30
    invoke-interface {p2, v1}, Ljava/util/function/Consumer;->accept(Ljava/lang/Object;)V

    .line 57
    return-void
.end method

.method static synthetic lambda$0(Llocal/bothistory/LocalArchive;Ljava/lang/String;Ljava/lang/String;ZJ[BLcom/chess/features/versusbots/FinishedBotGame;)V
    .registers 8

    .line 42
    if-eqz p0, :cond_b

    .line 43
    :try_start_2
    invoke-virtual/range {p0 .. p6}, Llocal/bothistory/LocalArchive;->save(Ljava/lang/String;Ljava/lang/String;ZJ[B)Z

    .line 44
    invoke-static {p0, p7}, Llocal/bothistory/HistoryRows;->persist(Llocal/bothistory/LocalArchive;Lcom/chess/features/versusbots/FinishedBotGame;)V
    :try_end_8
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_8} :catch_9

    goto :goto_a

    .line 45
    :catch_9
    move-exception p0

    :goto_a
    nop

    .line 46
    :cond_b
    return-void
.end method

.method static synthetic lambda$1(Ljava/util/function/Consumer;Landroid/content/Context;Ljava/lang/String;[B)V
    .registers 4

    .line 60
    invoke-virtual {p1}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p1

    invoke-static {p1, p2, p3}, Llocal/bothistory/History;->commit(Landroid/content/ContentResolver;Ljava/lang/String;[B)Z

    move-result p1

    invoke-static {p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p1

    invoke-interface {p0, p1}, Ljava/util/function/Consumer;->accept(Ljava/lang/Object;)V

    return-void
.end method

.method public static save(Ljava/lang/String;Ljava/lang/String;ZLjava/lang/String;Lcom/chess/features/versusbots/FinishedBotGame;)V
    .registers 15

    .line 33
    sget-object v0, Llocal/bothistory/History;->context:Landroid/content/Context;

    .line 34
    if-nez v0, :cond_5

    return-void

    .line 36
    :cond_5
    :try_start_5
    invoke-static {p0}, Llocal/bothistory/PgnStore;->name(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v3

    .line 37
    invoke-static {p3}, Llocal/bothistory/PgnStore;->completed(Ljava/lang/String;)[B

    move-result-object v8

    .line 38
    if-eqz v3, :cond_27

    if-nez v8, :cond_12

    goto :goto_27

    .line 39
    :cond_12
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v6

    .line 40
    sget-object v2, Llocal/bothistory/History;->archive:Llocal/bothistory/LocalArchive;

    .line 41
    sget-object p0, Llocal/bothistory/History;->IO:Ljava/util/concurrent/ThreadPoolExecutor;

    new-instance p3, Llocal/bothistory/History$$ExternalSyntheticLambda1;

    move-object v1, p3

    move-object v4, p1

    move v5, p2

    move-object v9, p4

    invoke-direct/range {v1 .. v9}, Llocal/bothistory/History$$ExternalSyntheticLambda1;-><init>(Llocal/bothistory/LocalArchive;Ljava/lang/String;Ljava/lang/String;ZJ[BLcom/chess/features/versusbots/FinishedBotGame;)V

    invoke-virtual {p0, p3}, Ljava/util/concurrent/ThreadPoolExecutor;->execute(Ljava/lang/Runnable;)V
    :try_end_26
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_26} :catch_28

    goto :goto_29

    .line 38
    :cond_27
    :goto_27
    return-void

    .line 47
    :catch_28
    move-exception p0

    :goto_29
    nop

    .line 48
    return-void
.end method
