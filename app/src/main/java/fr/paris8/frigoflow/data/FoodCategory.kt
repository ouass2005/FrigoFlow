package fr.paris8.frigoflow.data

enum class FoodCategory {
    PRODUCE,
    DAIRY,
    EGGS,
    MEAT,
    SEAFOOD,
    CHARCUTERIE,
    BAKERY,
    STAPLES,
    SAVOURY_GROCERY,
    SWEET_GROCERY,
    READY_MEALS,
    PLANT_ALTERNATIVES,
    DRINKS,
    FROZEN,
    OTHER,
}

// Specific families come before broad ancestors: a soup is not filed as raw vegetables.
private val categoryRules =
    listOf(
        FoodCategory.FROZEN to
            setOf("en:frozen-foods", "en:frozen-desserts", "en:ice-creams-and-sorbets"),
        FoodCategory.PLANT_ALTERNATIVES to
            setOf(
                "en:plant-based-milk-alternatives",
                "en:meat-alternatives",
                "en:plant-based-yogurts",
                "en:cheese-alternatives",
                "en:tofu",
                "en:tempehs",
                "en:seitan",
            ),
        FoodCategory.READY_MEALS to
            setOf(
                "en:meals",
                "en:prepared-meals",
                "en:prepared-salads",
                "en:soups",
                "en:pizzas",
                "en:sandwiches",
            ),
        FoodCategory.BAKERY to
            setOf("en:breads", "en:viennoiseries", "en:pastries", "en:croissants"),
        FoodCategory.SWEET_GROCERY to
            setOf(
                "en:sweet-spreads",
                "en:chocolate-spreads",
                "en:sweet-snacks",
                "en:chocolates",
                "en:biscuits",
                "en:confectioneries",
                "en:jams",
                "en:honeys",
                "en:breakfast-cereals",
            ),
        FoodCategory.DAIRY to
            setOf("en:dairies", "en:milks", "en:cheeses", "en:yogurts", "en:butters", "en:creams"),
        FoodCategory.EGGS to setOf("en:eggs", "en:chicken-eggs"),
        FoodCategory.CHARCUTERIE to setOf("en:charcuteries", "en:hams", "en:sausages", "en:bacons"),
        FoodCategory.SEAFOOD to
            setOf("en:seafood", "en:fishes", "en:fish", "en:crustaceans", "en:shellfish"),
        FoodCategory.MEAT to setOf("en:meats", "en:poultries", "en:beef", "en:pork", "en:chickens"),
        FoodCategory.DRINKS to
            setOf("en:beverages", "en:fruit-juices", "en:waters", "en:teas", "en:coffees"),
        FoodCategory.STAPLES to
            setOf(
                "en:pastas",
                "en:rices",
                "en:cereals",
                "en:flours",
                "en:legumes",
                "en:cereal-grains",
            ),
        FoodCategory.SAVOURY_GROCERY to
            setOf(
                "en:sauces",
                "en:condiments",
                "en:salty-snacks",
                "en:vegetable-oils",
                "en:vinegars",
                "en:spices",
                "en:canned-foods",
            ),
        FoodCategory.PRODUCE to
            setOf(
                "en:fruits",
                "en:vegetables",
                "en:fruits-and-vegetables",
                "en:nuts",
                "en:mushrooms",
            ),
    )

fun suggestFoodCategory(tags: List<String>?): FoodCategory? {
    val known = tags.orEmpty().toSet()
    return categoryRules.firstOrNull { (_, matches) -> matches.any { it in known } }?.first
}
