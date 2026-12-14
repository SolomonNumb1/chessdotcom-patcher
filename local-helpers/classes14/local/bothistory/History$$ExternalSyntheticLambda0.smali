.class public final synthetic Llocal/bothistory/History$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/util/function/Consumer;

.field public final synthetic f$1:Landroid/content/Context;

.field public final synthetic f$2:Ljava/lang/String;

.field public final synthetic f$3:[B


# direct methods
.method public synthetic constructor <init>(Ljava/util/function/Consumer;Landroid/content/Context;Ljava/lang/String;[B)V
    .registers 5

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Llocal/bothistory/History$$ExternalSyntheticLambda0;->f$0:Ljava/util/function/Consumer;

    iput-object p2, p0, Llocal/bothistory/History$$ExternalSyntheticLambda0;->f$1:Landroid/content/Context;

    iput-object p3, p0, Llocal/bothistory/History$$ExternalSyntheticLambda0;->f$2:Ljava/lang/String;

    iput-object p4, p0, Llocal/bothistory/History$$ExternalSyntheticLambda0;->f$3:[B

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 5

    .line 0
    iget-object v0, p0, Llocal/bothistory/History$$ExternalSyntheticLambda0;->f$0:Ljava/util/function/Consumer;

    iget-object v1, p0, Llocal/bothistory/History$$ExternalSyntheticLambda0;->f$1:Landroid/content/Context;

    iget-object v2, p0, Llocal/bothistory/History$$ExternalSyntheticLambda0;->f$2:Ljava/lang/String;

    iget-object v3, p0, Llocal/bothistory/History$$ExternalSyntheticLambda0;->f$3:[B

    invoke-static {v0, v1, v2, v3}, Llocal/bothistory/History;->lambda$1(Ljava/util/function/Consumer;Landroid/content/Context;Ljava/lang/String;[B)V

    return-void
.end method
