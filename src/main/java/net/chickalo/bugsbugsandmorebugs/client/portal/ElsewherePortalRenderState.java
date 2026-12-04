package net.chickalo.bugsbugsandmorebugs.client.portal;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

/** Everything the rift quads need, extracted once per frame per visible portal block. */
@Environment(EnvType.CLIENT)
public class ElsewherePortalRenderState extends BlockEntityRenderState {
    public boolean draw;
    public boolean alongX;
    /** This block's position inside its opening, in blocks. */
    public int localAlong;
    public int localUp;
    /** Packed vertex colour: see ElsewherePortalRenderer#pack. */
    public int packed;
}
