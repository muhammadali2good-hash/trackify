package app.trackify.local;
class Stats {
    static int delta(int before,int now){return before<0||now<before?0:now-before;}
    static boolean link(long before,long now,String day,String today){
        return now>before&&now-before<=45000&&day.equals(today);
    }
    static boolean plausible(double metres,long elapsedMillis){
        return elapsedMillis>0&&metres<=.08*elapsedMillis;
    }
    static boolean sample(long last,long now,float accuracy){
        return accuracy>=0&&accuracy<=50&&(last<0||now-last>=9500);
    }
}
