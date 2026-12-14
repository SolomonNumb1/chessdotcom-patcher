.class public final Llocal/bothistory/LocalGameDetail;
.super Ljava/lang/Object;
.source "LocalGameDetail.java"


# direct methods
.method private constructor <init>()V
    .registers 1

    .line 9
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static synthetic lambda$0(Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;ZLandroid/content/DialogInterface;I)V
    .registers 6

    .line 44
    new-instance p4, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda1;

    invoke-direct {p4, p2, p3}, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda1;-><init>(Landroid/app/Activity;Z)V

    invoke-static {p0, p1, p4}, Llocal/bothistory/History;->export(Ljava/lang/String;Ljava/lang/String;Ljava/util/function/Consumer;)V

    .line 49
    return-void
.end method

.method static synthetic lambda$1(Landroid/app/Activity;ZLjava/lang/Boolean;)V
    .registers 4

    .line 44
    new-instance v0, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;

    invoke-direct {v0, p2, p1, p0}, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda0;-><init>(Ljava/lang/Boolean;ZLandroid/app/Activity;)V

    invoke-virtual {p0, v0}, Landroid/app/Activity;->runOnUiThread(Ljava/lang/Runnable;)V

    .line 49
    return-void
.end method

.method static synthetic lambda$2(Ljava/lang/Boolean;ZLandroid/app/Activity;)V
    .registers 3

    .line 45
    invoke-virtual {p0}, Ljava/lang/Boolean;->booleanValue()Z

    move-result p0

    if-eqz p0, :cond_e

    .line 46
    if-eqz p1, :cond_b

    const-string p0, "PGN \u0441\u043e\u0445\u0440\u0430\u043d\u0451\u043d \u0432 \u00ab\u0417\u0430\u0433\u0440\u0443\u0437\u043a\u0438\u00bb"

    goto :goto_15

    :cond_b
    const-string p0, "PGN saved to Downloads"

    goto :goto_15

    .line 47
    :cond_e
    if-eqz p1, :cond_13

    const-string p0, "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0441\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c PGN"

    goto :goto_15

    :cond_13
    const-string p0, "Could not export PGN"

    .line 45
    :goto_15
    nop

    .line 48
    const/4 p1, 0x0

    invoke-static {p2, p0, p1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p0

    invoke-virtual {p0}, Landroid/widget/Toast;->show()V

    .line 49
    return-void
.end method

.method public static open(Landroid/app/Activity;Ljava/lang/String;)Z
    .registers 11

    .line 12
    const/4 v0, 0x0

    if-eqz p0, :cond_d2

    invoke-virtual {p0}, Landroid/app/Activity;->isFinishing()Z

    move-result v1

    if-nez v1, :cond_d2

    invoke-virtual {p0}, Landroid/app/Activity;->isDestroyed()Z

    move-result v1

    if-nez v1, :cond_d2

    if-eqz p1, :cond_d2

    .line 13
    const-string v1, "Local-[a-f0-9]{32}\\.pgn"

    invoke-virtual {p1, v1}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_1b

    goto/16 :goto_d2

    .line 14
    :cond_1b
    invoke-virtual {p0}, Landroid/app/Activity;->getResources()Landroid/content/res/Resources;

    move-result-object v1

    invoke-virtual {v1}, Landroid/content/res/Resources;->getConfiguration()Landroid/content/res/Configuration;

    move-result-object v1

    invoke-virtual {v1}, Landroid/content/res/Configuration;->getLocales()Landroid/os/LocaleList;

    move-result-object v1

    invoke-virtual {v1, v0}, Landroid/os/LocaleList;->get(I)Ljava/util/Locale;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/Locale;->getLanguage()Ljava/lang/String;

    move-result-object v0

    .line 15
    const-string v1, "ru"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    .line 16
    invoke-static {}, Llocal/bothistory/History;->archive()Llocal/bothistory/LocalArchive;

    move-result-object v1

    .line 17
    nop

    .line 18
    const/4 v2, 0x0

    if-eqz v1, :cond_43

    .line 20
    :try_start_3d
    invoke-virtual {v1, p1}, Llocal/bothistory/LocalArchive;->open(Ljava/lang/String;)Llocal/bothistory/LocalArchive$Entry;

    move-result-object v1
    :try_end_41
    .catch Ljava/lang/Exception; {:try_start_3d .. :try_end_41} :catch_42

    .line 21
    goto :goto_44

    :catch_42
    move-exception v1

    .line 25
    :cond_43
    move-object v1, v2

    :goto_44
    const v3, 0x104000a

    const/4 v4, 0x1

    if-nez v1, :cond_62

    .line 26
    new-instance p1, Landroid/app/AlertDialog$Builder;

    invoke-direct {p1, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    .line 27
    if-eqz v0, :cond_54

    const-string p0, "\u041b\u043e\u043a\u0430\u043b\u044c\u043d\u0430\u044f \u043f\u0430\u0440\u0442\u0438\u044f \u043d\u0435\u0434\u043e\u0441\u0442\u0443\u043f\u043d\u0430"

    goto :goto_56

    :cond_54
    const-string p0, "Local game unavailable"

    :goto_56
    invoke-virtual {p1, p0}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    .line 28
    invoke-virtual {p0, v3, v2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(ILandroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    invoke-virtual {p0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;

    .line 29
    return v4

    .line 31
    :cond_62
    new-instance v5, Landroid/widget/TextView;

    invoke-direct {v5, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V

    .line 32
    invoke-virtual {p0}, Landroid/app/Activity;->getResources()Landroid/content/res/Resources;

    move-result-object v6

    invoke-virtual {v6}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object v6

    iget v6, v6, Landroid/util/DisplayMetrics;->density:F

    const/high16 v7, 0x41a00000    # 20.0f

    mul-float/2addr v6, v7

    invoke-static {v6}, Ljava/lang/Math;->round(F)I

    move-result v6

    .line 33
    invoke-virtual {v5, v6, v6, v6, v6}, Landroid/widget/TextView;->setPadding(IIII)V

    .line 34
    invoke-virtual {v5, v4}, Landroid/widget/TextView;->setTextIsSelectable(Z)V

    .line 35
    iget-object v6, v1, Llocal/bothistory/LocalArchive$Entry;->pgn:Ljava/lang/String;

    invoke-virtual {v5, v6}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 36
    new-instance v6, Landroid/widget/ScrollView;

    invoke-direct {v6, p0}, Landroid/widget/ScrollView;-><init>(Landroid/content/Context;)V

    .line 37
    invoke-virtual {v6, v5}, Landroid/widget/ScrollView;->addView(Landroid/view/View;)V

    .line 38
    new-instance v5, Landroid/app/AlertDialog$Builder;

    invoke-direct {v5, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    .line 39
    new-instance v7, Ljava/lang/StringBuilder;

    if-eqz v0, :cond_97

    const-string v8, "\u041b\u043e\u043a\u0430\u043b\u044c\u043d\u0430\u044f \u043f\u0430\u0440\u0442\u0438\u044f: "

    goto :goto_99

    :cond_97
    const-string v8, "Local game: "

    :goto_99
    invoke-static {v8}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v8

    invoke-direct {v7, v8}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    iget-object v8, v1, Llocal/bothistory/LocalArchive$Entry;->bot:Ljava/lang/String;

    invoke-virtual {v7, v8}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v5, v7}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v5

    .line 40
    invoke-virtual {v5, v6}, Landroid/app/AlertDialog$Builder;->setView(Landroid/view/View;)Landroid/app/AlertDialog$Builder;

    move-result-object v5

    invoke-virtual {v5, v3, v2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(ILandroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object v2

    .line 38
    nop

    .line 41
    sget v3, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v5, 0x1d

    if-lt v3, v5, :cond_ce

    .line 42
    iget-object v1, v1, Llocal/bothistory/LocalArchive$Entry;->pgn:Ljava/lang/String;

    .line 43
    if-eqz v0, :cond_c4

    const-string v3, "\u0421\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c PGN"

    goto :goto_c6

    :cond_c4
    const-string v3, "Export PGN"

    :goto_c6
    new-instance v5, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;

    invoke-direct {v5, p1, v1, p0, v0}, Llocal/bothistory/LocalGameDetail$$ExternalSyntheticLambda2;-><init>(Ljava/lang/String;Ljava/lang/String;Landroid/app/Activity;Z)V

    invoke-virtual {v2, v3, v5}, Landroid/app/AlertDialog$Builder;->setNeutralButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    .line 51
    :cond_ce
    invoke-virtual {v2}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;

    .line 52
    return v4

    .line 13
    :cond_d2
    :goto_d2
    return v0
.end method
