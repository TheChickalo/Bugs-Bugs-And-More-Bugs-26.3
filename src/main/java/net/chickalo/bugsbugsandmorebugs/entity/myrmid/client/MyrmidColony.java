package net.chickalo.bugsbugsandmorebugs.entity.myrmid.client;

import net.minecraft.resources.Identifier;

/** Colony palettes. Every colony shares one model and one UV layout; only the PNG differs. */
public enum MyrmidColony {
    UMBER("umber"),
    RED_CLAY("red_clay"),
    OCHRE("ochre"),
    ASH("ash");

    public final Identifier texture;

    MyrmidColony(String name) {
        this.texture = Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", "textures/entity/myrmid/myrmid_worker_" + name + ".png");
    }
}
