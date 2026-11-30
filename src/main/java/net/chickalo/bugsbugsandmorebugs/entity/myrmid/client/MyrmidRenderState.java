package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimFrame;

public class MyrmidRenderState extends LivingEntityRenderState {
    public MyrmidColony colony = MyrmidColony.UMBER;
    public final MyrmidAnimFrame anim = new MyrmidAnimFrame();
    public final net.minecraft.client.renderer.item.ItemStackRenderState heldItem = new net.minecraft.client.renderer.item.ItemStackRenderState();
    public net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodStage carriedBrood = net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodStage.NONE;
    public boolean carriedBroodPigmented;
}
