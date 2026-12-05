package me.rerere.rikkahub.service

import me.rerere.asr.ASRTiming

/** One turn; fixed labels and numeric timing only, never transcript or provider response text. */
internal class VoiceCallTiming(
    private val now: () -> Long,
    private val write: (String) -> Unit,
    asr: ASRTiming? = null,
) {
    private val points = linkedMapOf<String, Long>()
    private var finished = false

    init {
        asr?.lastVoiceAt?.let { points["最后检测到声音（估计说完）"] = it }
        asr?.let { points["录音停止"] = it.stoppedAt }
        asr?.requestAt?.let { points["识别请求开始"] = it }
        asr?.completedAt?.let { points["识别完成"] = it }
        mark("提交聊天队列")
    }

    fun mark(label: String) {
        if (!finished) points.putIfAbsent(label, now())
    }

    fun playbackStarted() {
        if (finished || "播放器开始播放" in points || "首段送入TTS" !in points) return
        mark("播放器开始播放")
        write(summary())
    }

    fun playbackQueueIdle() {
        if (!finished && "首段送入TTS" in points) points["TTS队列空闲"] = now()
    }

    fun finish(reason: String) {
        if (finished) return
        mark(reason)
        finished = true
        write(summary())
    }

    internal fun summary(): String {
        val origin = points.values.minOrNull() ?: return ""
        val lines = points.map { (label, time) -> "+${time - origin}ms $label" }.toMutableList()
        fun duration(label: String, from: String, to: String) {
            val start = points[from] ?: return
            val end = points[to] ?: return
            if (end >= start) lines += "$label：${end - start}ms"
        }
        duration("停录判断（估计）", "最后检测到声音（估计说完）", "录音停止")
        duration("录音封装准备", "录音停止", "识别请求开始")
        duration("上传及识别", "识别请求开始", "识别完成")
        duration("识别完成到提交", "识别完成", "提交聊天队列")
        duration("排队及模型首段正文", "提交聊天队列", "首段回复正文")
        duration("等待首个可朗读句子", "首段回复正文", "首段送入TTS")
        duration("TTS合成及播放准备", "首段送入TTS", "播放器开始播放")
        duration("播放队列空闲到恢复聆听", "TTS队列空闲", "恢复聆听")
        if ("录音停止" !in points) lines += "此输入方式未提供停录及识别耗时"
        return lines.joinToString("\n")
    }
}
