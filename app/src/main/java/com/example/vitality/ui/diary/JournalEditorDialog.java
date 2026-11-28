package com.example.vitality.ui.diary;
import android.app.Dialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import androidx.fragment.app.DialogFragment;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import java.util.*;
import com.example.vitality.R;
import com.example.vitality.data.entity.*;
import com.example.vitality.viewmodel.*;
import com.example.vitality.utils.*;
import com.google.android.material.textfield.*;
import com.google.android.material.button.MaterialButton;
public class JournalEditorDialog extends DialogFragment  {
    private final List<TextInputEditText> fields=new ArrayList<>();
    private JournalEntry entry;
    private VitalityViewModel vm;
    private OcrScanHelper ocrHelper;
    private TextInputEditText noteField;

    private Spinner mealTypeSpinner;

    public static JournalEditorDialog create(String kind,long id) {
        JournalEditorDialog d=new JournalEditorDialog();
        Bundle b=new Bundle();
        b.putString("kind",kind);
        b.putLong("id",id);
        d.setArguments(b);
        return d;
    }
    private TextInputEditText field(ViewGroup container,String label,String value,boolean numeric) {
        TextInputLayout box=(TextInputLayout)getLayoutInflater().inflate(R.layout.widget_field,container,false);
        box.setHint(label);
        TextInputEditText e=(TextInputEditText)box.getEditText();
        e.setId(View.generateViewId());
        if(numeric)e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setText(value);
        container.addView(box);
        fields.add(e);
        return e;
    }
    private String value(int i) {
        return fields.get(i).getText().toString().trim();
    }
    private double num(int i,double min,double max) {
        try {
            return Validation.number(value(i),min,max);
        }
        catch(Exception e) {
            fields.get(i).setError(e.getMessage());
            throw e;
        }
    }
    private Double opt(int i) {
        return value(i).isEmpty()?null:num(i,0,100000);
    }
    private long date(int i) {
        try {
            return Validation.date(value(i));
        }
        catch(Exception e) {
            fields.get(i).setError(e.getMessage());
            throw e;
        }
    }
    private String parseMacro(String portion, String... keywords) {
        if (portion == null || portion.isEmpty()) return "";
        String pLower = portion.toLowerCase();
        for (String kw : keywords) {
            int idx = pLower.indexOf(kw.toLowerCase());
            if (idx != -1) {
                StringBuilder digits = new StringBuilder();
                for (int i = Math.max(0, idx - 10); i < Math.min(portion.length(), idx + 15); i++) {
                    char c = portion.charAt(i);
                    if (Character.isDigit(c) || c == '.') {
                        digits.append(c);
                    } else if (digits.length() > 0) {
                        break;
                    }
                }
                if (digits.length() > 0) return digits.toString();
            }
        }
        return "";
    }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        ocrHelper=new OcrScanHelper(this,()->noteField);
    }
    @Override public Dialog onCreateDialog(Bundle saved) {
        fields.clear();
        vm=new ViewModelProvider(requireActivity()).get(VitalityViewModel.class);
        entry=new JournalEntry();
        entry.kind=getArguments().getString("kind");
        long id=getArguments().getLong("id");
        entry.id=id;
        List<JournalEntry> data=vm.journals.getValue();
        if(id!=0&&data!=null)for(JournalEntry e:data)if(e.id==id)entry=e;
        ScrollView scroll=new ScrollView(requireContext());
        LinearLayout root=new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        int pad=(int)(20*getResources().getDisplayMetrics().density);
        root.setPadding(pad,0,pad,0);
        scroll.addView(root);
        field(root,"Ngày giờ (dd/mm/yyyy HH:mm)",Formats.date(entry.startedAt),false);
        switch(entry.kind) {
            case "nutrition":
            field(root,"Tên món ăn",entry.nameOr(""),false);
            field(root,"Năng lượng (kcal)",entry.calories==null?"":Formats.number(entry.calories),true);

            LinearLayout macroRow = new LinearLayout(requireContext());
            macroRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            macroRow.setLayoutParams(rowParams);

            field(macroRow, "Protein (g)", parseMacro(entry.portion, "protein", "P:", "đạm"), true);
            field(macroRow, "Carb (g)", parseMacro(entry.portion, "carb", "C:", "tinh bột"), true);
            field(macroRow, "Fat (g)", parseMacro(entry.portion, "fat", "F:", "chất béo"), true);

            for (int i = 0; i < macroRow.getChildCount(); i++) {
                View child = macroRow.getChildAt(i);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
                int margin = (int)(4 * getResources().getDisplayMetrics().density);
                lp.setMargins(margin, 0, margin, 0);
                child.setLayoutParams(lp);
            }
            root.addView(macroRow);

            TextView spLabel = new TextView(requireContext());
            spLabel.setText("Loại bữa ăn");
            spLabel.setTextSize(14);
            spLabel.setTypeface(null, Typeface.BOLD);
            int topPad = (int)(12 * getResources().getDisplayMetrics().density);
            int botPad = (int)(4 * getResources().getDisplayMetrics().density);
            spLabel.setPadding(0, topPad, 0, botPad);
            root.addView(spLabel);

            mealTypeSpinner = new Spinner(requireContext());
            String[] mealTypes = new String[]{"Bữa sáng", "Bữa trưa", "Bữa tối", "Bữa phụ"};
            ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, mealTypes);
            mealTypeSpinner.setAdapter(adapter);
            int spPad = (int)(12 * getResources().getDisplayMetrics().density);
            mealTypeSpinner.setPadding(spPad, spPad, spPad, spPad);

            GradientDrawable spBg = new GradientDrawable();
            spBg.setColor(0xFFF2F4F7);
            spBg.setCornerRadius(12 * getResources().getDisplayMetrics().density);
            mealTypeSpinner.setBackground(spBg);

            LinearLayout.LayoutParams spParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(50 * getResources().getDisplayMetrics().density));
            spParams.bottomMargin = (int)(12 * getResources().getDisplayMetrics().density);
            mealTypeSpinner.setLayoutParams(spParams);

            if (entry.category != null) {
                String catLower = entry.category.toLowerCase();
                if (catLower.contains("trưa") || catLower.contains("lunch")) mealTypeSpinner.setSelection(1);
                else if (catLower.contains("tối") || catLower.contains("dinner")) mealTypeSpinner.setSelection(2);
                else if (catLower.contains("phụ") || catLower.contains("snack")) mealTypeSpinner.setSelection(3);
                else mealTypeSpinner.setSelection(0);
            }
            root.addView(mealTypeSpinner);
            break;
            case "activity":field(root,"Loại hoạt động",entry.nameOr(""),false);
            field(root,"Thời lượng (phút)",entry.amount==0?"":Formats.number(entry.amount),true);
            field(root,"Quãng đường km (tùy chọn)",entry.distanceKm==null?"":Formats.number(entry.distanceKm),true);
            field(root,"Năng lượng kcal (tùy chọn)",entry.calories==null?"":Formats.number(entry.calories),true);
            break;
            case JournalEntry.KIND_STEPS:
            field(root,"Số bước",Long.toString(Math.round(entry.amount)),true)
                    .setInputType(InputType.TYPE_CLASS_NUMBER);
            break;
            case "sleep":field(root,"Kết thúc (dd/mm/yyyy HH:mm)",Formats.date(entry.endedAt==null?System.currentTimeMillis():entry.endedAt),false);
            field(root,"Thức giữa giấc (phút)",Formats.number(entry.awakeMinutes),true);
            field(root,"Chất lượng tự đánh giá (1–5)",String.valueOf(entry.quality),true);
            break;
            default:field(root,"Dung tích (ml)",entry.amount==0?"250":Formats.number(entry.amount),true);
        }
        if (!"nutrition".equals(entry.kind)) {
            noteField=field(root,"Ghi chú",entry.note,false);
            noteField.setSingleLine(false);
            MaterialButton scanBtn=(MaterialButton)getLayoutInflater().inflate(R.layout.widget_button,root,false);
            scanBtn.setText("Quét dữ liệu");
            scanBtn.setOnClickListener(v-> {
                if(ocrHelper!=null)ocrHelper.showSourceChooser();
            });
            root.addView(scanBtn);
        }
        if(saved!=null)for(int i=0;i<fields.size();i++)fields.get(i).setText(saved.getString("f"+i));
        String dialogTitle = "Ghi nhật ký uống nước";
        if ("nutrition".equals(entry.kind)) dialogTitle = "Thêm món ăn";
        else if ("activity".equals(entry.kind)) dialogTitle = "Ghi nhật ký hoạt động";
        else if (JournalEntry.KIND_STEPS.equals(entry.kind)) dialogTitle = "Ghi nhật ký bước chân";
        else if ("sleep".equals(entry.kind)) dialogTitle = "Ghi nhật ký giấc ngủ";
        AlertDialog dialog=new AlertDialog.Builder(requireContext()).setTitle(dialogTitle).setView(scroll).setNegativeButton("Hủy",null).setPositiveButton("Lưu",null).create();
        dialog.setOnShowListener(d-> {
            dialog.getButton(-1).setOnClickListener(v->save());
        }
        );
        return dialog;
    }
    private void save() {
        try {
            JournalEntry e=new JournalEntry();
            e.id=entry.id;
            e.kind=entry.kind;
            e.startedAt=date(0);
            if(e.startedAt>System.currentTimeMillis()) {
                fields.get(0).setError("Không ghi nhật ký ở tương lai");
                return;
            }
            switch(e.kind) {
                case "nutrition":
                e.title=value(1);
                e.calories=opt(2);
                String prot=value(3);
                String carb=value(4);
                String fat=value(5);
                if(e.title.isEmpty()) {
                    fields.get(1).setError("Vui lòng nhập tên món ăn");
                    throw new IllegalArgumentException("Vui lòng nhập tên món ăn");
                }
                if(mealTypeSpinner!=null) {
                    e.category=(String)mealTypeSpinner.getSelectedItem();
                } else {
                    e.category="Bữa sáng";
                }
                StringBuilder sb=new StringBuilder();
                if(!prot.isEmpty())sb.append(prot).append("g protein");
                if(!carb.isEmpty()){if(sb.length()>0)sb.append(", ");sb.append(carb).append("g carb");}
                if(!fat.isEmpty()){if(sb.length()>0)sb.append(", ");sb.append(fat).append("g fat");}
                if(sb.length()>0){
                    e.portion=sb.toString();
                } else if(entry.portion!=null&&!entry.portion.isEmpty()){
                    e.portion=entry.portion;
                } else {
                    e.portion="1 khẩu phần";
                }
                break;
                case "activity":e.title=value(1);
                e.amount=num(2,1,1440);
                e.distanceKm=opt(3);
                e.calories=opt(4);
                if(e.title.isEmpty())throw new IllegalArgumentException("Nhập loại hoạt động");
                break;
                case JournalEntry.KIND_STEPS:
                e.title=entry.nameOr("Bước chân");
                e.amount=num(1,1,Integer.MAX_VALUE);
                break;
                case "sleep":e.endedAt=date(1);
                e.awakeMinutes=num(2,0,1440);
                double q=num(3,1,5);
                if(q!=Math.rint(q))throw new IllegalArgumentException("Chất lượng là số nguyên từ 1 đến 5");
                e.quality=(int)q;
                if(e.endedAt>System.currentTimeMillis())throw new IllegalArgumentException("Giờ kết thúc không được ở tương lai");
                HealthMath.sleepMinutes(e.startedAt,e.endedAt,e.awakeMinutes);
                break;
                default:e.amount=num(1,1,10000);
            }
            if ("nutrition".equals(e.kind)) {
                e.note = "";
            } else {
                e.note = value(fields.size() - 1);
            }
            AlertDialog d=(AlertDialog)getDialog();
            d.getButton(-1).setEnabled(false);
            long initial=vm.saved.getValue();
            vm.saved.observe(this,x-> {
                if(x>initial)dismiss();
            }
            );
            vm.busy.observe(this,b-> {
                if(getDialog()!=null)((AlertDialog)getDialog()).getButton(-1).setEnabled(!b);
            }
            );
            vm.run(()->vm.wellness.saveJournal(e),true);
        }
        catch(Exception e) {
            Toast.makeText(requireContext(),e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }
    @Override public void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        for(int i=0;i<fields.size();i++)b.putString("f"+i,value(i));
    }
}
