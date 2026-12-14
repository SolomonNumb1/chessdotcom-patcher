.class public final Llocal/mittens/Language;
.super Ljava/lang/Object;


# direct methods
.method public static isRussian()Z
    .registers 2

    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/Locale;->getLanguage()Ljava/lang/String;

    move-result-object v0

    const-string v1, "ru"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result v0

    return v0
.end method

.method public static mittensFallback(Ljava/lang/String;)Ljava/lang/String;
    .registers 2

    const-string v0, "7e6879c6-53af-40bc-8348-78a7c3d13b1d"

    invoke-static {v0}, Llocal/botpatch/Selection;->russian(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_4a

    const-string v0, "\u041c\u044f\u0443! \u041c\u043d\u0435 \u043d\u0440\u0430\u0432\u044f\u0442\u0441\u044f \u0448\u0430\u0445\u043c\u0430\u0442\u044b, \u0445\u0435-\u0445\u0435-\u0445\u0435."

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_13

    const-string v0, "Meow! I like chess, hehehe."

    return-object v0

    :cond_13
    const-string v0, "\u041c\u044f\u0443. \u042f \u0447\u0443\u0432\u0441\u0442\u0432\u0443\u044e \u043f\u0443\u0441\u0442\u043e\u0442\u0443, \u043c\u0435\u043d\u044f \u0442\u0443\u0442 \u043f\u043e\u0447\u0442\u0438 \u043d\u0435\u0442. \u0418 \u0432\u0441\u0451 \u0436\u0435 \u044f \u0437\u0434\u0435\u0441\u044c \u043d\u0430\u0432\u0435\u0447\u043d\u043e. \u0425\u0435-\u0445\u0435-\u0445\u0435."

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_1e

    const-string v0, "Meow. I feel empty, hardly here at all. And yet, I am here forever. Hehehe."

    return-object v0

    :cond_1e
    const-string v0, "\u0425\u0435-\u0445\u0435-\u0445\u0435-\u0445\u0435-\u0445\u0435."

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_29

    const-string v0, "Hehehehehehe."

    return-object v0

    :cond_29
    const-string v0, "\u0425\u0435-\u0445\u0435-\u0445\u0435."

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_34

    const-string v0, "Hehehe."

    return-object v0

    :cond_34
    const-string v0, "\u0425\u0435\u2026 \u0445\u0435\u2026 \u0445\u0435\u2026"

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_3f

    const-string v0, "He...he...he..."

    return-object v0

    :cond_3f
    const-string v0, "\u042f \u0431\u043e\u043b\u044c\u0448\u0435 \u043d\u0438\u043a\u043e\u0433\u0434\u0430 \u043d\u0435 \u0443\u0441\u043d\u0443."

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_4a

    const-string v0, "I\'ll forever be awake."

    return-object v0

    :cond_4a
    return-object p0
.end method
