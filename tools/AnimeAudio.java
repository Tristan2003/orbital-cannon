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
        new Cue("aftermath",5.1,.43,.17),new Cue("lock",.32,.43,.06)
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
