package com.example.vitality.ui.onboarding;

import android.os.Bundle;
import android.view.View;
import com.example.vitality.R;
import com.example.vitality.ui.main.PageFragment;

public class OnboardingWelcomeFragment extends PageFragment {

    @Override
    public void onViewCreated(View v, Bundle savedInstanceState) {
        heading("Xin chào!", "Chào mừng bạn đến với Vitality");

        card(null, "Theo dõi sức khỏe toàn diện", null, null);
        text("Vitality đồng hành cùng bạn trong việc quản lý dinh dưỡng, chỉ số cơ thể, giấc ngủ và chế độ vận động hàng ngày.");
        text("Hãy cùng thiết lập một số thông tin ban đầu để ứng dụng có thể hỗ trợ bạn tốt nhất.");
        button("Tiếp tục", () -> navigate(R.id.onboardingProfile));
        endCard();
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
