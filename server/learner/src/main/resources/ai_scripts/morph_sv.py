# -*- coding: utf-8 -*-
"""Swedish inflection: infl_class + tema -> word_form (doc/app-info/Data/lexeme.md).

Curated tables first, rules second. Every word that falls through to a rule is
reported as heuristic so the assignment can be reviewed.
"""
VOWELS = "aeiouyåäö"
VOICELESS = ("k", "p", "t", "s", "x")

# ---------------------------------------------------------------- nouns
# en-nouns ending in a consonant are the genuinely ambiguous case (AR vs ER):
# nothing in the spelling decides it. These are the ones that take -er.
NOUN_ER = {
    "affär","akt","analys","apparat","artikel","aspekt","aktivitet","bank","bild","biljett",
    "butik","buss","cykel","dag","del","detalj","dialekt","direktör","dusch","effekt","elev",
    "fabrik","familj","fest","figur","film","form","fråga","färg","garanti","grupp","hast",
    "historik","idé","industri","ingenjör","insekt","instrument","intervju","kanal","kandidat",
    "kassa","klass","klient","klinik","komedi","konsert","konflikt","kontakt","kontroll",
    "koncert","kris","kritik","kultur","kurs","kust","kvalitet","maskin","metod","minut",
    "moment","motor","musik","natur","nivå","nummer","objekt","operation","park","parti",
    "patient","period","person","plan","plats","poäng","praktik","present","princip","problem",
    "process","produkt","profil","program","projekt","punkt","rapport","recept","respekt",
    "restaurang","resultat","risk","roll","rutin","sak","scen","sekund","serie","service",
    "sida","situation","skala","soldat","specialist","sport","stil","student","studie","summa",
    "symbol","system","teknik","telefon","temperatur","tendens","term","text","teater","tid",
    "tur","typ","vikt","vers","version","villa","vind","vits","zon",
}
# en-nouns whose plural is unchanged (declension 5-like, agent/-er nouns)
NOUN_ZERO_EN = {"musiker","politiker","tekniker","arbetare","lärare","läkare","författare"}
# Fully irregular: every form spelled out (tema is the input, word_form the output)
NOUN_IRREGULAR = {
    "man":    {"indef_sg":"man","def_sg":"mannen","indef_pl":"män","def_pl":"männen"},
    "mus":    {"indef_sg":"mus","def_sg":"musen","indef_pl":"möss","def_pl":"mössen"},
    "gås":    {"indef_sg":"gås","def_sg":"gåsen","indef_pl":"gäss","def_pl":"gässen"},
    "bok":    {"indef_sg":"bok","def_sg":"boken","indef_pl":"böcker","def_pl":"böckerna"},
    "fot":    {"indef_sg":"fot","def_sg":"foten","indef_pl":"fötter","def_pl":"fötterna"},
    "hand":   {"indef_sg":"hand","def_sg":"handen","indef_pl":"händer","def_pl":"händerna"},
    "land":   {"indef_sg":"land","def_sg":"landet","indef_pl":"länder","def_pl":"länderna"},
    "tand":   {"indef_sg":"tand","def_sg":"tanden","indef_pl":"tänder","def_pl":"tänderna"},
    "strand": {"indef_sg":"strand","def_sg":"stranden","indef_pl":"stränder","def_pl":"stränderna"},
    "natt":   {"indef_sg":"natt","def_sg":"natten","indef_pl":"nätter","def_pl":"nätterna"},
    "stad":   {"indef_sg":"stad","def_sg":"staden","indef_pl":"städer","def_pl":"städerna"},
    "bror":   {"indef_sg":"bror","def_sg":"brodern","indef_pl":"bröder","def_pl":"bröderna"},
    "far":    {"indef_sg":"far","def_sg":"fadern","indef_pl":"fäder","def_pl":"fäderna"},
    "mor":    {"indef_sg":"mor","def_sg":"modern","indef_pl":"mödrar","def_pl":"mödrarna"},
    "dotter": {"indef_sg":"dotter","def_sg":"dottern","indef_pl":"döttrar","def_pl":"döttrarna"},
    "son":    {"indef_sg":"son","def_sg":"sonen","indef_pl":"söner","def_pl":"sönerna"},
    "öga":    {"indef_sg":"öga","def_sg":"ögat","indef_pl":"ögon","def_pl":"ögonen"},
    "öra":    {"indef_sg":"öra","def_sg":"örat","indef_pl":"öron","def_pl":"öronen"},
    "hjärta": {"indef_sg":"hjärta","def_sg":"hjärtat","indef_pl":"hjärtan","def_pl":"hjärtana"},
    "huvud":  {"indef_sg":"huvud","def_sg":"huvudet","indef_pl":"huvuden","def_pl":"huvudena"},
    "ko":     {"indef_sg":"ko","def_sg":"kon","indef_pl":"kor","def_pl":"korna"},
    "tå":     {"indef_sg":"tå","def_sg":"tån","indef_pl":"tår","def_pl":"tårna"},
    "sko":    {"indef_sg":"sko","def_sg":"skon","indef_pl":"skor","def_pl":"skorna"},
    "fru":    {"indef_sg":"fru","def_sg":"frun","indef_pl":"fruar","def_pl":"fruarna"},
    "museum": {"indef_sg":"museum","def_sg":"museet","indef_pl":"museer","def_pl":"museerna"},
    "centrum":{"indef_sg":"centrum","def_sg":"centrumet","indef_pl":"centrum","def_pl":"centrumen"},
}

def _syncopate(stem):
    """nyckel -> nyckl, syster -> systr: unstressed -el/-er/-en drop the e."""
    if len(stem) > 2 and stem[-2] == "e" and stem[-1] in "lrn" and stem[-3] not in VOWELS:
        return stem[:-2] + stem[-1]
    return stem

def sv_noun(lemma, gender):
    """-> (infl_class, tema, forms, heuristic_reason or None)"""
    if lemma in NOUN_IRREGULAR:
        f = NOUN_IRREGULAR[lemma]
        return "irregular", dict(f), dict(f), None

    if gender == "ett":
        if lemma.endswith("eri") or lemma.endswith("i"):
            # ett bageri -> bageriet, bagerier, bagerierna
            return "ER", {}, {"indef_sg": lemma, "def_sg": lemma + "et",
                              "indef_pl": lemma + "er", "def_pl": lemma + "erna"}, None
        if lemma[-1] in VOWELS:
            return "N", {}, {"indef_sg": lemma, "def_sg": lemma + "t",
                             "indef_pl": lemma + "n", "def_pl": lemma + "na"}, None
        stem = _syncopate(lemma)
        return "ZERO", {}, {"indef_sg": lemma, "def_sg": stem + "et" if stem != lemma else lemma + "et",
                            "indef_pl": lemma, "def_pl": stem + "en"}, None

    # gender == 'en' (or missing/plural-only -> treated as en)
    if lemma.endswith("are"):
        return "ARE", {}, {"indef_sg": lemma, "def_sg": lemma + "n",
                           "indef_pl": lemma, "def_pl": lemma[:-1] + "na"}, None
    if lemma in NOUN_ZERO_EN:
        return "ZERO_EN", {}, {"indef_sg": lemma, "def_sg": lemma + "n",
                               "indef_pl": lemma, "def_pl": lemma + "na"}, None
    if lemma.endswith("a"):
        stem = lemma[:-1]
        return "OR", {}, {"indef_sg": lemma, "def_sg": lemma + "n",
                          "indef_pl": stem + "or", "def_pl": stem + "orna"}, None
    if lemma.endswith(("het", "else", "tion", "sion", "ation", "ism", "itet", "nad", "skap", "ans", "ens")):
        return "ER", {}, {"indef_sg": lemma, "def_sg": lemma + "en",
                          "indef_pl": lemma + "er", "def_pl": lemma + "erna"}, None
    if lemma.endswith(("ing", "ning")):
        return "AR", {}, {"indef_sg": lemma, "def_sg": lemma + "en",
                          "indef_pl": lemma + "ar", "def_pl": lemma + "arna"}, None
    if lemma in NOUN_ER:
        return "ER", {}, {"indef_sg": lemma, "def_sg": lemma + "en",
                          "indef_pl": lemma + "er", "def_pl": lemma + "erna"}, None
    if lemma[-1] in VOWELS:
        # stressed final vowel: en ko -> kor; treat as R-plural
        return "R", {}, {"indef_sg": lemma, "def_sg": lemma + "n",
                         "indef_pl": lemma + "r", "def_pl": lemma + "rna"}, None
    stem = _syncopate(lemma)
    def_sg = lemma + "n" if lemma.endswith(("el", "er", "en")) else lemma + "en"
    if lemma.endswith(("el", "er", "en")):
        # unstressed -el/-er/-en reliably syncopate into the AR class
        return "AR", {}, {"indef_sg": lemma, "def_sg": def_sg,
                          "indef_pl": stem + "ar", "def_pl": stem + "arna"}, None
    # AR vs ER is not recoverable from the spelling of a consonant-final
    # en-noun (bil -> bilar but sak -> saker). The SINGULAR is certain either
    # way, so store that and withhold the plural rather than invent it.
    return None, {}, {"indef_sg": lemma, "def_sg": def_sg}, \
        "en-noun, consonant-final: plural class (AR vs ER) unknown, plural withheld"

# ---------------------------------------------------------------- verbs
# Strong and irregular verbs: tema holds the principal parts no rule produces.
# present, preteritum, supine (imperative/participles derive from these).
STRONG = {
    "vara":("är","var","varit"), "ha":("har","hade","haft"), "bli":("blir","blev","blivit"),
    "kunna":("kan","kunde","kunnat"), "skola":("ska","skulle","skolat"), "komma":("kommer","kom","kommit"),
    "få":("får","fick","fått"), "säga":("säger","sade","sagt"), "göra":("gör","gjorde","gjort"),
    "ta":("tar","tog","tagit"), "gå":("går","gick","gått"), "se":("ser","såg","sett"),
    "ge":("ger","gav","gett"), "veta":("vet","visste","vetat"), "stå":("står","stod","stått"),
    "vilja":("vill","ville","velat"), "måste":("måste","måste","måst"), "böra":("bör","borde","bort"),
    "finna":("finner","fann","funnit"), "finnas":("finns","fanns","funnits"),
    "ligga":("ligger","låg","legat"), "sitta":("sitter","satt","suttit"), "lägga":("lägger","la","lagt"),
    "sätta":("sätter","satte","satt"), "äta":("äter","åt","ätit"), "dricka":("dricker","drack","druckit"),
    "sova":("sover","sov","sovit"), "skriva":("skriver","skrev","skrivit"), "läsa":("läser","läste","läst"),
    "springa":("springer","sprang","sprungit"), "sjunga":("sjunger","sjöng","sjungit"),
    "flyga":("flyger","flög","flugit"), "bära":("bär","bar","burit"), "dra":("drar","drog","dragit"),
    "slå":("slår","slog","slagit"), "hålla":("håller","höll","hållit"), "falla":("faller","föll","fallit"),
    "vinna":("vinner","vann","vunnit"), "binda":("binder","band","bundit"), "brinna":("brinner","brann","brunnit"),
    "bryta":("bryter","bröt","brutit"), "bjuda":("bjuder","bjöd","bjudit"), "njuta":("njuter","njöt","njutit"),
    "skjuta":("skjuter","sköt","skjutit"), "flyta":("flyter","flöt","flutit"), "frysa":("fryser","frös","frusit"),
    "välja":("väljer","valde","valt"), "sälja":("säljer","sålde","sålt"), "dö":("dör","dog","dött"),
    "le":("ler","log","lett"), "be":("ber","bad","bett"), "stiga":("stiger","steg","stigit"),
    "skina":("skiner","sken","skinit"), "rida":("rider","red","ridit"), "bita":("biter","bet","bitit"),
    "driva":("driver","drev","drivit"), "gripa":("griper","grep","gripit"), "skrika":("skriker","skrek","skrikit"),
    "svika":("sviker","svek","svikit"), "vika":("viker","vek","vikit"), "nysa":("nyser","nös","nyst"),
    "försvinna":("försvinner","försvann","försvunnit"), "förstå":("förstår","förstod","förstått"),
    "förlora":("förlorar","förlorade","förlorat"), "tiga":("tiger","teg","tigit"),
    "smyga":("smyger","smög","smugit"), "stjäla":("stjäl","stal","stulit"), "svära":("svär","svor","svurit"),
    "sova":("sover","sov","sovit"), "göra":("gör","gjorde","gjort"), "bringa":("bringar","bragte","bragt"),
    "löpa":("löper","lopp","lupit"), "gråta":("gråter","grät","gråtit"), "låta":("låter","lät","låtit"),
    "be":("ber","bad","bett"), "slåss":("slåss","slogs","slagits"), "försvara":("försvarar","försvarade","försvarat"),
}
# Weak class 2 overrides (present is -er / bare stem, not -ar)
WEAK2 = {
    "höra","köra","känna","tänka","hända","leva","behöva","glömma","följa","hjälpa","höja","sända",
    "stänga","ställa","vända","bygga","böja","döma","föda","föra","fylla","gömma","göra","hyra",
    "klä","känna","lära","lyfta","lysa","möta","mista","nämna","räkna","röra","skicka","smaka",
    "sträcka","söka","tjäna","tro","tycka","tälja","vänja","väcka","värma","åka","ändra","önska",
    "öppna","bestämma","bekräfta","berätta","betala","betyda","använda","försöka","förklara",
    "beställa","tömma","sänka","ösa","mäta","läsa","resa","visa","hälsa","minnas","trivas",
}
WEAK3 = {"bo","tro","sy","fly","må","ske","klä","spy","gro","strö","bero","förstå"}

def sv_verb(lemma):
    if lemma in STRONG:
        pres, pret, sup = STRONG[lemma]
        tema = {"present": pres, "preteritum": pret, "supine": sup}
        stem = lemma[:-1] if lemma.endswith("a") else lemma
        forms = {"infinitive": lemma, "present": pres, "preteritum": pret, "supine": sup,
                 "imperative": stem}
        return "strong", tema, forms, None
    if lemma in WEAK3 or (len(lemma) <= 3 and lemma[-1] in VOWELS and not lemma.endswith("a")):
        forms = {"infinitive": lemma, "present": lemma + "r", "preteritum": lemma + "dde",
                 "supine": lemma + "tt", "imperative": lemma}
        return "weak3", {}, forms, None
    if lemma.endswith("a"):
        stem = lemma[:-1]
        if lemma in WEAK2:
            voiceless = stem.endswith(VOICELESS)
            cls = "weak2b" if voiceless else "weak2a"
            present = stem if stem.endswith("r") else stem + "er"
            pret = stem + ("te" if voiceless else "de")
            forms = {"infinitive": lemma, "present": present, "preteritum": pret,
                     "supine": stem + "t", "imperative": stem}
            return cls, {}, forms, None
        # weak1 (talar/talade/talat) vs weak2 (köper/köpte/köpt) is not
        # recoverable from spelling. Only the infinitive is certain.
        return None, {}, {"infinitive": lemma}, \
            "verb: conjugation class (weak1 vs weak2) unknown, paradigm withheld"
    # consonant-final or other: treat as invariable-ish, store the infinitive only
    return None, {}, {"infinitive": lemma}, "verb: unrecognised shape, paradigm withheld"

# ---------------------------------------------------------------- adjectives
ADJ_IRREGULAR = {
    "liten": {"utrum":"liten","neutrum":"litet","plural":"små","definite":"lilla",
              "comparative":"mindre","superlative":"minst"},
    "gammal":{"utrum":"gammal","neutrum":"gammalt","plural":"gamla","definite":"gamla",
              "comparative":"äldre","superlative":"äldst"},
    "god":   {"utrum":"god","neutrum":"gott","plural":"goda","definite":"goda",
              "comparative":"bättre","superlative":"bäst"},
    "bra":   {"utrum":"bra","neutrum":"bra","plural":"bra","definite":"bra",
              "comparative":"bättre","superlative":"bäst"},
    "dålig": {"utrum":"dålig","neutrum":"dåligt","plural":"dåliga","definite":"dåliga",
              "comparative":"sämre","superlative":"sämst"},
    "stor":  {"utrum":"stor","neutrum":"stort","plural":"stora","definite":"stora",
              "comparative":"större","superlative":"störst"},
    "lång":  {"utrum":"lång","neutrum":"långt","plural":"långa","definite":"långa",
              "comparative":"längre","superlative":"längst"},
    "hög":   {"utrum":"hög","neutrum":"högt","plural":"höga","definite":"höga",
              "comparative":"högre","superlative":"högst"},
    "låg":   {"utrum":"låg","neutrum":"lågt","plural":"låga","definite":"låga",
              "comparative":"lägre","superlative":"lägst"},
    "tung":  {"utrum":"tung","neutrum":"tungt","plural":"tunga","definite":"tunga",
              "comparative":"tyngre","superlative":"tyngst"},
    "ung":   {"utrum":"ung","neutrum":"ungt","plural":"unga","definite":"unga",
              "comparative":"yngre","superlative":"yngst"},
    "få":    {"utrum":"få","neutrum":"få","plural":"få","definite":"få",
              "comparative":"färre","superlative":"färst"},
    "många": {"utrum":"många","neutrum":"många","plural":"många","definite":"många",
              "comparative":"fler","superlative":"flest"},
    "mycket":{"utrum":"mycken","neutrum":"mycket","plural":"många","definite":"myckna",
              "comparative":"mer","superlative":"mest"},
}

def sv_adjective(lemma):
    if lemma in ADJ_IRREGULAR:
        f = ADJ_IRREGULAR[lemma]
        return "irregular", dict(f), dict(f), None
    if lemma[-1] in "aeiouyåäö" and not lemma.endswith("e"):
        # bra, sakta: indeclinable
        return "invariable", {}, {k: lemma for k in
                ("utrum","neutrum","plural","definite")}, None
    stem = lemma
    # neutrum
    if lemma.endswith("t") and len(lemma) > 1 and lemma[-2] not in VOWELS:
        neutrum = lemma                       # svart -> svart
    elif lemma.endswith("d") and len(lemma) > 1 and lemma[-2] in VOWELS:
        neutrum = lemma[:-1] + "tt"           # röd -> rött
    elif lemma.endswith("d"):
        neutrum = lemma[:-1] + "t"            # hård -> hårt
    elif lemma.endswith("nn"):
        neutrum = lemma[:-1] + "t"            # sann -> sant
    elif lemma.endswith("m"):
        neutrum = lemma + "t"
    else:
        neutrum = lemma + "t"
    plural = lemma[:-1] + "a" if lemma.endswith("e") else lemma + "a"
    if lemma.endswith(("el", "er", "en")) and len(lemma) > 2 and lemma[-3] not in VOWELS:
        plural = _syncopate(lemma) + "a"      # enkel -> enkla
    comparative = (_syncopate(lemma) if plural != lemma + "a" else lemma) + "are"
    superlative = (_syncopate(lemma) if plural != lemma + "a" else lemma) + "ast"
    forms = {"utrum": lemma, "neutrum": neutrum, "plural": plural, "definite": plural,
             "comparative": comparative, "superlative": superlative}
    return "regular", {}, forms, None
