package com.example.demo2;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class WavUtils {

    public static void writeWavFile(byte[] pcmData, File outFile,
                                    int sampleRate, int channels, int bitsPerSample) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            writeWavHeader(fos, pcmData.length, sampleRate, channels, bitsPerSample);
            fos.write(pcmData);
        }
    }

    public static void writeWavFile(byte[] pcmData, OutputStream out,
                                    int sampleRate, int channels, int bitsPerSample) throws IOException {
        writeWavHeader(out, pcmData.length, sampleRate, channels, bitsPerSample);
        out.write(pcmData);
    }

    private static void writeWavHeader(OutputStream out, int pcmDataLength,
                                       int sampleRate, int channels, int bitsPerSample) throws IOException {
        int byteRate = sampleRate * channels * bitsPerSample / 8;
        int totalDataLen = pcmDataLength + 36;

        byte[] header = new byte[44];

        // RIFF
        header[0] = 'R'; header[1] = 'I'; header[2] = 'F'; header[3] = 'F';

        header[4] = (byte) (totalDataLen & 0xff);
        header[5] = (byte) ((totalDataLen >> 8) & 0xff);
        header[6] = (byte) ((totalDataLen >> 16) & 0xff);
        header[7] = (byte) ((totalDataLen >> 24) & 0xff);

        header[8] = 'W'; header[9] = 'A'; header[10] = 'V'; header[11] = 'E';

        header[12] = 'f'; header[13] = 'm'; header[14] = 't'; header[15] = ' ';
        header[16] = 16; header[17] = 0; header[18] = 0; header[19] = 0; // PCM
        header[20] = 1; header[21] = 0; // Audio format (1 = PCM)

        header[22] = (byte) channels; header[23] = 0;
        header[24] = (byte) (sampleRate & 0xff);
        header[25] = (byte) ((sampleRate >> 8) & 0xff);
        header[26] = (byte) ((sampleRate >> 16) & 0xff);
        header[27] = (byte) ((sampleRate >> 24) & 0xff);

        header[28] = (byte) (byteRate & 0xff);
        header[29] = (byte) ((byteRate >> 8) & 0xff);
        header[30] = (byte) ((byteRate >> 16) & 0xff);
        header[31] = (byte) ((byteRate >> 24) & 0xff);

        header[32] = (byte) (channels * bitsPerSample / 8); header[33] = 0;
        header[34] = (byte) bitsPerSample; header[35] = 0;


        header[36] = 'd'; header[37] = 'a'; header[38] = 't'; header[39] = 'a';
        header[40] = (byte) (pcmDataLength & 0xff);
        header[41] = (byte) ((pcmDataLength >> 8) & 0xff);
        header[42] = (byte) ((pcmDataLength >> 16) & 0xff);
        header[43] = (byte) ((pcmDataLength >> 24) & 0xff);

        out.write(header);
    }
}
