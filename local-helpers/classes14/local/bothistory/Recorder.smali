.class public final Llocal/bothistory/Recorder;
.super Ljava/lang/Object;
.source "Recorder.java"


# direct methods
.method private constructor <init>()V
    .registers 1

    .line 25
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static clean(Ljava/lang/String;)Ljava/lang/String;
    .registers 4

    .line 52
    const/4 v0, 0x0

    if-nez p0, :cond_4

    return-object v0

    .line 53
    :cond_4
    const/16 v1, 0x22

    const/16 v2, 0x27

    invoke-virtual {p0, v1, v2}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const/16 v1, 0x5c

    const/16 v2, 0x20

    invoke-virtual {p0, v1, v2}, Ljava/lang/String;->replace(CC)Ljava/lang/String;

    move-result-object p0

    const-string v1, "[\\p{Cntrl}]+"

    const-string v2, " "

    invoke-virtual {p0, v1, v2}, Ljava/lang/String;->replaceAll(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 54
    invoke-virtual {p0}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_30

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v1

    const/16 v2, 0x64

    if-le v1, v2, :cond_2f

    goto :goto_30

    :cond_2f
    move-object v0, p0

    :cond_30
    :goto_30
    return-object v0
.end method

.method public static record(Lcom/chess/features/versusbots/BotGameConfig;Lcom/chess/features/versusbots/game/h1$a;)V
    .registers 24

    .line 28
    move-object/from16 v0, p0

    move-object/from16 v1, p1

    if-eqz v0, :cond_102

    if-eqz v1, :cond_102

    :try_start_8
    iget-object v2, v1, Lcom/chess/features/versusbots/game/h1$a;->a:Lcom/chess/features/versusbots/Bot;

    if-eqz v2, :cond_102

    iget-object v2, v1, Lcom/chess/features/versusbots/game/h1$a;->g:Lcom/chess/entities/GameResult;

    if-eqz v2, :cond_102

    iget-object v2, v1, Lcom/chess/features/versusbots/game/h1$a;->b:Lcom/chess/entities/Color;

    if-eqz v2, :cond_102

    iget-object v2, v1, Lcom/chess/features/versusbots/game/h1$a;->f:Lcom/chess/chessboard/variants/standard/StandardPosition;

    if-eqz v2, :cond_102

    iget-object v2, v1, Lcom/chess/features/versusbots/game/h1$a;->f:Lcom/chess/chessboard/variants/standard/StandardPosition;

    iget-object v2, v2, Lcom/chess/chessboard/variants/standard/StandardPosition;->c:Ljava/util/List;

    if-eqz v2, :cond_102

    .line 29
    iget-object v2, v1, Lcom/chess/features/versusbots/game/h1$a;->f:Lcom/chess/chessboard/variants/standard/StandardPosition;

    iget-object v2, v2, Lcom/chess/chessboard/variants/standard/StandardPosition;->c:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result v2

    const/16 v3, 0x1000

    if-gt v2, v3, :cond_102

    iget-object v2, v1, Lcom/chess/features/versusbots/game/h1$a;->a:Lcom/chess/features/versusbots/Bot;

    invoke-static {v2}, Llocal/mittens/Speech;->isLocal(Lcom/chess/features/versusbots/Bot;)Z

    move-result v2

    if-nez v2, :cond_34

    goto/16 :goto_102

    .line 30
    :cond_34
    new-instance v2, Ljava/util/ArrayList;

    iget-object v3, v1, Lcom/chess/features/versusbots/game/h1$a;->f:Lcom/chess/chessboard/variants/standard/StandardPosition;

    iget-object v3, v3, Lcom/chess/chessboard/variants/standard/StandardPosition;->c:Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->size()I

    move-result v3

    invoke-direct {v2, v3}, Ljava/util/ArrayList;-><init>(I)V

    .line 31
    iget-object v3, v1, Lcom/chess/features/versusbots/game/h1$a;->f:Lcom/chess/chessboard/variants/standard/StandardPosition;

    iget-object v3, v3, Lcom/chess/chessboard/variants/standard/StandardPosition;->c:Ljava/util/List;

    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :goto_49
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-nez v4, :cond_ed

    .line 32
    invoke-static {v2}, Lcom/chess/advstats/g;->b0(Ljava/lang/Iterable;)Ljava/lang/String;

    move-result-object v21

    .line 33
    invoke-static/range {p0 .. p0}, Lcom/chess/features/versusbots/game/e0;->a(Lcom/chess/features/versusbots/BotGameConfig;)Lcom/chess/chessboard/variants/standard/StandardPosition;

    move-result-object v2

    .line 34
    if-eqz v2, :cond_ec

    if-nez v21, :cond_5d

    goto/16 :goto_ec

    .line 35
    :cond_5d
    invoke-static {v2}, Lcom/chess/chessboard/variants/PositionExtKt;->f(Lcom/chess/chessboard/variants/e;)Ljava/lang/String;

    move-result-object v19

    .line 36
    if-eqz v19, :cond_eb

    invoke-virtual/range {v19 .. v19}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_6b

    goto/16 :goto_eb

    .line 37
    :cond_6b
    iget-object v2, v1, Lcom/chess/features/versusbots/game/h1$a;->a:Lcom/chess/features/versusbots/Bot;

    invoke-static {v2}, Lcom/chess/features/versusbots/n;->e(Lcom/chess/features/versusbots/Bot;)Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Llocal/bothistory/Recorder;->clean(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 38
    if-nez v2, :cond_78

    return-void

    .line 39
    :cond_78
    iget-object v3, v1, Lcom/chess/features/versusbots/game/h1$a;->b:Lcom/chess/entities/Color;

    sget-object v4, Lcom/chess/entities/Color;->WHITE:Lcom/chess/entities/Color;
    :try_end_7c
    .catch Ljava/lang/RuntimeException; {:try_start_8 .. :try_end_7c} :catch_ff
    .catch Ljava/lang/LinkageError; {:try_start_8 .. :try_end_7c} :catch_fd

    const/4 v5, 0x1

    const/4 v6, 0x0

    if-ne v3, v4, :cond_82

    move v3, v5

    goto :goto_83

    :cond_82
    move v3, v6

    .line 40
    :goto_83
    const-string v4, "Player"

    if-eqz v3, :cond_89

    move-object v10, v4

    goto :goto_8a

    :cond_89
    move-object v10, v2

    :goto_8a
    if-eqz v3, :cond_8e

    move-object v11, v2

    goto :goto_8f

    :cond_8e
    move-object v11, v4

    .line 41
    :goto_8f
    :try_start_8f
    new-instance v4, Ljava/text/SimpleDateFormat;

    const-string v7, "yyyy.MM.dd"

    sget-object v8, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-direct {v4, v7, v8}, Ljava/text/SimpleDateFormat;-><init>(Ljava/lang/String;Ljava/util/Locale;)V

    .line 42
    const-string v7, "UTC"

    invoke-static {v7}, Ljava/util/TimeZone;->getTimeZone(Ljava/lang/String;)Ljava/util/TimeZone;

    move-result-object v7

    invoke-virtual {v4, v7}, Ljava/text/SimpleDateFormat;->setTimeZone(Ljava/util/TimeZone;)V

    .line 43
    new-instance v7, Ljava/util/Date;

    invoke-direct {v7}, Ljava/util/Date;-><init>()V

    invoke-virtual {v4, v7}, Ljava/text/SimpleDateFormat;->format(Ljava/util/Date;)Ljava/lang/String;

    move-result-object v7

    .line 44
    iget-object v4, v0, Lcom/chess/features/versusbots/BotGameConfig;->h:Lcom/chess/entities/GameTime;

    if-nez v4, :cond_b2

    const/4 v4, 0x0

    :goto_af
    move-object/from16 v18, v4

    goto :goto_bb

    :cond_b2
    sget-object v4, Lcom/chess/entities/GameTime;->Companion:Lcom/chess/entities/GameTime$Companion;

    iget-object v8, v0, Lcom/chess/features/versusbots/BotGameConfig;->h:Lcom/chess/entities/GameTime;

    invoke-virtual {v4, v8}, Lcom/chess/entities/GameTime$Companion;->toPgnTimeControl(Lcom/chess/entities/GameTime;)Ljava/lang/String;

    move-result-object v4

    goto :goto_af

    .line 45
    :goto_bb
    iget-object v4, v0, Lcom/chess/features/versusbots/BotGameConfig;->g:Lcom/chess/entities/GameVariant;

    sget-object v8, Lcom/chess/entities/GameVariant;->CHESS_960:Lcom/chess/entities/GameVariant;

    if-ne v4, v8, :cond_c2

    goto :goto_c3

    :cond_c2
    move v5, v6

    :goto_c3
    const-string v6, "Local bot game"

    const-string v9, "Local"

    .line 46
    sget-object v4, Lcom/chess/entities/GameResult;->Companion:Lcom/chess/entities/GameResult$Companion;

    iget-object v8, v1, Lcom/chess/features/versusbots/game/h1$a;->g:Lcom/chess/entities/GameResult;

    invoke-virtual {v4, v8}, Lcom/chess/entities/GameResult$Companion;->toSimpleGameResult(Lcom/chess/entities/GameResult;)Lcom/chess/entities/SimpleGameResult;

    move-result-object v15

    .line 47
    iget-object v4, v1, Lcom/chess/features/versusbots/game/h1$a;->g:Lcom/chess/entities/GameResult;

    invoke-static {v4, v10, v11}, Lcom/chess/entities/GameEndResultUtilsKt;->getPgnTerminationString(Lcom/chess/entities/GameResult;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v20

    .line 45
    const/4 v8, 0x0

    const/4 v12, 0x0

    const/4 v13, 0x0

    const/4 v14, 0x0

    const/16 v16, 0x0

    const/16 v17, 0x0

    invoke-static/range {v5 .. v21}, Lcom/chess/chessboard/pgn/PgnEncoder;->b(ZLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lcom/chess/entities/SimpleGameResult;Ljava/lang/Integer;Ljava/lang/Integer;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v4

    .line 48
    iget-object v5, v0, Lcom/chess/features/versusbots/BotGameConfig;->a:Ljava/lang/String;

    invoke-static/range {p0 .. p1}, Llocal/bothistory/HistoryRows;->snapshot(Lcom/chess/features/versusbots/BotGameConfig;Lcom/chess/features/versusbots/game/h1$a;)Lcom/chess/features/versusbots/FinishedBotGame;

    move-result-object v0

    invoke-static {v5, v2, v3, v4, v0}, Llocal/bothistory/History;->save(Ljava/lang/String;Ljava/lang/String;ZLjava/lang/String;Lcom/chess/features/versusbots/FinishedBotGame;)V

    goto :goto_100

    .line 36
    :cond_eb
    :goto_eb
    return-void

    .line 34
    :cond_ec
    :goto_ec
    return-void

    .line 31
    :cond_ed
    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    new-instance v5, Lcom/chess/chessboard/vm/history/h;

    check-cast v4, Lcom/chess/chessboard/history/g;

    invoke-direct {v5, v4}, Lcom/chess/chessboard/vm/history/h;-><init>(Lcom/chess/chessboard/history/g;)V

    invoke-virtual {v2, v5}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z
    :try_end_fb
    .catch Ljava/lang/RuntimeException; {:try_start_8f .. :try_end_fb} :catch_ff
    .catch Ljava/lang/LinkageError; {:try_start_8f .. :try_end_fb} :catch_fd

    goto/16 :goto_49

    .line 49
    :catch_fd
    move-exception v0

    goto :goto_100

    :catch_ff
    move-exception v0

    :goto_100
    nop

    .line 50
    return-void

    .line 29
    :cond_102
    :goto_102
    return-void
.end method
