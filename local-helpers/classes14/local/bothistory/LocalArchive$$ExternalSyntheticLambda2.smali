.class public final synthetic Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda2;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/util/function/ToLongFunction;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final applyAsLong(Ljava/lang/Object;)J
    .registers 4

    .line 0
    check-cast p1, Llocal/bothistory/LocalArchive$Entry;

    invoke-static {p1}, Llocal/bothistory/LocalArchive;->lambda$0(Llocal/bothistory/LocalArchive$Entry;)J

    move-result-wide v0

    return-wide v0
.end method
