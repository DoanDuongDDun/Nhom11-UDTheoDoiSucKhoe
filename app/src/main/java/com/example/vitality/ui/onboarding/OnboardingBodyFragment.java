package com.example.vitality.ui.onboarding;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import com.google.android.material.textfield.TextInputEditText;
import com.example.vitality.R;
import com.example.vitality.data.entity.BodyMeasurement;
import com.example.vitality.ui.main.PageFragment;

public class OnboardingBodyFragment extends PageFragment {

    private TextInputEditText heightField;
    private TextInputEditText weightField;
    private TextInputEditText chestField;
    private TextInputEditText waistField;
    private TextInputEditText hipField;
    private TextInputEditText armField;
    private TextInputEditText thighField;
    private TextInputEditText calfField;

    @Override
    public void onViewCreated(View v, Bundle savedInstanceState) {
        heading("Số đo cơ thể", "Bước 2 / 2: Nhập số đo ban đầu");

        card(null, "Số đo ban đầu", null, null);
        TextInputEditText[] pair1 = fieldPair("Chiều cao (cm)", "", true, "Cân nặng (kg)", "", true);
        heightField = pair1[0];
        weightField = pair1[1];

        TextInputEditText[] pair2 = fieldPair("Vòng 1 - Ngực (cm)", "", true, "Vòng 2 - Eo (cm)", "", true);
        chestField = pair2[0];
        waistField = pair2[1];

        TextInputEditText[] pair3 = fieldPair("Vòng 3 - Mông (cm)", "", true, "Cánh tay (cm)", "", true);
        hipField = pair3[0];
        armField = pair3[1];

        TextInputEditText[] pair4 = fieldPair("Đùi (cm)", "", true, "Bắp chân (cm)", "", true);
        thighField = pair4[0];
        calfField = pair4[1];

        button("Hoàn thành", this::completeSetup);
        button("Quay lại", this::back);
        endCard();
    }

    private void completeSetup() {
        Double h = optional(heightField, 50, 250);
        Double w = optional(weightField, 20, 300);
        Double c = optional(chestField, 20, 200);
        Double waist = optional(waistField, 20, 200);
        Double hip = optional(hipField, 20, 200);
        Double arm = optional(armField, 5, 100);
        Double thigh = optional(thighField, 10, 150);
        Double calf = optional(calfField, 5, 100);

        BodyMeasurement m = new BodyMeasurement();
        m.heightCm = h != null ? h : 170;
        m.weightKg = w != null ? w : 65;
        m.chestCm = c != null ? c : 90;
        m.waistCm = waist != null ? waist : 75;
        m.hipCm = hip != null ? hip : 95;
        m.upperArmCm = arm;
        m.thighCm = thigh;
        m.calfCm = calf;
        m.measuredAt = System.currentTimeMillis();

        vm.save(m);

        requireContext().getSharedPreferences("vitality_prefs", Context.MODE_PRIVATE)
                .edit().putBoolean("onboarding_completed", true).apply();

        goHome();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (binding != null) {
            binding.homeReturn.setVisibility(View.GONE);
            binding.avatar.setVisibility(View.GONE);
        }
    }
}
