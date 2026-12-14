.class public final synthetic Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/lang/Boolean;

.field public final synthetic f$1:Z

.field public final synthetic f$2:Landroid/app/Activity;


# direct methods
.method public synthetic constructor <init>(Ljava/lang/Boolean;ZLandroid/app/Activity;)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;->f$0:Ljava/lang/Boolean;

    iput-boolean p2, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;->f$1:Z

    iput-object p3, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;->f$2:Landroid/app/Activity;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 4

    .line 0
    iget-object v0, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;->f$0:Ljava/lang/Boolean;

    iget-boolean v1, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;->f$1:Z

    iget-object v2, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;->f$2:Landroid/app/Activity;

    invoke-static {v0, v1, v2}, Llocal/bothistory/LocalGameDetail;->lambda$2(Ljava/lang/Boolean;ZLandroid/app/Activity;)V

    return-void
.end method
