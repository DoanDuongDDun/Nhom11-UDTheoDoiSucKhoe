package com.example.vitality.graphics;
import android.content.Context;
import android.util.AttributeSet;
import android.graphics.*;
import android.view.View;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import java.text.SimpleDateFormat;
import java.util.*;
import com.example.vitality.utils.Formats;
import com.example.vitality.utils.SymptomLogic;
public class TrendView extends View  {
    private static final int AXIS=0xff747B88,LINE=0xff2E8C68;
    // Dữ liệu đã sắp theo thời gian (cũ → mới) và các giá trị dẫn xuất tính một lần trong setData, không tính lại ở mỗi lần vẽ.
    private long[] times=new long[0];
    private double[] values=new double[0];
    private double min,max;
    private boolean zeroBaseline;
    private boolean severityScale;
    private int severityDays=7,selected=-1,pressedPoint=-1;
    private long severityStart,severityEnd;
    private long latestDay,panStartEnd;
    private boolean panning,verticalGesture;
    private float plotWidth;
    private float downX,downY;
    private long start,end;
    private String maxLabel="",minLabel="",startLabel="",endLabel="";
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path trend=new Path();
    private final float density;
    private float[] xs=new float[0],ys=new float[0];
    public TrendView(Context c,AttributeSet a) {
        super(c,a);
        density=getResources().getDisplayMetrics().density;
    }
    public void setZeroBaseline(boolean enabled) {
        zeroBaseline=enabled;
    }
    public void setSeverityScale(int days,long now) {
        severityScale=true;
        zeroBaseline=true;
        severityDays=days;
        severityEnd=Formats.dayStart(now);
        latestDay=severityEnd;
        severityStart=Formats.addDays(severityEnd,1-days);
        setClickable(true);
        setContentDescription("Biểu đồ mức độ triệu chứng. Vuốt ngang để đổi khoảng ngày. Chạm vào một chấm để xem ngày và mức độ.");
    }
    public void setData(List<Long> t,List<Double> v) {
        int n=t.size();
        selected=-1;
        // Measurement history arrives newest first; draw every series oldest first.
        Integer[] order=new Integer[n];
        for(int i=0;i<n;i++)order[i]=i;
        Arrays.sort(order,Comparator.comparingLong(t::get));
        times=new long[n];
        values=new double[n];
        xs=new float[n];
        ys=new float[n];
        for(int i=0;i<n;i++) {
            times[i]=t.get(order[i]);
            values[i]=v.get(order[i]);
        }
        if(n>0) {
            min=Double.POSITIVE_INFINITY;
            max=Double.NEGATIVE_INFINITY;
            for(double x:values) {
                if(x<min)min=x;
                if(x>max)max=x;
            }
            if(zeroBaseline) {
                min=0;
                max=Math.max(1,max);
            }
            if(severityScale) {
                min=1;
                max=3;
            }
            start=times[0];
            end=times[n-1];
            maxLabel=String.format(Locale.getDefault(),"%.0f",max);
            minLabel=String.format(Locale.getDefault(),"%.0f",min);
            if(severityScale) {
                minLabel="Nhẹ";
                maxLabel="Nặng";
            }
            startLabel=Formats.day(start);
            endLabel=end!=start?Formats.day(end):"";
        }
        invalidate();
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(30);
        p.setColor(AXIS);
        if(values.length==0) {
            c.drawText("Chưa ghi nhận trong khoảng này",16,50,p);
            return;
        }
        if(severityScale) {
            drawSeverityChart(c);
            return;
        }
        float inset=zeroBaseline?12*density:0;
        float top=zeroBaseline?24*density:20;
        float left=zeroBaseline?inset+Math.max(p.measureText(maxLabel),p.measureText(minLabel))+10*density:70;
        float bottom=zeroBaseline?getHeight()-28*density:getHeight()-38;
        float right=zeroBaseline?getWidth()-12*density:getWidth()-15;
        float w=zeroBaseline?right-left:getWidth()-90;
        float h=zeroBaseline?bottom-top:getHeight()-70;
        p.setStrokeWidth(2);
        c.drawLine(left,top,left,bottom,p);
        c.drawLine(left,bottom,right,bottom,p);
        p.setTextSize(24);
        c.drawText(maxLabel,inset,zeroBaseline?top+8:30,p);
        c.drawText(minLabel,inset,bottom,p);
        if(severityScale)c.drawText("Vừa",inset,(top+bottom)/2+8,p);
        p.setTextSize(20);
        float dateY=zeroBaseline?getHeight()-10*density:getHeight()-8;
        c.drawText(startLabel,left,dateY,p);
        if(end!=start)c.drawText(endLabel,zeroBaseline?right-p.measureText(endLabel):getWidth()-p.measureText(endLabel)-4,dateY,p);
        p.setColor(LINE);
        trend.rewind();
        long span=end-start;
        double range=max-min;
        for(int i=0;i<values.length;i++) {
            float x=left+(span==0?w/2:(times[i]-start)*w/span);
            float y=bottom-(range==0?h/2:(float)((values[i]-min)*h/range));
            xs[i]=x;
            ys[i]=y;
            if(i==0)trend.moveTo(x,y);
            else if(!severityScale||Formats.addDays(times[i-1],1)==times[i])trend.lineTo(x,y);
            else trend.moveTo(x,y);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2*density);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawPath(trend,p);
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<xs.length;i++) {
            p.setColor(Color.WHITE);
            c.drawCircle(xs[i],ys[i],4*density,p);
            p.setColor(LINE);
            c.drawCircle(xs[i],ys[i],2.7f*density,p);
        }
    }
    private float severityX(long day,float left,float width) {
        long span=severityEnd-severityStart;
        return left+(span==0?width/2:(day-severityStart)*width/span);
    }
    /** Trục ngày cố định theo khoảng đang xem, độc lập với số bản ghi. */
    private void drawSeverityChart(Canvas c) {
        float scaled=getResources().getDisplayMetrics().scaledDensity;
        float top=38*density,bottom=getHeight()-34*density;
        p.setTextSize(11*scaled);
        float left=12*density+p.measureText("Nặng")+9*density;
        float right=getWidth()-20*density,width=right-left;
        plotWidth=width;
        if(width<=0||bottom<=top)return;
        float dateSize=Math.min(11*scaled,width/(severityDays<=7?6:6)/3.1f);
        p.setStyle(Paint.Style.FILL);
        if(selected<0) {
            p.setColor(AXIS);
            c.drawText(Formats.day(severityStart)+" – "+Formats.day(severityEnd),left,21*density,p);
        }
        p.setStrokeWidth(density);
        p.setColor(0xffDCE6E3);
        for(int level=1;level<=3;level++) {
            float y=bottom-(level-1)*(bottom-top)/2;
            c.drawLine(left,y,right,y,p);
        }
        int step=severityDays<=7?1:5;
        SimpleDateFormat date=new SimpleDateFormat("dd/MM",Locale.getDefault());
        float lastLabelRight=-Float.MAX_VALUE;
        for(int i=0;i<severityDays;i++) {
            if(i%step!=0&&i!=severityDays-1)continue;
            long day=Formats.addDays(severityStart,i);
            float x=severityX(day,left,width);
            p.setColor(0xffE3ECE8);
            c.drawLine(x,top,x,bottom,p);
            p.setTextSize(dateSize);
            String label=date.format(new Date(day));
            float labelWidth=p.measureText(label);
            float labelX=Math.max(4*density,Math.min(getWidth()-4*density-labelWidth,x-labelWidth/2));
            if(labelX>=lastLabelRight+2*density) {
                p.setColor(AXIS);
                c.drawText(label,labelX,bottom+20*density,p);
                lastLabelRight=labelX+labelWidth;
            }
        }
        p.setTextSize(11*scaled);
        p.setColor(AXIS);
        String[] levels={"Nhẹ","Vừa","Nặng"};
        for(int level=1;level<=3;level++) {
            float y=bottom-(level-1)*(bottom-top)/2;
            c.drawText(levels[level-1],12*density,y-(p.ascent()+p.descent())/2,p);
        }
        trend.rewind();
        for(int i=0;i<times.length;i++) {
            xs[i]=severityX(times[i],left,width);
            ys[i]=bottom-(float)(values[i]-1)*(bottom-top)/2f;
            if(i>0)trend.lineTo(xs[i],ys[i]);
            else trend.moveTo(xs[i],ys[i]);
        }
        p.setColor(LINE);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2*density);
        c.save();
        c.clipRect(left-5*density,top-6*density,right+5*density,bottom+6*density);
        c.drawPath(trend,p);
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<xs.length;i++) {
            if(times[i]<severityStart||times[i]>severityEnd)continue;
            p.setColor(Color.WHITE);
            c.drawCircle(xs[i],ys[i],5*density,p);
            p.setColor(LINE);
            c.drawCircle(xs[i],ys[i],3.5f*density,p);
        }
        c.restore();
        if(selected>=0&&selected<times.length) {
            String label=Formats.day(times[selected])+" · "+levels[(int)values[selected]-1];
            p.setTextSize(12*scaled);
            float boxWidth=p.measureText(label)+20*density;
            float boxLeft=Math.max(6*density,Math.min(getWidth()-boxWidth-6*density,xs[selected]-boxWidth/2));
            p.setColor(0xff21694F);
            c.drawRoundRect(boxLeft,4*density,boxLeft+boxWidth,30*density,8*density,8*density,p);
            p.setColor(Color.WHITE);
            c.drawText(label,boxLeft+10*density,17*density-(p.ascent()+p.descent())/2,p);
        }
    }
    private int pointAt(float x,float y) {
        int found=-1;
        float best=24*density*24*density;
        for(int i=0;i<xs.length;i++) {
            if(times[i]<severityStart||times[i]>severityEnd)continue;
            float dx=x-xs[i],dy=y-ys[i],distance=dx*dx+dy*dy;
            if(distance<best) { best=distance;found=i; }
        }
        return found;
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        if(!severityScale)return super.onTouchEvent(event);
        switch(event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressedPoint=pointAt(event.getX(),event.getY());
                downX=event.getX();downY=event.getY();
                panStartEnd=severityEnd;
                panning=false;verticalGesture=false;
                return true;
            case MotionEvent.ACTION_MOVE:
                int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
                float dx=event.getX()-downX,dy=event.getY()-downY;
                if(!panning&&!verticalGesture) {
                    if(Math.abs(dx)>slop&&Math.abs(dx)>Math.abs(dy)) {
                        panning=true;pressedPoint=-1;selected=-1;
                        getParent().requestDisallowInterceptTouchEvent(true);
                    } else if(Math.abs(dy)>slop) {
                        verticalGesture=true;pressedPoint=-1;
                    }
                }
                if(panning&&plotWidth>0&&times.length>0) {
                    int shift=Math.round(-dx/plotWidth*(severityDays-1));
                    severityEnd=SymptomLogic.clampChartEnd(Formats.addDays(panStartEnd,shift),times[0],latestDay);
                    severityStart=Formats.addDays(severityEnd,1-severityDays);
                    setContentDescription("Khoảng ngày "+Formats.day(severityStart)+" đến "+Formats.day(severityEnd));
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if(!panning&&!verticalGesture&&pressedPoint>=0) {
                    selected=pressedPoint;
                    setContentDescription(Formats.day(times[selected])+" · "+
                        com.example.vitality.utils.SymptomLogic.severityLabel((int)values[selected]));
                    performClick();
                    invalidate();
                }
                pressedPoint=-1;
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressedPoint=-1;
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:return super.onTouchEvent(event);
        }
    }
    @Override public boolean performClick() {
        super.performClick();
        return true;
    }
}
