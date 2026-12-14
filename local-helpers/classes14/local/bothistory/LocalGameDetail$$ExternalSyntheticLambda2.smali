.class public final synthetic Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Landroid/content/DialogInterface$OnClickListener;


# instance fields
.field public final synthetic f$0:Ljava/lang/String;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Landroid/app/Activity;

.field public final synthetic f$3:Z


# direct methods
.method public synthetic constructor <init>(Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Z)V
    .registers 5

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;->f$0:Ljava/lang/String;

    iput-object p2, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;->f$1:Ljava/lang/String;

    iput-object p3, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;->f$2:Landroid/app/Activity;

    iput-boolean p4, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;->f$3:Z

    return-void
.end method


# virtual methods
.method public final onClick(Landroid/content/DialogInterface;I)V
    .registers 9

    .line 0
    iget-object v0, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;->f$0:Ljava/lang/String;

    iget-object v1, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;->f$1:Ljava/lang/String;

    iget-object v2, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;->f$2:Landroid/app/Activity;

    iget-boolean v3, p0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;->f$3:Z

    move-object v4, p1

    move v5, p2

    invoke-static/range {v0 .. v5}, Llocal/bothistory/LocalGameDetail;->lambda$0(Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;ZLandroid/content/DialogInterface;I)V

    return-void
.end method
