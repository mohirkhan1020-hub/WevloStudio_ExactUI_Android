package com.wevlo.studio.ui.custom;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.Spannable;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.AttributeSet;
import androidx.appcompat.widget.AppCompatEditText;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LineNumberEditText extends AppCompatEditText {
    private final Rect rect = new Rect();
    private final Paint paint = new Paint();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable highlightTask;
    private boolean busy = false;

    private static final Pattern KEYWORDS = Pattern.compile("\\b(package|import|public|private|class|void|int|boolean|String|return|new|if|else|for|while|final|static|null|true|false|override|fun|val|var|Widget|def)\\b");
    private static final Pattern STRINGS = Pattern.compile("\"([^\\\"]|\\.)*\"");

    public LineNumberEditText(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#6272A4"));
        paint.setTextSize(32f);
        paint.setAntiAlias(true);
        setPadding(90, getPaddingTop(), getPaddingRight(), getPaddingBottom());

        addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (busy || s.length() > 16000) return;
                if (highlightTask != null) handler.removeCallbacks(highlightTask);
                highlightTask = () -> {
                    busy = true;
                    for (ForegroundColorSpan sp : s.getSpans(0, s.length(), ForegroundColorSpan.class)) s.removeSpan(sp);
                    Matcher m1 = KEYWORDS.matcher(s);
                    while (m1.find()) s.setSpan(new ForegroundColorSpan(Color.parseColor("#FF79C6")), m1.start(), m1.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    Matcher m2 = STRINGS.matcher(s);
                    while (m2.find()) s.setSpan(new ForegroundColorSpan(Color.parseColor("#F1FA8C")), m2.start(), m2.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    busy = false;
                };
                handler.postDelayed(highlightTask, 280);
            }
        });
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int baseline = getBaseline();
        int max = Math.min(getLineCount(), 500);
        for (int i = 0; i < max; i++) {
            canvas.drawText(String.valueOf(i + 1), rect.left + 14, baseline, paint);
            baseline += getLineHeight();
        }
        super.onDraw(canvas);
    }
}
