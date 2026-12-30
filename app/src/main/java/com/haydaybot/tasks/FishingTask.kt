package com.haydaybot.tasks

import com.haydaybot.service.InputController
import com.haydaybot.service.VisionEngine
import com.haydaybot.utils.BotConfig
import kotlinx.coroutines.delay

class FishingTask(
    input: InputController,
    vision: VisionEngine,
    config: BotConfig,
) : BaseTask(input, vision, config) {

    override val displayName = "Câu cá"
    override val cycleMs = 120_000L

    override suspend fun run() {
        log("── Bắt đầu lượt câu cá ──")
        try {
            claimSkillRewards()
            collectAngusCatch()
            collectMussels()
        } catch (e: Exception) {
            err("Lỗi khi xử lý câu cá", e)
        } finally {
            markDone()
        }
    }

    private suspend fun claimSkillRewards() {
        repeat(5) {
            val bmp = screen() ?: return
            val reward = vision.find(bmp, "fishing", "skill_reward_ready")
                ?: vision.find(bmp, "fishing", "fishing_book_reward_ready")
                ?: return
            tapMatch(reward)
            delay(350)
        }
    }

    private suspend fun collectAngusCatch() {
        repeat(10) {
            val bmp = screen() ?: return
            val catch = vision.find(bmp, "fishing", "angus_catch_ready") ?: return
            tapMatch(catch)
            delay(450)
            screen()?.let { result ->
                vision.find(result, "fishing", "collect_btn")?.let { tapMatch(it) }
            }
        }
    }

    private suspend fun collectMussels() {
        repeat(10) {
            val bmp = screen() ?: return
            val mussel = vision.find(bmp, "fishing", "mussel_ready") ?: return
            tapMatch(mussel)
            delay(350)
            screen()?.let { result ->
                vision.find(result, "fishing", "collect_btn")?.let { tapMatch(it) }
            }
        }
        val bmp = screen() ?: return
        if (vision.find(bmp, "fishing", "pearls_ready") != null) {
            findAndTap(bmp, "fishing", "pearls_ready")
            log("Đã thu ngọc trai")
        }
    }
}
