package com.example.vitality;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
import com.example.vitality.data.entity.Symptom;
import com.example.vitality.utils.*;
public class SymptomLogicTest  {
    private static final long DAY=86400000L;
    private Symptom symptom(String name,int severity,long at) {
        Symptom s=new Symptom();
        s.name=name;
        s.severity=severity;
        s.occurredAt=at;
        return s;
    }
    @Test public void dailyChartsShowOneSeverityAndSkipMissingDays() {
        long today=Formats.dayStart(System.currentTimeMillis());
        long now=today+12*3600000L;
        List<Symptom> list=Arrays.asList(
            symptom("Đau đầu",1,today+1000),
            symptom("dau dau",2,today+2000),
            symptom("Đau bụng",3,Formats.addDays(today,-2)+1000),
            symptom("Ho",1,Formats.addDays(today,-3)+1000),
            symptom("Sốt",1,now+1000));
        Map<String,TreeMap<Long,Double>> result=SymptomLogic.dailySeverities(list,3,now);
        assertEquals(2,result.size());
        assertEquals(1,result.get("Đau đầu").size());
        assertEquals(2d,result.get("Đau đầu").get(today),0);
        assertFalse(result.get("Đau đầu").containsKey(Formats.addDays(today,-1)));
        assertEquals(3d,result.get("Đau bụng").get(Formats.addDays(today,-2)),0);
        assertFalse(result.get("Đau bụng").containsKey(today));
        Collections.reverse(list);
        assertEquals(2d,SymptomLogic.dailySeverities(list,3,now).get("dau dau").get(today),0);
        assertTrue(SymptomLogic.dailySeverities(Collections.emptyList(),7,now).isEmpty());
    }
    @Test public void chartHistoryIncludesOlderDaysAndClampsPanning() {
        long today=Formats.dayStart(System.currentTimeMillis()),old=Formats.addDays(today,-60);
        List<Symptom> list=Arrays.asList(symptom("Ho",2,old),symptom("Ho",1,today),symptom("Sốt",1,today+Formats.DAY_MS));
        assertEquals(2,SymptomLogic.severityHistory(list,today).get("Ho").size());
        assertFalse(SymptomLogic.severityHistory(list,today).containsKey("Sốt"));
        assertEquals(old,SymptomLogic.clampChartEnd(Formats.addDays(old,-5),old,today));
        assertEquals(today,SymptomLogic.clampChartEnd(Formats.addDays(today,5),old,today));
        assertEquals(Formats.addDays(today,-10),SymptomLogic.clampChartEnd(Formats.addDays(today,-10),old,today));
    }
    @Test public void duplicateSymptomDayRejectedButOtherDaysAndNamesAllowed() {
        long today=Formats.dayStart(System.currentTimeMillis());
        Symptom old=symptom("Đau đầu",1,today+1000);
        old.id=5;
        List<Symptom> list=Collections.singletonList(old);
        assertSame(old,SymptomLogic.dailyConflict(list,symptom("  DAU dau  ",3,today+2000)));
        assertNull(SymptomLogic.dailyConflict(list,symptom("Đau đầu",2,Formats.addDays(today,1))));
        assertNull(SymptomLogic.dailyConflict(list,symptom("Đau bụng",2,today+2000)));
        Symptom edit=symptom("Đau đầu",2,today+2000);
        edit.id=5;
        assertNull(SymptomLogic.dailyConflict(list,edit));
    }
    @Test public void identicalInputIgnoresCaseDiacriticsAndHiddenSeconds() {
        long minute=Formats.dayStart(System.currentTimeMillis())+3600000L;
        Symptom old=symptom("Đau đầu",1,minute+24000);
        old.note="Ghi chú";
        Symptom input=symptom(" DAU dau ",1,minute);
        input.note=" Ghi chú ";
        assertTrue(SymptomLogic.sameInput(old,input));
        input.severity=2;
        assertFalse(SymptomLogic.sameInput(old,input));
        input.severity=1;input.occurredAt=minute+60000;
        assertFalse(SymptomLogic.sameInput(old,input));
        input.occurredAt=minute;input.note="Nội dung khác";
        assertFalse(SymptomLogic.sameInput(old,input));
    }
    @Test public void confirmedDailyUpdatePreservesIdentityAndReplacesEnteredFields() {
        long today=Formats.dayStart(System.currentTimeMillis());
        Symptom old=symptom("Đau đầu",1,today+3600000);
        old.id=9;old.createdAt=today-1000;old.note="Cũ";
        Symptom input=symptom("dau dau",2,today+7200000);
        input.note="Mới";
        Symptom update=SymptomLogic.dailyUpdate(old,input);
        assertEquals(9,update.id);
        assertEquals(old.createdAt,update.createdAt);
        assertEquals("Đau đầu",update.name);
        assertEquals(2,update.severity);
        assertEquals(input.occurredAt,update.occurredAt);
        assertEquals("Mới",update.note);
        assertEquals(1,old.severity);
        assertEquals("Cũ",old.note);
        assertNull(SymptomLogic.dailyConflict(Collections.singletonList(old),update));
    }
    @Test(expected=IllegalArgumentException.class) public void dailyUpdateCannotReplaceAnotherDay() {
        long today=Formats.dayStart(System.currentTimeMillis());
        SymptomLogic.dailyUpdate(symptom("Ho",1,today),symptom("Ho",2,Formats.addDays(today,1)));
    }
    @Test public void normalizeRemovesVietnameseDiacritics() {
        assertEquals("dau dau",SymptomLogic.normalize("Đau đầu"));
        assertEquals("buon non",SymptomLogic.normalize("  Buồn   NÔN "));
        assertEquals("chong mat",SymptomLogic.normalize("Chóng mặt"));
    }
    @Test public void searchWorksWithoutDiacritics() {
        assertTrue(SymptomLogic.matches("Đau đầu","dau dau"));
        assertTrue(SymptomLogic.matches("Đau đầu","ĐAU ĐẦU"));
        assertTrue(SymptomLogic.matches("Mệt mỏi","met"));
        assertTrue(SymptomLogic.matches("Ho",""));
        assertFalse(SymptomLogic.matches("Sốt","dau"));
    }
    @Test public void futureTimeRejected() {
        assertTrue(SymptomLogic.validTime(1000,1000));
        assertFalse(SymptomLogic.validTime(1001,1000));
    }
    @Test public void severeSymptomNeedsAdvice() {
        assertTrue(SymptomLogic.needsMedicalAdvice(SymptomLogic.SEVERE,1));
        assertFalse(SymptomLogic.needsMedicalAdvice(SymptomLogic.MODERATE,2));
        assertTrue(SymptomLogic.needsMedicalAdvice(SymptomLogic.MILD,3));
    }
    @Test public void consecutiveDaysCounted() {
        long today=System.currentTimeMillis();
        List<Symptom> existing=new ArrayList<>();
        existing.add(symptom("Đau đầu",1,today-DAY));
        existing.add(symptom("dau dau",1,today-2*DAY));
        existing.add(symptom("Ho",1,today-DAY));
        assertEquals(3,SymptomLogic.streakDays(existing,symptom("Đau đầu",1,today)));
        assertEquals(2,SymptomLogic.streakDays(existing,symptom("Ho",1,today)));
    }
    @Test public void gapBreaksStreak() {
        long today=System.currentTimeMillis();
        List<Symptom> existing=new ArrayList<>();
        existing.add(symptom("Sốt",1,today-3*DAY));
        assertEquals(1,SymptomLogic.streakDays(existing,symptom("Sốt",1,today)));
    }
    @Test public void editingIgnoresOldVersionOfSameRecord() {
        long today=System.currentTimeMillis();
        Symptom old=symptom("Ho",1,today-DAY);
        old.id=5;
        List<Symptom> existing=new ArrayList<>();
        existing.add(old);
        Symptom edited=symptom("Ho",1,today);
        edited.id=5;
        assertEquals(1,SymptomLogic.streakDays(existing,edited));
    }
    @Test public void adviceMentionsDisclaimer() {
        long now=System.currentTimeMillis();
        List<Symptom> list=new ArrayList<>();
        list.add(symptom("Đau đầu",3,now-1000));
        String text=SymptomLogic.advice(list,now);
        assertTrue(text.contains("Đau đầu"));
        assertTrue(text.contains("không thay thế chẩn đoán y tế"));
        assertTrue(text.contains("đi khám"));
        assertTrue(SymptomLogic.advice(new ArrayList<>(),now).contains("không thay thế chẩn đoán y tế"));
    }
    @Test public void bmiWarningOnlyOutsideNormalRange() {
        assertNull(HealthMath.bmiWarning(22));
        assertNull(HealthMath.bmiWarning(18.5));
        assertNotNull(HealthMath.bmiWarning(17));
        assertNotNull(HealthMath.bmiWarning(25));
        assertNull(HealthMath.bmiWarning(Double.NaN));
    }
    @Test(expected=IllegalArgumentException.class) public void weightAbove300Rejected() {
        Validation.number("301",Validation.BODY_RANGES[1][0],Validation.BODY_RANGES[1][1]);
    }
    @Test public void progressScoreAveragesAndCaps() {
        assertEquals(50,HealthMath.progressScore(1,0),0);
        assertEquals(100,HealthMath.progressScore(2,3),0);
        assertEquals(0,HealthMath.progressScore(),0);
        assertEquals(50,HealthMath.progressScore(Double.NaN,.5),0);
        assertEquals(0,HealthMath.progressScore(-1),0);
    }
    @Test public void streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        long today=Formats.dayStart(System.currentTimeMillis());
        java.util.Set<Long> days=new java.util.HashSet<>();
        days.add(today);
        long yesterday=Formats.dayStart(today-3600000L);
        days.add(yesterday);
        days.add(Formats.dayStart(yesterday-3600000L));
        assertEquals(3,HealthMath.currentStreak(days,today),0);
        days.remove(today);
        assertEquals(2,HealthMath.currentStreak(days,today),0);
        assertEquals(0,HealthMath.currentStreak(new java.util.HashSet<Long>(),today),0);
    }
    @Test public void initialsFromName() {
        assertEquals("AN",Formats.initials("An Nhiên"));
        assertEquals("A",Formats.initials("an"));
        assertEquals("VT",Formats.initials("  "));
    }
}
