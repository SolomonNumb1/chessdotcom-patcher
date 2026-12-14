.class public final synthetic Llocal/bothistory/LocalArchive$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/util/function/Predicate;


# direct methods
.method public synthetic constructor <init>()V
    .registers 1

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final test(Ljava/lang/Object;)Z
    .registers 2

    .line 0
    check-cast p1, Ljava/nio/file/Path;

    invoke-static {p1}, Llocal/bothistory/LocalArchive;->lambda$2(Ljava/nio/file/Path;)Z

    move-result p1

    return p1
.end method
