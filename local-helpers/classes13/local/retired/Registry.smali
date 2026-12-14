.class public final Llocal/retired/Registry;
.super Ljava/lang/Object;
.source "Registry.java"


# static fields
.field private static final GROUP:Ljava/lang/String; = "c30b541a-4a80-4c43-a6fe-814a37ceb80b"

.field private static final HEADER:Ljava/lang/String; = "BOTSLOT1\t280171"

.field private static final IDS:[[Ljava/lang/String;

.field private static final ROOT:Ljava/lang/String; = "retired-bots/v1/"

.field private static final SLOTS:Ljava/lang/String; = "patcher-selection/v1/custom-slots.tsv"

.field private static final all:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "[",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static volatile mgr:Landroid/content/res/AssetManager;


# direct methods
.method static constructor <clinit>()V
    .registers 33

    .line 34
    const-string v6, "90e26dd046db0d3e7f472078cfa90ffd9accbc0dfbc700df02e4656ab72d88ab"

    const-string v7, "3120484a5190d0878e61eb4b5f646c9bb5bd7e284f0220e81431be66b2027679"

    const-string v0, "Duo"

    const-string v1, "local-retired-duolingo-duo-01"

    const-string v2, "e866756b-4c4a-5a0b-b393-e405ee542c13"

    const-string v3, "duolingo-duo"

    const-string v4, "6e793ab045ef862fe9fcfb9f03328454e4da91a84d740dfa1050bd9388fc88c9"

    const-string v5, "169595b56ccd67348e21251f88c8d37419eace64e9de669171c613a1b0bb5fa6"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v8

    const-string v6, "5c5dc070a40eec073cb1552aafda114a0f2da8da5b7f9aa8cacad7466f33342d"

    const-string v7, "d844e4f3644dd3e274c76055a02d15e9a94197e2f6fa6542289f6980ab4fb930"

    const-string v0, "duolingo-oscar"

    const-string v1, "local-retired-duolingo-oscar-01"

    const-string v2, "3ad64d25-b15a-5e6a-a15a-dfc1e438d6f8"

    const-string v3, "duolingo-oscar"

    const-string v4, "9d2b7eff6119a826e56bf9751896be648e05449cf7f131bbefbdba69575bb660"

    const-string v5, "7c26d2475b7094a0a780b3595b2d3aada9ae817464c62f6d15042a01ebd0a8a9"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v9

    const-string v6, "f3ac9c590bd8ca456f3222c7579eafaeac99b01690dc097689e333f387df3cf5"

    const-string v7, "cabbdc4417d08793f9dfc08a3252fec3caf8726d70679cd1f0a9e1776415107b"

    const-string v0, "duolingo-junior"

    const-string v1, "local-retired-duolingo-junior-01"

    const-string v2, "b1b1fab4-b206-58d8-9b8d-af7a76dacc2a"

    const-string v3, "duolingo-junior"

    const-string v4, "b2ff64194161683d95319fc232ab7039323d1f47b13f474a83e403839fa5c327"

    const-string v5, "974889abeab907eadd0280a10c6cfa694c268b5baaf6beea26a6478e2e2269f3"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v10

    const-string v6, "d8028a20f46621183f3c0a8c30fbed249533f2021d11c08716ed47be5b2c9f42"

    const-string v7, "6e6d646b11f154b01bf4faa9a630add1434587fdcb984fa5bb530176edc26168"

    const-string v0, "duolingo-zari"

    const-string v1, "local-retired-duolingo-zari-01"

    const-string v2, "f05cd115-0fc5-50b9-8b66-dbf869d1e37b"

    const-string v3, "duolingo-zari"

    const-string v4, "cfc951ce149ac76d0559a640e6836be2c660b2df9dcabdc2b8e850141e99e2f9"

    const-string v5, "3de3c596aec10a1b2a6ad6a4d08ba3f54259016a8c7a98194e63df2942bda352"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v11

    const-string v6, "2b7dc569d06394d6e23c1d6c959d466fdb13737e707e433fa46b1c059e633a2a"

    const-string v7, "91c9ce48dff3e51016231a9b93574fcc0e0cb22d8fe4d54dba57fbe2d140174f"

    const-string v0, "duolingo-lily"

    const-string v1, "local-retired-duolingo-lily-01"

    const-string v2, "ebd7acc5-0c39-5556-8a0b-ab42f50ed618"

    const-string v3, "duolingo-lily"

    const-string v4, "c284c5099fcbc6a893ba6eb5d4a6b07f181017ef3a4bfc8efa3228fd171a424b"

    const-string v5, "c63b059e184b8e6a98d9d16b6b88a4a17c84d348cda82f7a3e9f5e97ecb252cb"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v12

    const-string v6, "8107cd5bf970870c9eee9c8ae958e5d52eeba6695546a1afefe5303a203072a9"

    const-string v7, "dd203111233de7f5f4ccd63cd583dce4bc5de1c07fe6ee97f0635ea8ad67a7ec"

    const-string v0, "Marko-BOT"

    const-string v1, "local-retired-grand-marko-01"

    const-string v2, "5836f923-1ac9-5e95-94bb-8eba1d0ffd71"

    const-string v3, "grand-marko"

    const-string v4, "75574bd0e583df3e66e47e9197b6a3c3b16bacd7d435833ed58451c08d6ea166"

    const-string v5, "176968d60dec6fafdfe91c5c29cfada7e747574563446be62c6398dc8bad45df"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v13

    const-string v6, "2ca895da622ad9683ff4da84640ab515d025609a56925744e3dcf9189eded4cb"

    const-string v7, "b45b518aedec46af0fe1ca70218eab088f7efc0721f32066300fb714ac629043"

    const-string v0, "Jamie-BOT"

    const-string v1, "local-retired-grand-jamie-01"

    const-string v2, "528901ed-ca6a-5743-b2e3-4de28511200f"

    const-string v3, "grand-jamie"

    const-string v4, "367be5b42715814d1fd8b07794cfb565007a05307b98d27195a2c0b2afc6d4d8"

    const-string v5, "00bb95c7e94ed9ca13d01913cdbf494ae4f5d4285e07faea553a0d38c2154edf"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v14

    const-string v6, "e65d9fb9d3339f769b166eb5ba1b2858d1f8e42fb892baf1d3230aa0e9122d68"

    const-string v7, "4a48971da062affede05bfbd9fc7b9f5366554a9298fc40d656c493c6f708ab4"

    const-string v0, "Luna-BOT"

    const-string v1, "local-retired-grand-luna-01"

    const-string v2, "0c111d73-c612-50dd-9df3-cee9dc1684a7"

    const-string v3, "grand-luna"

    const-string v4, "a99d15dd57fd564030f7f6b636ef7c01ca4c00eb126c0f51931aa4a3a673dfe3"

    const-string v5, "7779a3d6d52c3da41ce4dc5667f41977dae62351e78c5fe2aca0a3579b7dc6db"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v15

    const-string v6, "e5e51fc53b6346800f5a3e0b652d049a54ad53e32c105ba2ee866db53c6b3dec"

    const-string v7, "ded843f68543ec5e60dd8d219a0f85f6a8bc5c8fc21715e728f496c94c92cb6c"

    const-string v0, "Troy-BOT"

    const-string v1, "local-retired-grand-troy-01"

    const-string v2, "069a9519-3e57-5dee-a1d5-069cafd5e52b"

    const-string v3, "grand-troy"

    const-string v4, "1b8f73c1321fe4665b886445754c476b27f6c8ba2e97a1667e5398e4adecdd0a"

    const-string v5, "08fb7affdb8e5b5df9779fc3cb35e23783e7550253c23dbb352f00e3b562fe32"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v16

    const-string v6, "0633c226857b5551646e23ffaa252fd08e27f2e70ca031d0c93f2ad4785d3384"

    const-string v7, "6d793e09b086caea6a982fb51ce2e7145766d5d7222fa2e821929619badf2f66"

    const-string v0, "TJ-BOT"

    const-string v1, "local-retired-grand-tj-01"

    const-string v2, "c2ded402-5ca9-5fb9-8e13-b538b18b352e"

    const-string v3, "grand-tj"

    const-string v4, "16bf3c6a31b623c6d7d6d9950838fd295a5aee17d315f78e94b4a74ace595d2c"

    const-string v5, "eebe8061061e460c4aea2e23df17bf652b101b9e686641fa9239560cd237e206"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v17

    const-string v6, "e4346538755b55ad7a4429dcb94f8a19d21d3af2512ce008e0f32f9da3416b2d"

    const-string v7, "9f5386e7301c9e17aa7a2d15af27ac2a374346f16b48217de7046b50f2d8a31a"

    const-string v0, "yeti-BOT"

    const-string v1, "local-retired-holiday-yeti-01"

    const-string v2, "6670193b-e54e-5dbb-9574-82a1b91e9c4c"

    const-string v3, "holiday-yeti"

    const-string v4, "b5254fb68a9df3dd81e7ced86211bd0dc9367c25aaa8b5491e99a479f08356d8"

    const-string v5, "172506c280a830a479e7af4685a2c1baaa883c9e28906ec7cbf0c7fec1b84a10"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v18

    const-string v6, "d9d1651e0ee9135deea30c3a8c1279a5b712a8d0053eb20f9a80d85ee6a81539"

    const-string v7, "08415454de8e39f992cc87641dffcb0026c7c1c5c13debc0a352cdc63c43bdc7"

    const-string v0, "gingerbread-man-BOT"

    const-string v1, "local-retired-holiday-gingerbread-01"

    const-string v2, "a86a75f4-9059-5947-a848-f361524595bf"

    const-string v3, "holiday-gingerbread"

    const-string v4, "436be86430fd4d29e390c0a31fe8a1165c7dd742537abe4ef6c9655440eddd67"

    const-string v5, "91a17a41fd2b43458db35619eb873c3fb67fc237d4815795aca0d5568a7835fa"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v19

    const-string v6, "8089095767445545024d720e344d9585047eae18ff89ac11d1157f83f252ff01"

    const-string v7, "fece40b221437f825918798d01d71858546f77848d47525869c249878b0f8e98"

    const-string v0, "santa-BOT"

    const-string v1, "local-retired-holiday-santa-01"

    const-string v2, "c75d03d3-9ce4-5b26-b17b-0ef62e04a365"

    const-string v3, "holiday-santa"

    const-string v4, "30e6539efc34dd9dfce686c4c5347050367fd9dfb26463ada4c43bfdd9b13066"

    const-string v5, "939db2dca4f4a02e4b4637f3d1c1aeff12723d0e7327f231f9a94f27be4e3407"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v20

    const-string v6, "51a8827753bf47ea2992bd9c6437a387675cfafb3bc620a149bc91bef22e5ffd"

    const-string v7, "99a0a39dfbe2315097a681b35ecaa8131e86cd17d7451c8e68a5e69ab0c769d6"

    const-string v0, "holly-BOT"

    const-string v1, "local-retired-holiday-holly-01"

    const-string v2, "05e53fb0-6d76-51fd-8abd-6d93730483a9"

    const-string v3, "holiday-holly"

    const-string v4, "538fdbc3273b9df2172e8c8557fa0e8ea671526e4eb785ba00881af6d6dae336"

    const-string v5, "9d39389a244d02bedbca2f3d526aacec0369cfd8977e89672718de59fa6b1bfb"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v21

    const-string v6, "dd89582646f267598f174f43ea26307791f0c00da2d3a9a7c3e5f79c682c8459"

    const-string v7, "4dc13d646473535486af788e7d507a1d64af2a6b21c4a518d1ff4756c8a702cb"

    const-string v0, "penguin-BOT"

    const-string v1, "local-retired-holiday-penguin-01"

    const-string v2, "fbe29898-e269-52a2-b8b4-6a9efc91ed67"

    const-string v3, "holiday-penguin"

    const-string v4, "70e5440e8a6d27124f684c83046baf005c15c17d859c7613b893ee57a895cdce"

    const-string v5, "ecc6d7405bef9cf946dee885d1579ec42d4828ad1f26074c273ae922d043a607"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v22

    const-string v6, "96b0ee1584baee9a24b2d56f2102f1caf84da398d9a0f308c9af0250b5eea891"

    const-string v7, "8fab738d7afcb417e57a134fd33232d96ca545a4e2d5aad37482f29b1a4b8efa"

    const-string v0, "sinta-BOT"

    const-string v1, "local-retired-holiday-sinta-01"

    const-string v2, "949aefed-6a29-5032-b05e-27cded989015"

    const-string v3, "holiday-sinta"

    const-string v4, "31d249bb3322f111f7b78401f74b53f2856b2bdddb4e9514500584193f6d3b87"

    const-string v5, "550f02c7064b3322ee054ff149c3665edc1fb044b4a2bb01b1535fffc445de17"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v23

    const-string v6, "8f8666bbd76ab9b6684292d88d0387e419ac42513f14c30c22dbd85c68244db5"

    const-string v7, "8261d546682f88b900031574977445a3971b8fc702eb155e00c25b617bbe2c36"

    const-string v0, "sleeping-magnus"

    const-string v1, "local-retired-magnus-sleep-01"

    const-string v2, "e12ac5d6-8db7-54a4-8776-d17ea3030e25"

    const-string v3, "magnus-sleep"

    const-string v4, "53ccd0738f9fc629d03f71860eb47691c98cc1d3ade5592e917381032b3b14cb"

    const-string v5, "84a2dfcb168df0860a56dda1f282dcf36026db38166f7b69b91cac35687cf77d"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v24

    const-string v6, "cd0591e80598e2b7529f87e27f81a91801ab584a77a13ce6d16d553caaaff757"

    const-string v7, "60e321211a6974091caa86ed366b3b9b841dd19bc44ec6c34fed1a00883c820c"

    const-string v0, "ski-magnus"

    const-string v1, "local-retired-magnus-ski-01"

    const-string v2, "abc836f1-76d8-516a-839c-079c1e74333b"

    const-string v3, "magnus-ski"

    const-string v4, "97f15706c1ce76bdb202f0e65b1b4dfe77103af29a508f54f6e5553feb5fe76e"

    const-string v5, "4e059d3db907066975795da246542457a8235764c2d5617694670cea5a6c934c"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v25

    const-string v6, "6874f864febcdf494bbd0a117092d46488f3b1bfee4b363298a0082f04cbd1af"

    const-string v7, "f3945ee266711b9b699a7b8e3e1b8e9486a4d95871f306951e78778cd477a3f2"

    const-string v0, "soccer-magnus"

    const-string v1, "local-retired-magnus-soccer-01"

    const-string v2, "0a37d8d2-8029-54c3-b458-253e3177e67e"

    const-string v3, "magnus-soccer"

    const-string v4, "4a94c0fb41977d8fb6c9b170ecac09a13420fea5b8149e0aa1799971da9d2375"

    const-string v5, "f0e5261ca4e96d7e5c573128b91ff882dbd86c694c78512aeaa8300cb5c08bc5"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v26

    const-string v6, "52278ae5d3f75624815be5b8192b7374f949109be95ddc146695e5a86bdbb0be"

    const-string v7, "7a5ea9506ca85fcc28a89973761f7c63d75bc60a92700422063148a411782f85"

    const-string v0, "chef-magnus"

    const-string v1, "local-retired-magnus-chef-01"

    const-string v2, "4f350544-d59d-59d3-94cf-7e1e0b85d1ed"

    const-string v3, "magnus-chef"

    const-string v4, "7f940c8d8e0b6ae61c6c020ec33c76355478cf36b5cc7d8f4eff5e0386966cfb"

    const-string v5, "b3d436eac084c75b31ebaac5df7c7d83088abc037d82e25e3f3d0c25c346863e"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v27

    const-string v6, "ab44840f1328a3f2f5fed60f21422bfa647abd1a5055ac1df5fe99b0a2b48047"

    const-string v7, "70206bf750be0dde5851b42804fa5b8c0c4f323238ce458508547c3960719b3a"

    const-string v0, "benjichess-dog"

    const-string v1, "local-retired-dogs-benji-01"

    const-string v2, "14419c1e-3e75-50f9-909d-62dfb8375f05"

    const-string v3, "dogs-benji"

    const-string v4, "5d51b2db2ba6e0d7fa581aa17ceb821a93b57b92816833f5a99c95f22642cf5d"

    const-string v5, "66159b1ab1b922af0efcc7c0209234bc0d0de53f96dbee9cf3db7e42ab86eb58"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v28

    const-string v6, "a6ff9dfd87892d32d31656bae870400599cd27bbf72ef90ed3f6a98173a530f2"

    const-string v7, "dd1c52637c2e6ad4e564fd929f7652ede267dec677e67e2b85e3a854a94d9387"

    const-string v0, "wishboy-dog"

    const-string v1, "local-retired-dogs-wishboy-01"

    const-string v2, "86286997-030e-5f5c-bb95-ba1a50847a2a"

    const-string v3, "dogs-wishboy"

    const-string v4, "6a9b394045c44d4ecf8e061ca8df2eea8b2dd5109e65202857a99134f5039236"

    const-string v5, "fb45aa8030070e0122601f9c2bf8e395104ec815ec26c4e4124fd4a8baeaa341"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v29

    const-string v6, "37f03d4a433f668d7d69c8bf82fe2ffe2ce07060152303390da913e2de851510"

    const-string v7, "0997d6fe2a5e122a47981f95458c7798af6f3ac756fc9b60742049f2b57a2ccb"

    const-string v0, "buddybuckets-dog"

    const-string v1, "local-retired-dogs-buddybuckets-01"

    const-string v2, "191f86ec-506b-54af-95fe-b7400cd56191"

    const-string v3, "dogs-buddybuckets"

    const-string v4, "6d0634eefd92e696d02a00b4d6921b2ca51ff3a3149f0f15374e2758c0c8e7cb"

    const-string v5, "2b0e62a492c685bcadb849e0d7e878f1342bc85fbef8dfee24570412b7625a32"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v30

    const-string v6, "c104ec00c9396936c906adeac8f28458174206b25237b2e3360cf6c63b0fe13f"

    const-string v7, "de10361941924bd877d301f137b9aed7cb11417ef828ae3b66cac9bf83d448ef"

    const-string v0, "pinky-dog"

    const-string v1, "local-retired-dogs-pinky-01"

    const-string v2, "4b03c1c0-84f7-5b15-a788-48205e61509f"

    const-string v3, "dogs-pinky"

    const-string v4, "3d01e99f07a0b3740e0f1932f119ebe51d2ce595768a9fc1629cf0c8d4b2b174"

    const-string v5, "d562de2d94361a0f618e8913d7f403fa66861ce69bab1e62bd2713296db57f83"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v31

    const-string v6, "e5a00f8c53384b7c73ed6a12b9c326dc6e9ddee24654bd5ab2184f84c7f02abe"

    const-string v7, "4d762d3e66575b44a3fb80945e80f6bccff5eb504b9077a6ef112f523085acc9"

    const-string v0, "ponchik-dog"

    const-string v1, "local-retired-dogs-ponchik-01"

    const-string v2, "64dae2f3-f7a2-5d7f-8089-0b2ebf269828"

    const-string v3, "dogs-ponchik"

    const-string v4, "b68f4482a18902b8daa3b5e00e0e2bf41dad66457c5ae86b2fe78926ca047d37"

    const-string v5, "a519bf1203df920c0922ce0fabcdc50b5b686daa285caf84ceb10a13927e55d0"

    filled-new-array/range {v0 .. v7}, [Ljava/lang/String;

    move-result-object v32

    filled-new-array/range {v8 .. v32}, [[Ljava/lang/String;

    move-result-object v0

    sput-object v0, Llocal/retired/Registry;->IDS:[[Ljava/lang/String;

    .line 35
    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    sput-object v0, Llocal/retired/Registry;->all:Ljava/util/List;

    .line 39
    sget-object v0, Llocal/retired/Registry;->all:Ljava/util/List;

    sget-object v1, Llocal/retired/Registry;->IDS:[[Ljava/lang/String;

    invoke-static {v1}, Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;

    move-result-object v1

    invoke-interface {v0, v1}, Ljava/util/List;->addAll(Ljava/util/Collection;)Z

    .line 40
    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 42
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    .line 43
    return-void
.end method

.method public static append(Lchesscom/bots/v1/ListBotGroupsResponse;)Lchesscom/bots/v1/ListBotGroupsResponse;
    .registers 17

    .line 229
    if-eqz p0, :cond_138

    sget-object v0, Llocal/retired/Registry;->mgr:Landroid/content/res/AssetManager;

    if-nez v0, :cond_8

    goto/16 :goto_138

    .line 233
    :cond_8
    :try_start_8
    invoke-virtual/range {p0 .. p0}, Lchesscom/bots/v1/ListBotGroupsResponse;->getBot_groups()Ljava/util/List;

    move-result-object v1

    .line 234
    new-instance v2, Ljava/util/HashSet;

    invoke-direct {v2}, Ljava/util/HashSet;-><init>()V

    .line 235
    new-instance v3, Ljava/util/HashSet;

    invoke-direct {v3}, Ljava/util/HashSet;-><init>()V

    .line 236
    nop

    .line 237
    const/4 v4, 0x0

    const/4 v0, -0x1

    move v5, v0

    move v0, v4

    :goto_1b
    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v6
    :try_end_1f
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_1f} :catch_136
    .catch Ljava/lang/LinkageError; {:try_start_8 .. :try_end_1f} :catch_134

    const-string v7, "c30b541a-4a80-4c43-a6fe-814a37ceb80b"

    if-ge v0, v6, :cond_64

    .line 238
    :try_start_23
    invoke-interface {v1, v0}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Lchesscom/bots/v1/BotGroup;

    .line 239
    invoke-virtual {v6}, Lchesscom/bots/v1/BotGroup;->getUuid()Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v7, v8}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v7

    if-eqz v7, :cond_37

    .line 240
    if-ltz v5, :cond_36

    .line 241
    return-object p0

    .line 243
    :cond_36
    move v5, v0

    .line 245
    :cond_37
    invoke-virtual {v6}, Lchesscom/bots/v1/BotGroup;->getBot_personalities()Ljava/util/List;

    move-result-object v6

    .line 246
    move v7, v4

    :goto_3c
    invoke-interface {v6}, Ljava/util/List;->size()I

    move-result v8

    if-ge v7, v8, :cond_61

    .line 247
    invoke-interface {v6, v7}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v8

    check-cast v8, Lchesscom/bots/v1/BotPersonality;

    .line 248
    invoke-virtual {v8}, Lchesscom/bots/v1/BotPersonality;->getUsername()Ljava/lang/String;

    move-result-object v9

    .line 249
    if-eqz v9, :cond_57

    .line 250
    sget-object v10, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v9, v10}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v9

    invoke-virtual {v2, v9}, Ljava/util/HashSet;->add(Ljava/lang/Object;)Z

    .line 252
    :cond_57
    invoke-virtual {v8}, Lchesscom/bots/v1/BotPersonality;->getId()Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v3, v8}, Ljava/util/HashSet;->add(Ljava/lang/Object;)Z

    .line 246
    add-int/lit8 v7, v7, 0x1

    goto :goto_3c

    .line 237
    :cond_61
    add-int/lit8 v0, v0, 0x1

    goto :goto_1b

    .line 255
    :cond_64
    if-gez v5, :cond_67

    .line 256
    return-object p0

    .line 258
    :cond_67
    invoke-interface {v1, v5}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v0

    move-object v6, v0

    check-cast v6, Lchesscom/bots/v1/BotGroup;

    .line 259
    new-instance v8, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v8}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 260
    sget-object v0, Lchesscom/bots/v1/BotGroup;->ADAPTER:Lcom/squareup/wire/ProtoAdapter;

    invoke-virtual {v0, v6}, Lcom/squareup/wire/ProtoAdapter;->encode(Ljava/lang/Object;)[B

    move-result-object v0

    invoke-virtual {v8, v0}, Ljava/io/ByteArrayOutputStream;->write([B)V

    .line 261
    invoke-static {}, Llocal/retired/Registry;->ru()Z

    move-result v9

    .line 262
    nop

    .line 263
    move v10, v4

    move v11, v10

    :goto_83
    sget-object v0, Llocal/retired/Registry;->all:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->size()I

    move-result v0

    if-ge v10, v0, :cond_d4

    .line 264
    sget-object v0, Llocal/retired/Registry;->all:Ljava/util/List;

    invoke-interface {v0, v10}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Ljava/lang/String;

    .line 265
    aget-object v12, v0, v4

    sget-object v13, Ljava/util/Locale;->ROOT:Ljava/util/Locale;

    invoke-virtual {v12, v13}, Ljava/lang/String;->toLowerCase(Ljava/util/Locale;)Ljava/lang/String;

    move-result-object v12

    invoke-virtual {v2, v12}, Ljava/util/HashSet;->contains(Ljava/lang/Object;)Z

    move-result v12

    if-nez v12, :cond_d1

    const/4 v12, 0x1

    aget-object v13, v0, v12

    .line 266
    invoke-virtual {v2, v13}, Ljava/util/HashSet;->contains(Ljava/lang/Object;)Z

    move-result v13

    if-nez v13, :cond_d1

    const/4 v13, 0x2

    aget-object v14, v0, v13

    .line 267
    invoke-virtual {v3, v14}, Ljava/util/HashSet;->contains(Ljava/lang/Object;)Z

    move-result v14
    :try_end_b1
    .catch Ljava/lang/Exception; {:try_start_23 .. :try_end_b1} :catch_136
    .catch Ljava/lang/LinkageError; {:try_start_23 .. :try_end_b1} :catch_134

    if-nez v14, :cond_d1

    .line 269
    :try_start_b3
    invoke-static {v0, v9, v12}, Llocal/retired/Registry;->read([Ljava/lang/String;ZZ)[B

    move-result-object v14

    .line 270
    const/16 v15, 0x62

    invoke-static {v8, v15}, Llocal/retired/Registry;->varint(Ljava/io/ByteArrayOutputStream;I)V

    .line 271
    array-length v15, v14

    invoke-static {v8, v15}, Llocal/retired/Registry;->varint(Ljava/io/ByteArrayOutputStream;I)V

    .line 272
    invoke-virtual {v8, v14}, Ljava/io/ByteArrayOutputStream;->write([B)V

    .line 273
    add-int/lit8 v11, v11, 0x1

    .line 274
    aget-object v13, v0, v13

    invoke-virtual {v3, v13}, Ljava/util/HashSet;->add(Ljava/lang/Object;)Z

    .line 275
    aget-object v0, v0, v12

    invoke-virtual {v2, v0}, Ljava/util/HashSet;->add(Ljava/lang/Object;)Z
    :try_end_cf
    .catch Ljava/io/IOException; {:try_start_b3 .. :try_end_cf} :catch_d0
    .catch Ljava/lang/Exception; {:try_start_b3 .. :try_end_cf} :catch_136
    .catch Ljava/lang/LinkageError; {:try_start_b3 .. :try_end_cf} :catch_134

    .line 277
    goto :goto_d1

    .line 276
    :catch_d0
    move-exception v0

    .line 263
    :cond_d1
    :goto_d1
    add-int/lit8 v10, v10, 0x1

    goto :goto_83

    .line 280
    :cond_d4
    if-nez v11, :cond_d7

    .line 281
    return-object p0

    .line 283
    :cond_d7
    :try_start_d7
    sget-object v0, Lchesscom/bots/v1/BotGroup;->ADAPTER:Lcom/squareup/wire/ProtoAdapter;

    invoke-virtual {v8}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v2

    invoke-virtual {v0, v2}, Lcom/squareup/wire/ProtoAdapter;->decode([B)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lchesscom/bots/v1/BotGroup;

    .line 284
    invoke-virtual {v0}, Lchesscom/bots/v1/BotGroup;->getUuid()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v7, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_133

    .line 285
    invoke-virtual {v0}, Lchesscom/bots/v1/BotGroup;->getBot_personalities()Ljava/util/List;

    move-result-object v2

    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result v2

    .line 286
    invoke-virtual {v6}, Lchesscom/bots/v1/BotGroup;->getBot_personalities()Ljava/util/List;

    move-result-object v3

    invoke-interface {v3}, Ljava/util/List;->size()I

    move-result v3

    add-int/2addr v3, v11

    if-ne v2, v3, :cond_133

    .line 287
    invoke-virtual {v0}, Lchesscom/bots/v1/BotGroup;->getBot_personalities()Ljava/util/List;

    move-result-object v2

    .line 288
    invoke-virtual {v6}, Lchesscom/bots/v1/BotGroup;->getBot_personalities()Ljava/util/List;

    move-result-object v3

    invoke-interface {v3}, Ljava/util/List;->size()I

    move-result v3

    .line 287
    invoke-interface {v2, v4, v3}, Ljava/util/List;->subList(II)Ljava/util/List;

    move-result-object v2

    .line 289
    invoke-virtual {v6}, Lchesscom/bots/v1/BotGroup;->getBot_personalities()Ljava/util/List;

    move-result-object v3

    invoke-interface {v2, v3}, Ljava/util/List;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_133

    .line 290
    new-instance v2, Ljava/util/ArrayList;

    invoke-direct {v2, v1}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    .line 291
    invoke-virtual {v2, v5, v0}, Ljava/util/ArrayList;->set(ILjava/lang/Object;)Ljava/lang/Object;

    .line 292
    const/4 v3, 0x0

    move-object v0, v3

    check-cast v0, Ljava/lang/String;

    const/4 v4, 0x0

    move-object v0, v4

    check-cast v0, Lokio/ByteString;

    const/4 v5, 0x6

    const/4 v6, 0x0

    move-object/from16 v1, p0

    invoke-static/range {v1 .. v6}, Lchesscom/bots/v1/ListBotGroupsResponse;->copy$default(Lchesscom/bots/v1/ListBotGroupsResponse;Ljava/util/List;Ljava/lang/String;Lokio/ByteString;ILjava/lang/Object;)Lchesscom/bots/v1/ListBotGroupsResponse;

    move-result-object v0
    :try_end_132
    .catch Ljava/lang/Exception; {:try_start_d7 .. :try_end_132} :catch_136
    .catch Ljava/lang/LinkageError; {:try_start_d7 .. :try_end_132} :catch_134

    return-object v0

    .line 295
    :cond_133
    return-object p0

    .line 296
    :catch_134
    move-exception v0

    goto :goto_137

    :catch_136
    move-exception v0

    .line 297
    :goto_137
    return-object p0

    .line 230
    :cond_138
    :goto_138
    return-object p0
.end method

.method public static attach(Landroid/content/Context;)V
    .registers 2

    .line 47
    :try_start_0
    sget-object v0, Llocal/retired/Registry;->mgr:Landroid/content/res/AssetManager;

    if-nez v0, :cond_18

    if-nez p0, :cond_7

    goto :goto_18

    .line 50
    :cond_7
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object v0

    .line 51
    if-eqz v0, :cond_e

    .line 52
    move-object p0, v0

    .line 54
    :cond_e
    invoke-virtual {p0}, Landroid/content/Context;->getAssets()Landroid/content/res/AssetManager;

    move-result-object p0

    sput-object p0, Llocal/retired/Registry;->mgr:Landroid/content/res/AssetManager;

    .line 55
    invoke-static {}, Llocal/retired/Registry;->load()V
    :try_end_17
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_17} :catch_19

    .line 57
    goto :goto_1a

    .line 48
    :cond_18
    :goto_18
    return-void

    .line 56
    :catch_19
    move-exception p0

    .line 58
    :goto_1a
    return-void
.end method

.method public static encoded(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .registers 5

    .line 208
    invoke-static {p0, p1}, Llocal/retired/Registry;->find(Ljava/lang/String;Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    .line 209
    const/4 p1, 0x0

    if-nez p0, :cond_8

    .line 210
    return-object p1

    .line 213
    :cond_8
    :try_start_8
    new-instance v0, Ljava/lang/String;

    const/4 v1, 0x2

    aget-object v1, p0, v1

    invoke-static {v1}, Llocal/botpatch/Selection;->russian(Ljava/lang/String;)Z

    move-result v1

    const/4 v2, 0x0

    invoke-static {p0, v1, v2}, Llocal/retired/Registry;->read([Ljava/lang/String;ZZ)[B

    move-result-object p0

    sget-object v1, Ljava/nio/charset/StandardCharsets;->US_ASCII:Ljava/nio/charset/Charset;

    invoke-direct {v0, p0, v1}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V
    :try_end_1b
    .catch Ljava/lang/Exception; {:try_start_8 .. :try_end_1b} :catch_1c

    return-object v0

    .line 215
    :catch_1c
    move-exception p0

    .line 216
    return-object p1
.end method

.method private static find(Ljava/lang/String;Ljava/lang/String;)[Ljava/lang/String;
    .registers 5

    .line 144
    const/4 v0, 0x0

    :goto_1
    sget-object v1, Llocal/retired/Registry;->all:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->size()I

    move-result v1

    if-ge v0, v1, :cond_27

    .line 145
    sget-object v1, Llocal/retired/Registry;->all:Ljava/util/List;

    invoke-interface {v1, v0}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, [Ljava/lang/String;

    .line 146
    const/4 v2, 0x1

    aget-object v2, v1, v2

    invoke-virtual {v2, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_24

    const/4 v2, 0x2

    aget-object v2, v1, v2

    invoke-virtual {v2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_24

    .line 147
    return-object v1

    .line 144
    :cond_24
    add-int/lit8 v0, v0, 0x1

    goto :goto_1

    .line 150
    :cond_27
    const/4 p0, 0x0

    return-object p0
.end method

.method private static hash(Ljava/lang/String;)Z
    .registers 6

    .line 122
    const/4 v0, 0x0

    if-eqz p0, :cond_2a

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v1

    const/16 v2, 0x40

    if-eq v1, v2, :cond_c

    goto :goto_2a

    .line 125
    :cond_c
    move v1, v0

    :goto_d
    if-ge v1, v2, :cond_28

    .line 126
    invoke-virtual {p0, v1}, Ljava/lang/String;->charAt(I)C

    move-result v3

    .line 127
    const/16 v4, 0x30

    if-lt v3, v4, :cond_1b

    const/16 v4, 0x39

    if-le v3, v4, :cond_24

    :cond_1b
    const/16 v4, 0x61

    if-lt v3, v4, :cond_27

    const/16 v4, 0x66

    if-le v3, v4, :cond_24

    goto :goto_27

    .line 125
    :cond_24
    add-int/lit8 v1, v1, 0x1

    goto :goto_d

    .line 128
    :cond_27
    :goto_27
    return v0

    .line 131
    :cond_28
    const/4 p0, 0x1

    return p0

    .line 123
    :cond_2a
    :goto_2a
    return v0
.end method

.method public static knownUuid(Ljava/lang/Object;)Z
    .registers 5

    .line 135
    const/4 v0, 0x0

    move v1, v0

    :goto_2
    sget-object v2, Llocal/retired/Registry;->all:Ljava/util/List;

    invoke-interface {v2}, Ljava/util/List;->size()I

    move-result v2

    if-ge v1, v2, :cond_20

    .line 136
    sget-object v2, Llocal/retired/Registry;->all:Ljava/util/List;

    invoke-interface {v2, v1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v2

    check-cast v2, [Ljava/lang/String;

    const/4 v3, 0x2

    aget-object v2, v2, v3

    invoke-virtual {v2, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_1d

    .line 137
    const/4 p0, 0x1

    return p0

    .line 135
    :cond_1d
    add-int/lit8 v1, v1, 0x1

    goto :goto_2

    .line 140
    :cond_20
    return v0
.end method

.method private static load()V
    .registers 5

    .line 61
    sget-object v0, Llocal/retired/Registry;->mgr:Landroid/content/res/AssetManager;

    .line 62
    if-nez v0, :cond_5

    .line 63
    return-void

    .line 65
    :cond_5
    nop

    .line 67
    const/4 v1, 0x0

    :try_start_7
    const-string v2, "patcher-selection/v1/custom-slots.tsv"

    invoke-virtual {v0, v2}, Landroid/content/res/AssetManager;->open(Ljava/lang/String;)Ljava/io/InputStream;

    move-result-object v1

    .line 68
    new-instance v0, Ljava/io/BufferedReader;

    new-instance v2, Ljava/io/InputStreamReader;

    sget-object v3, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {v2, v1, v3}, Ljava/io/InputStreamReader;-><init>(Ljava/io/InputStream;Ljava/nio/charset/Charset;)V

    invoke-direct {v0, v2}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V

    .line 70
    invoke-virtual {v0}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v2

    .line 71
    if-eqz v2, :cond_88

    const-string v3, "BOTSLOT1\t280171"

    invoke-virtual {v3, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_28

    goto :goto_88

    .line 75
    :cond_28
    :goto_28
    invoke-virtual {v0}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v2

    if-eqz v2, :cond_82

    .line 76
    invoke-virtual {v2}, Ljava/lang/String;->length()I

    move-result v3

    if-nez v3, :cond_35

    .line 77
    goto :goto_28

    .line 79
    :cond_35
    const-string v3, "\t"

    const/4 v4, -0x1

    invoke-virtual {v2, v3, v4}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v2

    .line 80
    array-length v3, v2

    const/16 v4, 0x8

    if-eq v3, v4, :cond_42

    .line 81
    goto :goto_28

    .line 83
    :cond_42
    const/4 v3, 0x2

    aget-object v4, v2, v3

    invoke-static {v4}, Llocal/retired/Registry;->uuid(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_28

    const/4 v4, 0x4

    aget-object v4, v2, v4

    invoke-static {v4}, Llocal/retired/Registry;->hash(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_28

    const/4 v4, 0x5

    aget-object v4, v2, v4

    invoke-static {v4}, Llocal/retired/Registry;->hash(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_28

    const/4 v4, 0x6

    aget-object v4, v2, v4

    .line 84
    invoke-static {v4}, Llocal/retired/Registry;->hash(Ljava/lang/String;)Z

    move-result v4

    if-eqz v4, :cond_28

    const/4 v4, 0x7

    aget-object v4, v2, v4

    invoke-static {v4}, Llocal/retired/Registry;->hash(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_70

    .line 85
    goto :goto_28

    .line 87
    :cond_70
    const/4 v4, 0x1

    aget-object v4, v2, v4

    aget-object v3, v2, v3

    invoke-static {v4, v3}, Llocal/retired/Registry;->find(Ljava/lang/String;Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v3

    if-eqz v3, :cond_7c

    .line 88
    goto :goto_28

    .line 90
    :cond_7c
    sget-object v3, Llocal/retired/Registry;->all:Ljava/util/List;

    invoke-interface {v3, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_81
    .catch Ljava/lang/Exception; {:try_start_7 .. :try_end_81} :catch_99
    .catchall {:try_start_7 .. :try_end_81} :catchall_90

    .line 91
    goto :goto_28

    .line 94
    :cond_82
    if-eqz v1, :cond_a2

    .line 96
    :try_start_84
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_87
    .catch Ljava/io/IOException; {:try_start_84 .. :try_end_87} :catch_a0

    goto :goto_9f

    .line 94
    :cond_88
    :goto_88
    if-eqz v1, :cond_8f

    .line 96
    :try_start_8a
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_8d
    .catch Ljava/io/IOException; {:try_start_8a .. :try_end_8d} :catch_8e

    .line 98
    goto :goto_8f

    .line 97
    :catch_8e
    move-exception v0

    .line 72
    :cond_8f
    :goto_8f
    return-void

    .line 94
    :catchall_90
    move-exception v0

    if-eqz v1, :cond_98

    .line 96
    :try_start_93
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_96
    .catch Ljava/io/IOException; {:try_start_93 .. :try_end_96} :catch_97

    .line 98
    goto :goto_98

    .line 97
    :catch_97
    move-exception v1

    .line 100
    :cond_98
    :goto_98
    throw v0

    .line 92
    :catch_99
    move-exception v0

    .line 94
    if-eqz v1, :cond_a2

    .line 96
    :try_start_9c
    invoke-virtual {v1}, Ljava/io/InputStream;->close()V
    :try_end_9f
    .catch Ljava/io/IOException; {:try_start_9c .. :try_end_9f} :catch_a0

    .line 98
    :goto_9f
    goto :goto_a2

    .line 97
    :catch_a0
    move-exception v0

    goto :goto_9f

    .line 101
    :cond_a2
    :goto_a2
    return-void
.end method

.method public static pair(Ljava/lang/String;Ljava/lang/String;)Z
    .registers 2

    .line 154
    invoke-static {p0, p1}, Llocal/retired/Registry;->find(Ljava/lang/String;Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    if-eqz p0, :cond_8

    const/4 p0, 0x1

    goto :goto_9

    :cond_8
    const/4 p0, 0x0

    :goto_9
    return p0
.end method

.method private static read([Ljava/lang/String;ZZ)[B
    .registers 11
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 174
    sget-object v0, Llocal/retired/Registry;->mgr:Landroid/content/res/AssetManager;

    .line 175
    if-eqz v0, :cond_98

    .line 178
    if-eqz p2, :cond_9

    const/16 v1, 0x2000

    goto :goto_b

    :cond_9
    const/high16 v1, 0x200000

    .line 179
    :goto_b
    nop

    .line 181
    const/4 v2, 0x0

    :try_start_d
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "retired-bots/v1/"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    const/4 v4, 0x3

    aget-object v4, p0, v4

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, "/"

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    if-eqz p1, :cond_2a

    const-string v4, "ru"

    goto :goto_2c

    :cond_2a
    const-string v4, "en"

    :goto_2c
    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    .line 182
    if-eqz p2, :cond_35

    const-string v4, ".pb"

    goto :goto_37

    :cond_35
    const-string v4, ".bzp"

    :goto_37
    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    .line 181
    invoke-virtual {v0, v3}, Landroid/content/res/AssetManager;->open(Ljava/lang/String;)Ljava/io/InputStream;

    move-result-object v2

    .line 183
    new-instance v0, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v0}, Ljava/io/ByteArrayOutputStream;-><init>()V

    .line 184
    const/16 v3, 0x1000

    new-array v3, v3, [B

    .line 186
    :goto_4c
    invoke-virtual {v2, v3}, Ljava/io/InputStream;->read([B)I

    move-result v4

    .line 187
    const/4 v5, -0x1

    const/4 v6, 0x0

    if-ne v4, v5, :cond_7d

    .line 188
    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v0

    .line 189
    array-length v1, v0

    if-eqz v1, :cond_77

    .line 190
    if-eqz p2, :cond_5f

    const/4 p2, 0x4

    goto :goto_60

    :cond_5f
    const/4 p2, 0x6

    :goto_60
    if-eqz p1, :cond_63

    const/4 v6, 0x1

    :cond_63
    add-int/2addr p2, v6

    aget-object p0, p0, p2

    invoke-static {v0}, Llocal/retired/Registry;->sha([B)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0
    :try_end_6e
    .catchall {:try_start_d .. :try_end_6e} :catchall_91

    if-eqz p0, :cond_77

    .line 193
    nop

    .line 201
    if-eqz v2, :cond_76

    .line 202
    invoke-virtual {v2}, Ljava/io/InputStream;->close()V

    .line 193
    :cond_76
    return-object v0

    .line 191
    :cond_77
    :try_start_77
    new-instance p0, Ljava/io/IOException;

    invoke-direct {p0}, Ljava/io/IOException;-><init>()V

    throw p0

    .line 195
    :cond_7d
    if-lez v4, :cond_8b

    invoke-virtual {v0}, Ljava/io/ByteArrayOutputStream;->size()I

    move-result v5

    sub-int v7, v1, v4

    if-gt v5, v7, :cond_8b

    .line 198
    invoke-virtual {v0, v3, v6, v4}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    .line 199
    goto :goto_4c

    .line 196
    :cond_8b
    new-instance p0, Ljava/io/IOException;

    invoke-direct {p0}, Ljava/io/IOException;-><init>()V

    throw p0
    :try_end_91
    .catchall {:try_start_77 .. :try_end_91} :catchall_91

    .line 201
    :catchall_91
    move-exception p0

    if-eqz v2, :cond_97

    .line 202
    invoke-virtual {v2}, Ljava/io/InputStream;->close()V

    .line 204
    :cond_97
    throw p0

    .line 176
    :cond_98
    new-instance p0, Ljava/io/IOException;

    invoke-direct {p0}, Ljava/io/IOException;-><init>()V

    throw p0
.end method

.method private static ru()Z
    .registers 2

    .line 158
    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/Locale;->getLanguage()Ljava/lang/String;

    move-result-object v0

    const-string v1, "ru"

    invoke-virtual {v1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method private static sha([B)Ljava/lang/String;
    .registers 7
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/lang/Exception;
        }
    .end annotation

    .line 162
    const-string v0, "SHA-256"

    invoke-static {v0}, Ljava/security/MessageDigest;->getInstance(Ljava/lang/String;)Ljava/security/MessageDigest;

    move-result-object v0

    invoke-virtual {v0, p0}, Ljava/security/MessageDigest;->digest([B)[B

    move-result-object p0

    .line 163
    array-length v0, p0

    mul-int/lit8 v0, v0, 0x2

    new-array v0, v0, [C

    .line 164
    const/4 v1, 0x0

    :goto_10
    array-length v2, p0

    if-ge v1, v2, :cond_30

    .line 165
    aget-byte v2, p0, v1

    and-int/lit16 v2, v2, 0xff

    .line 166
    mul-int/lit8 v3, v1, 0x2

    .line 167
    ushr-int/lit8 v4, v2, 0x4

    const-string v5, "0123456789abcdef"

    invoke-virtual {v5, v4}, Ljava/lang/String;->charAt(I)C

    move-result v4

    aput-char v4, v0, v3

    .line 168
    add-int/lit8 v3, v3, 0x1

    and-int/lit8 v2, v2, 0xf

    invoke-virtual {v5, v2}, Ljava/lang/String;->charAt(I)C

    move-result v2

    aput-char v2, v0, v3

    .line 164
    add-int/lit8 v1, v1, 0x1

    goto :goto_10

    .line 170
    :cond_30
    new-instance p0, Ljava/lang/String;

    invoke-direct {p0, v0}, Ljava/lang/String;-><init>([C)V

    return-object p0
.end method

.method private static uuid(Ljava/lang/String;)Z
    .registers 7

    .line 104
    const/4 v0, 0x0

    if-eqz p0, :cond_43

    invoke-virtual {p0}, Ljava/lang/String;->length()I

    move-result v1

    const/16 v2, 0x24

    if-eq v1, v2, :cond_c

    goto :goto_43

    .line 107
    :cond_c
    move v1, v0

    :goto_d
    const/4 v3, 0x1

    if-ge v1, v2, :cond_42

    .line 108
    invoke-virtual {p0, v1}, Ljava/lang/String;->charAt(I)C

    move-result v4

    .line 109
    const/16 v5, 0x8

    if-eq v1, v5, :cond_26

    const/16 v5, 0xd

    if-eq v1, v5, :cond_26

    const/16 v5, 0x12

    if-eq v1, v5, :cond_26

    const/16 v5, 0x17

    if-ne v1, v5, :cond_25

    goto :goto_26

    :cond_25
    move v3, v0

    .line 110
    :cond_26
    :goto_26
    if-eqz v3, :cond_2d

    .line 111
    const/16 v3, 0x2d

    if-eq v4, v3, :cond_3e

    .line 112
    return v0

    .line 114
    :cond_2d
    const/16 v3, 0x30

    if-lt v4, v3, :cond_35

    const/16 v3, 0x39

    if-le v4, v3, :cond_3e

    :cond_35
    const/16 v3, 0x61

    if-lt v4, v3, :cond_41

    const/16 v3, 0x66

    if-le v4, v3, :cond_3e

    goto :goto_41

    .line 107
    :cond_3e
    add-int/lit8 v1, v1, 0x1

    goto :goto_d

    .line 115
    :cond_41
    :goto_41
    return v0

    .line 118
    :cond_42
    return v3

    .line 105
    :cond_43
    :goto_43
    return v0
.end method

.method private static varint(Ljava/io/ByteArrayOutputStream;I)V
    .registers 4

    .line 221
    nop

    :goto_1
    const/16 v0, 0x80

    if-lt p1, v0, :cond_e

    .line 222
    and-int/lit8 v1, p1, 0x7f

    or-int/2addr v0, v1

    invoke-virtual {p0, v0}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 223
    ushr-int/lit8 p1, p1, 0x7

    goto :goto_1

    .line 225
    :cond_e
    invoke-virtual {p0, p1}, Ljava/io/ByteArrayOutputStream;->write(I)V

    .line 226
    return-void
.end method
