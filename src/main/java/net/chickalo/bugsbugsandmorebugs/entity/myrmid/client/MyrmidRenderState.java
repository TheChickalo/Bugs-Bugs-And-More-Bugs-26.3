package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimFrame;

public class MyrmidRenderState extends LivingEntityRenderState {
    public MyrmidColony colony = MyrmidColony.UMBER;
    public final MyrmidAnimFrame anim = new MyrmidAnimFrame();
}
