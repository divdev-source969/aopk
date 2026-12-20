package app.aopk

/** One language: letter rows plus a frequency-ordered word list for swipe typing (space separated, accents allowed). */
data class Lang(val name: String, val rows: List<String>, val words: String = "")

val LANGS = listOf(
    Lang("English", listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"), EN_WORDS),
    Lang("Français", listOf("azertyuiop", "qsdfghjklm", "wxcvbn"), FR_WORDS),
    Lang("Deutsch", listOf("qwertzuiop", "asdfghjkl", "yxcvbnm")),
    Lang("Español", listOf("qwertyuiop", "asdfghjklñ", "zxcvbnm")),
)

// Small built-in lists, most common first. Swipe typing ranks by position in this list.
// Add more words here any time; accents are matched against plain letters.
private const val EN_WORDS =
    "the of and to a in is it you that he was for on are with as i his they be at one have this from " +
    "or had by hot word but what some we can out other were all there when up use your how said an each " +
    "she which do their time if will way about many then them write would like so these her long make " +
    "thing see him two has look more day could go come did number sound no most people my over know water " +
    "than call first who may down side been now find any new work part take get place made live where " +
    "after back little only round man year came show every good me give our under name very through just " +
    "form great think say help low line turn cause much mean before move right boy old too same tell does " +
    "set three want air well also play small end put home read hand port large spell add even land here " +
    "must big high such follow act why ask men change went light kind off need house picture try us again " +
    "animal point mother world near build self earth father head stand own page should country found " +
    "answer school grow study still learn plant cover food sun four thought let keep eye never last door " +
    "between city tree cross since hard start might story saw far sea draw left late run while close night " +
    "real life few north open seem together next white children begin got walk example ease paper group " +
    "always music those both mark often letter until mile river car feet care second book carry took " +
    "science eat room friend began idea fish mountain stop once base hear horse cut sure watch color face " +
    "wood main enough plain girl usual young ready above ever red list though feel talk bird soon body dog " +
    "family leave song door black short class wind question happen complete ship area half rock order " +
    "fire south problem piece told knew pass top whole king space heard best hour better true during " +
    "hundred five remember step early hold west ground interest reach fast sing listen six table travel " +
    "morning ten simple toward war lay against pattern slow center love person money serve appear road " +
    "map rain rule pull cold notice voice unit power town fine certain fly fall lead cry dark machine note " +
    "wait plan figure star box field rest correct able done beauty drive stood contain front teach week " +
    "final gave green quick develop ocean warm free minute strong special mind behind clear tail produce " +
    "fact street inch course stay wheel full force blue object decide surface deep moon island foot system " +
    "busy test record boat common gold possible plane dry wonder laugh thousand ago ran check game shape " +
    "miss brought heat snow bring yes distant fill east paint language among hello thanks okay hi " +
    "sorry please great nice dinner lunch tomorrow today tonight later after again home work love"

private const val FR_WORDS =
    "de la le et les des en un une je il elle nous vous ils est que qui dans pour pas sur avec ce cette " +
    "mais ou donc ni car bonjour merci oui non très bien aussi fait comme faire avoir être tout tous plus " +
    "moins après avant jour temps maison homme femme enfant chose vie monde pays ville bonne bon petit " +
    "grand peut voir savoir dire venir aller prendre donner mettre quand alors ici salut ça déjà où " +
    "également encore toujours jamais rien personne quelque beaucoup peu trop assez demain " +
    "soir matin midi désolé s il vous plait voilà ensemble maintenant pendant entre sans sous chez"
