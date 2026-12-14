.class public final Llocal/botru/Overlay;
.super Ljava/lang/Object;
.source "Overlay.java"


# static fields
.field private static final CAP:I = 0x1e8480

.field private static final DIR:Ljava/lang/String; = "bot-ru-overlay/v1/"

.field private static final HEX:Ljava/util/regex/Pattern;

.field private static final NAME:Ljava/util/regex/Pattern;

.field private static index:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "[",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static volatile mgr:Landroid/content/res/AssetManager;


# direct methods
.method static constructor <clinit>()V
    .registers 1

    .line 20
    const-string v0, "[A-Za-z0-9][A-Za-z0-9._-]{0,80}"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Llocal/botru/Overlay;->NAME:Ljava/util/regex/Pattern;

    .line 21
    const-string v0, "[a-f0-9]{64}"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Llocal/botru/Overlay;->HEX:Ljava/util/regex/Pattern;

    .line 23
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
    sget-object v0, Llocal/botru/Overlay;->mgr:Landroid/content/res/AssetManager;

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

    sput-object p0, Llocal/botru/Overlay;->mgr:Landroid/content/res/AssetManager;
    :try_end_14
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_14} :catch_15

    goto :goto_16

    .line 32
    :catch_15
    move-exception p0

    :goto_16
    nop

    .line 33
    :cond_17
    return-void
.end method

.method public static choose(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .registers 7

    .line 74
    :try_start_0
    const-string v0, "ru"

    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object v1

    invoke-virtual {v1}, Ljava/util/Locale;->getLanguage()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_79

    if-eqz p0, :cond_79

    if-eqz p1, :cond_79

    .line 75
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_79

    invoke-virtual {p1}, Ljava/lang/String;->length()I

    move-result v0

    const v1, 0x1e8480

    if-le v0, v1, :cond_24

    goto :goto_79

    .line 76
    :cond_24
    sget-object v0, Llocal/botru/Overlay;->mgr:Landroid/content/res/AssetManager;

    .line 77
    if-nez v0, :cond_29

    return-object p1

    .line 78
    :cond_29
    invoke-static {v0}, Llocal/botru/Overlay;->getIndex(Landroid/content/res/AssetManager;)Ljava/util/Map;

    move-result-object v2

    invoke-interface {v2, p0}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, [Ljava/lang/String;

    .line 79
    if-eqz p0, :cond_78

    const/4 v2, 0x1

    aget-object v2, p0, v2

    sget-object v3, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {p1, v3}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object v3

    invoke-static {v3}, Llocal/botru/Overlay;->hash([B)Ljava/lang/String;

    move-result-object v3

    invoke-virtual {v2, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_49

    goto :goto_78

    .line 80
    :cond_49
    new-instance v2, Ljava/lang/StringBuilder;

    const/4 v3, 0x2

    aget-object v4, p0, v3

    invoke-static {v4}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v4

    invoke-direct {v2, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    const-string v4, ".bzp"

    invoke-virtual {v2, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-static {v0, v2, v1}, Llocal/botru/Overlay;->read(Landroid/content/res/AssetManager;Ljava/lang/String;I)[B

    move-result-object v0

    .line 81
    aget-object p0, p0, v3

    invoke-static {v0}, Llocal/botru/Overlay;->hash([B)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_70

    return-object p1

    .line 82
    :cond_70
    new-instance p0, Ljava/lang/String;

    sget-object v1, Ljava/nio/charset/StandardCharsets;->US_ASCII:Ljava/nio/charset/Charset;

    invoke-direct {p0, v0, v1}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V
    :try_end_77
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_77} :catch_7a

    return-object p0

    .line 79
    :cond_78
    :goto_78
    return-object p1

    .line 75
    :cond_79
    :goto_79
    return-object p1

    .line 83
    :catch_7a
    move-exception p0

    return-object p1
.end method

.method private static declared-synchronized getIndex(Landroid/content/res/AssetManager;)Ljava/util/Map;
    .registers 10
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/content/res/AssetManager;",
            ")",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "[",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    const-class v0, Llocal/botru/Overlay;

    monitor-enter v0

    .line 47
    :try_start_3
    sget-object v1, Llocal/botru/Overlay;->index:Ljava/util/Map;

    if-eqz v1, :cond_b

    sget-object p0, Llocal/botru/Overlay;->index:Ljava/util/Map;
    :try_end_9
    .catchall {:try_start_3 .. :try_end_9} :catchall_a5

    monitor-exit v0

    return-object p0

    .line 48
    :cond_b
    :try_start_b
    new-instance v1, Ljava/util/HashMap;

    invoke-direct {v1}, Ljava/util/HashMap;-><init>()V

    .line 49
    new-instance v2, Ljava/lang/String;

    const-string v3, "manifest.tsv"

    const/high16 v4, 0x80000

    invoke-static {p0, v3, v4}, Llocal/botru/Overlay;->read(Landroid/content/res/AssetManager;Ljava/lang/String;I)[B

    move-result-object p0

    sget-object v3, Ljava/nio/charset/StandardCharsets;->US_ASCII:Ljava/nio/charset/Charset;

    invoke-direct {v2, p0, v3}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    const-string p0, "\n"

    const/4 v3, -0x1

    invoke-virtual {v2, p0, v3}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object p0

    .line 50
    array-length v2, p0

    if-eqz v2, :cond_9d

    const/4 v2, 0x0

    aget-object v4, p0, v2

    const-string v5, "BOTRU1\t280171"

    invoke-virtual {v4, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_9d

    array-length v4, p0

    const/16 v5, 0x801

    if-gt v4, v5, :cond_9d

    .line 51
    const/4 v4, 0x1

    move v5, v4

    :goto_3b
    array-length v6, p0

    if-lt v5, v6, :cond_46

    .line 57
    invoke-static {v1}, Ljava/util/Collections;->unmodifiableMap(Ljava/util/Map;)Ljava/util/Map;

    move-result-object p0

    sput-object p0, Llocal/botru/Overlay;->index:Ljava/util/Map;
    :try_end_44
    .catchall {:try_start_b .. :try_end_44} :catchall_a5

    monitor-exit v0

    return-object p0

    .line 52
    :cond_46
    :try_start_46
    array-length v6, p0

    sub-int/2addr v6, v4

    if-ne v5, v6, :cond_53

    aget-object v6, p0, v5

    invoke-virtual {v6}, Ljava/lang/String;->isEmpty()Z

    move-result v6

    if-eqz v6, :cond_53

    goto :goto_92

    .line 53
    :cond_53
    aget-object v6, p0, v5

    const-string v7, "\t"

    invoke-virtual {v6, v7, v3}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v6

    .line 54
    array-length v7, v6

    const/4 v8, 0x3

    if-ne v7, v8, :cond_95

    sget-object v7, Llocal/botru/Overlay;->NAME:Ljava/util/regex/Pattern;

    aget-object v8, v6, v2

    invoke-virtual {v7, v8}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v7

    invoke-virtual {v7}, Ljava/util/regex/Matcher;->matches()Z

    move-result v7

    if-eqz v7, :cond_95

    sget-object v7, Llocal/botru/Overlay;->HEX:Ljava/util/regex/Pattern;

    aget-object v8, v6, v4

    invoke-virtual {v7, v8}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v7

    invoke-virtual {v7}, Ljava/util/regex/Matcher;->matches()Z

    move-result v7

    if-eqz v7, :cond_95

    .line 55
    sget-object v7, Llocal/botru/Overlay;->HEX:Ljava/util/regex/Pattern;

    const/4 v8, 0x2

    aget-object v8, v6, v8

    invoke-virtual {v7, v8}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v7

    invoke-virtual {v7}, Ljava/util/regex/Matcher;->matches()Z

    move-result v7

    if-eqz v7, :cond_95

    aget-object v7, v6, v2

    invoke-interface {v1, v7, v6}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v6

    if-nez v6, :cond_95

    .line 51
    :goto_92
    add-int/lit8 v5, v5, 0x1

    goto :goto_3b

    .line 55
    :cond_95
    new-instance p0, Ljava/io/IOException;

    const-string v1, "index row"

    invoke-direct {p0, v1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0

    .line 50
    :cond_9d
    new-instance p0, Ljava/io/IOException;

    const-string v1, "index"

    invoke-direct {p0, v1}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p0
    :try_end_a5
    .catchall {:try_start_46 .. :try_end_a5} :catchall_a5

    .line 46
    :catchall_a5
    move-exception p0

    monitor-exit v0

    throw p0
.end method

.method private static hash([B)Ljava/lang/String;
    .registers 7
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 61
    const-string v0, "SHA-256"

    invoke-static {v0}, Ljava/security/MessageDigest;->getInstance(Ljava/lang/String;)Ljava/security/MessageDigest;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/security/MessageDigest;->digest([B)[B

    move-result-object p0

    .line 62
    array-length v0, p0

    mul-int/lit8 v0, v0, 0x2

    new-array v0, v0, [C

    .line 63
    nop

    .line 64
    const/4 v1, 0x0

    :goto_11
    array-length v2, p0

    if-lt v1, v2, :cond_1a

    .line 69
    new-instance p0, Ljava/lang/String;

    invoke-direct {p0, v0}, Ljava/lang/String;-><init>([C)V

    return-object p0

    .line 65
    :cond_1a
    aget-byte v2, p0, v1

    and-int/lit16 v2, v2, 0xff

    .line 66
    mul-int/lit8 v3, v1, 0x2

    ushr-int/lit8 v4, v2, 0x4

    const-string v5, "0123456789abcdef"

    invoke-virtual {v5, v4}, Ljava/lang/String;->charAt(I)C

    move-result v4

    aput-char v4, v0, v3

    .line 67
    add-int/lit8 v3, v3, 0x1

    and-int/lit8 v2, v2, 0xf

    invoke-virtual {v5, v2}, Ljava/lang/String;->charAt(I)C

    move-result v2

    aput-char v2, v0, v3

    .line 64
    add-int/lit8 v1, v1, 0x1

    goto :goto_11
.end method

.method private static read(Landroid/content/res/AssetManager;Ljava/lang/String;I)[B
    .registers 8
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    .line 36
    const/4 v0, 0x0

    :try_start_1
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "bot-ru-overlay/v1/"

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Landroid/content/res/AssetManager;->open(Ljava/lang/String;)Ljava/io/InputStream;

    move-result-object p0
    :try_end_14
    .catchall {:try_start_1 .. :try_end_14} :catchall_5f

    :try_start_14
    new-instance p1, Ljava/io/ByteArrayOutputStream;

    invoke-direct {p1}, Ljava/io/ByteArrayOutputStream;-><init>()V
    :try_end_19
    .catchall {:try_start_14 .. :try_end_19} :catchall_4f

    .line 37
    const/16 v1, 0x1000

    :try_start_1b
    new-array v1, v1, [B

    .line 38
    nop

    :goto_1e
    invoke-virtual {p0, v1}, Ljava/io/InputStream;->read([B)I

    move-result v2

    const/4 v3, -0x1

    if-ne v2, v3, :cond_32

    .line 42
    invoke-virtual {p1}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p2
    :try_end_29
    .catchall {:try_start_1b .. :try_end_29} :catchall_49

    .line 43
    :try_start_29
    invoke-virtual {p1}, Ljava/io/ByteArrayOutputStream;->close()V
    :try_end_2c
    .catchall {:try_start_29 .. :try_end_2c} :catchall_4f

    if-eqz p0, :cond_31

    :try_start_2e
    invoke-virtual {p0}, Ljava/io/InputStream;->close()V
    :try_end_31
    .catchall {:try_start_2e .. :try_end_31} :catchall_5f

    .line 42
    :cond_31
    return-object p2

    .line 39
    :cond_32
    if-lez v2, :cond_41

    :try_start_34
    invoke-virtual {p1}, Ljava/io/ByteArrayOutputStream;->size()I

    move-result v3

    sub-int v4, p2, v2

    if-gt v3, v4, :cond_41

    .line 40
    const/4 v3, 0x0

    invoke-virtual {p1, v1, v3, v2}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    goto :goto_1e

    .line 39
    :cond_41
    new-instance p2, Ljava/io/IOException;

    const-string v0, "size"

    invoke-direct {p2, v0}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw p2
    :try_end_49
    .catchall {:try_start_34 .. :try_end_49} :catchall_49

    .line 42
    :catchall_49
    move-exception p2

    move-object v0, p2

    .line 43
    :try_start_4b
    invoke-virtual {p1}, Ljava/io/ByteArrayOutputStream;->close()V

    throw v0
    :try_end_4f
    .catchall {:try_start_4b .. :try_end_4f} :catchall_4f

    :catchall_4f
    move-exception p1

    if-nez v0, :cond_54

    move-object v0, p1

    goto :goto_59

    :cond_54
    if-eq v0, p1, :cond_59

    :try_start_56
    invoke-virtual {v0, p1}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_59
    :goto_59
    if-eqz p0, :cond_5e

    invoke-virtual {p0}, Ljava/io/InputStream;->close()V

    :cond_5e
    throw v0
    :try_end_5f
    .catchall {:try_start_56 .. :try_end_5f} :catchall_5f

    :catchall_5f
    move-exception p0

    if-eqz v0, :cond_68

    if-eq v0, p0, :cond_67

    invoke-virtual {v0, p0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_67
    move-object p0, v0

    :cond_68
    throw p0
.end method
