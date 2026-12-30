package com.haydaybot.tasks

import com.haydaybot.service.InputController
import com.haydaybot.service.VisionEngine
import com.haydaybot.utils.BotConfig
import kotlinx.coroutines.delay

class BoatTask(
    input: InputController,
    vision: VisionEngine,
    config: BotConfig,
) : BaseTask(input, vision, config) {

    override val displayName = "Thuyền"
    override val cycleMs = 180_000L

    override suspend fun run() {
        log("── Bắt đầu lượt thuyền ──")
        try {
            prepareNextBoat()
        } catch (e: Exception) {
            err("Lỗi khi xử lý thuyền", e)
        } finally {
            markDone()
        }
    }

    private suspend fun claimVoyageRewards() {
        repeat(5) {
            val bmp = screen() ?: return
            val reward = vision.find(bmp, "boat", "voyage_reward_ready") ?: return
            tapMatch(reward)
            delay(350)
        }
    }

    private suspend fun prepareNextBoat() {
        val farm = screen() ?: return
        val boatEntry = vision.find(farm, "boat", "boat_entry") ?: return
        tapMatch(boatEntry)
        delay(700)
        claimVoyageRewards()

        val boatScreen = screen() ?: return
        vision.find(boatScreen, "boat", "boat_arrived")?.let {
            tapMatch(it)
            delay(500)
        }

        val destinationScreen = screen() ?: return
        val destination = vision.find(
            destinationScreen, "boat", "destination_${config.boatDestination}"
        )
        if (destination == null) {
            warn("Không tìm thấy điểm đến '${config.boatDestination}'")
            return
        }
        tapMatch(destination)
        delay(400)

        val rewardScreen = screen() ?: return
        val rewardNames = config.boatRewardPriority.map { "reward_$it" }
        val reward = vision.findAny(rewardScreen, "boat", rewardNames)
        if (reward == null) {
            warn("Không tìm thấy phần thưởng ưu tiên; chưa xác nhận chuyến thuyền")
            return
        }
        tapMatch(reward)
        delay(300)

        val confirmScreen = screen() ?: return
        val confirm = vision.find(confirmScreen, "boat", "confirm_destination") ?: return
        tapMatch(confirm)
        delay(400)

        val sendScreen = screen() ?: return
        val send = vision.find(sendScreen, "boat", "send_boat") ?: return
        tapMatch(send)
        log("Đã chọn điểm đến ${config.boatDestination} và gửi thuyền")
    }
}
