package com.example.orbitalcannon;
/** Stable ids: persisted on each stack and synchronized by the item component. */
public enum EdenMode {
    SERAPH("Seraph","Blade slash","LMB"),
    JUDGEMENT("Judgement","Targeted spear execution","LMB"),
    REVENANT("Revenant","Sweeping crescent","LMB"),
    HORIZON("Horizon","Charged gravity projectile","Hold RMB"),
    AEGIS("Aegis","Unlimited frontal ward","Hold Shift"),
    HALO("Halo","Gravity containment","RMB"),
    CHERUB("Cherub","Orbiting sentinels","RMB"),
    CHOIR("Choir","Heavy convergence blast","RMB");
    public final String label,description,control;
    EdenMode(String label,String description,String control){this.label=label;this.description=description;this.control=control;}
    public static boolean valid(int id){return id>=0&&id<values().length;}
    public static EdenMode fromId(int id){return valid(id)?values()[id]:SERAPH;}
    public boolean melee(){return this==SERAPH||this==JUDGEMENT||this==REVENANT;}
}
