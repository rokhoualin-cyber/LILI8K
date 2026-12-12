# LILI8K — Update 011

Branch: `update-011-complete`  
Version target: `0.11.0`  
Status: In progress — do not publish as complete until the verification gates below pass.

## Confirmed scope and design lock

- Preserve the agreed LILI8K home-screen layout and visual identity. Do not redesign the home interface while completing this update.
- The home platform strip is named **MES PLATEFORMES**.
- The strip is logo-only: recognizable platform logos, no text labels underneath, no large cards, and no replacement pictograms when a logo can be loaded.
- Current shortcut list in code: Netflix, Prime Video, Disney+, Max, Apple TV, Paramount+, Hulu, Peacock, Crunchyroll, YouTube, OSN+, CANAL+, Tubi, Pluto TV, Plex, Rakuten TV, Stremio, Roku.
- Selecting a platform filters matching entries in the user's selected IPTV subscription catalog. This is a playlist/catalog match, not an authenticated login to that streaming provider.
- Provider account linking and paid-library access require each provider's official authorization/API/partner integration. Never claim an LILI8K subscription unlocks third-party paid content.
- Playback classification must remain explicit: authorized direct stream (internal player), official-app/deep-link only, or catalog/availability metadata only. Never fabricate stream URLs or describe metadata as playable video.

## Recorded implementation in this branch

- `MainActivity.kt`: expanded the platform shortcut list and logo URL/color mappings; changed the strip heading to **MES PLATEFORMES**. Logos remain image-only in the strip.
- `ChannelBrowserScreen.kt`: added matching aliases for Tubi, Pluto TV, Plex, Rakuten TV, Stremio, and Roku when filtering the user's IPTV catalog by platform.
- These changes were committed to this branch. GitHub Actions run #617 was triggered for commit `a4226dc2f4e33a61ffe5543aef67145939354552`; its status must be checked before treating the code as build-verified.

## Remaining work — keep within Update 011

### Platform catalog and access
- Build a provider registry with region availability, account-link capability, catalog capability, playback mode, and official app/web deep links.
- Keep provider offers (subscription/free/rent/buy) separate from actual stream URLs.
- Use official APIs/partner access where available; do not scrape private APIs, harvest session cookies, bypass DRM, or store provider passwords insecurely.
- Add robust logo fallback handling without changing the logo-only visual design.
- Verify each platform shortcut on phone and Android TV, including missing-logo and no-matching-content states.

### Films and series
- Verify real direct-play playback from each supported authorized source.
- Ensure seasons and episodes appear only when source metadata actually identifies them.
- Verify internal player controls, seek, fullscreen, audio/subtitle selection, resume, next/previous, retry, and error handling.
- Implement and test a legal offline download library if included in this release; do not claim HLS/DASH offline support unless it is actually implemented.

### IPTV and subscriptions
- Test Xtream, M3U, M3U8, and Stalker imports; multiple subscriptions; source switching; channel counts; and stalled/failed source states.
- Accept subscriptions with no expiry date. Reject only when the expiry date is confirmed to have passed.
- Confirm that missing or unverifiable expiry metadata does not cause rejection.

### Safety and parental controls
- Verify adult-content blocking across every catalog and playback entry path, not only channel-name filtering.
- Verify PIN setup/change and QR transfer scope: QR transfer may add a subscription only and must not grant remote settings access.

### Other Update 011 scope
- Unified search and Watch Party: create/join/leave, reconnect, and synchronization tests.
- Sports Center: schedules/results/alerts and licensed stream handling.
- Islamic Center: prayer times, Quran audio, adhkar, and notification behavior.
- Games: Millionaire 15-stage flow, four choices, lifelines, feedback/sound, save/resume, and remote navigation.
- Backup/restore and in-app update check, including French update messaging and install-over-existing-version behavior.

## Release gates — all required

- [ ] GitHub Actions build, unit tests, lint/static checks pass on the final Update 011 commit.
- [ ] Signed APK artifact exists and signature/integrity checks pass.
- [ ] Install/upgrade tested on Android phone and Android TV/box.
- [ ] Real playback tested for every claimed playable source; catalog-only and official-app-only entries are labeled correctly.
- [ ] Remote-control navigation and focus tested on TV.
- [ ] Logo strip visually checked: logos only, consistent sizing/spacing, no layout redesign.
- [ ] Subscription edge cases, parental lock, QR scope, backup/restore, updater, and all included modules tested.
- [ ] Final review with the user: list completed items, remaining limitations, and any proposed additions before deciding whether to stop or continue.

Do not mark Update 011 complete, publish a release, or promise a final APK until every applicable release gate is verified.


## Journal de vérification — 12 décembre 2026

- La tentative GitHub Actions no 617 associée au commit `a4226dc2f4e33a61ffe5543aef67145939354552` est terminée avec le statut `cancelled`. Elle ne constitue pas une validation de compilation.
- Les fichiers de gestion des abonnements et d'import M3U ont été relus : la politique de mise à jour doit continuer à accepter les abonnements sans date d'expiration et ne considérer expiré qu'un abonnement dont l'expiration passée est effectivement établie.
- Le transfert QR est limité à la soumission d'un abonnement depuis le téléphone ; le contrôle local du téléviseur reste séparé.
- Le contrôle parental utilise un hachage PBKDF2 salé pour le PIN ; le filtrage des contenus adultes doit encore être vérifié sur chaque chemin de navigation (direct, recherche, films, séries et lecture).
- Les résultats sportifs et les données du Centre islamique dépendent de services réseau externes ; leur disponibilité réelle doit être testée sur appareil.
- Aucun APK issu du commit annulé ne doit être présenté comme version validée. Une nouvelle exécution CI est nécessaire avant toute publication.


## Rapport اختبار المستخدم — ملاحظات جديدة ضمن Update 011

### عيوب أبلغ عنها المستخدم
- الضغط على زر الإعدادات كان يغلق التطبيق بالكامل.
- قسم الألعاب/التعليم لم يقدم تجربة لعب مفهومة ومكتملة بحسب الاختبار الفعلي.
- أقسام Planète وLivres وMusique وActualités وEnfants وSeries ظهرت فارغة أو بلا محتوى مفيد.
- محتوى Kids/الأسئلة بدا محدوداً جداً.
- شعارات وأيقونات المنصات في شريط MES PLATEFORMES اختفت أو لم تظهر.

### إصلاحات برمجية أُدخلت على الفرع
- تم تحديد سبب انهيار مؤكد في شاشة الإعدادات: lili8kHomeBackgroundImages() ترجع قائمة فارغة، بينما كانت الشاشة تستعمل coerceIn(0, lastIndex)؛ وبهذا تصبح حدود النطاق 0 إلى -1 وتفشل الشاشة عند إنشائها. عُدلت عمليات ضبط الفهرس الثلاث، بما فيها مسارات استعادة النسخة الاحتياطية، لتتعامل بأمان مع قائمة خلفيات فارغة.
- أضيف fallback مرئي لشعارات المنصات عند فشل تحميل شعار الشبكة، مع إبقاء التصميم شعارياً ومن دون بطاقات كبيرة.
- أضيف تحميل تلقائي لنتائج بداية عند فتح أقسام الثقافة والكوكب والكتب والموسيقى والأخبار والأطفال، بدلاً من عرض شاشة فارغة تنتظر إدخال بحث.
- أضيف مدخل PLANÈTE إلى قائمة الأقسام، مربوط ببحث المعرفة عن الأرض والفضاء والطبيعة.

### ما يزال يحتاج اختباراً وإكمالاً
- إعادة تثبيت APK على الجهاز وفتح الإعدادات فعلياً، ثم تجربة كل تبويب، وتأكيد أن التطبيق لا يغلق.
- التحقق من ظهور شعارات Netflix وPrime Video وDisney+ وبقية المنصات على الهاتف وAndroid TV، بما في ذلك حالة فشل تحميل الصور.
- اختبار مصادر الكتب والموسيقى والأخبار وVikidia والبحث عن الكوكب على شبكة فعلية؛ نتائج الفهارس والروابط لا تعني أن المحتوى الصوتي/المرئي قابل للتشغيل داخل التطبيق.
- إعادة تصميم/استكمال تدفق الألعاب التعليمية والأطفال بناءً على تجربة لعب واضحة، مع أسئلة ومراحل وتغذية راجعة وحفظ التقدم والتنقل بالريموت. لا تعتبر ميزة الألعاب مكتملة لمجرد وجود شاشات أو بيانات أسئلة.
- فحص محتوى السلاسل والأفلام وربط كل عنصر بمصدر قابل للتشغيل فعلياً أو توضيح أنه بيانات وصفية فقط.
- لا يُنشر Update 011 حتى ينجح البناء النهائي وتجربة الجهاز الفعلية لكل هذه النقاط.


## تصحيح الواجهة بعد تجربة المستخدم — 12 ديسمبر 2026

- أزيلت اختصارات الصفحة الرئيسية التي كانت تكرر نفس الوجهة: لم تعد هناك أزرار منفصلة لـ Live TV وTV Direct أو Cinema بجانب Films، ولا اختصار Reprise الذي كان يفتح Films.
- أصبحت اختصارات الصف الأول الرئيسية: Live TV وFilms وSeries وKids وSport وEspace Islamique؛ أما Replay فيبقى ضمن القائمة الثانوية كخدمة مستقلة.
- أزيلت من القائمة الثانوية مداخل Chaînes ouvertes وCinéma وFamille التي كانت تكرر خدمات Live/Films/Kids.
- كُبّرت أيقونات وعناوين التنقل لتكون مقروءة من مسافة التلفزيون، وفُصلت الساعة وحالة Wi-Fi عن صف التنقل.
- تم تحديد سبب اختفاء الشعارات: روابط Simple Icons تُرجع SVG، لكن ImageLoader المخصص الذي يحتوي SvgDecoder لم يكن يُمرر إلى شريط المنصات. أصبح ImageLoader يمرر فعلياً إلى AsyncImage، مع الإبقاء على fallback عند فشل التحميل.
- تم ملء كتالوج الخلفيات السينمائية بصور مستقلة عن اشتراك IPTV، وإضافته إلى قائمة خلفيات الشاشة الرئيسية والإعدادات؛ وبذلك لا تبقى الخلفية مجرد تدرج لوني عندما لا توجد اشتراكات.
- حُذفت صفوف الصفحة الرئيسية التي كانت تعرض نفس قائمة الأفلام كاملة تحت أسماء مختلفة مثل Trending وNew Movies وGlobal Hit، وأزيل تكرار صف Drama.
- تمت إضافة حماية إضافية عند قراءة الاشتراكات وتشخيص البيانات المحلية في بداية شاشة الإعدادات.

### تحقق مطلوب قبل تسليم APK
- نجاح بناء واختبارات commit النهائي بعد كل التغييرات أعلاه.
- اختبار الضغط على الإعدادات على الجهاز نفسه؛ لا يمكن الجزم بأن الانهيار انتهى دون تشغيل التطبيق على جهاز المستخدم أو الحصول على سجل الانهيار.
- التحقق بصرياً من تحميل خلفيات Unsplash وشعارات SVG (ومنها Disney+) على Android TV، ومن وضوح الخطوط والساعة من مسافة المشاهدة.
- لا تزال الألعاب والأقسام التعليمية ومحتوى Series وغيرها بحاجة إلى اختبار وظيفي ومحتوى حقيقي؛ لا تعتبر مكتملة بهذه التعديلات الشكلية.


## Continuation — 12 décembre 2026

- Le quiz de l'espace Culture & Loisirs passe de 10 à 40 questions de culture générale, avec quatre choix et une explication après validation.
- Cette amélioration ne signifie pas que l'ensemble des modules Enfants/Éducation ou les autres jeux sont terminés.
- Contrôles encore ouverts avant clôture : tester l'ouverture de chaque onglet Culture/Livres/Musique/Actualités/Planète/Enfants sur réseau réel ; confirmer que les résultats ouvrent des sources pertinentes ; tester le quiz complet au tactile et à la télécommande.
- Les autres points non validés restent ouverts : stabilité des paramètres sur appareil, navigation et logos des plateformes, lecture IPTV réelle, saisons/épisodes, contrôle parental sur tous les parcours, Sports, Centre islamique, sauvegarde/restauration et mise à jour intégrée.
- Le commit de cette extension doit passer la CI complète avant d'être considéré comme livrable. Aucun test physique sur Android TV n'est revendiqué ici.


## Corrections structurelles — 12 décembre 2026

- La page d'accueil ne mélange plus les fonds d'écran avec les logos IPTV et les visuels d'épisodes : le carrousel d'arrière-plan utilise uniquement la liste dédiée des fonds d'écran.
- Le grand panneau de remplacement « VOTRE CINÉMA » a été retiré lorsqu'aucun film n'est disponible.
- Les rangées de la page d'accueil sont désormais déclarées indépendamment de la présence de résultats : Sélection de films, Football Live, Western, Animal, Hollywood, Trending, New Series, Bubble Cartoon, New Movie, Anime, Drama, Global Hit, Africa en séance, Action Movie et Kids.
- Une rangée sans résultats affiche un message explicite au lieu de disparaître silencieusement. Cela restaure la structure, mais ne crée pas de films/séries dans un abonnement qui n'en fournit pas.
- Le test du quiz attend maintenant 40 questions, conformément au contenu.
- Limite connue : la bibliothèque de fonds d'écran contient encore seulement quatre URL cinématographiques. La demande de 70–100 images 4K locales/vérifiées, le choix de rotation 30/60 secondes et les bibliothèques séparées pour Réglages/Films/Séries restent à implémenter et vérifier. Aucune prétention de 4K ou de 100 images n'est faite.


## Audit final de navigation TV — 12 décembre 2026

### Défauts confirmés dans le code
- Le paramètre `platforms` était transmis à `HomeMovieFeed`, mais n'était jamais rendu : la rangée de raccourcis plateformes était donc absente malgré les données et les callbacks présents.
- Les éléments de la navigation principale avaient un indicateur de focus partiel, mais les autres contrôles de l'accueil et les onglets Réglages n'avaient pas de repère visuel de télécommande suffisamment distinct.
- Le navigateur de chaînes interceptait les flèches haut/bas et Entrée au niveau de toute la colonne. Cela empêchait la navigation de focus native vers les filtres, le retour et les autres contrôles ; le surlignage bleu simulé ne représentait pas le vrai focus Android.
- Les fonds d'écran du dépôt ne sont pas des fichiers image locaux ; la bibliothèque d'accueil contient toujours quatre URL distantes.

### Corrections appliquées sur `update-011-complete`
- La rangée **MES PLATEFORMES** est maintenant réellement rendue sous le héros, en raccourcis compacts logo-only ; elle utilise les marques officielles via le chargeur SVG et conserve un glyphe de secours si l'image échoue. La sélection ouvre le filtre de catalogue de la plateforme dans les abonnements de l'utilisateur, sans prétendre connecter un compte tiers.
- Le focus de télécommande est maintenant signalé par un anneau doré épais et un fond doré doux sur les éléments principaux : navigation supérieure, menu des rubriques, réglages, raccourcis plateformes, bouton héros, en-têtes et éléments des rangées d'accueil.
- Les onglets Réglages affichent un anneau doré distinct quand ils reçoivent le focus ; l'onglet actif garde en plus son état de sélection.
- Le navigateur ne bloque plus globalement les flèches directionnelles et Entrée. Il laisse Android Compose déplacer le focus entre retour, filtres, champs et éléments de catalogue ; chaque ligne de contenu affiche son propre anneau doré lorsqu'elle reçoit réellement le focus.
- Le premier élément de navigation de l'accueil reçoit le focus initial à l'ouverture.

### Limites et contrôles encore ouverts
- Le focus doré est implémenté dans le code, mais son rendu et les déplacements entre toutes les zones doivent encore être testés avec une vraie télécommande Android TV/box.
- Les autres boutons internes aux écrans (lecteur, formulaires, jeux, Centre islamique et fenêtres de dialogue) n'ont pas tous encore un style de focus doré unifié ; ils restent à vérifier et harmoniser avant clôture.
- La bibliothèque demandée de 70–100 fonds 4K locaux/vérifiés, le choix 30/60 secondes et les bibliothèques séparées pour Accueil/Réglages/Films/Séries ne sont pas réalisés.
- Les contenus « Nouveau », « Trending » et genres sont limités aux libellés réellement fournis par les playlists ; sans métadonnées fiables, les rangées restent vides avec un message explicite.
- Les contrôles de compilation, tests, APK signé, installation et lecture réelle sur appareil doivent réussir sur le dernier commit avant livraison. Aucun test physique Android TV n'est revendiqué.


## Palette et états de télécommande — harmonisation transversale

### Palette partagée
- Violet clair : `#DCCBFF`
- Jaune clair : `#FFF0B8`
- Rose clair : `#FFD1E5`
- Vert clair : `#CFF5D6`
- Or : `#FFD36A`

### États interactifs
- Repos : les couleurs pastel et la couleur propre à la rubrique restent visibles.
- Focus avant OK : le contrôle réellement atteint par le D-pad reçoit un voile vert clair et un contour or de 3 dp ; le focus est observable avant activation.
- Appui OK/Centre : le contrôle focalisé passe momentanément au jaune-or clair ; l'événement n'est pas consommé, donc le bouton conserve son activation normale.
- Après activation : les états actifs/sélectionnés existants des onglets, filtres, catégories et écrans restent responsables de la couleur persistante. Les actions ponctuelles ne sont pas artificiellement marquées comme sélection permanente.

### Couverture de code
Le modificateur partagé `tvRemoteFocus` a été appliqué aux cibles cliquables et aux boutons Material des écrans Accueil, navigation IPTV, Réglages, Cinéma IA, Documentaires, Culture/Quiz, Jeux, Centre islamique, Recherche, Sport et Découverte. Les formes circulaires existantes gardent leur forme lorsque leur cible utilise déjà un cercle.


## Navigation, section palettes et bouton Retour — harmonisation générale

### Couleurs par rubrique
Le modificateur commun `tvRemoteFocus(section)` applique trois tons coordonnés par rubrique :
- Accent discret visible au repos sur les contrôles.
- Fond pastel propre à la rubrique dès que le focus D-pad arrive, avant toute validation.
- Ton de confirmation distinct qui reste visible après OK tant que le focus reste sur le contrôle.
- Le contour de focus reste doré et commun à toute l'application.

Les palettes sont différenciées pour Accueil, Live TV, Films, Séries, Kids, Sport, Replay, Réglages, Islam, Culture, Planète, Livres, Musique, Actualités, Jeux, Recherche, AI Cinema, Documentaires et World. Les écrans IPTV et Culture suivent aussi la sous-rubrique actuellement sélectionnée.

### Bouton Retour et pile de navigation
- Les libellés de retour utilisent une flèche `←`, pas une croix X.
- Le bouton et la touche Retour ramènent à l'écran immédiatement précédent.
- Les sous-écrans Sport (chaînes et documentaires) reviennent au Centre Sportif, puis à l'écran précédent.
- Dans le navigateur IPTV, Retour ferme d'abord le lecteur plein écran ou remonte du bouquet à la liste parente ; ensuite il revient à l'écran précédent.
- Si aucune page précédente n'existe, la navigation reste/revient à HOME.
- Le Retour ordinaire ne ferme plus l'application et ne déclenche plus de dialogue de sortie.

### Tests ajoutés
`AppNavigationTest` vérifie l'empilement des écrans, l'absence de doublon de destination, le retour à l'écran parent et le fallback HOME.
