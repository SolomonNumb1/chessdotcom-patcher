.class final Llocal/bothistory/LocalArchive$Entry;
.super Ljava/lang/Object;
.source "LocalArchive.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Llocal/bothistory/LocalArchive;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x18
    name = "Entry"
.end annotation


# instance fields
.field final bot:Ljava/lang/String;

.field final key:Ljava/lang/String;

.field final pgn:Ljava/lang/String;

.field final result:Ljava/lang/String;

.field final timeMillis:J

.field final white:Z


# direct methods
.method constructor <init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ZJLjava/lang/String;)V
    .registers 8

    .line 32
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 33
    iput-object p1, p0, Llocal/bothistory/LocalArchive$Entry;->key:Ljava/lang/String;

    .line 34
    iput-object p2, p0, Llocal/bothistory/LocalArchive$Entry;->bot:Ljava/lang/String;

    .line 35
    iput-object p3, p0, Llocal/bothistory/LocalArchive$Entry;->result:Ljava/lang/String;

    .line 36
    iput-boolean p4, p0, Llocal/bothistory/LocalArchive$Entry;->white:Z

    .line 37
    iput-wide p5, p0, Llocal/bothistory/LocalArchive$Entry;->timeMillis:J

    .line 38
    iput-object p7, p0, Llocal/bothistory/LocalArchive$Entry;->pgn:Ljava/lang/String;

    .line 39
    return-void
.end method
