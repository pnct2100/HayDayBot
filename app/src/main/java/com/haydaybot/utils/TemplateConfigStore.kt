package com.haydaybot.utils

import android.content.Context
import java.io.File

object TemplateConfigStore {
    data class Category(
        val id: String,
        val title: String,
        val requiredTemplates: List<String>,
        val supportsSequence: Boolean = false,
    )

    val categories = listOf(
        Category(
            "crops", "Cây trồng",
            listOf(
                "inventory_full", "harvest_ready", "plot_empty",
                "seed_wheat", "seed_corn", "seed_soybean", "seed_sugarcane"
            )
        ),
        Category(
            "animals", "Vật nuôi",
            listOf("collect_ready", "collect_btn", "silo_empty", "feed_bubble", "feed_btn")
        ),
        Category(
            "factory", "Nhà máy",
            listOf(
                "bakery_done", "bakery_make", "bread", "sugar_done", "sugar_make", "sugar",
                "feed_done", "feed_make", "chicken_feed", "popcorn_done", "popcorn_make",
                "popcorn", "loom_done", "loom_make", "wool_cloth", "collect_btn",
                "no_ingredients", "produce_btn"
            )
        ),
        Category(
            "orders", "Đơn hàng",
            listOf(
                "order_board", "order_slot", "order_not_enough", "order_skip_btn",
                "order_fill_btn", "shop_slot_empty", "shop_add_btn", "shop_item_select",
                "shop_confirm"
            )
        ),
        Category("fishing", "Câu cá và bãi trai", emptyList(), true),
        Category("boat", "Điểm đến thuyền", emptyList(), true),
        Category("sanctuary", "Khu bảo tồn", emptyList(), true),
        Category("mastery", "Thành thạo máy", emptyList(), true),
        Category("farm_together", "Farm Together", emptyList(), true),
        Category("farm_pass", "Farm Pass", emptyList(), true),
        Category("valley_events", "Thung lũng và sự kiện", emptyList(), true),
    )

    fun templateDirectory(context: Context, category: String): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "templates/$category")

    fun featureSteps(context: Context): Map<String, List<String>> {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        return categories.asSequence()
            .filter { it.supportsSequence }
            .mapNotNull { category ->
                val steps = preferences.getString(sequenceKey(category.id), null)
                    ?.split(',')
                    ?.map(String::trim)
                    ?.filter(String::isNotEmpty)
                    .orEmpty()
                if (steps.isEmpty()) null else category.id to steps
            }
            .toMap()
    }

    fun saveFeatureSteps(context: Context, category: String, steps: List<String>) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(sequenceKey(category), steps.joinToString(","))
            .apply()
    }

    private fun sequenceKey(category: String) = "steps_$category"

    private const val PREFERENCES = "template_configuration"
}
