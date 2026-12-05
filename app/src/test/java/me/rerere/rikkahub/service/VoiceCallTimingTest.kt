package me.rerere.rikkahub.service

import me.rerere.asr.ASRTiming
import org.junit.Assert.*
import org.junit.Test

class VoiceCallTimingTest {
    @Test fun separatesRecognitionModelAndPlaybackWaits() {
        var time = 3200L
        val logs = mutableListOf<String>()
        val trace = VoiceCallTiming({ time }, { logs += it }, ASRTiming(1000, 1500, 1600, 3000))
        time = 4000
        trace.mark("首段回复正文")
        time = 4200
        trace.mark("首段送入TTS")
        time = 6000
        trace.playbackStarted()
        assertTrue(logs.single().contains("停录判断（估计）：500ms"))
        assertTrue(logs.single().contains("上传及识别：1400ms"))
        assertTrue(logs.single().contains("排队及模型首段正文：800ms"))
        assertTrue(logs.single().contains("TTS合成及播放准备：1800ms"))
        time = 9000
        trace.playbackQueueIdle()
        time = 14300
        trace.finish("恢复聆听")
        assertTrue(logs.last().contains("播放队列空闲到恢复聆听：5300ms"))
    }

    @Test fun ignoresStalePlaybackAndKeepsFirstCheckpoint() {
        var time = 100L
        val logs = mutableListOf<String>()
        val trace = VoiceCallTiming({ time }, { logs += it })
        trace.playbackStarted() // A previous playback must not count before this turn enqueues TTS.
        assertTrue(logs.isEmpty())
        trace.mark("首段送入TTS")
        time = 300
        trace.mark("首段送入TTS")
        trace.playbackStarted()
        trace.playbackStarted()
        assertEquals(1, logs.size)
        assertTrue(logs.single().contains("TTS合成及播放准备：200ms"))
        assertTrue(logs.single().contains("未提供停录及识别耗时"))
        trace.finish("通话结束")
        val summary = trace.summary()
        time = 500
        trace.mark("首段回复正文")
        trace.playbackQueueIdle()
        trace.finish("恢复聆听")
        assertEquals(summary, trace.summary())
        assertEquals(2, logs.size)
    }

    @Test fun latestQueueIdleWinsAcrossGapsBetweenSentences() {
        var time = 10L
        val trace = VoiceCallTiming({ time }, {})
        trace.mark("首段送入TTS")
        time = 20
        trace.playbackQueueIdle()
        time = 80
        trace.playbackQueueIdle()
        time = 100
        trace.finish("恢复聆听")
        assertTrue(trace.summary().contains("播放队列空闲到恢复聆听：20ms"))
    }
}
