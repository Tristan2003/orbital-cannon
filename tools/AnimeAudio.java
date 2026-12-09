import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.sound.sampled.*;

/** Original deterministic sound effects; no sampled media. Build-time only. */
class AnimeAudio {
    static final int RATE=44100;
    static final double TAU=2*Math.PI;
    static double s(double cycles){return Math.sin(TAU*cycles);}
    static double clamp(double x){return Math.max(0,Math.min(1,x));}
    static double smooth(double x){x=clamp(x);return x*x*(3-2*x);}
    static double decay(double t,double rate){return Math.exp(-t*rate);}
    static double chirp(double t,double f0,double f1,double duration){return f0*t+(f1-f0)*t*t/(2*duration);}
    static double ring(double t,double f,double d){return s(f*t)*decay(t,d);}
    record Cue(String name,double duration,double peak,double echo){}
    static final Cue[] CUES={
        new Cue("charge",11.05,.48,.12),new Cue("gravity",4.2,.43,.16),
        new Cue("descent",.40,.76,.06),new Cue("contact",.70,.78,.18),
        new Cue("snap",.27,.47,.09),new Cue("pulse",.23,.53,.04),
        new Cue("implosion",1.90,.85,.035),new Cue("blast",5.2,.94,.14),
        new Cue("crack",.43,.72,.08),new Cue("thunder",3.8,.66,.18),
        new Cue("aftermath",5.1,.43,.17),new Cue("lock",.32,.43,.06),
        new Cue("spear_charge",1.20,.62,.10),new Cue("spear_impact",2.40,.88,.16),
        new Cue("halo_open",.90,.57,.12),new Cue("halo_pulse",.44,.60,.08),new Cue("halo_deflect",.22,.49,.035),new Cue("halo_close",.78,.48,.13),
        new Cue("choir_charge",1.80,.68,.08),new Cue("choir_release",1.65,.88,.12),
        new Cue("cherub_deploy",.95,.62,.09),new Cue("cherub_bolt",.22,.53,.04),new Cue("cherub_final",1.35,.82,.14),
        new Cue("rift_lock",.50,.53,.06),new Cue("rift_commit",.82,.64,.08),new Cue("rift_cancel",.34,.45,.04),new Cue("relic_reject",.25,.40,.02),
        new Cue("blade_slash",0.52,0.76,0.08),
        new Cue("bow_fire",0.43,0.66,0.07),
        new Cue("bow_hit",0.75,0.8,0.1),
        new Cue("scythe_sweep",0.85,0.83,0.12),
        new Cue("aegis_open",0.65,0.65,0.09),
        new Cue("aegis_block",0.3,0.69,0.04),
        new Cue("aegis_close",0.56,0.5,0.08)
    };
    static float[] render(Cue cue){
        int n=(int)Math.round(cue.duration*RATE);
        float[] samples=new float[n];
        Random random=new Random(0xE0A11L+cue.name.hashCode());
        double lo=0,mid=0,hi=0,peak=0;
        for(int i=0;i<n;i++){
            double t=i/(double)RATE,u=t/cue.duration;
            double white=random.nextDouble()*2-1;
            lo+=.010*(white-lo);mid+=.085*(white-mid);hi+=.55*(white-hi);
            double grit=hi-mid,air=white-hi;
            double q=chirp(t,65,250,cue.duration),v;
            switch(cue.name){
                case "charge" -> v=(.28*s(38*t)+.17*s(59*t)+.11*s(2*q+.7*s(3.1*t))+.10*s(5.03*q+.22*s(7*t))+.23*lo+.065*grit)*(.23+.77*smooth(u))*(.76+.24*s(1.7*t+3*u*u));
                case "gravity" -> v=(.48*s(37*t+.18*s(.55*t))+.24*s(53*t)+.19*s(75*t)+.7*lo+.12*mid)*(.7+.3*s(1.3*t));
                case "descent" -> {double phase=chirp(t,3100,180,cue.duration);v=(.39*s(phase+.7*s(95*t))+.23*s(phase*1.51)+.48*grit+.13*air)*(.15+.85*smooth(u));}
                case "contact" -> v=.53*s(chirp(t,105,43,.70))*decay(t,5)+.26*s(chirp(t,670,95,.70))*decay(t,12)+.42*grit*decay(t,13)+.15*ring(t,1323,6)+.10*ring(t,2187,9);
                case "snap" -> v=(.49*ring(t,965,13)+.25*ring(t,1583,17)+.21*ring(t,2417,20)+.14*grit*decay(t,28));
                case "pulse" -> v=(.72*s(chirp(t,90,39,.23))+.25*mid)*decay(t,16);
                case "implosion" -> {
                    double phase=chirp(t,140,2900,cue.duration);
                    double vacuum=1.-smooth((u-.82)/.18);
                    v=(.44*s(phase+.85*s(32*t))+.18*s(phase*1.47)+.25*grit+.13*air+.30*s(chirp(t,67,34,cue.duration)))*(.12+.88*smooth(u))*vacuum;
                }
                case "blast" -> v=.65*s(chirp(t,78,30,5.2))*decay(t,1.05)+.23*s(chirp(t,151,61,5.2))*decay(t,1.9)+1.4*lo*decay(t,.83)+.75*mid*decay(t,2.4)+.50*grit*decay(t,13)+.12*ring(t,350,1.6);
                case "crack" -> v=(.68*grit+.24*air+.19*s(chirp(t,1800,190,.43))+.3*mid)*decay(t,15);
                case "thunder" -> v=(1.6*lo+.55*mid+.26*s(41*t)+.18*s(67*t))*(.72+.28*s(3*t))*decay(t,1.1);
                case "aftermath" -> v=(.35*s(39*t+.17*s(.7*t))+.17*s(62*t)+.12*s(124*t)+.7*lo+.1*ring(t,720,.8))*decay(t,.48);
                case "lock" -> v=.55*ring(t,1050,6)+.23*ring(t,1575,9)+.12*ring(t,2631,13);
                // Ancient machine / celestial resonance palette. All phases use sample-integrated chirps.
                case "spear_charge" -> {
                    double a=chirp(t,96,460,1.2),b=chirp(t,192,920,1.2);
                    double gate=.55+.45*s(5*t+3*u*u);
                    v=(.27*s(a+.45*s(32*t))+.18*s(b)+.14*s(1.498*b)+.10*s(2.002*b)+.24*s(chirp(t,41,63,1.2))+.40*lo+.09*grit)*(.12+.88*smooth(u))*gate;
                    v+=.18*ring(t,1168,10)+.12*ring(t,1752,12);
                }
                case "spear_impact" -> {
                    double p=chirp(t,126,31,2.4);
                    v=.59*s(p)*decay(t,1.6)+.29*s(1.5*p)*decay(t,3.2)+.80*lo*decay(t,1.1)+.65*grit*decay(t,14)+.16*air*decay(t,30);
                    v+=.20*ring(t,384,2.6)+.13*ring(t,577,3)+.10*ring(t,961,4);
                }
                case "halo_open" -> {
                    double a=chirp(t,145,230,.9),g=smooth(t/.18);
                    v=(.26*s(a+.33*s(8*t))+.22*s(1.5*a)+.18*s(2*a+.18*s(11*t))+.11*s(3*a)+.22*s(54*t)+.16*mid)*g*(.7+.3*s(2.2*t));
                    v+=.14*ring(t,925,4)+.09*ring(t,1387,6);
                }
                case "halo_pulse" -> {
                    double p=chirp(t,118,49,.44);
                    v=(.52*s(p)+.26*s(2*p)+.13*s(3*p)+.45*lo)*decay(t,6)+.15*ring(t,432,8)+.10*ring(t,648,10);
                }
                case "halo_deflect" -> {
                    double p=chirp(t,1700,490,.22);
                    v=(.48*s(p+.5*s(83*t))+.22*s(1.6*p)+.24*grit)*decay(t,16)+.13*ring(t,2540,24);
                }
                case "halo_close" -> {
                    double p=chirp(t,270,78,.78);
                    v=(.30*s(p)+.20*s(1.5*p)+.16*s(2*p)+.28*s(chirp(t,74,39,.78))+.32*lo)*decay(t,2.6)+.10*ring(t,645,5);
                }
                case "choir_charge" -> {
                    double a=chirp(t,54,190,1.8),b=chirp(t,108,760,1.8);
                    double flutter=.65+.35*s(3*t+12*u*u);
                    v=(.36*s(a)+.20*s(2*a+.6*s(17*t))+.16*s(b+.8*s(27*t))+.11*s(1.5*b)+.10*s(2.005*b)+.36*lo+.16*grit)*(.18+.82*smooth(u))*flutter*(1-smooth((u-.92)/.08));
                }
                case "choir_release" -> {
                    double p=chirp(t,112,36,1.65),releasePhase=chirp(t,520,85,1.65);
                    v=.66*s(p)*decay(t,2.3)+.25*s(2*p)*decay(t,3.7)+.32*s(releasePhase+.6*s(45*t))*decay(t,5)+.85*lo*decay(t,1.7)+.43*grit*decay(t,11)+.09*ring(t,1410,8);
                }
                case "cherub_deploy" -> {
                    v=.18*s(chirp(t,80,210,.95))*decay(t,1.2)+.15*s(chirp(t,220,540,.95))*decay(t,1.7);
                    for(int k=0;k<6;k++){double dt=t-k*.105;if(dt>=0){double f=560+115*k;v+=.23*ring(dt,f,19)+.12*ring(dt,1.5*f,24)+.15*grit*decay(dt,36);}}
                }
                case "cherub_bolt" -> {
                    double p=chirp(t,1900,230,.22);
                    v=(.46*s(p+.75*s(115*t))+.22*s(1.49*p)+.30*grit+.14*mid)*decay(t,15)+.14*s(chirp(t,220,65,.22))*decay(t,12);
                }
                case "cherub_final" -> {
                    double p=chirp(t,145,39,1.35);
                    v=.56*s(p)*decay(t,2.9)+.27*s(2*p)*decay(t,5)+.45*lo*decay(t,2.2)+.50*grit*decay(t,15);
                    for(int k=0;k<6;k++)v+=.085*ring(t,400+k*100,3+k*.4);
                }
                case "rift_lock" -> {
                    v=.35*ring(t,720,12)+.16*ring(t,1080,15);
                    double dt=t-.12;if(dt>=0)v+=.40*ring(dt,1080,9)+.20*ring(dt,1620,12)+.12*ring(dt,2160,16);
                    dt=t-.24;if(dt>=0)v+=.18*ring(dt,1440,10)+.11*ring(dt,2160,12);
                }
                case "rift_commit" -> {
                    double p=chirp(t,82,310,.82);
                    v=(.36*s(p)+.22*s(2*p+.4*s(30*t))+.16*s(3.01*p)+.35*lo)*(.2+.8*smooth(u))*(1-smooth((u-.85)/.15));
                    v+=.22*ring(t,240,9)+.18*ring(t,820,14)+.17*grit*decay(t,25);
                }
                case "rift_cancel" -> {double p=chirp(t,920,260,.34);v=(.48*s(p)+.24*s(1.5*p))*decay(t,8);}
                case "relic_reject" -> v=(.41*s(185*t)+.22*s(227*t)+.11*s(370*t))*decay(t,11);
                case "blade_slash" -> {
                    double a=chirp(t,1550,250,.52);
                    v=(.45*s(a+.48*s(83*t))+.52*grit+.13*air)*decay(t,7)+.24*ring(t,804,5)+.16*ring(t,1206,7)+.32*s(chirp(t,130,48,.52))*decay(t,7);
                }
                case "bow_fire" -> {
                    double a=chirp(t,240,2250,.43);
                    v=(.45*s(a+.8*s(75*t))+.19*s(a*1.51)+.33*grit)*decay(t,6)+.34*s(chirp(t,104,43,.43))*decay(t,9);
                }
                case "bow_hit" -> {
                    double a=chirp(t,130,36,.75);
                    v=.62*s(a)*decay(t,4)+.28*s(2*a)*decay(t,6)+.68*lo*decay(t,3)+.48*grit*decay(t,18)+.13*ring(t,940,8);
                }
                case "scythe_sweep" -> {
                    double a=chirp(t,2400,85,.85);
                    v=(.31*s(a+.9*s(66*t))+.19*s(1.49*a)+.43*grit+.18*air)*decay(t,4)+.46*s(chirp(t,87,33,.85))*decay(t,3.8)+.21*ring(t,325,4);
                }
                case "aegis_open" -> {
                    double a=chirp(t,135,310,.65);
                    v=(.30*s(a)+.22*s(a*1.5)+.19*s(a*2+.2*s(14*t))+.11*s(a*3)+.24*lo)*smooth(t/.14)+.13*ring(t,1100,7);
                }
                case "aegis_block" -> {
                    double a=chirp(t,420,75,.30);
                    v=.44*s(a)*decay(t,12)+.32*ring(t,660,10)+.22*ring(t,990,14)+.36*grit*decay(t,22);
                }
                case "aegis_close" -> {
                    double a=chirp(t,340,64,.56);
                    v=(.36*s(a)+.24*s(1.5*a)+.15*s(2*a)+.25*lo)*decay(t,3.6);
                }
                default -> throw new IllegalArgumentException(cue.name);
            }
            double attack=smooth(t/(cue.name.equals("blast")||cue.name.equals("crack")?.003:.012));
            double release=smooth((cue.duration-t)/(cue.name.equals("charge")?.65:cue.name.equals("implosion")?.18:cue.name.equals("descent")?.018:.07));
            v*=attack*release;
            int a=i-(int)(.079*RATE),b=i-(int)(.137*RATE);
            if(a>=0)v+=cue.echo*samples[a]*release;
            if(b>=0)v+=cue.echo*.5*samples[b]*release;
            v=Math.tanh(v*1.22);
            samples[i]=(float)v;peak=Math.max(peak,Math.abs(v));
        }
        if(!(peak>.001))throw new IllegalStateException("silent "+cue.name);
        for(int i=0;i<n;i++)samples[i]*=(float)(cue.peak/peak);
        return samples;
    }
    static void wav(Path path,float[] a)throws IOException{
        byte[] pcm=new byte[a.length*2];
        for(int i=0;i<a.length;i++){
            int v=(int)Math.round(Math.max(-1,Math.min(1,a[i]))*32767);
            pcm[2*i]=(byte)v;pcm[2*i+1]=(byte)(v>>>8);
        }
        try(var in=new AudioInputStream(new ByteArrayInputStream(pcm),new AudioFormat(RATE,16,1,true,false),a.length)){
            AudioSystem.write(in,AudioFileFormat.Type.WAVE,path.toFile());
        }
    }
    public static void main(String[] args)throws Exception{
        Path out=Path.of(args[0]);Files.createDirectories(out);
        String ffmpeg=args[1];
        Path tmp=Files.createTempDirectory("anime-audio-");
        try{
            for(Cue cue:CUES){
                Path wav=tmp.resolve(cue.name+".wav"),ogg=out.resolve(cue.name+".ogg");
                wav(wav,render(cue));
                int code=new ProcessBuilder(ffmpeg,"-hide_banner","-loglevel","error","-nostdin","-y","-i",wav.toString(),"-c:a","libvorbis","-q:a","5",ogg.toString()).inheritIO().start().waitFor();
                if(code!=0||!Files.isRegularFile(ogg)||Files.size(ogg)<1000)throw new IOException("Vorbis encoding failed: "+cue.name);
                Files.delete(wav);System.out.println("Generated "+cue.name+" ("+cue.duration+"s)");
            }
        }finally{
            try(var paths=Files.list(tmp)){for(Path p:paths.toList())Files.deleteIfExists(p);}
            Files.deleteIfExists(tmp);
        }
    }
}
