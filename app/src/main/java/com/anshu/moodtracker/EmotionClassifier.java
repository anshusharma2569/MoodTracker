
package com.anshu.moodtracker;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;


import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Collections;
import java.io.File;
import java.io.FileOutputStream;
import android.util.Log;
import java.io.InputStream;
import java.io.File;
import java.io.FileOutputStream;

public class EmotionClassifier implements AutoCloseable {

    private static final int SIZE = 224;

    private final OrtEnvironment environment;
    private final OrtSession session;

    public EmotionClassifier(Context context) throws Exception {
        environment = OrtEnvironment.getEnvironment();

        File modelFile = new File(
                context.getFilesDir(),
                "model.onnx"
        );

        if (!modelFile.exists()) {
            try (InputStream input =
                         context.getAssets().open("model.onnx");
                 FileOutputStream output =
                         new FileOutputStream(modelFile)) {

                byte[] buffer = new byte[8192];
                int count;

                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
            }
        }

        OrtSession.SessionOptions options =
                new OrtSession.SessionOptions();

        try {
            session = environment.createSession(
                    modelFile.getAbsolutePath(),
                    options

            );
            Log.d("ONNX_INFO", "INPUTS: " + session.getInputInfo());
            Log.d("ONNX_INFO", "OUTPUTS: " + session.getOutputInfo());
        } finally {
            options.close();
        }
    }



    public float[] predict(Bitmap bitmap) throws Exception {

        if (bitmap == null) {
            throw new IllegalArgumentException("Image is null");
        }

        Bitmap resized = Bitmap.createScaledBitmap(
                bitmap, SIZE, SIZE, true);

        int[] pixels = new int[SIZE * SIZE];
        resized.getPixels(
                pixels, 0, SIZE, 0, 0, SIZE, SIZE);

        float[] input = new float[3 * SIZE * SIZE];

        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {

                int pixel = pixels[y * SIZE + x];
                int index = y * SIZE + x;

                float r = Color.red(pixel) / 255.0f;
                float g = Color.green(pixel) / 255.0f;
                float b = Color.blue(pixel) / 255.0f;

                input[index] =
                        (r - 0.5f) / 0.5f;

                input[SIZE * SIZE + index] =
                        (g - 0.5f) / 0.5f;

                input[2 * SIZE * SIZE + index] =
                        (b - 0.5f) / 0.5f;
            }
        }

        long[] shape = {1, 3, SIZE, SIZE};

        try (OnnxTensor tensor = OnnxTensor.createTensor(
                environment,
                FloatBuffer.wrap(input),
                shape);

             OrtSession.Result result = session.run(
                     Collections.singletonMap(
                             "pixel_values", tensor))) {

            OnnxTensor outputTensor =
                    (OnnxTensor) result.get(0);

            float[][] logits =
                    (float[][]) outputTensor.getValue();

            return logits[0];
        } finally {
            if (resized != bitmap) {
                resized.recycle();
            }
        }
    }

    @Override
    public void close() throws Exception {
        session.close();
    }
}
