package com.example.orbitalcannon.client;
import com.example.orbitalcannon.EdenMode;
/** Pure presentation palette; no gameplay changes. */
final class EdenVisualStyle {
    static int color(EdenMode mode){return switch(mode){
        case SERAPH->0xFFCAE8FF;case JUDGEMENT->0xFFFFD998;case REVENANT->0xFFC18AFF;
        case HORIZON->0xFF89B8FF;case AEGIS->0xFF80FFEF;case HALO->0xFF7CFFD1;
        case CHERUB->0xFFF5E4FF;case CHOIR->0xFFFF91D9;
    };}
    static double lensStrength(EdenMode mode,boolean using,boolean sneaking){
        return mode==EdenMode.HORIZON&&using?.90:mode==EdenMode.AEGIS&&sneaking?.78:.58;
    }
    private EdenVisualStyle(){}
}
