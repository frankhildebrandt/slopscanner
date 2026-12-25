package io.hildebrandt.slopscanner.document

private const val MIN_GOODS = 3
private const val MAX_WORDS = 4

/** What people often write on a shopping list, as in [TagTerms]. */
private val GOODS = splitTerms(
    "milch |brot |brötchen |butter |käse |wurst |schinken | eier | mehl | zucker | salz |nudeln | reis |joghurt | quark | sahne |" +
        "äpfel |bananen |tomaten |kartoffeln |zwiebeln |gurke |gurken |salat |möhren |karotten |paprika |zitronen | obst |gemüse |" +
        "hackfleisch |hähnchen | fisch | öl |olivenöl | kaffee | tee | wasser |mineralwasser |saft | bier | wein | müsli |" +
        "marmelade | honig |schokolade |toilettenpapier |klopapier |küchenrolle |spülmittel |waschmittel |zahnpasta |shampoo |" +
        " milk | bread | cheese | eggs | flour | sugar | salt | pasta | rice | yoghurt | yogurt | apples | bananas | tomatoes |" +
        " potatoes | onions | cucumber | lettuce | carrots | chicken | fish | coffee | tea | water | juice | beer | wine |" +
        " toilet paper | washing up liquid | toothpaste |" +
        " leche | pan | mantequilla | queso | jamón | huevos | harina | azúcar | sal | arroz | yogur | yogures | manzanas | plátanos |" +
        " tomates | patatas | cebollas | pepino | lechuga | zanahorias | pollo | pescado | aceite | café | agua | zumo | cerveza |" +
        " vino | papel higiénico | detergente ",
)

/** Most lines are short and name something to buy. With prices it would be a receipt or a menu. */
internal fun isShoppingList(lines: List<String>): Boolean {
    if (lines.any(::hasPrice)) return false
    val goods = lines.map(::termForm).count { line -> line.wordCount <= MAX_WORDS && GOODS.any { it in line } }
    return goods >= MIN_GOODS && goods * 2 > lines.size
}
