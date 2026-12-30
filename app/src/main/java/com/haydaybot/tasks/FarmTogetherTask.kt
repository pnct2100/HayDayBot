package com.haydaybot.tasks

import android.content.Context
import com.haydaybot.service.InputController
import com.haydaybot.service.VisionEngine
import com.haydaybot.utils.BotConfig
import java.time.LocalDate
import kotlinx.coroutines.delay

class FarmTogetherTask(
    context: Context,
    input: InputController,
    vision: VisionEngine,
    config: BotConfig,
) : BaseTask(input, vision, config) {

    private val preferences = context.getSharedPreferences("farm_together", Context.MODE_PRIVATE)

    override val displayName = "Farm Together"
    override val cycleMs = 300_000L

    override suspend fun run() {
        log("── Bắt đầu lượt Farm Together ──")
        try {
            contributeToEvent()
        } catch (e: Exception) {
            err("Lỗi khi đóng góp Farm Together", e)
        } finally {
            markDone()
        }
    }

    private suspend fun contributeToEvent() {
        val today = LocalDate.now().toString()
        if (preferences.getString(KEY_DATE, null) != today) {
            preferences.edit().putString(KEY_DATE, today).putInt(KEY_DONATIONS, 0).apply()
        }
        var donated = preferences.getInt(KEY_DONATIONS, 0)
        if (donated >= config.farmTogetherDailyLimit) {
            log("Đã đạt giới hạn đóng góp hôm nay ($donated)")
            return
        }

        val farm = screen() ?: return
        val entry = vision.find(farm, "farm_together", "event_entry") ?: return
        tapMatch(entry)
        delay(650)

        val modeScreen = screen() ?: return
        val mode = vision.find(modeScreen, "farm_together", "mode_${config.farmTogetherMode}")
        if (mode != null) {
            tapMatch(mode)
            delay(500)
        }

        while (donated < config.farmTogetherDailyLimit) {
            val requestScreen = screen() ?: return
            val product = config.farmTogetherProductPriority.firstNotNullOfOrNull { name ->
                vision.find(requestScreen, "farm_together", "request_$name")?.let { name to it }
            } ?: run {
                log("Không có yêu cầu nào khớp danh sách sản phẩm ưu tiên")
                return
            }
            tapMatch(product.second)
            delay(450)

            val inventory = screen() ?: return
            val item = vision.find(inventory, "farm_together", "item_${product.first}")
            if (item == null) {
                warn("Không có ${product.first} trong kho để đóng góp")
                return
            }
            tapMatch(item)
            delay(300)

            val confirmScreen = screen() ?: return
            val confirm = vision.find(confirmScreen, "farm_together", "donate_confirm")
            if (confirm == null) {
                warn("Không tìm thấy nút xác nhận đóng góp")
                return
            }
            tapMatch(confirm)
            delay(650)
            val result = screen() ?: return
            if (vision.find(result, "farm_together", "donation_complete") == null) {
                warn("Chưa xác nhận được lượt đóng góp; dừng để tránh gửi thêm sản phẩm")
                return
            }
            donated += 1
            preferences.edit().putInt(KEY_DONATIONS, donated).apply()
            log("Đã đóng góp ${product.first} ($donated/${config.farmTogetherDailyLimit})")
        }
    }

    private companion object {
        const val KEY_DATE = "contribution_date"
        const val KEY_DONATIONS = "daily_donations"
    }
}
