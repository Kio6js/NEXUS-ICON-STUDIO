package io.nexus.retroicons;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Small original 5x7 dot lettering for the Nexus brand, not an external font. */
final class DotMatrix extends View {
    private static final String LETTERS="ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 :";
    private static final String[] GLYPHS={
        "0E11111F111111","1E11111E11111E","0F10101010100F","1E11111111111E","1F10101E10101F","1F10101E101010","0F10101711110F","1111111F111111","0E04040404040E","0702020212120C","11121418141211","1010101010101F","111B1515111111","11191513111111","0E11111111110E","1E11111E101010","0E11111115120D","1E11111E141211","0F10100E01011E","1F040404040404","1111111111110E","11111111110A04","11111115151B11","11110A040A1111","11110A04040404","1F01020408101F",
        "0E11131519110E","040C040404040E","0E11010204081F","1E01010E01011E","02060A121F0202","1F10101E01011E","0E10101E11110E","1F010204080808","0E11110E11110E","0E11110F01010E","00000000000000","00040000040000"};
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[][] dots;
    private final int color, columns;private float progress=1f;
    private ValueAnimator reveal;
    DotMatrix(Context c,String word,int color){super(c);this.color=color;columns=Math.max(1,word.length()*6-1);dots=new int[word.length()][7];for(int i=0;i<word.length();i++){int idx=LETTERS.indexOf(Character.toUpperCase(word.charAt(i)));if(idx>=0)for(int y=0;y<7;y++)dots[i][y]=Integer.parseInt(GLYPHS[idx].substring(y*2,y*2+2),16);}setContentDescription(word);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
    @Override protected void onDraw(Canvas c){super.onDraw(c);float pitch=Math.min(getWidth()/(float)columns,getHeight()/7f);if(pitch<=0)return;float x=(getWidth()-columns*pitch)/2,y=(getHeight()-7*pitch)/2;paint.setColor(color);
        for(int i=0;i<dots.length;i++)for(int row=0;row<7;row++)for(int bit=0;bit<5;bit++){int col=i*6+bit;if(col<columns*progress&&(dots[i][row]&(1<<(4-bit)))!=0)c.drawCircle(x+(col+.5f)*pitch,y+(row+.5f)*pitch,pitch*.34f,paint);}
    }
    void reveal(){if(!Motion.enabled(getContext()))return;cancel();progress=0;reveal=ValueAnimator.ofFloat(0f,1f);reveal.setDuration(760);reveal.addUpdateListener(a->{progress=(Float)a.getAnimatedValue();invalidate();});reveal.start();}
    private void cancel(){if(reveal!=null){reveal.cancel();reveal=null;}}
    @Override protected void onDetachedFromWindow(){cancel();super.onDetachedFromWindow();}
}
