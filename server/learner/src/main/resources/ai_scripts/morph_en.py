# -*- coding: utf-8 -*-
"""English inflection. English is a FULL target language (word_form.md):
nouns sg/pl, verbs infinitive/present_3sg/preteritum/supine/present_participle,
adjectives base/comparative/superlative."""
VOWELS = "aeiou"

NOUN_IRREGULAR = {
    "child":"children","man":"men","woman":"women","person":"people","foot":"feet",
    "tooth":"teeth","mouse":"mice","goose":"geese","ox":"oxen","louse":"lice",
    "life":"lives","knife":"knives","wife":"wives","leaf":"leaves","half":"halves",
    "shelf":"shelves","loaf":"loaves","thief":"thieves","wolf":"wolves","self":"selves",
    "sheep":"sheep","fish":"fish","deer":"deer","series":"series","species":"species",
    "aircraft":"aircraft","means":"means","news":"news","money":"money","advice":"advice",
    "information":"information","furniture":"furniture","knowledge":"knowledge",
    "music":"music","water":"water","bread":"bread","rice":"rice","weather":"weather",
}
VERB_IRREGULAR = {
    # infinitive: (preteritum, supine/past participle)
    "be":("was","been"),"have":("had","had"),"do":("did","done"),"go":("went","gone"),
    "say":("said","said"),"get":("got","got"),"make":("made","made"),"know":("knew","known"),
    "think":("thought","thought"),"take":("took","taken"),"see":("saw","seen"),
    "come":("came","come"),"give":("gave","given"),"find":("found","found"),
    "tell":("told","told"),"become":("became","become"),"leave":("left","left"),
    "feel":("felt","felt"),"put":("put","put"),"bring":("brought","brought"),
    "begin":("began","begun"),"keep":("kept","kept"),"hold":("held","held"),
    "write":("wrote","written"),"stand":("stood","stood"),"hear":("heard","heard"),
    "let":("let","let"),"mean":("meant","meant"),"set":("set","set"),"meet":("met","met"),
    "run":("ran","run"),"pay":("paid","paid"),"sit":("sat","sat"),"speak":("spoke","spoken"),
    "lie":("lay","lain"),"lead":("led","led"),"read":("read","read"),"grow":("grew","grown"),
    "lose":("lost","lost"),"fall":("fell","fallen"),"send":("sent","sent"),
    "build":("built","built"),"understand":("understood","understood"),
    "draw":("drew","drawn"),"break":("broke","broken"),"spend":("spent","spent"),
    "cut":("cut","cut"),"rise":("rose","risen"),"drive":("drove","driven"),
    "buy":("bought","bought"),"wear":("wore","worn"),"choose":("chose","chosen"),
    "seek":("sought","sought"),"throw":("threw","thrown"),"catch":("caught","caught"),
    "deal":("dealt","dealt"),"win":("won","won"),"forget":("forgot","forgotten"),
    "eat":("ate","eaten"),"drink":("drank","drunk"),"sing":("sang","sung"),
    "swim":("swam","swum"),"fly":("flew","flown"),"sleep":("slept","slept"),
    "sell":("sold","sold"),"teach":("taught","taught"),"fight":("fought","fought"),
    "hide":("hid","hidden"),"ride":("rode","ridden"),"shine":("shone","shone"),
    "bite":("bit","bitten"),"wake":("woke","woken"),"steal":("stole","stolen"),
    "shoot":("shot","shot"),"freeze":("froze","frozen"),"hang":("hung","hung"),
    "sit":("sat","sat"),"shut":("shut","shut"),"hurt":("hurt","hurt"),"cost":("cost","cost"),
}
ADJ_IRREGULAR = {
    "good":("better","best"),"bad":("worse","worst"),"far":("further","furthest"),
    "little":("less","least"),"much":("more","most"),"many":("more","most"),
    "old":("older","oldest"),
}
PRONOUN_FORMS = {
    "I":{"subject":"I","object":"me"}, "you":{"subject":"you","object":"you"},
    "he":{"subject":"he","object":"him"}, "she":{"subject":"she","object":"her"},
    "it":{"subject":"it","object":"it"}, "we":{"subject":"we","object":"us"},
    "they":{"subject":"they","object":"them"},
}
# 'more/most' rather than -er/-est
PERIPHRASTIC_SUFFIX = ("ful","ous","ive","al","ic","ing","ed","able","ible","ent","ant","less")

def _plural(lemma):
    if lemma in NOUN_IRREGULAR:
        return NOUN_IRREGULAR[lemma]
    if lemma.endswith(("s","x","z","ch","sh")):
        return lemma + "es"
    if lemma.endswith("y") and len(lemma) > 1 and lemma[-2] not in VOWELS:
        return lemma[:-1] + "ies"
    if lemma.endswith("o") and len(lemma) > 1 and lemma[-2] not in VOWELS:
        return lemma + "es"
    return lemma + "s"

def _third(lemma):
    if lemma == "be": return "is"
    if lemma == "have": return "has"
    if lemma == "do": return "does"
    if lemma == "go": return "goes"
    if lemma.endswith(("s","x","z","ch","sh")): return lemma + "es"
    if lemma.endswith("y") and len(lemma) > 1 and lemma[-2] not in VOWELS:
        return lemma[:-1] + "ies"
    return lemma + "s"

def _ing(lemma):
    if lemma.endswith("ie"): return lemma[:-2] + "ying"
    if lemma.endswith("e") and not lemma.endswith(("ee","oe","ye")): return lemma[:-1] + "ing"
    if (len(lemma) >= 3 and lemma[-1] not in VOWELS and lemma[-2] in VOWELS
            and lemma[-3] not in VOWELS and lemma[-1] not in "wxy"):
        return lemma + lemma[-1] + "ing"
    return lemma + "ing"

def _ed(lemma):
    if lemma.endswith("e"): return lemma + "d"
    if lemma.endswith("y") and len(lemma) > 1 and lemma[-2] not in VOWELS:
        return lemma[:-1] + "ied"
    if (len(lemma) >= 3 and lemma[-1] not in VOWELS and lemma[-2] in VOWELS
            and lemma[-3] not in VOWELS and lemma[-1] not in "wxy"):
        return lemma + lemma[-1] + "ed"
    return lemma + "ed"

def en_noun(lemma):
    pl = _plural(lemma)
    forms = {"sg": lemma} if pl == lemma and lemma in NOUN_IRREGULAR and lemma in (
        "money","advice","information","furniture","knowledge","music","water","bread","rice","news","weather"
    ) else {"sg": lemma, "pl": pl}
    cls = "irregular" if lemma in NOUN_IRREGULAR else "regular"
    return cls, ({} if cls == "regular" else {"pl": pl}), forms

def en_verb(lemma):
    if " " in lemma:   # multiword gloss ("be able to"): only the citation is safe
        return None, {}, {"infinitive": lemma}
    if lemma in VERB_IRREGULAR:
        pret, sup = VERB_IRREGULAR[lemma]
        return "irregular", {"preteritum": pret, "supine": sup}, {
            "infinitive": lemma, "present_3sg": _third(lemma), "preteritum": pret,
            "supine": sup, "present_participle": _ing(lemma)}
    return "regular", {}, {"infinitive": lemma, "present_3sg": _third(lemma),
                           "preteritum": _ed(lemma), "supine": _ed(lemma),
                           "present_participle": _ing(lemma)}

def en_adjective(lemma):
    if " " in lemma:
        return None, {}, {"base": lemma}
    if lemma in ADJ_IRREGULAR:
        comp, sup = ADJ_IRREGULAR[lemma]
        return "irregular", {"comparative": comp, "superlative": sup}, {
            "base": lemma, "comparative": comp, "superlative": sup}
    syllables = sum(1 for i, c in enumerate(lemma) if c in VOWELS and (i == 0 or lemma[i-1] not in VOWELS))
    if syllables >= 3 or lemma.endswith(PERIPHRASTIC_SUFFIX):
        return "periphrastic", {}, {"base": lemma, "comparative": "more " + lemma,
                                    "superlative": "most " + lemma}
    if lemma.endswith("y") and len(lemma) > 1 and lemma[-2] not in VOWELS:
        stem = lemma[:-1] + "i"
    elif lemma.endswith("e"):
        stem = lemma[:-1]
    elif (len(lemma) >= 3 and lemma[-1] not in VOWELS and lemma[-2] in VOWELS
          and lemma[-3] not in VOWELS and lemma[-1] not in "wxy"):
        stem = lemma + lemma[-1]
    else:
        stem = lemma
    return "regular", {}, {"base": lemma, "comparative": stem + "er", "superlative": stem + "est"}

def en_forms(lemma, pos):
    """-> (infl_class, tema, forms)"""
    if pos == "noun":    return en_noun(lemma)
    if pos == "verb":    return en_verb(lemma)
    if pos == "adjective": return en_adjective(lemma)
    if pos == "pronoun":
        f = PRONOUN_FORMS.get(lemma)
        if f: return "irregular", dict(f), dict(f)
        return "invariable", {}, {"subject": lemma}
    return "invariable", {}, {"base": lemma}
