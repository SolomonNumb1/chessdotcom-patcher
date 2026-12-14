.class public final Llocal/retired/AngryDuo;
.super Ljava/lang/Object;
.source "AngryDuo.java"


# static fields
.field private static final ANGRY_LEVEL:I = 0x11

.field private static final OPENINGS:[[Ljava/lang/String;

.field private static final STARTING_POSITION:Ljava/lang/String; = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - "

.field private static final USERNAME:Ljava/lang/String; = "local-retired-duolingo-duo-01"


# direct methods
.method static constructor <clinit>()V
    .registers 13

    .line 18
    const-string v0, "c2c4"

    filled-new-array {v0}, [Ljava/lang/String;

    move-result-object v1

    const-string v0, "b2b4"

    filled-new-array {v0}, [Ljava/lang/String;

    move-result-object v2

    const-string v0, "f2f4"

    filled-new-array {v0}, [Ljava/lang/String;

    move-result-object v3

    const-string v0, "d2d4"

    const-string v4, "f7f5"

    filled-new-array {v0, v4}, [Ljava/lang/String;

    move-result-object v4

    const-string v0, "e7e6"

    const-string v5, "e2e4"

    filled-new-array {v5, v0}, [Ljava/lang/String;

    move-result-object v0

    const-string v6, "e7e5"

    const-string v7, "f1b5"

    filled-new-array {v5, v6, v7}, [Ljava/lang/String;

    move-result-object v8

    const-string v9, "g8f6"

    const-string v10, "g1f3"

    filled-new-array {v5, v6, v10, v9}, [Ljava/lang/String;

    move-result-object v9

    const-string v11, "b8c6"

    filled-new-array {v5, v6, v10, v11, v7}, [Ljava/lang/String;

    move-result-object v12

    const-string v7, "f1c4"

    filled-new-array {v5, v6, v10, v11, v7}, [Ljava/lang/String;

    move-result-object v10

    move-object v5, v0

    move-object v6, v8

    move-object v7, v9

    move-object v8, v12

    move-object v9, v10

    filled-new-array/range {v1 .. v9}, [[Ljava/lang/String;

    move-result-object v0

    sput-object v0, Llocal/retired/AngryDuo;->OPENINGS:[[Ljava/lang/String;

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 30
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static select(Lcom/chess/features/versusbots/Bot;Lcom/chess/chessboard/variants/e;Lcom/chess/features/versusbots/ChessEngineSettings;)Lcom/chess/features/versusbots/ChessEngineSettings;
    .registers 11

    .line 33
    const-string v0, "local-retired-duolingo-duo-01"

    invoke-virtual {p0}, Lcom/chess/features/versusbots/Bot;->d()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_81

    instance-of p0, p1, Lcom/chess/chessboard/variants/standard/StandardPosition;

    if-nez p0, :cond_12

    goto/16 :goto_81

    .line 36
    :cond_12
    invoke-interface {p1}, Lcom/chess/chessboard/variants/e;->i()Ljava/util/List;

    move-result-object p0

    .line 37
    invoke-interface {p0}, Ljava/util/List;->isEmpty()Z

    move-result p1

    if-nez p1, :cond_80

    const/4 p1, 0x0

    invoke-interface {p0, p1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lcom/chess/chessboard/history/g;

    iget-object v0, v0, Lcom/chess/chessboard/history/g;->a:Lcom/chess/chessboard/variants/e;

    invoke-interface {v0}, Lcom/chess/chessboard/variants/e;->p()Ljava/lang/String;

    move-result-object v0

    const-string v1, "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - "

    invoke-virtual {v0, v1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_32

    goto :goto_80

    .line 41
    :cond_32
    const/4 v0, 0x5

    invoke-interface {p0}, Ljava/util/List;->size()I

    move-result v1

    invoke-static {v0, v1}, Ljava/lang/Math;->min(II)I

    move-result v0

    new-array v1, v0, [Ljava/lang/String;

    .line 42
    move v2, p1

    :goto_3e
    if-ge v2, v0, :cond_4f

    .line 43
    invoke-interface {p0, v2}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Lcom/chess/chessboard/history/g;

    invoke-static {v3}, Lcom/chess/chessboard/compengine/MoveConverterKt;->a(Lcom/chess/chessboard/history/g;)Ljava/lang/String;

    move-result-object v3

    aput-object v3, v1, v2

    .line 42
    add-int/lit8 v2, v2, 0x1

    goto :goto_3e

    .line 45
    :cond_4f
    sget-object p0, Llocal/retired/AngryDuo;->OPENINGS:[[Ljava/lang/String;

    array-length v0, p0

    :goto_52
    if-ge p1, v0, :cond_7f

    aget-object v2, p0, p1

    .line 46
    invoke-static {v1, v2}, Llocal/retired/AngryDuo;->startsWith([Ljava/lang/String;[Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_7c

    .line 47
    iget-object p0, p2, Lcom/chess/features/versusbots/ChessEngineSettings;->b:Ljava/lang/Integer;

    if-nez p0, :cond_62

    const/4 p0, 0x0

    goto :goto_68

    :cond_62
    const/16 p0, 0x11

    invoke-static {p0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p0

    :goto_68
    move-object v4, p0

    .line 48
    new-instance p0, Lcom/chess/features/versusbots/ChessEngineSettings;

    iget v2, p2, Lcom/chess/features/versusbots/ChessEngineSettings;->g:I

    sget-object v3, Lcom/chess/compengine/Personality;->AGGRESSIVE:Lcom/chess/compengine/Personality;

    iget-object v5, p2, Lcom/chess/features/versusbots/ChessEngineSettings;->d:Ljava/lang/String;

    iget-object v6, p2, Lcom/chess/features/versusbots/ChessEngineSettings;->e:Ljava/lang/String;

    iget-boolean v7, p2, Lcom/chess/features/versusbots/ChessEngineSettings;->f:Z

    const/16 v1, 0x11

    move-object v0, p0

    invoke-direct/range {v0 .. v7}, Lcom/chess/features/versusbots/ChessEngineSettings;-><init>(IILcom/chess/compengine/Personality;Ljava/lang/Integer;Ljava/lang/String;Ljava/lang/String;Z)V

    return-object p0

    .line 45
    :cond_7c
    add-int/lit8 p1, p1, 0x1

    goto :goto_52

    .line 52
    :cond_7f
    return-object p2

    .line 38
    :cond_80
    :goto_80
    return-object p2

    .line 34
    :cond_81
    :goto_81
    return-object p2
.end method

.method private static startsWith([Ljava/lang/String;[Ljava/lang/String;)Z
    .registers 6

    .line 56
    array-length v0, p0

    array-length v1, p1

    const/4 v2, 0x0

    if-ge v0, v1, :cond_6

    .line 57
    return v2

    .line 59
    :cond_6
    move v0, v2

    :goto_7
    array-length v1, p1

    if-ge v0, v1, :cond_18

    .line 60
    aget-object v1, p1, v0

    aget-object v3, p0, v0

    invoke-virtual {v1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_15

    .line 61
    return v2

    .line 59
    :cond_15
    add-int/lit8 v0, v0, 0x1

    goto :goto_7

    .line 64
    :cond_18
    const/4 p0, 0x1

    return p0
.end method
