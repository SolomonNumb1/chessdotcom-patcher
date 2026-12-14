.class public final synthetic Llocal/bothistory/History$$ExternalSyntheticLambda1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Llocal/bothistory/LocalArchive;

.field public final synthetic f$1:Ljava/lang/String;

.field public final synthetic f$2:Ljava/lang/String;

.field public final synthetic f$3:Z

.field public final synthetic f$4:J

.field public final synthetic f$5:[B

.field public final synthetic f$6:Lcom/chess/features/versusbots/FinishedBotGame;


# direct methods
.method public synthetic constructor <init>(Llocal/bothistory/LocalArchive;Ljava/lang/String;Ljava/lang/String;ZJ[BLcom/chess/features/versusbots/FinishedBotGame;)V
    .registers 9

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$0:Llocal/bothistory/LocalArchive;

    iput-object p2, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$1:Ljava/lang/String;

    iput-object p3, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$2:Ljava/lang/String;

    iput-boolean p4, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$3:Z

    iput-wide p5, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$4:J

    iput-object p7, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$5:[B

    iput-object p8, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$6:Lcom/chess/features/versusbots/FinishedBotGame;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 9

    .line 0
    iget-object v0, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$0:Llocal/bothistory/LocalArchive;

    iget-object v1, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$1:Ljava/lang/String;

    iget-object v2, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$2:Ljava/lang/String;

    iget-boolean v3, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$3:Z

    iget-wide v4, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$4:J

    iget-object v6, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$5:[B

    iget-object v7, p0, Llocal/bothistory/History$$ExternalSyntheticLambda1;->f$6:Lcom/chess/features/versusbots/FinishedBotGame;

    invoke-static/range {v0 .. v7}, Llocal/bothistory/History;->lambda$0(Llocal/bothistory/LocalArchive;Ljava/lang/String;Ljava/lang/String;ZJ[BLcom/chess/features/versusbots/FinishedBotGame;)V

    return-void
.end method
