package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidBroodAnimFrame;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodStage;

public class MyrmidBroodRenderState extends EntityRenderState {
    public MyrmidBroodStage stage = MyrmidBroodStage.NONE;
    public boolean pigmented;
    public float yRot;
    public final MyrmidBroodAnimFrame anim = new MyrmidBroodAnimFrame();
}
