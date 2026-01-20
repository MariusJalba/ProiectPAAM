package com.example.demo2
import android.content.Context
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.OnnxTensor
import kotlin.math.*
import java.nio.FloatBuffer

class VoiceRecognizer(
    context: Context,
    modelAssetName: String = "voxceleb_ECAPA512.onnx",
    val sampleRate: Int = 16000,
    val nMels: Int = 80,
    val nFft: Int = 400,
    val hopLength: Int = 160
){
    val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    val session: OrtSession
    val melFilterBank: Array<FloatArray>
    init{
        val modelBytes = context.assets.open(modelAssetName).use { it.readBytes()}
        session = env.createSession(modelBytes)
        melFilterBank = createMelFilterBank()
    }
    fun ln(x:Double, base:Double):Double{
        return kotlin.math.ln(x)/kotlin.math.ln((base))
    }
    fun hzToMel(hz:Double):Double{
        return 2595.0 * ln(1.0 + hz / 700.0, 10.0)
    }
    fun melToHz(mel : Double):Double{
        return 700.0 * (10.0.pow(mel / 2595.0) - 1.0)
    }
    fun createMelFilterBank(): Array<FloatArray> {
        val fftBins = nFft / 2 + 1
        val mel_filters = Array(nMels) { FloatArray(fftBins) }
        val mel_min = hzToMel(0.0)
        val mel_max = hzToMel(sampleRate / 2.0)
        val mel_points = DoubleArray(nMels + 2){ i -> mel_min + (mel_max - mel_min) * i / (nMels + 1).toDouble()}
        val hz_points = DoubleArray(nMels + 2) { i ->
            melToHz(mel_points[i])
        }
        val bin_points = IntArray(nMels + 2) { i ->
            val bin = floor((nFft + 1) * hz_points[i] / sampleRate).toInt()
            bin.coerceIn(0, fftBins - 1)
        }
        for(m in 1..nMels){
            val left = bin_points[m - 1]
            val center = bin_points[m]
            val right = bin_points[m + 1]

            if( center <= left || right <= center)continue

            for(k in left until center){
                mel_filters[m - 1][k] = (k - left).toFloat() / (center - left).toFloat()
            }

            for(k in center until right){
                mel_filters[m - 1][k] = (right - k).toFloat() / (right - center).toFloat()
            }
        }
        return mel_filters
    }
    fun computeLogMel(pcm: FloatArray): Array<FloatArray> {
        val frameSize = nFft
        val hop = hopLength
        val fftBins = nFft / 2 + 1

        val numFrames = max(
            1,
            (pcm.size - frameSize + hop) / hop
        )

        val logMel = Array(numFrames) { FloatArray(nMels) }

        val window = FloatArray(frameSize) { i ->
            (0.54f - 0.46f * cos(2.0 * Math.PI * i / (frameSize - 1)).toFloat())
        }

        val powerSpec = DoubleArray(fftBins)
        val twoPiByN = (2.0 * Math.PI / nFft)

        var frameIdx = 0
        var pos = 0

        while (frameIdx < numFrames && pos + frameSize <= pcm.size) {
            val frame = FloatArray(frameSize)
            for (i in 0 until frameSize) {
                frame[i] = pcm[pos + i] * window[i]
            }
            for (k in 0 until fftBins) {
                var real = 0.0
                var imag = 0.0
                for (n in 0 until frameSize) {
                    val angle = -twoPiByN * k * n
                    val sample = frame[n].toDouble()
                    real += sample * cos(angle)
                    imag += sample * sin(angle)
                }
                powerSpec[k] = real * real + imag * imag
            }
            val melFrame = logMel[frameIdx]
            for (m in 0 until nMels) {
                var energy = 0.0
                val filter = melFilterBank[m]
                for (k in 0 until fftBins) {
                    energy += powerSpec[k] * filter[k]
                }
                melFrame[m] = ln(energy + 1e-6, 10.0).toFloat()
            }

            frameIdx++
            pos += hop
        }

        return logMel
    }
    fun embed(pcm: FloatArray): FloatArray {
        val features = computeLogMel(pcm)
        val numFrames = features.size

        val flat = FloatArray(numFrames * nMels)
        var idx = 0
        for (t in 0 until numFrames) {
            val frame = features[t]
            for (m in 0 until nMels) {
                flat[idx++] = frame[m]
            }
        }

        val inputShape = longArrayOf(1, numFrames.toLong(), nMels.toLong())
        val fb = FloatBuffer.wrap(flat)

        val tensor = OnnxTensor.createTensor(env, fb, inputShape)
        try {
            val inputName = session.inputNames.first()

            session.run(mapOf(inputName to tensor)).use { result ->
                val embTensor = result[0] as OnnxTensor
                val raw = (embTensor.value as Array<FloatArray>)[0]
                val embArray = raw.copyOf()
                var normSq = 0f
                for (v in embArray) normSq += v * v
                val norm = kotlin.math.sqrt(normSq) + 1e-9f
                for (i in embArray.indices) embArray[i] /= norm

                return embArray
            }
        } finally {
            tensor.close()
        }
    }

    fun cosineSimilarity(a:FloatArray, b:FloatArray):Float{
        require(a.size == b.size){ "Embedding size mismatch: ${a.size} vs ${b.size}" }
        var dot = 0f
        for(i in a.indices){
            dot += a[i] * b[i]
        }
        return dot
    }
}