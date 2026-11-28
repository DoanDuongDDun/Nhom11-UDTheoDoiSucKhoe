package com.example.vitality.ui.goal;
import android.os.Bundle;import android.view.View;
import android.view.ViewParent;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;import com.google.android.material.button.MaterialButton;import com.example.vitality.ui.main.PageFragment;import com.example.vitality.data.entity.*;import com.example.vitality.utils.*;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

public class GoalEditorFragment extends PageFragment {
 private final String[] kinds={"weight","waist","nutrition","activity","water","sleep"};
 private int type;private TextInputEditText title,target,keyword,protField,carbField,fatField;private boolean saving;private TextView guidance;
 @Override public void onViewCreated(View view,Bundle state){heading("Đặt mục tiêu","Bạn chọn đích đến, Vitality theo dõi tiến độ từ dữ liệu thực tế");
 int category=getArguments()==null?0:getArguments().getInt("category",0);
 int[][] groups={{0,1},{2,4},{3},{5}};int[] choices=groups[category];
 String[] allLabels={"Cân nặng mong muốn · kg","Vòng eo mong muốn · cm","Dinh dưỡng & Calo · kcal mỗi ngày","Vận động · kcal mỗi ngày","Nước uống · ml mỗi ngày","Giấc ngủ · giờ mỗi ngày"};String[] labels=new String[choices.length];for(int i=0;i<choices.length;i++)labels[i]=allLabels[choices[i]];
 type=choices[0];text("Loại mục tiêu");Spinner spinner=spinner(labels,i->{type=choices[i];updateLabels();});

 title=field("Tên mục tiêu","",false);target=field("Giá trị muốn đạt","",true);
 TextInputEditText[] macroPair = fieldPair("Protein mục tiêu (g/ngày)", "145", true, "Carb mục tiêu (g/ngày)", "193", true);
 protField = macroPair[0];
 carbField = macroPair[1];
 fatField = field("Fat mục tiêu (g/ngày)", "64", true);
 keyword=field("Từ khóa (tùy chọn)","",false);
 guidance=text("");guidance.setTextSize(13);
 updateLabels();
 if(state!=null){type=state.getInt("type");for(int i=0;i<choices.length;i++)if(choices[i]==type)spinner.setSelection(i);title.setText(state.getString("title"));target.setText(state.getString("target"));keyword.setText(state.getString("keyword"));if(state.getString("prot")!=null)protField.setText(state.getString("prot"));if(state.getString("carb")!=null)carbField.setText(state.getString("carb"));if(state.getString("fat")!=null)fatField.setText(state.getString("fat"));}
 updateLabels();
 MaterialButton save=button("Lưu mục tiêu",()->{try{Goal g=new Goal();g.kind=kinds[type];g.title=value(title);
 if(g.title.isEmpty()){title.setError("Nhập tên mục tiêu");return;}
 if(type==2){
     g.target=number(target,100,10000);
     double p=number(protField,0,1000);
     double c=number(carbField,0,1000);
     double f=number(fatField,0,1000);
     g.keyword=String.format(Locale.US,"P:%.0f,C:%.0f,F:%.0f",p,c,f);
 } else {
     g.keyword=type==3?value(keyword):"";
     double[] min={2,20,100,10,1,1},max={500,250,10000,5000,10000,24};
     g.target=number(target,min[type],max[type]);
 }
 if(GoalProgress.body(g)){if(vm.measurements.getValue()==null||vm.measurements.getValue().isEmpty()){vm.message.setValue("Hãy nhập số đo cơ thể trước khi đặt mục tiêu");return;}BodyMeasurement m=vm.measurements.getValue().get(0);g.baseline=type==0?m.weightKg:m.waistCm;}
 saving=true;vm.run(()->vm.goalRepo.save(g),true);
 }catch(IllegalArgumentException ignored){}});
 vm.busy.observe(getViewLifecycleOwner(),busy->save.setEnabled(!busy));long initial=vm.saved.getValue();vm.saved.observe(getViewLifecycleOwner(),n->{if(saving&&n>initial){saving=false;back();}});
 }
 private TextInputLayout box(TextInputEditText field){
  ViewParent parent=field.getParent();
  while(!(parent instanceof TextInputLayout))parent=parent.getParent();
  return (TextInputLayout)parent;
 }
 private void updateLabels(){
  if(title==null||guidance==null)return;
  String[] examples={"Đạt cân nặng mong muốn","Đạt vòng eo mong muốn","Mục tiêu dinh dưỡng hàng ngày","Tiêu hao 200 kcal","Uống đủ nước mỗi ngày","Ngủ đủ giấc mỗi ngày"};
  String[] units={"Cân nặng muốn đạt (kg)","Vòng eo muốn đạt (cm)","Năng lượng mục tiêu (kcal/ngày)","Lượng Kcal tiêu hao (kcal/ngày)","Lượng nước (ml/ngày)","Thời gian ngủ (giờ/ngày)"};
  box(title).setHint("Tên mục tiêu");box(title).setHelperText("Ví dụ: "+examples[type]);
  box(target).setHint(units[type]);
  box(keyword).setVisibility(type==3?View.VISIBLE:View.GONE);
  box(keyword).setHint("Tên hoạt động (tùy chọn)");
  if(protField!=null){
   boolean isNutr=type==2;
   box(protField).setVisibility(isNutr?View.VISIBLE:View.GONE);
   box(carbField).setVisibility(isNutr?View.VISIBLE:View.GONE);
   box(fatField).setVisibility(isNutr?View.VISIBLE:View.GONE);
  }
  String[] help={
   "Lấy cân nặng gần nhất làm mốc ban đầu. Hãy nhập số đo trước khi đặt mục tiêu.",
   "Lấy vòng eo gần nhất làm mốc ban đầu. Hãy nhập số đo trước khi đặt mục tiêu.",
   "Đặt lượng Calo và các chỉ số Protein, Carb, Fat mục tiêu hàng ngày.",
   "Đặt mục tiêu số lượng Kcal tiêu hao mỗi ngày qua các hoạt động tập luyện và số bước đi bộ.",
   "2 lít = 2.000 ml. Đặt 2.000 ml, ghi uống 1.000 ml thì thanh tiến độ đạt 50%.",
   "Tổng thời gian ngủ được tính theo ngày thức dậy, trừ thời gian thức giữa giấc."};
  guidance.setText(help[type]);
 }
 @Override public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("type",type);b.putString("title",value(title));b.putString("target",value(target));b.putString("keyword",value(keyword));if(protField!=null){b.putString("prot",value(protField));b.putString("carb",value(carbField));b.putString("fat",value(fatField));}}
}
