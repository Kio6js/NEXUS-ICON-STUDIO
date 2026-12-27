package io.nexus.retroicons;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** The lens captures only the icon grid, never its own output. */
final class PrismPreview extends FrameLayout {
    private final LinearLayout grid;
    private final PrismDock lens;
    private final float unit;
    private float dx,dy;
    private int dp(int n){return Math.round(n*unit);}
    PrismPreview(Context c, PrismStyle style,int surface,int primary,int[] colors,int[] ids,String hint){
        super(c);
        unit=getResources().getDisplayMetrics().density;
        grid=new LinearLayout(c);
        grid.setOrientation(LinearLayout.VERTICAL);
        addView(grid,new LayoutParams(-1,-1));
        for(int i=0;i<3;i++){
            LinearLayout row=new LinearLayout(c);
            GradientDrawable tile=new GradientDrawable();
            tile.setColor(colors[i]);tile.setCornerRadius(dp(18));row.setBackground(tile);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);
            lp.setMargins(0,dp(2),0,dp(2));grid.addView(row,lp);
            for(int j=0;j<4;j++){
                ImageView image=new ImageView(c);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                image.setPadding(dp(5),dp(7),dp(5),dp(7));
                if(ids.length>0)image.setImageResource(ids[(i*4+j)%ids.length]);
                row.addView(image,new LinearLayout.LayoutParams(0,-1,1));
            }
        }
        lens=new PrismDock(c,grid,style.mode,surface,primary,unit*style.blur,unit*style.bend,style.tint,false);
        addView(lens,new LayoutParams(dp(158),dp(60),Gravity.CENTER));
        lens.setVisibility(style.active?VISIBLE:GONE);
        lens.setContentDescription(hint);
        lens.setOnClickListener(v->{v.setTranslationX(0);v.setTranslationY(0);lens.schedule();});
        lens.setOnTouchListener(new OnTouchListener(){
            float startX,startY;boolean moved;
            public boolean onTouch(View v, MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                        startX=e.getRawX();startY=e.getRawY();moved=false;
                        dx=v.getTranslationX();dy=v.getTranslationY();break;
                    case MotionEvent.ACTION_MOVE:
                        float x=e.getRawX()-startX,y=e.getRawY()-startY;
                        if(!moved&&Math.abs(x)+Math.abs(y)<dp(3))break;
                        moved=true;
                        v.setTranslationX(Math.max(-v.getLeft(),Math.min(getWidth()-v.getRight(),dx+x)));
                        v.setTranslationY(Math.max(-v.getTop(),Math.min(getHeight()-v.getBottom(),dy+y)));
                        lens.schedule();break;
                    case MotionEvent.ACTION_UP:
                        if(!moved)v.performClick();
                    case MotionEvent.ACTION_CANCEL:
                        v.getParent().requestDisallowInterceptTouchEvent(false);lens.schedule();break;
                }
                return true;
            }
        });
    }
    void update(PrismStyle style,boolean show){
        lens.setVisibility(show&&style.active?VISIBLE:GONE);
        if(lens.getVisibility()==VISIBLE){lens.tune(unit*style.blur,unit*style.bend,style.tint);lens.schedule();}
    }
}
