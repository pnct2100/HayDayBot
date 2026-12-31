package com.haydaybot.tasks

import com.haydaybot.service.InputController
import com.haydaybot.service.VisionEngine
import com.haydaybot.utils.BotConfig
import com.haydaybot.utils.BotStats
import kotlinx.coroutines.delay

class CropTask(
    input: InputController,
    vision: VisionEngine,
    config: BotConfig,
) : BaseTask(input, vision, config) {

    override val displayName = "Cây trồng"
    override val cycleMs     = config.cropCycleMs

    override suspend fun run() {
        log("── Bắt đầu lượt cây trồng ──")
        try {
            harvestAll()
            plantAll()
        } catch (e: Exception) {
            err("Lỗi tác vụ cây trồng.", e)
        } finally {
            markDone()
            log("── Hoàn tất lượt cây trồng ──")
        }
    }

    private suspend fun harvestAll() {
        var harvested = 0
        var emptyFrames = 0
        var attempts = 0
        while (attempts < 30) {
            attempts++
            val bmp = screen() ?: break
            if (vision.find(bmp, "crops", "inventory_full") != null) {
                warn("Kho nông sản đầy — bỏ qua thu hoạch.")
                break
            }
            val match = vision.find(bmp, "crops", "harvest_ready")
            if (match == null) {
                if (harvested == 0 || emptyFrames >= 2) break
                emptyFrames++
                delay(700)
                continue
            }
            emptyFrames = 0
            tapMatch(match)
            harvested++
            delay(500)
        }
        BotStats.addHarvest(harvested)
        log("Đã thu hoạch $harvested ô đất.")
    }

    private suspend fun plantAll() {
        var planted = 0
        repeat(30) {
            val bmp = screen() ?: return
            val empty = vision.find(bmp, "crops", "plot_empty") ?: return
            tapMatch(empty)
            delay(400)

            for (crop in config.cropList) {
                val seedScreen = screen() ?: return
                val seed = vision.find(seedScreen, "crops", "seed_$crop")
                if (seed != null) {
                    tapMatch(seed)
                    planted++
                    delay(300)
                    return@repeat
                }
            }
            // No seeds — close dialog
            input.swipe(0, 800, 0, 800, durationMs = 50) // tap outside
        }
        log("Đã gieo hạt trên $planted ô đất.")
    }
}
