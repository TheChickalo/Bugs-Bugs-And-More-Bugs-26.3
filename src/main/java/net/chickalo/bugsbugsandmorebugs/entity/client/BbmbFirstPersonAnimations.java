package net.chickalo.bugsbugsandmorebugs.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/** Draft 6 authored first-person poses, sampled in seconds. Item-only; camera unchanged. */
@Environment(EnvType.CLIENT)
public final class BbmbFirstPersonAnimations {
    private BbmbFirstPersonAnimations() {}
    public enum Weapon {
        GREATSWORD(.08f,-.06f,0,-6,70,-34),
        HALBERD(.13f,-.08f,0,-6,74,-34);
        private final float[] hold;
        Weapon(float... hold) { this.hold=hold; }
        public float[] rest() { return hold.clone(); }
    }
    private enum Ease { LINEAR, IN_OUT, IN, OUT }
    private record Key(float time, Ease ease, float[] pose) {}
    private static Key k(float time, float... pose) { return new Key(time,Ease.IN_OUT,pose); }
    private static Key in(float time, float... pose) { return new Key(time,Ease.IN,pose); }
    private static Key out(float time, float... pose) { return new Key(time,Ease.OUT,pose); }
    private static Key rest(float time, Weapon w) { return k(time,w.rest()); }
    public enum Move {
        GREATSWORD_ATTACK(Weapon.GREATSWORD,.55f,-1,
            rest(0,Weapon.GREATSWORD),
            k(.35f,0,.10f,0,-4,100,-44),
            k(.40f,0,.10f,0,-4,104,-44),
            in(.55f,-.18f,.03f,-.24f,-16,1,-36),
            k(.70f,-.18f,.03f,-.24f,-16,-2,-36),
            rest(1,Weapon.GREATSWORD)),
        GREATSWORD_ATTACK_2(Weapon.GREATSWORD,.50f,-1,
            rest(0,Weapon.GREATSWORD),
            k(.35f,.18f,.06f,-.04f,48,30,-72),
            k(.40f,.18f,.06f,-.04f,52,30,-72),
            in(.55f,-.38f,.02f,-.20f,-55,8,-34),
            out(.70f,-.46f,-.02f,-.14f,-70,5,-34),
            rest(1,Weapon.GREATSWORD)),
        GREATSWORD_CHAIN_1(Weapon.GREATSWORD,.25f,.40f,
            rest(0,Weapon.GREATSWORD),
            k(.15f,.10f,.08f,-.02f,24,82,-52),
            in(.30f,-.42f,-.02f,-.16f,-62,14,-36),
            k(.40f,-.42f,-.02f,-.16f,-62,14,-36),
            rest(.75f,Weapon.GREATSWORD)),
        GREATSWORD_CHAIN_2(Weapon.GREATSWORD,.25f,.40f,
            k(0,-.42f,-.02f,-.16f,-62,14,-36),
            k(.10f,-.42f,-.02f,-.16f,-68,12,-34),
            in(.30f,.14f,.04f,-.10f,38,22,-72),
            k(.40f,.14f,.04f,-.10f,38,22,-72),
            rest(.75f,Weapon.GREATSWORD)),
        GREATSWORD_CHAIN_3(Weapon.GREATSWORD,.25f,.40f,
            k(0,.14f,.04f,-.10f,38,22,-72),
            k(.15f,0,.10f,0,-4,100,-44),
            in(.30f,-.14f,.03f,-.22f,-14,-1,-36),
            k(.40f,-.14f,.03f,-.22f,-14,-1,-36),
            rest(.75f,Weapon.GREATSWORD)),
        GREATSWORD_CHAIN_4(Weapon.GREATSWORD,.25f,.40f,
            k(0,-.14f,.03f,-.22f,-14,-1,-36),
            k(.15f,.08f,-.07f,-.18f,18,-12,-50),
            in(.30f,-.42f,-.02f,-.16f,-62,14,-36),
            k(.40f,-.42f,-.02f,-.16f,-62,14,-36),
            rest(.75f,Weapon.GREATSWORD)),
        HALBERD_ATTACK(Weapon.HALBERD,.20f,-1,
            rest(0,Weapon.HALBERD),
            k(.10f,.04f,-.02f,.10f,-10,16,-40),
            in(.20f,-.17f,-.02f,-.40f,-15,8,-40),
            k(.25f,-.17f,-.02f,-.40f,-15,8,-40),
            rest(.45f,Weapon.HALBERD)),
        HALBERD_CHAIN_1(Weapon.HALBERD,.10f,.20f,
            rest(0,Weapon.HALBERD),
            in(.10f,-.17f,-.02f,-.40f,-15,8,-40),
            k(.20f,-.02f,-.02f,-.02f,-14,19,-40),
            rest(.45f,Weapon.HALBERD)),
        HALBERD_CHAIN_2(Weapon.HALBERD,.10f,.20f,
            k(0,-.02f,-.02f,-.02f,-14,19,-40),
            in(.10f,-.17f,.13f,-.40f,-15,23,-40),
            k(.20f,-.02f,.04f,-.02f,-14,27,-40),
            rest(.45f,Weapon.HALBERD)),
        HALBERD_CHAIN_3(Weapon.HALBERD,.10f,.20f,
            k(0,-.02f,.04f,-.02f,-14,27,-40),
            in(.10f,-.17f,-.02f,-.40f,-15,8,-40),
            k(.20f,-.02f,-.02f,-.02f,-14,19,-40),
            rest(.45f,Weapon.HALBERD));

        public final Weapon weapon;
        public final float hitTime, handOverTime;
        private final Key[] keys;
        Move(Weapon weapon,float hitTime,float handOverTime,Key... keys) {
            this.weapon=weapon; this.hitTime=hitTime; this.handOverTime=handOverTime; this.keys=keys;
        }
        public float length() { return keys[keys.length-1].time(); }
        public Move next() {
            return switch(this) {
                case GREATSWORD_CHAIN_1 -> GREATSWORD_CHAIN_2;
                case GREATSWORD_CHAIN_2 -> GREATSWORD_CHAIN_3;
                case GREATSWORD_CHAIN_3 -> GREATSWORD_CHAIN_4;
                case GREATSWORD_CHAIN_4 -> GREATSWORD_CHAIN_2;
                case HALBERD_CHAIN_1 -> HALBERD_CHAIN_2;
                case HALBERD_CHAIN_2 -> HALBERD_CHAIN_3;
                case HALBERD_CHAIN_3 -> HALBERD_CHAIN_2;
                default -> null;
            };
        }
    }
    public static float[] sample(Move move,float seconds) {
        Key[] keys=move.keys;
        if(seconds<=keys[0].time()) return keys[0].pose().clone();
        for(int i=1;i<keys.length;i++) {
            if(seconds<=keys[i].time()) {
                Key a=keys[i-1],b=keys[i];
                float t=(seconds-a.time())/(b.time()-a.time());
                return blend(a.pose(),b.pose(),ease(b.ease(),t));
            }
        }
        return keys[keys.length-1].pose().clone();
    }
    public static float[] blend(float[] a,float[] b,float t) {
        float[] result=new float[a.length];
        for(int i=0;i<a.length;i++) result[i]=a[i]+(b[i]-a[i])*t;
        return result;
    }
    private static float ease(Ease ease,float t) {
        return switch(ease) {
            case LINEAR -> t;
            case IN_OUT -> (float)(.5-.5*Math.cos(Math.PI*t));
            case IN -> (float)Math.pow(t,2.2);
            case OUT -> 1f-(1f-t)*(1f-t)*(1f-t);
        };
    }
    public static void apply(PoseStack stack,Weapon weapon,float[] pose,int invert) {
        float[] hold=weapon.hold;
        stack.translate(invert*pose[0],pose[1],pose[2]);
        stack.rotateDegrees(Axis.YP,-invert*pose[3]);
        stack.rotateDegrees(Axis.XP,pose[4]);
        stack.rotateDegrees(Axis.ZP,invert*pose[5]);
        stack.rotateDegrees(Axis.ZP,-invert*hold[5]);
        stack.rotateDegrees(Axis.XP,-hold[4]);
        stack.rotateDegrees(Axis.YP,invert*hold[3]);
        stack.translate(-invert*hold[0],-hold[1],-hold[2]);
    }
}
