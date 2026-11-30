"""Hand-checked fixes for Expert- Job English ch.69 questions whose options were split over two lines.
Read from the extracted text + layout; (page, number) -> (options in A-D order, answer letter)."""
FIXES = {
    (1111, 4): (["These must be shut doors.", "Shut the doors you must.", "Shut must be these doors.", "These doors must be shut."], "d"),
    (1112, 12): (["Record of rules", "Procedures", "Problems", "Summary of rules"], "a"),
    (1112, 13): (["time record", "written record", "time frame", "written analysis"], "b"),
    (1114, 11): (["Yesterday, he has gone home.", "Yesterday, he did gone home.", "Yesterday, he had gone home.", "Yesterday, he went home."], "d"),
    (1115, 3): (["A stone that rolls gathers no moss.", "Though a stone rolls, it gathers no moss.", "A stone what rolls gathers no moss.", "since a stone is rolling, it gathers no moss."], "a"),
    (1116, 14): (["strong point", "A weak point", "A permanent solution", "A serious idea"], "b"),
    (1116, 19): (["eating all types of food", "eating only fruits", "eating only meat", "eating grass and plants only"], "a"),
    (1117, 3): (["better to had get", "had better to get", "had better got", "had better get"], "d"),
    (1117, 11): (["He refrained to take any drastic action.", "He refrained on taking any drastic action.", "He refrained in taking any drastic action.", "He refrained from taking any drastic action."], "d"),
    (1118, 12): (["Noun clause", "Adjective clause", "Adverbial clause", "Subordinate clause"], "c"),
    (1118, 19): (["A big speech", "Maiden speech", "An unimportant speech", "A verbose speech"], "d"),
    (1119, 25): (["He demanded me why had I beaten his dog.", "He asked me why I have had beaten his dog.", "He enquired me why I have had beaten his dog.", "He demanded of me why I had beaten his dog."], "d"),
    (1122, 1): (["tell someone that you are very angry with them.", "say exactly what you feel or think.", "return or to help somebody return to a normal situation", "give somebody mental peace."], "a"),
    (1123, 10): (["present participle", "adjective", "common noun", "gerund"], "d"),
    (1123, 11): (["The doctor found my pulse.", "The doctor took my pulse.", "The doctor examined my pulse.", "The doctor saw my pulse."], "b"),
    (1127, 10): (["A traitor is trusted.", "A traitor should not be trusted.", "Everybody hates a traitor.", "A traitor is not trusted by anybody."], "d"),
    (1127, 16): (["to be genuine", "to reflect", "to bend the knee", "to be flexible"], "c"),
    # trailing notes glued to option D in the text layer
    (1115, 8): (["A noun", "An adjective", "An adverb", "A verb"], "a"),
    (1116, 13): (["watch out for falling animals.", "make sure you take an umbrella.", "keep your pets inside.", "keep the windows open."], "b"),
    (1122, 12): (["easily irritated", "wise and willing to cooperate", "exceedingly conceited and arrogant", "know for sudden changes in attitude or behaviour"], "d"),
    (1127, 11): (["The girl burst out tears.", "The girl burst into tears.", "The girl burst with tears.", "The girl bursted out tears."], "b"),
    # question text missing/garbled in the text layer -> written from the page image
    (1121, 2): (["gerund", "verbal noun", "gerundial infinitive", "participle"], "d", "‘A lost opportunity never returns.’ Here ‘lost’ is a-"),
    (1125, 14): (["gerund", "participle", "verbal noun", "gerundial infinitive"], "b", "The word \"flying\" in the sentence \"Look at the flying bird\" is-"),
}
# Not imported (listed in content/REVIEW.md): book gives no correct option / two answers.
SKIP = {(1115, 7): "বইয়ে উত্তর 'নাই' — কোনো অপশন সঠিক নয় (সঠিক: By whom was the tree planted here?)",
        (1116, 16): "বইয়ে দুটি উত্তর (Ans: a/c) — প্রশ্নটি দ্ব্যর্থক"}

# Underlines are lost in text extraction; the underlined word/phrase (from the explanation or page image)
# is appended as "[দাগ দেওয়া: …]" so the question stays answerable in the app.
UNDERLINED = {
    (1111, 6): "disagreeable", (1111, 10): "periphery", (1112, 11): "exponentially", (1112, 12): "protocol",
    (1112, 13): "minutes", (1112, 19): "material", (1112, 20): "hereditary", (1116, 18): "with all sincerity",
    (1117, 4): "Reading", (1117, 7): "down", (1120, 9): "following", (1122, 2): "To win a prize", (1122, 5): "provided",
}
# Stray tag text glued to a question by the layout.
CLEAN = {(1117, 6): "The warning of the authority falls of deaf ears. Here “warning” is"}
