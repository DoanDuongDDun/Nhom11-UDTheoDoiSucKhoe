package com.example.vitality.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.IOException;

public final class OcrProcessor {

    public interface Callback {
        void onSuccess(String extractedText);
        void onError(Exception e);
    }

    private OcrProcessor() {
    }

    public static void recognizeFromUri(Context context, Uri uri, Callback callback) {
        try {
            InputImage image = InputImage.fromFilePath(context, uri);
            process(image, callback);
        } catch (IOException e) {
            callback.onError(e);
        }
    }

    public static void recognizeFromBitmap(Bitmap bitmap, Callback callback) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        process(image, callback);
    }

    private static void process(InputImage image, Callback callback) {
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        recognizer.process(image)
                .addOnSuccessListener(visionText -> {
                    String raw = visionText.getText();
                    recognizer.close();
                    callback.onSuccess(raw == null ? "" : raw.trim());
                })
                .addOnFailureListener(e -> {
                    recognizer.close();
                    callback.onError(e);
                });
    }
}
