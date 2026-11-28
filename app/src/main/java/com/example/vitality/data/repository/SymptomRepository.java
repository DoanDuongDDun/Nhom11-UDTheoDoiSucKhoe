package com.example.vitality.data.repository;
import android.content.Context;
import androidx.lifecycle.LiveData;
import java.util.List;
import com.example.vitality.data.dao.SymptomDao;
import com.example.vitality.data.database.VitalityDatabase;
import com.example.vitality.data.entity.Symptom;
import com.example.vitality.utils.Formats;
import com.example.vitality.utils.SymptomLogic;
/** Các hàm ghi/xóa chạy trên luồng nền (xem VitalityViewModel). */
public class SymptomRepository  {
    private final SymptomDao dao;
    private final VitalityDatabase database;
    public SymptomRepository(Context context) {
        database=VitalityDatabase.get(context);
        dao=database.symptoms();
    }
    public LiveData<List<Symptom>> observeAll() {
        return dao.observeAll();
    }
    public void save(Symptom s) {
        database.runInTransaction(()-> {
            long day=Formats.dayStart(s.occurredAt);
            if(SymptomLogic.dailyConflict(dao.between(day,Formats.addDays(day,1)),s)!=null)
                throw new IllegalStateException("Triệu chứng đã được ghi nhận trong ngày này");
            if(s.id==0)dao.insert(s);
            else if(dao.update(s)!=1)throw new IllegalStateException("Bản ghi không còn tồn tại");
        });
    }
    public void delete(Symptom s) {
        if(dao.delete(s)!=1)throw new IllegalStateException("Bản ghi không còn tồn tại");
    }
}
