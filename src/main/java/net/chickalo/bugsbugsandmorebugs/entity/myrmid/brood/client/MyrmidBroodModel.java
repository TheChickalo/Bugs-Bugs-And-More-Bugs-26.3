package net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidAnimClip;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.anim.MyrmidBroodAnimLibrary;
import net.chickalo.bugsbugsandmorebugs.entity.myrmid.brood.MyrmidBroodStage;

/**
 * Myrmid brood (egg, egg cluster, larva, pupa) in one model; the render state's stage selects which
 * sub-tree is visible. GENERATED from design/myrmid_brood/tools/brood.py - edit there and regenerate.
 *
 * Texture 64x64 box UV (textures/entity/myrmid/myrmid_brood.png; myrmid_brood_pigmented.png is the
 * late-pupa variant). Model space as every other mob here: y down, root at y = 24 (resting surface),
 * head toward -z. Animations ADD to the rest pose like MyrmidWorkerModel.
 * egg: bounds centre [0.0, 23.0, -0.0] px, size [2.0, 2.0, 3.8] px (rest pose).
 * egg_cluster: bounds centre [0.388, 21.937, 0.048] px, size [6.015, 4.127, 5.736] px (rest pose).
 * larva: bounds centre [0.0, 21.953, 0.199] px, size [3.0, 4.365, 5.917] px (rest pose).
 * pupa: bounds centre [0.0, 21.924, -0.118] px, size [3.0, 4.188, 5.966] px (rest pose).
 */
public class MyrmidBroodModel extends EntityModel<MyrmidBroodRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath("bugsbugsandmorebugs", "myrmid_brood"), "main");

    public final Map<String, ModelPart> parts = new HashMap<>();

    public MyrmidBroodModel(ModelPart modelRoot) {
        super(modelRoot);
        this.parts.put("root", modelRoot.getChild("root"));
        this.parts.put("egg", modelRoot.getChild("root").getChild("egg"));
        this.parts.put("egg_cluster", modelRoot.getChild("root").getChild("egg_cluster"));
        this.parts.put("cluster_egg_1", modelRoot.getChild("root").getChild("egg_cluster").getChild("cluster_egg_1"));
        this.parts.put("cluster_egg_2", modelRoot.getChild("root").getChild("egg_cluster").getChild("cluster_egg_2"));
        this.parts.put("cluster_egg_3", modelRoot.getChild("root").getChild("egg_cluster").getChild("cluster_egg_3"));
        this.parts.put("cluster_egg_4", modelRoot.getChild("root").getChild("egg_cluster").getChild("cluster_egg_4"));
        this.parts.put("cluster_egg_5", modelRoot.getChild("root").getChild("egg_cluster").getChild("cluster_egg_5"));
        this.parts.put("larva", modelRoot.getChild("root").getChild("larva"));
        this.parts.put("larva_rear", modelRoot.getChild("root").getChild("larva").getChild("larva_rear"));
        this.parts.put("larva_mid", modelRoot.getChild("root").getChild("larva").getChild("larva_mid"));
        this.parts.put("larva_front", modelRoot.getChild("root").getChild("larva").getChild("larva_mid").getChild("larva_front"));
        this.parts.put("larva_head", modelRoot.getChild("root").getChild("larva").getChild("larva_mid").getChild("larva_front").getChild("larva_head"));
        this.parts.put("larva_mouth", modelRoot.getChild("root").getChild("larva").getChild("larva_mid").getChild("larva_front").getChild("larva_head").getChild("larva_mouth"));
        this.parts.put("pupa", modelRoot.getChild("root").getChild("pupa"));
        this.parts.put("pupa_mesosoma", modelRoot.getChild("root").getChild("pupa").getChild("pupa_mesosoma"));
        this.parts.put("pupa_petiole", modelRoot.getChild("root").getChild("pupa").getChild("pupa_mesosoma").getChild("pupa_petiole"));
        this.parts.put("pupa_gaster", modelRoot.getChild("root").getChild("pupa").getChild("pupa_mesosoma").getChild("pupa_petiole").getChild("pupa_gaster"));
        this.parts.put("pupa_head", modelRoot.getChild("root").getChild("pupa").getChild("pupa_mesosoma").getChild("pupa_head"));
        this.parts.put("pupa_antenna_right", modelRoot.getChild("root").getChild("pupa").getChild("pupa_mesosoma").getChild("pupa_head").getChild("pupa_antenna_right"));
        this.parts.put("pupa_antenna_left", modelRoot.getChild("root").getChild("pupa").getChild("pupa_mesosoma").getChild("pupa_head").getChild("pupa_antenna_left"));
        this.parts.put("pupa_folded_limbs", modelRoot.getChild("root").getChild("pupa").getChild("pupa_mesosoma").getChild("pupa_folded_limbs"));
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshDefinition = new MeshDefinition();
        PartDefinition mesh = meshDefinition.getRoot();

        PartDefinition root = mesh.addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition egg = root.addOrReplaceChild("egg", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(10, 0).addBox(-1.0F, -1.0F, -2.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)).texOffs(10, 0).addBox(-1.0F, -1.0F, 1.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)),
                PartPose.offset(0.0F, -1.0F, 0.0F));
        PartDefinition eggCluster = root.addOrReplaceChild("egg_cluster", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition clusterEgg1 = eggCluster.addOrReplaceChild("cluster_egg_1", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(10, 0).addBox(-1.0F, -1.0F, -2.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)).texOffs(10, 0).addBox(-1.0F, -1.0F, 1.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(-1.1F, -1.0F, -0.5F, 0.0F, 0.3142F, 0.0F));
        PartDefinition clusterEgg2 = eggCluster.addOrReplaceChild("cluster_egg_2", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(10, 0).addBox(-1.0F, -1.0F, -2.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)).texOffs(10, 0).addBox(-1.0F, -1.0F, 1.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(1.1F, -1.0F, -0.8F, 0.0F, -0.4189F, 0.0F));
        PartDefinition clusterEgg3 = eggCluster.addOrReplaceChild("cluster_egg_3", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(10, 0).addBox(-1.0F, -1.0F, -2.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)).texOffs(10, 0).addBox(-1.0F, -1.0F, 1.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(-0.6F, -1.0F, 1.5F, 0.0F, 1.2915F, 0.0F));
        PartDefinition clusterEgg4 = eggCluster.addOrReplaceChild("cluster_egg_4", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(10, 0).addBox(-1.0F, -1.0F, -2.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)).texOffs(10, 0).addBox(-1.0F, -1.0F, 1.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(1.4F, -1.0F, 1.3F, 0.0F, -1.0472F, 0.0F));
        PartDefinition clusterEgg5 = eggCluster.addOrReplaceChild("cluster_egg_5", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(10, 0).addBox(-1.0F, -1.0F, -2.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)).texOffs(10, 0).addBox(-1.0F, -1.0F, 1.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(0.1F, -2.75F, 0.2F, -0.1047F, 0.8378F, 0.1396F));
        PartDefinition larva = root.addOrReplaceChild("larva", CubeListBuilder.create(),
                PartPose.offset(0.0F, -1.5F, 0.75F));
        PartDefinition larvaRear = larva.addOrReplaceChild("larva_rear", CubeListBuilder.create().texOffs(16, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(26, 0).addBox(-1.0F, -1.0F, 1.45F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0698F, 0.0F, 0.0F));
        PartDefinition larvaMid = larva.addOrReplaceChild("larva_mid", CubeListBuilder.create().texOffs(32, 0).addBox(-1.5F, -1.5F, -1.9F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 0.0F, -0.1047F, 0.0F, 0.0F));
        PartDefinition larvaFront = larvaMid.addOrReplaceChild("larva_front", CubeListBuilder.create().texOffs(42, 0).addBox(-1.0F, -1.0F, -1.6F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.1F, -1.6F, -0.5934F, 0.0F, 0.0F));
        PartDefinition larvaHead = larvaFront.addOrReplaceChild("larva_head", CubeListBuilder.create().texOffs(50, 0).addBox(-1.0F, -1.0F, -1.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, -0.1F, -1.4F, -0.7679F, 0.0F, 0.0F));
        PartDefinition larvaMouth = larvaHead.addOrReplaceChild("larva_mouth", CubeListBuilder.create().texOffs(58, 0).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.25F)),
                PartPose.offset(0.0F, 0.3F, -1.35F));
        PartDefinition pupa = root.addOrReplaceChild("pupa", CubeListBuilder.create(),
                PartPose.offset(0.0F, -1.75F, 0.15F));
        PartDefinition pupaMesosoma = pupa.addOrReplaceChild("pupa_mesosoma", CubeListBuilder.create().texOffs(0, 5).addBox(-1.0F, -1.0F, -1.6F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition pupaPetiole = pupaMesosoma.addOrReplaceChild("pupa_petiole", CubeListBuilder.create().texOffs(8, 5).addBox(-1.0F, -1.0F, -0.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition pupaGaster = pupaPetiole.addOrReplaceChild("pupa_gaster", CubeListBuilder.create().texOffs(14, 5).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(24, 5).addBox(-1.0F, -1.0F, 1.45F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, 0.35F, -0.0873F, 0.0F, 0.0F));
        PartDefinition pupaHead = pupaMesosoma.addOrReplaceChild("pupa_head", CubeListBuilder.create().texOffs(30, 5).addBox(-1.5F, -1.5F, -1.9F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(0.0F, -0.35F, -1.25F, -0.9076F, 0.0F, 0.0F));
        PartDefinition pupaAntennaRight = pupaHead.addOrReplaceChild("pupa_antenna_right", CubeListBuilder.create().texOffs(40, 5).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F)),
                PartPose.offsetAndRotation(-0.85F, -1.15F, -1.45F, -0.1396F, -0.2094F, 0.0F));
        PartDefinition pupaAntennaLeft = pupaHead.addOrReplaceChild("pupa_antenna_left", CubeListBuilder.create().texOffs(40, 5).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.32F)),
                PartPose.offsetAndRotation(0.85F, -1.15F, -1.45F, -0.1396F, 0.2094F, 0.0F));
        PartDefinition pupaFoldedLimbs = pupaMesosoma.addOrReplaceChild("pupa_folded_limbs", CubeListBuilder.create().texOffs(40, 5).addBox(-0.9F, -0.5F, -1.8F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F)).texOffs(40, 5).addBox(-0.1F, -0.5F, -1.8F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F)).texOffs(46, 5).addBox(-1.1F, -0.5F, -0.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.32F)).texOffs(46, 5).addBox(0.1F, -0.5F, -0.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.32F)),
                PartPose.offset(0.0F, -0.9F, 0.0F));

        return LayerDefinition.create(meshDefinition, 64, 64);
    }

    @Override
    public void setupAnim(MyrmidBroodRenderState state) {
        super.setupAnim(state); // rest pose
        for (MyrmidBroodStage s : MyrmidBroodStage.values()) {
            if (s.modelRoot != null) parts.get(s.modelRoot).visible = s == state.stage;
        }
        if (state.stage == MyrmidBroodStage.NONE) return;
        Map<String, float[]> acc = new HashMap<>();
        blend(acc, state.anim.stateClip, state.anim.stateTime, state.anim.stateWeight);
        blend(acc, state.anim.oneShotClip, state.anim.oneShotTime, state.anim.oneShotWeight);
        for (Map.Entry<String, float[]> e : acc.entrySet()) {
            ModelPart part = parts.get(e.getKey());
            if (part == null) continue;
            float[] v = e.getValue();
            part.xRot += v[0] * Mth.DEG_TO_RAD;
            part.yRot += v[1] * Mth.DEG_TO_RAD;
            part.zRot += v[2] * Mth.DEG_TO_RAD;
            part.x += v[3];
            part.y -= v[4];
            part.z += v[5];
        }
    }

    private static void blend(Map<String, float[]> acc, String clip, float time, float weight) {
        if (clip == null || weight <= 1.0E-4F || !MyrmidBroodAnimLibrary.has(clip)) return;
        MyrmidAnimClip c = MyrmidBroodAnimLibrary.get(clip);
        c.blendInto(acc, time, weight, false, 1.0F, 1.0F, 1.0F);
    }
}
