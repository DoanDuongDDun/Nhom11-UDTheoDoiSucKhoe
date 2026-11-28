package com.example.vitality.ui.onboarding;

import android.os.Bundle;
import android.view.View;
import android.widget.Spinner;
import com.google.android.material.textfield.TextInputEditText;
import com.example.vitality.R;
import com.example.vitality.data.entity.UserProfile;
import com.example.vitality.ui.main.PageFragment;

public class OnboardingProfileFragment extends PageFragment {

    private TextInputEditText nameField;
    private TextInputEditText birthdayField;
    private String selectedGender = "Nam";
    private static final String[] GENDERS = {"Nam", "Nữ", "Khác"};

    @Override
    public void onViewCreated(View v, Bundle savedInstanceState) {
        heading("Thông tin cá nhân", "Bước 1 / 2: Nhập thông tin để tạo hồ sơ");

        UserProfile currentProfile = vm.profile.getValue();
        String initialName = currentProfile != null && currentProfile.name != null ? currentProfile.name : "";
        String initialBirthday = currentProfile != null && currentProfile.birthday != null ? currentProfile.birthday : "";
        if (currentProfile != null && currentProfile.gender != null) {
            selectedGender = currentProfile.gender;
        }

        card(null, "Hồ sơ cá nhân", null, null);
        nameField = field("Họ tên / Biệt danh", initialName, false);
        birthdayField = field("Ngày sinh (dd/mm/yyyy)", initialBirthday, false);

        text("Giới tính");
        Spinner genderSpinner = spinner(GENDERS, pos -> selectedGender = GENDERS[pos]);
        for (int i = 0; i < GENDERS.length; i++) {
            if (GENDERS[i].equalsIgnoreCase(selectedGender)) {
                genderSpinner.setSelection(i);
                break;
            }
        }

        button("Tiếp tục", this::saveAndNext);
        button("Quay lại", this::back);
        endCard();
    }

    private void saveAndNext() {
        String name = value(nameField);
        if (name.isEmpty()) {
            nameField.setError("Vui lòng nhập họ tên hoặc biệt danh");
            nameField.requestFocus();
            return;
        }
        String birthday = value(birthdayField);

        UserProfile p = vm.profile.getValue();
        int bodyTemplate = p != null ? p.bodyTemplate : 0;
        final UserProfile toSave = p != null ? p : new UserProfile();
        toSave.name = name;
        toSave.birthday = birthday;
        toSave.gender = selectedGender;

        vm.run(() -> vm.wellness.dao.save(toSave), false);
        navigate(R.id.onboardingBody);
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
