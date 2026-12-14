.class final Llocal/bothistory/LocalArchive;
.super Ljava/lang/Object;
.source "LocalArchive.java"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Llocal/bothistory/LocalArchive$Entry;
    }
.end annotation


# static fields
.field private static final MAGIC:I = 0x4c424731

.field private static final MAX_GAMES:I = 0x800

.field private static final NAME:Ljava/util/regex/Pattern;

.field private static final TITLE:Ljava/util/regex/Pattern;


# instance fields
.field private final directory:Ljava/nio/file/Path;


# direct methods
.method static constructor <clinit>()V
    .registers 1

    .line 23
    const-string v0, "Local-[a-f0-9]{32}\\.pgn"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Llocal/bothistory/LocalArchive;->NAME:Ljava/util/regex/Pattern;

    .line 24
    const-string v0, "[^\\p{Cntrl}]{1,100}"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Llocal/bothistory/LocalArchive;->TITLE:Ljava/util/regex/Pattern;

    return-void
.end method

.method constructor <init>(Ljava/nio/file/Path;)V
    .registers 2

    .line 42
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 43
    iput-object p1, p0, Llocal/bothistory/LocalArchive;->directory:Ljava/nio/file/Path;

    .line 44
    return-void
.end method

.method private files()Ljava/util/List;
    .registers 6
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Ljava/nio/file/Path;",
            ">;"
        }
    .end annotation

    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 102
    iget-object v0, p0, Llocal/bothistory/LocalArchive;->directory:Ljava/nio/file/Path;

    const/4 v1, 0x0

    new-array v1, v1, [Ljava/nio/file/LinkOption;

    invoke-static {v0, v1}, Ljava/nio/file/Files;->isDirectory(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z

    move-result v0

    if-nez v0, :cond_11

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    return-object v0

    .line 103
    :cond_11
    const/4 v0, 0x0

    :try_start_12
    iget-object v1, p0, Llocal/bothistory/LocalArchive;->directory:Ljava/nio/file/Path;

    invoke-static {v1}, Ljava/nio/file/Files;->list(Ljava/nio/file/Path;)Ljava/util/stream/Stream;

    move-result-object v1
    :try_end_18
    .catchall {:try_start_12 .. :try_end_18} :catchall_47

    .line 104
    :try_start_18
    new-instance v2, Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda0;

    invoke-direct {v2}, Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda0;-><init>()V

    invoke-interface {v1, v2}, Ljava/util/stream/Stream;->filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;

    move-result-object v2

    new-instance v3, Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda1;

    invoke-direct {v3}, Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda1;-><init>()V

    .line 105
    invoke-interface {v2, v3}, Ljava/util/stream/Stream;->filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;

    move-result-object v2

    const-wide/16 v3, 0x800

    invoke-interface {v2, v3, v4}, Ljava/util/stream/Stream;->limit(J)Ljava/util/stream/Stream;

    move-result-object v2

    invoke-static {}, Ljava/util/stream/Collectors;->toList()Ljava/util/stream/Collector;

    move-result-object v3

    invoke-interface {v2, v3}, Ljava/util/stream/Stream;->collect(Ljava/util/stream/Collector;)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/util/List;
    :try_end_3a
    .catchall {:try_start_18 .. :try_end_3a} :catchall_40

    .line 106
    if-eqz v1, :cond_3f

    :try_start_3c
    invoke-interface {v1}, Ljava/util/stream/Stream;->close()V

    .line 104
    :cond_3f
    return-object v2

    :catchall_40
    move-exception v0

    .line 106
    if-eqz v1, :cond_46

    invoke-interface {v1}, Ljava/util/stream/Stream;->close()V

    :cond_46
    throw v0
    :try_end_47
    .catchall {:try_start_3c .. :try_end_47} :catchall_47

    :catchall_47
    move-exception v1

    if-eqz v0, :cond_50

    if-eq v0, v1, :cond_51

    invoke-virtual {v0, v1}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    goto :goto_51

    :cond_50
    move-object v0, v1

    :cond_51
    :goto_51
    throw v0
.end method

.method static synthetic lambda$0(Llocal/bothistory/LocalArchive$Entry;)J
    .registers 3

    .line 90
    iget-wide v0, p0, Llocal/bothistory/LocalArchive$Entry;->timeMillis:J

    return-wide v0
.end method

.method static synthetic lambda$1(Llocal/bothistory/LocalArchive$Entry;)Ljava/lang/String;
    .registers 1

    .line 91
    iget-object p0, p0, Llocal/bothistory/LocalArchive$Entry;->key:Ljava/lang/String;

    return-object p0
.end method

.method static synthetic lambda$2(Ljava/nio/file/Path;)Z
    .registers 1

    .line 104
    invoke-interface {p0}, Ljava/nio/file/Path;->getFileName()Ljava/nio/file/Path;

    move-result-object p0

    invoke-interface {p0}, Ljava/nio/file/Path;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Llocal/bothistory/LocalArchive;->validKey(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method static synthetic lambda$4(Ljava/nio/file/Path;)Z
    .registers 2

    const/4 v0, 0x0

    new-array v0, v0, [Ljava/nio/file/LinkOption;

    invoke-static {p0, v0}, Ljava/nio/file/Files;->isRegularFile(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z

    move-result p0

    return p0
.end method

.method private static read(Ljava/nio/file/Path;Z)Llocal/bothistory/LocalArchive$Entry;
    .registers 14
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 110
    invoke-static {p0}, Ljava/nio/file/Files;->size(Ljava/nio/file/Path;)J

    move-result-wide v0

    .line 111
    const-wide/16 v2, 0x14

    cmp-long v2, v0, v2

    if-ltz v2, :cond_d3

    const-wide/32 v2, 0x80190

    cmp-long v0, v0, v2

    if-gtz v0, :cond_d3

    .line 112
    const/4 v0, 0x0

    :try_start_12
    new-instance v1, Ljava/io/DataInputStream;

    .line 113
    new-instance v2, Ljava/io/BufferedInputStream;

    const/4 v3, 0x0

    new-array v3, v3, [Ljava/nio/file/OpenOption;

    invoke-static {p0, v3}, Ljava/nio/file/Files;->newInputStream(Ljava/nio/file/Path;[Ljava/nio/file/OpenOption;)Ljava/io/InputStream;

    move-result-object v3

    invoke-direct {v2, v3}, Ljava/io/BufferedInputStream;-><init>(Ljava/io/InputStream;)V

    .line 112
    invoke-direct {v1, v2}, Ljava/io/DataInputStream;-><init>(Ljava/io/InputStream;)V
    :try_end_23
    .catchall {:try_start_12 .. :try_end_23} :catchall_c9

    .line 114
    :try_start_23
    invoke-virtual {v1}, Ljava/io/DataInputStream;->readInt()I

    move-result v2

    const v3, 0x4c424731    # 5.0928836E7f

    if-ne v2, v3, :cond_bb

    .line 115
    invoke-virtual {v1}, Ljava/io/DataInputStream;->readLong()J

    move-result-wide v9

    .line 116
    invoke-virtual {v1}, Ljava/io/DataInputStream;->readUTF()Ljava/lang/String;

    move-result-object v6

    invoke-virtual {v1}, Ljava/io/DataInputStream;->readUTF()Ljava/lang/String;

    move-result-object v7

    .line 117
    invoke-virtual {v1}, Ljava/io/DataInputStream;->readBoolean()Z

    move-result v8

    .line 118
    invoke-virtual {v1}, Ljava/io/DataInputStream;->readInt()I

    move-result v2

    .line 119
    const-wide/16 v3, 0x1

    cmp-long v3, v9, v3

    if-ltz v3, :cond_b3

    sget-object v3, Llocal/bothistory/LocalArchive;->TITLE:Ljava/util/regex/Pattern;

    invoke-virtual {v3, v6}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v3

    invoke-virtual {v3}, Ljava/util/regex/Matcher;->matches()Z

    move-result v3

    if-eqz v3, :cond_b3

    .line 120
    const-string v3, "1-0"

    invoke-virtual {v3, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_6a

    const-string v3, "0-1"

    invoke-virtual {v3, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_6a

    const-string v3, "1/2-1/2"

    invoke-virtual {v3, v7}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_b3

    .line 121
    :cond_6a
    const/4 v3, 0x1

    if-lt v2, v3, :cond_b3

    const/high16 v3, 0x80000

    if-gt v2, v3, :cond_b3

    invoke-virtual {v1}, Ljava/io/DataInputStream;->available()I

    move-result v3

    if-ne v3, v2, :cond_b3

    .line 124
    nop

    .line 125
    if-eqz p1, :cond_a0

    .line 126
    new-array p1, v2, [B

    .line 127
    invoke-virtual {v1, p1}, Ljava/io/DataInputStream;->readFully([B)V

    .line 128
    new-instance v2, Ljava/lang/String;

    sget-object v3, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {v2, p1, v3}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    .line 129
    invoke-static {v2}, Llocal/bothistory/LocalArchive;->result(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v7, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_98

    invoke-static {v2}, Llocal/bothistory/PgnStore;->completed(Ljava/lang/String;)[B

    move-result-object p1

    if-eqz p1, :cond_98

    move-object v11, v2

    goto :goto_a1

    .line 130
    :cond_98
    new-instance p0, Ljava/io/IOException;

    const-string p1, "record result"

    invoke-direct {p0, p1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 125
    :cond_a0
    move-object v11, v0

    .line 133
    :goto_a1
    new-instance p1, Llocal/bothistory/LocalArchive$Entry;

    invoke-interface {p0}, Ljava/nio/file/Path;->getFileName()Ljava/nio/file/Path;

    move-result-object p0

    invoke-interface {p0}, Ljava/nio/file/Path;->toString()Ljava/lang/String;

    move-result-object v5

    move-object v4, p1

    invoke-direct/range {v4 .. v11}, Llocal/bothistory/LocalArchive$Entry;-><init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ZJLjava/lang/String;)V
    :try_end_af
    .catchall {:try_start_23 .. :try_end_af} :catchall_c3

    .line 134
    :try_start_af
    invoke-virtual {v1}, Ljava/io/DataInputStream;->close()V
    :try_end_b2
    .catchall {:try_start_af .. :try_end_b2} :catchall_c9

    .line 133
    return-object p1

    .line 122
    :cond_b3
    :try_start_b3
    new-instance p0, Ljava/io/IOException;

    const-string p1, "record fields"

    invoke-direct {p0, p1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 114
    :cond_bb
    new-instance p0, Ljava/io/IOException;

    const-string p1, "record format"

    invoke-direct {p0, p1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0
    :try_end_c3
    .catchall {:try_start_b3 .. :try_end_c3} :catchall_c3

    .line 133
    :catchall_c3
    move-exception p0

    move-object v0, p0

    .line 134
    :try_start_c5
    invoke-virtual {v1}, Ljava/io/DataInputStream;->close()V

    throw v0
    :try_end_c9
    .catchall {:try_start_c5 .. :try_end_c9} :catchall_c9

    :catchall_c9
    move-exception p0

    if-eqz v0, :cond_d2

    if-eq v0, p0, :cond_d1

    invoke-virtual {v0, p0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_d1
    move-object p0, v0

    :cond_d2
    throw p0

    .line 111
    :cond_d3
    new-instance p0, Ljava/io/IOException;

    const-string p1, "record size"

    invoke-direct {p0, p1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method private static result(Ljava/lang/String;)Ljava/lang/String;
    .registers 5

    .line 142
    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    .line 143
    const-string v0, "0-1"

    const-string v1, "1/2-1/2"

    const-string v2, "1-0"

    filled-new-array {v2, v0, v1}, [Ljava/lang/String;

    move-result-object v0

    const/4 v1, 0x0

    :goto_f
    const/4 v2, 0x3

    if-lt v1, v2, :cond_14

    .line 146
    const/4 p0, 0x0

    return-object p0

    .line 143
    :cond_14
    aget-object v2, v0, v1

    .line 144
    invoke-virtual {p0, v2}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v3

    if-eqz v3, :cond_1d

    return-object v2

    .line 143
    :cond_1d
    add-int/lit8 v1, v1, 0x1

    goto :goto_f
.end method

.method private static validKey(Ljava/lang/String;)Z
    .registers 2

    .line 138
    if-eqz p0, :cond_10

    sget-object v0, Llocal/bothistory/LocalArchive;->NAME:Ljava/util/regex/Pattern;

    invoke-virtual {v0, p0}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    invoke-virtual {p0}, Ljava/util/regex/Matcher;->matches()Z

    move-result p0

    if-eqz p0, :cond_10

    const/4 p0, 0x1

    return p0

    :cond_10
    const/4 p0, 0x0

    return p0
.end method


# virtual methods
.method list()Ljava/util/List;
    .registers 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Llocal/bothistory/LocalArchive$Entry;",
            ">;"
        }
    .end annotation

    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 82
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 83
    invoke-direct {p0}, Llocal/bothistory/LocalArchive;->files()Ljava/util/List;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_d
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-nez v2, :cond_2d

    .line 90
    new-instance v1, Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda2;

    invoke-direct {v1}, Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda2;-><init>()V

    invoke-static {v1}, Ljava/util/Comparator;->comparingLong(Ljava/util/function/ToLongFunction;)Ljava/util/Comparator;

    move-result-object v1

    invoke-interface {v1}, Ljava/util/Comparator;->reversed()Ljava/util/Comparator;

    move-result-object v1

    .line 91
    new-instance v2, Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda3;

    invoke-direct {v2}, Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda3;-><init>()V

    invoke-interface {v1, v2}, Ljava/util/Comparator;->thenComparing(Ljava/util/function/Function;)Ljava/util/Comparator;

    move-result-object v1

    .line 90
    invoke-interface {v0, v1}, Ljava/util/List;->sort(Ljava/util/Comparator;)V

    .line 92
    return-object v0

    .line 83
    :cond_2d
    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/nio/file/Path;

    .line 85
    const/4 v3, 0x0

    :try_start_34
    invoke-static {v2, v3}, Llocal/bothistory/LocalArchive;->read(Ljava/nio/file/Path;Z)Llocal/bothistory/LocalArchive$Entry;

    move-result-object v2

    invoke-interface {v0, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_3b
    .catch Ljava/io/IOException; {:try_start_34 .. :try_end_3b} :catch_3c

    goto :goto_3d

    .line 86
    :catch_3c
    move-exception v2

    :goto_3d
    goto :goto_d
.end method

.method open(Ljava/lang/String;)Llocal/bothistory/LocalArchive$Entry;
    .registers 3
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 98
    invoke-static {p1}, Llocal/bothistory/LocalArchive;->validKey(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_12

    iget-object v0, p0, Llocal/bothistory/LocalArchive;->directory:Ljava/nio/file/Path;

    invoke-interface {v0, p1}, Ljava/nio/file/Path;->resolve(Ljava/lang/String;)Ljava/nio/file/Path;

    move-result-object p1

    const/4 v0, 0x1

    invoke-static {p1, v0}, Llocal/bothistory/LocalArchive;->read(Ljava/nio/file/Path;Z)Llocal/bothistory/LocalArchive$Entry;

    move-result-object p1

    goto :goto_13

    :cond_12
    const/4 p1, 0x0

    :goto_13
    return-object p1
.end method

.method rows()Ljava/nio/file/Path;
    .registers 3

    .line 95
    iget-object v0, p0, Llocal/bothistory/LocalArchive;->directory:Ljava/nio/file/Path;

    const-string v1, "rows-280171"

    invoke-interface {v0, v1}, Ljava/nio/file/Path;->resolve(Ljava/lang/String;)Ljava/nio/file/Path;

    move-result-object v0

    return-object v0
.end method

.method declared-synchronized save(Ljava/lang/String;Ljava/lang/String;ZJ[B)Z
    .registers 14
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    monitor-enter p0

    .line 48
    :try_start_1
    invoke-static {p1}, Llocal/bothistory/LocalArchive;->validKey(Ljava/lang/String;)Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_c7

    if-eqz p2, :cond_c7

    sget-object v0, Llocal/bothistory/LocalArchive;->TITLE:Ljava/util/regex/Pattern;

    invoke-virtual {v0, p2}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/regex/Matcher;->matches()Z

    move-result v0

    if-eqz v0, :cond_c7

    const-wide/16 v2, 0x1

    cmp-long v0, p4, v2

    if-ltz v0, :cond_c7

    .line 49
    if-eqz p6, :cond_c7

    array-length v0, p6

    if-eqz v0, :cond_c7

    array-length v0, p6

    const/high16 v2, 0x80000

    if-le v0, v2, :cond_28

    goto/16 :goto_c7

    .line 52
    :cond_28
    new-instance v0, Ljava/lang/String;

    sget-object v2, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {v0, p6, v2}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    .line 53
    invoke-static {v0}, Llocal/bothistory/LocalArchive;->result(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 54
    if-eqz v2, :cond_c5

    invoke-static {v0}, Llocal/bothistory/PgnStore;->completed(Ljava/lang/String;)[B

    move-result-object v0

    if-nez v0, :cond_3d

    goto/16 :goto_c5

    .line 55
    :cond_3d
    iget-object v0, p0, Llocal/bothistory/LocalArchive;->directory:Ljava/nio/file/Path;

    new-array v3, v1, [Ljava/nio/file/attribute/FileAttribute;

    invoke-static {v0, v3}, Ljava/nio/file/Files;->createDirectories(Ljava/nio/file/Path;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;

    .line 56
    iget-object v0, p0, Llocal/bothistory/LocalArchive;->directory:Ljava/nio/file/Path;

    invoke-interface {v0, p1}, Ljava/nio/file/Path;->resolve(Ljava/lang/String;)Ljava/nio/file/Path;

    move-result-object p1

    .line 57
    new-array v0, v1, [Ljava/nio/file/LinkOption;

    invoke-static {p1, v0}, Ljava/nio/file/Files;->exists(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z

    move-result v0

    if-nez v0, :cond_c3

    invoke-direct {p0}, Llocal/bothistory/LocalArchive;->files()Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v0

    const/16 v3, 0x800

    if-lt v0, v3, :cond_5f

    goto :goto_c3

    .line 58
    :cond_5f
    iget-object v0, p0, Llocal/bothistory/LocalArchive;->directory:Ljava/nio/file/Path;

    const-string v3, ".pending-"

    const-string v4, ".tmp"

    new-array v5, v1, [Ljava/nio/file/attribute/FileAttribute;

    invoke-static {v0, v3, v4, v5}, Ljava/nio/file/Files;->createTempFile(Ljava/nio/file/Path;Ljava/lang/String;Ljava/lang/String;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;

    move-result-object v0
    :try_end_6b
    .catchall {:try_start_1 .. :try_end_6b} :catchall_c9

    .line 60
    const/4 v3, 0x0

    :try_start_6c
    new-instance v4, Ljava/io/DataOutputStream;

    .line 61
    new-instance v5, Ljava/io/BufferedOutputStream;

    new-array v6, v1, [Ljava/nio/file/OpenOption;

    invoke-static {v0, v6}, Ljava/nio/file/Files;->newOutputStream(Ljava/nio/file/Path;[Ljava/nio/file/OpenOption;)Ljava/io/OutputStream;

    move-result-object v6

    invoke-direct {v5, v6}, Ljava/io/BufferedOutputStream;-><init>(Ljava/io/OutputStream;)V

    .line 60
    invoke-direct {v4, v5}, Ljava/io/DataOutputStream;-><init>(Ljava/io/OutputStream;)V
    :try_end_7c
    .catchall {:try_start_6c .. :try_end_7c} :catchall_b4

    .line 62
    const v5, 0x4c424731    # 5.0928836E7f

    :try_start_7f
    invoke-virtual {v4, v5}, Ljava/io/DataOutputStream;->writeInt(I)V

    .line 63
    invoke-virtual {v4, p4, p5}, Ljava/io/DataOutputStream;->writeLong(J)V

    .line 64
    invoke-virtual {v4, p2}, Ljava/io/DataOutputStream;->writeUTF(Ljava/lang/String;)V

    .line 65
    invoke-virtual {v4, v2}, Ljava/io/DataOutputStream;->writeUTF(Ljava/lang/String;)V

    .line 66
    invoke-virtual {v4, p3}, Ljava/io/DataOutputStream;->writeBoolean(Z)V

    .line 67
    array-length p2, p6

    invoke-virtual {v4, p2}, Ljava/io/DataOutputStream;->writeInt(I)V

    .line 68
    invoke-virtual {v4, p6}, Ljava/io/DataOutputStream;->write([B)V
    :try_end_95
    .catchall {:try_start_7f .. :try_end_95} :catchall_ae

    .line 69
    :try_start_95
    invoke-virtual {v4}, Ljava/io/DataOutputStream;->close()V
    :try_end_98
    .catchall {:try_start_95 .. :try_end_98} :catchall_b4

    .line 71
    const/4 p2, 0x1

    :try_start_99
    new-array p3, p2, [Ljava/nio/file/CopyOption;

    sget-object p4, Ljava/nio/file/StandardCopyOption;->ATOMIC_MOVE:Ljava/nio/file/StandardCopyOption;

    aput-object p4, p3, v1

    invoke-static {v0, p1, p3}, Ljava/nio/file/Files;->move(Ljava/nio/file/Path;Ljava/nio/file/Path;[Ljava/nio/file/CopyOption;)Ljava/nio/file/Path;
    :try_end_a2
    .catch Ljava/nio/file/AtomicMoveNotSupportedException; {:try_start_99 .. :try_end_a2} :catch_a3
    .catchall {:try_start_99 .. :try_end_a2} :catchall_be

    .line 72
    goto :goto_a9

    :catch_a3
    move-exception p3

    .line 73
    :try_start_a4
    new-array p3, v1, [Ljava/nio/file/CopyOption;

    invoke-static {v0, p1, p3}, Ljava/nio/file/Files;->move(Ljava/nio/file/Path;Ljava/nio/file/Path;[Ljava/nio/file/CopyOption;)Ljava/nio/file/Path;
    :try_end_a9
    .catchall {:try_start_a4 .. :try_end_a9} :catchall_be

    .line 77
    :goto_a9
    :try_start_a9
    invoke-static {v0}, Ljava/nio/file/Files;->deleteIfExists(Ljava/nio/file/Path;)Z
    :try_end_ac
    .catchall {:try_start_a9 .. :try_end_ac} :catchall_c9

    .line 75
    monitor-exit p0

    return p2

    .line 69
    :catchall_ae
    move-exception p1

    move-object v3, p1

    :try_start_b0
    invoke-virtual {v4}, Ljava/io/DataOutputStream;->close()V

    throw v3
    :try_end_b4
    .catchall {:try_start_b0 .. :try_end_b4} :catchall_b4

    :catchall_b4
    move-exception p1

    if-eqz v3, :cond_bd

    if-eq v3, p1, :cond_bc

    :try_start_b9
    invoke-virtual {v3, p1}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_bc
    move-object p1, v3

    :cond_bd
    throw p1
    :try_end_be
    .catchall {:try_start_b9 .. :try_end_be} :catchall_be

    .line 76
    :catchall_be
    move-exception p1

    .line 77
    :try_start_bf
    invoke-static {v0}, Ljava/nio/file/Files;->deleteIfExists(Ljava/nio/file/Path;)Z

    .line 78
    throw p1
    :try_end_c3
    .catchall {:try_start_bf .. :try_end_c3} :catchall_c9

    .line 57
    :cond_c3
    :goto_c3
    monitor-exit p0

    return v1

    .line 54
    :cond_c5
    :goto_c5
    monitor-exit p0

    return v1

    .line 50
    :cond_c7
    :goto_c7
    monitor-exit p0

    return v1

    .line 47
    :catchall_c9
    move-exception p1

    monitor-exit p0

    throw p1
.end method
