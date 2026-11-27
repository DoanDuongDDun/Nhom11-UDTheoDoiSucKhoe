package com.example.vitality.utils;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.widget.Toast;
import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.textfield.TextInputEditText;
import java.util.function.Supplier;

public final class OcrScanHelper {

    private final Fragment fragment;
    private final Supplier<TextInputEditText> noteFieldSupplier;
    private final ActivityResultLauncher<String> pickImageLauncher;
    private final ActivityResultLauncher<Void> takePhotoLauncher;
    private final ActivityResultLauncher<String> cameraPermissionLauncher;

    public OcrScanHelper(Fragment fragment, Supplier<TextInputEditText> noteFieldSupplier) {
        this.fragment = fragment;
        this.noteFieldSupplier = noteFieldSupplier;

        ActivityResultCaller caller = fragment;
        this.pickImageLauncher = caller.registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::handleUri
        );
        this.takePhotoLauncher = caller.registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                this::handleBitmap
        );
        this.cameraPermissionLauncher = caller.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        safeLaunchCamera();
                    } else if (fragment.isAdded()) {
                        Toast.makeText(fragment.requireContext(), "Cần cấp quyền máy ảnh để chụp đơn thuốc", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    public void showSourceChooser() {
        if (!fragment.isAdded()) return;
        new AlertDialog.Builder(fragment.requireContext())
                .setTitle("Quét đơn thuốc / Kết quả khám")
                .setItems(new String[]{"Chụp ảnh bằng máy ảnh", "Chọn ảnh từ thư viện"}, (dialog, which) -> {
                    if (which == 0) {
                        launchCamera();
                    } else {
                        pickImageLauncher.launch("image/*");
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void launchCamera() {
        if (!fragment.isAdded()) return;
        if (ContextCompat.checkSelfPermission(fragment.requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            safeLaunchCamera();
        } else {
            try {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            } catch (Exception e) {
                fallbackToGallery("Không thể mở trình xin quyền máy ảnh: " + e.getMessage());
            }
        }
    }

    private void safeLaunchCamera() {
        if (!fragment.isAdded()) return;
        try {
            takePhotoLauncher.launch(null);
        } catch (ActivityNotFoundException e) {
            fallbackToGallery("Thiết bị/Giả lập không có ứng dụng máy ảnh. Đang chuyển sang thư viện ảnh...");
        } catch (Exception e) {
            fallbackToGallery("Không thể mở máy ảnh: " + e.getMessage());
        }
    }

    private void fallbackToGallery(String message) {
        if (!fragment.isAdded()) return;
        Toast.makeText(fragment.requireContext(), message, Toast.LENGTH_LONG).show();
        try {
            pickImageLauncher.launch("image/*");
        } catch (Exception e) {
            Toast.makeText(fragment.requireContext(), "Không thể mở thư viện ảnh", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleUri(Uri uri) {
        if (uri == null || !fragment.isAdded()) return;
        Toast.makeText(fragment.requireContext(), "Đang nhận dạng văn bản...", Toast.LENGTH_SHORT).show();
        OcrProcessor.recognizeFromUri(fragment.requireContext(), uri, new OcrProcessor.Callback() {
            @Override
            public void onSuccess(String extractedText) {
                applyText(extractedText);
            }

            @Override
            public void onError(Exception e) {
                if (fragment.isAdded()) {
                    Toast.makeText(fragment.requireContext(), "Không thể đọc ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void handleBitmap(Bitmap bitmap) {
        if (bitmap == null || !fragment.isAdded()) return;
        Toast.makeText(fragment.requireContext(), "Đang nhận dạng văn bản...", Toast.LENGTH_SHORT).show();
        OcrProcessor.recognizeFromBitmap(bitmap, new OcrProcessor.Callback() {
            @Override
            public void onSuccess(String extractedText) {
                applyText(extractedText);
            }

            @Override
            public void onError(Exception e) {
                if (fragment.isAdded()) {
                    Toast.makeText(fragment.requireContext(), "Không thể đọc ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void applyText(String extractedText) {
        if (!fragment.isAdded()) return;
        if (extractedText == null || extractedText.trim().isEmpty()) {
            Toast.makeText(fragment.requireContext(), "Không tìm thấy chữ trên ảnh", Toast.LENGTH_SHORT).show();
            return;
        }
        TextInputEditText targetNoteField = noteFieldSupplier == null ? null : noteFieldSupplier.get();
        if (targetNoteField != null) {
            String existing = targetNoteField.getText() == null ? "" : targetNoteField.getText().toString().trim();
            String updated = existing.isEmpty() ? extractedText : existing + "\n" + extractedText;
            targetNoteField.setText(updated);
            targetNoteField.setSelection(updated.length());
        }
        Toast.makeText(fragment.requireContext(), "Đã chuyển chữ vào ghi chú", Toast.LENGTH_SHORT).show();
    }
}
